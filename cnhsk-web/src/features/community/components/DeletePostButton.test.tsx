import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'

import { ApiError } from '@/shared/api'

import { deletePostAsModerator } from '../api/moderation'
import { deletePost } from '../api/posts'
import { DeletePostButton } from './DeletePostButton'

vi.mock('../api/posts', () => ({ deletePost: vi.fn() }))
vi.mock('../api/moderation', () => ({ deletePostAsModerator: vi.fn() }))

describe('DeletePostButton', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(deletePost).mockResolvedValue(undefined)
    vi.mocked(deletePostAsModerator).mockResolvedValue(undefined)
  })

  it('lets the author delete after confirming, without a reason', async () => {
    const onDeleted = vi.fn()
    render(<DeletePostButton onDeleted={onDeleted} own postId={42} />)
    fireEvent.click(screen.getByRole('button', { name: 'Xoá bài' }))
    expect(screen.queryByRole('textbox', { name: /Lý do xoá/ })).not.toBeInTheDocument()
    expect(deletePost).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xoá bài' }))
    await waitFor(() => expect(onDeleted).toHaveBeenCalledOnce())
    expect(deletePost).toHaveBeenCalledWith(42)
    expect(deletePostAsModerator).not.toHaveBeenCalled()
  })

  it('asks a moderator for a reason and sends it trimmed', async () => {
    const onDeleted = vi.fn()
    render(<DeletePostButton onDeleted={onDeleted} own={false} postId={7} />)
    fireEvent.click(screen.getByRole('button', { name: 'Xoá bài' }))
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xoá bài' }))
    expect(screen.getByRole('textbox', { name: /Lý do xoá/ })).toHaveAttribute('aria-invalid', 'true')
    expect(deletePostAsModerator).not.toHaveBeenCalled()
    fireEvent.change(screen.getByRole('textbox', { name: /Lý do xoá/ }), { target: { value: '  Quảng cáo  ' } })
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xoá bài' }))
    await waitFor(() => expect(onDeleted).toHaveBeenCalledOnce())
    expect(deletePostAsModerator).toHaveBeenCalledWith(7, { reason: 'Quảng cáo' })
  })

  it('keeps the dialog open and shows the error when deleting fails, and can be cancelled', async () => {
    vi.mocked(deletePost).mockRejectedValue(new ApiError({ status: 403, errorCode: 'FORBIDDEN', message: 'Không có quyền' }))
    const onDeleted = vi.fn()
    render(<DeletePostButton onDeleted={onDeleted} own postId={42} />)
    fireEvent.click(screen.getByRole('button', { name: 'Xoá bài' }))
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xoá bài' }))
    expect(await screen.findByText(/FORBIDDEN|Không có quyền/)).toBeVisible()
    expect(onDeleted).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Huỷ' }))
    expect(screen.getByRole('button', { name: 'Xoá bài' })).toBeVisible()
  })
})
