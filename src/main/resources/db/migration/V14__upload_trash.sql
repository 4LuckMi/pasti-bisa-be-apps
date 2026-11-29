ALTER TABLE import_batch ADD COLUMN deleted_at TIMESTAMPTZ,
 ADD COLUMN deleted_by UUID REFERENCES app_user(id), ADD COLUMN delete_reason VARCHAR(500),
 ADD COLUMN revision BIGINT NOT NULL DEFAULT 0 CHECK(revision>=0),
 ADD CONSTRAINT import_trash_metadata CHECK ((deleted_at IS NULL AND deleted_by IS NULL AND delete_reason IS NULL)
 OR (deleted_at IS NOT NULL AND deleted_by IS NOT NULL AND length(trim(delete_reason)) BETWEEN 1 AND 500));
CREATE INDEX import_active_history_idx ON import_batch(created_at DESC,id DESC) WHERE deleted_at IS NULL;
CREATE INDEX import_trash_history_idx ON import_batch(deleted_at DESC,id DESC) WHERE deleted_at IS NOT NULL;
CREATE FUNCTION bump_import_revision() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.revision=OLD.revision+1; RETURN NEW; END; $$;
CREATE TRIGGER import_revision_guard BEFORE UPDATE ON import_batch FOR EACH ROW EXECUTE FUNCTION bump_import_revision();
