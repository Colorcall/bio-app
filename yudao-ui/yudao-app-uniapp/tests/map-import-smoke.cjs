// Run against the local H5 dev server. Uses synthetic spatial data only.
const assert = require('node:assert/strict');
const { chromium } = require(process.env.MAP_PLAYWRIGHT_PACKAGE || 'playwright');
const { zipSync, strToU8 } = require('fflate');
const proj4 = require('proj4');
const path = require('node:path');

const wkt = 'PROJCS["WGS 84 / Pseudo-Mercator",GEOGCS["WGS 84",DATUM["WGS_1984",SPHEROID["WGS 84",6378137,298.257223563]],PRIMEM["Greenwich",0],UNIT["degree",0.0174532925199433]],PROJECTION["Mercator_1SP"],PARAMETER["central_meridian",0],PARAMETER["scale_factor",1],PARAMETER["false_easting",0],PARAMETER["false_northing",0],UNIT["metre",1],EXTENSION["PROJ4","+proj=merc +a=6378137 +b=6378137 +lat_ts=0 +lon_0=0 +x_0=0 +y_0=0 +k=1 +units=m +nadgrids=@null +wktext +no_defs"]]';
function shapeFiles(prefix, projection = wkt) {
  const [x, y] = proj4('EPSG:4326', projection, [116.4074, 39.9042]);
  const shp = Buffer.alloc(128), shx = Buffer.alloc(108);
  for (const buffer of [shp, shx]) {
    buffer.writeInt32BE(9994, 0); buffer.writeInt32BE(buffer.length / 2, 24);
    buffer.writeInt32LE(1000, 28); buffer.writeInt32LE(1, 32);
    [x, y, x, y].forEach((value, index) => buffer.writeDoubleLE(value, 36 + index * 8));
  }
  shp.writeInt32BE(1, 100); shp.writeInt32BE(10, 104); shp.writeInt32LE(1, 108); shp.writeDoubleLE(x, 112); shp.writeDoubleLE(y, 120);
  shx.writeInt32BE(50, 100); shx.writeInt32BE(10, 104);
  const dbf = Buffer.alloc(99, 0); dbf[0] = 3; dbf[1] = 126; dbf[2] = 9; dbf[3] = 15;
  dbf.writeUInt32LE(1, 4); dbf.writeUInt16LE(65, 8); dbf.writeUInt16LE(33, 10);
  dbf.write('NAME', 32); dbf[43] = 67; dbf[48] = 32; dbf[64] = 13; dbf.fill(32, 65, 98); dbf.write('独立图层', 66); dbf[98] = 26;
  return { [`${prefix}.shp`]: shp, [`${prefix}.shx`]: shx, [`${prefix}.dbf`]: dbf, [`${prefix}.prj`]: strToU8(projection), [`${prefix}.cpg`]: strToU8('UTF-8') };
}
const kml = `<?xml version="1.0" encoding="UTF-8"?><kml xmlns="http://www.opengis.net/kml/2.2"><Document>
<Placemark><name>观察点</name><description><![CDATA[<img src=x onerror="window.mapXss=true">]]></description><Point><coordinates>116.4,39.9,32</coordinates></Point></Placemark>
<Placemark><name>路线</name><LineString><coordinates>116.39,39.89 116.42,39.91</coordinates></LineString></Placemark>
<Placemark><name>参考边界</name><Polygon><outerBoundaryIs><LinearRing><coordinates>116.38,39.88 116.43,39.88 116.43,39.92 116.38,39.92 116.38,39.88</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark>
</Document></kml>`;

(async () => {
  assert.ok(process.env.MAP_TEST_PASSWORD, 'Set MAP_TEST_PASSWORD to the local test account password');
  const login = await fetch(`${process.env.MAP_API_BASE || 'http://127.0.0.1:48081'}/admin-api/system/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', 'tenant-id': '1' },
    body: JSON.stringify({ username: process.env.MAP_TEST_USER || 'admin', password: process.env.MAP_TEST_PASSWORD, captchaVerification: '' })
  }).then(response => response.json());
  assert.ok(login.data?.accessToken, 'Local login succeeded');
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  try {
    const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
    await context.addInitScript(token => {
      localStorage.setItem('token', token); localStorage.setItem('tenantId', '1');
      localStorage.setItem('userInfo', JSON.stringify({ id: 1, nickname: '地图测试' }));
    }, login.data.accessToken);
    const page = await context.newPage(), errors = [], writes = [];
    // Local file parsing is independent of managed overlays and survey points.
    for (const endpoint of ['layer/list', 'datasource/list']) await page.route(`**/admin-api/webgis/${endpoint}`, route => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, data: [] }) }));
    page.on('pageerror', error => errors.push(error.stack));
    page.on('request', request => { if (request.url().includes('/admin-api/') && request.method() !== 'GET') writes.push(request.url()); });
    await page.goto('http://localhost:5176/#/pages/webgis/map?action=import');
    await page.locator('.choose-file').waitFor({ timeout: 30000 });
    await page.locator('input[type=file]').setInputFiles({ name: '独立空间数据.kml', mimeType: 'application/vnd.google-earth.kml+xml', buffer: Buffer.from(kml) });
    await page.locator('.dataset-card').waitFor({ timeout: 45000 }).catch(async error => { console.error(await page.locator('body').innerText(), errors); throw error; });
    assert.match(await page.locator('.dataset-card').innerText(), /点、线、面/);
    assert.equal(await page.locator('.spatial-preview .leaflet-interactive').count(), 3);
    await page.screenshot({ path: path.resolve('output/map-import-preview.png') });
    await page.locator('.confirm-import').click(); await page.locator('.spatial-overlay').waitFor({ state: 'hidden' });
    assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 3);
    console.log('PASS KML point/line/polygon preview and display');
    await page.locator('.fab-layer').click(); await page.getByText('查看属性', { exact: true }).click();
    assert.match(await page.locator('.attribute-dialog').innerText(), /观察点/);
    assert.equal(await page.locator('.attribute-dialog img').count(), 0);
    assert.equal(await page.evaluate(() => window.mapXss), undefined);
    await page.locator('.attribute-dialog .close-button').click();
    await page.locator('.local-row uni-switch').click(); assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 0);
    await page.locator('.local-row uni-switch').click(); assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 3);
    console.log('PASS properties are text-only; show/hide works');
    await page.locator('.panel-close').click(); await page.locator('.fab-import').click();
    const zip = zipSync(shapeFiles('nested/projected'));
    await page.locator('input[type=file]').setInputFiles({ name: 'projected.zip', mimeType: 'application/zip', buffer: Buffer.from(zip) });
    await page.locator('.dataset-card').waitFor();
    assert.match(await page.locator('.dataset-card').innerText(), /Pseudo-Mercator/);
    await page.locator('.confirm-import').click(); await page.locator('.spatial-overlay').waitFor({ state: 'hidden' });
    const parsed = await page.evaluate(async bytes => {
      const { parseSpatialFile } = await import('/src/utils/spatial-import.ts');
      return parseSpatialFile(new File([new Uint8Array(bytes)], 'projected.zip'));
    }, [...zip]);
    assert.ok(Math.abs(parsed[0].data.features[0].geometry.coordinates[0] - 116.4074) < 0.000001);
    assert.ok(Math.abs(parsed[0].data.features[0].geometry.coordinates[1] - 39.9042) < 0.000001);
    assert.equal(parsed[0].data.features[0].properties.NAME, '独立图层');
    console.log('PASS projected SHP ZIP, UTF-8 attributes and WGS84 conversion');
    const missing = shapeFiles('missing'); delete missing['missing.prj'];
    const invalidProjection = shapeFiles('invalid'); invalidProjection['invalid.prj'] = strToU8('unknown crs');
    const multi = zipSync({ ...shapeFiles('a/first'), ...shapeFiles('b/second') });
    for (const [name, bytes, expected] of [
      ['missing.zip', zipSync(missing), '.prj'], ['invalid.zip', zipSync(invalidProjection), '坐标系无法识别'],
      ['empty.zip', zipSync({ 'readme.txt': strToU8('not spatial data') }), '未找到'],
      ['bad.kml', Buffer.from('<kml><bad></kml>'), 'KML 格式错误']
    ]) {
      const message = await page.evaluate(async ({ name, bytes }) => {
        const { parseSpatialFile } = await import('/src/utils/spatial-import.ts');
        try { await parseSpatialFile(new File([new Uint8Array(bytes)], name)); return ''; } catch (error) { return error.message; }
      }, { name, bytes: [...bytes] });
      assert.ok(message.includes(expected), `${name}: ${message}`);
    }
    console.log('PASS missing PRJ, invalid projection, empty ZIP, malformed KML rejected');
    await page.locator('.fab-import').click();
    await page.locator('input[type=file]').setInputFiles({ name: 'multi.zip', mimeType: 'application/zip', buffer: Buffer.from(multi) });
    await page.waitForFunction(() => document.querySelectorAll('.dataset-card').length === 2);
    await page.locator('.dataset-title uni-checkbox').first().click();
    await page.locator('.confirm-import').click(); await page.locator('.spatial-overlay').waitFor({ state: 'hidden' });
    await page.reload(); await page.locator('.loading-mask').waitFor({ state: 'hidden' });
    await page.locator('.spatial-dialog .close-button').click();
    await page.locator('.fab-layer').click(); await page.waitForFunction(() => document.querySelectorAll('.local-row').length === 3);
    console.log('PASS multi-SHP selection and restore after reload');
    await page.locator('.local-row .remove-link').last().click(); await page.getByText('确定', { exact: true }).click();
    await page.waitForFunction(() => document.querySelectorAll('.local-row').length === 2);
    await page.locator('.panel-close').click(); await page.locator('.fab-reset').click();
    await page.screenshot({ path: path.resolve('output/map-import-result.png') });
    await page.setViewportSize({ width: 320, height: 640 }); assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth), false);
    assert.deepEqual(writes, []); assert.deepEqual(errors, []);
    console.log('PASS remove, narrow layout, zero backend writes and zero page errors');
  } finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
