import fs from 'node:fs';

const file = new URL('PastiSiap-Backend.postman_collection.json', import.meta.url);
const collection = JSON.parse(fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, ''));
const base = '{{baseUrl}}/api/v1/staff/workbook-imports/{{workbookBatchId}}';
const okTest = [{listen: 'test', script: {type: 'text/javascript', exec: ["pm.test('HTTP 200',()=>pm.response.to.have.status(200));"]}}];
const folder = {
  name: 'Template V3 - file perbaikan dan kirim ke admin',
  description: 'Login QUESTION_STAFF. Isi workbookBatchId dari hasil unggah template V3 dan tunggu status READY.',
  item: [
    {
      name: 'GET Download correction file',
      request: {method: 'GET', header: [], url: base + '/correction-file', description: 'Excel dengan sel merah dan kolom Catatan Sistem. 409 NO_INVALID_ROWS jika semua baris valid.'},
      event: okTest
    },
    {
      name: 'POST Submit package to admin',
      request: {
        method: 'POST',
        header: [{key: 'Content-Type', value: 'application/json'}, {key: 'X-CSRF-TOKEN', value: '{{csrfToken}}'}],
        url: base + '/submit',
        body: {mode: 'raw', raw: '{\n  "reason": "Soal, kunci, dan pembahasan sudah dicocokkan"\n}'},
        description: 'Simpan, terbitkan, dan kirim semua soal ke antrean admin. 409 WORKBOOK_NOT_READY jika masih ada baris bermasalah.'
      },
      event: okTest
    }
  ]
};
const index = collection.item.findIndex(x => x.name === folder.name);
if (index < 0) collection.item.push(folder);
else collection.item[index] = folder;
fs.writeFileSync(file, JSON.stringify(collection, null, 2) + '\n');
