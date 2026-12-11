// Isolated browser storage and mocked writes only: never modifies the user's queued records.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const base = process.env.UI_TEST_URL || 'http://localhost:5176';
const output = path.resolve('output/offline-queue-20261103');
const fixture = (localId, title) => ({ localId, module: 'animal', apiType: 'mammal', title,
  subtitle: '测试地点 | 2026-11-03', createdAt: 1793671200000, status: 'pending',
  payload: { reportId: 'OFFLINE-TEST', surveyDate: '2026-11-03 00:00:00', surveyLocation: '修改前地点',
    surveyType: '样线调查', recorder: '隔离测试', temperature: 0, confirmed: false,
    monitorRecordSpeciess: [{ speciesName: '狍', individualCount: 2 }] } });
(async () => {
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  try {
    const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
    const page = await context.newPage(), errors = [], uploads = [], submissions = [];
    page.on('pageerror', error => errors.push(error.message));
    let failSync = true;
    await page.route('**/admin-api/**', route => {
      const url = new URL(route.request().url());
      if (url.pathname.endsWith('/app/submission/create')) {
        submissions.push(route.request().postDataJSON());
        return route.fulfill({ status: failSync ? 404 : 200, contentType: 'application/json', body: JSON.stringify(failSync ? { code: 404, msg: '模拟未提供接口' } : { code: 0, data: 99001 }) });
      }
      if (url.pathname.endsWith('/infra/file/upload')) {
        uploads.push(route.request().postDataBuffer()?.length || 0);
        return route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, data: `${base}/static/images/tree_bg.png` }) });
      }
      assert.equal(route.request().method(), 'GET', 'Unexpected write is never sent to the server');
      return route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, data: url.pathname.endsWith('simple-list') ? [{ id: 1, name: '隔离测试机构' }] : { list: [], total: 0 } }) });
    });
    await page.goto(base);
    await page.evaluate(records => {
      localStorage.setItem('offline_records', JSON.stringify(records));
      localStorage.setItem('token', 'isolated-test-token');
      localStorage.setItem('tenantId', '1');
      localStorage.setItem('userInfo', JSON.stringify({ id: 1, username: '隔离测试', nickname: '测试员' }));
    }, [fixture('test-a', '兽类待同步测试 A'), fixture('test-b', '兽类待同步测试 B')]);
    const gotoQueue = () => page.goto(`${base}/#/pages/offline/list`);
    const card = title => page.locator('.offline-card').filter({ has: page.locator('.title', { hasText: title }) });
    const modalButton = text => page.locator('.uni-modal__btn').filter({ hasText: text }).click();
    const stored = () => page.evaluate(() => JSON.parse(localStorage.getItem('offline_records')));
    await gotoQueue();
    await page.locator('.offline-card').nth(1).waitFor();
    assert.equal(await page.locator('.offline-card').count(), 2);
    await card('测试 A').getByText('查看数据', { exact: true }).click();
    assert.match(await card('测试 A').innerText(), /兽类物种明细/);
    assert.match(await card('测试 A').innerText(), /2026-11-03 00:00:00/);
    fs.mkdirSync(output, { recursive: true });
    await page.screenshot({ path: path.join(output, '01-list.png'), fullPage: true });
    await card('测试 A').getByText('修改', { exact: true }).click();
    await card('测试 A').locator('[data-field-path="surveyLocation"] textarea').fill('修改后地点');
    await card('测试 A').locator('[data-field-path="monitorRecordSpeciess.0.individualCount"] textarea').fill('0');
    await page.locator('.save-local').click();
    await page.locator('.save-local').waitFor({ state: 'hidden' });
    let saved = await stored();
    assert.equal(saved[0].localId, 'test-a'); assert.equal(saved[0].createdAt, 1793671200000);
    assert.equal(saved[0].payload.surveyLocation, '修改后地点');
    assert.equal(saved[0].payload.monitorRecordSpeciess[0].individualCount, 0);
    assert.equal(saved[0].payload.confirmed, false); assert.equal(saved[0].payload.temperature, 0);
    assert.equal(submissions.length, 0, 'Local edits do not upload');
    await page.reload(); await page.locator('.offline-card').nth(1).waitFor();
    await card('测试 A').getByText('查看数据', { exact: true }).click();
    assert.match(await card('测试 A').innerText(), /修改后地点/);
    console.log('PASS existing queue readable; nested edits preserve values and survive reload; no upload');

    await card('测试 B').getByText('删除', { exact: true }).click(); await modalButton('取消');
    assert.equal((await stored()).length, 2);
    await card('测试 B').getByText('删除', { exact: true }).click(); await modalButton('确定');
    await page.waitForFunction(() => JSON.parse(localStorage.getItem('offline_records')).length === 1);
    assert.equal((await stored())[0].localId, 'test-a');
    console.log('PASS cancelled deletion retains both; confirmed deletion removes only selected fixture');

    await card('测试 A').getByText('同步审核', { exact: true }).click(); await modalButton('确定');
    await page.getByText('仍有记录待同步', { exact: true }).waitFor(); await modalButton('确定');
    assert.equal((await stored()).length, 1);
    failSync = false;
    await card('测试 A').getByText('同步审核', { exact: true }).click(); await modalButton('确定');
    await page.getByText('已提交审核', { exact: true }).waitFor(); await modalButton('确定');
    assert.equal((await stored()).length, 0);
    assert.equal(submissions.at(-1).moduleType, 'ANIMAL_MAMMAL');
    assert.equal(submissions.at(-1).payload.surveyDate, '2026-11-03 00:00:00');
    console.log('PASS 404 retains draft; successful sync removes only successful item and preserves date');

    // Exercise the actual H5 storage implementation, including nested attachment arrays.
    await page.evaluate(async record => {
      const offline = await import('/src/utils/offline.ts');
      const blob = await fetch('data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aGfoAAAAASUVORK5CYII=').then(r => r.blob());
      record.payload.attachmentUrls = [URL.createObjectURL(blob)];
      await offline.addOfflineRecord(record);
      URL.revokeObjectURL(record.payload.attachmentUrls[0]);
    }, fixture('ignored-id', '照片持久化测试'));
    assert.match((await stored())[0].payload.attachmentUrls[0], /^data:image\/png;base64,/);
    await page.reload(); await page.locator('.offline-card').waitFor();
    await page.getByText('查看数据', { exact: true }).click();
    await page.waitForFunction(() => [...document.querySelectorAll('.field img')].some(image => image.naturalWidth > 0));
    await page.setViewportSize({ width: 320, height: 740 });
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), 'No horizontal overflow');
    await page.screenshot({ path: path.join(output, '02-photo-320.png'), fullPage: true });
    await page.getByText('同步审核', { exact: true }).click(); await modalButton('确定');
    await page.getByText('已提交审核', { exact: true }).waitFor(); await modalButton('确定');
    assert.ok(uploads[0] > 0); assert.ok(submissions.at(-1).payload.attachmentUrls[0].startsWith('http://'));
    assert.equal((await stored()).length, 0);
    console.log('PASS durable photo after reload; nested attachment array uploaded before submission; narrow layout');

    await page.evaluate(() => localStorage.setItem('offline_records', 'BROKEN_JSON_TEST'));
    await page.reload(); await page.locator('.error').waitFor();
    const corrupt = await page.evaluate(async () => {
      const offline = await import('/src/utils/offline.ts');
      try { await offline.addOfflineRecord({ module: 'animal', apiType: 'mammal', title: 'must not overwrite', subtitle: '', payload: {} }); } catch { /* expected */ }
      return localStorage.getItem('offline_records');
    });
    assert.equal(corrupt, 'BROKEN_JSON_TEST');
    assert.deepEqual(errors, []);
    console.log('PASS corrupted storage is not silently overwritten; browser page errors: 0');
  } finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
