import { ref } from 'vue';
import { accountScope, assertAccountScope } from '@/utils/account-scope';
import { newSubmissionId, persistentPayload } from '@/utils/offline';

const prefix = 'field_draft_v1:';
interface SurveyDraft<T = unknown> {
  key: string;
  route: string;
  title: string;
  savedAt: number;
  clientRecordId: string;
  data: T;
}

export function listSurveyDrafts(): SurveyDraft[] {
  const owner = accountScope();
  if (!owner) return [];
  return uni.getStorageInfoSync().keys
    .filter(key => key.startsWith(prefix + owner + ':'))
    .flatMap(key => {
      try {
        const item: SurveyDraft = JSON.parse(uni.getStorageSync(key));
        return item.key === key && /^\/pages\/(animal\/record|environment\/record|plant\/(site|quadrat))(\?|$)/.test(item.route) ? [item] : [];
      } catch { return []; }
    }).sort((a, b) => b.savedAt - a.savedAt);
}

export function removeSurveyDraft(key: string) {
  const owner = accountScope();
  if (owner && key.startsWith(prefix + owner + ':')) uni.removeStorageSync(key);
}

export function useSurveyDraft<T>(owner: string, formKey: () => string, route: () => string,
  title: () => string, capture: () => T, apply: (data: T) => void) {
  const available = ref(false);
  const saving = ref(false);
  const clientRecordId = ref(newSubmissionId());
  const key = () => prefix + owner + ':' + formKey();
  const read = (): SurveyDraft<T> | undefined =>
    listSurveyDrafts().find(item => item.key === key()) as SurveyDraft<T> | undefined;

  function restore() {
    assertAccountScope(owner);
    const draft = read();
    if (!draft) return;
    apply(draft.data);
    clientRecordId.value = draft.clientRecordId;
    available.value = false;
  }

  function initialize(resume: boolean) {
    if (!owner || accountScope() !== owner) return;
    try {
      available.value = !!read();
      if (resume) restore();
    } catch {
      uni.showToast({ title: '草稿读取失败', icon: 'none' });
    }
  }

  async function save() {
    if (saving.value) return;
    saving.value = true;
    try {
      assertAccountScope(owner);
      if (available.value) {
        const confirmed = await new Promise<boolean>(resolve => uni.showModal({
          title: '替换原草稿？', content: '当前填写内容将保存为这份草稿。',
          success: result => resolve(result.confirm), fail: () => resolve(false)
        }));
        if (!confirmed) return;
      }
      const data = await persistentPayload(capture());
      assertAccountScope(owner);
      const draft: SurveyDraft<T> = { key: key(), route: route(), title: title(), data,
        savedAt: Date.now(), clientRecordId: clientRecordId.value };
      uni.setStorageSync(draft.key, JSON.stringify(draft));
      available.value = false;
      uni.showToast({ title: '草稿已保存在本机', icon: 'success' });
    } catch (e: any) {
      uni.showModal({ title: '草稿未保存', content: e?.message || '请检查本机存储空间', showCancel: false });
    } finally {
      saving.value = false;
    }
  }

  function clearUsedDraft() {
    if (!available.value && owner === accountScope()) {
      try { removeSurveyDraft(key()); } catch { /* The submission can already be in the queue or on the server. */ }
    }
  }
  return { available, saving, clientRecordId, initialize, save, restore, clearUsedDraft };
}
