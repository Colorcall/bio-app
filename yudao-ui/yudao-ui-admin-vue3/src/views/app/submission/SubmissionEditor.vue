<template>
  <el-dialog
    :model-value="true"
    title="编辑待审核数据"
    width="min(850px, 96vw)"
    class="review-edit-dialog"
    append-to-body
    align-center
    :close-on-click-modal="false"
    :before-close="close"
  >
    <div class="edit-intro">
      <el-tag type="warning">待审核</el-tag>
      <span>{{ record.submissionNo }}</span>
      <span>保存后仍需单独审核通过</span>
    </div>
    <el-alert v-if="error" type="error" :closable="false" :title="error" show-icon class="mb-12px" />
    <el-form :disabled="saving" label-position="top" class="edit-scroll" @submit.prevent>
      <section v-for="group in groups" :key="group.id" class="edit-group">
        <div class="edit-heading">
          <h3>{{ group.title }}</h3>
          <el-button
            v-if="group.more" link type="primary" @click="expanded[group.id] = !expanded[group.id]"
          >{{ expanded[group.id] ? '收起选填项' : '展开选填项' }}</el-button>
          <el-button v-if="group.removable" link type="danger" @click="removeLast(group.id, group.listKey)">
            取消新增
          </el-button>
        </div>
        <div class="edit-grid">
          <el-form-item v-for="f in group.items" :key="f.path" :label="f.caption" :required="f.required"
            :class="{ wide: f.wide, changed: isChanged(f.path) }">
            <el-select v-if="f.key === 'genusId' && isSpecies(record.moduleType)" v-model="draft[f.path]"
              filterable remote :remote-method="findGenera" :loading="searching" aria-label="所属分类"
              placeholder="输入属名、科名或拉丁名" class="genus-choice"
              no-data-text="暂无匹配项，若尚未收录请先补充正式分类"
              @visible-change="loadGenera">
              <el-option v-for="item in genera" :key="item.id" :value="String(item.id)" :label="item.path" />
            </el-select>
            <el-select v-else-if="f.choices.length" v-model="draft[f.path]" :aria-label="f.caption"
              clearable placeholder="请选择">
              <el-option v-for="choice in f.choices" :key="choice.value" :value="choice.value" :label="choice.label" />
            </el-select>
            <el-date-picker v-else-if="f.kind === 'date' || f.kind === 'datetime'"
              v-model="draft[f.path]" :type="f.kind" :aria-label="f.caption"
              :value-format="f.kind === 'date' ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'" placeholder="选择日期" />
            <el-time-picker v-else-if="f.kind === 'time'" v-model="draft[f.path]" :aria-label="f.caption"
              value-format="HH:mm:ss" placeholder="选择时间" />
            <el-input v-else v-model="draft[f.path]" :aria-label="f.caption" :data-edit-path="f.path"
              :type="f.multi ? 'textarea' : 'text'" :maxlength="f.maxLength"
              :inputmode="f.kind === 'integer' ? 'numeric' : f.kind === 'decimal' ? 'decimal' : 'text'"
              :rows="2" :placeholder="'请输入' + f.caption" clearable />
            <div v-if="f.key === 'genusId' && record.payload.suggestedGenus" class="genus-hint">
              提交人手填的属名为「{{ record.payload.suggestedGenus }}」。请核对后关联正式分类。
            </div>
            <div v-if="isChanged(f.path)" class="prior">
              <span>原值：{{ f.key === 'genusId' ? record.payload.taxonomy : isSpecies(record.moduleType) ? speciesValue(record.moduleType, f.key, initial[f.path]) : initial[f.path] || '未填写' }}</span>
              <el-button link type="primary" @click="draft[f.path] = initial[f.path] || ''">还原</el-button>
            </div>
          </el-form-item>
        </div>
      </section>
      <section v-if="collections.length" class="edit-group">
        <h3>补充观测明细</h3>
        <div class="add-actions">
          <el-button v-for="collection in collections" :key="collection.key" plain size="small"
            @click="addRow(collection.key)">＋ {{ sectionLabels[collection.key] || collection.label || collection.key }}</el-button>
        </div>
      </section>
      <el-form-item label="修改说明" :required="needsReason" class="edit-reason">
        <el-input v-model="reason" type="textarea" maxlength="500" :rows="2" show-word-limit
          :placeholder="needsReason ? '请说明兽类调查识别信息的修正依据' : '选填，说明本次校对的依据'" />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="edit-footer">
        <span>已修改 {{ changes.length }} 项</span>
        <el-button :disabled="saving" @click="close">取消</el-button>
        <el-button type="primary" :disabled="!changes.length" :loading="saving" @click="save">保存修改</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { onBeforeRouteLeave } from 'vue-router'
import { editAppSubmission, getAppSubmission, searchCatalogGenera, type CatalogGenus } from '@/api/app/submission'
import { isSpecies, speciesChoices, speciesValue } from './species'
import type { AppSubmissionVO, SubmissionField } from '@/api/app/submission'

const props = defineProps<{
  record: AppSubmissionVO
  fieldLabel: (key: string) => string
  sectionLabels: Record<string, string>
}>()
const emit = defineEmits<{ cancel: []; saved: [record: AppSubmissionVO] }>()
const { record } = props
const fields = record.editFields || []
const collections = fields.filter(f => f.kind === 'list' && f.children?.length)
const draft = reactive<Record<string, string | null>>({})
const initial: Record<string, string> = {}
const additional = reactive<Record<string, number>>({})
const expanded = reactive<Record<string, boolean>>({})
const saving = ref(false)
const reason = ref('')
const error = ref('')
const currentGenus = record.payload.genusId
  ? [{ id: record.payload.genusId, name: '', path: record.payload.taxonomy }]
  : []
const genera = ref<CatalogGenus[]>(currentGenus)
const searching = ref(false)
let searchIndex = 0
const loadGenera = (show: boolean) => { if (show) void findGenera('') }
async function findGenera(query: string) {
  const index = ++searchIndex
  searching.value = true
  try {
    const kind = record.moduleType.startsWith('SPECIES_PLANT') ? 'plant' : 'animal'
    const options = await searchCatalogGenera(kind, query.trim())
    if (index !== searchIndex) return
    const selected = genera.value.find(item => String(item.id) === draft.genusId)
    genera.value = options.slice(0, 50)
    if (selected && !genera.value.some(item => item.id === selected.id)) genera.value.unshift(selected)
  } catch {
    if (index === searchIndex) error.value = '分类读取失败，请重新展开选择框。'
  } finally { if (index === searchIndex) searching.value = false }
}
const originalRows = (key: string) => Array.isArray(record.payload[key]) ? record.payload[key] : []
const important = new Set(['notes', 'remark', 'locationName', 'sampleCode', 'speciesName', 'scientificName',
  'chineseName', 'plantNameCn', 'latinName', 'count', 'countAdult', 'countJuvenile', 'individualCount'])
const choicesFor = (f: SubmissionField) => {
  if (isSpecies(record.moduleType)) {
    const options = speciesChoices(record.moduleType, f.key)
    const value = String(record.payload[f.key] ?? '')
    if (options.length && value && !options.some(item => item.value === value))
      options.push({ value, label: speciesValue(record.moduleType, f.key, value) })
    return options
  }
  if (f.kind === 'boolean') return [{ label: '是', value: 'true' }, { label: '否', value: 'false' }]
  const dict: Record<string, string[]> = {
    nestType: ['人工巢', '自然巢'], supportType: ['电线杆', '树木', '铁塔', '人工招引架', '建筑物'],
    breedingResult: ['成功', '失败', '未繁殖']
  }
  if (record.moduleType === 'ANIMAL_NEST') dict.status = ['完好', '损毁', '废弃']
  if (record.moduleType === 'PLANT_MONITOR') dict.type = ['乔木层', '灌木层', '草本层']
  if (record.moduleType === 'ENV_STATION' && f.key === 'status')
    return [{ label: '启用', value: '1' }, { label: '停用', value: '0' }]
  if (f.key === 'season') return [{ label: '繁殖季', value: 'breeding' }, { label: '冬季', value: 'winter' }]
  return (dict[f.key] || []).map((label, i) => ({ label, value: String(i + 1) }))
}

const text = (v: unknown) => v == null ? '' : String(v)
const seed = (path: string, v: unknown) => { initial[path] = text(v); draft[path] = text(v) }
for (const f of fields) {
  if (f.kind === 'list') {
    originalRows(f.key).forEach((row: Record<string, unknown>, i: number) => {
      for (const child of f.children || []) seed(f.key + '[' + i + '].' + child.key, row?.[child.key])
    })
  } else seed(f.key, f.key === 'bizTitle' ? record.bizTitle : f.key === 'bizSummary' ? record.bizSummary : record.payload[f.key])
}
const isChanged = (path: string) => text(draft[path]) !== (initial[path] || '')
const changes = computed(() => Object.keys(draft).filter(isChanged).map(path => ({
  path, value: text(draft[path]).trim() || null
})))
const needsReason = computed(() => record.moduleType === 'ANIMAL_MAMMAL' && changes.value.some(c =>
  ['recordCode', 'surveyDate', 'surveyLocation', 'noteTaker', 'sampleLinenumber'].includes(c.path)))
const addRow = (key: string) => {
  additional[key] = (additional[key] || 0) + 1
  expanded[key + '[' + (originalRows(key).length + additional[key] - 1) + ']'] = true
}
const removeLast = (id: string, key: string) => {
  for (const path of Object.keys(draft)) if (path.startsWith(id + '.')) delete draft[path]
  additional[key]--
}

const group = (title: string, id: string, items: SubmissionField[], listKey = '', removable = false) => {
  const all = items.map(f => {
    const path = listKey ? id + '.' + f.key : f.key
    const multi = ['morphology', 'habitat', 'usageInfo', 'distributionDescription', 'notes', 'remark', 'remarks', 'description', 'bizSummary', 'habitatDesc'].includes(f.key)
    const label = props.fieldLabel(f.key)
    const caption = /^[a-zA-Z_ ]+$/.test(label) && f.label ? f.label : label
    return { ...f, path, caption, choices: choicesFor(f), multi, wide: multi || f.key === 'bizTitle' || f.key === 'genusId',
      visible: !listKey || f.required || !!initial[path] || important.has(f.key) || isChanged(path) }
  })
  const more = all.some(f => !f.visible) && all.some(f => f.visible)
  return { title, id, listKey, removable, more, items: all.filter(f => !more || expanded[id] || f.visible) }
}
const groups = computed(() => {
  if (isSpecies(record.moduleType)) return [group('物种资料', 'species', fields)]
  const result = [
    group('提交信息', 'header', fields.filter(f => ['bizTitle', 'bizSummary'].includes(f.key))),
    group('调查信息', 'survey', fields.filter(f => f.kind !== 'list' && !['bizTitle', 'bizSummary'].includes(f.key)))
  ]
  for (const list of collections) {
    const old = originalRows(list.key)
    const rows = old.length + (additional[list.key] || 0)
    for (let i = 0; i < rows; i++) {
      const title = props.sectionLabels[list.key] || list.label || list.key
      result.push(group(title + ' · 第 ' + (i + 1) + ' 条', list.key + '[' + i + ']', list.children || [],
        list.key, i >= old.length && i === rows - 1))
    }
  }
  return result
})

const mayLeave = async () => {
  if (saving.value) return false
  if (!changes.value.length && !reason.value.trim()) return true
  try {
    await ElMessageBox.confirm('放弃尚未保存的修改吗？', '取消编辑', {
      confirmButtonText: '放弃修改', cancelButtonText: '继续编辑', type: 'warning'
    })
    return true
  } catch { return false }
}
onBeforeRouteLeave(mayLeave)
const close = async () => { if (await mayLeave()) emit('cancel') }
const save = async () => {
  if (saving.value || !changes.value.length) return
  error.value = ''
  if (!record.editVersion || record.status !== 0) { error.value = '请重新查看最新的待审核数据'; return }
  if (needsReason.value && !reason.value.trim()) { error.value = '请填写修改说明'; return }
  for (const section of groups.value) {
    const missing = section.items.find(f => f.required && !text(draft[f.path]).trim())
    if (missing) { error.value = section.title + ' · 请填写' + missing.caption; return }
    if (section.listKey && !section.items.some(f => text(draft[f.path]).trim()) &&
        !originalRows(section.listKey).some((_: unknown, i: number) => section.id === section.listKey + '[' + i + ']')) {
      error.value = section.title + '尚未填写，请填写明细或取消新增'
      return
    }
  }
  saving.value = true
  const data = { id: record.id, editVersion: record.editVersion, reason: reason.value.trim(), changes: changes.value }
  try {
    await editAppSubmission(data)
    emit('saved', await getAppSubmission(record.id))
  } catch (e: any) {
    error.value = e?.message || (typeof e === 'string' ? e : '保存结果无法确认，请联网后重新查看。')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.genus-hint { margin-top: 6px; font-size: 13px; color: var(--el-text-color-regular); line-height: 1.6; }
.genus-choice { width: 100%; }
.edit-intro, .edit-heading, .edit-footer, .add-actions, .prior {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.edit-intro { margin: 0 0 14px; color: var(--el-text-color-secondary); font-size: 13px; }
.edit-scroll { max-height: min(58vh, 650px); overflow: auto; padding: 0 8px 2px 0; }
.edit-group { margin-bottom: 14px; padding: 16px; border: 1px solid var(--el-border-color-light); border-radius: 10px; }
.edit-group h3 { margin: 0 auto 0 0; color: var(--el-text-color-primary); font-size: 15px; }
.edit-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; margin-top: 14px; }
.edit-grid .wide { grid-column: 1 / -1; }
.edit-grid :deep(.el-form-item) { margin: 0; }
.edit-grid :deep(.el-date-editor), .edit-grid :deep(.el-select) { width: 100%; }
.changed :deep(.el-form-item__label) { color: var(--el-color-primary); }
.prior { width: 100%; gap: 5px; margin-top: 4px; color: var(--el-text-color-secondary); font-size: 12px; line-height: 18px; }
.prior span { max-width: 85%; overflow-wrap: anywhere; }
.edit-reason { padding: 0 4px; margin-bottom: 0; }
.edit-footer { justify-content: flex-end; }
.edit-footer span { margin-right: auto; color: var(--el-text-color-secondary); font-size: 13px; }
.add-actions { margin-top: 12px; }
.add-actions :deep(.el-button), .edit-footer :deep(.el-button) { margin: 0; }
@media (max-width: 640px) {
  .edit-grid { grid-template-columns: minmax(0, 1fr); }
  .edit-group { padding: 12px; }
  .edit-intro { gap: 5px; }
}
</style>
