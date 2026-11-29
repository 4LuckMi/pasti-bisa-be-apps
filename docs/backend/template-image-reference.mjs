export function extendTemplateImageReference({schemas,examples:e,add,existing}){
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
 e.QuestionImage={fileId:id(130),target:'STEM',optionCode:null,position:0};
 e.QuestionImageResponse={assetId:id(131),target:'STEM',optionCode:null,position:0,url:'/api/v1/users/current/attempts/'+id(6)+'/questions/1/assets/'+id(131)};
 for(const name of ['QuestionImage','QuestionImageResponse']){const prop=schemas[name].properties.optionCode;schemas[name].properties.optionCode={anyOf:[prop,{type:'null'}]};}
 e.QuestionContent.images=[];e.AttemptQuestionResponse.images=[];
 e.TemplateSheetDefinition={position:0,sheetName:'NUMERIK',subtestId:id(4),subtestName:'Penalaran Numerik'};
 e.TemplateVersion={id:id(120),examTypeId:id(25),version:1,status:'PUBLISHED',headers:['question_code','topic_id','question_text','option_a','option_b','option_c','option_d','option_e','correct_answer','explanation','difficulty','shuffle_allowed','weight_a','weight_b','weight_c','weight_d','weight_e','question_image','explanation_image'],sheets:[e.TemplateSheetDefinition]};
 e.WorkbookMetadata={examTypeId:id(25),templateVersionId:id(120),sourceYear:2026,sourceTitle:'UTBK 2026 Paket A',usageScope:'PRACTICE'};
 e.WorkbookImport.templateVersionId=id(120);
 const prop=schemas.WorkbookImport.properties.templateVersionId;schemas.WorkbookImport.properties.templateVersionId={anyOf:[prop,{type:'null'}]};
 const group='Template otomatis dan gambar soal';
 add('get','/api/v1/staff/workbook-templates','Template resmi per jenis ujian',group,'staff','TemplateVersion','Query examTypeId wajib. Versi pertama dibekukan dari kode subtes aktif, urutan kode alfabetis. Perubahan taxonomy tidak mengubah versi yang sudah terbit. Daftar diurutkan versi terbaru.',{array:true});
 add('get','/api/v1/staff/workbook-templates/{id}','Detail template terversi',group,'staff','TemplateVersion','Nama, posisi sheet, header dan subtes ditetapkan backend. Versi terbit immutable.');
 add('get','/api/v1/staff/workbook-templates/{id}/download','Unduh template resmi',group,'staff',null,'File XLSX dengan sheet/urutan/header resmi. Dapat diisi dengan teks dan gambar PNG/JPEG yang ditempel pada sel di baris soal.',{binary:true,mime:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'});
 add('get','/api/v1/staff/assets/{id}','Gambar kandidat dan master privat',group,'staff',null,'ID adalah fileId pada QuestionContent.images. Hanya raster PNG/JPEG privat purpose QUESTION_ASSET. File sumber atau ID tidak dikenal tidak dapat dibaca melalui endpoint ini.',{binary:true,mime:'image/png'});
 const upload=existing.find(x=>x.path==='/api/v1/staff/workbook-imports'&&x.method==='post');
 upload.description='Upload multipart file + metadata JSON. Alur utama: examTypeId, templateVersionId, sourceYear, sourceTitle, usageScope. Backend membuat/memakai sumber sesuai identitas dan memetakan sheet otomatis. Nama dan urutan wajib sesuai template. Untuk revisi, questionSetId opsional dengan metadata yang sama; sheets tidak boleh dikirim bersama templateVersionId. Kontrak legacy questionSetId+sheets masih tersedia. XLSX dan XLSM asli diterima; VBA tidak dijalankan, formula tidak dievaluasi. PNG/JPEG anchored disimpan privat, ditautkan ke baris/STEM/OPTION/EXPLANATION. Gambar/opsi tidak ditebak dari isi gambar. Multi-jawaban dan benar-salah ditandai invalid, bukan dipaksa MCQ.';
 upload.errors=['400 INVALID_UPLOAD_METADATA / AMBIGUOUS_UPLOAD / SOURCE_METADATA_MISMATCH','400 IMAGE_FORMAT / INVALID_IMAGE / IMAGE_ANCHOR_INVALID / ORPHAN_IMAGE','409 INVALID_CONTENT_SCOPE','413 FILE_TOO_LARGE'];
 const q=existing.find(x=>x.path==='/api/v1/users/current/attempts/{attemptId}/questions/{position}');if(q)q.description+=' images berisi assetId, target, optionCode, position dan URL privat; stem/option.content juga menyertakan assetIds untuk kompatibilitas. Gambar pembahasan tidak dikirim sebelum scoring selesai.';
 for(const ep of existing.filter(x=>x.path.includes('/assets/')))ep.description+=' Gambar pembahasan pada sesi siswa hanya dapat dibaca setelah score_run tersedia; kepemilikan attempt selalu diperiksa.';
}
