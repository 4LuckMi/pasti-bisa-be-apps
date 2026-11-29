export function extendStaffRevisionReference({schemas,examples:e,add,existing}){
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
 Object.assign(e.SourceRequest,{usageScope:'BOTH'});Object.assign(e.QuestionSource,{usageScope:'BOTH'});
 Object.assign(e.ImportMetadata,{usageScope:'PRACTICE'});Object.assign(e.CreateQuestionRequest,{usageScope:'TRYOUT'});
 e.PublicationRequest={expectedPublishedVersionId:id(8),expectedRevision:1,reason:'Tarik soal untuk review kunci jawaban'};
 e.PublicationState={questionId:id(7),publishedVersionId:id(8),publicationStatus:'UNPUBLISHED',revision:2,usageScope:'TRYOUT',affectedBlueprintCount:1};
 e.CandidateSummary={validCount:1,invalidCount:0,savedCount:0,unsavedCount:1};
 e.CandidatePage={items:[e.ExcelCandidate],total:1,offset:0,limit:20,summary:e.CandidateSummary};
 delete e.PageResponseExcelCandidate;
 e.ActionItem={itemType:'IMPORT',resourceId:id(101),title:'Sumber UTBK 2025 paket A',actionCode:'CANDIDATE_UNSAVED',status:'READY',createdAt:'2026-11-22T01:00:00Z',updatedAt:'2026-11-22T01:00:00Z'};
 e.PageResponseActionItem={items:[e.ActionItem],total:1,offset:0,limit:20};
 for(const field of ['publishedVersionId']){const s=schemas.PublicationState.properties[field];schemas.PublicationState.properties[field]={anyOf:[s,{type:'null'}]};}
 const group='Revisi publikasi dan antrean petugas';
 for(const [method,path,title,response,description,request]of [
  ['get','/questions/{id}/publication','Status publikasi dan revision','PublicationState','Status master terpisah dari status konten versi. publishedVersionId dapat null untuk master yang belum terbit. affectedBlueprintCount menghitung paket aktif yang sesuai subtes, tujuan, topic/year dan sumber; bukan jumlah paket yang pasti kekurangan stok.'],
  ['post','/questions/{id}/unpublish','Tarik publikasi soal','PublicationState','Wajib versi publikasi/revisi terbaru dan alasan. Menarik seluruh versi master dari pool baru, tanpa fallback versi lama. Snapshot dan scoring sesi lama tetap. Konflik stale 409 PUBLICATION_STALE.','PublicationRequest'],
  ['post','/questions/{id}/republish','Terbitkan kembali soal yang ditarik','StaffQuestionResponse','Wajib membaca publication lagi setelah unpublish. Pemeriksaan versi/revisi dan alasan; clear penarikan dan publish versi terkini atomik. Normal publish menolak master ditarik dengan QUESTION_WITHDRAWN.','PublicationRequest'],
  ['get','/action-queue','Antrean perlu tindakan','PageResponseActionItem','Filter actionCode=IMPORT_FAILED|CANDIDATE_INVALID|CANDIDATE_UNSAVED|DRAFT_REVIEW; offset>=0, limit1..100. Satu entri per impor dengan prioritas gagal lalu invalid lalu unsaved, ditambah draft master terbaru. Urutan updatedAt,resourceId,itemType stabil.'],
  ['post','/workbook-imports/{id}/retry','Retry workbook gagal sementara','WorkbookImport','Hanya FAILED dengan WORKBOOK_EXTRACTION_FAILED dan tanpa kandidat review; memakai job lama. Invalid/unsupported file atau kandidat existing menghasilkan 409; upload ulang file yang diperbaiki. Retry berulang saat queued/berjalan ditolak tanpa job ganda. Aturan sama berlaku melalui endpoint retry legacy.','MutationReason']
 ])add(method,'/api/v1/staff'+path,title,group,'staff',response,description,{request,errors:['400 VALIDATION_FAILED','403 ACCESS_DENIED','409 PUBLICATION_STALE / UPLOAD_AGAIN_REQUIRED / JOB_NOT_RETRYABLE']});
 const candidates=existing.find(x=>x.path==='/api/v1/staff/workbook-imports/{id}/candidates');
 candidates.response='CandidatePage';candidates.description+=' Filter sheetId, validationStatus=VALID|INVALID dan saveStatus=SAVED|UNSAVED dapat digabung. total mengikuti semua filter; summary mengikuti batch/sheet sebelum filter status. Query invalid menghasilkan 400.';
 const source=existing.find(x=>x.path==='/api/v1/staff/question-sets'&&x.method==='post');source.description+=' usageScope=PRACTICE|TRYOUT|BOTH wajib eksplisit; immutable. Master hasil save mewarisi scope. Membership harus memiliki scope sama persis, tidak dapat melewati pemisahan lewat sumber lain.';
 for(const ep of existing.filter(x=>x.path.endsWith('/question-sets')&&x.method==='get'))ep.description+=' Mendukung filter usageScope=PRACTICE|TRYOUT|BOTH.';
 for(const ep of existing.filter(x=>x.path==='/api/v1/staff/imports'&&x.method==='post'||x.path==='/api/v1/staff/questions'&&x.method==='post'))ep.description+=' usageScope opsional untuk kompatibilitas klien lama; tanpa field memakai BOTH. Klien baru harus mengirim tujuan eksplisit.';
}
