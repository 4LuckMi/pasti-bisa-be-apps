import fs from 'node:fs';
const file=new URL('PastiSiap-Backend.postman_collection.json',import.meta.url);
const c=JSON.parse(fs.readFileSync(file,'utf8'));
const folder={name:'Student - real uploaded question sources',description:'CUSTOMER session. Only reviewed, published questions appear. Source tryout uses all available published subtests; practice selects one subtest. Continue with existing answer/finalize/result/review requests.',item:[]};
function add(name,method,path,description,body,script=[]) {
  folder.item.push({name,request:{method,url:'{{baseUrl}}/api/v1'+path,description,
    header:method==='POST'?[{key:'Content-Type',value:'application/json'},{key:'X-CSRF-TOKEN',value:'{{csrfToken}}'},{key:'Idempotency-Key',value:'{{startKey}}'}]:[],
    ...(body?{body:{mode:'raw',raw:JSON.stringify(body,null,2)}}:{})},event:[
      ...(method==='POST'?[{listen:'prerequest',script:{type:'text/javascript',exec:["if(!pm.collectionVariables.get('startKey')) pm.collectionVariables.set('startKey',pm.variables.replaceIn('{{$guid}}'));"]}}]:[]),
      {listen:'test',script:{type:'text/javascript',exec:["pm.test('HTTP 200',()=>pm.response.to.have.status(200));",...script]}}
    ]});
}
add('List published tryout sources','GET','/catalog/question-sets?mode=TRYOUT&limit=12&offset=0','Optional category, examTypeId, sourceYear and search. Empty items is valid. No dummy fallback.',null,["if(pm.response.code===200 && pm.response.json().items.length) pm.collectionVariables.set('studentSourceId',pm.response.json().items[0].id);"]);
add('List published practice sources','GET','/catalog/question-sets?mode=PRACTICE&limit=12&offset=0','Only PRACTICE/BOTH sources containing published questions.',null,["if(pm.response.code===200 && pm.response.json().items.length) pm.collectionVariables.set('studentSourceId',pm.response.json().items[0].id);"]);
add('Source and subtests','GET','/catalog/question-sets/{{studentSourceId}}?mode=PRACTICE','Returns published counts, subtests and timing. No answer keys or original workbook.',null,["if(pm.response.code===200 && pm.response.json().sections.length) pm.collectionVariables.set('studentSubtestId',pm.response.json().sections[0].subtestId);"]);
const save=["if(pm.response.code===200) pm.collectionVariables.set('attemptId',pm.response.json().attemptId);"];
add('Start source tryout','POST','/question-sets/{{studentSourceId}}/attempts','Uses all published questions, 120 seconds/question, binary index 0-100. Daily quota and UNSEEN_TODAY apply. Clear startKey for a new session. A partial source is a practice tryout, not a complete official exam.',{mode:'TRYOUT'},save);
add('Start source practice','POST','/question-sets/{{studentSourceId}}/attempts','Select one subtest; questionCount 1-50 or omit for min(10,stock). RECYCLE_OLDEST, no tryout quota. Clear startKey after using a different request.',{mode:'PRACTICE',subtestId:'{{studentSubtestId}}',questionCount:1},save);
for(const key of ['studentSourceId','studentSubtestId'])if(!c.variable.some(v=>v.key===key))c.variable.push({key,value:'',type:'string'});
const index=c.item.findIndex(v=>v.name===folder.name);if(index<0)c.item.push(folder);else c.item[index]=folder;
fs.writeFileSync(file,JSON.stringify(c,null,2)+'\n');
