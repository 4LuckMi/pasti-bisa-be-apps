import fs from 'node:fs';
const read=name=>JSON.parse(fs.readFileSync(new URL(name,import.meta.url),'utf8').replace(/^\uFEFF/,''));
const file=new URL('PastiSiap-Backend.postman_collection.json',import.meta.url),c=read('PastiSiap-Backend.postman_collection.json');
const inventory=read('../docs/backend/endpoint-inventory.json'),examples=read('../docs/backend/api-examples.json');
for(const [key,value]of Object.entries({publicationRevision:'0',publishedVersionId:'',candidateValidationStatus:'INVALID',candidateSaveStatus:'UNSAVED',usageScope:'BOTH'}))if(!c.variable.some(v=>v.key===key))c.variable.push({key,value,type:'string'});
const folder={name:'Question staff - publication and action queue',description:'Login petugas dan ambil CSRF. Baca publication sebelum unpublish/republish. Mutasi dijalankan satu per satu; jangan Run Folder untuk mengubah semua target.',item:[]};
for(const ep of inventory.filter(x=>x.group==='Revisi publikasi dan antrean petugas')){
 let url='{{baseUrl}}'+ep.path.replace('{id}',ep.path.includes('/workbook-imports/')?'{{workbookBatchId}}':'{{questionId}}');
 if(ep.path.endsWith('/action-queue'))url+='?offset=0&limit=20';
 const request={method:ep.method.toUpperCase(),url,header:[],description:ep.description};
 if(ep.request){request.header=[{key:'X-CSRF-TOKEN',value:'{{csrfToken}}'},{key:'Content-Type',value:'application/json'}];const body=structuredClone(examples[ep.request]);body.reason='{{operationReason}}';if(ep.request==='PublicationRequest'){body.expectedPublishedVersionId='{{publishedVersionId}}';body.expectedRevision='__REV__';}request.body={mode:'raw',raw:JSON.stringify(body,null,2).replace('"__REV__"','{{publicationRevision}}'),options:{raw:{language:'json'}}};}
 const scripts=["pm.test('HTTP 200',()=>pm.response.to.have.status(200));"];
 if(ep.response==='PublicationState')scripts.push("if(pm.response.code===200){const s=pm.response.json();pm.collectionVariables.set('publicationRevision',String(s.revision));pm.collectionVariables.set('publishedVersionId',s.publishedVersionId||'');}");
 folder.item.push({name:request.method+' '+ep.title,request,event:[{listen:'test',script:{type:'text/javascript',exec:scripts}}]});
}
folder.item.push({name:'GET Filter workbook candidates',request:{method:'GET',header:[],url:'{{baseUrl}}/api/v1/staff/workbook-imports/{{workbookBatchId}}/candidates?validationStatus={{candidateValidationStatus}}&saveStatus={{candidateSaveStatus}}&offset=0&limit=20',description:'summary mengikuti batch/sheet, total mengikuti filter. Hapus query status untuk semua kandidat.'}});
let i=c.item.findIndex(x=>x.name===folder.name);if(i<0)c.item.push(folder);else c.item[i]=folder;
fs.writeFileSync(file,JSON.stringify(c,null,2)+'\n');console.log('Updated staff revision requests.');
