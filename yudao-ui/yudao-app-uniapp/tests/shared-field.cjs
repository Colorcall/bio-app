// Isolated cross-platform component tests. No account, network, or device storage is used.
// Run "node tests/shared-field.cjs" for uni Storage. Add "--sqlite" on Node 22.13+ for App Plus.
'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const ts = require('typescript');
const vue = require('vue');
const root = path.resolve(__dirname, '../src');
const sqlite = process.argv.includes('--sqlite') ? new (require('node:sqlite').DatabaseSync)(':memory:') : null;
const env = new Set([sqlite ? 'APP-PLUS' : 'APP-HARMONY']);
const db = new Map(),
  files = new Set(),
  posts = [],
  uploads = [],
  notifications = [];
const auth = {};
const offline = { up: false, error: '', failSave: false, calls: 0, saves: 0, approve: true };
let hooks,
  opts,
  fix,
  referenceError = false;
function login(uid = 1, tenant = 100) {
  Object.assign(auth, { token: 'synthetic', isLoggedIn: true, tenantId: tenant, userInfo: { id: uid } });
}
function logout() {
  Object.assign(auth, { token: '', isLoggedIn: false, tenantId: null, userInfo: null });
}
function photo() {
  const file = 'file:///tmp/' + files.size + '.jpg';
  files.add(file);
  return file;
}
const emitter = new (require('node:events').EventEmitter)();
global.getCurrentPages = () => [{ $page: { options: opts } }];
global.uni = {
  $on: (name, fn) => emitter.on(name, fn),
  $off: (name, fn) => emitter.off(name, fn),
  $emit: (name) => emitter.emit(name),
  getStorageSync: (key) => db.get(key) || '',
  getStorageInfoSync: () => ({ keys: [...db.keys()] }),
  setStorageSync(key, value) {
    if (offline.failSave) throw new Error('quota');
    db.set(key, value);
  },
  removeStorageSync: (key) => db.delete(key),
  getNetworkType: (o) => o.success({ networkType: offline.up ? 'wifi' : 'none' }),
  saveFile(o) {
    if (!files.has(o.tempFilePath)) return o.fail({});
    const savedFilePath = '_doc/saved-' + ++offline.saves + '.jpg';
    // Saving a native file can move it. Never rely on reading a temp file twice.
    files.delete(o.tempFilePath);
    files.add(savedFilePath);
    o.success({ savedFilePath });
  },
  showToast: (o) => notifications.push(o.title),
  showModal(o) {
    notifications.push(o.title);
    o.success?.({ confirm: offline.approve });
  },
  getLocation(o) {
    fix = o;
  },
  setNavigationBarTitle() {},
  showLoading() {},
  hideLoading() {},
  navigateBack() {},
  redirectTo() {}
};
if (sqlite)
  global.plus = {
    sqlite: {
      isOpenDatabase: () => true,
      executeSql: (o) => {
        sqlite.exec(o.sql);
        o.success();
      },
      selectSql: (o) => o.success(sqlite.prepare(o.sql).all())
    }
  };
const stubs = {
  vue: { ...vue, onMounted: (fn) => hooks.mount.push(fn), onBeforeUnmount: (fn) => hooks.close.push(fn) },
  '@dcloudio/uni-app': {
    onLoad: (fn) => hooks.load.push(fn),
    onHide: (fn) => hooks.hide.push(fn),
    onBackPress: (fn) => hooks.back.push(fn),
    onUnload: (fn) => hooks.close.push(fn)
  },
  '@/store/auth': { useAuthStore: () => auth },
  '@/utils/request': { RequestBusinessError: class extends Error {} },
  '@/api/app/submission': {
    appSubmissionApi: {
      async getMyPage() {
        offline.calls++;
        if (referenceError) throw Error('offline');
        return { list: [] };
      },
      async create(data) {
        posts.push(structuredClone(data));
        if (offline.error === 'lost') throw Error('no receipt');
        if (offline.error === 'invalid') return null;
        return posts.length + 100;
      }
    }
  },
  '@/api/infra/file': {
    fileApi: {
      async uploadFile(file) {
        assert(files.has(file), 'missing media ' + file);
        uploads.push(file);
        if (offline.error === 'photo') throw Error('photo rejected');
        return 'https://files.invalid/' + uploads.length + '.jpg';
      }
    }
  }
};
function preprocess(input) {
  const stack = [true];
  return input
    .split(/\r?\n/)
    .filter((line) => {
      const directive = /^\s*\/\/\s*#(ifdef|ifndef|endif)\s*(.*)$/.exec(line);
      if (!directive) return stack.at(-1);
      if (directive[1] === 'endif') stack.pop();
      else {
        const enabled = directive[2].split('||').some((flag) => env.has(flag.trim()));
        stack.push(stack.at(-1) && (directive[1] === 'ifdef' ? enabled : !enabled));
      }
      return false;
    })
    .join('\n');
}
const modules = new Map();
function load(spec, from = root) {
  if (stubs[spec]) return stubs[spec];
  if (spec.startsWith('@/components/') || spec.startsWith('@/api/')) return {};
  let file = spec.startsWith('@/') ? path.join(root, spec.slice(2)) : path.resolve(from, spec);
  if (!file.endsWith('.vue') && !file.endsWith('.ts')) file += '.ts';
  if (modules.has(file)) return modules.get(file);
  let code = fs.readFileSync(file, 'utf8');
  if (file.endsWith('.vue')) code = code.match(/<script[^>]*>([\s\S]*?)<\/script>/)[1];
  const out = ts.transpileModule(preprocess(code), {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2021,
      esModuleInterop: true
    }
  }).outputText;
  const api = {};
  modules.set(file, api);
  new Function('exports', 'require', out + '\n//# sourceURL=' + file.split(path.sep).pop())(api, (s) =>
    load(s, path.dirname(file))
  );
  return api;
}
const catalog = load('@/utils/field-catalog');
const work = load('@/utils/draft-db'),
  q = load('@/utils/offline');
const { accountScope } = load('@/utils/account-scope');
const list = (scope = accountScope()) => work.listWork(scope);
const pause = (ms) => new Promise((r) => setTimeout(r, ms));
async function until(fn) {
  for (let i = 0; i < 120; i++) {
    if (await fn()) return;
    await pause(10);
  }
  throw Error('Condition not met. ' + notifications.at(-1));
}
async function page(route) {
  const [name, query] = route.split('?');
  opts = Object.fromEntries(new URLSearchParams(query));
  const scope = vue.effectScope();
  const h = (hooks = { load: [], mount: [], back: [], hide: [], close: [] });
  const setup = load('@' + name + '.vue').default.setup;
  const vm = scope.run(() => vue.proxyRefs(setup()));
  for (const action of [...h.load, ...h.mount]) await action(opts);
  assert(vm.work.ready, route + ' ' + vm.work.status);
  return {
    vm,
    h,
    close() {
      for (const cb of h.close) cb();
      scope.stop();
    }
  };
}
const routeFor = (row, trial = false) =>
  row.path + (row.path.includes('?') ? '&' : '?') + 'workId=' + row.id + (trial ? '&trial=1' : '');
const submit = (vm, local = false) => (vm.handleSubmit || vm.submit || vm.handleCreate)(local);
const paths = catalog.catalog.flatMap((group) => group.flatMap((section) => section.choices.map((x) => x.url)));
const weather = '/pages/environment/record?type=meteorology';

async function catalogRoundtrip() {
  logout();
  assert.deepEqual(
    catalog.catalog.map((group) => group.flatMap((s) => s.choices).length),
    [19, 5, 4]
  );
  assert.equal(new Set(paths).size, 28);
  for (const path of paths) {
    const p = await page(path + '&trial=1'),
      v = p.vm;
    assert(v.work.trial);
    if (path.includes('/animal/')) {
      assert(!v.baseFields.some((f) => f.source));
      v.formData.base.attachmentUrls = photo();
      if (v.formData.subTables.length) v.formData.subTables[0].remark = 'DEMO';
    } else if (path.includes('/plant/record')) {
      v.speciesList[0].plantNameCn = 'DEMO';
      v.form.samplePhoto = photo();
    } else {
      v.work.note.photo = photo();
      if (path.includes('/environment/')) v.form.stationName = 'TEST';
      else {
        assert(v.showModal);
        v.form.name = 'TEST';
      }
    }
    await submit(v);
    assert(!v.work.ready, v.work.status);
    p.close();
    const row = (await list(work.TRIAL_SCOPE)).find(
      (x) => x.path === path || (x.path === '/pages/plant/site' && path.includes('/site?'))
    );
    assert(row?.state === 'ready' && row.hasPhoto, path);
    const reopened = await page(routeFor(row, true));
    assert(reopened.vm.work.restored);
    const r = reopened.vm;
    assert(files.has(r.formData?.base.attachmentUrls || r.form?.samplePhoto || r.work.note.photo), path);
    reopened.close();
  }
  assert.equal((await list(work.TRIAL_SCOPE)).length, 28);
  assert.equal(offline.calls + uploads.length + posts.length, 0);
  assert.equal((await q.getOfflineRecords()).length, 0);
  login();
  const owner = accountScope(),
    trials = await list(work.TRIAL_SCOPE);
  assert.equal((await list()).length, 0);
  await assert.rejects(work.transferWork(work.TRIAL_SCOPE, owner, trials[0], () => false));
  offline.failSave = true;
  await assert.rejects(work.transferWork(work.TRIAL_SCOPE, owner, trials[0], () => true));
  offline.failSave = false;
  assert.equal((await list(work.TRIAL_SCOPE)).length, 28);
  console.log(
    'PASS 19 animal, 5 plant and 4 environment trials with durable media. No background writes to API.'
  );
  for (const trial of trials) {
    await work.transferWork(work.TRIAL_SCOPE, owner, trial, () => owner === accountScope());
    await assert.rejects(work.transferWork(work.TRIAL_SCOPE, owner, trial, () => true));
    const p = await page(routeFor(trial)),
      v = p.vm;
    assert(v.work.imported && !v.work.trial);
    if (v.formData) {
      for (const f of v.baseFields.filter((f) => f.required))
        v.formData.base[f.key] = f.source ? 2 : f.type === 'date' ? '2026-12-17' : 'DEMO';
      load('@/utils/survey-location').applyAnimalPosition(v.formData.base, v.animalClass, 8, 7);
    } else if (v.speciesList) {
      v.selectedQuadrat = { id: 1, siteId: 2, siteName: 'DEMO', length: 4, width: 5 };
      Object.assign(v.form, { monitorDate: '2026-12-17', monitorUser: 'DEMO' });
    } else if (v.config) {
      for (const f of v.config.fields)
        if (f.required && !v.form[f.key]) v.form[f.key] = f.type === 'number' ? '12' : 'DEMO';
      if (v.kind === 'water-quality') v.form[v.config.fields.find((f) => f.type === 'number').key] = '2';
    } else {
      Object.assign(v.form, { name: 'DEMO', code: 'AX1', length: '3', width: '4' });
      if (v.pickSite) {
        v.sites = [{ id: 3, name: 'SITE', code: 'SITE' }];
        v.pickSite({ detail: { value: 0 } });
      }
    }
    const n = await q.getOfflineCount();
    await submit(v, true);
    assert.equal(await q.getOfflineCount(), n + 1, trial.path + ' ' + notifications.at(-1));
    p.close();
  }
  assert.equal((await list(work.TRIAL_SCOPE)).length, 0);
  assert.equal((await list()).filter((row) => row.state === 'editing').length, 0);
  assert.equal((await list()).filter((row) => row.state === 'attachment').length, 6);
  assert.equal(posts.length + uploads.length, 0);
  const before = await q.getOfflineRecords();
  assert.equal(new Set(before.map((x) => x.localId)).size, 28);
  login(2);
  assert.equal(await q.getOfflineCount(), 0);
  assert.equal((await list()).length, 0);
  login(1, 101);
  assert.equal(await q.getOfflineCount(), 0);
  assert.equal((await list()).length, 0);
  login();
  offline.up = true;
  const result = await q.syncOfflineRecords();
  assert.equal(result.success, 28, JSON.stringify(result.errors));
  assert.equal(await q.getOfflineCount(), 0);
  assert.equal(new Set(posts.map((item) => item.moduleType)).size, 15);
  assert.deepEqual(new Set(posts.map((item) => item.clientRecordId)), new Set(before.map((r) => r.localId)));
  assert.equal(uploads.length, 22);
  console.log(
    'PASS 28 explicit imports, account and institution isolation, 15 API types, supplemental images stay local.'
  );
}

async function migrateDrafts() {
  login(45);
  offline.up = false;
  const owner = accountScope();
  const key = 'field_draft_v1:' + owner + ':environment:meteorology:new';
  const clientRecordId = 'legacy-weather-0123456789';
  db.set(
    key,
    JSON.stringify({
      key,
      route: weather,
      title: '旧气象',
      clientRecordId,
      data: { stationName: 'PRIOR', recordDate: '2026-12-17' },
      savedAt: Date.now()
    })
  );
  const old = await page(weather + '&resume=1');
  assert.equal(old.vm.form.stationName, 'PRIOR');
  offline.failSave = true;
  await old.vm.saveDraft();
  assert(db.has(key));
  assert.equal((await list()).length, 0);
  offline.failSave = false;
  await old.vm.saveDraft();
  assert(!db.has(key));
  const record = (await list())[0];
  assert.equal(record.clientRecordId, clientRecordId);
  old.close();
  const second = await page(routeFor(record));
  assert.equal(second.vm.form.stationName, 'PRIOR');
  second.close();
  const plantKey = 'plant_draft_v1:' + owner + ':1:new';
  db.set(
    plantKey,
    JSON.stringify({
      key: plantKey,
      type: 1,
      editId: null,
      form: { monitorDate: '2026-12-17' },
      quadrat: null,
      species: [{ plantNameCn: 'OLD' }],
      updatedAt: Date.now(),
      clientRecordId: 'legacy-plant-0123456789'
    })
  );
  const plant = await page('/pages/plant/record?type=1&draft=1');
  assert.equal(plant.vm.speciesList[0].plantNameCn, 'OLD');
  await plant.vm.saveDraft();
  assert(!db.has(plantKey));
  assert.equal((await list()).length, 2);
  assert((await list()).some((row) => row.clientRecordId === 'legacy-plant-0123456789'));
  plant.close();
  console.log('PASS migration of older weather and plant drafts, including a failed first write.');
}

async function failures() {
  login(40);
  const path = photo(),
    start = offline.saves;
  const payload = await q.persistentPayload({
    attachmentUrls: [path, path],
    remark: 'file:///tmp/text',
    attachment: '/storage/equipment',
    species: [{ recordingUrl: photo(), remarkMedia: photo() }]
  });
  assert.equal(offline.saves, start + 3);
  assert.equal(payload.attachmentUrls[0], payload.attachmentUrls[1]);
  const uploadPaths = [];
  await q.uploadLocalFilesInPayload(payload, async (file) => {
    uploadPaths.push(file);
    return 'https://files.invalid/test';
  });
  assert.equal(uploadPaths.length, 4);
  assert.equal(payload.remark, 'file:///tmp/text');
  assert.equal(payload.attachment, '/storage/equipment');
  assert(uploadPaths.every((file) => files.has(file)));
  console.log('PASS only media controls can save or upload files, including nested arrays and audio.');
  offline.up = false;
  const owner = accountScope();
  let p = await page(weather);
  const saves = offline.saves;
  p.vm.form.stationName = 'BEFORE';
  p.vm.work.note.photo = photo();
  await until(() => p.vm.work.status.includes('已存到手机'));
  const row = (await list())[0];
  const stored = () => work.readWork(owner, row.id);
  assert.equal((await stored()).model.stationName, 'BEFORE');
  for (let i = 0; i < 60; i++) p.vm.form.stationName = 'AFTER-' + i;
  p.h.hide.forEach((fn) => fn());
  await until(async () => (await stored()).model.stationName === 'AFTER-59');
  assert.equal(offline.saves, saves + 1, 'temporary media was moved twice');
  const before = await stored();
  offline.failSave = true;
  p.vm.form.stationName = 'LATEST';
  await p.vm.saveDraft();
  assert(p.vm.work.failed);
  assert.deepEqual(await stored(), before);
  offline.failSave = false;
  await p.vm.saveDraft();
  assert(!p.vm.work.failed);
  p.close();
  p = await page(routeFor(row));
  assert.equal(p.vm.form.stationName, 'LATEST');
  assert(files.has(p.vm.work.note.photo));
  const stale = await page(routeFor(row));
  p.vm.form.stationName = 'LATEST-2';
  await p.vm.saveDraft();
  stale.vm.form.stationName = 'STALE';
  await stale.vm.saveDraft();
  assert(stale.vm.work.failed);
  stale.close();
  p.close();
  await pause(20);
  assert.equal((await stored()).model.stationName, 'LATEST-2');
  console.log(
    'PASS autosave, latest edit on hide, quota failure, retry, stale draft protection and photo reuse.'
  );

  for (const trial of [false, true]) {
    if (trial) logout();
    else login(42);
    for (const name of ['site', 'quadrat']) {
      const route = '/pages/plant/' + name + '?newForm=1';
      const pane = await page(route + (trial ? '&trial=1' : '')),
        v = pane.vm;
      v.form.name = 'LAB-A';
      v.form.code = 'AX01';
      v.work.note.photo = photo();
      await v.closeModal();
      assert(!v.showModal);
      await v.openModal();
      assert.equal(v.form.name, '');
      assert.equal(v.form.code, '');
      assert.equal(v.work.note.photo, undefined);
      v.form.name = 'LAB-B';
      v.form.code = 'BX02';
      await v.closeModal();
      const both = (await list(trial ? work.TRIAL_SCOPE : accountScope())).filter((item) =>
        item.path.startsWith(route.split('?')[0])
      );
      assert.equal(both.length, 2);
      assert.equal(new Set(both.map((r) => r.clientRecordId)).size, 2);
      assert.deepEqual(both.map((r) => r.hint).sort(), ['LAB-A', 'LAB-B']);
      assert.equal(both.filter((r) => r.hasPhoto).length, 1);
      pane.close();
    }
  }
  console.log(
    'PASS independent A/B sites and quadrats after cancelling and creating again, guest and signed in.'
  );

  login(43);
  const original = accountScope();
  const baseline = posts.length;
  const sample = (title) => ({
    module: 'environment',
    apiType: 'meteorology',
    title,
    subtitle: title,
    payload: { stationName: title, recordDate: '2026-12-17 00:00:00' }
  });
  const manual = await q.addOfflineRecord(sample('MANUAL'));
  const rowA = await q.addOfflineRecord(sample('OPT-IN'));
  const find = async (row) => (await q.getOfflineRecords()).find((r) => r.localId === row.localId);
  const active = () => true;
  await q.scheduleOnce(rowA, true);
  await assert.rejects(q.scheduleOnce(rowA, true));
  await assert.rejects(q.removeOfflineRecord(rowA.localId));
  await assert.rejects(q.updateOfflineRecord(rowA.localId, sample('NEW')));
  await q.scheduleOnce(await find(rowA), false);
  offline.up = true;
  await q.syncDeferred(original, active);
  assert.equal(posts.length, baseline);
  await q.scheduleOnce(await find(rowA), true);
  login(44);
  await assert.rejects(q.syncDeferred(original, active));
  login(43);
  await q.syncDeferred(original, () => false);
  assert.equal(posts.length, baseline);
  referenceError = true;
  await assert.rejects(q.syncDeferred(original, active));
  assert((await find(rowA)).syncOnReconnect);
  referenceError = false;
  await Promise.all([q.syncDeferred(original, active), q.syncDeferred(original, active)]);
  assert.equal(posts.length, baseline + 1);
  assert.equal(posts.at(-1).clientRecordId, rowA.localId);
  assert(await find(manual));
  await q.removeOfflineRecord(manual.localId);

  const lost = await q.addOfflineRecord(sample('LOST'));
  await q.scheduleOnce(lost, true);
  offline.error = 'lost';
  assert.equal((await q.syncDeferred(original, active)).failed, 1);
  assert.equal(posts.length, baseline + 2);
  const held = await find(lost);
  assert(held.awaitingReceipt && !held.syncOnReconnect);
  await assert.rejects(q.scheduleOnce(held, true));
  await assert.rejects(q.removeOfflineRecord(lost.localId));
  await q.syncDeferred(original, active);
  assert.equal((await q.syncOfflineRecords()).total, 0);
  assert.equal(posts.length, baseline + 2);
  offline.error = 'invalid';
  assert.equal((await q.syncOfflineRecords([lost.localId])).failed, 1);
  assert((await find(lost)).awaitingReceipt);
  offline.error = '';
  assert.equal((await q.syncOfflineRecords([lost.localId])).success, 1);
  assert.deepEqual(posts.at(-1), posts.at(-3));
  assert.equal(await q.getOfflineCount(), 0);
  console.log(
    'PASS one-shot approval, cancellation, offline API, user changes, concurrent wakes, uncertain receipt and stable replay ID.'
  );

  const pic = await q.addOfflineRecord({
    ...sample('PHOTO'),
    module: 'animal',
    apiType: 'bird',
    payload: { attachmentUrls: photo(), observer: 'lab' }
  });
  await assert.rejects(q.addOfflineRecord(sample('DUPLICATE'), accountScope(), pic.localId));
  assert.equal((await find(pic)).payload.observer, 'lab');
  const oldPhoto = pic.payload.attachmentUrls;
  offline.error = 'photo';
  const n = posts.length;
  assert.equal((await q.syncOfflineRecords([pic.localId])).failed, 1);
  assert.equal((await find(pic)).payload.attachmentUrls, oldPhoto);
  assert.equal(posts.length, n);
  offline.error = '';
  assert.equal((await q.syncOfflineRecords([pic.localId])).success, 1);
  assert.equal(posts.at(-1).clientRecordId, pic.localId);
  assert.equal(uploads.at(-1), oldPhoto);
  console.log('PASS a failed photo upload retains its source and does not send a partial record.');

  const loc = load('@/utils/field-location');
  const valid = { longitude: 8, latitude: 7, accuracy: 5 };
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 99 }, 100, 101));
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 101 }, 100, 15102));
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 105 }, 100, 101));
  assert.throws(() => loc.validFieldFix({ ...valid, latitude: 91 }, 100, 101));
  assert.equal(loc.validFieldFix({ ...valid, timestamp: 100 }, 100, 15100).latitude, 7);
  const gps = loc.useFieldLocation();
  let received = 0;
  offline.approve = false;
  gps.locate(() => received++);
  await fix.success(valid);
  assert.equal(received, 0);
  gps.locate(() => received++);
  const late = fix;
  gps.cancel();
  await late.success({ ...valid, timestamp: Date.now() });
  assert.equal(received, 0);
  gps.locate(() => received++);
  await fix.success({ ...valid, timestamp: Date.now() });
  assert.equal(received, 1);
  offline.approve = true;
  console.log(
    'PASS location timestamp boundaries, missing proof of freshness, cancellation and late callbacks.'
  );
}

(async () => {
  await catalogRoundtrip();
  await migrateDrafts();
  await failures();
  sqlite?.close();
})().catch((err) => {
  console.error(err);
  process.exitCode = 1;
});
