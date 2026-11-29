import { createElement, useState } from 'react'

import type { PreviewEntry } from '@/app/preview/types'
import { AuthContext, type AuthContextValue } from '@/shared/auth'
import { AdminLayout, LearnerLayout, PublicLayout } from '@/shared/layout'
import { previewLearner } from '@/shared/layout/Layout.preview'

import { CommunityPostListView } from './components/CommunityPostListView'
import { PostComposerDialog } from './components/PostComposerDialog'
import { ModeratorPostComposerView, type ModeratorPostValues } from './components/ModeratorPostComposerView'
import { CommunityRankingPanel, type RankingBoard } from './components/CommunityRankingPanel'
import { PostEditorView } from './components/PostEditorView'
import { CommunityPostDetailView } from './components/CommunityPostDetailView'
import { CommentTree } from './components/CommentTree'
import { CommentForm } from './components/CommentForm'
import { ReportForm } from './components/ReportForm'
import { CommentModerationForm } from './components/CommentModerationForm'
import { ownPageWithStatuses, ownPostApproved, ownPostHidden, ownPostRejected, publishedPage, postDetail, publicDiscussion, moderationComment, moderationPage, reportPage, moderationPostStates, reportedPostCase, reportCase, handledReportCase } from './test-fixtures'
import type { PostFormValues } from './postForm'
import type { OwnPost } from './types'
import { PostModerationQueueView } from './components/PostModerationQueueView'
import { ReportCaseQueueView } from './components/ReportCaseQueueView'
import { PostModerationDetailView } from './components/PostModerationDetailView'
import { ReportCaseDetailView } from './components/ReportCaseDetailView'
import { PostReviewForm } from './components/PostReviewForm'
import { ReportDecisionForm } from './components/ReportDecisionForm'
import type { ReportDecision } from './types'

const previewAuth: AuthContextValue = {
  error: null,
  reloadCurrentUser: async () => undefined,
  setAuthenticatedUser: () => undefined,
  signOut: async () => undefined,
  status: 'guest',
  user: null,
}
const learnerPreviewAuth: AuthContextValue = { ...previewAuth, status: 'authenticated', user: previewLearner }
const moderatorPreviewAuth: AuthContextValue = { ...learnerPreviewAuth, user: { ...previewLearner, roles: ['MODERATOR'] } }

const baseListProps = {
  category: '' as const,
  categories: ['EXPERIENCE', 'QUESTION', 'STUDY_BUDDY', 'CULTURE', 'JOB'] as const,
  isLearner: false,
  onCategoryChange: () => undefined,
  onDeleted: () => undefined,
  onPageChange: () => undefined,
  onRetry: () => undefined,
  onStatusChange: () => undefined,
  onTabChange: () => undefined,
  onWrite: () => undefined,
  page: 0,
  size: 20,
  status: '' as const,
}

const previewRanking: RankingBoard = {
  entries: [
    ['Lan Anh', 4190], ['Minh Khoa', 2320], ['Thu Hà', 2295], ['Quang Huy', 1250], ['Bảo Ngọc', 990],
    ['Đức Anh', 820], ['Hải Yến', 775], ['Tuấn Kiệt', 770], ['Mai Phương', 640], ['Gia Bảo', 515],
  ].map(([displayName, score], index) => ({
    avatarUrl: null,
    displayName: displayName as string,
    rank: index + 1,
    durationMs: 48_000 + index * 7_300,
    score: score as number,
    userId: index + 1,
  })),
  myEntry: { avatarUrl: null, displayName: previewLearner.displayName, rank: 24, score: 180, userId: 99 },
}

function listPreview(mode: 'public' | 'mine', state: 'loading' | 'empty' | 'error' | 'ready') {
  const isMine = mode === 'mine'
  const data = state === 'ready' ? (isMine ? ownPageWithStatuses : publishedPage) : undefined
  return createElement(
    AuthContext.Provider,
    { value: isMine ? learnerPreviewAuth : previewAuth },
    createElement(
      PublicLayout,
      null,
      createElement(CommunityPostListView, {
        ...baseListProps,
        aside: createElement(CommunityRankingPanel, {
          game: 'CHAR_RAIN',
          games: [
            { code: 'CHAR_RAIN', name: 'Lọ Mực' },
            { code: 'PINYIN_MATCH', name: 'Ghép Pinyin' },
            { code: 'RADICAL_MATCH', name: 'Ghép Bộ Thủ' },
            { code: 'CHAR_CATCH', name: 'Bắt Chữ' },
            { code: 'BRUSH_STROKE', name: 'Mưa Chữ' },
            { code: 'FLYING_DART', name: 'Phi Đao' },
          ],
          level: 2,
          onGameChange: () => undefined,
          onLevelChange: () => undefined,
          onPeriodChange: () => undefined,
          onRetry: () => undefined,
          period: 'week',
          ranking: previewRanking,
          state: 'ready',
        }),
        currentUserName: previewLearner.displayName,
        data,
        error: state === 'error' ? 'Không thể tải bài viết.' : undefined,
        hotQuestions: publishedPage.items,
        onUnpin: () => undefined,
        pinned: [
          {
            author: { displayName: 'Ban quản trị Học Bá', id: 7 },
            commentCount: 12,
            likeCount: 48,
            publishedAt: '2026-11-23T09:00:00+07:00',
            category: 'CONTEST' as const,
            contestId: 3,
            excerpt: 'Thời gian thi 25/11 – 30/11. Trò chơi Mưa Chữ, câu hỏi trộn HSK 1–3. Mỗi người chơi không giới hạn lượt, lấy lượt điểm cao nhất.',
            id: 901,
            pinnedUntil: '2026-11-30T23:59:00+07:00',
            title: 'Cuộc thi Mưa Chữ tháng 11 — hướng dẫn tham gia',
          },
        ],
        isLearner: isMine,
        mode,
        state,
      }),
    ),
  )
}

const editorValues: PostFormValues = { title: 'Chia sẻ cách học từ mới', content: 'Nội dung bài viết mẫu.', category: 'EXPERIENCE' }
function editorPreview(post?: OwnPost, overrides: Partial<Parameters<typeof PostEditorView>[0]> = {}) {
  return createElement(
    AuthContext.Provider,
    { value: learnerPreviewAuth },
    createElement(
      LearnerLayout,
      null,
      createElement(PostEditorView, { busy: false, errors: {}, locked: false, mode: post ? 'edit' : 'create', onCancel: () => undefined, onChange: () => undefined, onSubmit: () => undefined, post, values: editorValues, ...overrides }),
    ),
  )
}

const composerValues: ModeratorPostValues = {
  category: 'CONTEST',
  commentsCloseAt: '',
  kind: 'GAME_CONTEST',
  endsAt: '2026-11-25T12:00',
  gameCode: 'CHAR_RAIN',
  prizeCount: '3',
  startsAt: '2026-11-25T10:00',
  content: 'Thời gian thi 25/11 – 30/11.\nTrò chơi: Mưa Chữ, câu hỏi trộn HSK 1–3.',
  pinned: true,
  pinnedUntil: '2026-11-30T23:59',
  title: 'Cuộc thi Mưa Chữ tháng 11 — hướng dẫn tham gia',
}

function composerPreview() {
  return createElement(
    AuthContext.Provider,
    { value: moderatorPreviewAuth },
    createElement(
      AdminLayout,
      null,
      createElement(ModeratorPostComposerView, {
        busy: false,
        games: [{ code: 'CHAR_RAIN', name: 'Mưa Chữ' }, { code: 'PINYIN_MATCH', name: 'Ghép Pinyin' }, { code: 'RADICAL_MATCH', name: 'Ghép Bộ Thủ' }, { code: 'CHAR_CATCH', name: 'Bắt Chữ' }],
        errors: {},
        media: [],
        onCancel: () => undefined,
        onChange: () => undefined,
        onMediaChange: () => undefined,
        onSubmit: () => undefined,
        values: composerValues,
      }),
    ),
  )
}

const entries: readonly PreviewEntry[] = [
  { fullFrame: true, group: 'screen', id: 'scr-039-composer', render: () => createElement(AuthContext.Provider, { value: learnerPreviewAuth }, createElement(PublicLayout, null, createElement(PostComposerDialog, { authorName: previewLearner.displayName, onClose: () => undefined, onPosted: () => undefined }))), scr: 'SCR-039', title: 'Tạo bài viết ngay trên bảng tin' },
  { fullFrame: true, group: 'screen', id: 'scr-080-contest-post', render: () => composerPreview(), scr: 'SCR-080', title: 'Kiểm duyệt viên đăng bài cuộc thi' },
  { fullFrame: true, group: 'screen', id: 'scr-039-public-ready', render: () => listPreview('public', 'ready'), scr: 'SCR-039', title: 'Bài công khai — Có dữ liệu' },
  { fullFrame: true, group: 'screen', id: 'scr-039-public-empty', render: () => listPreview('public', 'empty'), scr: 'SCR-039', title: 'Bài công khai — Trống' },
  { fullFrame: true, group: 'screen', id: 'scr-039-public-loading', render: () => listPreview('public', 'loading'), scr: 'SCR-039', title: 'Bài công khai — Đang tải' },
  { fullFrame: true, group: 'screen', id: 'scr-039-public-error', render: () => listPreview('public', 'error'), scr: 'SCR-039', title: 'Bài công khai — Lỗi' },
  { fullFrame: true, group: 'screen', id: 'scr-039-mine-statuses', render: () => listPreview('mine', 'ready'), scr: 'SCR-039', title: 'Bài viết của tôi — Các trạng thái' },
  { fullFrame: true, group: 'screen', id: 'scr-041-create', render: () => editorPreview(), scr: 'SCR-041', title: 'Tạo bài viết' },
  { fullFrame: true, group: 'screen', id: 'scr-041-edit-approved', render: () => editorPreview(ownPostApproved), scr: 'SCR-041', title: 'Sửa bài đã đăng — Cảnh báo duyệt lại' },
  { fullFrame: true, group: 'screen', id: 'scr-041-edit-rejected', render: () => editorPreview(ownPostRejected), scr: 'SCR-041', title: 'Sửa bài bị từ chối — Lý do' },
  { fullFrame: true, group: 'screen', id: 'scr-041-edit-hidden', render: () => editorPreview(ownPostHidden), scr: 'SCR-041', title: 'Bài bị ẩn — Chỉ đọc' },
  { fullFrame: true, group: 'screen', id: 'scr-041-validation-error', render: () => editorPreview(undefined, { errors: { title: 'Nhập tiêu đề bài viết.' }, formError: 'Vui lòng kiểm tra các trường.' }), scr: 'SCR-041', title: 'Tạo bài — Lỗi kiểm tra' },
  { fullFrame: true, group: 'screen', id: 'scr-041-submitting', render: () => editorPreview(undefined, { busy: true }), scr: 'SCR-041', title: 'Tạo bài — Đang gửi' },
]

const detailPreviews: readonly PreviewEntry[] = [
  { id: 'scr-040-public-ready', title: 'Chi tiết bài — Công khai', render: () => createElement(CommunityPostDetailView, { post: postDetail, likeCount: postDetail.likeCount, canEdit: false }) },
  { id: 'scr-040-public-loading', title: 'Chi tiết bài — Đang tải', render: () => createElement('p', { role: 'status' }, 'Đang tải bài viết…') },
  { id: 'scr-040-public-error', title: 'Chi tiết bài — Lỗi', render: () => createElement('p', { role: 'alert' }, 'Không thể tải bài viết.') },
  { id: 'scr-040-not-found', title: 'Chi tiết bài — Không tìm thấy', render: () => createElement('h1', null, 'Không tìm thấy bài viết') },
  { id: 'scr-040-public-placeholders', title: 'Bình luận — Placeholder và trả lời', render: () => createElement(CommentTree, { postId: 42, comments: publicDiscussion, actions: { learner: false, moderator: false, verified: false, guest: true, disabled: false, now: Date.now(), lockedEdits: new Set<number>(), onSelect: () => undefined }, onRetry: () => undefined }) },
  { id: 'scr-040-comments-empty', title: 'Bình luận — Trống', render: () => createElement('p', null, 'Chưa có bình luận.') },
  { id: 'scr-040-learner-interactions', title: 'Chi tiết bài — LEARNER', render: () => createElement('div', null,
    createElement(CommunityPostDetailView, { post: postDetail, likeCount: postDetail.likeCount, canEdit: false }),
    createElement(CommentTree, { postId: 42, comments: publicDiscussion, actions: { userId: previewLearner.id, learner: true, moderator: false, verified: true, guest: false, disabled: false, now: Date.now(), lockedEdits: new Set<number>(), onSelect: () => undefined }, onRetry: () => undefined }),
    createElement(CommentForm, { value: 'Bình luận mẫu', label: 'Nội dung bình luận', disabled: false, onChange: () => undefined, onSubmit: () => undefined, onCancel: () => undefined })) },
  { id: 'scr-040-moderator-comments', title: 'Bình luận — Kiểm duyệt', render: () => createElement(CommentTree, { postId: 42, comments: [moderationComment], actions: { userId: 101, learner: false, moderator: true, verified: true, guest: false, disabled: false, now: Date.now(), lockedEdits: new Set<number>(), onSelect: () => undefined }, onRetry: () => undefined }) },
  { id: 'scr-040-comment-validation', title: 'Bình luận — Validation', render: () => createElement(CommentForm, { value: '', label: 'Nội dung bình luận', onChange: () => undefined, onSubmit: () => undefined, onCancel: () => undefined, disabled: false, validation: 'Nhập nội dung từ 1 đến 5.000 ký tự.' }) },
  { id: 'scr-040-report-other', title: 'Báo cáo — Trong trang', render: () => createElement(ReportForm, { targetType: 'POST', targetId: 42, disabled: false, onSubmit: () => undefined, onCancel: () => undefined }) },
  { id: 'scr-040-mutation-pending', title: 'Bình luận — Đang gửi', render: () => createElement(CommentForm, { value: 'Nội dung đang gửi', label: 'Nội dung bình luận', disabled: true, onChange: () => undefined, onSubmit: () => undefined, onCancel: () => undefined }) },
  { id: 'scr-040-moderation-confirmation', title: 'Kiểm duyệt — Trong trang', render: () => createElement(CommentModerationForm, { action: 'HIDE', disabled: false, onSubmit: () => undefined, onCancel: () => undefined }) },
].map((entry) => ({ ...entry, group: 'screen' as const, scr: 'SCR-040', fullFrame: true, render: () => createElement(AuthContext.Provider, { value: entry.id.includes('moderator') || entry.id.includes('moderation') ? moderatorPreviewAuth : entry.id === 'scr-040-learner-interactions' ? learnerPreviewAuth : previewAuth }, createElement(PublicLayout, null, entry.render())) }))

function PostReviewPreview() {
  const [reason, setReason] = useState('')
  return createElement(PostReviewForm, { reason, onReasonChange: setReason, disabled: false, onApprove: () => undefined, onReject: () => undefined, onCancel: () => setReason('') })
}
function CaseDecisionPreview() {
  const [note, setNote] = useState('')
  const [decision, setDecision] = useState<ReportDecision['decision'] | ''>('')
  const [contentAction, setContentAction] = useState<'HIDE' | 'DELETE' | ''>('')
  const [confirming, setConfirming] = useState(false)
  return createElement(ReportDecisionForm, { targetKind: 'COMMENT', note, onNoteChange: setNote, decision, onDecisionChange: setDecision, contentAction, onContentActionChange: setContentAction, confirming, onConfirmingChange: setConfirming, disabled: false, onSubmit: () => undefined, onCancel: () => { setNote(''); setConfirming(false) } })
}
const queuePreviewEntries: PreviewEntry[] = (['loading', 'empty', 'error', 'ready'] as const).flatMap((state) => [
  { id: `scr-060-${state}`, scr: 'SCR-060', title: `Bài chờ duyệt — ${state}`, group: 'screen' as const, render: () => createElement(PostModerationQueueView, { data: state === 'ready' ? moderationPage : undefined, state, error: 'Không thể tải hàng đợi.', page: 0, onPageChange: () => undefined, onRetry: () => undefined }) },
  { id: `scr-062-${state}`, scr: 'SCR-062', title: `Hồ sơ báo cáo — ${state}`, group: 'screen' as const, render: () => createElement(ReportCaseQueueView, { data: state === 'ready' ? reportPage : undefined, state, error: 'Không thể tải hàng đợi.', page: 0, onPageChange: () => undefined, onRetry: () => undefined }) },
])
const moderationPreviewEntries: PreviewEntry[] = [
  ...queuePreviewEntries,
  ...moderationPostStates.map((post) => ({ id: `scr-061-${post.status.toLowerCase()}`, scr: 'SCR-061', group: 'screen' as const, title: `Chi tiết kiểm duyệt — ${post.status}`, render: () => createElement('main', { className: 'mx-auto max-w-reading p-4' }, createElement(PostModerationDetailView, { post }), post.status === 'PENDING' ? createElement(PostReviewPreview) : null) })),
  { id: 'scr-061-comments', scr: 'SCR-061', group: 'screen' as const, title: 'Bình luận kiểm duyệt', render: () => createElement('main', { className: 'p-4' }, createElement(CommentTree, { postId: 42, comments: [moderationComment], actions: { userId: 100, learner: false, moderator: true, guest: false, verified: false, disabled: false, now: Date.now(), lockedEdits: new Set<number>(), onSelect: () => undefined }, onRetry: () => undefined })) },
  ...[reportCase, reportedPostCase, handledReportCase].map((item) => ({ id: `scr-063-${item.id}`, scr: 'SCR-063', title: `Hồ sơ ${item.target.kind} — ${item.status}`, group: 'screen' as const, render: () => createElement('main', { className: 'mx-auto max-w-reading p-4' }, createElement(ReportCaseDetailView, { reportCase: item }), item.status === 'PENDING' && item.target.kind === 'COMMENT' ? createElement(CaseDecisionPreview) : null) })),
  { id: 'scr-063-direct-confirmation', scr: 'SCR-063', group: 'screen' as const, title: 'Kiểm duyệt bình luận trực tiếp — Xác nhận độc lập', render: () => createElement('main', { className: 'p-4' }, createElement(ReportCaseDetailView, { reportCase }), createElement(CommentModerationForm, { action: 'HIDE', disabled: false, draft: { reason: 'Lý do tự nhập mẫu', confirming: true }, onDraftChange: () => undefined, onSubmit: () => undefined, onCancel: () => undefined })) },
].map((entry: PreviewEntry) => ({ ...entry, fullFrame: true, render: () => createElement(AuthContext.Provider, { value: moderatorPreviewAuth }, createElement(AdminLayout, null, entry.render('ready'))) }))

export const previews = [...entries, ...detailPreviews, ...moderationPreviewEntries] satisfies readonly PreviewEntry[]
