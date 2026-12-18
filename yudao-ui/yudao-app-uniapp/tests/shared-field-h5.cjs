'use strict';
// H5 smoke test using built static files. No live network or deployment required.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const root = path.resolve(process.env.FIELD_BUILD_DIR || 'dist/build/h5');
const base = 'https://survey.invalid';
const mimes = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript',
  '.css': 'text/css',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.woff2': 'font/woff2',
  '.json': 'application/json'
};
(async () => {
  const browser = await chromium.launch({ channel: process.env.CHROME_CHANNEL || 'msedge', headless: true });
  const output = process.env.FIELD_SHOTS;
  try {
    const ctx = await browser.newContext({ viewport: { width: 375, height: 812 }, locale: 'zh-CN' });
    const posts = [],
      pages = [],
      errors = [],
      unknown = [];
    let available = true;
    await ctx.route('**/*', async (route) => {
      const r = route.request(),
        u = new URL(r.url());
      if (u.pathname.includes('/admin-api/')) {
        const name = u.pathname.split('/admin-api/')[1];
        pages.push(name);
        if (!available) return route.abort('internetdisconnected');
        const ok = (data) =>
          route.fulfill({
            contentType: 'application/json',
            headers: {
              'access-control-allow-origin': base,
              'access-control-allow-methods': 'GET,POST,OPTIONS',
              'access-control-allow-headers': 'authorization,tenant-id,content-type'
            },
            json: { code: 0, data }
          });
        if (r.method() === 'OPTIONS') return ok(true);
        if (name === 'system/tenant/get-id-by-name') {
          const tenant = new URL(r.url()).searchParams.get('name');
          return ok(tenant === '测试机构' ? 1 : null);
        }
        if (name === 'system/auth/login') return ok({ accessToken: 'test-only', refreshToken: 'test-only' });
        if (name === 'system/auth/get-permission-info')
          return ok({ user: { id: 12, nickname: '试采员', username: 'lab' }, roles: [] });
        if (name === 'app/submission/create') {
          posts.push(r.postDataJSON());
          return ok(98000 + posts.length);
        }
        if (name === 'webgis/map-setting/default')
          return ok({ name: '测试地图', centerLatitude: 23, centerLongitude: 111, zoomLevel: 10, basemapType: 'terrain' });
        if (name === 'webgis/datasource/list') return ok([]);
        if (name === 'webgis/layer/list') return ok([
          { id: 40, name: '模拟区域图层', serviceType: 'geojson', url: 'https://layers.invalid/boundary', visible: true }
        ]);
        if (name === 'animal/bird-monitor/page') return ok({ total: 1, list: [
          { id: 7002, longitude: 111, latitude: 23, reportId: 'BIRDMAP2', locationName: '模拟调查点', surveyDate: '2026-12-17' }
        ] });
        if (name === 'plant/monitor-site/page') return ok({ total: 1, list: [{ id: 51, name: '测试样地', code: 'SITE51' }] });
        if (name === 'plant/quadrat/list-by-site')
          return ok([{ id: 61, siteId: 51, type: 1, name: '试验样方', code: 'Q61', width: 2, length: 3 }]);
        if (r.method() === 'GET') return ok({ list: [], total: 0 });
        unknown.push([name, r.method()]);
        return route.abort();
      }
      if (u.origin === 'https://layers.invalid') {
        if (r.headers()['authorization'] || r.headers()['tenant-id']) unknown.push('credentials on external layer');
        return route.fulfill({ headers: { 'access-control-allow-origin': '*' }, json: {
          type: 'FeatureCollection', features: [{ type: 'Feature', properties: {}, geometry: {
            type: 'Polygon', coordinates: [[[110.93, 23.04], [110.93, 22.97], [111.07, 22.97], [111.07, 23.04], [110.93, 23.04]]]
          } }]
        } });
      }
      if (u.host === 'server.arcgisonline.com' || u.host.endsWith('.tile.openstreetmap.org')) {
        if (r.headers().authorization) unknown.push('credentials on background tile');
        if (u.host === 'server.arcgisonline.com' && /\/tile\/1[5-9]\//.test(u.pathname)) {
          if (u.searchParams.get('blankTile') !== 'false') unknown.push('missing blank tile check');
          return route.fulfill({ status: 404 });
        }
        return route.fulfill({ contentType: 'image/svg+xml',
          body: '<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256"><path d="M0 0V256H256V0Z" fill="#edf5eb" stroke="#d4e3d2"/></svg>' });
      }
      // uni-app uses a decorative CSS transition texture. Exercise this screen without that network asset.
      if (u.href === 'https://cdn.dcloud.net.cn/img/shadow-grey.png' && r.resourceType() === 'image')
        return route.abort();
      if (u.origin !== base) {
        unknown.push(u.origin);
        return route.abort();
      }
      const file = path.resolve(root, '.' + (u.pathname === '/' ? '/index.html' : u.pathname));
      if (!file.startsWith(root + path.sep) || !fs.existsSync(file)) return route.fulfill({ status: 404 });
      return route.fulfill({
        path: file,
        contentType: mimes[path.extname(file)] || 'application/octet-stream'
      });
    });
    const page = await ctx.newPage();
    page.setDefaultTimeout(4800);
    page.on('pageerror', (e) => errors.push(e.message));
    page.on('console', (m) => {
      if (m.type() === 'error' && !m.text().includes('Failed to load resource'))
        console.log('Browser:', m.text().slice(0, 180));
    });
    const l = (s) => page.locator(s),
      by = (s) => page.getByText(s, { exact: true }).first();
    const screen = async (key) => {
      if (output) await page.screenshot({ path: path.join(output, key + '.png') });
    };
    const go = async (url) => {
      await page.goto(base + '/#' + url);
    };
    const tap = async (t) => {
      await by(t).click();
    };
    const dump = async () => {
      console.log(page.url(), (await l('body').innerText()).slice(0, 650), errors);
    };
    try {
      await page.goto(base);
      await by('离线试采 · 动物 / 植物 / 环境').waitFor();
      const manifest = JSON.parse(fs.readFileSync(path.join(__dirname, '../src/manifest.json'), 'utf8'));
      const info = await l('.build-info').first().innerText();
      assert(info.includes('H5') && info.includes('v' + manifest.versionName) && info.includes('构建 ' + manifest.versionCode), info);
      assert(/提交 [0-9a-f]{7}|源码快照/.test(info), info);
      if (process.env.BIO_APP_COMMIT) assert(info.includes(process.env.BIO_APP_COMMIT.toLowerCase().slice(0, 7)), info);
      console.log('PASS H5 login build label', info);
      await screen('login');
      await tap('离线试采 · 动物 / 植物 / 环境');
      await l('.survey .entry').first().waitFor();
      await screen('classes');
      assert.equal(await l('.survey .entry').count(), 19);
      await tap('植物');
      assert.equal(await l('.survey .entry').count(), 5);
      await tap('环境');
      assert.equal(await l('.survey .entry').count(), 4);
      await tap('气象监测');
      await l('.field-safe').waitFor();
      await ctx.setOffline(true);
      const fileReady = page.waitForEvent('filechooser');
      await tap('拍照 / 传图');
      const picker = await fileReady;
      await picker.setFiles({
        name: 'synthetic.png',
        mimeType: 'image/png',
        buffer: Buffer.from(
          'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aGfoAAAAASUVORK5CYII=',
          'base64'
        )
      });
      await by('重拍现场照片').waitFor();
      // The trial list displays up to 42 characters of a user's site code.
      const draftCode = 'LAB' + 'W08'.repeat(13);
      await l('.form-card input').first().fill(draftCode);
      await page.waitForFunction(() => document.body.innerText.includes('已存到手机'));
      await screen('weather');
      await tap('保存试采');
      await by('继续填写').waitFor();
      const fit = async () =>
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
      await page.setViewportSize({ width: 320, height: 740 });
      await l('.shelf .card').filter({ hasText: draftCode }).waitFor();
      await fit();
      await screen('trialSaved');
      await tap('继续填写');
      await l('.field-safe').waitFor();
      await page.waitForFunction(() => document.body.innerText.includes('已恢复本机草稿'));
      await page.waitForFunction(
        (code) => document.querySelector('.form-card input')?.value === code,
        draftCode,
        { timeout: 2200 }
      );
      await by('重拍现场照片').waitFor();
      await l('.field-safe .photo img')
        .first()
        .evaluate((img) => img.decode());
      await screen('reopened');
      assert.equal(posts.length, 0);
      console.log('PASS H5 trial menus and recovered saved weather trial');
      const untilText = (text) => page.waitForFunction((t) => document.body.innerText.includes(t), text);
      const trialPath = '/pages/offline/trial';
      await go(trialPath);
      await page.reload();
      await tap('样点 / 样线 / 分区');
      const bird = l('.form-wrapper .form-item input').first();
      await bird.fill('BIRD-DEMO');
      await untilText('已存到手机');
      await fit();
      await untilText('离线可填写');
      await screen('bird320');
      const animalId = l('.sub-form-item').filter({ hasText: '动物编号' }).locator('input').first();
      await animalId.pressSequentially('123456', { delay: 25 });
      assert.equal(await animalId.inputValue(), '123456');
      assert(await animalId.isEditable());
      await untilText('已存到手机');
      console.log('PASS manual multi-digit animal ID remains editable.');
      await l('.field-safe .act').first().click();
      await untilText('BIRD-DEMO');
      await tap('植物');
      await tap('乔木层');
      await l('.sp-form-item.full input').first().fill('红松');
      await untilText('已存到手机');
      await fit();
      await screen('plant320');
      await l('.field-safe .act').first().click();
      await untilText('红松');
      await l('.shelf .card').filter({ hasText: '红松' }).locator('.small').first().click();
      await untilText('已恢复本机草稿');
      await page.waitForFunction(() => document.querySelector('.sp-form-item.full input')?.value === '红松');
      assert.equal(await l('.sp-form-item.full input').first().inputValue(), '红松');
      assert.equal(posts.length, 0);
      await page.setViewportSize({ width: 375, height: 812 });
      console.log('PASS H5 320px animal and plant forms, species recovered offline');
      await go(trialPath);
      await page.reload();
      await tap('植物');
      await tap('新建样地');
      await l('.modal-body .field-safe').waitFor();
      await screen('modal');
      const input = l('.modal-body .input-wrap input').first();
      await input.fill('LAB-A');
      await untilText('已存到手机');
      await tap('取消');
      await l('.modal-body').waitFor({ state: 'hidden' });
      await l('.fab-btn').click();
      await input.waitFor();
      assert.equal(await input.inputValue(), '');
      await input.fill('LAB-B');
      await untilText('已存到手机');
      await tap('保存试采');
      await untilText('LAB-B');
      await untilText('LAB-A');
      await screen('afterSite');
      console.log('PASS H5 two sites created independently');
      await ctx.setOffline(false);
      await tap('返回登录');
      await l('.login-card input').nth(0).fill('测试机构');
      await l('.login-card input').nth(1).fill('lab');
      await l('.login-card input').nth(2).fill('mock-only');
      await tap('安全登录');
      await untilText('继续采集');
      await go('/pages/offline/list');
      await by('导入草稿').waitFor();
      const importRow = l('.trial-import .line').filter({ hasText: draftCode });
      const importButton = importRow.locator('.small');
      await importButton.waitFor();
      for (const width of [390, 360, 320]) {
        await page.setViewportSize({ width, height: 740 });
        await fit();
        // uni-app recomputes rpx on resize. Check actionability and measure both in the same frame.
        await importButton.click({ trial: true });
        const { row, btn } = await importRow.evaluate((element) => {
          const rect = (item) => {
            const { x, width } = item.getBoundingClientRect();
            return { x, width };
          };
          return { row: rect(element), btn: rect(element.querySelector('.small')) };
        });
        assert(row && btn && btn.width > 0 && btn.x >= row.x && btn.x + btn.width <= row.x + row.width + 1);
      }
      await screen('import');
      await importButton.click();
      await l('.uni-modal__btn').last().click();
      await untilText('试采导入');
      await l('.shelf .card').filter({ hasText: draftCode }).locator('.small').first().click();
      await untilText('已导入试采');
      await page.waitForFunction((code) => document.querySelector('.form-card input')?.value === code, draftCode);
      console.log('PASS H5 long trial code wraps, import stays reachable at 320/360/390px and restores the full code');
      await page.setViewportSize({ width: 375, height: 812 });
      await ctx.setOffline(true);
      await l('.form-card input').first().fill('SYNC-DEMO');
      await untilText('已存到手机');
      await tap('仅保存到手机');
      await l('.queued-record').first().waitFor();
      await screen('pending');
      assert.equal(posts.length, 0);
      await tap('修改');
      const titleInput = l('.record-title input').first();
      const summaryInput = l('.record-summary textarea').first();
      const originalTitle = await titleInput.inputValue();
      const originalSummary = await summaryInput.inputValue();
      const titleHeight = await l('.record-title').first().boundingBox();
      assert(titleHeight && titleHeight.height >= 40);
      await titleInput.fill('标'.repeat(201));
      await tap('保存到本地');
      await untilText('记录标题不能超过 200 个字符');
      await l('.uni-modal__btn').last().click();
      await titleInput.fill('标'.repeat(200));
      await summaryInput.fill('摘'.repeat(501));
      await tap('保存到本地');
      await untilText('地点／日期摘要不能超过 500 个字符');
      await l('.uni-modal__btn').last().click();
      await tap('取消修改');
      await tap('修改');
      assert.equal(await titleInput.inputValue(), originalTitle);
      assert.equal(await summaryInput.inputValue(), originalSummary);
      const editedTitle = '监测'.repeat(100);
      const editedSummary = '记录'.repeat(250);
      await titleInput.fill(editedTitle);
      await summaryInput.fill(editedSummary);
      await tap('保存到本地');
      await untilText('修改已保存到本地');
      await tap('修改');
      assert.equal(await titleInput.inputValue(), editedTitle);
      assert.equal(await summaryInput.inputValue(), editedSummary);
      await tap('取消修改');
      assert.equal(posts.length, 0);
      await tap('联网后同步');
      await l('.uni-modal__btn').last().click();
      await untilText('取消自动同步');
      await page.waitForTimeout(820);
      assert.equal(posts.length, 0);
      await ctx.setOffline(false);
      await page.waitForFunction(() => !JSON.parse(localStorage.getItem('offline_records') || '[]').length);
      assert.equal(posts.length, 1);
      assert.equal(posts[0].payload.stationName, 'SYNC-DEMO');
      assert.equal(posts[0].bizTitle, editedTitle);
      assert.equal(posts[0].bizSummary, editedSummary);
      console.log('PASS H5 local title and summary fit, limit errors, cancel, durable edit and full-length sync');
      assert(posts[0].clientRecordId);
      assert(!JSON.stringify(posts[0]).includes('data:image'));
      await untilText('本机补充资料');
      await tap('查看资料');
      await l('.shelf .attachment img')
        .first()
        .evaluate((img) => img.decode());
      await screen('synced');
      console.log('PASS H5 explicit import to signed-in owner, local only, then one opted-in submission');
      await go('/pages/index/index');
      await untilText('继续采集');
      // Intercept the geolocation call in this synthetic browser, never use the device location.
      await page.evaluate(() => {
        window.mapRequests = 0;
        navigator.geolocation.getCurrentPosition = (success) => {
          window.mapRequests++;
          window.provideMapFix = () => success({
            coords: { latitude: 23, longitude: 111, accuracy: 6 }, timestamp: Date.now()
          });
        };
      });
      await l('.tab-item').nth(3).click();
      await l('.map-root.embedded .leaflet-tile-loaded').first().waitFor({ state: 'attached' });
      assert.equal(await l('.map-shortcuts, .enter-btn, .map-page .map-topbar').count(), 0);
      assert.equal(await page.evaluate(() => window.mapRequests), 0);
      assert.equal(await l('.layer-panel').isVisible(), false);
      const tools = l('.map-tools .map-tool');
      assert.equal(await tools.count(), 5);
      for (const [width, height] of [[320, 568], [844, 390], [390, 844]]) {
        await page.setViewportSize({ width, height });
        await l('.fab-locate').click({ trial: true });
        const visible = await tools.evaluateAll((buttons) => {
          const map = document.querySelector('.map-page .map-canvas').getBoundingClientRect();
          const tabs = document.querySelector('.glass-tabbar').getBoundingClientRect();
          const boxes = buttons.map((button) => button.getBoundingClientRect());
          return Math.abs(map.bottom - tabs.top) < 2 && tabs.bottom <= innerHeight + 1 &&
            boxes.every((box, i) => box.width > 0 && box.height > 0 &&
              box.left > map.right - 95 && box.right <= map.right + 1 && box.bottom <= tabs.top &&
              box.top >= (i ? boxes[i - 1].bottom : map.top) - 1);
        });
        assert(visible, 'Map controls and navigation must remain visible without overlap at ' + width);
      }
      await screen('map-tab');
      await l('.fab-layer').click();
      await l('.layer-panel').waitFor();
      await l('.survey-toggle').click();
      await l('.survey-row').first().waitFor();
      assert.equal(await l('.layer-panel').isVisible(), false);
      await l('.fab-import').click();
      await l('.spatial-dialog').waitFor();
      assert.equal(await l('.survey-panel').count(), 0);
      await l('.spatial-dialog .close-button').click();
      await l('.fab-locate').click();
      await l('.fab-locate.locating').click();
      await page.evaluate(() => window.provideMapFix());
      assert.equal(await l('.map-info .info-txt').count(), 0);
      await l('.fab-locate').click();
      await page.evaluate(() => window.provideMapFix());
      await l('.map-info .info-txt').filter({ hasText: '111.000000' }).waitFor();
      await l('.fab-reset').click();
      await l('.tab-item').first().click();
      await l('.map-root').waitFor({ state: 'detached' });
      assert.equal(await l('input[type=file]').count(), 0);
      await tap('野外地图');
      await l('.map-root.embedded .leaflet-map-pane').waitFor({ state: 'attached' });
      await l('.tab-item').first().click();
      await l('.map-root').waitFor({ state: 'detached' });
      console.log('PASS direct map tab, right-hand tools, exclusive panels, opt-in location, cancel, reset and re-entry.');
      await go('/pages/webgis/map');
      await l('.survey-toggle').click();
      await l('.survey-row').first().waitFor();
      await l('.survey-panel .close').click();
      await l('.survey-point').first().waitFor({ state: 'attached' });
      await l('.leaflet-overlay-pane path:not(.survey-point)').first().waitFor({ state: 'attached' });
      await l('.leaflet-tile-loaded').first().waitFor({ state: 'attached' });
      await l('.survey-point').first().click();
      await untilText('BIRDMAP2');
      await l('uni-toast').first().waitFor({ state: 'hidden' });
      await screen('map-point');
      await l('.survey-toggle').click();
      await l('.survey-row').first().click();
      await untilText('已放大显示可用底图');
      await l('.leaflet-tile-loaded[src*="/tile/14/"]').first().waitFor({ state: 'attached' });
      assert.equal(await l('.survey-point').count(), 1);
      await screen('map-fallback');
      console.log('PASS high-zoom tile outage retains the selected survey at the same map scale.');
      await l('.fab-layer').click();
      await untilText('模拟区域图层');
      await l('.layer-item uni-switch').click();
      await l('.leaflet-overlay-pane path:not(.survey-point)').waitFor({ state: 'detached' });
      await l('.managed-layer-header button, .managed-layer-header uni-button').first().click();
      await page.waitForTimeout(350);
      assert.equal(await l('.leaflet-overlay-pane path:not(.survey-point)').count(), 0);
      assert.equal(await l('.survey-point').count(), 1);
      await screen('map-layer-off');
      await l('.layer-panel .panel-close').click();
      await l('.map-topbar .back-btn').click();
      await l('.map-root').waitFor({ state: 'detached' });
      console.log('PASS H5 map tiles, external overlay without tokens, survey selection, visibility after refresh and exit.');
      await go('/pages/plant/record?type=1');
      await untilText('试验样方');
      await ctx.setOffline(true);
      await page.reload();
      await untilText('离线样方');
      await untilText('试验样方');
      await screen('h5-offline-plot');
      await go('/pages/index/index');
      await untilText('继续采集');
      await untilText('测试机构');
      await untilText('离线资料已缓存 1/5 组');
      await screen('h5-offline-home');
      await ctx.setOffline(false);
      console.log('PASS complete plot snapshot on normal visit, offline institution and readiness.');
      assert.deepEqual(errors, []);
      assert.deepEqual(unknown, []);
      console.log('PASS isolated browser UI, all requests intercepted');
    } catch (e) {
      await screen('problem');
      await dump();
      throw e;
    }
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
