// Supplemental source-reviewed contract. Does not overwrite the historical runtime snapshot.
import fs from 'node:fs';
const raw=JSON.parse(fs.readFileSync(new URL('backend/openapi-runtime.json',import.meta.url),'utf8'));
const all=structuredClone(raw.components.schemas);
const ref=n=>({$ref:'#/components/schemas/'+n}),uuid={type:'string',format:'uuid'},str={type:'string'},bool={type:'boolean'},count={type:'integer',format:'int64',minimum:0};
const array=n=>({type:'array',items:ref(n)});
function object(properties,required=Object.keys(properties)){return {type:'object',properties,required};}
all.BlueprintResponse.properties.revision=count;
all.QuestionSource.properties.revision=count;
all.SourceMetadata=object({id:uuid,code:str,title:str,sourceYear:{type:'integer',minimum:1900,maximum:2200},status:str,usageScope:{type:'string',enum:['PRACTICE','TRYOUT','BOTH']}});
all.BlueprintSection.properties.sources=array('SourceMetadata');
all.BlueprintVersion.properties.scoringPolicy=ref('PolicyResponse');
all.BlueprintStatusRequest.properties.expectedRevision=count;
all.BlueprintStatusRequest.required=[...new Set([...(all.BlueprintStatusRequest.required??[]),'expectedRevision'])];
all.PreviewRequest=object(Object.fromEntries(['durationSeconds','scoringPolicyId','sections'].map(k=>[k,structuredClone(all.BlueprintVersionRequest.properties[k])])));
all.SectionReadiness=object({subtestId:uuid,subtestName:str,questionCount:{type:'integer',minimum:1},available:count,shortage:count,reasons:{type:'array',items:str},sources:array('SourceMetadata')});
all.CompositionPreview=object({blueprintId:uuid,durationSeconds:{type:'integer'},scoringPolicy:ref('PolicyResponse'),ready:bool,sections:array('SectionReadiness')});
all.BlueprintVisibility=object({blueprintId:uuid,activeVersionId:{anyOf:[uuid,{type:'null'}]},revision:count,visibleInCatalog:bool,globalPoolReady:bool,personallyChecked:{type:'boolean',const:false},reasons:{type:'array',items:str},sections:array('SectionReadiness')});
all.QuestionSourceAvailabilitySource=object({id:uuid,status:{type:'string',enum:['ACTIVE','ARCHIVED']},revision:count,usageScope:{type:'string',enum:['PRACTICE','TRYOUT','BOTH']},publishedCount:count,publishedToStudents:bool,practiceConfigured:bool,practiceSections:{type:'array',items:object({subtestId:uuid,code:{type:'string'},name:{type:'string'},availableCount:count,questionCount:count})}});
all.QuestionSourceAvailability=object({source:ref('QuestionSourceAvailabilitySource'),visibleInPracticeCatalog:bool,referencingActiveTryoutCount:count,warnings:{type:'array',items:{type:'string',enum:['AFFECTS_PRACTICE_CATALOG','AFFECTS_ACTIVE_TRYOUTS']}},calculatedAt:{type:'string',format:'date-time'}});
all.QuestionSourceStatusRequest=object({status:{type:'string',enum:['ACTIVE','ARCHIVED']},expectedRevision:count,reason:{type:'string',minLength:1,maxLength:500}});
all.QuestionSourcePublicationRequest=object({published:bool,practiceSections:{type:'array',minItems:1,maxItems:100,items:object({subtestId:uuid,questionCount:{type:'integer',minimum:0,maximum:50}})},expectedRevision:count,reason:{type:'string',minLength:1,maxLength:500}});
all.QuestionSourcePublicationRequest.required=['published','expectedRevision','reason'];
all.ApiError=object({code:str,message:str,requestId:str,fieldErrors:{type:'object',additionalProperties:str}});
const paths={};
function add(method,path,response,{request,status=200,description,key=false}={}){
 const parameters=[...(path.includes('{id}')?[{name:'id',in:'path',required:true,schema:uuid}]:[]),
  ...(path.includes('{versionId}')?[{name:'versionId',in:'path',required:true,schema:uuid}]:[]),
  ...(method!=='get'?[{name:'X-CSRF-TOKEN',in:'header',required:true,schema:str}]:[]),
  ...(key?[{name:'Idempotency-Key',in:'header',required:false,schema:{type:'string',pattern:'^[A-Za-z0-9._:-]{8,128}$'},description:'Use the same key/body for a timeout retry. Without key, legacy operation has no replay protection.'}]:[])];
 paths[path]??={};paths[path][method]={description,security:[{SessionCookie:[]}],parameters,
  ...(request?{requestBody:{required:true,content:{'application/json':{schema:ref(request)}}}}:{}),
  responses:{[status]:{description:'Success',content:{'application/json':{schema:ref(response)}}},
   ...Object.fromEntries([400,401,403,404,409].map(s=>[s,{description:s===409?'Concurrency, eligibility or idempotency conflict':'Request or access error',content:{'application/json':{schema:ref('ApiError')}}}]))}};
}
add('get','/blueprints','PageResponseBlueprintResponse',{description:'Curated TRYOUT blueprints only; source-session snapshots excluded. Existing search/status/offset/limit filters remain available.'});
paths['/blueprints'].get.parameters.push(...['search','status'].map(name=>({name,in:'query',required:false,schema:str})),{name:'offset',in:'query',schema:count},{name:'limit',in:'query',schema:{type:'integer',minimum:1,maximum:100}});
add('get','/blueprints/{id}','BlueprintDetail',{description:'Current package revision plus version policy/source metadata. Source-session IDs return 404.'});
add('post','/blueprints','BlueprintResponse',{request:'BlueprintRequest',status:201,key:true,description:'Create curated package; keyed replay returns original response without duplicate create/audit.'});
add('post','/blueprints/{id}/versions','BlueprintVersion',{request:'BlueprintVersionRequest',status:201,key:true,description:'Create immutable composition version. Replay key includes target package and DTO body.'});
add('post','/blueprints/{id}/preview-readiness','CompositionPreview',{request:'PreviewRequest',description:'Read-only global stock preview from unsaved composition. No new version is stored; validates the same scope/rules as save.'});
add('get','/blueprints/{id}/visibility','BlueprintVisibility',{description:'Base catalog visibility and global pool readiness are distinct. personallyChecked=false; user quota, exposure and active attempt not checked.'});
add('patch','/blueprints/{id}/status','BlueprintDetail',{request:'BlueprintStatusRequest',description:'expectedRevision is required, including zero. Stale token returns 409 REVISION_CONFLICT; successful update advances revision.'});
add('post','/blueprints/{id}/versions/{versionId}/publish','BlueprintDetail',{request:'PublishRequest',description:'Retains expectedActiveVersionId CAS and rechecks global stock. Publication advances package revision.'});
add('get','/question-sets/{id}/availability','QuestionSourceAvailability',{description:'Impact snapshot for Admin confirmation. Counts are informational and calculated in one repeatable-read transaction.'});
add('patch','/question-sets/{id}/status','QuestionSourceAvailability',{request:'QuestionSourceStatusRequest',description:'Archive or reactivate a learning source for new sessions. Stale expectedRevision returns 409 SOURCE_STATUS_STALE; successful changes are audited with before/after state.'});
add('patch','/question-sets/{id}/publication','QuestionSourceAvailability',{request:'QuestionSourcePublicationRequest',description:'Publish or withdraw an approved learning source for students. Approving a release never publishes it. practiceSections sets the most questions per practice session (1-50 in total); omit it to keep the saved mapping. Returns 409 SOURCE_NOT_APPROVED, SOURCE_ARCHIVED or SOURCE_STATUS_STALE.'});
const selected={};function collect(value){if(!value||typeof value!=='object')return;if(value.$ref){const name=value.$ref.split('/').at(-1);if(!all[name])throw Error('Missing schema '+name);if(!selected[name]){selected[name]=all[name];collect(all[name]);}}for(const v of Object.values(value))collect(v);}
collect(paths);
const spec={openapi:'3.1.0',info:{title:'PastiSiap admin catalog V18 — source-reviewed supplement',version:'2026-11-23',description:'Contract for the implemented V18 source, not a claim about deployment or a refreshed runtime snapshot. See docs/admin/admin-catalog-adjustments.md.'},servers:[{url:'http://localhost:8080/api/v1/admin'}],paths,components:{securitySchemes:{SessionCookie:{type:'apiKey',in:'cookie',name:'JSESSIONID'}},schemas:selected}};
fs.writeFileSync(new URL('admin/admin-catalog-openapi.json',import.meta.url),JSON.stringify(spec,null,2)+'\n');
console.log('Admin contract: '+Object.values(paths).reduce((n,v)=>n+Object.keys(v).length,0)+' operations, '+Object.keys(selected).length+' schemas');
