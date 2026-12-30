// Folder Postman untuk pembayaran, voucher, asesmen awal, rilis soal, form, poin, event, dan analitik.
// Isi request diambil dari inventory dan contoh hasil generate-reference.mjs.
import fs from 'node:fs';

const read = name => JSON.parse(fs.readFileSync(new URL(name, import.meta.url), 'utf8').replace(/^\uFEFF/, ''));
const file = new URL('PastiSiap-Backend.postman_collection.json', import.meta.url);
const collection = read('PastiSiap-Backend.postman_collection.json');
const inventory = read('../docs/backend/endpoint-inventory.json');
const examples = read('../docs/backend/api-examples.json');
const webhook = '/api/v1/payments/webhooks/midtrans';

const folders = [
  {name: 'Student - checkout and payment', group: 'Checkout dan pembayaran', key: 'checkoutKey',
    note: 'Pakai kredensial Midtrans sandbox. Webhook tidak disertakan karena hanya dikirim Midtrans dengan signature yang sah.',
    ids: {id: 'checkoutOrderId'}, save: {'POST /api/v1/checkout-sessions': {checkoutOrderId: 'id'}}},
  {name: 'Practice by category', group: 'Latihan per kategori', note: 'Endpoint /admin memakai akun admin. Pilih examTypeId sebelum mengubah batas.'},
  {name: 'Student - trial result', group: 'Skor coba 5 soal', note: 'completedAt harus dalam 7 hari terakhir. Hasil pertama yang disimpan.'},
  {name: 'Admin - vouchers', group: 'Admin voucher', note: 'Isi planId dan sesuaikan masa berlaku sebelum membuat voucher.',
    ids: {id: 'voucherId'}, save: {'POST /api/v1/admin/vouchers': {voucherId: 'id'}}},
  {name: 'Student - initial assessment', group: 'Asesmen awal siswa', key: 'assessmentKey', note: 'Isi examTypeId, lalu mulai asesmen. Kosongkan assessmentKey untuk sesi baru.',
    ids: {id: 'assessmentAttemptId', position: 'questionPosition'},
    save: {'POST /api/v1/initial-assessments/attempts': {assessmentAttemptId: 'attemptId'}, 'POST /api/v1/initial-assessments/{examTypeId}/attempts': {assessmentAttemptId: 'attemptId'},
      'PUT /api/v1/initial-assessments/attempts/{id}/answers/{position}': {expectedRevision: 'revision'}}},
  {name: 'Staff and admin - initial assessment', group: 'Pengelolaan asesmen awal',
    note: 'assessmentQuestionVersionIdsJson harus berisi tepat 12 questionVersionId dari pencarian soal.',
    ids: {id: 'assessmentVersionId'}, revision: 'assessmentRevision',
    save: {'POST /api/v1/staff/initial-assessments': {assessmentVersionId: 'id', assessmentRevision: 'revision'}}},
  {name: 'Staff and admin - question releases', group: 'Rilis sumber soal', key: 'bulkPublishKey',
    note: 'Petugas membuat dan mengirim rilis, lalu admin memutuskan. Baca detail rilis agar releaseRevision terbaru.',
    ids: {id: 'releaseId'}, revision: 'releaseRevision', save: releaseCaptures()},
  {name: 'Staff - tryout forms', group: 'Form tryout', note: 'Versi blueprint harus sudah terbit dan soalnya berasal dari rilis yang disetujui.',
    ids: {id: 'formSetId', versionId: 'blueprintVersionId'},
    save: {'POST /api/v1/staff/blueprints/{blueprintId}/versions/{versionId}/form-sets': {formSetId: 'id', formId: 'forms[0].id'}}},
  {name: 'Student - integrity events', group: 'Pemantauan sesi tryout', key: 'integrityKey',
    note: 'Melebihi batas pelanggaran akan menutup sesi. Pakai sesi uji.', ids: {id: 'attemptId'}},
  {name: 'Points and quota', group: 'Poin dan kuota', key: 'pointsKey', note: 'Endpoint /admin memakai akun admin. Pilih managedUserId dengan sengaja sebelum koreksi poin.'},
  {name: 'Leaderboard events', group: 'Event leaderboard', key: 'eventKey',
    note: 'Sesuaikan semua tanggal event. Endpoint /admin memakai akun admin, sisanya akun siswa.',
    save: {'POST /api/v1/admin/leaderboards': {cohortId: 'cohortId'}, 'POST /api/v1/admin/leaderboards/weekly-challenges': {cohortId: 'cohortId'},
      'POST /api/v1/leaderboards/cohorts/{cohortId}/attempts': {attemptId: 'attemptId'}}},
  {name: 'Analytics', group: 'Analitik', note: 'Kirim kejadian pengunjung hanya ke lingkungan uji. Laporan memakai akun admin.'}
];

const variables = {checkoutOrderId: '', voucherId: '', assessmentVersionId: '', assessmentAttemptId: '', assessmentRevision: '0',
  assessmentQuestionVersionIdsJson: '[]', releaseId: '', releaseRevision: '0', formSetId: '', formId: '', cohortId: '', checkoutKey: '',
  assessmentKey: '', bulkPublishKey: '', integrityKey: '', pointsKey: '', eventKey: ''};
const pathVariables = {examTypeId: 'examTypeId', questionSetId: 'questionSetId', releaseId: 'releaseId', cohortId: 'cohortId', userId: 'managedUserId',
  blueprintId: 'blueprintId', versionId: 'blueprintVersionId'};
const bodyVariables = {planId: 'planId', examTypeId: 'examTypeId', scoringPolicyId: 'policyId', formId: 'formId', formSetId: 'formSetId', userId: 'managedUserId',
  questionId: 'questionId', expectedVersionId: 'questionVersionId', selectedOptionId: 'selectedOptionId', reason: 'operationReason'};

function releaseCaptures() {
  const release = {releaseId: 'id', releaseRevision: 'revision'};
  const staff = '/api/v1/staff/question-sets/{questionSetId}/releases';
  const admin = '/api/v1/admin/question-set-releases/{id}';
  return Object.fromEntries(['POST ' + staff, 'GET ' + staff + '/{releaseId}', 'POST ' + staff + '/{releaseId}/submit', 'GET ' + admin,
    'POST ' + admin + '/approve', 'POST ' + admin + '/reject'].map(operation => [operation, release]));
}

function requestBody(endpoint, folder) {
  // raw(...) menandai variabel yang bukan string agar tanda kutipnya dilepas.
  const raw = name => '__RAW__' + name + '__';
  const replace = (key, value) => {
    if (key === 'questionVersionIds') return raw('assessmentQuestionVersionIdsJson');
    if (key === 'questionIds') return [];
    if (key === 'eventId') return '{{integrityKey}}';
    if (key === 'clientEventId') return '{{$guid}}';
    if (key === 'occurredAt' || key === 'completedAt') return '{{$isoTimestamp}}';
    if (key === 'expectedRevision') return raw(endpoint.request === 'BulkPublishRequest' ? 'draftRevision' : folder.revision ?? 'expectedRevision');
    if (bodyVariables[key] && value !== null) return '{{' + bodyVariables[key] + '}}';
    if (Array.isArray(value)) return value.map(item => replace(null, item));
    if (value && typeof value === 'object') return Object.fromEntries(Object.entries(value).map(([name, item]) => [name, replace(name, item)]));
    return value;
  };
  const json = JSON.stringify(replace(null, examples[endpoint.request]), null, 2).replace(/"__RAW__(\w+?)__"/g, '{{$1}}');
  return {mode: 'raw', raw: json, options: {raw: {language: 'json'}}};
}

function requestUrl(endpoint, folder) {
  const path = endpoint.path.replace(/\{([^}]+)\}/g, (_, name) => {
    const variable = folder.ids?.[name] ?? pathVariables[name];
    if (!variable) throw Error('No Postman variable for ' + endpoint.path);
    return '{{' + variable + '}}';
  });
  const isPage = endpoint.method === 'get' && examples[endpoint.response]?.items && 'offset' in examples[endpoint.response];
  const query = [endpoint.sampleQuery, isPage && 'offset=0&limit=20'].filter(Boolean).join('&');
  return '{{baseUrl}}' + path + (query ? '?' + query : '');
}

function entry(endpoint, folder) {
  const method = endpoint.method.toUpperCase();
  const header = [];
  if (method !== 'GET') header.push({key: 'X-CSRF-TOKEN', value: '{{csrfToken}}', type: 'text'});
  if (endpoint.request) header.push({key: 'Content-Type', value: 'application/json', type: 'text'});
  if (endpoint.idempotency) header.push({key: 'Idempotency-Key', value: `{{${folder.key}}}`, type: 'text'});

  const request = {method, header, url: requestUrl(endpoint, folder), description: [endpoint.description, ...(endpoint.notes ?? [])].join('\n\n')};
  if (endpoint.request) request.body = requestBody(endpoint, folder);

  const tests = [`pm.test('HTTP ${endpoint.status}', () => pm.response.to.have.status(${endpoint.status}));`];
  for (const [variable, field] of Object.entries(folder.save?.[method + ' ' + endpoint.path] ?? {})) {
    tests.push(`if (pm.response.code < 300) pm.collectionVariables.set('${variable}', String(pm.response.json().${field}));`);
  }
  const event = [{listen: 'test', script: {type: 'text/javascript', exec: tests}}];
  if (endpoint.idempotency) {
    const key = folder.key;
    event.unshift({listen: 'prerequest', script: {type: 'text/javascript',
      exec: [`if (!pm.collectionVariables.get('${key}')) pm.collectionVariables.set('${key}', pm.variables.replaceIn('{{$guid}}'));`]}});
  }
  return {name: method + ' ' + endpoint.title, request, event, response: []};
}

for (const definition of folders) {
  const endpoints = inventory.filter(endpoint => endpoint.group === definition.group && endpoint.path !== webhook);
  if (!endpoints.length) throw Error('Empty Postman group ' + definition.group);
  const keyNote = definition.key ? ` Key idempotensi disimpan di ${definition.key}; kosongkan sebelum operasi baru.` : '';
  const folder = {name: definition.name, description: 'Ambil CSRF setelah login. ' + definition.note + keyNote + ' Jangan memakai Run Folder untuk mutasi yang belum ditinjau.',
    item: endpoints.map(endpoint => entry(endpoint, definition))};
  const index = collection.item.findIndex(item => item.name === folder.name);
  if (index < 0) collection.item.push(folder);
  else collection.item[index] = folder;
}
for (const [key, value] of Object.entries(variables)) {
  if (!collection.variable.some(variable => variable.key === key)) collection.variable.push({key, value, type: 'string'});
}
fs.writeFileSync(file, JSON.stringify(collection, null, 2) + '\n');
console.log('Updated ' + folders.length + ' module folders');
