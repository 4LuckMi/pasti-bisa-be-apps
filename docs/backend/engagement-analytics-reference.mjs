// Poin, target belajar, event leaderboard, analitik, dan pengelolaan katalog admin.
import {allowNull, id, page} from './reference-helpers.mjs';

const at = '2026-12-28T07:00:00Z';
const from = '2026-12-01T00:00:00Z';
const to = '2027-01-01T00:00:00Z';
const reason = 'Pemeriksaan operasional berdasarkan tiket contoh';

export function extendEngagementAnalyticsReference({schemas, examples: e, add}) {
  addExamples(e);
  allowNull(schemas, {
    PointsEntry: ['sourceId'], PointsAccount: ['updatedAt'], QuotaProduct: ['validityDays'], RedemptionResponse: ['expiresAt'],
    GoalConfigurationRequest: ['dailyTargetMinutes'], Registration: ['attemptId'],
    VisitorEventRequest: ['path', 'orderId', 'occurredAt'], VisitorEventItem: ['path'],
    ActiveSubscription: ['planCode', 'planName'], LearningSummary: ['averageScore'],
    UserAnalysisItem: ['emailVerifiedAt', 'activeSubscription', 'lastActivity'],
    BlueprintMetadataRequest: ['packageNumber', 'editionYear', 'description']
  });
  addPoints(add);
  addEvents(e, add);
  addAnalytics(add);

  add('DELETE', '/api/v1/admin/scoring-policies/{id}', 'Hapus skema penilaian', 'Admin platform', 'admin', null,
    'Menghapus skema penilaian yang belum pernah dipakai.',
    {status: 204, request: 'PolicyDeleteRequest', errors: ['400 VALIDATION_ERROR jika reason kosong', '404 SCORING_POLICY_NOT_FOUND', '409 SCORING_POLICY_IN_USE'],
      notes: ['reason wajib walaupun body ditandai opsional di OpenAPI.', 'Periksa deletable dan usage pada daftar skema sebelum menghapus.']});
  add('PATCH', '/api/v1/admin/blueprints/{id}/metadata', 'Ubah metadata paket', 'Admin platform', 'admin', 'BlueprintResponse',
    'Mengganti nomor paket, tahun edisi, dan deskripsi tanpa mengubah komposisi soal.',
    {request: 'BlueprintMetadataRequest', errors: ['409 REVISION_CONFLICT'], notes: ['Ketiga field diganti sekaligus. Field yang tidak dikirim menjadi null.']});
}

function addExamples(e) {
  const windows = {registrationStart: '2027-01-01T00:00:00Z', registrationEnd: '2027-01-05T00:00:00Z', attemptStart: '2027-01-05T01:00:00Z',
    attemptEnd: '2027-01-07T00:00:00Z', publicationAt: '2027-01-08T00:00:00Z'};
  Object.assign(e, {
    PointsEntry: {id: id(160), eventType: 'TRYOUT_COMPLETED', sourceId: id(6), delta: 25, occurredAt: at},
    QuotaProduct: {code: 'TRYOUT_PLUS_1', mode: 'TRYOUT', quotaAmount: 1, pointsCost: 100, validityDays: 30},
    RedemptionRequest: {productCode: 'TRYOUT_PLUS_1'},
    RedemptionResponse: {ledgerId: id(161), productCode: 'TRYOUT_PLUS_1', pointsSpent: 100, balance: 25, quotaGrantId: id(162), mode: 'TRYOUT',
      grantedCount: 1, expiresAt: '2027-01-27T07:00:00Z'},
    PointsAdjustmentRequest: {userId: id(1), delta: 25, reason},
    GoalConfigurationRequest: {membershipTier: 'FREE', dailyTargetQuestions: 20, dailyTargetMinutes: 20, weeklyTargetSessions: 5, reason},
    GoalConfiguration: {membershipTier: 'FREE', dailyTargetQuestions: 20, dailyTargetMinutes: 20, weeklyTargetSessions: 5, version: 2, active: true},
    SnapshotResponse: {id: id(163), cohortId: id(61), comparisonPeriod: '2026-12-28', comparisonAt: at, entries: 50},
    Registration: {cohortId: id(61), userId: id(1), status: 'REGISTERED', attemptId: null, registeredAt: '2027-01-02T00:00:00Z'},
    EventAttempt: {attemptId: id(6), status: 'IN_PROGRESS', startedAt: '2027-01-05T02:00:00Z', deadlineAt: '2027-01-05T03:30:00Z', formId: id(62)},
    CreateEventRequest: {code: 'EVENT_UTBK_2027_01', title: 'Event UTBK Januari', formId: id(62), scoringPolicyId: id(70), ...windows},
    CreateWeeklyChallengeRequest: {code: 'WEEKLY_2027_W01', title: 'Tantangan minggu ke-1', formSetId: id(155), ...windows},
    RankingBuild: {cohortId: id(61), status: 'OPEN', participantCount: 0, rankedCount: 0, publicationAt: windows.publicationAt},
    AdminDecision: {reason},
    VisitorEventRequest: {clientEventId: id(164), visitorId: 'visitor-contoh', source: 'instagram', type: 'ACCESS', path: '/paket', orderId: null, occurredAt: at},
    VisitorEventAccepted: {id: id(165), replayed: false, occurredAt: at},
    VisitorEventItem: {id: id(165), visitorId: '0123456789abcdef', occurredAt: at, source: 'instagram', type: 'ACCESS', path: '/paket'},
    VisitorTotals: {accessEvents: 120, uniqueVisitors: 80, registrations: 12, checkouts: 6, paidOrders: 4, examSessions: 20, uniqueExamParticipants: 10},
    Money: {currency: 'IDR', amountMinor: 156000, currencyExponent: 0},
    AmountDistribution: {currency: 'IDR', amountMinor: 39000, currencyExponent: 0, paidOrders: 4},
    AnalyticsFunnel: {registeredUsers: 12, ordersCreated: 6, ordersPaid: 4},
    ActiveSubscription: {status: 'ACTIVE', planCode: 'PREMIUM_MONTH_R1', planName: 'Premium 1 bulan', startsAt: from, endsAt: to},
    LearningSummary: {totalAttempts: 10, completedAttempts: 8, averageScore: 75, attemptsLastSevenDays: 3},
    LastActivity: {occurredAt: at, type: 'ATTEMPT', title: 'Tryout UTBK Contoh'},
    OrderCurrencySummary: {currency: 'IDR', totalMinor: 39000, totalOrders: 1, paidOrders: 1, pendingOrders: 0, currencyExponent: 0},
    PolicyDeleteRequest: {reason},
    BlueprintMetadataRequest: {packageNumber: 1, editionYear: 2027, description: 'Paket latihan UTBK edisi 2027', expectedRevision: 0, reason}
  });
  e.PointsAccount = {balance: 125, updatedAt: at, recentEntries: [e.PointsEntry]};
  e.VisitorSource = {source: 'instagram', ...e.VisitorTotals};
  e.VisitorSummary = {generatedAt: at, from, to, timezone: 'Asia/Jakarta', totals: e.VisitorTotals, revenue: [e.Money], sources: [e.VisitorSource]};
  e.PageResponseVisitorEventItem = page(e.VisitorEventItem);
  e.AnalyticsPeriod = {period: '2026-12-28', registrations: 12, ordersCreated: 6, ordersPaid: 4, revenue: [e.Money]};
  e.AnalyticsOverview = {generatedAt: at, from, to, timezone: 'Asia/Jakarta', series: [e.AnalyticsPeriod], funnel: e.AnalyticsFunnel,
    amountDistribution: [e.AmountDistribution]};
  e.UserAnalysisItem = {id: id(1), email: 'siswa@example.com', displayName: 'Nama Siswa', userType: 'SISWA', status: 'ACTIVE', roles: ['CUSTOMER'],
    emailVerifiedAt: null, createdAt: from, updatedAt: at, activeSubscription: e.ActiveSubscription, learning: e.LearningSummary,
    lastActivity: e.LastActivity, orders: [e.OrderCurrencySummary]};
  e.PageResponseUserAnalysisItem = page(e.UserAnalysisItem);
}

function addPoints(add) {
  const group = 'Poin dan kuota';
  add('GET', '/api/v1/users/current/points', 'Saldo dan riwayat poin', group, 'customer', 'PointsAccount',
    'Membaca saldo poin dan 20 mutasi terakhir milik akun.',
    {notes: ['Akun yang belum punya poin mendapat balance 0, updatedAt null, dan daftar kosong.']});
  add('GET', '/api/v1/quota-products', 'Produk penukaran poin', group, 'customer', 'QuotaProduct',
    'Daftar tambahan kuota yang bisa ditukar dengan poin, dari harga termurah.', {array: true});
  add('POST', '/api/v1/points/redemptions', 'Tukar poin dengan kuota', group, 'customer', 'RedemptionResponse',
    'Memotong poin dan memberikan tambahan kuota dalam satu transaksi.',
    {request: 'RedemptionRequest', idempotency: true, errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '404 QUOTA_PRODUCT_NOT_FOUND', '409 INSUFFICIENT_POINTS'],
      notes: ['Pakai key baru untuk setiap penukaran. Key yang pernah dipakai mengembalikan penukaran lama, walaupun productCode berbeda.']});
  add('GET', '/api/v1/admin/engagement/goals', 'Riwayat target belajar', group, 'admin', 'GoalConfiguration',
    'Semua versi target belajar per tingkat keanggotaan.', {array: true});
  add('POST', '/api/v1/admin/engagement/goals', 'Atur target belajar', group, 'admin', 'GoalConfiguration',
    'Membuat versi target baru dan menonaktifkan versi aktif pada tingkat yang sama.',
    {request: 'GoalConfigurationRequest', notes: ['dailyTargetMinutes null memakai 20 menit.']});
  add('POST', '/api/v1/admin/engagement/points/adjustments', 'Koreksi saldo poin', group, 'admin', 'PointsAccount',
    'Menambah atau mengurangi poin satu siswa.',
    {request: 'PointsAdjustmentRequest', idempotency: true, errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '400 INVALID_POINTS_DELTA', '409 INSUFFICIENT_POINTS'],
      notes: ['delta tidak boleh 0 dan saldo akhir tidak boleh negatif.', 'Key yang pernah dipakai untuk siswa yang sama tidak mengubah saldo lagi.']});
}

function addEvents(e, add) {
  const group = 'Event leaderboard';
  const student = '/api/v1/leaderboards/cohorts/{cohortId}';
  add('POST', student + '/registrations', 'Daftar event', group, 'customer', 'Registration',
    'Mendaftarkan akun ke event atau tantangan mingguan yang sedang dibuka.',
    {errors: ['409 EVENT_REGISTRATION_CLOSED'],
      notes: ['Mendaftar otomatis menyalakan persetujuan tampil di leaderboard. Beri tahu siswa sebelum mengirim.', 'Pengulangan mengembalikan pendaftaran yang sama.']});
  add('GET', student + '/registration', 'Status pendaftaran event', group, 'customer', 'Registration', 'Membaca pendaftaran milik akun.',
    {errors: ['404 EVENT_REGISTRATION_NOT_FOUND']});
  add('POST', student + '/attempts', 'Mulai sesi event', group, 'customer', 'EventAttempt',
    'Memulai satu-satunya sesi event dengan form yang sudah ditentukan.',
    {idempotency: true,
      errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '409 EVENT_ATTEMPT_CLOSED', '409 EVENT_REGISTRATION_REQUIRED', '409 ACTIVE_ATTEMPT_EXISTS', '409 EVENT_FORM_EMPTY'],
      notes: ['Jika sesi sudah ada, sesi itu dikembalikan. Jawaban dan penyelesaian memakai endpoint attempt biasa.',
        'deadlineAt tidak melewati akhir event. Hasil ditahan dengan 409 RESULT_EMBARGOED sampai admin mengumumkan peringkat.']});

  const admin = '/api/v1/admin/leaderboards';
  const windowNote = 'Aturan waktu: registrationStart < registrationEnd <= attemptEnd <= publicationAt, dan attemptStart < attemptEnd.';
  const recalculateNote = 'Jalankan recalculate setelah keputusan agar peringkat ikut berubah.';
  const build = (status, participantCount = 0, rankedCount = 0) => ({...e.RankingBuild, status, participantCount, rankedCount});
  const action = (path, title, description, extra) => add('POST', admin + path, title, group, 'admin', 'RankingBuild', description, extra);

  action('', 'Buat event', 'Membuat event DRAFT dengan satu form tetap untuk semua peserta.',
    {request: 'CreateEventRequest', example: build('DRAFT'), errors: ['400 INVALID_EVENT_WINDOWS', '409 EVENT_FORM_POLICY_MISMATCH', '409 DATA_CONFLICT'], notes: [windowNote]});
  action('/weekly-challenges', 'Buat tantangan mingguan', 'Membuat tantangan DRAFT dari form set BALANCED_VARIANTS. Setiap peserta mendapat satu varian tetap.',
    {request: 'CreateWeeklyChallengeRequest', example: build('DRAFT'), errors: ['400 INVALID_EVENT_WINDOWS', '409 CHALLENGE_FORM_SET_INVALID', '409 DATA_CONFLICT'], notes: [windowNote]});
  action('/{cohortId}/open', 'Buka event', 'Mengubah event DRAFT menjadi OPEN selama pendaftaran belum berakhir.',
    {example: build('OPEN'), errors: ['409 EVENT_CANNOT_OPEN']});
  action('/{cohortId}/close', 'Tutup event', 'Menutup event setelah attemptEnd lewat.', {example: build('CLOSED', 50), errors: ['409 EVENT_CANNOT_CLOSE']});
  action('/{cohortId}/recalculate', 'Hitung peringkat', 'Menghitung ulang peringkat event CLOSED atau REVIEWING dan menyiapkan pemeriksaan integritas.',
    {example: build('REVIEWING', 50, 48), errors: ['409 EVENT_NOT_READY_FOR_RANKING'],
      notes: ['Urutan: skor, jumlah benar, durasi tersingkat, lalu waktu selesai paling awal.',
        'Sesi yang ditutup karena pelanggaran masuk pemeriksaan PENDING dan tidak ikut peringkat.']});
  action('/{cohortId}/participants/{userId}/approve', 'Loloskan peserta', 'Menyetujui hasil pemeriksaan integritas peserta.',
    {request: 'AdminDecision', example: build('REVIEWING', 50, 48), errors: ['404 INTEGRITY_REVIEW_NOT_FOUND'],
      notes: [recalculateNote, 'Sesi dengan terminalReason INTEGRITY_VIOLATION tetap tidak masuk peringkat.']});
  action('/{cohortId}/participants/{userId}/disqualify', 'Diskualifikasi peserta', 'Mendiskualifikasi peserta dengan alasan.',
    {request: 'AdminDecision', example: build('REVIEWING', 50, 48), errors: ['404 INTEGRITY_REVIEW_NOT_FOUND'], notes: [recalculateNote]});
  action('/{cohortId}/publish', 'Umumkan peringkat', 'Mengumumkan peringkat REVIEWING setelah publicationAt lewat.',
    {example: build('PUBLISHED', 50, 48), errors: ['409 INTEGRITY_REVIEW_PENDING', '409 EVENT_NOT_READY_TO_PUBLISH']});
  add('POST', '/api/v1/admin/engagement/leaderboards/{cohortId}/snapshots', 'Simpan pembanding peringkat', group, 'admin', 'SnapshotResponse',
    'Menyimpan peringkat hari ini (WIB) sebagai pembanding naik atau turunnya peringkat.',
    {notes: ['Satu snapshot per kelompok per hari. Pengulangan mengembalikan snapshot yang sama.']});
}

function addAnalytics(add) {
  const group = 'Analitik';
  const sampleQuery = `from=${from}&to=${to}`;
  const rangeErrors = ['400 INVALID_PERIOD', '400 PERIOD_TOO_LARGE'];
  add('POST', '/api/v1/visitor-events', 'Catat kunjungan', group, 'public', 'VisitorEventAccepted',
    'Mencatat satu kejadian pengunjung untuk analitik. Bisa dipanggil sebelum login.',
    {status: 202, request: 'VisitorEventRequest', errors: ['400 INVALID_EVENT_TIME', '400 INVALID_ORDER_REFERENCE', '413 PAYLOAD_TOO_LARGE', '429 RATE_LIMITED'],
      notes: ['clientEventId yang sama tidak dicatat dua kali. visitorId disimpan sebagai hash.',
        'occurredAt boleh dari 7 hari lalu sampai 5 menit ke depan. Jika null, waktu server yang dipakai.',
        'orderId harus milik akun yang sedang login.', 'Batasnya 120 permintaan per menit per IP dan body 16 KB.']});
  add('GET', '/api/v1/admin/analytics/overview', 'Ringkasan bisnis', group, 'admin', 'AnalyticsOverview',
    'Pendaftaran, order, dan pendapatan per hari atau minggu, dari from sampai sebelum to.',
    {sampleQuery, errors: [...rangeErrors, '400 INVALID_TIMEZONE'],
      notes: ['Rentang maksimal 400 hari. granularity: DAY atau WEEK. Periode tanpa data tidak dikirim.', 'Order lunas dan pendapatan dihitung dari updated_at order berstatus PAID.']});
  add('GET', '/api/v1/admin/visitor-analytics/summary', 'Ringkasan pengunjung', group, 'admin', 'VisitorSummary',
    'Jumlah kunjungan dan konversi, total serta per sumber.', {sampleQuery, errors: [...rangeErrors, '400 INVALID_TIMEZONE']});
  add('GET', '/api/v1/admin/visitor-analytics/events', 'Daftar kejadian pengunjung', group, 'admin', 'PageResponseVisitorEventItem',
    'Kejadian terbaru dengan filter sumber, jenis, dan pencarian.',
    {sampleQuery, errors: rangeErrors, notes: ['visitorId pada respons adalah 16 karakter awal hash, bukan ID asli dari browser.']});
  add('GET', '/api/v1/admin/user-analysis', 'Analisis pengguna', group, 'admin', 'PageResponseUserAnalysisItem',
    'Daftar pengguna dengan ringkasan langganan, belajar, aktivitas terakhir, dan order.',
    {errors: rangeErrors, notes: ['from dan to opsional, memfilter tanggal pembuatan akun. Respons berisi data pribadi, jadi jangan disalin ke log.',
      'orders.totalMinor menjumlahkan semua order, termasuk yang belum lunas.']});
}
