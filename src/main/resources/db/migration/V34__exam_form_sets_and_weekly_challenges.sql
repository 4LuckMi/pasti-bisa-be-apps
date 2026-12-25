CREATE TABLE exam_form_set (
    id UUID PRIMARY KEY,
    blueprint_version_id UUID NOT NULL REFERENCES blueprint_version(id) ON DELETE RESTRICT,
    delivery_mode VARCHAR(32) NOT NULL CHECK (delivery_mode IN ('FIXED_FORM','BALANCED_VARIANTS')),
    variant_count INTEGER NOT NULL CHECK (variant_count BETWEEN 1 AND 20),
    composition_signature VARCHAR(64) NOT NULL,
    generation_seed VARCHAR(120) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED')),
    created_by UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ,
    UNIQUE (blueprint_version_id, generation_seed),
    UNIQUE (id, blueprint_version_id),
    CHECK ((delivery_mode='FIXED_FORM' AND variant_count=1) OR delivery_mode='BALANCED_VARIANTS')
);

ALTER TABLE exam_form
    ADD COLUMN form_set_id UUID REFERENCES exam_form_set(id) ON DELETE RESTRICT,
    ADD COLUMN variant_number INTEGER CHECK (variant_number BETWEEN 1 AND 20),
    ADD COLUMN composition_signature VARCHAR(64);

ALTER TABLE exam_form_item
    ADD COLUMN option_order JSONB NOT NULL DEFAULT '[]'::jsonb CHECK(jsonb_typeof(option_order)='array');

ALTER TABLE exam_form ADD CONSTRAINT exam_form_set_blueprint_fk
    FOREIGN KEY (form_set_id, blueprint_version_id)
    REFERENCES exam_form_set(id, blueprint_version_id) ON DELETE RESTRICT;

CREATE UNIQUE INDEX exam_form_set_variant_idx
    ON exam_form(form_set_id, variant_number) WHERE form_set_id IS NOT NULL;

CREATE FUNCTION guard_exam_form_set() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP IN ('UPDATE','DELETE') AND OLD.status='PUBLISHED' THEN
        RAISE EXCEPTION 'Published form sets are immutable' USING ERRCODE='23514';
    END IF;
    IF TG_OP='UPDATE' AND (
        NEW.blueprint_version_id<>OLD.blueprint_version_id
        OR NEW.delivery_mode<>OLD.delivery_mode
        OR NEW.variant_count<>OLD.variant_count
        OR NEW.composition_signature<>OLD.composition_signature
        OR NEW.generation_seed<>OLD.generation_seed
        OR NEW.created_by<>OLD.created_by
        OR NEW.created_at<>OLD.created_at
    ) THEN
        RAISE EXCEPTION 'Form set definition is immutable' USING ERRCODE='23514';
    END IF;
    IF TG_OP='DELETE' THEN RETURN OLD; END IF;
    RETURN NEW;
END; $$;

CREATE TRIGGER exam_form_set_guard
BEFORE UPDATE OR DELETE ON exam_form_set
FOR EACH ROW EXECUTE FUNCTION guard_exam_form_set();

CREATE FUNCTION validate_generated_exam_form_item() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM exam_form WHERE id=NEW.form_id AND form_set_id IS NOT NULL)
       AND NOT EXISTS (
           SELECT 1 FROM distributable_question_pool
           WHERE version_id=NEW.question_version_id
       ) THEN
        RAISE EXCEPTION 'Generated forms may only use approved release questions' USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END; $$;

CREATE TRIGGER generated_exam_form_item_release_guard
BEFORE INSERT OR UPDATE OF form_id,question_version_id ON exam_form_item
FOR EACH ROW EXECUTE FUNCTION validate_generated_exam_form_item();

ALTER TABLE leaderboard_cohort
    DROP CONSTRAINT IF EXISTS leaderboard_cohort_cohort_type_check;
ALTER TABLE leaderboard_cohort
    ADD CONSTRAINT leaderboard_cohort_cohort_type_check
    CHECK (cohort_type IN ('EVENT','WEEKLY_PERFORMANCE','WEEKLY_CHALLENGE'));
ALTER TABLE leaderboard_cohort
    ADD COLUMN form_set_id UUID REFERENCES exam_form_set(id) ON DELETE RESTRICT;

CREATE TABLE leaderboard_form_assignment (
    cohort_id UUID NOT NULL REFERENCES leaderboard_cohort(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    form_id UUID NOT NULL REFERENCES exam_form(id) ON DELETE RESTRICT,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (cohort_id, user_id)
);
CREATE INDEX leaderboard_form_assignment_form_idx
    ON leaderboard_form_assignment(cohort_id, form_id);

CREATE FUNCTION validate_competitive_cohort_forms() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE mode_value TEXT; first_form UUID;
BEGIN
    IF NEW.cohort_type='EVENT' THEN
        IF NEW.form_id IS NULL THEN
            RAISE EXCEPTION 'Official events require one fixed form' USING ERRCODE='23514';
        END IF;
        IF NEW.form_set_id IS NOT NULL THEN
            SELECT delivery_mode INTO mode_value FROM exam_form_set WHERE id=NEW.form_set_id AND status='PUBLISHED';
            IF mode_value IS DISTINCT FROM 'FIXED_FORM' THEN
                RAISE EXCEPTION 'Official events require a published fixed form set' USING ERRCODE='23514';
            END IF;
        END IF;
    ELSIF NEW.cohort_type='WEEKLY_CHALLENGE' THEN
        SELECT delivery_mode INTO mode_value FROM exam_form_set WHERE id=NEW.form_set_id AND status='PUBLISHED';
        IF mode_value IS DISTINCT FROM 'BALANCED_VARIANTS' THEN
            RAISE EXCEPTION 'Weekly challenges require published balanced variants' USING ERRCODE='23514';
        END IF;
        SELECT id INTO first_form FROM exam_form
        WHERE form_set_id=NEW.form_set_id ORDER BY variant_number LIMIT 1;
        IF first_form IS NULL OR NEW.form_id<>first_form THEN
            RAISE EXCEPTION 'Weekly challenge primary form must be the first form-set variant' USING ERRCODE='23514';
        END IF;
    END IF;
    RETURN NEW;
END; $$;

CREATE TRIGGER competitive_cohort_form_guard
BEFORE INSERT OR UPDATE OF cohort_type,form_id,form_set_id ON leaderboard_cohort
FOR EACH ROW EXECUTE FUNCTION validate_competitive_cohort_forms();

