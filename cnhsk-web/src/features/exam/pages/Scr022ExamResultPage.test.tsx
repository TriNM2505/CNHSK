import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { getExamResult, getExamWeakPoints } from '../api/exams'
import { examReviewFixture } from '../test-fixtures'
import Scr022ResultRoute from './Scr022ResultRoute'

vi.mock('../api/exams', () => ({ getExamResult: vi.fn(), getExamWeakPoints: vi.fn() }))

function open(id: string = '5101') {
  return render(
    <MemoryRouter initialEntries={['/learn/exams/results/' + id]}>
      <Routes>
        <Route path="/learn/exams/results/:sessionId" element={<Scr022ResultRoute />} />
      </Routes>
    </MemoryRouter>,
  )
}

describe('SCR-022 exam result FR-026 / AT-27', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(getExamResult).mockResolvedValue(examReviewFixture)
    vi.mocked(getExamWeakPoints).mockResolvedValue([])
  })
  it('shows weighted scores and hides the weak points section when its list is empty', async () => {
    open()
    expect(await screen.findByText('Điểm trọng số: 2/5 (40%)')).toBeVisible()
    expect(screen.getByText('Số câu đúng: 1/3')).toBeVisible()
    expect(screen.getByText('Đọc hiểu: 2/5')).toBeVisible()
    expect(screen.queryByText(/Lần trước|đỗ|trượt/i)).not.toBeInTheDocument()
    expect(getExamResult).toHaveBeenCalledWith(5101, expect.any(AbortSignal))
    await waitFor(() =>
      expect(getExamWeakPoints).toHaveBeenCalledWith(5101, expect.any(AbortSignal)),
    )
    await waitFor(() => expect(screen.queryByRole('region', { name: 'Điểm yếu cần luyện' })).not.toBeInTheDocument())
  })
  it('tells the learner when fast answers were left out of progress, and only then', async () => {
    vi.mocked(getExamResult).mockResolvedValue({ ...examReviewFixture, suspicious: true })
    const view = open()
    expect(await screen.findByRole('note')).toHaveTextContent(
      'Một số câu trả lời quá nhanh nên không được tính vào Tiến độ học tập và lịch ôn.',
    )
    view.unmount()
    vi.mocked(getExamResult).mockResolvedValue(examReviewFixture)
    open()
    expect(await screen.findByText('Điểm trọng số: 2/5 (40%)')).toBeVisible()
    expect(screen.queryByRole('note')).not.toBeInTheDocument()
  })
  it('shows typed answers as typed and ordered answers as the sentence they form', async () => {
    const [first] = examReviewFixture.items
    vi.mocked(getExamResult).mockResolvedValue({
      ...examReviewFixture,
      items: [
        { ...first!, no: 1, stem: 'Câu điền chữ', result: 'WRONG', options: null, yourAnswer: '在', correctKey: '再' },
        {
          ...first!,
          no: 2,
          stem: 'Câu sắp xếp',
          result: 'WRONG',
          options: [
            { key: 'A', text: '我' },
            { key: 'B', text: '喜欢' },
            { key: 'C', text: '茶' },
          ],
          yourAnswer: 'BAC',
          correctKey: 'ABC',
        },
      ],
    })
    open()
    expect(await screen.findByText('Câu trả lời của bạn: 在')).toBeVisible()
    expect(screen.getByText('Đáp án đúng: 再')).toBeVisible()
    expect(screen.getByText('Câu trả lời của bạn: 喜欢我茶')).toBeVisible()
    expect(screen.getByText('Đáp án đúng: 我喜欢茶')).toBeVisible()
  })
  it('shows the photos of the attempt instead of emoji, and emoji for attempts without photos', async () => {
    const [first] = examReviewFixture.items
    const options = [
      { key: 'A', text: '🐱', imageUrl: 'https://img.test/cat.jpg' },
      { key: 'B', text: '🐶', imageUrl: 'https://img.test/dog.jpg' },
    ]
    vi.mocked(getExamResult).mockResolvedValue({
      ...examReviewFixture,
      items: [
        { ...first!, no: 1, stem: '我的猫很漂亮。', result: 'WRONG', options, yourAnswer: 'B', correctKey: 'A' },
        { ...first!, no: 2, stem: '🍎\n这是苹果。', imageUrl: 'https://img.test/apple.jpg' },
        {
          ...first!,
          no: 3,
          stem: '🍎 这是苹果吗？',
          options: options.map(({ key, text }) => ({ key, text })),
          yourAnswer: 'A',
          correctKey: 'A',
        },
      ],
    })
    open()
    const withPhotos = await screen.findByRole('article', { name: 'Câu 1' })
    expect(within(withPhotos).getByRole('img', { name: 'Hình B' })).toHaveAttribute('src', 'https://img.test/dog.jpg')
    expect(within(withPhotos).getByRole('img', { name: 'Hình A' })).toHaveAttribute('src', 'https://img.test/cat.jpg')
    expect(withPhotos).not.toHaveTextContent(/🐱|🐶/u)
    const stemPhoto = screen.getByRole('article', { name: 'Câu 2' })
    expect(within(stemPhoto).getByRole('img', { name: 'Hình của câu 2' })).toBeVisible()
    expect(stemPhoto).toHaveTextContent('这是苹果。')
    expect(stemPhoto).not.toHaveTextContent('🍎')
    const old = screen.getByRole('article', { name: 'Câu 3' })
    expect(old).toHaveTextContent('🍎 这是苹果吗？')
    expect(old).toHaveTextContent('Đáp án đúng: A. 🐱')
  })
  it('converts an HSK-format paper to the HSK scale with its pass mark', async () => {
    vi.mocked(getExamResult).mockResolvedValue({
      ...examReviewFixture,
      exam: { ...examReviewFixture.exam, hskLevel: 1 },
      bySection: [
        { index: 1, name: 'Nghe', score: 14, maxScore: 20 },
        { index: 2, name: 'Đọc', score: 10, maxScore: 20 },
      ],
    })
    open()
    expect(await screen.findByText(/Quy đổi thang HSK/)).toHaveTextContent(
      'Quy đổi thang HSK: 120/200 · Đạt mức đỗ HSK 1 (từ 120 điểm)',
    )
  })
  it('loads weak points after the main result and links each KID to targeted practice', async () => {
    let resolveResult!: (value: typeof examReviewFixture) => void
    vi.mocked(getExamResult).mockReturnValue(new Promise((resolve) => { resolveResult = resolve }))
    vi.mocked(getExamWeakPoints).mockResolvedValue([
      { kid: 'NP1-101', nameVi: 'Trật tự từ', mastery: 0, state: 'notyet' },
      { kid: 'TV1-102', nameVi: 'Từ chỉ thời gian', mastery: 20, state: null },
    ])
    open()
    expect(getExamWeakPoints).not.toHaveBeenCalled()
    resolveResult(examReviewFixture)
    const region = await screen.findByRole('region', { name: 'Điểm yếu cần luyện' })
    expect(await within(region).findByText(/Trật tự từ.*0%/)).toBeVisible()
    expect(within(region).getAllByRole('link', { name: 'Luyện nút này' }).map((link) => link.getAttribute('href')))
      .toEqual(['/learn/practice/targeted?kid=NP1-101', '/learn/practice/targeted?kid=TV1-102'])
  })
  it('keeps the result visible during loading and retries only the weak points request', async () => {
    let rejectPoints!: (reason: Error) => void
    vi.mocked(getExamWeakPoints).mockReturnValueOnce(new Promise((_, reject) => { rejectPoints = reject }))
    open()
    expect(await screen.findByText('Đang tải điểm yếu…')).toBeVisible()
    expect(screen.getByText('Điểm trọng số: 2/5 (40%)')).toBeVisible()
    await waitFor(() => expect(getExamWeakPoints).toHaveBeenCalledOnce())
    rejectPoints(new Error('fixture'))
    expect(await screen.findByRole('alert')).toHaveTextContent('Không thể tải điểm yếu.')
    await userEvent.click(screen.getByRole('button', { name: 'Thử lại' }))
    await waitFor(() => expect(screen.queryByRole('region', { name: 'Điểm yếu cần luyện' })).not.toBeInTheDocument())
    expect(getExamResult).toHaveBeenCalledTimes(1)
    expect(getExamWeakPoints).toHaveBeenCalledTimes(2)
  })
  it('does not request weak points if the main result fails', async () => {
    vi.mocked(getExamResult).mockRejectedValue(new Error('fixture'))
    open()
    expect(await screen.findByRole('alert')).toBeVisible()
    expect(getExamWeakPoints).not.toHaveBeenCalled()
  })
  it('aborts weak points when the learner navigates to another attempt', async () => {
    vi.mocked(getExamWeakPoints).mockImplementationOnce(() => new Promise(() => undefined))
    render(
      <MemoryRouter initialEntries={['/learn/exams/results/5101']}>
        <Link to="/learn/exams/results/5102">Lượt khác</Link>
        <Routes><Route path="/learn/exams/results/:sessionId" element={<Scr022ResultRoute />} /></Routes>
      </MemoryRouter>,
    )
    expect(await screen.findByText('Đang tải điểm yếu…')).toBeVisible()
    const signal = vi.mocked(getExamWeakPoints).mock.calls[0]?.[1]
    await userEvent.click(screen.getByRole('link', { name: 'Lượt khác' }))
    await waitFor(() => expect(getExamWeakPoints).toHaveBeenLastCalledWith(5102, expect.any(AbortSignal)))
    expect(signal?.aborted).toBe(true)
  })
  it('filters wrong and blank separately, shows answers and links only where a KID exists', async () => {
    const user = userEvent.setup()
    open()
    const filters = await screen.findByRole('group', { name: 'Lọc câu hỏi' })
    expect(screen.getAllByRole('article')).toHaveLength(3)
    await user.click(within(filters).getByRole('button', { name: 'Sai' }))
    const wrong = screen.getByRole('article', { name: 'Câu 2' })
    expect(within(wrong).getByText('Câu 2 · Sai')).toBeVisible()
    expect(within(wrong).getByText('Đáp án đúng: A. Phương án một')).toBeVisible()
    expect(within(wrong).getByRole('link', { name: 'Luyện nút này' })).toHaveAttribute(
      'href',
      '/learn/practice/targeted?kid=NP1-101',
    )
    expect(screen.queryByRole('article', { name: 'Câu 3' })).not.toBeInTheDocument()
    await user.click(within(filters).getByRole('button', { name: 'Bỏ trống' }))
    const blank = screen.getByRole('article', { name: 'Câu 3' })
    expect(within(blank).getByText('Câu 3 · Bỏ trống')).toBeVisible()
    expect(within(blank).getByText('Lời giải đang được cập nhật')).toBeVisible()
    expect(within(blank).queryByRole('link')).not.toBeInTheDocument()
    expect(screen.queryByRole('article', { name: 'Câu 2' })).not.toBeInTheDocument()
    const group = screen.getByRole('region', { name: 'Câu sai theo KID' })
    expect(within(group).getByRole('link')).toHaveAttribute(
      'href',
      '/learn/practice/targeted?kid=NP1-101',
    )
  })
  it('shows the previous score when available', async () => {
    vi.mocked(getExamResult).mockResolvedValue({
      ...examReviewFixture,
      previous: {
        score: 1,
        maxScore: 5,
        percent: 20,
        submittedAt: '2026-11-03T00:00:00Z',
      },
    })
    open()
    expect(await screen.findByText('Lần trước: 1/5 (20%)')).toBeVisible()
  })
  it.each(['x', '0', '-1', '1.2', '1e2'])('rejects invalid sessionId %s without loading', (id) => {
    open(id)
    expect(screen.getByRole('alert')).toHaveTextContent('Không tìm thấy kết quả')
    expect(getExamResult).not.toHaveBeenCalled()
    expect(getExamWeakPoints).not.toHaveBeenCalled()
  })
})
