ALTER TABLE topic ADD COLUMN code VARCHAR(80);
UPDATE topic SET code='TOPIC_'||upper(substr(md5(id::text),1,12)) WHERE code IS NULL;
ALTER TABLE topic ALTER COLUMN code SET NOT NULL;
ALTER TABLE topic ADD CONSTRAINT topic_subtest_code_key UNIQUE(subtest_id,code);
ALTER TABLE topic ADD CONSTRAINT topic_code_format_check CHECK(code ~ '^[A-Z][A-Z0-9_]{1,79}$');

CREATE FUNCTION assign_topic_code() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.code IS NULL OR btrim(NEW.code)='' THEN
        NEW.code='TOPIC_'||upper(substr(md5(NEW.id::text),1,12));
    ELSE
        NEW.code=upper(btrim(NEW.code));
    END IF;
    RETURN NEW;
END; $$;
CREATE TRIGGER topic_code_default
BEFORE INSERT OR UPDATE OF code ON topic
FOR EACH ROW EXECUTE FUNCTION assign_topic_code();

ALTER TABLE workbook_template_version
    ADD COLUMN schema_version INTEGER NOT NULL DEFAULT 1 CHECK(schema_version IN (1,2)),
    ADD COLUMN metadata JSONB NOT NULL DEFAULT '{}'::jsonb CHECK(jsonb_typeof(metadata)='object');

INSERT INTO workbook_template_version(id,template_id,version,status,headers,schema_version,metadata)
SELECT gen_random_uuid(),t.id,max(v.version)+1,'DRAFT',
       '["question_code","topic_code","question_type","question_text","option_a","option_b","option_c","option_d","option_e","answer_payload","numeric_tolerance","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image"]'::jsonb,
       2,jsonb_build_object('format','UNIVERSAL_QUESTION_TEMPLATE')
FROM workbook_template t JOIN workbook_template_version v ON v.template_id=t.id
GROUP BY t.id;

INSERT INTO workbook_template_sheet(version_id,position,sheet_name,subtest_id)
SELECT newv.id,s.position,s.sheet_name,s.subtest_id
FROM workbook_template_version newv
JOIN LATERAL (
    SELECT old.id FROM workbook_template_version old
    WHERE old.template_id=newv.template_id AND old.id<>newv.id
    ORDER BY old.version DESC LIMIT 1
) previous ON true
JOIN workbook_template_sheet s ON s.version_id=previous.id
WHERE newv.schema_version=2;

UPDATE workbook_template_version SET status='PUBLISHED'
WHERE schema_version=2 AND status='DRAFT';

CREATE TABLE question_publishing_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    metric_name VARCHAR(80) NOT NULL,
    dimensions JSONB NOT NULL DEFAULT '{}'::jsonb,
    quantity BIGINT NOT NULL DEFAULT 1 CHECK(quantity>0),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX question_publishing_metric_name_time_idx
    ON question_publishing_metric(metric_name,occurred_at DESC);

