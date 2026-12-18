// The live H5 frontend is used, but every API request goes to the isolated backend.
if (!process.env.BIO_TEST_PASSWORD) throw new Error('Set BIO_TEST_PASSWORD for the test account.');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const { randomUUID } = require('node:crypto');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const APP = process.env.FIELD_SYNC_APP || 'http://localhost:5176';
const SERVER = 'http://127.0.0.1:48082';
const OUT = 'output/field-sync-20261208';
const png = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aGfoAAAAASUVORK5CYII=', 'base64');
const checks = [];
let token;
async function api(path, data, method = data ? 'POST' : 'GET') {
  const response = await fetch(SERVER + '/admin-api' + path, {
    method, headers: { 'tenant-id': '1', Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
    body: data ? JSON.stringify(data) : undefined
  });
  const result = await response.json();
  assert.equal(result.code, 0, path + ' ' + (result.msg || ''));
  return result.data;
}
function pass(name, details = {}) {
  checks.push({ name, status: 'PASS', ...details });
  console.log('PASS', name);
}
function form(page, key, populate, arg) {
  return page.locator('.page-root,.page').first().evaluate((node, { key, populate, arg }) => {
    let component = node.__vueParentComponent;
    while (component && !component.setupState?.[key]) component = component.parent;
    if (!component) throw Error('Form not found: ' + key);
    return Function('vm', 'arg', populate)(component.proxy, arg);
  }, { key, populate, arg });
}
const queue = page => page.evaluate(() => JSON.parse(localStorage.getItem('offline_records') || '[]'));
const go = (page, path) => page.goto(APP + '/#' + path);
const modal = (page, label) => page.locator('uni-modal').getByText(label, { exact: true }).click();

(async () => {
  token = (await api('/system/auth/login', { username: process.env.BIO_TEST_USERNAME || 'admin', password: process.env.BIO_TEST_PASSWORD })).accessToken;
  const label = 'FIELD-' + Date.now();
  const body = { clientRecordId: randomUUID(), moduleType: 'PLANT_SITE', bizTitle: label, payload: { code: label, name: label } };
  const ids = await Promise.all(Array.from({ length: 5 }, () => api('/app/submission/create', body)));
  assert(ids.every(id => id === ids[0] && id > 0));
  assert.equal((await api('/app/submission/my-page?bizTitle=' + label + '&pageNo=1&pageSize=10')).total, 1);
  pass('Concurrent requests resolve to one server record', { id: ids[0] });
  const changed = await fetch(SERVER + '/admin-api/app/submission/create', {
    method: 'POST',
    headers: { 'tenant-id': '1', Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...body, payload: { code: label, name: 'changed payload' } })
  }).then(res => res.json());
  assert.equal(changed.code, 1009001010);
  assert.equal((await api('/app/submission/get?id=' + ids[0])).payload.name, label);
  pass('A used record ID cannot overwrite the original submission');
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
  let mockOffline = false, dropReceipt = false, failAttachment = false, uploads = 0, uploadAttempts = 0;
  const captures = [], pageErrors = [];
  try {
    await context.addInitScript(({ token }) => {
      if (!localStorage.getItem('token')) localStorage.setItem('token', token);
      if (!localStorage.getItem('tenantId')) localStorage.setItem('tenantId', '1');
      if (!localStorage.getItem('userInfo')) {
        localStorage.setItem('userInfo', JSON.stringify({ id: 1, username: 'admin', nickname: '隔离测试' }));
      }
    }, { token });
    await context.route('**/admin-api/**', async route => {
      const request = route.request();
      const url = new URL(request.url());
      if (mockOffline) return route.abort('internetdisconnected');
      if (url.pathname.endsWith('/infra/file/upload')) {
        uploadAttempts++;
        if (failAttachment && uploadAttempts === 2) return route.fulfill({ status: 503, body: '{}' });
      }
      const res = await route.fetch({ url: SERVER + url.pathname + url.search, timeout: 30000, maxRedirects: 0 });
      assert.equal(new URL(res.url()).port, '48082');
      if (url.pathname.endsWith('/infra/file/upload')) uploads++;
      if (url.pathname.endsWith('/app/submission/create')) {
        captures.push({ request: request.postDataJSON(), result: await res.json() });
        if (dropReceipt) { dropReceipt = false; return route.abort('connectionreset'); }
      }
      return route.fulfill({ response: res });
    });
    const page = await context.newPage();
    page.setDefaultTimeout(18000);
    page.on('pageerror', error => pageErrors.push(error.message));
    await go(page, '/pages/offline/list');
    await page.getByText('下载全部', { exact: true }).click();
    await page.waitForFunction(() => Object.keys(localStorage).filter(k => k.startsWith('field_reference_v1:1:1:')).length === 5);
    pass('Downloaded five account-scoped reference groups');

    mockOffline = true;
    await go(page, '/pages/animal/record?animalClass=bird&method=camera');
    await page.getByText('从动物名录选择', { exact: true }).click();
    await page.getByText(/离线名录/).waitFor();
    await page.locator('.picker-option').first().click();
    const animal = await form(page, 'formData', 'return {...vm.formData.subTables[0]}');
    assert(Number(animal.animalId) > 0 && animal.scientificName && animal.latinName);
    await form(page, 'formData', `
      for(const field of vm.baseFields) {
        if (field.required) vm.formData.base[field.key] = field.type === 'date' ? '2026-12-08' : '1';
      }
      vm.formData.base.reportId = arg;
      vm.formData.base.locationName = 'isolated field test';
      vm.formData.subTables[0].samplePointCode = 'test-point';
      vm.formData.subTables[0].cameraCode = arg;
      return true;
    `, label + '-bird');
    for (const selector of ['.upload-btn:not(.sub-upload-btn)', '.sub-upload-btn']) {
      const chooser = page.waitForEvent('filechooser');
      await page.locator(selector).first().click({ force: true });
      await (await chooser).setFiles({ name: 'field-sync.png', mimeType: 'image/png', buffer: png });
    }
    await page.getByText('保存草稿', { exact: true }).click();
    await page.waitForFunction(() => Object.keys(localStorage).some(k => k.startsWith('field_draft_v1:1:1:animal:')));
    await page.reload();
    await page.getByText('继续填写', { exact: true }).click();
    await page.waitForFunction(() => [...document.querySelectorAll('uni-image img')].filter(img => img.src.startsWith('data:image') && img.naturalWidth).length >= 2);
    assert.equal(await form(page, 'formData', 'return vm.formData.subTables[0].animalId'), animal.animalId);
    pass('Animal selection and two photos restored from a draft after reload');

    mockOffline = false;
    failAttachment = true;
    await page.locator('.btn-submit').click();
    await modal(page, '查看暂存');
    await page.getByText('同步失败', { exact: true }).waitFor();
    assert.equal((await queue(page))[0].attachmentsUploaded, 1);
    assert.equal(uploads, 1);
    pass('Failed second attachment retains the first upload and error state');

    failAttachment = false;
    dropReceipt = true;
    await page.getByText('同步审核', { exact: true }).click();
    await modal(page, '确定');
    await page.getByText('仍有记录待同步', { exact: true }).waitFor();
    await modal(page, '确定');
    await page.getByText('待确认提交', { exact: true }).waitFor();
    assert.equal(captures.length, 1);
    const accepted = captures[0];
    assert.equal((await queue(page))[0].localId, accepted.request.clientRecordId);
    assert.equal(uploads, 2);
    await page.locator('uni-modal').waitFor({ state: 'hidden' });
    await page.locator('.queued-record').scrollIntoViewIfNeeded();
    await page.screenshot({ path: OUT + '/waiting-receipt.png' });

    await page.evaluate(() => {
      const rows = JSON.parse(localStorage.getItem('offline_records'));
      rows.push({ localId: 'legacy-unassigned', title: 'private old data' });
      localStorage.setItem('offline_records', JSON.stringify(rows));
      localStorage.setItem('userInfo', JSON.stringify({ id: 9876, username: 'other' }));
    });
    await page.reload();
    await page.getByText('暂无待同步记录', { exact: true }).waitFor();
    assert.equal(await page.getByText('private old data', { exact: true }).count(), 0);
    assert.equal(await page.getByText('未下载', { exact: true }).count(), 5);
    await page.evaluate(() => {
      localStorage.setItem('userInfo', JSON.stringify({ id: 1, username: 'admin' }));
      localStorage.setItem('tenantId', '2');
    });
    await page.reload();
    await page.getByText('暂无待同步记录', { exact: true }).waitFor();
    assert.equal(await page.getByText('未下载', { exact: true }).count(), 5);
    await page.evaluate(() => localStorage.setItem('tenantId', '1'));
    await page.reload();
    await page.getByText('待确认提交', { exact: true }).waitFor();
    pass('Account and tenant isolation retains the original queue and quarantines unassigned legacy data');

    await page.getByText('确认提交', { exact: true }).click();
    await modal(page, '确定');
    await page.getByText('已提交审核', { exact: true }).waitFor();
    await modal(page, '确定');
    assert.deepEqual(captures, [accepted, accepted]);
    assert.equal(uploads, 2);
    assert.deepEqual((await queue(page)).map(item => item.localId), ['legacy-unassigned']);
    const registered = await api('/app/submission/get?id=' + accepted.result.data);
    assert.equal(String(registered.payload.cameraTrapRecords[0].animalId), String(animal.animalId));
    const photoUrls = [registered.payload.attachmentUrls, registered.payload.cameraTrapRecords[0].mediaSequence].flat();
    assert(photoUrls.every(url => typeof url === 'string' && url.startsWith('http')));
    for (const url of photoUrls) {
      const target = new URL(url);
      const response = await fetch(SERVER + target.pathname + target.search);
      assert.deepEqual(Buffer.from(await response.arrayBuffer()), png);
    }
    pass('Lost response returns the same review ID with the same payload and photos', { id: accepted.result.data });

    mockOffline = true;
    await go(page, '/pages/plant/record?type=1');
    await page.getByText(/离线样方/).waitFor();
    await page.locator('.quad-opt').first().click();
    await page.getByText('从植物名录选择', { exact: true }).click();
    await page.getByText(/离线名录/).waitFor();
    await page.screenshot({ path: OUT + '/offline-plant-picker.png' });
    await page.locator('.picker-option').first().click();
    const plant = await form(page, 'speciesList', `
      vm.form.monitorDate = '2026-12-08';
      vm.form.monitorUser = '隔离测试员';
      vm.speciesList[0].count = '2';
      return {...vm.speciesList[0]};
    `);
    assert(plant.plantId > 0 && plant.plantNameCn && plant.plantNameLat);
    mockOffline = false;
    await page.getByText('提交审核', { exact: true }).click();
    await page.getByText(/已提交，等待管理端审核/).waitFor();
    const submitted = captures.at(-1);
    assert.equal(submitted.request.payload.speciesData[0].plantId, plant.plantId);
    await api('/app/submission/review', { id: submitted.result.data, approved: true, comment: '隔离验收' }, 'PUT');
    const reviewed = await api('/app/submission/get?id=' + submitted.result.data);
    const formal = await api('/plant/monitor-record/detail?id=' + reviewed.bizId);
    assert.equal(formal.speciesData[0].plantId, plant.plantId);
    pass('Offline quadrat and plant selection preserve the catalog ID through review', { id: reviewed.bizId });

    mockOffline = true;
    await go(page, '/pages/animal/record?animalClass=nest&method=observation');
    await page.getByText(/离线档案/).waitFor();
    await go(page, '/pages/animal/record?animalClass=epidemic&method=record');
    await page.getByText(/离线档案/).waitFor();
    pass('Nest and patrol use downloaded records');

    await go(page, '/pages/environment/record?type=station');
    await page.locator('.form-card').waitFor();
    await form(page, 'form', "vm.form.name = '环境站草稿'; return true;");
    await page.getByText('保存草稿', { exact: true }).click();
    await page.waitForFunction(() => Object.keys(localStorage).some(k => k.startsWith('field_draft_v1:1:1:environment:')));
    await go(page, '/pages/offline/list');
    await page.getByText('继续填写', { exact: true }).click();
    await page.waitForURL(/environment\/record.*resume=1/);
    assert.equal(await form(page, 'form', 'return vm.form.name'), '环境站草稿');
    pass('Environment draft resumes from the synchronization center');
    assert.deepEqual(pageErrors, []);
    await context.unrouteAll({ behavior: 'wait' });
  } finally {
    await browser.close();
  }
})().catch(error => {
  console.error(error);
  checks.push({ status: 'FAIL', error: error.message });
  process.exitCode = 1;
}).finally(() => {
  fs.writeFileSync(OUT + '/acceptance.json', JSON.stringify({ server: SERVER, checks }, null, 2));
});
