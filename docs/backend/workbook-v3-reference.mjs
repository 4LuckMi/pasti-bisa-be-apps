// Template V3 (CPNS, Kedinasan, SNBT, dan TKA): file perbaikan dan pengiriman paket ke admin.
export function extendWorkbookV3Reference({schemas, examples: e, add, existing}) {
  const id = n => '00000000-0000-4000-8000-' + String(n).padStart(12, '0');
  const xlsx = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';
  const group = 'Template soal V3';

  Object.assign(e.WorkbookImport, {errorDetail: null, submittedReleaseId: null});
  e.ValidationIssue = {code: 'EXPLANATION_KEY_MISMATCH', message: 'Jawaban di pembahasan berbeda dengan kunci atau skor 5'};
  e.ExcelCandidate.validationIssues = [];
  e.ReleaseSummary = {id: id(130), questionSetId: id(100), examTypeId: id(25), sourceCode: 'CPNS_2027_PAKET_A', sourceTitle: 'CPNS Paket A',
    sourceYear: 2027, releaseNumber: 1, status: 'SUBMITTED', usageScope: 'BOTH', revision: 1, requestedCount: 110, itemCount: 110, excludedCount: 0,
    createdBy: id(1), submittedBy: id(1), approvedBy: null, rejectedBy: null, supersededBy: null, decisionReason: null,
    createdAt: '2026-12-28T07:00:00Z', submittedAt: '2026-12-28T07:00:00Z', approvedAt: null, rejectedAt: null, updatedAt: '2026-12-28T07:00:00Z'};
  const nullable = {
    WorkbookImport: ['errorDetail', 'submittedReleaseId'],
    ReleaseSummary: ['submittedBy', 'approvedBy', 'rejectedBy', 'supersededBy', 'decisionReason', 'submittedAt', 'approvedAt', 'rejectedAt']
  };
  for (const [schema, fields] of Object.entries(nullable)) {
    for (const field of fields) {
      const property = schemas[schema]?.properties?.[field];
      if (!property) throw Error('Missing workbook V3 field ' + schema + '.' + field);
      schemas[schema].properties[field] = {anyOf: [property, {type: 'null'}]};
    }
  }

  add('get', '/api/v1/staff/workbook-imports/{id}/correction-file', 'Unduh file perbaikan', group, 'staff', null,
    'Salinan file Excel yang diunggah. Sel bermasalah berwarna merah dan alasannya ada di kolom Catatan Sistem. File ini bisa diperbaiki lalu diunggah lagi.',
    {binary: true, mime: xlsx, errors: ['404 NOT_FOUND', '409 NO_INVALID_ROWS', '409 TEMPLATE_V3_REQUIRED', '410 IMPORT_TRASHED'],
      notes: ['File XLSM dikembalikan sebagai XLSM.', 'Koreksi yang dibuat lewat web tidak ikut ditulis ke file ini.']});
  add('post', '/api/v1/staff/workbook-imports/{id}/submit', 'Kirim paket ke admin', group, 'staff', 'ReleaseSummary',
    'Menyimpan, menerbitkan, dan mengirim semua soal ke antrean persetujuan admin dalam satu transaksi. Hanya untuk unggahan V3 yang semua barisnya valid.',
    {request: 'MutationReason',
      errors: ['404 NOT_FOUND', '409 WORKBOOK_NOT_READY', '409 TEMPLATE_V3_REQUIRED', '409 CANDIDATE_STALE', '409 QUESTION_WITHDRAWN', '409 SOURCE_ARCHIVED', '410 IMPORT_TRASHED'],
      notes: ['Permintaan ulang mengembalikan release yang sama. Release baru hanya dibuat jika release sebelumnya ditolak admin.',
        'Release memuat semua soal terbit pada sumber yang sama, karena persetujuan menggantikan release sebelumnya.',
        'Admin memutuskan lewat /api/v1/admin/question-set-releases/{id}/approve atau /reject.']});

  const upload = existing.find(x => x.path === '/api/v1/staff/workbook-imports' && x.method === 'post');
  upload.description += ' Untuk template V3, Nama Paket, Tahun, dan Dipakai Untuk di sheet INFO_PAKET harus sama dengan metadata.';
  upload.errors = [...(upload.errors ?? []), '400 TEMPLATE_METADATA_MISMATCH / TEMPLATE_SCOPE_REQUIRED / TEMPLATE_SCOPE_MISMATCH'];
  const detail = existing.find(x => x.path === '/api/v1/staff/workbook-imports/{id}' && x.method === 'get');
  detail.description += ' errorDetail menjelaskan sheet atau sel penyebab file gagal dibaca. submittedReleaseId terisi setelah paket dikirim ke admin.';
  const candidates = existing.find(x => x.path === '/api/v1/staff/workbook-imports/{id}/candidates');
  candidates.description += ' validationIssues berisi penjelasan berbahasa Indonesia untuk setiap kode di validationErrors.';
}
