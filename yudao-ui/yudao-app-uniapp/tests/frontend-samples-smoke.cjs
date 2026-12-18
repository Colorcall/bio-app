// Isolated H5 browser checks. Plant fixtures are intercepted; no business records are written.
const assert = require('node:assert/strict');
const path = require('node:path');
const fs = require('node:fs');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const base = process.env.UI_TEST_URL || 'http://localhost:5176';
const output = path.resolve(process.env.UI_SCREENSHOT_DIR || 'output/ui-samples');
const photo = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aGfoAAAAASUVORK5CYII=', 'base64');

(async () => {
  assert.ok(process.env.UI_TEST_PASSWORD, 'Set UI_TEST_PASSWORD for the local test account');
  const login = await fetch('http://127.0.0.1:48080/admin-api/system/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json', 'tenant-id': '1' },
    body: JSON.stringify({ username: process.env.UI_TEST_USER || 'admin', password: process.env.UI_TEST_PASSWORD, captchaVerification: '' })
  }).then(response => response.json());
  assert.ok(login.data?.accessToken, 'Local login succeeded');
  const headers = { Authorization: `Bearer ${login.data.accessToken}`, 'tenant-id': '1' };
  const counts = await Promise.all([0, 2].map(status => fetch(`http://127.0.0.1:48080/admin-api/app/submission/my-page?status=${status}&pageNo=1&pageSize=1`, { headers }).then(response => response.json())));
  assert.ok(counts.every(result => result.code === 0), 'Real review counts are available');
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  fs.mkdirSync(output, { recursive: true });
  try {
    const context = await browser.newContext({ viewport: { width: 390, height: 844 }, timezoneId: 'Asia/Shanghai' });
    await context.addInitScript(token => {
      localStorage.setItem('token', token); localStorage.setItem('tenantId', '1');
      localStorage.setItem('userInfo', JSON.stringify({ id: 1, nickname: '调查员', username: 'admin' }));
    }, login.data.accessToken);
    const page = await context.newPage(), errors = [], writes = [];
    page.on('pageerror', error => errors.push(error.message));
    page.on('request', request => { if (request.url().includes('/admin-api/') && request.method() !== 'GET') writes.push(request.url()); });
    const snap = async name => {
      await page.waitForFunction(() => [...document.querySelectorAll('.welcome-image img,.category-image img')].every(image => image.complete));
      assert.ok(await page.locator('.welcome-image img,.category-image img').evaluateAll(images => images.every(image => image.naturalWidth > 0)), 'Decorative covers loaded');
      await page.screenshot({ path: path.join(output, `${name}.png`), animations: 'disabled' });
    };
    const checkWidth = async () => assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true, 'No horizontal page overflow');
    await page.goto(`${base}/#/pages/index/index`);
    await page.waitForFunction(() => document.querySelectorAll('.metric-number').length === 3 && ![...document.querySelectorAll('.metric-number')].some(node => node.textContent.includes('—')));
    assert.equal((await page.locator('.metric-number').nth(1).innerText()).trim(), String(counts[0].data.total));
    assert.equal((await page.locator('.metric-number').nth(2).innerText()).trim(), String(counts[1].data.total));
    await checkWidth(); await snap('01-home-live');
    await page.locator('.overview-metrics > uni-view').nth(1).click();
    await page.waitForURL('**/pages/submission/list?status=0');
    assert.equal((await page.locator('.status-tab.active').innerText()).trim(), '待审核');
    console.log('PASS live home counts and pending-review filter');
    await page.goto(`${base}/#/pages/index/index`);
    await page.locator('.start-survey').click();
    await page.locator('.survey-hub').waitFor();
    await snap('02-survey');
    await page.locator('.category-tabs uni-button').filter({ hasText: '动物' }).click();
    assert.equal(await page.locator('.survey-item').count(), 7);
    assert.match(await page.locator('.survey-hub').innerText(), /鸟巢监测/);
    assert.match(await page.locator('.survey-hub').innerText(), /疫源疫病/);
    assert.ok(await page.locator('.survey-hub.theme-animal').count());
    await snap('02b-animal');
    await page.locator('.category-tabs uni-button').filter({ hasText: '环境' }).click();
    assert.equal(await page.locator('.survey-item').count(), 4);
    assert.ok(await page.locator('.survey-hub.theme-environment').count());
    await page.setViewportSize({ width: 320, height: 740 }); await checkWidth();
    assert.ok(await page.locator('.tab-text').evaluateAll(nodes => nodes.every(node => node.getBoundingClientRect().bottom <= innerHeight)), 'All five navigation labels remain inside the narrow viewport');
    await snap('03-environment-320');
    await page.setViewportSize({ width: 390, height: 844 });
    console.log('PASS plant/animal/environment categories and 320px layout');

    let listError = false, detailError = false;
    const record = { id: 99101, type: 1, quadratCode: 'UI-P01', monitorUser: '界面测试（未入库）', monitorTime: new Date('2026-09-16T09:30:00+08:00').getTime(), weather: '晴', speciesCount: 12, placeName: '演示样地 · 仅用于界面验证', plotArea: '400', longitude: '126.637821', latitude: '45.721563', samplePhoto: `${base}/static/images/tree_bg.png`, remark: '这是一条浏览器拦截的测试记录，不会保存到业务数据库。' };
    await page.route('**/admin-api/plant/**', route => {
      const url = new URL(route.request().url());
      let data;
      if (url.pathname.endsWith('/monitor-site/page')) data = { list: [{ id: 99001, name: '演示样地', code: 'UI-S01', placeName: '测试范围', longitude: 126.6, latitude: 45.7 }], total: 1 };
      else if (url.pathname.endsWith('/quadrat/list-by-site')) data = [1, 2, 3].map(type => ({ id: 99010 + type, name: `演示样方 ${type}`, code: `UI-P0${type}`, siteId: 99001, type, length: 20, width: 20, area: 400 }));
      else if (url.pathname.endsWith('/monitor-record/page')) {
        if (listError) return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ code: 503, msg: '测试加载失败' }) });
        data = { list: [record], total: 1 };
      } else if (url.pathname.endsWith('/monitor-record/detail')) {
        if (detailError) return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ code: 503, msg: '测试详情失败' }) });
        data = { ...record, speciesData: Array.from({ length: 12 }, (_, index) => ({ plantNameCn: index ? `测试物种 ${index + 1}` : '红松', plantNameLat: 'Pinus koraiensis', count: index, dbh: 18.5, height: 8.2, branchHeight: 0, crownLength: 3.5, crownWidth: 3.2 })) };
      } else return route.abort();
      return route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, data }) });
    });
    await page.goto(`${base}/#/pages/plant/record?type=1`);
    await page.locator('.quad-opt').click();
    await page.locator('.submit-btn').click();
    assert.match(await page.locator('.form-scroll').innerText(), /请选择监测日期/);
    await page.locator('.form-item input').first().fill('界面草稿测试');
    await page.locator('.sp-form-item.full input').first().fill('红松');
    await page.locator('.photo-picker').scrollIntoViewIfNeeded();
    const [chooser] = await Promise.all([page.waitForEvent('filechooser'), page.locator('.photo-picker').click()]);
    await chooser.setFiles({ name: 'draft-photo.png', mimeType: 'image/png', buffer: photo });
    await page.locator('.photo-preview').waitFor();
    await page.locator('.draft-btn').click();
    await page.locator('.saved-hint').waitFor();
    const saved = await page.evaluate(() => JSON.parse(localStorage.getItem('plant_draft_v1:1:1:1:new')));
    assert.match(saved.form.samplePhoto, /^data:image\/png;base64,/);
    assert.equal(saved.form.monitorUser, '界面草稿测试');
    await page.reload();
    await page.locator('.draft-notice uni-button').click();
    assert.equal(await page.locator('.form-item input').first().inputValue(), '界面草稿测试');
    assert.equal(await page.locator('.sp-form-item.full input').first().inputValue(), '红松');
    assert.ok(await page.locator('.photo-preview').evaluate(node => node.querySelector('img')?.src.startsWith('blob:')));
    await page.setViewportSize({ width: 320, height: 740 }); await checkWidth();
    const submitBar = await page.locator('.submit-area').boundingBox();
    assert.ok(submitBar.x >= 0 && submitBar.width <= 320, 'Both form actions fit a narrow screen');
    await page.setViewportSize({ width: 390, height: 844 });
    await page.evaluate(() => window.scrollTo(0, 0)); await snap('04-plant-form'); await checkWidth();
    await page.goto(`${base}/#/pages/index/index`);
    await page.locator('.draft-row').waitFor();
    assert.match(await page.locator('.draft-row').innerText(), /乔木调查/);
    await page.locator('.draft-row').click();
    await page.locator('.form-item input').first().waitFor();
    assert.equal(await page.locator('.form-item input').first().inputValue(), '界面草稿测试');
    await page.locator('.form-item input').first().fill('未保存的修改');
    await page.locator('.uni-page-head-hd').last().click();
    await page.getByText('还有未保存的内容', { exact: true }).waitFor();
    await page.getByText('继续填写', { exact: true }).click();
    assert.equal(await page.locator('.form-item input').first().inputValue(), '未保存的修改');
    await page.evaluate(() => {
      window.originalSetItem = Storage.prototype.setItem;
      Storage.prototype.setItem = function(key, value) {
        if (key.startsWith('plant_draft_v1:')) throw new DOMException('草稿存储空间不足', 'QuotaExceededError');
        return window.originalSetItem.call(this, key, value);
      };
    });
    await page.locator('.draft-btn').click();
    await page.getByText('草稿存储空间不足', { exact: true }).waitFor();
    assert.equal(await page.evaluate(() => JSON.parse(localStorage.getItem('plant_draft_v1:1:1:1:new')).form.monitorUser), '界面草稿测试');
    await page.evaluate(() => { Storage.prototype.setItem = window.originalSetItem; });
    await page.getByText('草稿存储空间不足', { exact: true }).waitFor({ state: 'hidden' });
    console.log('PASS required validation, draft+photo persistence after reload, homepage resume');
    console.log('PASS unsaved-back warning and storage failure preserves the previous draft');

    await page.goto(`${base}/#/pages/plant/record-list?type=1`);
    await page.locator('.rec-header').click();
    await page.locator('.species-item').first().waitFor();
    assert.match(await page.locator('.rec-time').innerText(), /2026-09-16 09:30/);
    assert.equal((await page.locator('.species-item').first().locator('.metric-box').first().innerText()).replace(/\s/g, ''), '株数0');
    assert.equal(await page.locator('.species-item').count(), 12);
    assert.equal(await page.locator('.species-detail.show-detail').evaluate(node => getComputedStyle(node).maxHeight), 'none');
    const fab = await page.locator('.fab-btn-premium').boundingBox();
    assert.ok(fab.x >= 0 && fab.x + fab.width <= 390, 'New-record button stays inside viewport');
    await snap('05-record-detail'); await checkWidth();
    await page.locator('.record-photo-card').scrollIntoViewIfNeeded();
    await page.waitForFunction(() => document.querySelector('.record-photo img')?.complete);
    await page.locator('.record-photo-card').evaluate(node => window.scrollBy(0, node.getBoundingClientRect().top - 76));
    await snap('06-photo-and-metrics');
    await page.locator('.action-bar').scrollIntoViewIfNeeded();
    assert.ok(await page.locator('.action-bar').isVisible());
    await page.setViewportSize({ width: 320, height: 740 }); await checkWidth();
    await page.locator('.record-search input').fill('无匹配');
    assert.match(await page.locator('.list-scroll').innerText(), /没有匹配的记录/);
    await page.locator('.record-search input').fill('UI-P01');
    await page.locator('.record-card').waitFor();
    assert.equal(await page.locator('.record-card').count(), 1);
    console.log('PASS date/zero values, complete long detail, search and narrow layout');
    listError = true; await page.reload(); await page.locator('.field-error').waitFor();
    assert.match(await page.locator('.field-error').innerText(), /记录加载失败/);
    listError = false; await page.locator('.field-error').click(); await page.locator('.rec-header').waitFor();
    detailError = true; await page.locator('.rec-header').click(); await page.locator('.detail-inner .field-error').waitFor();
    detailError = false; await page.locator('.detail-inner .field-error').click(); await page.locator('.species-item').first().waitFor();
    console.log('PASS list/detail error states and retry');
    assert.deepEqual(errors, [], 'No browser runtime errors'); assert.deepEqual(writes, [], 'No business writes');
    console.log('PASS no business writes or browser runtime errors');
    console.log(`Screenshots: ${output}`);
  } finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
