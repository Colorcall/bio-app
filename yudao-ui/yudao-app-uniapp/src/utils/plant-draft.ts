import { accountScope, assertAccountScope, requireAccountScope } from '@/utils/account-scope';
import { persistentPayload } from '@/utils/offline';

export interface PlantDraft {
  key: string;
  type: number;
  editId: number | null;
  updatedAt: number;
  form: Record<string, any>;
  quadrat: any;
  species: any[];
  clientRecordId?: string;
}
function prefix() {
  const owner = accountScope();
  return owner ? `plant_draft_v1:${owner}:` : '';
}
export function draftKey(type: number, editId?: number | null) { return `${prefix()}${type}:${editId || 'new'}`; }
export function listPlantDrafts(): PlantDraft[] {
  const root = prefix();
  if (!root) return [];
  return uni.getStorageInfoSync().keys.filter(key => key.startsWith(root)).flatMap(key => {
    try { const draft = JSON.parse(uni.getStorageSync(key)); return draft.form && Array.isArray(draft.species) ? [draft] : []; }
    catch { return []; }
  }).sort((a, b) => b.updatedAt - a.updatedAt);
}
export function readPlantDraft(type: number, editId?: number | null): PlantDraft | undefined {
  return listPlantDrafts().find(item => item.key === draftKey(type, editId));
}
export async function savePlantDraft(draft: Omit<PlantDraft, 'key' | 'updatedAt'>) {
  const owner = requireAccountScope();
  const value = await persistentPayload({ ...draft, key: draftKey(draft.type, draft.editId), updatedAt: Date.now() });
  assertAccountScope(owner);
  uni.setStorageSync(value.key, JSON.stringify(value));
  return value;
}
export function removePlantDraft(type: number, editId?: number | null) {
  if (prefix()) uni.removeStorageSync(draftKey(type, editId));
}
