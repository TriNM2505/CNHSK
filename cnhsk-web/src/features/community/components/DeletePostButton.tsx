import { useState } from 'react'

import { Button } from '@/shared/ui/Button'
import { FormField, Textarea } from '@/shared/ui/FormField'

import { deletePostAsModerator } from '../api/moderation'
import { deletePost } from '../api/posts'
import { validateText } from '../interaction-validation'
import { useSessionAction } from '../use-session-action'
import { InteractionError } from './InteractionError'

export type DeletePostButtonProps = {
  onDeleted: () => void
  /** The viewer wrote the post; otherwise they delete it as a moderator and must say why. */
  own: boolean
  postId: number
}

/** "Xoá bài" with its confirmation; the reason is sent to the author of a post a moderator deletes. */
export function DeletePostButton({ onDeleted, own, postId }: DeletePostButtonProps) {
  const [open, setOpen] = useState(false)
  const [reason, setReason] = useState('')
  const [attempted, setAttempted] = useState(false)
  const [error, setError] = useState<unknown>()
  const action = useSessionAction<void>()
  const reasonError = own ? undefined : validateText(reason, 1000)

  if (!open) {
    return (
      <Button className="text-danger" onClick={() => setOpen(true)} size="sm" type="button" variant="ghost">
        Xoá bài
      </Button>
    )
  }

  const confirm = () => {
    setAttempted(true)
    if (reasonError) return
    setError(undefined)
    action.run(
      () => (own ? deletePost(postId) : deletePostAsModerator(postId, { reason: reason.trim() })),
      onDeleted,
      setError,
    )
  }

  return (
    <section
      aria-label="Xác nhận xoá bài viết"
      className="mt-3 w-full space-y-3 rounded-sm border border-danger bg-danger-bg p-4"
    >
      <p className="text-body-sm font-semibold text-ink">
        Xoá bài viết này? Bài sẽ không còn hiện trên cộng đồng và không khôi phục được trên web.
      </p>
      {own ? null : (
        <FormField
          error={attempted ? reasonError : undefined}
          hint="Tác giả sẽ thấy lý do này trong thông báo."
          htmlFor={`delete-post-reason-${postId}`}
          label="Lý do xoá"
          required
        >
          <Textarea
            disabled={action.busy}
            id={`delete-post-reason-${postId}`}
            onChange={(event) => setReason(event.target.value)}
            value={reason}
          />
        </FormField>
      )}
      <InteractionError error={error} />
      <div className="flex flex-wrap gap-3">
        <Button disabled={action.busy} onClick={confirm} type="button" variant="danger">
          Xác nhận xoá bài
        </Button>
        <Button disabled={action.busy} onClick={() => setOpen(false)} type="button" variant="outline">
          Huỷ
        </Button>
      </div>
    </section>
  )
}
