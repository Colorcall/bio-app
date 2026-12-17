import type { FieldFixes } from './field-location';
import { accountScope } from './account-scope';
import { newSubmissionId, unavailableMedia } from './offline';

export const TRIAL_SCOPE = 'trial-v1';
export const DRAFT_EVENT = 'field:drafts';
export const draftOwner = (trial: boolean) => {
  const current = accountScope();
  if (trial && !current) return TRIAL_SCOPE;
  if (!trial && current) return current;
  throw new Error('登录状态有变化，请重新打开表单。');
};

export interface LocalNote {
  photo?: string;
  longitude?: string;
  latitude?: string;
  accuracy?: number;
  fixes?: FieldFixes;
  reference?: string;
}
export interface DraftInfo {
  id: string;
  scope: string;
  path: string;
  label: string;
  updated: number;
  state: 'editing' | 'ready' | 'attachment';
  origin?: 'trial';
  hasPhoto: boolean;
  missingMedia?: boolean;
  clientRecordId?: string;
  hint?: string;
  awaitingReceipt?: boolean;
}
export interface Draft extends DraftInfo {
  model: any;
  note: LocalNote;
}
export const newDraftId = newSubmissionId;

function header(row: Draft): DraftInfo {
  const { model, note, ...info } = row;
  return info;
}

// H5 keeps a small listing index separate from the form and its media.
// #ifdef H5
function db(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open('biofield-forms-v1', 1);
    request.onupgradeneeded = () => {
      request.result.createObjectStore('forms', { keyPath: ['scope', 'id'] });
      request.result.createObjectStore('index', { keyPath: ['scope', 'id'] }).createIndex('owner', 'scope');
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = request.onblocked = () => reject(new Error('无法打开手机草稿，请保留当前表单。'));
  });
}
async function run<T>(
  write: boolean,
  action: (
    forms: IDBObjectStore,
    index: IDBObjectStore,
    done: (v: T) => void,
    fail: (reason: string) => void
  ) => void
): Promise<T> {
  const handle = await db();
  try {
    return await new Promise<T>((resolve, reject) => {
      const tx = handle.transaction(['forms', 'index'], write ? 'readwrite' : 'readonly');
      let saved: T,
        message = '';
      tx.oncomplete = () => {
        resolve(saved);
        if (write) uni.$emit(DRAFT_EVENT);
      };
      tx.onabort = () =>
        reject(
          new Error(
            message ||
              (tx.error?.name === 'QuotaExceededError'
                ? '存储空间不足，原草稿仍保留。'
                : '保存未完成，请勿关闭表单。')
          )
        );
      const fail = (reason: string) => {
        message = reason;
        tx.abort();
      };
      try {
        action(
          tx.objectStore('forms'),
          tx.objectStore('index'),
          (v) => {
            saved = v;
          },
          fail
        );
      } catch {
        fail('草稿写入失败，请保留表单。');
      }
    });
  } finally {
    handle.close();
  }
}
function saveWeb(row: Draft, expected?: number) {
  return run<void>(true, (forms, index, done, fail) => {
    const old = index.get([row.scope, row.id]);
    old.onsuccess = () => {
      if (
        (expected !== undefined && (old.result?.updated ?? 0) !== expected) ||
        (old.result && old.result.updated > row.updated)
      ) {
        fail('同一表单已有更新，请回到本地暂存核对。');
        return;
      }
      forms.put(row);
      index.put(header(row));
      done(undefined);
    };
  });
}
function readWeb(scope: string, id: string) {
  return run<Draft | undefined>(false, (forms, index, done) => {
    const r = forms.get([scope, id]);
    r.onsuccess = () => done(r.result);
  });
}
function listWeb(scope: string) {
  return run<DraftInfo[]>(false, (forms, index, done) => {
    const r = index.index('owner').getAll(scope);
    r.onsuccess = () => done((r.result as DraftInfo[]).sort((a, b) => b.updated - a.updated));
  });
}
function forgetWeb(scope: string, id: string, expected?: number) {
  return run<void>(true, (forms, index, done, fail) => {
    const q = index.get([scope, id]);
    q.onsuccess = () => {
      if (expected !== undefined && q.result && q.result.updated !== expected) {
        fail('草稿有更新，请刷新后再操作。');
        return;
      }
      forms.delete([scope, id]);
      index.delete([scope, id]);
      done(undefined);
    };
  });
}
// Move only a user-confirmed trial. Both source and destination are in one transaction.
function transferWeb(scope: string, target: string, row: DraftInfo, check: () => boolean) {
  return run<void>(true, (forms, index, done, fail) => {
    const q = forms.get([scope, row.id]);
    q.onsuccess = () => {
      const saved: Draft = q.result;
      if (
        scope !== TRIAL_SCOPE ||
        !check() ||
        target === scope ||
        !saved ||
        saved.updated !== row.updated ||
        saved.state !== 'ready'
      ) {
        fail('账号或试采已变化，请刷新后重新核对。');
        return;
      }
      const moved: Draft = { ...saved, scope: target, state: 'editing', origin: 'trial', updated: Date.now() };
      forms.add(moved);
      index.add(header(moved));
      forms.delete([scope, row.id]);
      index.delete([scope, row.id]);
      done(undefined);
    };
  });
}
// #endif

// Native App keeps just the paths returned by saveFile. Never replace the only
// copy of a trial before the account-owned record has been written and read back.
// #ifndef H5
const prefix = 'field_work_v2:';
const key = (scope: string, id: string) => prefix + scope + ':' + id;
// Cache only version numbers in the app's single JS service. Every read,
// write and removal below updates the same cache, including in other pages.
const revisions = new Map<string, number>();
function remember(name: string, updated: number) {
  if (revisions.size >= 128) revisions.clear();
  revisions.set(name, updated);
}

function readLocal(scope: string, id: string): Draft | undefined {
  const raw = uni.getStorageSync(key(scope, id));
  if (!raw) {
    revisions.delete(key(scope, id));
    return;
  }
  const row: Draft = JSON.parse(raw);
  if (row.scope !== scope || row.id !== id) throw new Error('记录归属不符，请检查原调查账号。');
  remember(key(scope, id), row.updated);
  return row;
}

function put(row: Draft, expected: number) {
  const old = readLocal(row.scope, row.id);
  const written = old?.updated ?? 0;
  const batch = pending.get(key(row.scope, row.id));
  const missedWrite = batch?.stamp === expected && batch.prior.has(written);
  if ((written !== expected && !missedWrite) || (old && old.updated >= row.updated)) {
    throw new Error('同一表单已有更新，请回到同步中心核对。');
  }
  try {
    clearCheckpoint(key(row.scope, row.id));
    uni.setStorageSync(key(row.scope, row.id), JSON.stringify(row));
    if (readLocal(row.scope, row.id)?.updated !== row.updated) throw new Error('写入未完成');
  } catch {
    throw new Error('无法写入本机，请检查存储空间，保留表单后重试。');
  }
}

async function saveNative(row: Draft, expected = 0) {
  put(row, expected);
  uni.$emit(DRAFT_EVENT);
}

async function readNative(scope: string, id: string) {
  const row = readLocal(scope, id);
  if (row) row.missingMedia = (await unavailableMedia([row.model, row.note])).length > 0;
  return row;
}

async function listNative(scope: string) {
  const start = key(scope, '');
  const rows: DraftInfo[] = [];
  for (const name of uni.getStorageInfoSync().keys) {
    if (!name.startsWith(start)) continue;
    const draft = readLocal(scope, name.slice(start.length));
    if (draft) {
      const info = header(draft);
      info.missingMedia = (await unavailableMedia([draft.model, draft.note])).length > 0;
      rows.push(info);
    }
  }
  return rows.sort((a, b) => b.updated - a.updated);
}

async function forgetNative(scope: string, id: string, expected: number) {
  const row = readLocal(scope, id);
  if (!row) return;
  if (row.updated !== expected) throw new Error('草稿已变更，请核对后重试。');
  clearCheckpoint(key(scope, id));
  uni.removeStorageSync(key(scope, id));
  revisions.delete(key(scope, id));
  uni.$emit(DRAFT_EVENT);
}

async function transferNative(scope: string, target: string, row: DraftInfo, check: () => boolean) {
  const saved = readLocal(scope, row.id);
  if (
    scope !== TRIAL_SCOPE ||
    !check() ||
    scope === target ||
    !saved ||
    saved.updated !== row.updated ||
    saved.state !== 'ready'
  ) {
    throw new Error('试采或账号已变化，请核对后重新导入。');
  }
  put({ ...saved, scope: target, state: 'editing', origin: 'trial', updated: Date.now() }, 0);
  if (!check()) throw new Error('已保留本机试采，请返回原账号核对。');
  await forgetWork(scope, saved.id, saved.updated);
}

// #endif

// Native app pages share one JS service and one serialized writer. Update
// storage on every input. Read back the newest revision after a typing burst
// so reads do not stall the delivery of the next few key events.
const pending = new Map<string, { stamp: number; prior: Set<number>; timer: ReturnType<typeof setTimeout> }>();
export function hasCheckpoint(scope: string, id: string) {
  // #ifndef H5
  return pending.has(key(scope, id));
  // #endif
  // #ifdef H5
  return false;
  // #endif
}

export function checkpointWork(row: Draft, expected: number, verified: (error?: Error, persisted?: number) => void) {
  // #ifndef H5
  const name = key(row.scope, row.id);
  const previous = pending.get(name);
  const current = previous?.stamp ?? revisions.get(name) ?? readLocal(row.scope, row.id)?.updated ?? 0;
  if (current !== expected || current >= row.updated) throw new Error('当前草稿已有更新，请重新打开。');
  uni.setStorageSync(name, JSON.stringify(row));
  if (previous) clearTimeout(previous.timer);
  const prior = previous?.prior ?? new Set<number>();
  prior.add(expected);
  const timer = setTimeout(() => {
    pending.delete(name);
    try {
      const saved = readLocal(row.scope, row.id);
      if (saved?.updated !== row.updated) {
        const persisted = saved?.updated ?? 0;
        verified(new Error('写入未完成，请检查本机存储。'), prior.has(persisted) ? persisted : undefined);
        return;
      }
      verified();
      uni.$emit(DRAFT_EVENT);
    } catch (e) {
      revisions.delete(name);
      verified(e as Error);
    }
  }, 160);
  pending.set(name, { stamp: row.updated, prior, timer });
  return true;
  // #endif
  // #ifdef H5
  return false;
  // #endif
}
function clearCheckpoint(name: string) {
  const entry = pending.get(name);
  if (entry) clearTimeout(entry.timer);
  pending.delete(name);
}

export async function saveWork(row: Draft, expected = 0) {
  // #ifdef H5
  return saveWeb(row, expected);
  // #endif
  // #ifndef H5
  return saveNative(row, expected);
  // #endif
}

export async function readWork(scope: string, id: string) {
  // #ifdef H5
  return readWeb(scope, id);
  // #endif
  // #ifndef H5
  return readNative(scope, id);
  // #endif
}

export async function listWork(scope: string) {
  // #ifdef H5
  return listWeb(scope);
  // #endif
  // #ifndef H5
  return listNative(scope);
  // #endif
}

export async function forgetWork(scope: string, id: string, expected: number) {
  // #ifdef H5
  return forgetWeb(scope, id, expected);
  // #endif
  // #ifndef H5
  return forgetNative(scope, id, expected);
  // #endif
}

export async function transferWork(scope: string, target: string, row: DraftInfo, check: () => boolean) {
  // #ifdef H5
  return transferWeb(scope, target, row, check);
  // #endif
  // #ifndef H5
  return transferNative(scope, target, row, check);
  // #endif
}
