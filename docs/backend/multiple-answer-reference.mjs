export function extendMultipleAnswerReference({schemas,examples:e,add,existing}){
 e.QuestionContent.answerType='SINGLE_CHOICE';
 e.AttemptQuestionResponse.answerType='SINGLE_CHOICE';e.AttemptQuestionResponse.selectedOptionIds=[];
 e.AnswerResponse.selectedOptionIds=[e.AnswerResponse.selectedOptionId];
 e.KeyRefreshReport={batchId:e.WorkbookImport.id,updated:50,unchanged:110,skippedSaved:0,skippedEdited:0};
 const optional=schemas.AnswerRequest.properties.selectedOptionIds;
 schemas.AnswerRequest.properties.selectedOptionIds={anyOf:[optional,{type:'null'}]};
 add('post','/api/v1/staff/workbook-imports/{id}/refresh-answer-keys','Baca ulang kunci Excel lama','Template otomatis dan gambar soal','staff','KeyRefreshReport','Membaca file asli kembali untuk memperbarui kunci eksplisit dan answerType pada kandidat yang belum diedit/disimpan. Mempertahankan teks dan referensi gambar. Tidak menerbitkan master. Hanya READY/NEEDS_INPUT dengan sumber aktif. Aman diulang.',{request:'MutationReason',errors:['409 IMPORT_NOT_REVIEWABLE']});
 for(const ep of existing){
  if(ep.path==='/api/v1/staff/workbook-imports'&&ep.method==='post')ep.description=ep.description.replace('Multi-jawaban dan benar-salah ditandai invalid, bukan dipaksa MCQ.','Kunci A atau daftar eksplisit B, C, D dibaca sebagai SINGLE_CHOICE atau MULTIPLE_CHOICE. Matriks benar-salah belum didukung dan tetap invalid.');
  if(ep.path==='/api/v1/staff/questions/{id}/publish')ep.notes=['SINGLE_CHOICE wajib tepat satu opsi benar; MULTIPLE_CHOICE minimal dua. Kode unik A–E, 2–5 opsi, pembahasan dan sumber wajib.','Tidak menerbitkan draft secara otomatis.'];
  if(ep.response==='AttemptQuestionResponse')ep.description+=' answerType menentukan radio/checkbox. selectedOptionIds selalu daftar UUID opsi snapshot. Seluruh options.correct dan correct tetap null sebelum hasil siap.';
  if(ep.request==='AnswerRequest'){
   ep.description+=' Multi-jawaban memakai selectedOptionIds (maksimal lima UUID unik). Penilaian BINARY benar hanya jika himpunan pilihan persis sama dengan seluruh kunci; tidak ada nilai parsial. MULTIPLE_CHOICE dikecualikan dari pool OPTION_WEIGHT.';
   ep.notes=['Gunakan selectedOptionId legacy untuk satu pilihan ATAU selectedOptionIds untuk daftar; mengirim keduanya non-null ditolak AMBIGUOUS_SELECTION.','Daftar kosong menghapus jawaban. Saat mengubah flagged, kirim ulang semua pilihan yang ingin dipertahankan.','expectedRevision wajib dan stale revision menghasilkan 409. ID dari versi soal lain ditolak.'];
   ep.errors.push('400 INVALID_SELECTION / AMBIGUOUS_SELECTION');
  }
 }
 // Review example was captured before the extension above.
 const review=existing.find(ep=>ep.path.endsWith('/review')&&ep.response==='AttemptQuestionResponse');
 if(review?.example)for(const q of review.example){q.answerType='SINGLE_CHOICE';q.selectedOptionIds=q.selectedOptionId?[q.selectedOptionId]:[];}
}
