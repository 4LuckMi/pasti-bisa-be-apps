-- One membership definition for collection tabs, summaries and re-imports.
CREATE VIEW staff_upload_question AS
SELECT c.batch_id,q.id AS question_id FROM question q JOIN import_candidate c ON c.id=q.candidate_id
UNION
SELECT c.batch_id,c.resolved_question_id FROM import_candidate c WHERE c.resolved_question_id IS NOT NULL;

CREATE VIEW staff_upload_summary AS
SELECT b.id AS batch_id,
 coalesce(c.invalid_unsaved_count,0) AS invalid_unsaved_count,coalesce(c.valid_unsaved_count,0) AS valid_unsaved_count,
 coalesce(q.draft_count,0) AS draft_count,coalesce(q.published_count,0) AS published_count,
 coalesce(q.saved_count,0) AS saved_count,coalesce(q.pool_eligible_count,0) AS pool_eligible_count,
 md5(b.revision::text||':'||coalesce(q.state_token,'')||':'||coalesce(q.pool_eligible_count,0)::text) AS snapshot_token
FROM import_batch b
LEFT JOIN LATERAL (
 SELECT count(*) FILTER(WHERE resolved_question_id IS NULL AND validation_errors<>'[]'::jsonb) AS invalid_unsaved_count,
        count(*) FILTER(WHERE resolved_question_id IS NULL AND validation_errors='[]'::jsonb) AS valid_unsaved_count
 FROM import_candidate WHERE batch_id=b.id
) c ON true
LEFT JOIN LATERAL (
 SELECT count(*) AS saved_count,
 count(*) FILTER(WHERE master.archived_at IS NULL AND master.withdrawn_at IS NULL AND v.status='DRAFT') AS draft_count,
 count(*) FILTER(WHERE master.archived_at IS NULL AND master.withdrawn_at IS NULL AND v.status='PUBLISHED') AS published_count,
 count(*) FILTER(WHERE EXISTS(SELECT 1 FROM published_question_pool pool WHERE pool.question_id=master.id)) AS pool_eligible_count,
 string_agg(master.id::text||':'||v.id::text||':'||v.editor_revision::text||':'||v.status||':'||master.publication_revision::text
   ||':'||coalesce(master.archived_at::text,'')||':'||coalesce(master.withdrawn_at::text,''),'|' ORDER BY master.id) AS state_token
 FROM staff_upload_question linked JOIN question master ON master.id=linked.question_id
 JOIN LATERAL(SELECT * FROM question_version WHERE question_id=master.id ORDER BY version DESC LIMIT 1) v ON true
 WHERE linked.batch_id=b.id
) q ON true;
