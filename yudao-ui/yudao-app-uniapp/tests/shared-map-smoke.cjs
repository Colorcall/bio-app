// Real local API reads; spatial imports live only in an isolated browser context.
if (!process.env.BIO_TEST_PASSWORD) throw new Error('Set BIO_TEST_PASSWORD for the test account.');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const app = 'http://localhost:5176', admin = 'http://localhost:5177';
const output = path.resolve('output/shared-map-20261104');

(async () => {
  fs.mkdirSync(output, { recursive: true });
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  try {
    const response = await fetch('http://127.0.0.1:48081/admin-api/system/auth/login', {
      method: 'POST', headers: { 'Content-Type': 'application/json', 'tenant-id': '1' },
      body: JSON.stringify({ username: process.env.BIO_TEST_USERNAME || 'admin', password: process.env.BIO_TEST_PASSWORD })
    });
    const login = await response.json(); assert.equal(login.code, 0);
    const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
    await context.addInitScript(data => {
      if (location.port === '5176') {
        localStorage.setItem('token', data.accessToken);
        localStorage.setItem('userInfo', JSON.stringify({ id: 1, username: 'admin', nickname: '地图联调' }));
      } else {
        localStorage.setItem('ACCESS_TOKEN', data.accessToken);
        localStorage.setItem('REFRESH_TOKEN', data.refreshToken);
      }
      localStorage.setItem('tenantId', '1');
    }, login.data);
    const page = await context.newPage(), errors = [], tileResults = [], writes = [];
    page.on('pageerror', e => errors.push(e.message));
    page.on('request', req => {
      if (req.url().includes('/admin-api/') && req.method() !== 'GET') writes.push(new URL(req.url()).pathname);
      if (req.url().includes('/geoserver/wms?')) assert(!req.url().includes(login.data.accessToken), 'No login token in image URL');
    });
    page.on('response', res => { if (res.url().includes('/geoserver/wms?')) tileResults.push(res.status()); });
    const appListPromise = page.waitForResponse(r => new URL(r.url()).pathname === '/admin-api/webgis/layer/list');
    await page.goto(`${app}/#/pages/webgis/map?action=layers`);
    const appList = (await (await appListPromise).json()).data;
    await page.locator('.layer-item').nth(5).waitFor({ timeout: 60000 });
    await page.locator('.loading-mask').waitFor({ state: 'hidden', timeout: 60000 });
    assert.equal(await page.locator('.layer-item').count(), 6);
    await page.waitForFunction(() => [...document.querySelectorAll('img.leaflet-tile')].some(img => img.src.includes('/geoserver/wms?') && img.complete && img.naturalWidth));
    assert.equal(await page.locator('.layer-item .layer-error').count(), 0);
    await page.screenshot({ path: path.join(output, 'app-managed-layers.png') });
    console.log('PASS App loads six real managed layers with ticketed WMS and authenticated WFS');

    await page.locator('.panel-close').click();
    await page.locator('.fab-import').click();
    const kml = '<?xml version="1.0"?><kml xmlns="http://www.opengis.net/kml/2.2"><Document><Placemark><name>本地独立测试</name><Point><coordinates>-103.78,44.37,0</coordinates></Point></Placemark></Document></kml>';
    await page.locator('input[type=file]').setInputFiles({ name: '本地独立测试.kml', mimeType: 'application/vnd.google-earth.kml+xml', buffer: Buffer.from(kml) });
    await page.locator('.dataset-card').waitFor();
    await page.locator('.confirm-import').click();
    await page.locator('.spatial-overlay').waitFor({ state: 'hidden' });
    await page.locator('.fab-layer').click();
    const localText = await page.locator('.local-row').innerText();
    const paneBefore = await page.locator('.leaflet-map-pane').first().getAttribute('style');
    const refresh = page.locator('.managed-layer-header uni-button');
    const refreshAndWait = async () => {
      const response = page.waitForResponse(r => new URL(r.url()).pathname === '/admin-api/webgis/layer/list');
      await refresh.click(); await response;
      await page.waitForFunction(() => document.querySelector('.managed-layer-header uni-button').getAttribute('aria-busy') === 'false');
    };
    await refreshAndWait();
    assert.equal(await page.locator('.local-row').innerText(), localText);
    assert.equal(await page.locator('.leaflet-map-pane').first().getAttribute('style'), paneBefore);
    assert.equal(await page.locator('.layer-item').count(), 6);
    await page.route('**/admin-api/webgis/layer/list', route => route.fulfill({ status: 503, body: '{}' }));
    await refreshAndWait();
    await page.getByText('同步失败，已保留当前图层。请检查登录状态和网络后重试。', { exact: true }).waitFor();
    assert.equal(await page.locator('.layer-item').count(), 6);
    assert.equal(await page.locator('.local-row').innerText(), localText);
    await page.unroute('**/admin-api/webgis/layer/list');
    await refreshAndWait();
    assert.equal(await page.locator('.layer-item .layer-error').count(), 0);
    console.log('PASS managed refresh preserves local KML and view; failed refresh preserves both; retry recovers');
    await page.locator('.panel-close').click();
    await page.screenshot({ path: path.join(output, 'app-map.png') });

    const adminPage = await context.newPage();
    await adminPage.setViewportSize({ width: 1440, height: 1000 });
    const adminErrors = [];
    adminPage.on('pageerror', e => adminErrors.push(e.message));
    const adminListPromise = adminPage.waitForResponse(r => new URL(r.url()).pathname === '/admin-api/webgis/layer/list', { timeout: 90000 });
    await adminPage.goto(`${admin}/webgis/map-view`, { timeout: 90000 });
    const adminList = (await (await adminListPromise).json()).data;
    assert.deepEqual(adminList.map(x => x.id).sort(), appList.map(x => x.id).sort());
    await adminPage.waitForFunction(() => [...document.querySelectorAll('img.leaflet-tile')].some(img => img.src.includes('/geoserver/wms?') && img.complete && img.naturalWidth), null, { timeout: 45000 });
    await adminPage.screenshot({ path: path.join(output, 'admin-map.png') });
    console.log('PASS admin and App read identical managed layer IDs and both display real map tiles');
    const authHeaders = { Authorization: `Bearer ${login.data.accessToken}`, 'tenant-id': '1' };
    const birds = await fetch('http://127.0.0.1:48081/admin-api/animal/bird-monitor/page?pageNo=1&pageSize=100', { headers: authHeaders }).then(r => r.json());
    assert.equal(birds.code, 0);
    const specimen = birds.data.list.find(row => row.longitude !== null && row.longitude !== '' && Number.isFinite(Number(row.longitude)) && Math.abs(Number(row.longitude)) <= 180 && row.latitude !== null && row.latitude !== '' && Number.isFinite(Number(row.latitude)) && Math.abs(Number(row.latitude)) <= 90);
    assert(specimen, 'An existing bird record provides a real read-only map sample');
    await page.goto(`${app}/#/pages/webgis/map?surveyKind=bird&recordId=${specimen.id}`); await page.reload();
    await page.locator('.survey-summary').waitFor({ timeout: 60000 });
    assert.match(await page.locator('.survey-summary').innerText(), new RegExp(Number(specimen.longitude).toFixed(6).replace('.', '\\.')));
    await page.locator('.local-row').waitFor({ state: 'attached' });
    const pointBox = await page.locator('.survey-point').first().boundingBox();
    assert(pointBox && pointBox.x >= 0 && pointBox.x < 390 && pointBox.y >= 0 && pointBox.y < 844, 'Existing local files must not override the focused record view');
    await page.locator('.survey-summary').getByText('查看调查详情', { exact: true }).click();
    await page.locator('.title-card').waitFor({ timeout: 60000 });
    assert.match(await page.locator('.title-card').innerText(), new RegExp(String(specimen.locationName || '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&')));
    assert.equal(await page.locator('.detail-card .error').count(), 0);
    await page.screenshot({ path: path.join(output, 'real-survey-detail-20261116.png'), fullPage: true });
    console.log('PASS real backend bird record -> map -> detail; existing local KML retained separately');
    assert(tileResults.length > 0); assert(tileResults.every(status => status === 200), JSON.stringify(tileResults));
    assert(writes.every(p => p === '/admin-api/webgis/geoserver/tile-ticket'), JSON.stringify(writes));
    assert.deepEqual(errors, []); assert.deepEqual(adminErrors, []);
    fs.writeFileSync(path.join(output, 'results.json'), JSON.stringify({ sharedLayerIds: appList.map(x => x.id), successfulAppTiles: tileResults.length, localKmlPreserved: true, failedRefreshPreserved: true, businessWrites: 0, appErrors: errors, adminErrors }, null, 2));
  } finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
