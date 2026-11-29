CREATE TABLE workbook_template (
 id UUID PRIMARY KEY, exam_type_id UUID NOT NULL REFERENCES exam_type(id), code VARCHAR(80) NOT NULL,
 UNIQUE(exam_type_id,code)
);
CREATE TABLE workbook_template_version (
 id UUID PRIMARY KEY, template_id UUID NOT NULL REFERENCES workbook_template(id), version INTEGER NOT NULL CHECK(version>0),
 status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','PUBLISHED')),
 headers JSONB NOT NULL CHECK(jsonb_typeof(headers)='array'), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(template_id,version)
);
CREATE TABLE workbook_template_sheet (
 version_id UUID NOT NULL REFERENCES workbook_template_version(id), position INTEGER NOT NULL CHECK(position>=0),
 sheet_name VARCHAR(31) NOT NULL, subtest_id UUID NOT NULL REFERENCES subtest(id),
 PRIMARY KEY(version_id,position), UNIQUE(version_id,sheet_name), UNIQUE(version_id,subtest_id)
);
ALTER TABLE import_batch ADD COLUMN template_version_id UUID REFERENCES workbook_template_version(id);
CREATE TABLE import_candidate_asset (
 candidate_id UUID NOT NULL REFERENCES import_candidate(id), file_id UUID NOT NULL REFERENCES stored_file(id),
 target VARCHAR(16) NOT NULL CHECK(target IN ('STEM','OPTION','EXPLANATION')), option_code VARCHAR(1),
 position INTEGER NOT NULL CHECK(position>=0), PRIMARY KEY(candidate_id,file_id,target,position),
 CHECK((target='OPTION' AND option_code IN ('A','B','C','D','E')) OR (target<>'OPTION' AND option_code IS NULL))
);
ALTER TABLE question_asset ADD COLUMN target VARCHAR(16) NOT NULL DEFAULT 'STEM' CHECK(target IN ('STEM','OPTION','EXPLANATION'));
ALTER TABLE question_asset ADD COLUMN option_code VARCHAR(1);
ALTER TABLE question_asset ADD COLUMN position INTEGER NOT NULL DEFAULT 0 CHECK(position>=0);
ALTER TABLE question_asset ADD CONSTRAINT asset_option_target CHECK((target='OPTION' AND option_code IN ('A','B','C','D','E')) OR (target<>'OPTION' AND option_code IS NULL));
CREATE INDEX candidate_asset_file_idx ON import_candidate_asset(file_id);
CREATE FUNCTION guard_template_definition() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE vid UUID; state TEXT;
BEGIN
 IF TG_TABLE_NAME='workbook_template_version' THEN
  IF OLD.status='PUBLISHED' THEN RAISE EXCEPTION 'Published templates are immutable' USING ERRCODE='23514'; END IF;
 ELSE
  vid=CASE WHEN TG_OP='DELETE' THEN OLD.version_id ELSE NEW.version_id END;
  SELECT status INTO state FROM workbook_template_version WHERE id=vid FOR UPDATE;
  IF state='PUBLISHED' THEN RAISE EXCEPTION 'Published template sheets are immutable' USING ERRCODE='23514'; END IF;
  IF TG_OP='UPDATE' AND NEW.version_id<>OLD.version_id THEN RAISE EXCEPTION 'Template sheet identity is immutable' USING ERRCODE='23514'; END IF;
 END IF;
 IF TG_OP='DELETE' THEN RETURN OLD; END IF; RETURN NEW;
END; $$;
CREATE TRIGGER template_version_immutable BEFORE UPDATE OR DELETE ON workbook_template_version FOR EACH ROW EXECUTE FUNCTION guard_template_definition();
CREATE TRIGGER template_sheet_immutable BEFORE INSERT OR UPDATE OR DELETE ON workbook_template_sheet FOR EACH ROW EXECUTE FUNCTION guard_template_definition();
CREATE FUNCTION validate_template_scope() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NOT EXISTS(SELECT 1 FROM workbook_template_version v JOIN workbook_template t ON t.id=v.template_id
 JOIN subtest s ON s.exam_type_id=t.exam_type_id WHERE v.id=NEW.version_id AND s.id=NEW.subtest_id) THEN
 RAISE EXCEPTION 'Template sheet must match its exam type' USING ERRCODE='23514'; END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER template_sheet_scope BEFORE INSERT OR UPDATE ON workbook_template_sheet FOR EACH ROW EXECUTE FUNCTION validate_template_scope();
CREATE FUNCTION validate_template_publish() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE sheet_count INTEGER; last_position INTEGER;
BEGIN
 IF NEW.status='PUBLISHED' THEN
 SELECT count(*),max(position) INTO sheet_count,last_position FROM workbook_template_sheet WHERE version_id=NEW.id;
 IF sheet_count<1 OR sheet_count>30 OR last_position<>sheet_count-1 THEN
 RAISE EXCEPTION 'Published template requires 1 to 30 contiguous sheets' USING ERRCODE='23514'; END IF;
 END IF;
 RETURN NEW;
END; $$;
CREATE TRIGGER template_publish_guard BEFORE UPDATE OF status ON workbook_template_version FOR EACH ROW EXECUTE FUNCTION validate_template_publish();
CREATE FUNCTION guard_template_identity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'Template identity is immutable' USING ERRCODE='23514'; END; $$;
CREATE TRIGGER template_identity_guard BEFORE UPDATE ON workbook_template FOR EACH ROW EXECUTE FUNCTION guard_template_identity();
