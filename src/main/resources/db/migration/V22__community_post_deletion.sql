-- Deleted posts keep their row, because report cases and the audit log still point to it.
-- They stay HIDDEN, so every public query already leaves them out.
ALTER TABLE community.posts
  ADD COLUMN deleted_at TIMESTAMPTZ,
  ADD COLUMN deleted_by BIGINT REFERENCES auth.users(id),
  ADD CONSTRAINT ck_post_deleted CHECK (
    (deleted_at IS NULL AND deleted_by IS NULL)
    OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL AND status = 'HIDDEN'));
