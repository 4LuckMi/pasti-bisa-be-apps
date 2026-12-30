// Latihan per kategori, batas latihan, voucher untuk siswa, dan skor "Coba 5 soal".
import {allowNull, id} from './reference-helpers.mjs';

const at = '2026-12-30T08:15:00Z';

export function extendStudentRedesignReference({schemas, examples: e, add, existing}) {
  setExamples(e);
  allowNull(schemas, {
    StartPracticeRequest: ['topicId', 'category', 'subtestId'],
    PracticeCategory: ['latestScore'],
    VoucherOffer: ['repeatAfterDays'],
    AssessmentStatus: ['availability'],
    AssessmentAvailability: ['durationSeconds', 'versionId', 'reasonCode'],
    AttemptQuestionResponse: ['passage'],
    PassageResponse: ['title'],
    QuestionContent: ['passage']
  });
  schemas.StartPracticeRequest.required = ['questionCount'];

  const practice = 'Latihan per kategori';
  add('GET', '/api/v1/practice/categories', 'Kategori latihan campuran', practice, 'customer', 'PracticeCategoriesResponse',
    'Kategori ujian aktif beserta batas soal per sesi, stok, daftar subtes, dan nilai latihan terakhir milik akun.',
    {notes: ['Hanya menghitung sumber yang diterbitkan admin dan subtes yang ikut latihan menurut pemetaan admin.',
      'maxQuestionCount adalah angka terkecil antara batas admin per jenis ujian dan stok. Nilai 0 berarti belum bisa dimulai.',
      'Untuk SEKOLAH, siswa memilih satu mapel. Pakai maxQuestionCount pada subtes, dan kelompokkan dengan examTypeId karena nama mapel berulang antarjenjang.',
      'Selain SEKOLAH, jika satu kategori punya beberapa jenis ujian, yang dipakai adalah jenis dengan stok terbanyak.']});
  add('GET', '/api/v1/admin/practice-limits', 'Batas soal latihan per jenis ujian', practice, 'admin', 'PracticeLimitsResponse',
    'Daftar jenis ujian aktif dan batas soal per sesi latihan campuran. Tanpa pengaturan, batasnya 50.');
  add('PUT', '/api/v1/admin/practice-limits/{examTypeId}', 'Ubah batas soal latihan', practice, 'admin', 'PracticeLimit',
    'Mengatur batas 10 sampai 50 soal untuk satu jenis ujian. Aksi dicatat di audit.',
    {request: 'PracticeLimitRequest', errors: ['404 EXAM_TYPE_NOT_FOUND'],
      notes: ['Berlaku untuk latihan campuran yang baru dimulai. Latihan per topik dan per sumber soal tidak berubah.']});

  add('GET', '/api/v1/users/current/voucher-offers', 'Voucher yang ditampilkan ke siswa', 'Checkout dan pembayaran', 'customer', 'VoucherOffersResponse',
    'Voucher yang dipilih admin untuk ditampilkan dan masih bisa dipakai akun ini, dari potongan terbesar.',
    {notes: ['items kosong untuk akun Premium, atau jika kuota maupun batas per akun sudah habis.',
      'repeatAfterDays=null berarti popup cukup tampil sekali.']});

  const trial = 'Skor coba 5 soal';
  add('GET', '/api/v1/users/current/trial-result', 'Baca skor coba 5 soal', trial, 'customer', 'TrialResult',
    'Mengembalikan skor yang tersimpan untuk akun ini.', {notes: ['Akun tanpa skor mendapat 204 tanpa body.']});
  add('PUT', '/api/v1/users/current/trial-result', 'Simpan skor coba 5 soal', trial, 'customer', 'TrialResult',
    'Menyimpan skor yang dikerjakan sebelum mendaftar. Satu hasil per akun.',
    {request: 'TrialResult', notes: ['Hasil pertama yang dipakai. Jika sudah ada, respons berisi hasil yang tersimpan, bukan yang baru dikirim.',
      'completedAt harus dalam 7 hari terakhir. items tepat 5.',
      'Skor dihitung di browser, jadi tidak dipakai untuk poin, peringkat, riwayat, asesmen, atau kuota.']});

  updateExisting(existing);
}

function setExamples(e) {
  Object.assign(e, {
    LatestScore: {attemptId: id(6), score: 80, completedAt: at},
    PracticeSubtest: {subtestId: id(4), name: 'Penalaran Umum', examTypeId: id(25), examType: 'SNBT', questionCount: 120, maxQuestionCount: 50},
    PracticeLimit: {examTypeId: id(25), category: 'UTBK', examType: 'SNBT', maxQuestionCount: 40},
    PracticeLimitRequest: {maxQuestionCount: 40, reason: 'Menyesuaikan panjang sesi latihan'},
    OfferPlan: {id: id(60), name: 'Premium 1 bulan', months: 1, amountMinor: 39000, currency: 'IDR'},
    AssessmentSection: {subtestId: id(4), name: 'Penalaran Umum', questionCount: 12},
    PassageResponse: {title: null, text: 'Contoh bacaan yang tampil di samping pertanyaan.'},
    TrialItem: {topic: 'TIU', correct: true},
    TrialResult: {category: 'CPNS', completedAt: at, items: ['TWK', 'TIU', 'TIU', 'TKP', 'TKP'].map((topic, index) => ({topic, correct: index % 2 === 0}))}
  });
  e.PracticeCategory = {category: 'UTBK', maxQuestionCount: 40, secondsPerQuestion: 120, questionCount: 120, subtests: [e.PracticeSubtest], latestScore: e.LatestScore};
  e.PracticeCategoriesResponse = {items: [e.PracticeCategory]};
  e.PracticeLimitsResponse = {items: [e.PracticeLimit]};
  e.VoucherOffer = {code: 'HEMAT10', discountMinor: 10000, endsAt: '2027-01-31T16:59:59Z', showBanner: true, showPopup: true, repeatAfterDays: 3, plan: e.OfferPlan};
  e.VoucherOffersResponse = {items: [e.VoucherOffer]};
  e.AvailableAssessment = {examTypeId: id(25), category: 'UTBK', examType: 'UTBK-SNBT (7 Subtes)', questionCount: 12, durationSeconds: 900};
  e.AssessmentAvailability = {ready: true, questionCount: 12, durationSeconds: 900, versionId: id(151), reasonCode: null, sections: [e.AssessmentSection]};
  e.TryoutPage = {items: [e.TryoutCard], total: 1, offset: 0, limit: 12, counts: {CPNS: 14, UTBK: 22}};
}

function updateExisting(existing) {
  const find = (method, path) => {
    const endpoint = existing.find(item => item.method === method && item.path === '/api/v1' + path);
    if (!endpoint) throw Error('Missing endpoint ' + method + ' ' + path);
    return endpoint;
  };

  const start = find('post', '/practice/attempts');
  start.description = 'Memulai latihan campuran per kategori, atau latihan satu topik dengan cara lama.';
  start.errors = [...start.errors, '400 INVALID_PRACTICE_SELECTION'];
  start.notes = [...start.notes,
    'Latihan campuran: kirim category (UTBK, CPNS, KEDINASAN, SEKOLAH) tanpa topicId. subtestId wajib untuk SEKOLAH dan ditolak untuk kategori lain.',
    'Soal dibagi ke subtes menurut porsi pemetaan admin. questionCount di atas maxQuestionCount dari GET /practice/categories mendapat 409 POOL_NOT_READY.'];

  find('get', '/plans').auth = 'public';
  find('get', '/plans').description += ' Bisa dibaca tanpa login.';

  const catalog = find('get', '/catalog/tryouts');
  catalog.response = 'TryoutPage';
  catalog.description = catalog.description.replace('sort NEWEST (default) atau TITLE', 'sort NEWEST (default), POPULAR (paling banyak dicoba siswa berbeda) atau TITLE');
  catalog.notes = [...(catalog.notes ?? []), 'status=COMPLETED berarti sudah pernah dicoba (attemptCount di atas 0), NOT_STARTED berarti belum.',
    'counts berisi jumlah paket per kategori untuk pencarian yang sama, tanpa saringan category dan status. Kategori tanpa paket tidak muncul.'];
  const topics = find('get', '/catalog/practice-topics');
  topics.description = topics.description.replace('NEWEST ditolak', 'NEWEST, POPULAR dan status ditolak');

  const profile = find('patch', '/users/current/profile');
  profile.notes = profile.notes.map(note => note.startsWith('Target terpilih memerlukan institusi')
    ? 'Institusi, sekolah, dan kelas opsional untuk semua kategori, jadi target bisa disimpan dulu lalu dilengkapi. targetCategory:null menghapus target; targetScore dapat dihapus terpisah dengan null.'
    : note);

  const availability = 'availability menunjukkan apakah asesmen bisa dimulai. reasonCode: NO_ACTIVE_VERSION, EXAM_TYPE_REQUIRED, INVALID_QUESTION_COUNT, atau INVALID_SCORING_POLICY.';
  for (const path of ['/users/current/initial-assessment', '/users/current/initial-assessments/{examTypeId}']) {
    find('get', path).notes.push(availability, 'Soal dan availability.sections diurutkan per subtes.',
      'available berisi asesmen aktif untuk kategori target siswa, atau semua yang aktif jika target belum dipilih.');
  }
  find('get', '/users/current/attempts/{attemptId}/questions/{position}').notes = [
    ...(find('get', '/users/current/attempts/{attemptId}/questions/{position}').notes ?? []),
    'Jika soal punya bacaan terpisah, passage berisi bacaannya dan stem.text hanya pertanyaannya. Tampilkan keduanya. Soal lama tetap satu teks dengan passage null.'];

  find('patch', '/admin/vouchers/{id}').notes = ['repeatAfterDays: kirim null untuk menampilkan popup sekali saja. Tidak mengirim field berarti nilai lama dipakai.'];
  for (const [method, path] of [['post', '/admin/vouchers'], ['patch', '/admin/vouchers/{id}']]) {
    const endpoint = find(method, path);
    endpoint.errors = [...endpoint.errors, '422 INVALID_VOUCHER_DISPLAY'];
    endpoint.notes = [...(endpoint.notes ?? []), 'showToStudents=true memerlukan showBanner atau showPopup.'];
  }
}
