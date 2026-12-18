import { surveyPositions } from './survey-location';
import { mediaKind } from './field-media';
import { fileApi } from '@/api/infra/file';
import { appSubmissionApi, type SubmissionModuleType, type SubmissionRequest } from '@/api/app/submission';
import { normalizeAnimalPayload } from '@/utils/animal-payload';

import { accountScope, assertAccountScope, requireAccountScope } from '@/utils/account-scope';
import { RequestBusinessError } from '@/utils/request';

export interface SubmissionInput {
  module: 'animal' | 'plant' | 'environment';
  apiType: string;
  title: string;
  subtitle: string;
  payload: any;
}

export interface OfflineRecord extends SubmissionInput {
  localId: string;
  owner: string;
  createdAt: number;
  status: 'pending' | 'failed';
  error?: string;
  lastAttempt?: number;
  awaitingReceipt?: boolean;
  syncOnReconnect?: boolean;
  revision?: number;
  localPreviews?: Array<{ local: string; remote: string }>;
  attachmentsTotal: number;
  attachmentsUploaded: number;
}

const STORAGE_KEY = 'offline_records';
const DB_NAME = 'bio_offline';
const DB_PATH = '_doc/bio_offline.db';

// ==================== 底层存储：App SQLite ====================
// #ifdef APP-PLUS
function sqlOpen(): Promise<void> {
  return new Promise((resolve, reject) => {
    if ((plus as any).sqlite.isOpenDatabase({ name: DB_NAME, path: DB_PATH })) {
      resolve();
      return;
    }
    (plus as any).sqlite.openDatabase({
      name: DB_NAME,
      path: DB_PATH,
      success: () => resolve(),
      fail: (e: any) => reject(e)
    });
  });
}

function sqlExec(sql: string): Promise<void> {
  return new Promise((resolve, reject) => {
    (plus as any).sqlite.executeSql({
      name: DB_NAME,
      sql,
      success: () => resolve(),
      fail: (e: any) => reject(e)
    });
  });
}

function sqlSelect(sql: string): Promise<any[]> {
  return new Promise((resolve, reject) => {
    (plus as any).sqlite.selectSql({
      name: DB_NAME,
      sql,
      success: (data: any[]) => resolve(data || []),
      fail: (e: any) => reject(e)
    });
  });
}

function sqlEscape(v: any): string {
  if (v === null || v === undefined) return 'NULL';
  return `'${String(v).replace(/'/g, "''")}'`;
}

let databaseReady: Promise<void> | undefined;
function ensureTable() {
  databaseReady ??= (async () => {
    await sqlOpen();
    await sqlExec(`CREATE TABLE IF NOT EXISTS offline_records_v2 (
      owner TEXT NOT NULL, localId TEXT NOT NULL, record TEXT NOT NULL,
      PRIMARY KEY (owner, localId)
    )`);
  })().catch(error => {
    databaseReady = undefined;
    throw error;
  });
  return databaseReady;
}
// #endif

// ==================== 底层存储：H5 / 小程序 Storage ====================
// #ifndef APP-PLUS
function readStorage(): OfflineRecord[] {
  try {
    const raw = uni.getStorageSync(STORAGE_KEY);
    const records = raw ? JSON.parse(raw) : [];
    if (!Array.isArray(records)) throw new Error('Invalid offline records');
    return records;
  } catch (e) {
    // 不能将读取失败当成空队列，否则下一次写入会覆盖原来的暂存数据。
    throw new Error('本地暂存读取失败，原数据未改动，请勿清理浏览器数据。');
  }
}

function writeStorage(list: OfflineRecord[]): void {
  uni.setStorageSync(STORAGE_KEY, JSON.stringify(list));
}
// #endif

// ==================== 统一对外 API ====================

export function newSubmissionId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID();
  const random = () => Math.random().toString(36).slice(2).padEnd(10, '0');
  return `L${Date.now().toString(36)}-${random()}-${random()}-${random()}`;
}

/** 保存完整快照；H5 blob 地址本身不是照片，刷新后会失效。 */
export async function persistentPayload<T>(payload: T, files = new Map<string, string>()): Promise<T> {
  const copy = JSON.parse(JSON.stringify(payload));
  const walk = async (value: any, field = ''): Promise<any> => {
    if (value && typeof value === 'object') {
      // A repeated path in an attachment list must reuse the first saved copy.
      for (const key of Object.keys(value)) {
        value[key] = await walk(value[key], Array.isArray(value) ? field : key);
      }
      return value;
    }
    if (!mediaKind(field)) return value;
    if (typeof value === 'string' && files.has(value)) return files.get(value);
    // #ifdef H5
    if (typeof value === 'string' && value.startsWith('blob:')) {
      try {
        const response = await fetch(value);
        if (!response.ok) throw new Error('Cannot read attachment');
        const blob = await response.blob();
        if (blob.size > 8 * 1024 * 1024) throw new Error('附件超过 8 MB，请压缩后重新选择。');
        const image = await new Promise<string>((resolve, reject) => {
          const reader = new FileReader();
          reader.onload = () => resolve(String(reader.result));
          reader.onerror = () => reject(new Error('附件读取失败'));
          reader.readAsDataURL(blob);
        });
        files.set(value, image);
        return image;
      } catch (error: any) {
        throw new Error(`附件无法暂存，请重新选择照片或录音。${error?.message || ''}`);
      }
    }
    // #endif
    // #ifndef H5
    if (isLocalFile(value) && (!String(value).startsWith('_doc/') || temporaryMedia(value))) {
      return new Promise<string>((resolve, reject) => uni.saveFile({
        tempFilePath: value,
        success: result => {
          // saveFile may move the temporary file. Reuse this path on every autosave and queue write.
          if (!result.savedFilePath || temporaryMedia(result.savedFilePath)) return reject(new Error('未取得持久文件路径。'));
          files.set(value, result.savedFilePath);
          files.set(result.savedFilePath, result.savedFilePath);
          void mediaReadable(result.savedFilePath).then(ok => {
            if (ok === false) {
              files.delete(value);
              files.delete(result.savedFilePath);
              return reject(new Error('已保存的附件无法读取，请重新选择。'));
            }
            resolve(result.savedFilePath);
          }, reject);
        },
        fail: () => reject(new Error('附件持久保存失败，请保留表单并重试。'))
      }));
    }
    // #endif
    return value;
  };
  return walk(copy);
}

export function isLocalFile(path: any): boolean {
  return (
    !!path &&
    typeof path === 'string' &&
    (/^https?:\/\/tmp\//.test(path) ||
      path.startsWith('file://') ||
      path.startsWith('wxfile://') ||
      path.startsWith('content://') ||
      /^\/(?:data|storage|var|private|tmp)\//.test(path) ||
      path.startsWith('_downloads/') ||
      path.startsWith('blob:') ||
      path.startsWith('data:') ||
      path.startsWith('_doc/'))
  );
}

export function temporaryMedia(path: string): boolean {
  return /^_doc\/uniapp_temp(?:_\d+)?\//.test(path);
}

export function localMediaPaths(value: unknown, paths = new Set<string>(), field = ''): Set<string> {
  if (typeof value === 'string' && mediaKind(field) && isLocalFile(value)) paths.add(value);
  if (value && typeof value === 'object') {
    for (const [key, item] of Object.entries(value)) {
      localMediaPaths(item, paths, Array.isArray(value) ? field : key);
    }
  }
  return paths;
}

// Only probe app-owned paths. User-entered strings, server URLs and legacy
// documents outside the sandbox never trigger a filesystem read here.
export function mediaReadable(path: string): Promise<boolean | undefined> {
  // #ifdef APP-PLUS
  if (path.startsWith('_doc/') && typeof plus !== 'undefined' && typeof plus.io?.resolveLocalFileSystemURL === 'function') {
    return new Promise(resolve => {
      const timer = setTimeout(() => resolve(undefined), 3500);
      const done = (result?: boolean) => {
        clearTimeout(timer);
        resolve(result);
      };
      try {
        plus.io.resolveLocalFileSystemURL(path, entry => done(!!entry.isFile), () => done(false));
      } catch { done(); }
    });
  }
  // #endif
  // #ifdef APP-HARMONY
  if (/^(?:file:\/\/\/data\/storage\/|\/data\/storage\/)/.test(path) && typeof uni.getFileInfo === 'function') {
    return new Promise(resolve => {
      const timer = setTimeout(() => resolve(undefined), 3500);
      uni.getFileInfo({
        filePath: path,
        success: res => resolve(res.size > 0),
        fail: () => resolve(false),
        complete: () => clearTimeout(timer)
      });
    });
  }
  // #endif
  return Promise.resolve(undefined);
}

export async function unavailableMedia(value: unknown) {
  const paths = Array.from(localMediaPaths(value));
  const valid = await Promise.all(paths.map(mediaReadable));
  return paths.filter((_, i) => valid[i] === false);
}

function attachmentCount(payload: unknown, field = ''): number {
  if (mediaKind(field) && isLocalFile(payload)) return 1;
  if (!payload || typeof payload !== 'object') return 0;
  return Object.entries(payload).reduce((count, [key, value]) =>
    count + attachmentCount(value, Array.isArray(payload) ? field : key), 0);
}

const moduleTypes: Record<SubmissionInput['module'], Record<string, SubmissionModuleType>> = {
  animal: {
    'species-create': 'SPECIES_ANIMAL_CREATE', 'species-update': 'SPECIES_ANIMAL_UPDATE',
    bird: 'ANIMAL_BIRD', mammal: 'ANIMAL_MAMMAL', fish: 'ANIMAL_FISH',
    amphibian: 'ANIMAL_AMPHIBIAN', reptile: 'ANIMAL_REPTILE', nest: 'ANIMAL_NEST',
    'nest-record': 'ANIMAL_NEST_RECORD', 'epidemic-record': 'ANIMAL_EPIDEMIC_RECORD'
  },
  plant: {
    'species-create': 'SPECIES_PLANT_CREATE', 'species-update': 'SPECIES_PLANT_UPDATE',
    'monitor-site': 'PLANT_SITE', quadrat: 'PLANT_QUADRAT', 'monitor-record': 'PLANT_MONITOR'
  },
  environment: {
    meteorology: 'ENV_METEOROLOGY', hydrology: 'ENV_HYDROLOGY',
    'water-quality': 'ENV_WATER_QUALITY', station: 'ENV_STATION'
  }
};

async function storeRecord(record: OfflineRecord): Promise<void> {
  assertAccountScope(record.owner);
  // #ifdef APP-PLUS
  await ensureTable();
  assertAccountScope(record.owner);
  await sqlExec(`INSERT OR REPLACE INTO offline_records_v2 (owner, localId, record)
    VALUES (${sqlEscape(record.owner)}, ${sqlEscape(record.localId)}, ${sqlEscape(JSON.stringify(record))})`);
  // #endif
  // #ifndef APP-PLUS
  const list = readStorage();
  const index = list.findIndex(item => item.owner === record.owner && item.localId === record.localId);
  if (index < 0) list.unshift(record);
  else list[index] = record;
  writeStorage(list);
  // #endif
}

async function scopedRecords(owner: string): Promise<OfflineRecord[]> {
  assertAccountScope(owner);
  // #ifdef APP-PLUS
  await ensureTable();
  assertAccountScope(owner);
  const rows = await sqlSelect(`SELECT record FROM offline_records_v2 WHERE owner = ${sqlEscape(owner)}`);
  assertAccountScope(owner);
  return rows.map(row => JSON.parse(row.record)).sort((a, b) => b.createdAt - a.createdAt);
  // #endif
  // #ifndef APP-PLUS
  return readStorage().filter(item => item.owner === owner);
  // #endif
}

export async function getOfflineRecords(): Promise<OfflineRecord[]> {
  const owner = accountScope();
  return owner ? scopedRecords(owner) : [];
}

export async function hasUnassignedOfflineRecords(): Promise<boolean> {
  const owner = accountScope();
  if (!owner) return false;
  // #ifdef APP-PLUS
  await ensureTable();
  const tables = await sqlSelect("SELECT name FROM sqlite_master WHERE type='table' AND name='offline_records'");
  const rows = tables.length ? await sqlSelect('SELECT 1 AS found FROM offline_records LIMIT 1') : [];
  assertAccountScope(owner);
  return rows.length > 0;
  // #endif
  // #ifndef APP-PLUS
  return readStorage().some(item => !item.owner);
  // #endif
}

export async function getOfflineCount(): Promise<number> {
  return (await getOfflineRecords()).length;
}

const syncing = new Set<string>();
const syncKey = (owner: string, id: string) => owner + '/' + id;

function assertEditable(record: OfflineRecord) {
  if (record.syncOnReconnect) throw new Error('请先取消联网同步，再修改此记录。');
  if (record.awaitingReceipt) throw new Error('请先同步确认此记录的提交结果。');
}

export async function updateOfflineRecord(
  localId: string, changes: Pick<OfflineRecord, 'title' | 'subtitle' | 'payload'>, expectedRevision?: number
): Promise<void> {
  const owner = requireAccountScope();
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('正在处理这条记录，请稍后再修改。');
  syncing.add(key);
  try {
    const payload = await persistentPayload(changes.payload);
    const record = (await scopedRecords(owner)).find(item => item.localId === localId);
    if (!record) throw new Error('该暂存已同步或删除，请刷新列表。');
    assertEditable(record);
    if (expectedRevision !== undefined && expectedRevision !== (record.revision || 0))
      throw new Error('本机记录已变化，请返回同步中心重新打开。');
    // Audit metadata belongs to the recorded coordinates, never to manual edits.
    if (record.payload.fieldLocationProof && JSON.stringify(surveyPositions(record.apiType, payload))
      === JSON.stringify(surveyPositions(record.apiType, record.payload))) {
      payload.fieldLocationProof = record.payload.fieldLocationProof;
    } else delete payload.fieldLocationProof;
    const urls = new Set<string>();
    function collect(value: any, field = '') {
      if (typeof value === 'string' && mediaKind(field)) urls.add(value);
      if (value && typeof value === 'object') {
        for (const [name, child] of Object.entries(value)) collect(child, Array.isArray(value) ? field : name);
      }
    }
    collect(payload);
    const localPreviews = record.localPreviews?.filter(item => urls.has(item.remote));
    const remaining = attachmentCount(payload);
    const uploaded = record.apiType.startsWith('species-') ? (localPreviews?.length || 0)
      : Math.max(0, record.attachmentsUploaded
      - Math.max(0, remaining - attachmentCount(record.payload)));
    await storeRecord({ ...record, localPreviews, title: changes.title, subtitle: changes.subtitle, payload,
      revision: (record.revision || 0) + 1, status: 'pending', error: undefined,
      attachmentsTotal: uploaded + remaining, attachmentsUploaded: uploaded });
  } finally { syncing.delete(key); }
}

async function deleteRecord(owner: string, localId: string): Promise<void> {
  assertAccountScope(owner);
  // #ifdef APP-PLUS
  await ensureTable();
  assertAccountScope(owner);
  await sqlExec(`DELETE FROM offline_records_v2 WHERE owner = ${sqlEscape(owner)} AND localId = ${sqlEscape(localId)}`);
  // #endif
  // #ifndef APP-PLUS
  writeStorage(readStorage().filter(item => item.owner !== owner || item.localId !== localId));
  // #endif
}

export async function removeOfflineRecord(localId: string): Promise<void> {
  const owner = requireAccountScope();
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('正在处理这条记录，请稍后再删除。');
  syncing.add(key);
  try {
    const record = (await scopedRecords(owner)).find(item => item.localId === localId);
    if (!record) return;
    assertEditable(record);
    await deleteRecord(owner, localId);
  } finally { syncing.delete(key); }
}

// There is deliberately no bulk deletion of unsent surveys.
export async function scheduleOnce(row: OfflineRecord, enabled: boolean) {
  const owner = requireAccountScope();
  const key = syncKey(owner, row.localId);
  if (row.owner !== owner || syncing.has(key)) throw new Error('正在同步或账号已变化，请刷新。');
  syncing.add(key);
  try {
    const item = (await scopedRecords(owner)).find(r => r.localId === row.localId);
    if (!item || item.awaitingReceipt || !!item.syncOnReconnect === enabled ||
        (item.revision || 0) !== (row.revision || 0)) throw new Error('记录已变化，请刷新后重新核对。');
    await storeRecord({ ...item, syncOnReconnect: enabled, revision: (item.revision || 0) + 1 });
  } finally { syncing.delete(key); }
}

export async function uploadLocalFilesInPayload(
  payload: any, upload: (path: string) => Promise<string> = fileApi.uploadFile,
  onUploaded?: (local: string, remote: string) => Promise<void>, field = ''
): Promise<void> {
  if (!payload || typeof payload !== 'object') return;
  for (const key of Object.keys(payload)) {
    const value = payload[key];
    const name = Array.isArray(payload) ? field : key;
    if (mediaKind(name) && isLocalFile(value)) {
      const remote = await upload(value);
      if (typeof remote !== 'string' || !remote.trim() || isLocalFile(remote)) throw new Error('附件上传未返回可用地址');
      payload[key] = remote;
      if (onUploaded) await onUploaded(value, remote);
    } else if (value && typeof value === 'object') {
      await uploadLocalFilesInPayload(value, upload, onUploaded, name);
    }
  }
}

function errorText(error: any): string {
  if (error instanceof Error) return error.message;
  if (/timeout/i.test(error?.errMsg || '')) return '连接超时，请检查网络后重试';
  return '网络连接失败，请恢复网络后重试';
}

export interface SyncProgress {
  localId: string;
  stage: 'attachments' | 'submission';
  uploaded: number;
  total: number;
}
type ProgressHandler = (progress: SyncProgress) => void;

function submissionRequest(record: OfflineRecord): SubmissionRequest {
  const moduleType = moduleTypes[record.module]?.[record.apiType];
  if (!moduleType) throw new Error('该记录类型暂不支持同步');
  return {
    clientRecordId: record.localId, moduleType, bizTitle: record.title,
    bizSummary: record.subtitle, payload: record.payload
  };
}

const validReceipt = (value: unknown): value is number =>
  typeof value === 'number' && Number.isSafeInteger(value) && value > 0;

// A lookup is scoped by the authenticated account on both ends. Only a
// verified positive receipt can remove a row. A zero requires a second,
// explicit confirmation and reuses the exact frozen client ID and content.
export async function verifyReceipt(row: OfflineRecord, askToRetry?: () => Promise<boolean>) {
  const { owner, localId } = row;
  assertAccountScope(owner);
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('正在核验，请勿重复操作。');
  syncing.add(key);
  async function frozen() {
    const saved = (await scopedRecords(owner)).find(r => r.localId === localId);
    if (!saved?.awaitingReceipt || (row.revision || 0) !== (saved.revision || 0)) {
      throw new Error('记录已变化，请刷新后核对。');
    }
    return saved;
  }
  let original: OfflineRecord;
  try {
    original = await frozen();
    assertAccountScope(owner);
    const query = submissionRequest(original);
    const receipt = await appSubmissionApi.receipt(query);
    const latest = await frozen();
    if (JSON.stringify(query) !== JSON.stringify(submissionRequest(latest))) {
      throw new Error('原提交内容已变化，请核对。');
    }
    if (validReceipt(receipt)) {
      await deleteRecord(owner, localId);
      uni.$emit('field:synced');
      return { status: 'received' as const, receipt };
    }
    if (receipt !== 0) throw new Error('回执无效，已保留原记录，未重新提交。');
    assertAccountScope(owner);
    if (!askToRetry || !await askToRetry()) return { status: 'missing' as const };
  } finally {
    syncing.delete(key);
  }
  assertAccountScope(owner);
  if (!await pushRecord(original, undefined, undefined, true)) throw new Error('记录已变更，请重新核验。');
  uni.$emit('field:synced');
  return { status: 'retried' as const };
}

export function localPreview(record: OfflineRecord, url: string) {
  if (record.owner !== accountScope()) return '';
  const path = record.localPreviews?.find(entry => entry.remote === url)?.local;
  return path && isLocalFile(path) ? path : url;
}

async function pushRecord(record: OfflineRecord, onProgress?: ProgressHandler,
  automatic?: () => boolean, verifiedRetry = false): Promise<boolean> {
  const { owner, localId } = record;
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('此记录正在同步');
  syncing.add(key);
  let started = false;
  try {
    // Re-read after taking the lock so a cancelled or already-sent row is never replayed.
    const current = (await scopedRecords(owner)).find(r => r.localId === localId);
    if (!current || (current.revision || 0) !== (record.revision || 0)) return false;
    if (current.awaitingReceipt && !verifiedRetry) throw new Error('请先核验上次提交回执。');
    if (verifiedRetry && (!current.awaitingReceipt || JSON.stringify(submissionRequest(current)) !== JSON.stringify(submissionRequest(record)))) return false;
    if (!automatic && current.syncOnReconnect) throw new Error('此条已安排联网同步，请先取消。');
    if (automatic && (!automatic() || !current.syncOnReconnect || current.awaitingReceipt)) return false;
    record = current;
    record.revision = (record.revision || 0) + 1;
    record.syncOnReconnect = false;
    await storeRecord(record);
    started = true;
    const moduleType = moduleTypes[record.module]?.[record.apiType];
    if (!moduleType) throw new Error('该记录类型暂不支持同步');
    record.lastAttempt = Date.now();
    const progress = (stage: SyncProgress['stage']) => onProgress?.({
      localId, stage, uploaded: record.attachmentsUploaded, total: record.attachmentsTotal
    });
    progress('attachments');
    await uploadLocalFilesInPayload(record.payload, path => {
      assertAccountScope(owner);
      if (automatic && !automatic()) throw new Error('已暂停，请手动确认同步。');
      if (moduleType.startsWith('SPECIES_') && record.module !== 'environment')
        return fileApi.uploadFile(path, record.module);
      return fileApi.uploadFile(path);
    }, async (local, remote) => {
      (record.localPreviews ||= []).push({ local, remote });
      record.attachmentsUploaded++;
      await storeRecord(record);
      progress('attachments');
    });
    if (automatic && !automatic()) throw new Error('已暂停，请手动确认同步。');
    if (!record.awaitingReceipt) {
      if (record.module === 'animal') record.payload = normalizeAnimalPayload(record.apiType, record.payload);
      if (['ANIMAL_NEST', 'ANIMAL_NEST_RECORD', 'ANIMAL_EPIDEMIC_RECORD'].includes(moduleType)
          && typeof record.payload.attachmentUrls === 'string' && record.payload.attachmentUrls) {
        record.payload.attachmentUrls = [record.payload.attachmentUrls];
      }
      // Persist the submitted snapshot before sending it, including when the network appears healthy.
      record.awaitingReceipt = true;
      await storeRecord(record);
    }
    progress('submission');
    assertAccountScope(owner);
    if (automatic && !automatic()) {
      record.awaitingReceipt = false;
      throw new Error('已暂停，请手动确认同步。');
    }
    const receipt = await appSubmissionApi.create(submissionRequest(record));
    if (!validReceipt(receipt)) {
      throw new Error('未收到有效单号，请先核对我的数据提交。');
    }
    await deleteRecord(owner, localId);
    return true;
  } catch (error: any) {
    if (!started) throw error;
    if (!verifiedRetry && error instanceof RequestBusinessError && (error.code === 400 ||
        (record.apiType.startsWith('species-') && error.code === 1009001005))) record.awaitingReceipt = false;
    if (accountScope() === owner) {
      record.status = 'failed';
      record.error = errorText(error);
      try { await storeRecord(record); } catch { /* Keep the last durable checkpoint. */ }
    }
    throw new Error(errorText(error));
  } finally {
    syncing.delete(key);
  }
}

export async function addOfflineRecord(input: SubmissionInput, owner = requireAccountScope(),
  localId = newSubmissionId(), files?: Map<string, string>) {
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('该记录正在处理，请稍后核对。');
  syncing.add(key);
  try {
    const existing = (await scopedRecords(owner)).find(item => item.localId === localId);
    if (existing) throw new Error('同步中心已有此编号。已保留草稿，请先核对原记录。');
    const payload = await persistentPayload(input.payload, files);
    const record: OfflineRecord = { ...input, payload, localId, owner, createdAt: Date.now(),
      status: 'pending', attachmentsTotal: attachmentCount(payload), attachmentsUploaded: 0 };
    await storeRecord(record);
    return record;
  } finally { syncing.delete(key); }
}

export async function saveForReview(input: SubmissionInput, owner: string, localId = newSubmissionId(),
  localOnly = false, files?: Map<string, string>) {
  const record = await addOfflineRecord(input, owner, localId, files);
  if (localOnly) return 'pending' as const;
  if (!await checkOnline() || owner !== accountScope()) return 'pending' as const;
  try {
    return await pushRecord(record) ? 'submitted' as const : 'pending' as const;
  } catch {
    return 'failed' as const;
  }
}

export function notifyReviewSaved(status: Awaited<ReturnType<typeof saveForReview>>): void {
  const title = {
    submitted: '已提交，等待管理端审核',
    pending: '已存到手机，请到同步中心核对',
    failed: '已暂存，可在同步中心重试'
  }[status];
  uni.showToast({ title, icon: 'none' });
}

export async function syncOfflineRecords(localIds?: string[], onProgress?: ProgressHandler) {
  const owner = requireAccountScope();
  const records = (await scopedRecords(owner)).filter(record =>
    localIds ? localIds.includes(record.localId) : !record.awaitingReceipt && !record.syncOnReconnect);
  const result = { total: records.length, success: 0, failed: 0, errors: [] as string[] };
  for (const record of records) {
    try {
      assertAccountScope(owner);
      if (!await pushRecord(record, onProgress)) throw new Error('记录状态有变化，请刷新后核对。');
      result.success++;
    } catch (error) {
      result.failed++;
      result.errors.push(`${record.title}：${errorText(error)}`);
    }
  }
  return result;
}

export class ProbeUnavailable extends Error {
  constructor() { super('网络已连接，但监测服务暂时不可用'); }
}

export async function syncDeferred(owner: string, active: () => boolean) {
  const result = { success: 0, failed: 0 };
  const scheduled = (await scopedRecords(owner)).filter(r => r.syncOnReconnect && !r.awaitingReceipt);
  if (!scheduled.length || !active() || !await checkOnline()) return result;
  assertAccountScope(owner);
  // A Wi-Fi connection alone does not prove that the survey API is reachable.
  if (!active()) return result;
  try {
    const page = await appSubmissionApi.getMyPage({ pageNo: 1, pageSize: 1 }, true);
    if (!Array.isArray(page?.list)) throw new ProbeUnavailable();
  } catch (error) {
    if (!active()) return result;
    if (error instanceof RequestBusinessError && (error.code === 401 || error.code === 403)) throw error;
    throw new ProbeUnavailable();
  }
  for (const item of scheduled) {
    if (!active() || accountScope() !== owner) break;
    try {
      if (await pushRecord(item, undefined, active)) result.success++;
    } catch { result.failed++; }
  }
  return result;
}

export function checkOnline(): Promise<boolean> {
  // H5 的 connection.type 可能在断网后仍显示 Wi-Fi，优先检查浏览器离线状态。
  // #ifdef H5
  if (typeof navigator !== 'undefined') return Promise.resolve(navigator.onLine !== false);
  // #endif
  return new Promise((resolve) => {
    if (typeof uni.getNetworkType !== 'function') return resolve(false);
    uni.getNetworkType({
      success: (res) => resolve(res.networkType !== 'none'),
      fail: () => resolve(false)
    });
  });
}
