ALTER TABLE question_set
    ADD COLUMN revision BIGINT NOT NULL DEFAULT 0 CHECK (revision >= 0);

CREATE FUNCTION bump_question_set_revision() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.revision = OLD.revision + 1;
    RETURN NEW;
END; $$;

CREATE TRIGGER question_set_revision_guard
BEFORE UPDATE ON question_set
FOR EACH ROW EXECUTE FUNCTION bump_question_set_revision();
