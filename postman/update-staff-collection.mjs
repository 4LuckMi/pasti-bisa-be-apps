import fs from 'node:fs';
const file=new URL('PastiSiap-Backend.postman_collection.json',import.meta.url);
const c=JSON.parse(fs.readFileSync(file,'utf8'));
const folder={name:'Staff - collection summary and reviewed publish',description:'V17. QUESTION_STAFF session. Summary counts all sheets; draft/published use the latest master version and differ from pool eligibility. Mutations require CSRF.',item:[]};
function add(name,method,path,description,body,script=[]) {
 folder.item.push({name,request:{method,url:'{{baseUrl}}/api/v1/staff'+path,description,
  header:method==='POST'?[{key:'Content-Type',value:'application/json'},{key:'X-CSRF-TOKEN',value:'{{csrfToken}}'}]:[],
  ...(body?{body:{mode:'raw',raw:body}}:{})},event:[{listen:'test',script:{type:'text/javascript',exec:["pm.test('HTTP 200',()=>pm.response.to.have.status(200));",...script]}}]});
}
add('Collection stages and metadata','GET','/uploads/{{uploadBatchId}}/summary','One consistent snapshot: invalidUnsavedCount, validUnsavedCount, draftCount, publishedCount, poolEligibleCount, snapshotToken. revision is import revision for trash; it is not a question revision. A trashed collection returns 410.');
add('Global upload history search','GET','/upload-history?search={{collectionSearch}}&stage=READY&trashed=false&offset=0&limit=20','Search source/file across all pages. Optional examTypeId and stage=CORRECTION|READY|DRAFT|PUBLISHED. Returns stage counts on each card.');
add('Read reviewed draft token','GET','/questions/{{questionId}}/draft','Review the actual contents before publishing; revision 0 is valid.',null,["if(pm.response.code===200){const d=pm.response.json(); pm.collectionVariables.set('reviewVersionId',d.question.versionId); pm.collectionVariables.set('reviewRevision',d.revision);}"]);
const body='{\n  "expectedVersionId": "{{reviewVersionId}}",\n  "expectedRevision": {{reviewRevision}},\n  "reason": "Isi, kunci dan pembahasan telah diperiksa"\n}';
add('Publish reviewed version atomically','POST','/questions/{{questionId}}/publish','Checks the supplied version and revision while locked. 409 REVISION_CONFLICT means reload and review again. No body/empty object remains legacy for backward compatibility.',body);
add('Strict reviewed publish','POST','/questions/{{questionId}}/publish-reviewed','Same atomic operation, but tokens and reason are always required. Exact replay does not duplicate review audit.',body);
for(const [key,value] of Object.entries({collectionSearch:'',reviewVersionId:'',reviewRevision:'0'}))if(!c.variable.some(v=>v.key===key))c.variable.push({key,value,type:'string'});
const index=c.item.findIndex(v=>v.name===folder.name);if(index<0)c.item.push(folder);else c.item[index]=folder;
fs.writeFileSync(file,JSON.stringify(c,null,2)+'\n');
