export function extendSourceLearningReference({schemas,examples:e,add}) {
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
 Object.assign(e,{
  SourceCard:{id:id(26),title:'Sumber UTBK 2025 Paket A',sourceYear:2025,category:'UTBK',examTypeId:id(25),examType:'SNBT',usageScope:'BOTH',questionCount:120},
  SourceSection:{subtestId:id(4),code:'PU',name:'Penalaran Umum',questionCount:30},
  StartSourceRequest:{mode:'PRACTICE',subtestId:id(4),questionCount:10}
 });
 e.SourceDetail={source:e.SourceCard,mode:'PRACTICE',secondsPerQuestion:120,maxPracticeQuestionCount:50,sections:[e.SourceSection]};
 e.PageResponseSourceCard={items:[e.SourceCard],total:1,offset:0,limit:12};

 for(const name of ['SourceCard','SourceSection','SourceDetail','StartSourceRequest','PageResponseSourceCard'])
  if(!schemas[name])throw Error('Missing source-learning schema '+name);

 const group='Belajar berdasarkan sumber soal';
 add('GET','/api/v1/catalog/question-sets','Katalog sumber soal terbit',group,'customer','PageResponseSourceCard',
  'Menampilkan sumber soal aktif yang mempunyai soal terbit untuk mode TRYOUT atau PRACTICE. Filter opsional: category, examTypeId, sourceYear dan search; offset default 0, limit default 12 maksimal 100.',
  {errors:['400 INVALID_FILTER'],notes:['items kosong adalah hasil valid; backend tidak membuat data dummy.','TRYOUT menerima sumber berscope TRYOUT/BOTH, sedangkan PRACTICE menerima PRACTICE/BOTH. questionCount hanya menghitung soal terbit yang masih layak dipakai.']});
 add('GET','/api/v1/catalog/question-sets/{id}','Detail sumber dan subtes',group,'customer','SourceDetail',
  'Membaca stok soal terbit per subtes untuk satu sumber dan mode. Response tidak berisi kunci jawaban, konten soal atau file workbook sumber.',
  {errors:['400 INVALID_FILTER','404 SOURCE_NOT_FOUND'],notes:['secondsPerQuestion saat ini 120. maxPracticeQuestionCount dibatasi 50 dan stok sumber.','Mode harus sesuai usageScope sumber; sumber arsip atau tanpa stok terbit tidak tersedia untuk sesi baru.']});
 add('POST','/api/v1/question-sets/{id}/attempts','Mulai sesi dari sumber soal',group,'customer','SessionResponse',
  'Membuat sesi TRYOUT dari seluruh soal terbit pada sumber atau PRACTICE dari satu subtes, dengan idempotency dan aturan sesi aktif yang sama seperti flow belajar lain.',
  {request:'StartSourceRequest',idempotency:true,errors:['400 INVALID_SOURCE_REQUEST','409 IDEMPOTENCY_CONFLICT','409 DAILY_QUOTA_EXHAUSTED','409 POOL_NOT_READY'],notes:['TRYOUT tidak menerima subtestId/questionCount. PRACTICE memerlukan subtestId; questionCount opsional 1–50 dan default min(10, stok).','TRYOUT memakai 120 detik per soal dan kuota harian. PRACTICE tidak memakai kuota tryout dan memakai RECYCLE_OLDEST.','Sumber parsial merupakan latihan berbentuk tryout, bukan simulasi ujian resmi lengkap.']});
}
