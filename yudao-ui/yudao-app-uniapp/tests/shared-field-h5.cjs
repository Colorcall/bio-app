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
        if (name === 'system/tenant/simple-list') return ok([{ id: 1, name: '测试机构' }]);
        if (name === 'system/auth/login') return ok({ accessToken: 'test-only', refreshToken: 'test-only' });
        if (name === 'system/auth/get-permission-info')
          return ok({ user: { id: 12, nickname: '试采员', username: 'lab' }, roles: [] });
        if (name === 'app/submission/create') {
          posts.push(r.postDataJSON());
          return ok(98000 + posts.length);
        }
        if (r.method() === 'GET') return ok({ list: [], total: 0 });
        unknown.push([name, r.method()]);
        return route.abort();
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
      await l('.form-card input').first().fill('LAB-OFFLINE');
      await page.waitForFunction(() => document.body.innerText.includes('已存到手机'));
      await screen('weather');
      await tap('保存试采');
      await by('继续填写').waitFor();
      await screen('trialSaved');
      await tap('继续填写');
      await l('.field-safe').waitFor();
      await page.waitForFunction(() => document.body.innerText.includes('已恢复本机草稿'));
      await page.waitForFunction(
        () => document.querySelector('.form-card input')?.value === 'LAB-OFFLINE',
        undefined,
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
      await page.setViewportSize({ width: 320, height: 740 });
      const fit = async () =>
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
      await go(trialPath);
      await page.reload();
      await tap('样点 / 样线 / 分区');
      const bird = l('.form-wrapper .form-item input').first();
      await bird.fill('BIRD-DEMO');
      await untilText('已存到手机');
      await fit();
      await untilText('离线可填写');
      await screen('bird320');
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
      await l('.login-card input').first().fill('lab');
      await l('.login-card input').nth(1).fill('mock-only');
      await tap('安全登录');
      await untilText('继续采集');
      await go('/pages/offline/list');
      await by('导入草稿').waitFor();
      await screen('import');
      await l('.trial-import .line').filter({ hasText: 'LAB-OFFLINE' }).locator('.small').click();
      await l('.uni-modal__btn').last().click();
      await untilText('试采导入');
      await l('.shelf .card').filter({ hasText: 'LAB-OFFLINE' }).locator('.small').first().click();
      await untilText('已导入试采');
      await page.waitForFunction(() => document.querySelector('.form-card input')?.value === 'LAB-OFFLINE');
      await ctx.setOffline(true);
      await l('.form-card input').first().fill('SYNC-DEMO');
      await untilText('已存到手机');
      await tap('仅保存到手机');
      await l('.queued-record').first().waitFor();
      await screen('pending');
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
      assert(posts[0].clientRecordId);
      assert(!JSON.stringify(posts[0]).includes('data:image'));
      await untilText('本机补充资料');
      await tap('查看资料');
      await l('.shelf .attachment img')
        .first()
        .evaluate((img) => img.decode());
      await screen('synced');
      console.log('PASS H5 explicit import to signed-in owner, local only, then one opted-in submission');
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
