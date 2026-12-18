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
    onShow: () => {},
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
      async receipt(data) {
        assert.deepEqual(data, posts.find(r => r.clientRecordId === data.clientRecordId));
        if (offline.error === 'changeOwner') login(45);
        if (offline.error === 'conflict') throw Error('conflict');
        if (offline.error === 'invalid') return null;
        return offline.error === 'missing' ? 0 : 1234;
      },
      async create(data) {
        posts.push(structuredClone(data));
        if (offline.error === 'lost') throw Error('no receipt');
        if (offline.error === 'reject') {
          throw Object.assign(new stubs['@/utils/request'].RequestBusinessError('validation'), { code: 400 });
        }
        if (offline.error === 'invalid') return null;
        return posts.length + 100;
      }
    }
  },
  '@/api/infra/file': {
    fileApi: {
      async uploadFile(file, kind) {
        if (kind) assert.equal(kind, offline.expectedKind);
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
  let invalidCases = 0;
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
        v.formData.base[f.key] = f.source ? 2 : f.type === 'date' ? '2026-12-17' : f.type === 'number' ? '2026' : 'DEMO';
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
    const invalidNumber = async (row, key, value, message) => {
      const saved = row[key], previous = notifications.length;
      row[key] = value;
      await submit(v, true);
      assert.equal(await q.getOfflineCount(), n, trial.path);
      assert(v.work.ready && !v.work.review, 'keep the editable draft before handoff');
      assert.equal(row[key], value);
      assert(notifications.length > previous);
      assert.match(notifications.at(-1), message);
      invalidCases++;
      row[key] = saved;
    };
    if (v.animalClass === 'nest' && v.method === 'observation') {
      await invalidNumber(v.formData.base, 'monitorYear', 'DEMO', /监测年度/);
      await invalidNumber(v.formData.base, 'monitorYear', '2026.5', /四位年份/);
    } else if (v.animalClass === 'bird' && v.method === 'camera') {
      await invalidNumber(v.formData.subTables[0], 'count', '1.5', /整数/);
    } else if (v.kind === 'water-quality') {
      const metric = v.config.fields.find((f) => f.type === 'number').key;
      await invalidNumber(v.form, metric, '.', /有效数字/);
      await invalidNumber(v.form, metric, '   ', /有效数字/);
    } else if (v.speciesList && v.monitorType === 1) {
      await invalidNumber(v.speciesList[0], 'count', '1.5', /整数/);
      await invalidNumber(v.speciesList[0], 'height', '3abc', /有效数字/);
    } else if (trial.path.includes('/plant/quadrat')) {
      await invalidNumber(v.form, 'length', '3abc', /样方长度/);
    } else if (trial.path.includes('/plant/site')) {
      await invalidNumber(v.form, 'altitude', '1e600', /海拔/);
    }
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
  assert.equal(invalidCases, 9);
  const nestRecord = posts.find((post) => post.moduleType === 'ANIMAL_NEST_RECORD');
  assert.equal(nestRecord.payload.monitorYear, 2026);
  const { fieldNumber } = load('@/utils/field-number');
  const { offlineFields, setOfflineField } = load('@/utils/offline-fields');
  const year = offlineFields(nestRecord.payload).find((field) => field.path.at(-1) === 'monitorYear');
  const copy = structuredClone(nestRecord.payload);
  assert.throws(() => setOfflineField(copy, year, '2026.5'), /四位年份/);
  assert.equal(copy.monitorYear, 2026);
  setOfflineField(copy, year, '2024');
  assert.equal(copy.monitorYear, 2024);
  assert.equal(fieldNumber('0', 'count', '数量'), 0);
  assert.equal(fieldNumber('-2.5', 'temperature', '温度'), -2.5);
  assert.equal(fieldNumber('.05', 'dbh', '胸径'), 0.05);
  console.log('PASS invalid measurements stay editable, no partial numbers or null years, valid numbers retained.');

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
  // Native camera paths include a per-launch numeric suffix on Android.
  assert(q.isLocalFile('http://tmp/record.jpg'));
  assert(!q.isLocalFile('http://tmp.example.com/record.jpg'));
  const tmp = '_doc/uniapp_temp_1797445834147/camera/1797445846856.jpg';
  const plain = '_doc/uniapp_temp/album/test.jpg';
  const saved = '_doc/uniapp_save/already.jpg';
  const outside = '_doc/uniapp_temp_archive/do-not-move.jpg';
  files.add(tmp);
  files.add(plain);
  const beforeCopies = offline.saves;
  const checked = await q.persistentPayload({
    note: { photo: tmp },
    attachmentUrls: [tmp, saved, plain, outside],
    remark: tmp
  });
  assert.equal(offline.saves, beforeCopies + 2, 'both native temp directory formats must be persisted exactly once');
  assert.equal(checked.note.photo, checked.attachmentUrls[0]);
  assert.notEqual(checked.note.photo, tmp);
  assert.notEqual(checked.attachmentUrls[2], plain);
  assert.equal(checked.attachmentUrls[1], saved);
  assert.equal(checked.attachmentUrls[3], outside);
  assert.equal(checked.remark, tmp);
  assert(files.has(checked.note.photo) && files.has(checked.attachmentUrls[2]));
  console.log('PASS timestamped and plain uni-app media saved once, stable files and text unchanged.');
  offline.up = false;
  const owner = accountScope();
  let p = await page(weather);
  const saves = offline.saves;
  p.vm.form.stationName = 'BEFORE';
  assert([...db].some(([key, payload]) => key.startsWith('field_work_v2:' + owner + ':') &&
    JSON.parse(payload).model.stationName === 'BEFORE'), 'input must reach durable native storage before a debounce timer');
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
  const silent = await page(routeFor(row));
  const setStorage = uni.setStorageSync;
  try {
    uni.setStorageSync = () => {};
    silent.vm.form.stationName = 'EDIT-SILENT';
    await until(() => silent.vm.work.failed);
    assert.equal((await stored()).model.stationName, 'LATEST-2');
  } finally {
    uni.setStorageSync = setStorage;
  }
  await silent.vm.saveDraft();
  assert.equal((await stored()).model.stationName, 'EDIT-SILENT');
  assert(!silent.vm.work.failed);
  silent.close();
  console.log('PASS silent write failure detected, previous revision preserved, manual retry succeeds.');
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
  const rejectOnRetry = () => { throw Error('A matching receipt must not be posted again'); };
  const count = posts.length;
  offline.error = 'invalid';
  assert.equal((await q.syncOfflineRecords([lost.localId])).failed, 1);
  assert.equal(posts.length, count);
  await assert.rejects(q.verifyReceipt(held, rejectOnRetry), /回执无效/);
  offline.error = 'conflict';
  await assert.rejects(q.verifyReceipt(held, rejectOnRetry), /conflict/);
  login(45);
  await assert.rejects(q.verifyReceipt(held), /登录账号|机构/);
  login(43);
  offline.error = 'changeOwner';
  await assert.rejects(q.verifyReceipt(held));
  login(43);
  assert((await find(lost)).awaitingReceipt);
  offline.error = '';
  assert.deepEqual(await q.verifyReceipt(held, rejectOnRetry), { status: 'received', receipt: 1234 });
  assert.equal(posts.length, count);
  assert.equal(await q.getOfflineCount(), 0);
  await assert.rejects(q.verifyReceipt(held));
  const missing = await q.addOfflineRecord(sample('NOT_RECEIVED'));
  offline.error = 'lost';
  await q.syncOfflineRecords([missing.localId]);
  const unresolved = await find(missing);
  offline.error = 'missing';
  assert.equal((await q.verifyReceipt(unresolved, async () => false)).status, 'missing');
  assert.equal(posts.length, count + 1);
  assert((await find(missing)).awaitingReceipt);
  assert.equal((await q.verifyReceipt(unresolved, async () => true)).status, 'retried');
  assert.deepEqual(posts.at(-1), posts.at(-2));
  assert.equal(await q.getOfflineCount(), 0);
  offline.error = '';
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

  const audioPhoto = await q.addOfflineRecord({
    ...sample('MEDIA'), module: 'animal', apiType: 'bird',
    payload: { attachmentUrls: photo(), recordingUrl: photo(), longitude: 111, latitude: 23,
      fieldLocationProof: '卫星定位 · 约 9 米' }
  });
  const firstUpload = uploads.length;
  offline.error = 'reject';
  assert.equal((await q.syncOfflineRecords([audioPhoto.localId])).failed, 1);
  const checkedOut = await find(audioPhoto);
  assert.equal(checkedOut.awaitingReceipt, false);
  assert.equal(checkedOut.attachmentsUploaded, 2);
  assert.equal(q.localPreview(checkedOut, checkedOut.payload.attachmentUrls), audioPhoto.payload.attachmentUrls);
  assert.equal(q.localPreview(checkedOut, checkedOut.payload.recordingUrl), audioPhoto.payload.recordingUrl);
  assert(!JSON.stringify(posts.at(-1)).includes('_doc/'));
  assert(!JSON.stringify(posts.at(-1)).includes('localPreviews'));
  login(44);
  assert.equal(q.localPreview(checkedOut, checkedOut.payload.attachmentUrls), '');
  login(43);
  await q.updateOfflineRecord(audioPhoto.localId, { ...checkedOut, payload: { ...checkedOut.payload, latitude: 24 } });
  const edited = await find(audioPhoto);
  assert(!edited.payload.fieldLocationProof);
  assert.equal(q.localPreview(edited, edited.payload.attachmentUrls), audioPhoto.payload.attachmentUrls);
  offline.error = '';
  assert.equal((await q.syncOfflineRecords([audioPhoto.localId])).success, 1);
  assert.equal(uploads.length, firstUpload + 2);
  console.log('PASS offline image/audio after business rejection, scoped previews, no repeat upload, no copied proof.');

  const deferred = await q.addOfflineRecord(sample('RESTORE_503'));
  await q.scheduleOnce(deferred, true);
  const reconnect = load('@/utils/reconnect');
  const timeouts = new Map();
  const originalSet = global.setTimeout, originalClear = global.clearTimeout;
  let token = 0;
  global.setTimeout = (cb, ms) => { timeouts.set(++token, { cb, ms }); return token; };
  global.clearTimeout = key => timeouts.delete(key);
  const tick = async (ms) => {
    const entry = [...timeouts].find(([, t]) => t.ms === ms);
    assert(entry, 'expected pending timer for ' + ms + 'ms');
    timeouts.delete(entry[0]);
    entry[1].cb();
    await new Promise(resolve => setImmediate(resolve));
  };
  try {
    referenceError = true;
    reconnect.setForeground(true);
    await tick(500);
    assert(reconnect.reconnectStatus.value.includes('1/5'));
    reconnect.setForeground(false);
    assert.equal(timeouts.size, 0);
    reconnect.setForeground(true);
    await tick(500);
    await tick(2000);
    await tick(5000);
    await tick(10000);
    await tick(20000);
    await tick(30000);
    assert.equal(timeouts.size, 0);
    assert((await find(deferred)).syncOnReconnect);
    assert(reconnect.reconnectStatus.value.includes('暂停'));
    reconnect.wake();
    await tick(500);
    referenceError = false;
    await tick(2000);
    assert.equal(await find(deferred), undefined);
    assert.equal(posts.filter(row => row.clientRecordId === deferred.localId).length, 1);
    assert.equal(timeouts.size, 0);
  } finally {
    reconnect.setForeground(false);
    global.setTimeout = originalSet;
    global.clearTimeout = originalClear;
  }
  console.log('PASS bounded reachability checks, pause in background, recovery without a second create.');

  const loc = load('@/utils/field-location');
  const valid = { longitude: 8, latitude: 7, accuracy: 5 };
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 99 }, 100, 101));
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 101 }, 100, 15102));
  assert.throws(() => loc.validFieldFix({ ...valid, timestamp: 105 }, 100, 101));
  assert.throws(() => loc.validFieldFix({ ...valid, latitude: 91 }, 100, 101));
  assert.equal(loc.validFieldFix({ ...valid, timestamp: 100 }, 100, 15100).latitude, 7);
  const candidate = loc.candidateDetails({ ...valid, source: '网络定位' }, { longitude: 8, latitude: 6.99 });
  for (const term of ['经度 8.000000', '纬度 7.000000', '网络定位', '历史位置', '1112 米', 'WGS84']) {
    assert(candidate.includes(term), term);
  }
  const unknown = { ...valid, source: '系统定位', confirmed: true };
  assert(loc.positionNote(valid, unknown).includes('时间未知'));
  const present = loc.reviewPosition(valid, 'bird', { point: unknown });
  assert(present.fieldLocationProof.includes('人工核对'));
  assert(!loc.reviewPosition(valid, 'bird', { supplement: unknown }).fieldLocationProof);
  assert(!loc.reviewPosition({ ...present, longitude: 9 }, 'bird', { point: unknown }).fieldLocationProof);
  const trail = loc.reviewPosition({ gpsStartLon: '8.000000', gpsStartLat: '7.000000', gpsEndLon: '9', gpsEndLat: '7' },
    'amphibian', { start: unknown, end: { ...unknown, longitude: 9 } });
  assert(trail.fieldLocationProof.includes('起点') && trail.fieldLocationProof.includes('终点'));
  assert.equal(loc.reviewPosition({ longitude: 9, latitude: 7 }, 'plant', { point: unknown }).fieldLocationProof, undefined);
  console.log('PASS position candidate, distance, source, prior coordinates and independent start/end verification.');
  const gps = loc.useFieldLocation();
  let received = 0;
  offline.approve = false;
  gps.locate(() => received++);
  await fix.success(valid);
  assert.equal(received, 0);
  gps.locate(() => received++);
  await fix.success({ ...valid, timestamp: Date.now(), clockUncertain: true });
  assert.equal(received, 0, 'conflicting device clocks require a decision');
  assert(loc.candidateDetails({ ...valid, timestamp: Date.now(), clockUncertain: true }).includes('设备计时异常'));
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

async function audioTests() {
  logout();
  const handlers = {};
  const device = {
    onStop: f => handlers.stop = f,
    onStart: f => handlers.start = f,
    onError: f => handlers.error = f,
    start() { handlers.start(); },
    stop() { handlers.stop({ tempFilePath: photo() }); }
  };
  uni.getRecorderManager = () => device;
  const route = paths.find(x => x.includes('method=acoustic'));
  assert(route);
  const p = await page(route + '&trial=1');
  const row = p.vm.formData.subTables[0];
  const press = () => p.vm.toggleRecordSub(row, 'recordingUrl');
  press();
  assert.equal(p.vm.recordLabel(row), '停止');
  assert(!JSON.stringify(p.vm.formData).includes('_recording_'));
  p.vm.removeSubRow(0);
  assert.equal(p.vm.formData.subTables[0], row);
  await p.vm.handleSubmit();
  assert(p.vm.work.ready);
  handlers.error();
  assert.equal(p.vm.recordLabel(row), '录音');
  assert(!row.recordingUrl);
  press();
  assert(p.h.back.some(fn => fn()));
  await until(() => row.recordingUrl?.startsWith('_doc/saved-'));
  const first = row.recordingUrl;
  press();
  handlers.error();
  assert.equal(row.recordingUrl, first, 'an unsuccessful replacement retains the first file');
  press();
  for (const hide of p.h.hide) hide();
  await until(() => row.recordingUrl !== first && row.recordingUrl?.startsWith('_doc/saved-'));
  const last = row.recordingUrl;
  const saved = (await list('trial-v1')).find(item => item.path.includes('method=acoustic'));
  p.close();
  const restored = await page(routeFor(saved, true));
  assert.equal(restored.vm.formData.subTables[0].recordingUrl, last);
  assert.equal(restored.vm.recordLabel(restored.vm.formData.subTables[0]), '录音');
  restored.close();
  const normalized = load('@/utils/animal-payload').normalizeAnimalPayload('bird', {
    voiceprintRecords: [{ _recording_recordingUrl: true, recordingUrl: 'qa.mp3' }]
  });
  assert.deepEqual(normalized.voiceprintRecords[0], { recordingUrl: 'qa.mp3' });
  login(55);
  const formal = await page(route);
  const detail = formal.vm.formData.subTables[0];
  formal.vm.setSubInput(detail, 'animalId', '1');
  assert(!formal.vm.linkedSpecies(detail));
  formal.vm.setSubInput(detail, 'animalId', '12345');
  assert(!formal.vm.linkedSpecies(detail));
  formal.vm.speciesTarget = detail;
  formal.vm.selectSpecies({ id: 22, chineseName: '模拟鸟类', speciesNameLatin: 'Test' });
  assert.equal(detail.animalId, '22');
  assert(formal.vm.linkedSpecies(detail), 'a selected catalogue entry still locks identity fields');
  formal.close();
  console.log('PASS manual identification, linked catalogue fields, no legacy recording flags.');
  console.log('PASS recording error, retry, back, home, no transient flags in payload and audio restore.');
}

async function referenceTests() {
  login(701, 8);
  offline.up = true;
  const owner = accountScope();
  const ref = load('@/utils/offline-reference');
  let mode = 'normal';
  const response = list => ({ total: list.length, list });
  stubs['@/utils/request'].request = {
    async get(path, args) {
      if (mode === 'switch') login(701, 9);
      if (path.endsWith('monitor-site/page')) {
        if (mode === 'partial') return { total: 2, list: args.pageNo === 1 ? [{ id: 3 }] : [] };
        if (mode === 'duplicate') return response([{ id: 2 }, { id: '2' }]);
        return response([{ id: 1, name: 'A' }, { id: 2, name: 'B' }]);
      }
      if (path.endsWith('list-by-site')) return [{ id: 100 + args.siteId,
        siteId: mode === 'mismatch' ? 9 : args.siteId, name: mode }];
      if (path.endsWith('animals/page')) return response([{ animalId: 19, chineseName: '鸟' }]);
      if (path.endsWith('plants/page')) return response([{ plantId: 29, chineseName: '树' }]);
      if (path.endsWith('list-all-simple') || path.endsWith('station/list')) return [];
      throw new Error('Unexpected request ' + path);
    }
  };
  assert.equal((await ref.siteReferences()).data.length, 2);
  assert.equal((await ref.quadratReferences(2)).data[0].siteId, 2);
  assert.equal(ref.referenceReadiness().saved, 0, 'a subset is not the complete catalogue');
  offline.up = false;
  assert((await ref.siteReferences()).savedAt > 0);
  assert((await ref.quadratReferences(2)).savedAt > 0);
  await assert.rejects(ref.quadratReferences(1), /尚无/);
  offline.up = true;
  const full = await ref.referenceForSurvey('plots');
  assert.equal(full.data.quadrats.length, 2);
  assert.equal(full.savedAt, 0);
  const before = ref.readReference('plots');
  for (mode of ['partial', 'duplicate', 'mismatch']) {
    await assert.rejects(ref.downloadReference('plots', owner), /资料|样地|样方/);
    assert.deepEqual(await ref.referenceForSurvey('plots'), before);
  }
  assert.equal((await ref.quadratReferences(2)).data[0].siteId, 2, 'never present a quadrat from another site');
  mode = 'single';
  await pause(4);
  await ref.quadratReferences(2);
  assert.deepEqual(ref.readReference('plots'), before, 'keep all sites');
  offline.up = false;
  assert.equal((await ref.quadratReferences(2)).data[0].name, 'single');
  assert.equal((await ref.quadratReferences(1)).data[0].name, 'normal');
  offline.up = true;
  offline.failSave = true;
  assert.equal((await ref.referenceForSurvey('animal')).data.length, 1);
  assert.equal(ref.readReference('animal'), null);
  await assert.rejects(ref.downloadReference('animal', owner), /空间不足/);
  offline.failSave = false;
  for (const { key } of ref.referenceGroups) await ref.downloadReference(key, owner);
  assert.deepEqual(ref.referenceReadiness().missing, []);
  assert.equal(ref.referenceReadiness().saved, 5);
  assert.deepEqual(ref.referenceReadiness().empty, ['鸟巢档案', '巡护监测站']);
  assert.equal(ref.referenceCount(before.data), '样地 2 个，样方 2 个');
  mode = 'switch';
  await assert.rejects(ref.referenceForSurvey('plots'), /变更/);
  assert.equal(ref.readReference('plots', owner), null);
  assert.equal(ref.referenceReadiness().saved, 0);
  offline.up = false;
  await assert.rejects(ref.siteReferences(), /尚无/);
  login(701, 8);
  assert.equal((await ref.searchSurveySpecies('animal', '鸟', 1)).list[0].id, 19);
  console.log('PASS complete vs partial references, interrupted pages, wrong site, quota, tenant switch and offline fallback.');
}

async function speciesProposals() {
  const { emptyForm, speciesRequest } = load('@/utils/species-proposal');
  const source = {
    speciesId: 101, baseVersion: 'v1', genusId: 5, taxonomy: '啄木鸟科 › 啄木鸟属',
    chineseName: '白背啄木鸟', speciesNameLatin: 'Dendrocopos leucotos', protectionLevel: 0,
    appearanceImageUrl: '/original.jpg', displayed: true, creator: 991
  };
  const edit = emptyForm(source);
  assert.throws(() => speciesRequest('animal', edit, source), /修改资料或添加图片/);
  edit.addedPhotos = [{ part: 'leafImageUrl', imageUrl: photo() }];
  assert.throws(() => speciesRequest('animal', edit, source), /部位/);
  edit.addedPhotos[0].part = 'appearanceImageUrl';
  const request = speciesRequest('animal', edit, source);
  assert.equal(request.payload.protectionLevel, '0');
  assert.equal(request.payload.baseVersion, 'v1');
  assert.equal(request.payload.speciesId, source.speciesId);
  for (const field of ['creator', 'displayed', 'appearanceImageUrl', 'original'])
    assert(!Object.hasOwn(request.payload, field), field);
  edit.addedPhotos.push({ ...edit.addedPhotos[0] });
  assert.throws(() => speciesRequest('animal', edit, source), /重复图片/);
  edit.addedPhotos = Array.from({ length: 5 }, () => ({ part: 'appearanceImageUrl', imageUrl: photo() }));
  assert.throws(() => speciesRequest('animal', edit, source), /同一部位/);
  const plant = emptyForm();
  Object.assign(plant.values, { chineseName: ' 芦苇 ', speciesNameLatin: 'Phragmites australis' });
  assert.throws(() => speciesRequest('plant', plant), /所属分类/);
  plant.suggestedGenus = ' 芦苇属 ';
  plant.addedPhotos = [{ part: 'leafImageUrl', imageUrl: photo() }];
  const create = speciesRequest('plant', plant);
  assert.equal(create.payload.chineseName, '芦苇');
  assert.equal(create.payload.suggestedGenus, '芦苇属');
  assert(!Object.hasOwn(create.payload, 'speciesId'));
  assert(!Object.hasOwn(create.payload, 'genusId'));
  plant.genus = { id: 7, name: '芦苇属', path: '禾本科 › 芦苇属' };
  assert(!Object.hasOwn(speciesRequest('plant', plant).payload, 'suggestedGenus'));
  console.log('PASS catalog photo-only edits, allowed fields, photo limits and provisional genus.');

  login(716, 41);
  offline.error = '';
  for (const [input, expected] of [[request, 'SPECIES_ANIMAL_UPDATE'], [create, 'SPECIES_PLANT_CREATE']]) {
    offline.expectedKind = input.module;
    offline.up = false;
    const before = posts.length;
    const record = await q.addOfflineRecord(input);
    assert.equal(record.attachmentsTotal, 1);
    assert.equal(posts.length, before);
    offline.up = true;
    const uploadCount = uploads.length;
    assert.equal((await q.syncOfflineRecords([record.localId])).success, 1);
    assert.equal(uploads.length, uploadCount + 1);
    assert.equal(posts.length, before + 1);
    assert.equal(posts.at(-1).moduleType, expected);
    assert.equal(posts.at(-1).payload.addedPhotos[0].part, input.payload.addedPhotos[0].part);
    assert.match(posts.at(-1).payload.addedPhotos[0].imageUrl, /^https:/);
    assert(!(await q.getOfflineRecords()).some((row) => row.localId === record.localId));
  }
  console.log('PASS catalog offline queues upload only new pictures and sync one review per request.');
}

(async () => {
  await catalogRoundtrip();
  await migrateDrafts();
  await failures();
  await referenceTests();
  await audioTests();
  await speciesProposals();
  sqlite?.close();
})().catch((err) => {
  console.error(err);
  process.exitCode = 1;
});
