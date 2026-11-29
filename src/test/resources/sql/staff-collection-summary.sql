-- Disposable migrated database only. Fixtures are rolled back.
BEGIN;
DO $$
DECLARE actor UUID=gen_random_uuid(); category UUID=gen_random_uuid(); exam UUID=gen_random_uuid();
 sub UUID=gen_random_uuid(); batch UUID=gen_random_uuid(); file UUID=gen_random_uuid();
 c_invalid UUID=gen_random_uuid(); c_ready UUID=gen_random_uuid(); c_saved UUID=gen_random_uuid();
 master UUID=gen_random_uuid(); published UUID=gen_random_uuid(); draft UUID=gen_random_uuid();
 next_batch UUID=gen_random_uuid(); snapshot TEXT; summary RECORD;
BEGIN
 INSERT INTO app_user(id,email,email_canonical,password_hash,display_name)
 VALUES(actor,actor||'@test.invalid',actor||'@test.invalid','test-only','Collection regression');
 INSERT INTO exam_category(id,code,name) VALUES(category,category::text,'Collection regression');
 INSERT INTO exam_type(id,category_id,code,name) VALUES(exam,category,'TEST','Collection regression');
 INSERT INTO subtest(id,exam_type_id,code,name) VALUES(sub,exam,'TEST','Collection regression');
 INSERT INTO stored_file(id,relative_path,sha256,size_bytes,mime_type,uploaded_by,purpose)
 VALUES(file,file::text,repeat('0',64),0,'application/pdf',actor,'IMPORT_SOURCE');
 INSERT INTO import_batch(id,file_id,uploader_id,status,subtest_id) VALUES(batch,file,actor,'READY',sub);
 INSERT INTO import_candidate(id,batch_id,source_page,source_item_no,extracted_content,validation_errors)
 VALUES(c_invalid,batch,1,1,'{}','["MISSING_KEY"]'),(c_ready,batch,1,2,'{}','[]'),(c_saved,batch,1,3,'{}','[]');
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.invalid_unsaved_count=1 AND summary.valid_unsaved_count=2 AND summary.saved_count=0,'Unsaved counts incorrect';
 RAISE LOG 'PASS: independent valid/invalid unsaved counts';
 INSERT INTO question(id,subtest_id,code,candidate_id) VALUES(master,sub,master::text,c_saved);
 INSERT INTO question_version(id,question_id,version,stem,explanation,status)
 VALUES(published,master,1,'{"text":"Regression"}','Regression','DRAFT');
 INSERT INTO question_option(id,question_version_id,option_code,content,original_position,correct_key,score_weight)
 VALUES(gen_random_uuid(),published,'A','{"text":"A"}',1,true,1),(gen_random_uuid(),published,'B','{"text":"B"}',2,false,0);
 UPDATE import_candidate SET resolved_question_id=master,resolved_version_id=published WHERE id=c_saved;
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.draft_count=1 AND summary.published_count=0 AND summary.valid_unsaved_count=1 AND summary.saved_count=1,'Draft or dedup counts incorrect';
 RAISE LOG 'PASS: saved master counted once and excluded from ready';
 UPDATE question_version SET status='PUBLISHED' WHERE id=published;
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.draft_count=0 AND summary.published_count=1 AND summary.pool_eligible_count=1,'Published counts incorrect';
 RAISE LOG 'PASS: draft to published transition';
 INSERT INTO question_version(id,question_id,version,stem,explanation,status)
 VALUES(draft,master,2,'{"text":"Edited regression"}','Regression','DRAFT');
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.draft_count=1 AND summary.published_count=0 AND summary.pool_eligible_count=1,'Latest draft confused with older published pool';
 snapshot=summary.snapshot_token;
 UPDATE question_version SET editor_revision=editor_revision+1 WHERE id=draft;
 ASSERT (SELECT snapshot_token<>snapshot FROM staff_upload_summary WHERE batch_id=batch),'Snapshot did not change after edit';
 RAISE LOG 'PASS: latest draft and active pool are distinct; edits change snapshot';
 UPDATE question SET withdrawn_at=now() WHERE id=master;
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.draft_count=0 AND summary.published_count=0 AND summary.pool_eligible_count=0,'Withdrawn master leaked into stage counts';
 UPDATE question SET withdrawn_at=NULL,archived_at=now() WHERE id=master;
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=batch;
 ASSERT summary.draft_count=0 AND summary.published_count=0 AND summary.pool_eligible_count=0,'Archived master leaked into stage counts';
 UPDATE question SET archived_at=NULL WHERE id=master;
 RAISE LOG 'PASS: withdrawn and archived questions excluded';
 INSERT INTO import_batch(id,file_id,uploader_id,status,subtest_id) VALUES(next_batch,file,actor,'READY',sub);
 INSERT INTO import_candidate(id,batch_id,source_page,source_item_no,extracted_content,resolved_question_id,resolved_version_id)
 VALUES(gen_random_uuid(),next_batch,1,1,'{}',master,published);
 SELECT * INTO summary FROM staff_upload_summary WHERE batch_id=next_batch;
 ASSERT summary.saved_count=1 AND summary.draft_count=1,'Re-import membership missing';
 ASSERT (SELECT count(*)=1 FROM staff_upload_question WHERE batch_id=batch AND question_id=master),'Original membership duplicated';
 RAISE LOG 'PASS: re-import and original collection membership';
END; $$;
ROLLBACK;
