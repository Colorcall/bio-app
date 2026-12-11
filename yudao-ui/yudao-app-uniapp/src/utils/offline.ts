import { fileApi } from '@/api/infra/file';
import { appSubmissionApi, type SubmissionModuleType } from '@/api/app/submission';
import { normalizeAnimalPayload } from '@/utils/animal-payload';

import { accountScope, assertAccountScope, requireAccountScope } from '@/utils/account-scope';
import { RequestBusinessError } from '@/utils/request';

interface SubmissionInput {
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
export async function persistentPayload<T>(payload: T): Promise<T> {
  const copy = JSON.parse(JSON.stringify(payload));
  const walk = async (value: any): Promise<any> => {
    if (Array.isArray(value)) return Promise.all(value.map(walk));
    if (value && typeof value === 'object') {
      for (const key of Object.keys(value)) value[key] = await walk(value[key]);
      return value;
    }
    // #ifdef H5
    if (typeof value === 'string' && value.startsWith('blob:')) {
      try {
        const response = await fetch(value);
        if (!response.ok) throw new Error('Cannot read attachment');
        const blob = await response.blob();
        if (blob.size > 8 * 1024 * 1024) throw new Error('附件超过 8 MB，请压缩后重新选择。');
        return await new Promise<string>((resolve, reject) => {
          const reader = new FileReader();
          reader.onload = () => resolve(String(reader.result));
          reader.onerror = () => reject(new Error('附件读取失败'));
          reader.readAsDataURL(blob);
        });
      } catch (error: any) {
        throw new Error(`附件无法暂存，请重新选择照片或录音。${error?.message || ''}`);
      }
    }
    // #endif
    // #ifndef H5
    if (isLocalFile(value) && !String(value).startsWith('_doc/')) {
      return new Promise<string>((resolve, reject) => uni.saveFile({
        tempFilePath: value, success: result => resolve(result.savedFilePath),
        fail: () => reject(new Error('附件持久保存失败，请保留表单并重试。'))
      }));
    }
    // #endif
    return value;
  };
  return walk(copy);
}

function isLocalFile(path: any): boolean {
  return (
    !!path &&
    typeof path === 'string' &&
    (path.startsWith('http://tmp') ||
      path.startsWith('file://') ||
      path.startsWith('wxfile://') ||
      path.startsWith('content://') ||
      path.startsWith('blob:') ||
      path.startsWith('data:') ||
      path.startsWith('_doc/'))
  );
}

function attachmentCount(payload: unknown): number {
  if (isLocalFile(payload)) return 1;
  if (!payload || typeof payload !== 'object') return 0;
  return Object.values(payload).reduce((count, value) => count + attachmentCount(value), 0);
}

const moduleTypes: Record<SubmissionInput['module'], Record<string, SubmissionModuleType>> = {
  animal: {
    bird: 'ANIMAL_BIRD', mammal: 'ANIMAL_MAMMAL', fish: 'ANIMAL_FISH',
    amphibian: 'ANIMAL_AMPHIBIAN', reptile: 'ANIMAL_REPTILE', nest: 'ANIMAL_NEST',
    'nest-record': 'ANIMAL_NEST_RECORD', 'epidemic-record': 'ANIMAL_EPIDEMIC_RECORD'
  },
  plant: { 'monitor-site': 'PLANT_SITE', quadrat: 'PLANT_QUADRAT', 'monitor-record': 'PLANT_MONITOR' },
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
  if (syncing.has(syncKey(record.owner, record.localId))) throw new Error('正在同步，请稍后再修改。');
  if (record.awaitingReceipt) throw new Error('请先同步确认此记录的提交结果。');
}

export async function updateOfflineRecord(
  localId: string, changes: Pick<OfflineRecord, 'title' | 'subtitle' | 'payload'>
): Promise<void> {
  const owner = requireAccountScope();
  const payload = await persistentPayload(changes.payload);
  const record = (await scopedRecords(owner)).find(item => item.localId === localId);
  if (!record) throw new Error('该暂存已同步或删除，请刷新列表。');
  assertEditable(record);
  const remaining = attachmentCount(payload);
  const uploaded = Math.max(0, record.attachmentsUploaded
    - Math.max(0, remaining - attachmentCount(record.payload)));
  await storeRecord({ ...record, ...changes, payload, status: 'pending', error: undefined,
    attachmentsTotal: uploaded + remaining, attachmentsUploaded: uploaded });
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
  const record = (await scopedRecords(owner)).find(item => item.localId === localId);
  if (!record) return;
  assertEditable(record);
  await deleteRecord(owner, localId);
}

export async function clearOfflineRecords(): Promise<void> {
  const owner = requireAccountScope();
  const records = await scopedRecords(owner);
  records.forEach(assertEditable);
  for (const record of records) await deleteRecord(owner, record.localId);
}

export async function uploadLocalFilesInPayload(
  payload: any, upload: (path: string) => Promise<string> = fileApi.uploadFile,
  onUploaded?: () => Promise<void>
): Promise<void> {
  if (!payload || typeof payload !== 'object') return;
  for (const key of Object.keys(payload)) {
    const value = payload[key];
    if (isLocalFile(value)) {
      payload[key] = await upload(value);
      if (onUploaded) await onUploaded();
    } else if (value && typeof value === 'object') {
      await uploadLocalFilesInPayload(value, upload, onUploaded);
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

async function pushRecord(record: OfflineRecord, onProgress?: ProgressHandler): Promise<void> {
  const { owner, localId } = record;
  const key = syncKey(owner, localId);
  if (syncing.has(key)) throw new Error('此记录正在同步');
  syncing.add(key);
  try {
    const moduleType = moduleTypes[record.module]?.[record.apiType];
    if (!moduleType) throw new Error('该记录类型暂不支持同步');
    record.lastAttempt = Date.now();
    const progress = (stage: SyncProgress['stage']) => onProgress?.({
      localId, stage, uploaded: record.attachmentsUploaded, total: record.attachmentsTotal
    });
    progress('attachments');
    await uploadLocalFilesInPayload(record.payload, path => {
      assertAccountScope(owner);
      return fileApi.uploadFile(path);
    }, async () => {
      record.attachmentsUploaded++;
      await storeRecord(record);
      progress('attachments');
    });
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
    await appSubmissionApi.create({
      clientRecordId: localId,
      moduleType,
      bizTitle: record.title,
      bizSummary: record.subtitle,
      payload: record.payload
    });
    await deleteRecord(owner, localId);
  } catch (error: any) {
    if (error instanceof RequestBusinessError && error.code === 400) record.awaitingReceipt = false;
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

export async function addOfflineRecord(input: SubmissionInput, owner = requireAccountScope(), localId = newSubmissionId()) {
  let record = (await scopedRecords(owner)).find(item => item.localId === localId);
  if (!record) {
    const payload = await persistentPayload(input.payload);
    record = { ...input, payload, localId, owner, createdAt: Date.now(), status: 'pending',
      attachmentsTotal: attachmentCount(payload), attachmentsUploaded: 0 };
    await storeRecord(record);
  }
  return record;
}

export async function saveForReview(input: SubmissionInput, owner: string, localId = newSubmissionId()) {
  const record = await addOfflineRecord(input, owner, localId);
  if (!await checkOnline() || owner !== accountScope()) return 'pending' as const;
  try {
    await pushRecord(record);
    return 'submitted' as const;
  } catch {
    return 'failed' as const;
  }
}

export function notifyReviewSaved(status: Awaited<ReturnType<typeof saveForReview>>): void {
  const title = {
    submitted: '已提交，等待管理端审核',
    pending: '已离线暂存，联网后可同步',
    failed: '已暂存，可在同步中心重试'
  }[status];
  uni.showToast({ title, icon: status === 'failed' ? 'none' : 'success' });
}

export async function syncOfflineRecords(localIds?: string[], onProgress?: ProgressHandler) {
  const owner = requireAccountScope();
  const records = (await scopedRecords(owner)).filter(record => !localIds || localIds.includes(record.localId));
  const result = { total: records.length, success: 0, failed: 0, errors: [] as string[] };
  for (const record of records) {
    try {
      assertAccountScope(owner);
      await pushRecord(record, onProgress);
      result.success++;
    } catch (error) {
      result.failed++;
      result.errors.push(`${record.title}：${errorText(error)}`);
    }
  }
  return result;
}

/** 判断当前是否联网 */
export function checkOnline(): Promise<boolean> {
  // H5 的 connection.type 可能在断网后仍显示 Wi-Fi，优先检查浏览器离线状态。
  // #ifdef H5
  if (typeof navigator !== 'undefined' && navigator.onLine === false) return Promise.resolve(false);
  // #endif
  return new Promise((resolve) => {
    uni.getNetworkType({
      success: (res) => resolve(res.networkType !== 'none'),
      fail: () => resolve(true)
    });
  });
}
