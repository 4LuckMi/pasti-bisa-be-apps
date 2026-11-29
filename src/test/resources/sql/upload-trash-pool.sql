-- Run against a migrated disposable database. Every fixture is rolled back.
BEGIN;
DO $$
DECLARE actor UUID=gen_random_uuid(); category UUID=gen_random_uuid(); exam UUID=gen_random_uuid();
 sub UUID=gen_random_uuid(); source UUID=gen_random_uuid(); batch UUID; file UUID; candidate UUID;
 master UUID; version_id UUID; sheet UUID; format TEXT; original_link BOOLEAN;
BEGIN
 INSERT INTO app_user(id,email,email_canonical,password_hash,display_name)
 VALUES(actor,actor||'@test.invalid',actor||'@test.invalid','test-only','Trash pool regression');
 INSERT INTO exam_category(id,code,name) VALUES(category,category::text,'Trash regression');
 INSERT INTO exam_type(id,category_id,code,name) VALUES(exam,category,'TEST','Trash regression');
 INSERT INTO subtest(id,exam_type_id,code,name) VALUES(sub,exam,'TEST','Trash regression');
 INSERT INTO question_set(id,exam_type_id,code,source_year,title) VALUES(source,exam,source::text,2026,'Trash regression');
 FOREACH format IN ARRAY ARRAY['PDF','XLSX'] LOOP
  FOREACH original_link IN ARRAY ARRAY[true,false] LOOP
   batch=gen_random_uuid();file=gen_random_uuid();candidate=gen_random_uuid();master=gen_random_uuid();version_id=gen_random_uuid();sheet=gen_random_uuid();
   INSERT INTO stored_file(id,relative_path,sha256,size_bytes,mime_type,uploaded_by,purpose)
   VALUES(file,file::text,repeat('0',64),0,'application/octet-stream',actor,'IMPORT_SOURCE');
   INSERT INTO import_batch(id,file_id,uploader_id,status,input_format,question_set_id,source_year,mapping_hash,subtest_id)
   VALUES(batch,file,actor,'READY',format,CASE WHEN format='XLSX' THEN source END,2026,
     CASE WHEN format='XLSX' THEN repeat('0',64) END,CASE WHEN format='PDF' THEN sub END);
   IF format='XLSX' THEN
    INSERT INTO import_sheet(id,batch_id,subtest_id,sheet_name) VALUES(sheet,batch,sub,'TEST');
   END IF;
   INSERT INTO import_candidate(id,batch_id,source_page,source_item_no,extracted_content,sheet_id,source_row,source_item_code)
   VALUES(candidate,batch,CASE WHEN format='PDF' THEN 1 END,1,'{}',CASE WHEN format='XLSX' THEN sheet END,
     CASE WHEN format='XLSX' THEN 2 END,CASE WHEN format='XLSX' THEN 'Q1' END);
   INSERT INTO question(id,subtest_id,code,candidate_id)
   VALUES(master,sub,master::text,CASE WHEN original_link THEN candidate END);
   IF NOT original_link THEN UPDATE import_candidate SET resolved_question_id=master WHERE id=candidate; END IF;
   INSERT INTO question_version(id,question_id,version,stem,explanation,status)
   VALUES(version_id,master,1,'{"text":"Regression"}','Regression','DRAFT');
   INSERT INTO question_option(id,question_version_id,option_code,content,original_position,correct_key,score_weight)
   VALUES(gen_random_uuid(),version_id,'A','{"text":"A"}',1,true,1),
         (gen_random_uuid(),version_id,'B','{"text":"B"}',2,false,0);
   UPDATE question_version SET status='PUBLISHED' WHERE id=version_id;
   ASSERT EXISTS(SELECT 1 FROM published_question_pool WHERE question_id=master),'Published question missing before trash';
   UPDATE import_batch SET deleted_at=now(),deleted_by=actor,delete_reason='Regression' WHERE id=batch;
   ASSERT NOT EXISTS(SELECT 1 FROM published_question_pool WHERE question_id=master),'Trashed upload leaked into new pool';
   ASSERT EXISTS(SELECT 1 FROM question_version WHERE id=version_id AND status='PUBLISHED'),'Historical version was removed';
   UPDATE import_batch SET deleted_at=NULL,deleted_by=NULL,delete_reason=NULL WHERE id=batch;
   ASSERT EXISTS(SELECT 1 FROM published_question_pool WHERE question_id=master),'Restore did not reopen eligibility';
   RAISE LOG 'PASS: % original_link=%',format,original_link;
  END LOOP;
 END LOOP;
END; $$;
ROLLBACK;
