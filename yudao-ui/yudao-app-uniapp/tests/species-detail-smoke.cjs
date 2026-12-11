// Isolated browser and read-only API fixtures. No real species data is modified.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const base = 'http://localhost:5176';
const photo = 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="600" height="400"><rect width="600" height="400" fill="#548266"/><text x="50" y="200" fill="white" font-size="50">SPECIES PHOTO</text></svg>');
const taxonomy = { id: 100, name: '分类目录条目', phylum: '脊索动物门', clazz: '哺乳纲', orderName: '食肉目', family: '熊科', genus: '大熊猫属' };
const animal = { animalId: 11, genusId: 100, chineseName: '大熊猫详情名称', speciesNameLatin: 'Ailuropoda melanoleuca', alias: '猫熊', protectionLevel: '0', endangeredLevel: '4', morphology: '后台完整形态描述\n第二段形态记录', habitat: '后台完整生境描述', distributionDescription: '后台已保存的分布范围文字', usageInfo: '科研和生态教育', remark: '后台备注信息', notes: '<img src=x onerror="window.speciesXss=true">', creatorName: '资料管理员', recordTime: '2026-11-16 08:30:00', updateTime: '2026-11-16 09:30:00', displayed: false, videoUrls: 'https://example.test/animal.mp4' };
for (const key of ['appearanceImageUrl','headImageUrl','bodyImageUrl','habitatImageUrl','limpsImageUrl','tailImageUrl']) animal[key] = photo;
const plant = { plantId:22, genusId:200, chineseName:'红松详情名称', speciesNameLatin:'Pinus koraiensis', protectionLevel:0, endangeredLevel:'5', morphology:'植物形态描述', usageInfo:'植物用途说明', remark:'植物备注', notes:'植物补充记录', displayed:true };
for (const key of ['wholeImageUrl','communityImageUrl','leafImageUrl','rootImageUrl','stemImageUrl','flowerImageUrl','fruitImageUrl']) plant[key]=photo;
(async()=>{
 const browser=await chromium.launch({channel:'msedge',headless:true});
 try {
  const context=await browser.newContext({viewport:{width:390,height:844}});
  await context.addInitScript(()=>{localStorage.setItem('token','isolated-species-detail');localStorage.setItem('tenantId','1');localStorage.setItem('userInfo',JSON.stringify({id:1,username:'资料测试'}));});
  const page=await context.newPage(),errors=[],calls=[];let failDetail=false,failTaxonomy=false;
  page.on('pageerror',e=>errors.push(e.message));
  await page.route('**/admin-api/**',async route=>{
   assert.equal(route.request().method(),'GET');
   const url=new URL(route.request().url()),p=url.pathname;calls.push(p+'?'+url.searchParams);
   if(failDetail&&p.endsWith('/animals/get'))return route.fulfill({status:503,body:'{}'});
   if(failTaxonomy&&p.endsWith('/classification/get'))return route.fulfill({status:503,body:'{}'});
   let data=[];
   if(p.endsWith('/animals/page'))data={list:[{animalId:11,chineseName:'列表摘要名称',appearanceImageUrl:photo}],total:1};
   else if(p.endsWith('/plants/page'))data={list:[{plantId:22,chineseName:'植物列表名称',wholeImageUrl:photo}],total:1};
   else if(p.endsWith('/animals/get')){assert.equal(url.searchParams.get('id'),'11');data=animal;}
   else if(p.endsWith('/plants/get')){assert.equal(url.searchParams.get('id'),'22');data=plant;}
   else if(p.endsWith('/classification/get'))data=url.searchParams.get('id')==='100'?taxonomy:{id:200,name:'松属分类条目',phylum:'裸子植物门',clazz:'松纲',orderName:'松目',family:'松科',genus:'松属'};
   else if(p.endsWith('/my-page'))data={list:[],total:0};
   return route.fulfill({contentType:'application/json',body:JSON.stringify({code:0,data})});
  });
  await page.goto(`${base}/#/pages/index/index`);await page.locator('.tab-item').nth(1).click();
  await page.locator('.sp-img').first().click();
  await page.getByText('后台完整生境描述',{exact:true}).waitFor();
  await page.getByText('大熊猫属',{exact:true}).waitFor();
  const sheet=page.locator('.species-detail-sheet');
  for(const text of ['大熊猫详情名称','Ailuropoda melanoleuca','猫熊','一级保护野生动物','易危（VU）','脊索动物门','哺乳纲','食肉目','熊科','科研和生态教育','后台备注信息','资料管理员','2026-11-16 08:30','2026-11-16 09:30'])assert((await sheet.innerText()).includes(text),text);
  assert.equal(await page.locator('.photo-card').count(),6);assert.equal(await page.locator('.video-card').count(),1);
  assert.equal(await page.locator('.paragraph img').count(),0);assert.equal(await page.evaluate(()=>window.speciesXss),undefined);
  assert((await page.locator('.maintenance').innerText()).includes('否'));
  fs.mkdirSync('output/species-detail-20261116',{recursive:true});
  await page.screenshot({path:'output/species-detail-20261116/animal.png'});
  await page.locator('.photo-card').first().click();await page.locator('#u-a-p > div').first().waitFor();
  await page.keyboard.press('Escape');await page.locator('.sheet-close').click();
  console.log('PASS clicking image opens full backend detail, taxonomy, six photos, video and metadata; no executable HTML');
  await page.locator('.seg-item').getByText('植物',{exact:true}).click();await page.locator('.sp-card').first().click();
  await page.getByText('植物用途说明',{exact:true}).waitFor();await page.getByText('松属',{exact:true}).waitFor();
  assert((await sheet.innerText()).includes('国家一级保护野生植物'));assert.equal(await page.locator('.photo-card').count(),7);
  assert((await sheet.innerText()).includes('后台未填写'));
  await page.setViewportSize({width:320,height:640});
  const bounds=await sheet.boundingBox();assert(bounds.x>=0&&bounds.x+bounds.width<=320+.5);
  const scrollable=await page.locator('.sheet-scroll').evaluate(root=>{
   const el=[root,...root.querySelectorAll('*')].find(node=>/auto|scroll/.test(getComputedStyle(node).overflowY)&&node.scrollHeight>node.clientHeight);
   if(!el)return false;el.scrollTop=el.scrollHeight;return el.scrollTop>0;
  });assert(scrollable,'Long detail must remain scrollable');
  await page.screenshot({path:'output/species-detail-20261116/plant-320.png'});
  await page.locator('.sheet-close').click();console.log('PASS plant-specific fields, seven photo categories, empty values and narrow-screen scrolling');
  await page.locator('.seg-item').getByText('动物',{exact:true}).click();failDetail=true;await page.locator('.sp-body').first().click();
  await page.locator('.detail-state.error').waitFor();assert.equal(await page.locator('.section').count(),0);
  failDetail=false;failTaxonomy=true;await page.getByText('重新加载',{exact:true}).click();
  await page.getByText('后台完整生境描述',{exact:true}).waitFor();await page.getByText('分类补充资料读取失败，点击重试',{exact:true}).waitFor();
  failTaxonomy=false;await page.getByText('分类补充资料读取失败，点击重试',{exact:true}).click();await page.getByText('大熊猫属',{exact:true}).waitFor();
  assert.deepEqual(errors,[]);
  fs.writeFileSync('output/species-detail-20261116/results.json',JSON.stringify({status:'PASS',detailEndpointsRequested:calls.filter(x=>/\/(get)\?/.test(x)),animalPhotos:6,plantPhotos:7,detailRetry:true,taxonomyRetry:true,pageErrors:errors,serverWrites:0},null,2));
  console.log('PASS failed detail shows retry; taxonomy failure preserves species data and recovers; zero page errors or server writes');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
