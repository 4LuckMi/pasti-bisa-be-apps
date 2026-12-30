// Asesmen awal, rilis sumber soal, publikasi massal, form tryout, dan pemantauan sesi.
import {allowNull, id, page} from './reference-helpers.mjs';

const at = '2026-12-28T07:00:00Z';
const reason = 'Isi, kunci, dan komposisi sudah diperiksa';

export function extendAssessmentReleaseReference({schemas, examples: e, add}) {
  addExamples(e);
  allowNull(schemas, {
    AssessmentAdminRequest: ['examTypeId'],
    AssessmentVersion: ['publishedAt'],
    AssessmentQuestionCandidate: ['stemText', 'difficulty', 'sourceYear'],
    AssessmentStatus: ['trackId', 'examTypeId', 'attemptId', 'completedAt', 'result'],
    AssessmentResult: ['score'],
    ReleaseItem: ['topicId', 'difficulty'],
    FormItem: ['difficulty'],
    FormSetResponse: ['publishedAt'],
    IntegrityEventResponse: ['terminalReason']
  });
  addStudentAssessments(e, add);
  addManagedAssessments(e, add);
  addReleases(e, add);
  addForms(add);

  add('POST', '/api/v1/users/current/attempts/{id}/integrity-events', 'Catat pelanggaran sesi tryout', 'Pemantauan sesi tryout', 'customer', 'IntegrityEventResponse',
    'Mencatat siswa keluar dari tab atau layar penuh. Sesi ditutup otomatis setelah pelanggaran melewati batas server.',
    {request: 'IntegrityEventRequest', idempotency: true,
      errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '409 IDEMPOTENCY_CONFLICT', '409 INTEGRITY_NOT_APPLICABLE', '409 ATTEMPT_CLOSED'],
      notes: ['Hanya untuk sesi TRYOUT. Batas bawaan 3; pelanggaran berikutnya menutup sesi dengan terminalReason INTEGRITY_VIOLATION.',
        'Kirim ulang dengan eventId, body, dan key yang sama agar tidak dihitung dua kali.']});
}

function addExamples(e) {
  const versionIds = Array.from({length: 12}, (_, index) => id(200 + index));
  const signature = 'a'.repeat(64);
  const seed = 'tantangan-2026-w53';
  Object.assign(e, {
    AssessmentAdminRequest: {examTypeId: id(25), title: 'Asesmen awal SNBT', durationSeconds: 1800, scoringPolicyId: id(70), questionVersionIds: versionIds, reason},
    AssessmentPublishRequest: {expectedRevision: 0, reason},
    AssessmentQuestion: {questionId: id(220), questionVersionId: id(200), position: 1, subtestId: id(4), subtestName: 'Penalaran Umum'},
    AssessmentQuestionCandidate: {questionId: id(220), questionVersionId: id(200), code: 'Q-EXAMPLE', stemText: 'Berapa hasil 2 + 3?', examTypeId: id(25),
      examType: 'SNBT', subtestId: id(4), subtest: 'Penalaran Umum', difficulty: 'EASY', sourceYear: 2026},
    AssessmentResult: {score: 75, strengths: ['Penalaran Umum'], improvements: ['Penalaran Matematika']},
    ReleaseSelectionRequest: {questionIds: [id(7)]},
    CreateReleaseRequest: {questionIds: [id(7)], reason},
    ReleaseDecisionRequest: {expectedRevision: 1, reason},
    ReleaseBreakdown: {subtestId: id(4), subtestName: 'Penalaran Umum', questionCount: 1},
    ReleaseItem: {position: 1, questionId: id(7), questionVersionId: id(8), subtestId: id(4), topicId: null, sourceItemCode: 'PU-001', difficulty: 'EASY', answerType: 'SINGLE_CHOICE'},
    BulkPublishItem: {questionId: id(7), expectedVersionId: id(8), expectedRevision: 2},
    GenerateFormSetRequest: {deliveryMode: 'BALANCED_VARIANTS', variantCount: 2, generationSeed: seed, reason},
    FormItem: {position: 1, sectionId: id(23), questionId: id(7), questionVersionId: id(8), difficulty: 'EASY', answerType: 'SINGLE_CHOICE'},
    IntegrityEventRequest: {eventId: id(150), type: 'TAB_HIDDEN', occurredAt: at},
    IntegrityEventResponse: {attemptId: id(6), status: 'IN_PROGRESS', terminalReason: null, violationCount: 1, maximumViolations: 3, autoFinalized: false}
  });
  e.AssessmentVersion = {id: id(151), trackId: id(152), examTypeId: id(25), examTypeCode: 'SNBT', version: 1, title: 'Asesmen awal SNBT', durationSeconds: 1800,
    scoringPolicyId: id(70), status: 'ACTIVE', revision: 1, publishedAt: at,
    questions: versionIds.map((questionVersionId, index) => ({...e.AssessmentQuestion, questionId: id(220 + index), questionVersionId, position: index + 1}))};
  e.AssessmentStatus = {trackId: id(152), examTypeId: id(25), status: 'COMPLETED', attemptId: id(6), completedAt: at, result: e.AssessmentResult};
  e.PageResponseAssessmentQuestionCandidate = page(e.AssessmentQuestionCandidate);
  e.ReleasePreview = {questionSetId: id(100), sourceCode: 'CPNS_2027_PAKET_A', sourceTitle: 'CPNS Paket A', usageScope: 'BOTH',
    requestedCount: 1, eligibleCount: 1, excludedCount: 0, breakdown: [e.ReleaseBreakdown]};
  e.PageResponseReleaseSummary = page(e.ReleaseSummary);
  e.PageResponseReleaseItem = page(e.ReleaseItem);
  e.BulkPublishRequest = {items: [e.BulkPublishItem], reason};
  e.BulkPublishResponse = {operationId: id(153), replayed: false, items: [{...e.StaffQuestionResponse, status: 'PUBLISHED'}]};
  e.GeneratedForm = {id: id(154), variantNumber: 1, label: 'FS-00000000-V1', status: 'PUBLISHED', compositionSignature: signature, items: [e.FormItem]};
  const secondForm = {...e.GeneratedForm, id: id(156), variantNumber: 2, label: 'FS-00000000-V2',
    items: [{...e.FormItem, questionId: id(157), questionVersionId: id(158)}]};
  e.FormSetResponse = {id: id(155), blueprintId: id(2), blueprintVersionId: id(3), deliveryMode: 'BALANCED_VARIANTS', variantCount: 2,
    compositionSignature: signature, generationSeed: seed, status: 'PUBLISHED', createdBy: id(1), createdAt: at, publishedAt: at, forms: [e.GeneratedForm, secondForm]};
}

function addStudentAssessments(e, add) {
  const group = 'Asesmen awal siswa';
  const session = {...e.SessionResponse, mode: 'ASSESSMENT', integrity: null};
  const missing = '404 ASSESSMENT_ATTEMPT_NOT_FOUND';
  const startErrors = ['400 IDEMPOTENCY_KEY_REQUIRED', '409 IDEMPOTENCY_CONFLICT', '409 ASSESSMENT_NOT_READY', '409 ASSESSMENT_ALREADY_COMPLETED',
    '409 ACTIVE_ATTEMPT_EXISTS', '409 ACTIVE_ASSESSMENT_EXISTS', '409 POOL_NOT_READY', '409 UNSUPPORTED_SCORING_POLICY'];
  const statusNote = 'status: NOT_STARTED, IN_PROGRESS, atau COMPLETED. IN_PROGRESS juga dipakai selama penilaian. result hanya terisi saat COMPLETED.';

  add('GET', '/api/v1/users/current/initial-assessment', 'Status asesmen terakhir', group, 'customer', 'AssessmentStatus',
    'Membaca asesmen yang cocok dengan kategori target di profil siswa.',
    {notes: [statusNote, 'strengths berisi subtes dengan akurasi minimal 70 persen. Sisanya masuk improvements.']});
  add('GET', '/api/v1/users/current/initial-assessments/{examTypeId}', 'Status asesmen per jenis ujian', group, 'customer', 'AssessmentStatus',
    'Membaca asesmen terbaru milik akun untuk satu jenis ujian.',
    {notes: [statusNote, 'Jenis ujian yang belum dikerjakan menghasilkan NOT_STARTED, bukan 404.']});
  add('POST', '/api/v1/initial-assessments/attempts', 'Mulai asesmen tanpa memilih jenis ujian', group, 'customer', 'SessionResponse',
    'Memulai asesmen aktif yang cocok dengan kategori target di profil siswa.',
    {idempotency: true, example: session, errors: ['400 ASSESSMENT_EXAM_TYPE_REQUIRED', ...startErrors],
      notes: ['Jika available berisi lebih dari satu jenis ujian, pakai endpoint dengan examTypeId.', 'Kategori target yang belum punya asesmen aktif menghasilkan 409 ASSESSMENT_NOT_READY.', 'Asesmen yang sedang berjalan selalu dilanjutkan, walau target sudah diganti.']});
  add('POST', '/api/v1/initial-assessments/{examTypeId}/attempts', 'Mulai asesmen per jenis ujian', group, 'customer', 'SessionResponse',
    'Membuat sesi 12 soal tetap, atau melanjutkan sesi asesmen yang masih berjalan.',
    {idempotency: true, example: session, errors: startErrors,
      notes: ['Setiap jenis ujian hanya bisa diselesaikan sekali. Sesi belajar lain harus diselesaikan dahulu.']});
  add('GET', '/api/v1/initial-assessments/attempts/{id}', 'Sesi asesmen', group, 'customer', 'SessionResponse',
    'Membaca navigasi dan batas waktu sesi asesmen milik akun.',
    {example: session, errors: [missing], notes: ['Isi soal dibaca lewat /api/v1/users/current/attempts/{attemptId}/questions/{position}.']});
  add('PUT', '/api/v1/initial-assessments/attempts/{id}/answers/{position}', 'Simpan jawaban asesmen', group, 'customer', 'AnswerResponse',
    'Menyimpan satu jawaban dengan pemeriksaan revisi.',
    {request: 'AnswerRequest', errors: ['400 INVALID_OPTION / INVALID_SELECTION / INVALID_RESPONSE / AMBIGUOUS_SELECTION', missing, '409 REVISION_CONFLICT', '409 ATTEMPT_CLOSED']});
  add('POST', '/api/v1/initial-assessments/attempts/{id}/finalize', 'Selesaikan asesmen', group, 'customer', 'SessionResponse',
    'Menutup sesi dan mengirimnya ke antrean penilaian.',
    {example: {...session, status: 'FINALIZING', terminalReason: 'SUBMITTED'}, errors: [missing], notes: ['Tidak ada body dan tidak ada pilihan abandon.']});
  add('GET', '/api/v1/initial-assessments/attempts/{id}/result', 'Hasil asesmen', group, 'customer', 'ResultResponse',
    'Membaca status penilaian dan skor sesi asesmen.',
    {errors: [missing], notes: ['Ulangi hanya selama processing.poll=true dan ikuti retryAfterSeconds.']});
}

function addManagedAssessments(e, add) {
  const group = 'Pengelolaan asesmen awal';
  const staff = '/api/v1/staff/initial-assessments';
  add('GET', staff, 'Daftar versi asesmen', group, 'staff', 'AssessmentVersion',
    'Semua versi asesmen beserta 12 soalnya, nomor versi terbesar dahulu.', {array: true});
  add('GET', staff + '/question-options', 'Cari soal untuk asesmen', group, 'staff', 'PageResponseAssessmentQuestionCandidate',
    'Mencari soal dari rilis yang sudah disetujui berdasarkan kode, teks soal, jenis ujian, atau subtes.',
    {notes: ['Kirim questionVersionId dari hasil ini saat membuat asesmen.']});
  add('GET', staff + '/{id}', 'Detail versi asesmen', group, 'staff', 'AssessmentVersion', 'Membaca satu versi asesmen.');
  add('POST', staff, 'Buat draft asesmen', group, 'staff', 'AssessmentVersion',
    'Membuat versi DRAFT dari tepat 12 soal berbeda dalam satu jenis ujian.',
    {status: 201, request: 'AssessmentAdminRequest', example: {...e.AssessmentVersion, status: 'DRAFT', revision: 0, publishedAt: null},
      errors: ['409 ASSESSMENT_QUESTIONS_INVALID', '409 ASSESSMENT_SCOPE_INVALID', '409 ASSESSMENT_POLICY_INVALID'],
      notes: ['Urutan questionVersionIds menjadi urutan soal.']});
  add('POST', staff + '/{id}/publish', 'Terbitkan asesmen', group, 'staff', 'AssessmentVersion',
    'Mengaktifkan versi ini dan mengarsipkan versi aktif sebelumnya untuk jenis ujian yang sama.',
    {request: 'AssessmentPublishRequest', errors: ['409 REVISION_CONFLICT', '409 ASSESSMENT_QUESTIONS_INVALID']});
  add('GET', '/api/v1/admin/initial-assessments', 'Daftar versi asesmen untuk admin', group, 'admin', 'AssessmentVersion',
    'Daftar baca saja untuk admin.', {array: true, notes: ['Pembuatan dan penerbitan dilakukan QUESTION_STAFF.']});
  add('GET', '/api/v1/admin/initial-assessments/{id}', 'Detail asesmen untuk admin', group, 'admin', 'AssessmentVersion', 'Detail baca saja untuk admin.');
}

function addReleases(e, add) {
  const group = 'Rilis sumber soal';
  const staff = '/api/v1/staff/question-sets/{questionSetId}/releases';
  const admin = '/api/v1/admin/question-set-releases';
  const draft = {...e.ReleaseSummary, status: 'DRAFT', revision: 0, submittedBy: null, submittedAt: null};
  const decided = {...e.ReleaseSummary, revision: 2, decisionReason: reason};
  const selection = 'questionIds kosong berarti semua soal terbit pada sumber. Maksimal 2000 ID.';
  const revisionNote = 'Isi expectedRevision dengan revision terakhir yang dibaca.';

  add('POST', staff + '/preview', 'Pratinjau isi rilis', group, 'staff', 'ReleasePreview',
    'Menghitung soal yang memenuhi syarat dan yang terlewat tanpa menyimpan rilis.',
    {request: 'ReleaseSelectionRequest', errors: ['400 DUPLICATE_QUESTION', '409 SOURCE_ARCHIVED'], notes: [selection]});
  add('POST', staff, 'Buat draft rilis', group, 'staff', 'ReleaseSummary',
    'Membekukan daftar versi soal terbit menjadi rilis DRAFT dengan nomor berikutnya.',
    {status: 201, request: 'CreateReleaseRequest', example: draft,
      errors: ['400 DUPLICATE_QUESTION', '409 SOURCE_ARCHIVED', '409 RELEASE_EMPTY', '409 RELEASE_SELECTION_INVALID'],
      notes: [selection, 'Jika ID dipilih satu per satu, semuanya harus memenuhi syarat.']});
  add('GET', staff, 'Daftar rilis satu sumber', group, 'staff', 'PageResponseReleaseSummary',
    'Riwayat rilis satu sumber, nomor terbaru dahulu. Bisa difilter dengan status.');
  add('GET', staff + '/{releaseId}', 'Detail rilis', group, 'staff', 'ReleaseSummary',
    'Membaca status dan revisi rilis. Rilis dari sumber lain menghasilkan 404.');
  add('GET', staff + '/{releaseId}/items', 'Isi rilis', group, 'staff', 'PageResponseReleaseItem',
    'Daftar versi soal yang dibekukan dalam rilis.', {errors: ['400 INVALID_FILTER']});
  add('POST', staff + '/{releaseId}/submit', 'Kirim rilis ke admin', group, 'staff', 'ReleaseSummary',
    'Mengirim rilis DRAFT ke antrean persetujuan admin.',
    {request: 'ReleaseDecisionRequest', errors: ['409 RELEASE_SOURCE_MISMATCH', '409 RELEASE_NOT_DRAFT', '409 REVISION_CONFLICT', '409 RELEASE_EMPTY'], notes: [revisionNote]});

  add('GET', admin, 'Antrean persetujuan rilis', group, 'admin', 'PageResponseReleaseSummary',
    'Daftar rilis dari semua sumber. Tanpa filter status, hanya SUBMITTED yang tampil.');
  add('GET', admin + '/{id}', 'Detail rilis untuk admin', group, 'admin', 'ReleaseSummary', 'Membaca satu rilis dari sumber mana pun.');
  add('GET', admin + '/{id}/items', 'Isi rilis untuk admin', group, 'admin', 'PageResponseReleaseItem',
    'Daftar metadata soal dalam rilis, tanpa isi dan kunci.', {errors: ['400 INVALID_FILTER']});
  add('POST', admin + '/{id}/approve', 'Setujui rilis', group, 'admin', 'ReleaseSummary',
    'Menyetujui rilis SUBMITTED. Rilis APPROVED sebelumnya pada sumber dan usageScope yang sama menjadi SUPERSEDED.',
    {request: 'ReleaseDecisionRequest', example: {...decided, status: 'APPROVED', approvedBy: id(1), approvedAt: at},
      errors: ['409 RELEASE_NOT_SUBMITTED', '409 REVISION_CONFLICT', '409 SOURCE_ARCHIVED'], notes: [revisionNote]});
  add('POST', admin + '/{id}/reject', 'Tolak rilis', group, 'admin', 'ReleaseSummary', 'Menolak rilis SUBMITTED dengan alasan.',
    {request: 'ReleaseDecisionRequest', example: {...decided, status: 'REJECTED', rejectedBy: id(1), rejectedAt: at},
      errors: ['409 RELEASE_NOT_SUBMITTED', '409 REVISION_CONFLICT'], notes: [revisionNote]});

  add('POST', '/api/v1/staff/questions/bulk-publish', 'Terbitkan banyak soal', group, 'staff', 'BulkPublishResponse',
    'Menerbitkan beberapa draft yang sudah diperiksa dalam satu transaksi. Satu item gagal membatalkan semuanya.',
    {request: 'BulkPublishRequest', idempotency: true,
      errors: ['400 IDEMPOTENCY_KEY_REQUIRED', '400 DUPLICATE_QUESTION', '409 IDEMPOTENCY_CONFLICT', '409 REVISION_CONFLICT', '409 QUESTION_INCOMPLETE'],
      notes: ['Key dan body yang sama mengembalikan operasi lama dengan replayed=true.']});
}

function addForms(add) {
  const group = 'Form tryout';
  add('POST', '/api/v1/staff/blueprints/{blueprintId}/versions/{versionId}/form-sets', 'Buat form set', group, 'staff', 'FormSetResponse',
    'Membuat dan langsung menerbitkan form berisi soal tetap dari rilis yang disetujui.',
    {status: 201, request: 'GenerateFormSetRequest',
      errors: ['400 INVALID_VARIANT_COUNT', '409 BLUEPRINT_NOT_GENERATABLE', '409 FORM_SET_NOT_READY', '409 VARIANTS_NOT_DISTINCT'],
      notes: ['FIXED_FORM harus 1 varian. BALANCED_VARIANTS 2-20 varian.', 'generationSeed yang sama pada versi blueprint yang sama mengembalikan form set lama.']});
  add('GET', '/api/v1/staff/blueprint-versions/{versionId}/form-sets', 'Daftar form set', group, 'staff', 'FormSetResponse',
    'Form set milik satu versi blueprint.', {array: true});
  add('GET', '/api/v1/staff/form-sets/{id}', 'Detail form set', group, 'staff', 'FormSetResponse', 'Membaca form set beserta susunan soal tiap varian.');
}
