export function extendStaffReviewReference({schemas,examples:e,add}) {
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
 Object.assign(e,{
  CollectionSummary:{id:id(20),originalName:'SNBT_TO9.xlsx',sourceTitle:'SNBT TO9',uploader:e.UploadUploader,createdAt:'2026-11-22T01:00:00Z',revision:3,snapshotToken:'upload:3:summary',invalidUnsavedCount:4,validUnsavedCount:12,draftCount:8,publishedCount:96,poolEligibleCount:92},
  PublishReviewedRequest:{expectedVersionId:id(8),expectedRevision:2,reason:'Isi, kunci dan pembahasan telah diperiksa'}
 });
 for(const name of ['CollectionSummary','PublishReviewedRequest'])
  if(!schemas[name])throw Error('Missing staff review schema '+name);

 add('GET','/api/v1/staff/uploads/{id}/summary','Ringkasan tahap koleksi unggahan','Review dan publikasi staff','staff','CollectionSummary',
  'Mengembalikan satu snapshot konsisten jumlah kandidat invalid/valid yang belum disimpan, draft, published dan soal yang layak masuk pool.',
  {errors:['404 UPLOAD_NOT_FOUND','410 IMPORT_TRASHED'],notes:['revision adalah revision import untuk aksi trash/restore, bukan revision satu soal. snapshotToken mengidentifikasi snapshot ringkasan yang dibaca.','Endpoint hanya untuk QUESTION_STAFF; PLATFORM_ADMIN tidak memperoleh akses isi workflow review melalui role admin saja.']});
 add('POST','/api/v1/staff/questions/{id}/publish-reviewed','Publikasi setelah review ketat','Review dan publikasi staff','staff','StaffQuestionResponse',
  'Menerbitkan versi draft yang sudah diperiksa dengan expectedVersionId, expectedRevision dan alasan wajib dalam satu operasi atomik.',
  {request:'PublishReviewedRequest',errors:['409 REVISION_CONFLICT','409 VERSION_MISMATCH','409 INVALID_PUBLICATION'],notes:['Replay persis tidak menggandakan audit review. Token berbeda atau draft yang berubah ditolak agar pemeriksaan lama tidak menerbitkan konten baru.','Validasi publish tetap memeriksa struktur soal, kunci, pembahasan dan aturan tipe jawaban.']});
}
