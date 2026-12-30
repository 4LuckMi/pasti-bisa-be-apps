import fs from 'node:fs';
const file=new URL('PastiSiap-Backend.postman_collection.json',import.meta.url);
const c=JSON.parse(fs.readFileSync(file,'utf8'));
const folder={name:'Admin - catalog preview visibility and replay',description:'V18. PLATFORM_ADMIN session. Fill taxonomy/source/policy IDs from the existing admin lists. Preview does not save a version. Retain keys and bodies for timeout retries; clear the relevant key for a new action. Status now requires revision.',item:[]};
function add(name,method,path,description,body,{status=200,tests=[],pre=[],key}={}){
 folder.item.push({name,request:{method,url:'{{baseUrl}}/api/v1/admin'+path,description,
  header:method==='GET'?[]:[{key:'Content-Type',value:'application/json'},{key:'X-CSRF-TOKEN',value:'{{csrfToken}}'},...(key?[{key:'Idempotency-Key',value:`{{${key}}}`}]:[])],
  ...(body?{body:{mode:'raw',raw:JSON.stringify(body,null,2)}}:{})},event:[
   ...(pre.length?[{listen:'prerequest',script:{type:'text/javascript',exec:pre}}]:[]),
   {listen:'test',script:{type:'text/javascript',exec:[`pm.test('HTTP ${status}',()=>pm.response.to.have.status(${status}));`,...tests]}}
  ]});
}
const captureDetail="if(pm.response.code===200){const d=pm.response.json(); pm.collectionVariables.set('blueprintRevision',d.blueprint.revision); pm.collectionVariables.set('adminExpectedActiveVersionJson',JSON.stringify(d.blueprint.activeVersionId));}";
const composition={durationSeconds:600,scoringPolicyId:'{{policyId}}',sections:[{subtestId:'{{subtestId}}',questionCount:2,questionSetIds:['{{questionSetId}}'],difficultyQuotas:[],repeatPolicy:'RECYCLE_OLDEST'}]};
add('Create curated package with replay protection','POST','/blueprints','Key same + body same returns the original response. Clear adminCreateKey for a new package; the prerequest script sets a unique code. 409 on key/body mismatch.',{examTypeId:'{{examTypeId}}',code:'{{adminPackageCode}}',title:'Paket {{adminPackageCode}}',reason:'Membuat paket kurasi admin'},
 {status:201,key:'adminCreateKey',pre:["if(!pm.collectionVariables.get('adminCreateKey')){const key=pm.variables.replaceIn('{{$guid}}');pm.collectionVariables.set('adminCreateKey',key);pm.collectionVariables.set('adminPackageCode','ADMIN_'+key.replace(/-/g,''));pm.collectionVariables.set('adminVersionKey','');}"],tests:["if(pm.response.code===201){const d=pm.response.json();pm.collectionVariables.set('blueprintId',d.id);pm.collectionVariables.set('blueprintRevision',d.revision);pm.collectionVariables.set('adminExpectedActiveVersionJson',JSON.stringify(d.activeVersionId));}"]});
add('Preview unsaved composition','POST','/blueprints/{{blueprintId}}/preview-readiness','Read only. Returns ready, available/shortage/reasons per subtest plus policy/source metadata. Does not write a new version. Global stock, not personal repeat/quota eligibility.',composition);
add('Save version with replay protection','POST','/blueprints/{{blueprintId}}/versions','Use the exact body/key for a retry. Clear adminVersionKey when changing composition.',{...composition,reason:'Menyimpan komposisi setelah preview'},
 {status:201,key:'adminVersionKey',pre:["if(!pm.collectionVariables.get('adminVersionKey'))pm.collectionVariables.set('adminVersionKey',pm.variables.replaceIn('{{$guid}}'));"],tests:["if(pm.response.code===201)pm.collectionVariables.set('blueprintVersionId',pm.response.json().id);"]});
add('Read package metadata and current revision','GET','/blueprints/{{blueprintId}}','Always reload after replay or 409 before another mutation. Policy/source metadata are included in versions.',null,{tests:[captureDetail]});
add('Diagnose visibility and global pool','GET','/blueprints/{{blueprintId}}/visibility','visibleInCatalog follows base catalog conditions, globalPoolReady is separate, personallyChecked is false. Inspect root reasons and per-section reasons/shortages.');
// A JSON null or quoted UUID is injected directly, never an empty-string UUID.
add('Publish saved package version','POST','/blueprints/{{blueprintId}}/versions/{{blueprintVersionId}}/publish','Checks expected active pointer and live stock again.',{expectedActiveVersionId:'__ACTIVE_VERSION_JSON__',reason:'Menerbitkan paket setelah pemeriksaan stok'},{tests:[captureDetail]});
folder.item.at(-1).request.body.raw=folder.item.at(-1).request.body.raw.replace('"__ACTIVE_VERSION_JSON__"','{{adminExpectedActiveVersionJson}}');
add('Archive package with revision check','PATCH','/blueprints/{{blueprintId}}/status','Missing token: 400. Stale revision: 409 REVISION_CONFLICT. Reload; do not silently overwrite another admin change.',{status:'ARCHIVED',expectedRevision:'__REVISION__',reason:'Mengarsipkan paket secara eksplisit'},{tests:[captureDetail]});
folder.item.at(-1).request.body.raw=folder.item.at(-1).request.body.raw.replace('"__REVISION__"','{{blueprintRevision}}');
add('Preview question source availability','GET','/question-sets/{{questionSetId}}/availability','Returns published stock, practice catalog visibility, active tryout references, stable warnings, revision and calculatedAt.',null,{tests:["if(pm.response.code===200)pm.collectionVariables.set('questionSourceRevision',pm.response.json().source.revision);"]});
add('Publish question source to students','PATCH','/question-sets/{{questionSetId}}/publication','Approving a release does not publish it. Add practiceSections [{subtestId,questionCount}] to set the questions per practice session. Send published=false to withdraw. 409 SOURCE_NOT_APPROVED, SOURCE_ARCHIVED or SOURCE_STATUS_STALE.',{published:true,expectedRevision:'__SOURCE_REVISION__',reason:'Materi sudah diperiksa dan siap untuk siswa'},{tests:["if(pm.response.code===200)pm.collectionVariables.set('questionSourceRevision',pm.response.json().source.revision);"]});
folder.item.at(-1).request.body.raw=folder.item.at(-1).request.body.raw.replace('"__SOURCE_REVISION__"','{{questionSourceRevision}}');
add('Archive question source with revision check','PATCH','/question-sets/{{questionSetId}}/status','Affects only new sessions. Stale revision returns 409 SOURCE_STATUS_STALE; reload availability before retrying.',{status:'ARCHIVED',expectedRevision:'__SOURCE_REVISION__',reason:'Menghentikan sumber latihan selama peninjauan materi'},{tests:["if(pm.response.code===200)pm.collectionVariables.set('questionSourceRevision',pm.response.json().source.revision);"]});
folder.item.at(-1).request.body.raw=folder.item.at(-1).request.body.raw.replace('"__SOURCE_REVISION__"','{{questionSourceRevision}}');
for(const [key,value]of Object.entries({adminCreateKey:'',adminVersionKey:'',adminPackageCode:'',blueprintRevision:'0',adminExpectedActiveVersionJson:'null',questionSourceRevision:'0'}))if(!c.variable.some(v=>v.key===key))c.variable.push({key,value,type:'string'});
function updateExisting(items){for(const item of items){if(item.item)updateExisting(item.item);const r=item.request;if(!r)continue;const path=typeof r.url==='string'?r.url:r.url?.raw??'';
 if(r.method==='PATCH'&&/\/admin\/blueprints\/[^/]+\/status(?:\?|$)/.test(path)&&r.body?.mode==='raw'){
  try{const b=JSON.parse(r.body.raw);b.expectedRevision='__REVISION__';r.body.raw=JSON.stringify(b,null,2).replace('"__REVISION__"','{{blueprintRevision}}');}catch{}
 }
 if(r.method==='GET'&&/\/admin\/blueprints\/\{\{[^}]+\}\}(?:\?|$)/.test(path)){
  item.event??=[];if(!item.event.some(e=>e.listen==='test'&&e.script?.exec?.includes(captureDetail)))item.event.push({listen:'test',script:{type:'text/javascript',exec:[captureDetail]}});
 }
}}
updateExisting(c.item);
const index=c.item.findIndex(v=>v.name===folder.name);if(index<0)c.item.push(folder);else c.item[index]=folder;
fs.writeFileSync(file,JSON.stringify(c,null,2)+'\n');
