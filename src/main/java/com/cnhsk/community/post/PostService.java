package com.cnhsk.community.post;

import java.util.List;
import java.util.Map;

import com.cnhsk.auth.api.AuthApi;
import com.cnhsk.auth.api.CurrentUser;
import com.cnhsk.auth.api.RoleCode;
import com.cnhsk.community.common.CommunityLimits;
import com.cnhsk.community.common.PostStatus;
import com.cnhsk.community.media.MediaService;
import com.cnhsk.community.media.PostMediaRepository;
import com.cnhsk.community.media.web.MediaItem;
import com.cnhsk.community.post.web.OwnPost;
import com.cnhsk.community.post.web.PostWrite;
import com.cnhsk.shared.exception.ApiException;
import com.cnhsk.shared.exception.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates and updates owner-authored posts. */
@Service
public class PostService {

    private static final String CREATE_QUOTA_LOCK_SQL =
            "SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))";

    private final AuthApi authApi;
    private final PostRepository posts;
    private final CommunityLimits limits;
    private final NamedParameterJdbcTemplate jdbc;
    private final MediaService media;
    private final PostMediaRepository mediaRows;

    public PostService(AuthApi authApi, PostRepository posts, CommunityLimits limits,
            NamedParameterJdbcTemplate jdbc, MediaService media, PostMediaRepository mediaRows) {
        this.authApi = authApi;
        this.posts = posts;
        this.limits = limits;
        this.jdbc = jdbc;
        this.media = media;
        this.mediaRows = mediaRows;
    }

    @Transactional
    public OwnPost create(PostWrite request) {
        CurrentUser user = authApi.currentUser();
        requireLearner(user);
        rejectModeratorCategory(request);
        long authorId = user.userId();
        authApi.requireVerifiedEmail(authorId);

        jdbc.query(CREATE_QUOTA_LOCK_SQL,
                Map.of("key", "community:post-quota:" + authorId), result -> null);

        CommunityLimits.Snapshot snapshot = limits.snapshot();
        long createdToday = posts.countByAuthorIdAndCreatedAtGreaterThanEqual(authorId, snapshot.dayStart());
        limits.assertCanCreatePost(createdToday, snapshot);

        Post post = new Post(authorId, request.category(), request.title(), request.content(), snapshot.now());
        post.setStatus(request.submit() ? PostStatus.PENDING : PostStatus.DRAFT);
        List<MediaItem> attached = media.validate(request.media());
        Post saved = posts.save(post);
        mediaRows.replace(saved.getId(), attached);
        return toOwnPost(saved, attached);
    }

    @Transactional
    public OwnPost update(long id, PostWrite request) {
        CurrentUser user = authApi.currentUser();
        requireLearner(user);
        rejectModeratorCategory(request);
        long authorId = user.userId();
        authApi.requireVerifiedEmail(authorId);

        Post post = posts.findByIdForUpdate(id)
                .orElseThrow(() -> forbidden());
        if (post.getAuthorId() != authorId) {
            throw forbidden();
        }
        if (post.getStatus() == PostStatus.HIDDEN) {
            throw new ApiException(ErrorCode.POST_NOT_EDITABLE, HttpStatus.CONFLICT,
                    "Bài viết này không thể chỉnh sửa.", Map.of());
        }

        CommunityLimits.Snapshot snapshot = limits.snapshot();
        post.setTitle(request.title());
        post.setContent(request.content());
        post.setCategory(request.category());
        post.setStatus(request.submit() ? PostStatus.PENDING : PostStatus.DRAFT);
        post.setUpdatedAt(snapshot.now());
        Post saved = posts.save(post);
        // Leaving media out keeps the attachments; an empty list removes them.
        if (request.media() != null) mediaRows.replace(saved.getId(), media.validate(request.media()));
        return toOwnPost(saved, mediaRows.findByPostId(saved.getId()));
    }

    /**
     * The author takes their own post down; deleting it again changes nothing. Pending reports stay open, so deleting
     * a reported post does not avoid moderation.
     */
    @Transactional
    public void delete(long id) {
        CurrentUser user = authApi.currentUser();
        if (!user.roles().contains(RoleCode.LEARNER) && !user.roles().contains(RoleCode.MODERATOR)) throw forbidden();
        long author = posts.findModerationAuthorId(id).orElseThrow(PostService::forbidden);
        if (author != user.userId()) throw forbidden();
        posts.deleteByAuthor(id, author, limits.snapshot().now());
    }

    private static ApiException forbidden() {
        return new ApiException(ErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN,
                "Bạn không có quyền thực hiện thao tác này.", Map.of());
    }

    /** Contest guides and announcements come from moderators only. */
    private static void rejectModeratorCategory(PostWrite request) {
        if (request.category() != null && request.category().moderatorOnly()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, HttpStatus.UNPROCESSABLE_ENTITY,
                    "Dữ liệu không hợp lệ.", Map.of("details", java.util.List.of(Map.of("field", "category",
                            "message", "Chủ đề này chỉ kiểm duyệt viên được dùng."))));
        }
    }

    private static void requireLearner(CurrentUser user) {
        if (!user.roles().contains(RoleCode.LEARNER)) {
            throw forbidden();
        }
    }

    static OwnPost toOwnPost(Post post) {
        return toOwnPost(post, List.of());
    }

    static OwnPost toOwnPost(Post post, List<MediaItem> media) {
        String reviewReason = post.getStatus() == PostStatus.REJECTED || post.getStatus() == PostStatus.HIDDEN
                ? post.getReviewReason() : null;
        return new OwnPost(post.getId(), post.getTitle(), post.getContent(), post.getCategory(), post.getStatus(),
                reviewReason, post.getPublishedAt(), post.getCreatedAt(), post.getUpdatedAt(), media);
    }
}
