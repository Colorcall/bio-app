import { formatFieldTime } from './field-date';
import { mediaKind } from './field-media';
import { onBeforeUnmount, reactive, ref, watch } from 'vue';
import { onBackPress, onHide, onUnload } from '@dcloudio/uni-app';
import { accountScope } from './account-scope';
import { isLocalFile, newSubmissionId, persistentPayload, temporaryMedia, localMediaPaths, unavailableMedia } from './offline';
import { draftOwner, checkpointWork, hasCheckpoint, saveWork, readWork, forgetWork, newDraftId, type Draft, type LocalNote } from './draft-db';

const prefix = 'field_draft_v1:';
interface SurveyDraft<T = unknown> {
  key: string;
  route: string;
  title: string;
  savedAt: number;
  clientRecordId: string;
  data: T;
}

// Keep pre-3.3 drafts visible until the new snapshot is safely committed.
export function listSurveyDrafts(): SurveyDraft[] {
  const owner = accountScope();
  if (!owner) return [];
  return uni
    .getStorageInfoSync()
    .keys.filter((key) => key.startsWith(prefix + owner + ':'))
    .flatMap((key) => {
      try {
        const item: SurveyDraft = JSON.parse(uni.getStorageSync(key));
        return item.key === key &&
          /^\/pages\/(animal\/record|environment\/record|plant\/(site|quadrat))(\?|$)/.test(item.route)
          ? [item]
          : [];
      } catch {
        return [];
      }
    })
    .sort((a, b) => b.savedAt - a.savedAt);
}

export function removeSurveyDraft(key: string) {
  const owner = accountScope();
  if (owner && key.startsWith(prefix + owner + ':')) uni.removeStorageSync(key);
}

interface Legacy<T> {
  data: T;
  clientRecordId?: string;
  remove: () => void;
}

function brief(model: any, note: LocalNote) {
  const base = model.base || model.form || model;
  const value = [
    base.values?.chineseName,
    base.stationName,
    base.locationName,
    base.surveyLocation,
    base.reportId,
    base.name,
    base.code,
    model.quadrat?.name,
    model.species?.[0]?.plantNameCn,
    note.reference
  ].find((text) => typeof text === 'string' && text.trim());
  return value?.trim().slice(0, 42);
}

export function useSurveyDraft<T>(
  owner: string,
  formKey: () => string,
  route: () => string,
  title: () => string,
  capture: () => T,
  apply: (data: T) => void,
  legacyPlant?: () => Legacy<T> | undefined,
  preventBack?: () => boolean
) {
  const available = ref(false),
    saving = ref(false);
  const clientRecordId = ref(newSubmissionId());
  const work = reactive({
    trial: !owner,
    ready: false,
    failed: false,
    restored: false,
    imported: false,
    missingMedia: false,
    review: false,
    note: {} as LocalNote,
    status: '正在准备本机草稿…',
    updated: 0,
    generation: 0
  });
  let id = '',
    scope = '',
    dirty = false,
    revision = 0,
    submittingAt = -1;
  let initial = '',
    old: Legacy<T> | undefined;
  let timer: ReturnType<typeof setTimeout> | undefined;
  let tail = Promise.resolve(true);
  let queued = 0,
    closed = false;
  const files = new Map<string, string>();
  let missing = new Set<string>();
  let lastSaved = '';

  // Native saveFile can move a temporary image. Use the committed path for the
  // visible preview, subsequent snapshots and retry, including after restart.
  let applyingPaths = false;
  function mediaPaths(data: any, restored: boolean, field = '') {
    // #ifndef H5
    if (!data || typeof data !== 'object') return;
    for (const key of Object.keys(data)) {
      const value = data[key];
      const name = Array.isArray(data) ? field : key;
      if (mediaKind(name) && isLocalFile(value)) {
        if (restored && (!temporaryMedia(value) || missing.has(value))) files.set(value, value);
        else if (files.has(value)) data[key] = files.get(value);
      } else if (value && typeof value === 'object') mediaPaths(value, restored, name);
    }
    // #endif
  }
  function current() {
    try {
      return !!scope && scope === draftOwner(work.trial);
    } catch {
      return false;
    }
  }
  function message(text: string, failed = false) {
    work.status = text;
    work.failed = failed;
  }
  function changed() {
    if (applyingPaths || !work.ready || !current()) return;
    dirty = true;
    revision++;
    message(lastSaved ? '正在保存 · 上次已存 ' + lastSaved : '正在保存到手机…');
    // #ifdef APP-PLUS
    if (!queued && typeof plus !== 'undefined' && plus.storage) {
      if (!timer) timer = setTimeout(() => { void flush(); }, 1);
      return;
    }
    // #endif
    // #ifndef H5
    if (!queued) {
      void flush();
      return;
    }
    // #endif
    // Group related edits while a file is being copied, or for IndexedDB.
    if (!timer) timer = setTimeout(() => { void flush(); }, 32);
  }
  const stop = watch(() => [capture(), work.note], changed, { deep: true, flush: 'sync' });

  function flush(force = false, state: Draft['state'] = 'editing') {
    if (timer) clearTimeout(timer);
    timer = undefined;
    if (!work.ready || (!dirty && !force)) return tail;
    if (!current()) {
      message('账号或机构有变，请返回原账号保存。', true);
      return Promise.resolve(false);
    }
    const version = revision;
    const stamp = Date.now();
    let snapshot: Draft;
    try {
      const json = JSON.stringify({ model: capture(), note: work.note });
      const { model, note } = JSON.parse(json);
      snapshot = {
        id,
        scope,
        state,
        path: route(),
        label: title(),
        model,
        note,
        clientRecordId: clientRecordId.value,
        updated: stamp,
        hint: brief(model, note),
        hasPhoto:
          !!note.photo ||
          /"(?:attachmentUrls|samplePhoto|photo|imageUrl|mediaSequence|remarkMedia|photoFile)":(?!"{2}|null|\[\])/.test(
            json
          ),
        ...(work.imported ? { origin: 'trial' as const } : {}),
        ...(work.review ? { awaitingReceipt: true } : {})
      };
    } catch {
      message('未能读取表单，请保留当前页面并重试。', true);
      return Promise.resolve(false);
    }
    const paths = localMediaPaths([snapshot.model, snapshot.note]);
    work.missingMedia = Array.from(paths).some(path => missing.has(path));
    function saved(item: Draft) {
      work.updated = item.updated;
      lastSaved = formatFieldTime(item.updated);
      if (old && current()) {
        try {
          old.remove();
          old = undefined;
        } catch {
          /* Keep both copies if migration was interrupted. */
        }
      }
      if (version === revision && queued <= 1) {
        message('已存到手机 · ' + lastSaved + (work.review ? ' · 上次提交待核对' : ' · 未上传'));
      }
    }
    function failure(e: any) {
      dirty = true;
      message('未保存，请勿关闭。' + (e.message || '请检查手机存储空间。'), true);
      return false;
    }
    // #ifndef H5
    // At this point the snapshot is plain JSON. A new photo/recording must
    // complete saveFile before its path may replace the last good draft.
    if (!queued && !force && !old && Array.from(paths).every(path =>
      files.get(path) === path || (path.startsWith('_doc/') && !temporaryMedia(path)))) {
      snapshot.updated = Math.max(snapshot.updated, work.updated + 1);
      try {
        if (checkpointWork(snapshot, work.updated, (error, persisted) => {
          if (closed || id !== snapshot.id || revision !== version || !current() || queued) return;
          if (error) {
            if (persisted !== undefined) work.updated = persisted;
            failure(error);
          } else saved(snapshot);
        })) {
          dirty = false;
          work.updated = snapshot.updated;
          tail = Promise.resolve(true);
          return tail;
        }
      } catch (e) {
        tail = Promise.resolve(failure(e));
        return tail;
      }
    }
    // #endif
    dirty = false;
    queued++;
    tail = tail.then(async () => {
      try {
        const item = await persistentPayload(snapshot, files);
        if (id !== item.id || !current()) throw new Error('账号或表单发生变化，请重新核对。');
        item.updated = Math.max(item.updated, work.updated + 1);
        await saveWork(item, work.updated);
        if (files.size && current() && !closed) {
          applyingPaths = true;
          try {
            mediaPaths(capture(), false);
            mediaPaths(work.note, false);
          } finally {
            applyingPaths = false;
          }
        }
        saved(item);
        return true;
      } catch (e: any) {
        if (queued === 1) failure(e);
        return false;
      } finally {
        queued--;
      }
    });
    return tail;
  }

  function legacy(): Legacy<T> | undefined {
    if (!owner || !current()) return;
    if (legacyPlant) return legacyPlant();
    const key = prefix + owner + ':' + formKey();
    const item = listSurveyDrafts().find((row) => row.key === key) as SurveyDraft<T> | undefined;
    if (!item) return;
    return {
      ...item,
      remove: () => {
        const raw = uni.getStorageSync(key);
        if (raw && JSON.parse(raw).savedAt === item.savedAt) removeSurveyDraft(key);
      }
    };
  }
  function untie() {
    work.ready = false;
    work.generation++;
    work.note = {};
    work.restored = work.imported = work.review = dirty = available.value = false;
    work.updated = revision = 0;
    old = undefined;
    submittingAt = -1;
    files.clear();
    missing.clear();
    work.missingMedia = false;
    lastSaved = '';
    id = newDraftId();
    clientRecordId.value = newSubmissionId();
  }
  function restore() {
    if (!current() || !available.value || queued || dirty || work.updated) {
      uni.showToast({ title: '请从同步中心打开原草稿', icon: 'none' });
      return;
    }
    const saved = legacy();
    if (!saved) return;
    work.ready = false;
    old = saved;
    mediaPaths(saved.data, true);
    apply(saved.data);
    clientRecordId.value = saved.clientRecordId || clientRecordId.value;
    work.restored = work.ready = true;
    available.value = false;
    message('已恢复旧草稿 · 未上传');
  }
  async function initialize(options: Record<string, any> = {}) {
    if (closed || work.ready || queued) return;
    try {
      untie();
      if (work.trial !== (options.trial === '1') || (work.trial && options.id)) {
        throw new Error('请从登录页进入离线试采，或登录原调查账号。');
      }
      scope = draftOwner(work.trial);
      if (owner && scope !== owner) throw new Error('请登录原调查账号。');
      initial = JSON.stringify(capture());
      if (options.workId) {
        const key = String(options.workId);
        if (!/^[a-zA-Z0-9-]{16,80}$/.test(key)) throw new Error('无效的草稿编号');
        const row = await readWork(scope, key);
        if (
          closed ||
          !current() ||
          !row ||
          row.scope !== scope ||
          row.id !== key ||
          row.path !== route() ||
          row.state === 'attachment'
        )
          throw new Error('找不到这条草稿，请核对机构与账号。');
        id = row.id;
        clientRecordId.value = row.clientRecordId || row.id;
        work.updated = row.updated;
        work.note = row.note || {};
        work.imported = row.origin === 'trial';
        work.restored = true;
        work.review = !!row.awaitingReceipt;
        if (row.missingMedia) {
          missing = new Set(await unavailableMedia([row.model, row.note]));
          if (closed || !current() || id !== row.id) return;
          work.missingMedia = missing.size > 0;
        }
        lastSaved = formatFieldTime(row.updated);
        mediaPaths(row.model, true);
        mediaPaths(row.note, true);
        apply(row.model);
        message(work.review ? '已恢复草稿 · 上次提交待核对' : '已恢复本机草稿 · 未上传');
      } else {
        available.value = !!legacy();
        message('填写后自动保存到本机');
      }
      work.ready = true;
      if (!options.workId && (options.resume === '1' || options.draft === '1')) restore();
    } catch (e: any) {
      message(e.message || '无法打开本机草稿，请返回重试。', true);
    }
  }

  function checkAttachments() {
    if (!work.missingMedia) return true;
    uni.showToast({ title: '存在缺失附件，请先替换或移除', icon: 'none' });
    return false;
  }

  async function save() {
    if (saving.value || !work.ready || !current()) return;
    if (
      work.trial &&
      !work.restored &&
      !Object.values(work.note).some(Boolean) &&
      initial === JSON.stringify(capture())
    ) {
      uni.showToast({ title: '请先填写内容或添加现场资料', icon: 'none' });
      return;
    }
    if (work.trial && !checkAttachments()) return;
    saving.value = true;
    const version = revision;
    try {
      if (!(await flush(true, work.trial ? 'ready' : 'editing')) || version !== revision || !current()) {
        uni.showToast({
          title: work.failed ? '未保存，请留在表单重试' : '内容已变化，请重新保存',
          icon: 'none'
        });
        return;
      }
      if (work.trial) {
        work.ready = false;
        uni.showToast({ title: '试采已存，未上传', icon: 'none' });
        uni.navigateBack();
      } else {
        uni.showToast({ title: '草稿已存到手机，尚未上传', icon: 'none' });
      }
    } finally {
      saving.value = false;
    }
  }

  async function beginSubmit(maySend = true) {
    if (!work.ready || !current() || work.trial || saving.value) return false;
    if (!checkAttachments()) return false;
    if (work.review) {
      const confirmed = await new Promise<boolean>((resolve) =>
        uni.showModal({
          title: '请先核对上次提交',
          content: '请核对我的数据提交与同步中心。已有相同记录时，请勿重复送审。',
          confirmText: '已核对',
          cancelText: '返回',
          success: (r) => resolve(!!r.confirm),
          fail: () => resolve(false)
        })
      );
      if (!confirmed || !current()) return false;
    }
    submittingAt = revision;
    const previous = work.review;
    work.review = maySend || previous;
    if (!(await flush(true)) || !current() || submittingAt !== revision) {
      work.review = previous;
      uni.showToast({ title: work.failed ? '请先解决保存失败' : '内容已变化，请核对后再提交', icon: 'none' });
      return false;
    }
    return true;
  }

  // Only called after a durable queue write or a successful edit.
  async function finish() {
    if (!work.ready || !current()) return false;
    work.ready = false;
    if (timer) clearTimeout(timer);
    timer = undefined;
    if (submittingAt !== revision) {
      work.ready = true;
      const kept = await flush(true);
      if (!kept) return false;
      work.ready = false;
      uni.showToast({ title: '提交时有修改，已另存草稿，请核对', icon: 'none' });
      return;
    }
    await tail;
    try {
      const { fixes, ...extras } = work.note;
      if (Object.values(extras).some(Boolean)) {
        const note = await persistentPayload({ ...extras, fixes: fixes?.supplement ? { supplement: fixes.supplement } : undefined }, files);
        if (!current()) return;
        await saveWork(
          {
            id,
            scope,
            label: title(),
            hint: brief(capture(), note),
            path: route(),
            state: 'attachment',
            updated: Math.max(Date.now(), work.updated + 1),
            model: {},
            note,
            hasPhoto: !!note.photo,
            clientRecordId: clientRecordId.value
          },
          work.updated
        );
      } else {
        await forgetWork(scope, id, work.updated);
      }
    } catch {
      uni.showToast({ title: '原草稿待核对，请勿重复提交', icon: 'none' });
    }
  }

  async function closeForm() {
    if (!work.ready) return true;
    if (!(await flush(hasCheckpoint(scope, id))) || dirty || queued) return false;
    work.ready = false;
    work.generation++;
    return true;
  }

  function leave() {
    void flush(hasCheckpoint(scope, id) && !queued);
  }
  function network(change: { isConnected: boolean }) {
    if (!change.isConnected) leave();
  }
  uni.onNetworkStatusChange?.(network);
  uni.$on('field:hide', leave);
  onHide(leave);
  onUnload(leave);
  onBackPress(() => {
    if (preventBack?.()) return true;
    const verifying = hasCheckpoint(scope, id);
    if (!work.ready || (!dirty && !queued && !work.failed && !verifying)) return false;
    void flush(verifying && !queued).then((ok) => {
      if (ok && !dirty && !queued && !closed) uni.navigateBack();
      else if (!closed) uni.showToast({ title: '尚未保存，请检查空间后重试', icon: 'none' });
    });
    return true;
  });
  // #ifdef H5
  const visibility = () => {
    if (document.hidden) leave();
  };
  window.addEventListener('offline', leave);
  window.addEventListener('pagehide', leave);
  document.addEventListener('visibilitychange', visibility);
  // #endif
  onBeforeUnmount(() => {
    closed = true;
    leave();
    stop();
    uni.offNetworkStatusChange?.(network);
    uni.$off('field:hide', leave);
    // #ifdef H5
    window.removeEventListener('offline', leave);
    window.removeEventListener('pagehide', leave);
    document.removeEventListener('visibilitychange', visibility);
    // #endif
  });

  return {
    work,
    available,
    saving,
    clientRecordId,
    initialize,
    save,
    restore,
    beginSubmit,
    finish,
    closeForm,
    files
  };
}
