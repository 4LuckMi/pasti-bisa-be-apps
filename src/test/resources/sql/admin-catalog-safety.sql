BEGIN;
DO $$
DECLARE actor UUID=gen_random_uuid(); category UUID=gen_random_uuid(); exam UUID=gen_random_uuid();
 sub UUID=gen_random_uuid(); source UUID=gen_random_uuid(); master UUID=gen_random_uuid(); version_id UUID=gen_random_uuid();
 policy UUID=gen_random_uuid(); section UUID=gen_random_uuid(); release UUID=gen_random_uuid(); q UUID; qv UUID; preview BIGINT; stored BIGINT; stale BIGINT;
 i INT; automatic UUID=gen_random_uuid();
BEGIN
 INSERT INTO app_user(id,email,email_canonical,password_hash,display_name)
 VALUES(actor,actor||'@test.invalid',actor||'@test.invalid','test-only','Admin catalog regression');
 INSERT INTO exam_category(id,code,name) VALUES(category,category::text,'Admin regression');
 INSERT INTO exam_type(id,category_id,code,name) VALUES(exam,category,'TEST','Admin regression');
 INSERT INTO subtest(id,exam_type_id,code,name) VALUES(sub,exam,'TEST','Admin regression');
 INSERT INTO question_set(id,exam_type_id,code,source_year,title) VALUES(source,exam,source::text,2026,'Admin regression');
 FOR i IN 1..2 LOOP
  q=gen_random_uuid();qv=gen_random_uuid();
  INSERT INTO question(id,subtest_id,code) VALUES(q,sub,q::text);
  INSERT INTO question_set_item(question_set_id,question_id,exam_type_id,subtest_id,source_item_code) VALUES(source,q,exam,sub,'Q'||i);
  INSERT INTO question_version(id,question_id,version,stem,explanation,status,difficulty,source_year)
  VALUES(qv,q,1,'{"text":"Regression"}','Regression','DRAFT',CASE WHEN i=1 THEN 'EASY' ELSE 'MEDIUM' END,2026);
  INSERT INTO question_option(id,question_version_id,option_code,content,original_position,correct_key,score_weight)
  VALUES(gen_random_uuid(),qv,'A','{"text":"A"}',1,true,CASE WHEN i=1 THEN 1 ELSE 0 END),
        (gen_random_uuid(),qv,'B','{"text":"B"}',2,false,0);
  UPDATE question_version SET status='PUBLISHED' WHERE id=qv;
 END LOOP;
 INSERT INTO question_set_release(id,question_set_id,release_number,status,usage_scope,selection,requested_count,excluded_count,revision)
 VALUES(release,source,1,'DRAFT','BOTH','{"mode":"REGRESSION"}',2,0,0);
 INSERT INTO question_set_release_item(release_id,question_set_id,position,question_id,question_version_id,subtest_id,source_item_code,difficulty,answer_type)
 SELECT release,source,row_number() OVER(ORDER BY i.source_item_code),i.question_id,p.version_id,p.subtest_id,i.source_item_code,p.difficulty,p.answer_type
 FROM question_set_item i JOIN published_question_pool p ON p.question_id=i.question_id WHERE i.question_set_id=source;
 UPDATE question_set_release SET status='SUBMITTED',revision=1,submitted_at=now() WHERE id=release;
 UPDATE question_set_release SET status='APPROVED',revision=2,approved_at=now() WHERE id=release;
 INSERT INTO scoring_policy(id,code,version,method,rules,aggregation,scale,rounding,code_hash,status)
 VALUES(policy,policy::text,1,'BINARY','{"correctPoints":1}','SUM',100,'HALF_UP','test','ACTIVE');
 INSERT INTO blueprint(id,exam_type_id,code,title) VALUES(master,exam,master::text,'Admin regression');
 INSERT INTO blueprint_version(id,blueprint_id,version,duration_seconds,scoring_policy,scoring_policy_id)
 VALUES(version_id,master,1,600,'{}',policy);
 INSERT INTO blueprint_section(id,blueprint_version_id,subtest_id,position,item_count) VALUES(section,version_id,sub,1,2);
 INSERT INTO blueprint_section_source(section_id,question_set_id) VALUES(section,source);
 SELECT question_composition_available(sub,NULL,NULL,ARRAY[source],'[]','BINARY','TRYOUT') INTO preview;
 SELECT question_section_available(section) INTO stored;
 ASSERT preview=2 AND preview=stored,'Preview and stored eligibility differ';
 RAISE LOG 'PASS: preview and saved readiness share exact eligibility';
 ASSERT question_composition_available(sub,NULL,NULL,ARRAY[source],'[{"difficulty":"EASY","count":1},{"difficulty":"HARD","count":1}]','BINARY','TRYOUT')=1,'Difficulty quota shortage not detected';
 ASSERT question_composition_available(sub,NULL,2025,ARRAY[source],'[]','BINARY','TRYOUT')=0,'Source year filter ignored';
 ASSERT question_composition_available(sub,NULL,NULL,ARRAY[gen_random_uuid()],'[]','BINARY','TRYOUT')=0,'Source scope ignored';
 RAISE LOG 'PASS: quotas, year and source filters preserved';
 ASSERT question_composition_available(sub,NULL,NULL,ARRAY[source],'[]','OPTION_WEIGHT','TRYOUT')=1,'Weighted readiness ignored option weights';
 RAISE LOG 'PASS: weighted scoring eligibility';
 UPDATE question SET archived_at=now() WHERE id=q;
 ASSERT question_section_available(section)=1 AND question_composition_available(sub,NULL,NULL,ARRAY[source],'[]','BINARY','TRYOUT')=1,'Archived question still eligible';
 UPDATE question SET archived_at=NULL WHERE id=q;
 UPDATE question_set SET status='ARCHIVED' WHERE id=source;
 ASSERT question_section_available(section)=0 AND question_composition_available(sub,NULL,NULL,ARRAY[source],'[]','BINARY','TRYOUT')=0,'Archived source still eligible';
 UPDATE question_set SET status='ACTIVE' WHERE id=source;
 RAISE LOG 'PASS: archived masters and sources excluded consistently';
 UPDATE blueprint_version SET status='ACTIVE' WHERE id=version_id;
 UPDATE blueprint SET status='ACTIVE',active_version_id=version_id WHERE id=master;
 ASSERT (SELECT revision=1 FROM blueprint WHERE id=master),'Publish did not bump revision';
 UPDATE blueprint SET status='ARCHIVED' WHERE id=master AND revision=0;
 GET DIAGNOSTICS stale=ROW_COUNT;
 ASSERT stale=0 AND (SELECT status='ACTIVE' FROM blueprint WHERE id=master),'Stale status update overwrote publish';
 UPDATE blueprint SET status='ARCHIVED' WHERE id=master AND revision=1;
 ASSERT (SELECT revision=2 FROM blueprint WHERE id=master),'Status mutation did not bump revision';
 RAISE LOG 'PASS: package revision and stale update guard';
 INSERT INTO blueprint(id,exam_type_id,code,title,source_question_set_id) VALUES(automatic,exam,automatic::text,'Automatic source session',source);
 ASSERT (SELECT count(*)=1 FROM blueprint WHERE exam_type_id=exam AND mode='TRYOUT' AND source_question_set_id IS NULL),'Automatic session included in curated catalog';
 INSERT INTO admin_catalog_request(actor_id,request_key,request_hash,response) VALUES(actor,'replay-key',repeat('0',64),jsonb_build_object('id',master));
 BEGIN
  INSERT INTO admin_catalog_request(actor_id,request_key,request_hash,response) VALUES(actor,'replay-key',repeat('1',64),'{}');
  RAISE EXCEPTION 'Duplicate request key accepted';
 EXCEPTION WHEN unique_violation THEN NULL;
 END;
 ASSERT (SELECT response->>'id'=master::text FROM admin_catalog_request WHERE actor_id=actor AND request_key='replay-key'),'Original replay response was overwritten';
 RAISE LOG 'PASS: curated catalog and durable replay uniqueness';
END; $$;
ROLLBACK;
