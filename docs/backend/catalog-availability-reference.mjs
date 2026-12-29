export function extendCatalogAvailabilityReference({schemas,examples:e,add}) {
 const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
 const source={id:id(26),code:'UTBK_2025_A',title:'Sumber UTBK 2025 Paket A',sourceYear:2025,status:'ACTIVE',usageScope:'BOTH'};
 const difficulty=[
  {difficulty:'EASY',requested:1,available:12,shortage:0},
  {difficulty:'MEDIUM',requested:1,available:10,shortage:0},
  {difficulty:'HARD',requested:0,available:8,shortage:0}
 ];
 const section={subtestId:id(4),subtestName:'Penalaran Umum',questionCount:2,available:30,shortage:0,reasons:[],sources:[source],requestedDifficultyTotal:2,difficultyQuotasValid:true,difficultyReadiness:difficulty};
 Object.assign(e,{
  PreviewRequest:{durationSeconds:600,scoringPolicyId:id(70),sections:[{subtestId:id(4),questionCount:2,questionSetIds:[id(26)],difficultyQuotas:[],repeatPolicy:'RECYCLE_OLDEST'}]},
  CompositionPreview:{blueprintId:id(2),durationSeconds:600,scoringPolicy:e.PolicyResponse,ready:true,validationIssues:[],sections:[section]},
  BlueprintVisibility:{blueprintId:id(2),activeVersionId:id(3),revision:4,visibleInCatalog:true,globalPoolReady:true,personallyChecked:false,reasons:[],sections:[section]},
  QuestionSourceAvailability:{source:{id:id(26),status:'ACTIVE',revision:3,usageScope:'BOTH',publishedCount:120,publishedToStudents:true,practiceConfigured:true,practiceSections:[{subtestId:id(3),code:'TWK',name:'Tes Wawasan Kebangsaan',availableCount:100,questionCount:15}]},visibleInPracticeCatalog:true,referencingActiveTryoutCount:1,warnings:['AFFECTS_PRACTICE_CATALOG','AFFECTS_ACTIVE_TRYOUTS'],calculatedAt:'2026-11-22T07:00:00Z'},
  PracticeSection:{subtestId:id(3),code:'TWK',name:'Tes Wawasan Kebangsaan',availableCount:100,questionCount:15},
  PracticeSectionRequest:{subtestId:id(3),questionCount:15},
  QuestionSourcePublicationRequest:{published:true,practiceSections:[{subtestId:id(3),questionCount:15}],expectedRevision:3,reason:'Materi sudah diperiksa dan siap untuk siswa'},
  QuestionSourceStatusRequest:{status:'ARCHIVED',expectedRevision:3,reason:'Menghentikan sumber selama peninjauan materi'}
 });

 for(const name of ['PreviewRequest','CompositionPreview','BlueprintVisibility','QuestionSourceAvailability','QuestionSourceStatusRequest','QuestionSourcePublicationRequest'])
  if(!schemas[name])throw Error('Missing catalog availability schema '+name);

 const group='Kesiapan katalog admin';
 add('POST','/api/v1/admin/blueprints/{id}/preview-readiness','Preview kesiapan komposisi',group,'admin','CompositionPreview',
  'Memvalidasi komposisi blueprint yang belum disimpan dan menghitung stok global, kekurangan, alasan, metadata policy serta sumber per subtes. Operasi read-only dan tidak membuat versi blueprint.',
  {request:'PreviewRequest',errors:['400 INVALID_DIFFICULTY_ALLOCATION','404 BLUEPRINT_NOT_FOUND'],notes:['ready hanya menggambarkan konfigurasi dan stok global; repeat policy, exposure personal dan kuota pengguna tetap diperiksa saat start.','difficultyQuotas kosong memakai pool tanpa pembagian difficulty. Jika diisi, jumlah alokasi harus sama dengan questionCount.']});
 add('GET','/api/v1/admin/blueprints/{id}/visibility','Diagnosa visibilitas blueprint',group,'admin','BlueprintVisibility',
  'Menjelaskan apakah blueprint tampil di katalog dan apakah pool global siap, disertai alasan root serta shortage/reason per section.',
  {errors:['404 BLUEPRINT_NOT_FOUND'],notes:['visibleInCatalog mengikuti status blueprint, versi aktif dan taxonomy aktif. globalPoolReady dilaporkan terpisah.','personallyChecked selalu false karena endpoint admin tidak mengevaluasi exposure atau kuota satu siswa.']});
 add('GET','/api/v1/admin/question-sets/{id}/availability','Preview dampak sumber soal',group,'admin','QuestionSourceAvailability',
  'Menampilkan status/revision sumber, jumlah soal terbit, visibilitas practice, jumlah tryout aktif yang mereferensikan sumber, warning stabil dan waktu kalkulasi.',
  {errors:['404 SOURCE_NOT_FOUND'],notes:['Response ini adalah token baca sebelum perubahan status. Gunakan source.revision sebagai expectedRevision pada mutasi.','Tidak membuka file workbook, isi soal atau kunci jawaban kepada admin.']});
 add('PATCH','/api/v1/admin/question-sets/{id}/status','Ubah status sumber dengan revision check',group,'admin','QuestionSourceAvailability',
  'Mengaktifkan atau mengarsipkan sumber secara atomik dengan optimistic revision dan audit alasan. Perubahan hanya memengaruhi sesi baru.',
  {request:'QuestionSourceStatusRequest',errors:['409 SOURCE_STATUS_STALE'],notes:['Reload availability setelah konflik revision sebelum mencoba kembali.','Attempt yang sudah dibuat mempertahankan snapshot soal dan tetap dapat diselesaikan. Arsip menghentikan pemilihan baru dari katalog practice dan blueprint yang mereferensikan sumber.','Arsip juga mencabut publikasi ke siswa. Setelah diaktifkan kembali, sumber harus diterbitkan ulang lewat endpoint publication.']});
 add('PATCH','/api/v1/admin/question-sets/{id}/publication','Terbitkan atau tarik sumber dari siswa',group,'admin','QuestionSourceAvailability',
  'Menentukan apakah sumber tampil di katalog latihan dan pool latihan topik siswa. Menyetujui release tidak menerbitkan sumber; sumber baru selalu mulai sebagai belum terbit.',
  {request:'QuestionSourcePublicationRequest',errors:['400 INVALID_PRACTICE_SECTIONS','409 SOURCE_STATUS_STALE','409 SOURCE_NOT_APPROVED','409 SOURCE_ARCHIVED','409 PRACTICE_STOCK_CHANGED'],notes:['practiceSections mengatur jumlah soal terbanyak per sesi latihan untuk tiap subtes, total 1–50. Angka 0 atau subtes yang tidak dikirim berarti tidak ikut.','practiceSections boleh dikosongkan: pengaturan tersimpan dipakai lagi, atau dibagi rata maksimal 50 jika belum pernah diatur. Kirim lagi dengan published=true untuk mengubah jumlah pada sumber yang sudah terbit.','Gunakan source.revision dari availability sebagai expectedRevision. Perubahan dicatat di audit.','Tidak memengaruhi paket tryout: soal yang disetujui tetap bisa disusun admin menjadi paket, dan paket tampil setelah diterbitkan.','Release baru pada sumber yang sudah terbit langsung dipakai siswa setelah admin menyetujuinya.','Sesi yang sudah berjalan tetap bisa diselesaikan setelah sumber ditarik.']});
}
