package com.cnhsk.community.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cnhsk.shared.security.JwtService;
import com.cnhsk.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Deleting posts as their author, as a moderator from the community, and from a report. */
@AutoConfigureMockMvc
@Transactional
class PostDeletionIntegrationTest extends AbstractIntegrationTest {
    private static final String REASON = "{\"reason\":\" Quảng cáo \"}";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwt;
    private long author;
    private long reader;
    private long moderator;
    private long post;

    @BeforeEach
    void setUp() {
        author = user();
        reader = user();
        moderator = user();
        post = post(author);
    }

    @Test
    void authorDeletesTheirPostEverywhereAndItsPendingReportStaysOpen() throws Exception {
        long report = report(post);
        mvc.perform(delete("/api/community/posts/{id}", post)).andExpect(status().isUnauthorized());
        for (String role : List.of("LEARNER", "MODERATOR")) {
            mvc.perform(delete("/api/community/posts/{id}", post).header("Authorization", bearer(reader, role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(delete("/api/community/posts/{id}", post).header("Authorization", bearer(author, "TEACHER")))
                .andExpect(status().isForbidden());
        assertThat(row(post)).containsEntry("status", "APPROVED");

        for (int call = 0; call < 2; call++) {
            mvc.perform(delete("/api/community/posts/{id}", post).header("Authorization", bearer(author, "LEARNER")))
                    .andExpect(status().isNoContent());
        }

        assertThat(row(post)).containsEntry("status", "HIDDEN").containsEntry("deleted_by", author)
                .containsEntry("reviewed_by", moderator).containsEntry("pinned_until", null);
        mvc.perform(get("/api/public/community/posts/{id}", post)).andExpect(status().isNotFound());
        mvc.perform(get("/api/community/posts/mine").header("Authorization", bearer(author, "LEARNER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get("/api/community/posts/mine/{id}", post).header("Authorization", bearer(author, "LEARNER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/community/moderation/reports/{id}", report)
                        .header("Authorization", bearer(moderator, "MODERATOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.target.deleted").value(true));
    }

    @Test
    void moderatorWithoutTheLearnerRoleDeletesTheirOwnPostAsItsAuthor() throws Exception {
        long own = post(moderator);
        moderatorDelete(own, REASON).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error_code").value("SELF_MODERATION"));
        mvc.perform(delete("/api/community/posts/{id}", own).header("Authorization", bearer(moderator, "MODERATOR")))
                .andExpect(status().isNoContent());
        assertThat(row(own)).containsEntry("deleted_by", moderator);
    }

    @Test
    void moderatorDeletesAPostWithAReasonAndClosesItsReportOnce() throws Exception {
        long report = report(post);
        for (String role : List.of("LEARNER", "ADMIN")) {
            mvc.perform(patch("/api/community/moderation/posts/{id}/delete", post)
                            .header("Authorization", bearer(reader, role))
                            .contentType(MediaType.APPLICATION_JSON).content(REASON))
                    .andExpect(status().isForbidden());
        }
        moderatorDelete(post, "{\"reason\":\"  \"}").andExpect(status().isUnprocessableEntity());
        moderatorDelete(Long.MAX_VALUE, REASON).andExpect(status().isNotFound());

        moderatorDelete(post, REASON).andExpect(status().isNoContent());
        moderatorDelete(post, "{\"reason\":\"Lý do khác\"}").andExpect(status().isNoContent());

        assertThat(row(post)).containsEntry("status", "HIDDEN").containsEntry("deleted_by", moderator)
                .containsEntry("review_reason", "Quảng cáo");
        assertThat(jdbc.queryForMap("SELECT status, handled_by, decision_note FROM community.moderation_cases WHERE id = ?",
                report)).containsEntry("status", "ACTIONED").containsEntry("handled_by", moderator)
                .containsEntry("decision_note", "Quảng cáo");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM shared.audit_logs WHERE action = 'COMMUNITY_POST_DELETE' "
                + "AND target_id = ?", Integer.class, post)).isEqualTo(1);
        mvc.perform(get("/api/community/moderation/posts/{id}", post)
                        .header("Authorization", bearer(moderator, "MODERATOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(true));
    }

    @Test
    void aReportDecisionHidesByDefaultAndDeletesWhenAsked() throws Exception {
        decide(report(post), "{\"decision\":\"ACTION\",\"note\":\"Ẩn\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.target.status").value("HIDDEN"))
                .andExpect(jsonPath("$.target.deleted").value(false));
        assertThat(row(post)).containsEntry("deleted_by", null);

        // A post hidden earlier can still be deleted by a later decision.
        decide(report(post), "{\"decision\":\"ACTION\",\"note\":\"Xoá\",\"postAction\":\"DELETE\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIONED"))
                .andExpect(jsonPath("$.target.deleted").value(true));
        assertThat(row(post)).containsEntry("deleted_by", moderator).containsEntry("review_reason", "Xoá");
    }

    @Test
    void aPostActionIsRefusedWhenTheReportIsRejectedOrTheValueIsUnknown() throws Exception {
        long report = report(post);
        for (String body : List.of("{\"decision\":\"REJECT\",\"note\":\"Bác\",\"postAction\":\"DELETE\"}",
                "{\"decision\":\"ACTION\",\"note\":\"Xoá\",\"postAction\":\"PURGE\"}",
                "{\"decision\":\"ACTION\",\"note\":\"Xoá\",\"postAction\":null}")) {
            decide(report, body).andExpect(status().isUnprocessableEntity());
        }
        assertThat(row(post)).containsEntry("status", "APPROVED");
    }

    private org.springframework.test.web.servlet.ResultActions moderatorDelete(long id, String body) throws Exception {
        return mvc.perform(patch("/api/community/moderation/posts/{id}/delete", id)
                .header("Authorization", bearer(moderator, "MODERATOR"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private org.springframework.test.web.servlet.ResultActions decide(long id, String body) throws Exception {
        return mvc.perform(patch("/api/community/moderation/reports/{id}", id)
                .header("Authorization", bearer(moderator, "MODERATOR"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String bearer(long user, String role) {
        return "Bearer " + jwt.issueAccessToken(user, List.of(role), true, UUID.randomUUID());
    }

    private Map<String, Object> row(long id) {
        return jdbc.queryForMap("SELECT * FROM community.posts WHERE id = ?", id);
    }

    private long post(long owner) {
        return jdbc.queryForObject("INSERT INTO community.posts(author_id,category,title,content,status,reviewed_by,"
                        + "reviewed_at,published_at,pinned_until) VALUES (?,'QUESTION','Bài','Nội dung','APPROVED',?,now(),"
                        + "now(),now() + interval '1 day') RETURNING id", Long.class, owner,
                owner == moderator ? null : moderator);
    }

    private long report(long target) {
        return jdbc.queryForObject("INSERT INTO community.moderation_cases(target_type,target_id,report_count,reasons) "
                + "VALUES ('POST',?,1,jsonb_build_array(jsonb_build_object('userId',CAST(? AS bigint),'reason','SPAM',"
                + "'reportedAt','2026-11-01T00:00:00Z'))) RETURNING id", Long.class, target, reader);
    }

    private long user() {
        return jdbc.queryForObject("INSERT INTO auth.users(email,password_hash,display_name) VALUES (?,?,'Người thử') "
                        + "RETURNING id", Long.class, UUID.randomUUID() + "@example.test",
                "$2a$12$fixtureTestHashForDatabaseOnly00000000000000000000000000");
    }
}
