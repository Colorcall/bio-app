// Real H5 form handlers + real isolated backend. Never forwards a business write to port 48081.
if (!process.env.BIO_TEST_PASSWORD) throw new Error('Set BIO_TEST_PASSWORD for the test account.');
const assert = require('node:assert/strict'), fs = require('node:fs'), crypto = require('node:crypto');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const BASE=process.env.FIELD_SYNC_APP || 'http://localhost:5176';
const API='http://127.0.0.1:48082/admin-api';
const OUT=process.env.MONITORING_RESULT_PATH || 'output/monitoring-20261118';
const PNG=Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aGfoAAAAASUVORK5CYII=','base64');
const photo={name:'monitoring-acceptance.png',mimeType:'image/png',buffer:PNG};
const extrasOnly=process.argv.includes('--extras');
const cases=[], diagnostics=[], pageErrors=[], submissions=[], uploads=[], forwardedRequests=[];
let token, networkFailure=false, uploadFailure=false, submitFailure=false, uploadCountdown=0, dropResponse=false, delayCreate=false;
const headers=()=>({'tenant-id':'1','Authorization':'Bearer '+token,'Content-Type':'application/json'});
async function api(path,body,method){ const r=await fetch(API+path,{method:method||(body?'POST':'GET'),headers:headers(),body:body?JSON.stringify(body):undefined});const result=await r.json();assert.equal(result.code,0,path+': '+JSON.stringify(result));return result.data; }
function save(){fs.mkdirSync(OUT,{recursive:true});fs.writeFileSync(OUT+(extrasOnly?'/extras-results.json':'/results.json'),JSON.stringify({updatedAt:new Date().toISOString(),backend:API,cases,diagnostics,pageErrors,submissions,uploads,forwardedRequests,realBusinessWritesToLive:0},null,2));}
const mainPaths={bird:'/animal/bird-monitor',mammal:'/animal/mammal-monitor',fish:'/fish/survey-event',amphibian:'/amphib/survey-event',reptile:'/reptile/survey-event',nest:'/animal/nest','nest-record':'/animal/nest-record',epidemic:'/animal/epidemic-record',plant:'/plant/monitor-record',site:'/plant/monitor-site',quadrat:'/plant/quadrat'};
async function vm(page,fn,arg){ return page.locator('.page-root').first().evaluate((root,{code,arg})=>{ let c=root.__vueParentComponent;while(c&&!c.setupState?.formData&&!c.setupState?.form)c=c.parent;if(!c)throw Error('Form component not found');return Function('s','arg',code)(c.proxy,arg); },{code:fn,arg}); }
async function pickPhoto(page,selector,fixture=photo){const event=page.waitForEvent('filechooser');await page.locator(selector).first().click({force:true});await(await event).setFiles(fixture);}
async function queue(page){return page.evaluate(()=>JSON.parse(localStorage.getItem('offline_records')||'[]'));}
async function sync(page,id){return page.evaluate(async id=>(await import('/src/utils/offline.ts')).syncOfflineRecords([id]),id);}
function strings(value){if(typeof value==='string')return[value];if(value&&typeof value==='object')return Object.values(value).flatMap(strings);return[];}
async function reviewAndRead(id,key){
 const pending=await api('/app/submission/get?id='+id); assert.equal(pending.status,0);
 await api('/app/submission/review',{id,approved:true,comment:'隔离测试 2026-11-18'},'PUT');
 const approved=await api('/app/submission/get?id='+id);assert.equal(approved.status,1);assert(approved.bizId);
 const record=await api(mainPaths[key]+(key==='plant'?'/detail?id=':'/get?id=')+approved.bizId);return{pending,record,bizId:approved.bizId};
}
(async()=>{
 token=(await api('/system/auth/login',{username: process.env.BIO_TEST_USERNAME || 'admin', password: process.env.BIO_TEST_PASSWORD})).accessToken;
 const browser=await chromium.launch({channel:'msedge',headless:true});
 try{
  const context=await browser.newContext({viewport:{width:390,height:844}});
  await context.addInitScript(({token})=>{localStorage.setItem('token',token);localStorage.setItem('tenantId','1');localStorage.setItem('userInfo',JSON.stringify({id:1,username:'admin',nickname:'隔离测试'}));},{token});
  let page=await context.newPage();page.setDefaultTimeout(15000);page.on('pageerror',e=>pageErrors.push(e.message));
  await context.route('**/admin-api/**',async route=>{
   const req=route.request(),url=new URL(req.url()),p=url.pathname;
   if(networkFailure&&req.method()!=='GET')return route.abort('internetdisconnected');
   if(uploadCountdown&&p.endsWith('/infra/file/upload')&&--uploadCountdown===0)return route.fulfill({status:503,body:'{}'});
   if((uploadFailure&&p.endsWith('/infra/file/upload'))||(submitFailure&&p.endsWith('/app/submission/create')))return route.fulfill({status:503,contentType:'application/json',body:'{"code":503,"msg":"隔离测试：弱网失败"}'});
   assert.equal(url.pathname.startsWith('/admin-api/'),true);
   if(delayCreate&&p.endsWith('/app/submission/create'))await new Promise(resolve=>setTimeout(resolve,800));
   const destination='http://127.0.0.1:48082'+url.pathname+url.search;
   assert.equal(new URL(destination).port,'48082');
   const response=await route.fetch({url:destination,timeout:35000,maxRedirects:0});
   assert.equal(new URL(response.url()).port,'48082');
   forwardedRequests.push({method:req.method(),destination,responseUrl:response.url(),status:response.status()});
   if(p.endsWith('/app/submission/create')){let body=req.postDataJSON(),result=await response.json();submissions.push({id:result.data,moduleType:body.moduleType,payload:body.payload,code:result.code});}
   if(p.endsWith('/infra/file/upload')){const result=await response.json();uploads.push({bytes:req.postDataBuffer()?.length,url:result.data,code:result.code});}
   if(dropResponse&&p.endsWith('/app/submission/create')){dropResponse=false;return route.abort('connectionreset');}
   return route.fulfill({response});
  });
  await page.goto(BASE+'/#/pages/index/index');
  const configs=await page.evaluate(async()=> (await import('/src/pages/animal/form-config.ts')).animalFormConfigs);
  const nests=await api('/animal/nest/list-all-simple'),stations=await api('/animal/epidemic-station/list');
  const animalId=(await api('/bio/species/animals/page?pageNo=1&pageSize=1')).list[0].animalId;
  // A grass quadrat is absent in the real sample data. Create a clearly marked fixture in the copy only.
  const sites=await api('/plant/monitor-site/page?pageNo=1&pageSize=100');
  const existingQuadrats=(await Promise.all(sites.list.map(s=>api('/plant/quadrat/list-by-site?siteId='+s.id)))).flat();
  for(const type of [1,2,3])if(!existingQuadrats.some(q=>q.type===type))await api('/plant/quadrat/create',{siteId:sites.list[0].id,type,name:'隔离测试样方'+type,code:'ISO'+Date.now()+type,length:10,width:10,area:100});
  const methods=Object.entries(configs).flatMap(([animal,cfg])=>Object.keys(cfg.methodSubTables).map(method=>({animal,method})));
  for(const [i,{animal,method}]of (extrasOnly?[]:methods).entries()){
   await page.close();page=await context.newPage();page.setDefaultTimeout(15000);page.on('pageerror',e=>pageErrors.push(e.message));
   const name=animal+'/'+method,result={name,kind:'animal',status:'RUNNING',scenario:i%2?'weak-signal':'offline'};cases.push(result);
   try{
    networkFailure=false;uploadFailure=false;submitFailure=false;
    await page.goto(BASE+'/#/pages/animal/record?animalClass='+animal+'&method='+method);
    await page.locator('.btn-submit').waitFor();
    await vm(page,`const value=f=>{if(f.key==='nestId')return arg.nestId;if(f.key==='stationId')return arg.stationId;if(f.key==='animalId')return arg.animalId;if(/Year/i.test(f.key))return 2026;if(f.type==='date')return '2026-11-18';if(f.type==='time')return '09:30';if(f.type==='select'||f.type==='radio'){let v=f.options?.[0];return typeof v==='object'?v.value:v;}if(f.type==='number')return 2;if(/(Lon|longitude)/i.test(f.key))return '129.6';if(/(Lat|latitude)/i.test(f.key))return '44.6';if(/(reportId|recordCode|surveyCode|nestCode|collectionCode|recordingCode|cameraCode)/.test(f.key))return arg.code;if(/Id$/.test(f.key))return 1;return '1';};for(const f of s.baseFields){if(!['image','audio','location'].includes(f.type))s.formData.base[f.key]=value(f);}for(const row of s.formData.subTables)for(const f of s.subTableConfig.fields){if(!['image','audio','location'].includes(f.type))row[f.key]=value(f);}`,{code:'AT'+Date.now()+i,animalId,nestId:nests[0]?.id,stationId:stations[0]?.id});
    assert(await page.locator('.upload-btn').count(),name+' has photo control');
    await pickPhoto(page,'.upload-btn:not(.sub-upload-btn)');
    if(await page.locator('.sub-upload-btn').filter({hasText:'传图'}).count())await pickPhoto(page,'.sub-upload-btn');
    await page.waitForFunction(()=>[...document.querySelectorAll('.image-preview img')].some(image=>image.naturalWidth>0));
    const before=(await queue(page)).length;
    if(i%2)networkFailure=true;else await context.setOffline(true);
    await page.locator('.btn-submit').click({force:true});
    await page.waitForFunction(count=>JSON.parse(localStorage.getItem('offline_records')||'[]').length>count,before);
    if(i%2)await page.waitForFunction(()=>JSON.parse(localStorage.getItem('offline_records')||'[]')[0]?.status==='failed');
    networkFailure=false;await context.setOffline(false);
    const local=(await queue(page))[0];result.localId=local.localId;
    assert(strings(local.payload).some(s=>s.startsWith('data:image/png;base64,')),'offline photo persisted');
    await page.reload();
    const persisted=(await queue(page)).find(r=>r.localId===local.localId);assert.deepEqual(persisted.payload,local.payload);
    await page.goto(BASE+'/#/pages/offline/list');await page.locator('.queued-record').first().waitFor();
    if(i===0){await page.getByText('查看数据',{exact:true}).first().click();await page.screenshot({path:OUT+'/offline-record-with-photo.png',fullPage:true});}
    if(i===0){uploadFailure=true;const failed=await sync(page,local.localId);assert.equal(failed.failed,1);assert((await queue(page)).some(r=>r.localId===local.localId));uploadFailure=false;result.uploadFailureRetainsRecord=true;}
    const start=submissions.length,synced=await sync(page,local.localId);assert.equal(synced.failed,0,JSON.stringify(synced));assert.equal(synced.success,1);assert(!(await queue(page)).some(r=>r.localId===local.localId));
    const created=submissions.slice(start).find(r=>r.code===0);assert(created,name+' submission created');result.submissionId=created.id;
    assert(!strings(created.payload).some(s=>/^(blob:|data:)/.test(s)),'no local photo URL submitted');
    const urls=strings(created.payload).filter(s=>s.includes('/infra/file/'));
    assert(urls.length>=1,'server photo URL');
    for(const url of urls){const parsed=new URL(url);const r=await fetch('http://127.0.0.1:48082'+parsed.pathname+parsed.search);assert.equal(r.status,200);assert.deepEqual(Buffer.from(await r.arrayBuffer()),PNG);}
    const key=animal==='nest'&&method==='observation'?'nest-record':animal;
    const reviewed=await reviewAndRead(created.id,key);result.businessId=reviewed.bizId;
    assert.equal(reviewed.pending.payload.attachmentUrls?.[0]||reviewed.pending.payload.attachmentUrls,created.payload.attachmentUrls?.[0]||created.payload.attachmentUrls);
    result.status='PASS';result.photoRoundTrip=true;result.approved=true;
    console.log('PASS',name,'offline/weak-signal → reload → real image upload → sync → approve → read');
   }catch(e){result.status='FAIL';result.error=e.stack;console.log('FAIL',name,e.message);await context.setOffline(false);networkFailure=false;uploadFailure=false;submitFailure=false;try{await page.screenshot({path:OUT+'/fail-'+animal+'-'+method+'.png'});}catch{}}
   save();
  }
  // Plant layers: choose real type-matching quadrats, retain photo through draft and sync.
  for(const type of (extrasOnly?[]:[1,2,3])){
   await page.close();page=await context.newPage();page.setDefaultTimeout(15000);page.on('pageerror',e=>pageErrors.push(e.message));
   const result={name:'plant/'+type,kind:'plant',status:'RUNNING'};cases.push(result);
   try{
    await page.goto(BASE+'/#/pages/plant/record?type='+type);await page.locator('.quad-opt').first().waitFor();await page.locator('.quad-opt').first().click();
    await vm(page,`s.form.monitorDate='2026-11-18';s.form.monitorUser=arg.code;s.form.weather='晴';s.form.remark='隔离测试';s.speciesList=[{plantNameCn:'测试植物',plantNameLat:'Test plant',count:0,dbh:0,height:0,clusterCount:0,coverage:0,density:0,abundance:0,maxHeight:0,avgHeight:0}];`,{code:'PT'+Date.now()});
    await pickPhoto(page,'.photo-picker');
    await page.locator('.draft-btn').click();
    await page.waitForFunction(()=>Object.keys(localStorage).some(k=>k.startsWith('plant_draft_v1:')));
    await page.reload();await page.getByText('继续填写',{exact:true}).click();await page.locator('.photo-preview-wrap').waitFor();
    result.draftPhotoRestored=true;
    const count=(await queue(page)).length;submitFailure=true;
    await page.locator('.submit-btn').click({force:true});
    await page.waitForFunction(count=>JSON.parse(localStorage.getItem('offline_records')||'[]').length>count,count);
    await page.waitForFunction(()=>JSON.parse(localStorage.getItem('offline_records')||'[]')[0]?.status==='failed');
    submitFailure=false;const local=(await queue(page))[0];result.localId=local.localId;
    await page.reload();assert((await queue(page)).some(r=>r.localId===local.localId));
    await page.goto(BASE+'/#/pages/offline/list');await page.locator('.queued-record').first().waitFor();
    const start=submissions.length,synced=await sync(page,local.localId);assert.equal(synced.failed,0,JSON.stringify(synced));
    const created=submissions.slice(start).find(r=>r.code===0);assert(created);result.submissionId=created.id;
    assert(/^https?:/.test(created.payload.samplePhoto),'photo must be uploaded instead of base64');
    const parsed=new URL(created.payload.samplePhoto),response=await fetch('http://127.0.0.1:48082'+parsed.pathname+parsed.search);assert.deepEqual(Buffer.from(await response.arrayBuffer()),PNG);
    const reviewed=await reviewAndRead(created.id,'plant');result.businessId=reviewed.bizId;assert.equal(reviewed.record.samplePhoto,created.payload.samplePhoto);
    const species=reviewed.record.speciesData; // Numeric zero must survive the actual form serializer.
    assert.equal(reviewed.record.type,type,'plant layer preserved');assert.equal(species?.length,1,'species row preserved');
    {const key=type===1?'count':type===2?'coverage':'density';assert.equal(species[0][key],0,'zero metric '+key+' preserved');}
    result.status='PASS';result.photoRoundTrip=true;result.approved=true;console.log('PASS','plant/'+type,'draft restore → weak signal → sync → photo round trip → approval');
   }catch(e){result.status='FAIL';result.error=e.stack;console.log('FAIL','plant/'+type,e.message);submitFailure=false;try{await page.screenshot({path:OUT+'/fail-plant-'+type+'.png'});}catch{}}
   save();
  }
  if(extrasOnly){
   const previous=JSON.parse(fs.readFileSync(OUT+'/all-cases-results.json'));
   const attempt=async(name,body)=>{const result={name,status:'RUNNING'};cases.push(result);try{await body(result);result.status='PASS';console.log('PASS',name);}catch(e){result.status='FAIL';result.error=e.stack;console.log('FAIL',name,e.message);}finally{networkFailure=false;uploadFailure=false;submitFailure=false;uploadCountdown=0;dropResponse=false;delayCreate=false;await context.setOffline(false);save();}};
   const fresh=async path=>{await page.close();page=await context.newPage();page.setDefaultTimeout(15000);page.on('pageerror',e=>pageErrors.push(e.message));await page.goto(BASE+'/#'+path);};
   for(const key of ['site','quadrat'])await attempt('plant/'+key+'-offline-create',async result=>{
    await fresh('/pages/plant/'+key+(key==='quadrat'?'?siteId='+sites.list[0].id:''));await page.locator('.fab-btn').click();
    await vm(page,`Object.assign(s.form,{name:arg.code,code:arg.code,length:'10',width:'20',longitude:'129.6',latitude:'44.6'});`,{code:'ISO'+Date.now()});
    const before=(await queue(page)).length;await context.setOffline(true);await page.locator('.btn-submit').click();
    await page.waitForFunction(n=>JSON.parse(localStorage.getItem('offline_records')||'[]').length>n,before);await context.setOffline(false);
    const local=(await queue(page))[0];await page.reload();assert((await queue(page)).some(x=>x.localId===local.localId));
    await fresh('/pages/offline/list');const start=submissions.length;assert.equal((await sync(page,local.localId)).failed,0);
    const created=submissions.slice(start).find(x=>x.code===0);const reviewed=await reviewAndRead(created.id,key);result.businessId=reviewed.bizId;
    assert.equal(reviewed.record.code,created.payload.code);if(key==='quadrat')assert.equal(Number(reviewed.record.area),200);
    result.photoControl='not provided for site/quadrat';
   });
   await attempt('plant/quadrat-reject-invalid-size',async()=>{
    await fresh('/pages/plant/quadrat?siteId='+sites.list[0].id);await page.locator('.fab-btn').click();await vm(page,`Object.assign(s.form,{name:'非法尺寸测试',code:'INVALID',length:'-1',width:'20'});`);
    const n=submissions.length,count=(await queue(page)).length;await page.locator('.btn-submit').click();await page.getByText('样方长宽必须为大于0的数字',{exact:true}).waitFor();assert.equal(submissions.length,n);assert.equal((await queue(page)).length,count);
   });
   await attempt('plant/site-slow-network-double-click',async()=>{
    await fresh('/pages/plant/site');await page.locator('.fab-btn').click();await vm(page,`s.form.name=arg;s.form.code=arg;`,'SLOW'+Date.now());delayCreate=true;
    const n=submissions.length;await vm(page,`return Promise.all([s.handleCreate(),s.handleCreate()]);`);assert.equal(submissions.length,n+1);
   });
   const template=previous.submissions.find(x=>x.moduleType==='ANIMAL_BIRD').payload;
   await attempt('multiple-photos-checkpoint-after-second-upload-fails',async result=>{
    await fresh('/pages/offline/list');const payload=JSON.parse(JSON.stringify(template));payload.reportId='CHECKPOINT'+Date.now();payload.attachmentUrls=[1,2].map(()=> 'data:image/png;base64,'+PNG.toString('base64'));
    await page.evaluate(async payload=>(await import('/src/utils/offline.ts')).addOfflineRecord({module:'animal',apiType:'bird',title:'附件断点测试',subtitle:'隔离',payload}),payload);
    const local=(await queue(page))[0];uploadCountdown=2;const n=uploads.length;assert.equal((await sync(page,local.localId)).failed,1);const retained=(await queue(page)).find(x=>x.localId===local.localId);
    assert(/^http/.test(retained.payload.attachmentUrls[0]));assert(/^data:/.test(retained.payload.attachmentUrls[1]));await page.reload();uploadCountdown=0;assert.equal((await sync(page,local.localId)).failed,0);assert.equal(uploads.length,n+2);result.resumeUploads=1;
   });
   await attempt('storage-full-keeps-animal-form-and-photo',async()=>{
    await fresh('/pages/animal/record?animalClass=mammal&method=transect');await page.locator('.btn-submit').waitFor();await vm(page,`s.formData.base={recordCode:arg,surveyDate:'2026-11-18',noteTaker:'测试员'};`, 'FULL'+Date.now());await pickPhoto(page,'.upload-btn:not(.sub-upload-btn)');
    await page.evaluate(()=>{window.originalStorageSet=Storage.prototype.setItem;Storage.prototype.setItem=function(key,value){if(key==='offline_records')throw new DOMException('Quota','QuotaExceededError');return window.originalStorageSet.call(this,key,value);};});networkFailure=true;
    await page.locator('.btn-submit').click({force:true});await page.getByText('尚未保存，请勿关闭表单',{exact:true}).waitFor();assert.equal(await vm(page,`return s.completed;`),false);assert((await vm(page,`return s.formData.base.attachmentUrls;`)).startsWith('blob:'));
    await page.evaluate(()=>{Storage.prototype.setItem=window.originalStorageSet;});
   });
   await attempt('plant-restored-draft-direct-online-photo-upload',async result=>{
    await fresh('/pages/plant/record?type=1');await page.locator('.quad-opt').first().waitFor();await page.locator('.quad-opt').first().click();await vm(page,`s.form.monitorDate='2026-11-18';s.form.monitorUser='直接在线';s.speciesList=[{plantNameCn:'零值物种',count:0,dbh:0}];`);
    await pickPhoto(page,'.photo-picker');await page.locator('.draft-btn').click();await page.waitForFunction(()=>Object.keys(localStorage).some(k=>k.startsWith('plant_draft_v1:')));await page.reload();await page.getByText('继续填写',{exact:true}).click();await page.locator('.photo-preview-wrap').waitFor();
    const n=submissions.length;await page.locator('.submit-btn').click({force:true});await page.waitForFunction(()=>[...document.querySelectorAll('uni-button')].some(b=>b.textContent.includes('提交')&&b.hasAttribute('disabled'))).catch(()=>{});
    for(let i=0;i<20&&submissions.length===n;i++)await new Promise(r=>setTimeout(r,100));const created=submissions.slice(n).find(x=>x.code===0);assert(created);assert(/^http/.test(created.payload.samplePhoto));assert.equal(created.payload.speciesData[0].count,0);
    const reviewed=await reviewAndRead(created.id,'plant');assert.equal(reviewed.record.speciesData[0].count,0);result.businessId=reviewed.bizId;
   });
   for(const item of previous.cases.filter(x=>x.status==='PASS'))await attempt(item.name+'-online-edit-list-delete',async result=>{
    const plant=item.kind==='plant',parts=item.name.split('/'),animal=parts[0],method=parts[1],key=plant?'plant':animal==='nest'&&method==='observation'?'nest-record':animal;
    await fresh(plant?'/pages/plant/record?type='+method+'&id='+item.businessId:'/pages/animal/record?animalClass='+animal+'&method='+method+'&id='+item.businessId);
    if(plant){await page.locator('.photo-preview-wrap').waitFor();await vm(page,`s.form.remark='隔离在线编辑';`);await pickPhoto(page,'.photo-action.replace');await vm(page,`return s.handleSubmit();`);}
    else{
     await page.waitForFunction(id=>{let c=document.querySelector('.page-root')?.__vueParentComponent;while(c&&!c.setupState?.formData)c=c.parent;return c?.proxy.formData.base.id===id;},item.businessId);
     if(['bird','mammal','fish','amphibian','reptile'].includes(animal))await page.waitForFunction(()=>{let c=document.querySelector('.page-root')?.__vueParentComponent;while(c&&!c.setupState?.formData)c=c.parent;return c?.proxy.formData.subTables.some(row=>row.id);});
     await vm(page,`if('notes'in s.formData.base)s.formData.base.notes='隔离在线编辑';else s.formData.base.remark='隔离在线编辑';for(const row of s.formData.subTables){if('isEffective'in row)row.isEffective='否';if('isRecapture'in row)row.isRecapture=false;}`);
     await pickPhoto(page,'.upload-btn:not(.sub-upload-btn)');await vm(page,`return s.handleSubmit();`);
    }
    assert.equal(await vm(page,`return s.completed;`),true);const record=await api(mainPaths[key]+'/get?id='+item.businessId);
    assert.equal(plant?record.remark:(record.notes||record.remark),'隔离在线编辑');
    const listPath=plant?'/pages/plant/record-list?type='+method:'/pages/animal/record-list?animalClass='+animal;
    await fresh(listPath);await page.locator(plant?'.record-card':'.record-card').first().waitFor();
    const listText=await page.locator('body').innerText();assert(!listText.includes('当前后端未提供此接口'));
    await api(mainPaths[key]+'/delete?id='+item.businessId,undefined,'DELETE');assert.equal(await api(mainPaths[key]+'/get?id='+item.businessId),null);result.businessId=item.businessId;
   });
   await attempt('large-jpeg-offline-reload-upload-round-trip',async result=>{
    await fresh('/pages/animal/record?animalClass=mammal&method=transect');await page.locator('.btn-submit').waitFor();
    await vm(page,`s.formData.base={recordCode:arg,surveyDate:'2026-11-18',noteTaker:'大图隔离测试'};`,'JPEG'+Date.now());
    const data=await page.evaluate(()=>{const c=document.createElement('canvas');c.width=1536;c.height=2048;const x=c.getContext('2d'),pixels=x.createImageData(c.width,c.height);let seed=17;for(let i=0;i<pixels.data.length;i+=4){for(let j=0;j<3;j++){seed=(Math.imul(seed,1664525)+1013904223)>>>0;pixels.data[i+j]=seed>>>24;}pixels.data[i+3]=255;}x.putImageData(pixels,0,0);x.fillStyle='white';x.fillRect(70,70,1390,150);x.fillStyle='#155d32';x.font='64px sans-serif';x.fillText('ISOLATED UPLOAD TEST',100,170);return c.toDataURL('image/jpeg',0.84);});
    const bytes=Buffer.from(data.split(',')[1],'base64');assert(bytes.length>1000000);result.imageBytes=bytes.length;result.imageSha256=crypto.createHash('sha256').update(bytes).digest('hex');
    await pickPhoto(page,'.upload-btn:not(.sub-upload-btn)',{name:'monitoring-large.jpg',mimeType:'image/jpeg',buffer:bytes});
    const before=(await queue(page)).length;await context.setOffline(true);await page.locator('.btn-submit').click({force:true});await page.waitForFunction(n=>JSON.parse(localStorage.getItem('offline_records')||'[]').length>n,before);await context.setOffline(false);
    const local=(await queue(page))[0];await fresh('/pages/offline/list');await page.getByText('查看数据',{exact:true}).first().click();await page.waitForFunction(()=>[...document.querySelectorAll('.offline-card img')].some(i=>i.naturalWidth===1536));await page.screenshot({path:OUT+'/large-photo-offline-preview.png',fullPage:true});await page.reload();
    const start=submissions.length;assert.equal((await sync(page,local.localId)).failed,0);const created=submissions.slice(start).find(x=>x.code===0);assert(created);const reviewed=await reviewAndRead(created.id,'mammal');result.businessId=reviewed.bizId;
    const url=strings(created.payload).find(x=>x.includes('/infra/file/'));assert(url);const p=new URL(url),response=await fetch('http://127.0.0.1:48082'+p.pathname+p.search);assert.equal(response.status,200);assert.deepEqual(Buffer.from(await response.arrayBuffer()),bytes);
    result.photoRoundTrip=true;
   });
   await attempt('lost-response-retry-is-idempotent',async result=>{
    await fresh('/pages/animal/record?animalClass=mammal&method=transect');await page.locator('.btn-submit').waitFor();await vm(page,`s.formData.base={recordCode:arg,surveyDate:'2026-11-18',noteTaker:'测试员'};`,'LOST'+Date.now());
    const n=submissions.length,before=(await queue(page)).length;dropResponse=true;await page.locator('.btn-submit').click({force:true});await page.waitForFunction(n=>JSON.parse(localStorage.getItem('offline_records')||'[]').length>n,before);
    await page.waitForFunction(()=>JSON.parse(localStorage.getItem('offline_records')||'[]')[0]?.status==='failed');
    const local=(await queue(page))[0];await fresh('/pages/offline/list');assert.equal((await sync(page,local.localId)).failed,0);
    const accepted=submissions.slice(n).filter(x=>x.code===0);result.acceptedSubmissionIds=accepted.map(x=>x.id);
    assert.equal(accepted.length,2);
    assert.equal(new Set(result.acceptedSubmissionIds).size,1);
   });
  }
 }finally{save();await browser.close();}
 console.log('RESULT',cases.filter(c=>c.status==='PASS').length,'PASS',cases.filter(c=>c.status==='FAIL').length,'FAIL');
})().catch(e=>{console.error(e);diagnostics.push(e.stack);save();process.exitCode=1;});
