/**
 * 离线采集主线工具
 *
 * 设计目标：野外无网络时，把采集数据本地暂存；联网后一键批量同步到后端。
 *
 * 存储分层（跨端）：
 * - App（APP-PLUS）：使用 plus.sqlite 持久化到本地 SQLite 数据库（断电/重启不丢）；
 * - H5 / 小程序：plus 不可用，降级到 uni Storage（JSON 数组）。
 * 两种实现对上层暴露统一的 Promise 异步 API。
 *
 * 一条离线记录结构 OfflineRecord：
 * - localId   本地唯一ID
 * - module    业务模块：'animal' | 'plant'
 * - apiType   细分类型：'bird' | 'mammal' | ...（用于同步时路由到对应接口）
 * - title     列表展示标题
 * - subtitle  列表展示副标题（地点/时间等）
 * - payload   提交后端的完整业务数据（含主子表）
 * - createdAt 创建时间戳
 * - status    'pending' 待同步
 */

import { fileApi } from '@/api/infra/file';
import { birdMonitorApi } from '@/api/animal/bird-monitor';
import { mammalMonitorApi } from '@/api/animal/mammal-monitor';

export interface OfflineRecord {
  localId: string;
  module: 'animal' | 'plant';
  apiType: string;
  title: string;
  subtitle: string;
  payload: any;
  createdAt: number;
  status: 'pending';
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

async function ensureTable(): Promise<void> {
  await sqlOpen();
  await sqlExec(
    `CREATE TABLE IF NOT EXISTS offline_records (
      localId TEXT PRIMARY KEY,
      module TEXT,
      apiType TEXT,
      title TEXT,
      subtitle TEXT,
      payload TEXT,
      createdAt INTEGER,
      status TEXT
    )`
  );
}
// #endif

// ==================== 底层存储：H5 / 小程序 Storage ====================
// #ifndef APP-PLUS
function readStorage(): OfflineRecord[] {
  try {
    const raw = uni.getStorageSync(STORAGE_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch (e) {
    return [];
  }
}

function writeStorage(list: OfflineRecord[]): void {
  uni.setStorageSync(STORAGE_KEY, JSON.stringify(list));
}
// #endif

// ==================== 统一对外 API ====================

/** 生成本地唯一ID */
function genLocalId(): string {
  return 'L' + Date.now() + Math.floor(Math.random() * 1000);
}

/** 新增一条离线记录 */
export async function addOfflineRecord(
  rec: Omit<OfflineRecord, 'localId' | 'createdAt' | 'status'>
): Promise<void> {
  const full: OfflineRecord = {
    ...rec,
    localId: genLocalId(),
    createdAt: Date.now(),
    status: 'pending'
  };
  // #ifdef APP-PLUS
  await ensureTable();
  await sqlExec(
    `INSERT INTO offline_records (localId, module, apiType, title, subtitle, payload, createdAt, status)
     VALUES (${sqlEscape(full.localId)}, ${sqlEscape(full.module)}, ${sqlEscape(full.apiType)},
             ${sqlEscape(full.title)}, ${sqlEscape(full.subtitle)}, ${sqlEscape(JSON.stringify(full.payload))},
             ${full.createdAt}, ${sqlEscape(full.status)})`
  );
  return;
  // #endif
  // #ifndef APP-PLUS
  const list = readStorage();
  list.unshift(full);
  writeStorage(list);
  // #endif
}

/** 获取全部离线记录（按时间倒序） */
export async function getOfflineRecords(): Promise<OfflineRecord[]> {
  // #ifdef APP-PLUS
  await ensureTable();
  const rows = await sqlSelect('SELECT * FROM offline_records ORDER BY createdAt DESC');
  return rows.map((r: any) => ({
    localId: r.localId,
    module: r.module,
    apiType: r.apiType,
    title: r.title,
    subtitle: r.subtitle,
    payload: r.payload ? JSON.parse(r.payload) : {},
    createdAt: Number(r.createdAt),
    status: r.status
  }));
  // #endif
  // #ifndef APP-PLUS
  return readStorage();
  // #endif
}

/** 获取待同步数量 */
export async function getOfflineCount(): Promise<number> {
  // #ifdef APP-PLUS
  await ensureTable();
  const rows = await sqlSelect('SELECT COUNT(*) AS cnt FROM offline_records');
  return rows.length ? Number(rows[0].cnt) : 0;
  // #endif
  // #ifndef APP-PLUS
  return readStorage().length;
  // #endif
}

/** 删除一条离线记录 */
export async function removeOfflineRecord(localId: string): Promise<void> {
  // #ifdef APP-PLUS
  await ensureTable();
  await sqlExec(`DELETE FROM offline_records WHERE localId = ${sqlEscape(localId)}`);
  return;
  // #endif
  // #ifndef APP-PLUS
  const list = readStorage().filter((r) => r.localId !== localId);
  writeStorage(list);
  // #endif
}

/** 清空全部离线记录 */
export async function clearOfflineRecords(): Promise<void> {
  // #ifdef APP-PLUS
  await ensureTable();
  await sqlExec('DELETE FROM offline_records');
  return;
  // #endif
  // #ifndef APP-PLUS
  writeStorage([]);
  // #endif
}

// ==================== 同步逻辑 ====================

function isLocalFile(path: any): boolean {
  return (
    !!path &&
    typeof path === 'string' &&
    (path.startsWith('http://tmp') ||
      path.startsWith('file://') ||
      path.startsWith('wxfile://') ||
      path.startsWith('blob:') ||
      path.startsWith('_doc/'))
  );
}

/** 同步前把 payload 中的本地文件上传，替换为可访问的 URL */
async function uploadLocalFilesInPayload(payload: any): Promise<void> {
  if (!payload || typeof payload !== 'object') return;
  const tasks: Promise<void>[] = [];
  if (isLocalFile(payload.attachmentUrls)) {
    tasks.push(fileApi.uploadFile(payload.attachmentUrls).then((url) => { payload.attachmentUrls = url; }));
  }
  const subTableKeys = ['surveyDetails', 'measurements', 'cameraTrapRecords', 'voiceprintRecords', 'monitorRecordSpeciess', 'mammalCameraTraps'];
  subTableKeys.forEach((sk) => {
    const rows = payload[sk];
    if (Array.isArray(rows)) {
      rows.forEach((row: any) => {
        Object.keys(row).forEach((key) => {
          if (isLocalFile(row[key])) {
            tasks.push(fileApi.uploadFile(row[key]).then((url) => { row[key] = url; }));
          }
        });
      });
    }
  });
  await Promise.all(tasks);
}

/** 把单条离线记录提交到后端（按 module/apiType 路由） */
async function pushRecord(rec: OfflineRecord): Promise<void> {
  await uploadLocalFilesInPayload(rec.payload);
  if (rec.module === 'animal') {
    if (rec.apiType === 'bird') {
      await birdMonitorApi.createBirdMonitor(rec.payload);
      return;
    }
    if (rec.apiType === 'mammal') {
      await mammalMonitorApi.createMammalMonitor(rec.payload);
      return;
    }
  }
  throw new Error(`暂不支持的同步类型：${rec.module}/${rec.apiType}`);
}

export interface SyncResult {
  total: number;
  success: number;
  failed: number;
  errors: string[];
}

/** 一键同步全部待同步记录；成功的逐条删除，失败的保留在本地 */
export async function syncOfflineRecords(): Promise<SyncResult> {
  const records = await getOfflineRecords();
  const result: SyncResult = { total: records.length, success: 0, failed: 0, errors: [] };
  for (const rec of records) {
    try {
      await pushRecord(rec);
      await removeOfflineRecord(rec.localId);
      result.success++;
    } catch (e: any) {
      result.failed++;
      result.errors.push(`${rec.title}：${e?.message || '同步失败'}`);
    }
  }
  return result;
}

/** 判断当前是否联网 */
export function checkOnline(): Promise<boolean> {
  return new Promise((resolve) => {
    uni.getNetworkType({
      success: (res) => resolve(res.networkType !== 'none'),
      fail: () => resolve(true)
    });
  });
}
