-- Fixed SNBT import order. Question type/scoring support is unchanged by this taxonomy setup.
DO $$
DECLARE category_uuid UUID; type_uuid UUID; template_uuid UUID; version_uuid UUID; next_version INTEGER;
BEGIN
 INSERT INTO exam_category(id,code,name) VALUES(md5('pastisiap:snbt:category')::uuid,'UTBK','UTBK') ON CONFLICT(code) DO NOTHING;
 SELECT id INTO category_uuid FROM exam_category WHERE code='UTBK';
 INSERT INTO exam_type(id,category_id,code,name) VALUES(md5('pastisiap:snbt:type')::uuid,category_uuid,'SNBT','UTBK-SNBT (7 Subtes)') ON CONFLICT(category_id,code) DO NOTHING;
 SELECT id INTO type_uuid FROM exam_type WHERE category_id=category_uuid AND code='SNBT';
 INSERT INTO subtest(id,exam_type_id,code,name)
 SELECT md5('pastisiap:snbt:subtest:'||code)::uuid,type_uuid,code,name FROM (VALUES
  ('PU','Penalaran Umum'),('PPU','Pengetahuan dan Pemahaman Umum'),('PBM','Pemahaman Bacaan dan Menulis'),
  ('PK','Pengetahuan Kuantitatif'),('LBI','Literasi dalam Bahasa Indonesia'),('LBE','Literasi dalam Bahasa Inggris'),('PM','Penalaran Matematika')
 ) definitions(code,name) ON CONFLICT(exam_type_id,code) DO NOTHING;
 INSERT INTO workbook_template(id,exam_type_id,code) VALUES(md5('pastisiap:snbt:template')::uuid,type_uuid,'STANDARD') ON CONFLICT(exam_type_id,code) DO NOTHING;
 SELECT id INTO template_uuid FROM workbook_template WHERE exam_type_id=type_uuid AND code='STANDARD';
 SELECT coalesce(max(version),0)+1 INTO next_version FROM workbook_template_version WHERE template_id=template_uuid;
 version_uuid=md5('pastisiap:snbt:template-version:'||next_version)::uuid;
 INSERT INTO workbook_template_version(id,template_id,version,headers) VALUES(version_uuid,template_uuid,next_version,
  '["question_code","topic_id","question_text","option_a","option_b","option_c","option_d","option_e","correct_answer","explanation","difficulty","shuffle_allowed","weight_a","weight_b","weight_c","weight_d","weight_e","question_image","explanation_image"]'::jsonb);
 INSERT INTO workbook_template_sheet(version_id,position,sheet_name,subtest_id)
 SELECT version_uuid,d.position,d.code,s.id FROM (VALUES(0,'PU'),(1,'PPU'),(2,'PBM'),(3,'PK'),(4,'LBI'),(5,'LBE'),(6,'PM')) d(position,code)
 JOIN subtest s ON s.exam_type_id=type_uuid AND s.code=d.code;
 UPDATE workbook_template_version SET status='PUBLISHED' WHERE id=version_uuid;
END; $$;
