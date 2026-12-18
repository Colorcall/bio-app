const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require(process.env.UI_PLAYWRIGHT_PACKAGE || 'playwright');
const base = 'http://localhost:5176';
const output = path.resolve('output/survey-map-20261116');
const bird = { id: 501, reportId: '<img src=x onerror="window.surveyXss=1">', eventDate: '2026-11-16 08:35:00', locationName: '牡丹峰地图测试点', observer: '测试调查员', observationMethod: '样点观测', longitude: 129.68, latitude: 44.46, temperature: 0 };
const birds = Array.from({ length: 21 }, (_, i) => ({ ...bird, id: 501 + i, reportId: `MAP-${i}`, longitude: i === 1 ? '' : 129.68 + i * .001 }));
const fish = { id: 701, surveyCode: 'FISH-701', surveyDate: '2026-11-16', waterBody: '测试河段', gpsLon: '129.685', gpsLat: '44.455' };
const mammal = { id: 601, recordCode: 'MAMMAL-601', surveyDate: '2026-11-16 09:00:00', surveyLocation: '测试样线', longitudeLatitudeStartingPointSpline: '129.68,44.46', longitudeLatitudeSampleLineStop: '129.69,44.47' };
(async () => {
  fs.mkdirSync(output, { recursive: true });
  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  try {
    const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
    await context.addInitScript(() => {
      localStorage.setItem('token', 'map-isolated-test'); localStorage.setItem('tenantId', '1');
      localStorage.setItem('userInfo', JSON.stringify({ id: 1, username: '隔离测试', nickname: '地图测试' }));
      navigator.geolocation.getCurrentPosition = (success, failure) => failure({ code: 1, message: 'denied' });
    });
    const page = await context.newPage(), errors = [], requests = [];
    page.on('pageerror', e => errors.push(e.message));
    let failPage = false;
    await page.route('**/admin-api/**', async route => {
      const req = route.request(), url = new URL(req.url()); requests.push(url.pathname);
      assert.equal(req.method(), 'GET', 'This test must not write server data');
      const p = url.pathname;
      if (p.includes('/animal/bird-monitor/page') && failPage) return route.fulfill({ status: 503, body: '{}' });
      let data = [];
      if (p.endsWith('/map-setting/default')) data = { centerLongitude: 129.68, centerLatitude: 44.46, zoomLevel: 12, basemapType: 'osm', name: '牡丹峰测试区域' };
      else if (p.endsWith('/animal/bird-monitor/page')) data = { list: url.searchParams.get('pageNo') === '2' ? birds.slice(20) : birds.slice(0, 20), total: 21 };
      else if (p.endsWith('/animal/bird-monitor/get')) data = url.searchParams.get('id') === '999' ? { ...bird, id: 999, longitude: '', latitude: null } : bird;
      else if (p.endsWith('/animal/mammal-monitor/get')) data = mammal;
      else if (p.endsWith('/fish/survey-event/get')) data = fish;
      else if (p.includes('/survey-detail/list-by-event-id')) data = [{ id: 1, scientificName: '测试鸟种', countAdult: 0, behaviorType: '休息' }];
      else if (p.includes('/plant/monitor-record/detail')) data = { id: 801, type: 1, placeName: '植物测试样地', monitorTime: '2026-11-16 10:00:00', longitude: 129.68, latitude: 44.46, speciesData: [{ plantNameCn: '红松', count: 0 }] };
      else if (p.includes('/plant/monitor-record/page')) data = { list: [{ id: 801, type: 1, placeName: '植物测试样地', monitorTime: '2026-11-16 10:00:00' }], total: 1 };
      return route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, data }) });
    });

    await page.goto(`${base}/#/pages/animal/record-list?animalClass=bird`);
    await page.locator('.record-map-actions').first().waitFor();
    await page.locator('.record-map-actions').first().getByText('地图位置').click();
    await page.locator('.survey-summary').waitFor();
    assert.match(await page.locator('.survey-summary').innerText(), /牡丹峰地图测试点/);
    await page.locator('.survey-summary .summary-title').getByText('×', { exact: true }).click();
    await page.locator('.survey-point').first().hover();
    await page.locator('.leaflet-tooltip').waitFor();
    assert.equal(await page.locator('.leaflet-tooltip img').count(), 0);
    await page.locator('.survey-point').first().click();
    await page.locator('.survey-summary').waitFor();
    assert.equal(await page.locator('.survey-summary img').count(), 0);
    assert.equal(await page.evaluate(() => window.surveyXss), undefined);
    await page.locator('.survey-summary').getByText('查看调查详情', { exact: true }).click();
    await page.getByText('测试鸟种', { exact: true }).waitFor();
    assert.match(await page.locator('.child-record').first().innerText(), /0/);
    assert.match(await page.locator('.title-card').innerText(), /2026-11-16 08:35/);
    console.log('PASS animal list -> precise record map -> read-only detail with species, date and zero values');
    await page.screenshot({ path: path.join(output, 'record-detail.png'), fullPage: true });

    for (const [kind, id, expected, count] of [['mammal',601,'样线终点',3],['fish',701,'129.685000',1],['plant',801,'监测记录坐标',1]]) {
      await page.goto(`${base}/#/pages/webgis/map?surveyKind=${kind}&recordId=${id}`);
      await page.reload();
      await page.locator('.survey-summary').waitFor();
      assert.match(await page.locator('.survey-summary').innerText(), new RegExp(expected));
      assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), count);
    }
    console.log('PASS mammal start/end and line, fish-specific fields, plant record location');
    await page.goto(`${base}/#/pages/webgis/map?surveyKind=bird&recordId=999`);
    await page.reload();
    await page.locator('.survey-summary').waitFor();
    assert.match(await page.locator('.survey-summary').innerText(), /未记录有效坐标/);
    assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 0);

    await page.goto(`${base}/#/pages/webgis/map`);
    await page.reload();
    await page.locator('.survey-toggle').waitFor(); await page.locator('.survey-toggle').click();
    await page.locator('.survey-row').nth(19).waitFor();
    assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 19);
    await page.locator('.survey-records').getByText('加载更多', { exact: true }).click();
    await page.locator('.survey-row').nth(20).waitFor();
    failPage = true; await page.locator('.survey-tools').getByText('刷新', { exact: true }).click();
    await page.locator('.survey-error').waitFor();
    assert.equal(await page.locator('.survey-row').count(), 21);
    assert.equal(await page.locator('.map-canvas .leaflet-interactive').count(), 20);
    failPage = false;
    await page.locator('.survey-row').first().click();
    await page.locator('.survey-summary').waitFor();
    await page.screenshot({ path: path.join(output, 'survey-map.png') });
    console.log('PASS pagination includes 21 records; missing coordinates omitted; failed refresh retains records and points');

    const checks = await page.evaluate(async () => {
      const { surveyPositions, applyAnimalPosition, position } = await import('/src/utils/survey-location.ts');
      const result = {};
      for (const kind of ['bird','mammal','fish','amphibian','reptile']) {
        const record = {}; applyAnimalPosition(record, kind, 129.68,44.46);
        if (['mammal','amphibian','reptile'].includes(kind)) applyAnimalPosition(record,kind,129.69,44.47,true);
        result[kind] = { record, points: surveyPositions(kind,record) };
      }
      result.invalid = [position('',0),position(false,0),position(' ',0),position(181,1),position(1,91)];
      result.zero = position(0,0);
      const original={longitude:'120',latitude:'30'};
      try { applyAnimalPosition(original,'bird',NaN,44); } catch { result.unchanged=original; }
      return result;
    });
    assert(checks.invalid.every(p => p === null)); assert.deepEqual(checks.zero, { lng:0,lat:0,label:'记录位置' });
    assert.deepEqual(checks.unchanged,{longitude:'120',latitude:'30'});
    for (const kind of ['bird','mammal','fish','amphibian','reptile']) assert.equal(checks[kind].points[0].lng,129.68);
    assert.equal(checks.mammal.points[1].lng,129.69); assert.equal(checks.fish.record.longitude,undefined);
    console.log('PASS coordinate mapping for all five animal groups; invalid, missing and zero coordinates handled correctly');
    await page.goto(`${base}/#/pages/animal/record?animalClass=bird&method=point_transect`);
    await page.locator('.gps-btn').waitFor(); await page.locator('.gps-btn').click();
    await page.getByText('定位失败，请检查权限后重试，或人工填写坐标。', { exact: true }).waitFor();
    assert.equal(await page.locator('.gps-input input').first().inputValue(),'');
    assert.equal(await page.locator('.gps-input input').nth(1).inputValue(),'');
    assert.deepEqual(errors,[]);
    fs.writeFileSync(path.join(output,'results.json'),JSON.stringify({ checks, errors, serverWrites:0, status:'PASS' },null,2));
    console.log('PASS denied GPS leaves coordinates empty; no simulated locations; no page errors or server writes');
  } finally { await browser.close(); }
})().catch(e => { console.error(e); process.exitCode=1; });
