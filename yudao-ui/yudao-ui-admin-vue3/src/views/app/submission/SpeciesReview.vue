<template>
  <section class="catalog-review" :class="{ compact }">
    <div class="catalog-heading">
      <div>
        <h3>{{ updating ? '名录变更对照' : '新增物种资料' }}</h3>
        <p v-if="updating">原档案 #{{ payload.speciesId }} · 修改 {{ changed }} 项 · 追加 {{ added.length }} 张图片</p>
        <p v-else>{{ payload.chineseName }} · {{ payload.speciesNameLatin }}</p>
      </div>
      <el-switch v-if="updating && !compact" v-model="onlyChanges" active-text="仅看变更" />
    </div>
    <el-alert v-if="payload.suggestedGenus" class="genus-alert" :closable="false"
      :type="payload.genusId ? 'info' : 'warning'"
      :title="'手填属名 · ' + payload.suggestedGenus"
      :description="!payload.genusId && record.status === 0 ? '请在编辑数据中选择正式的属。若尚未收录，请先到分类管理中补充。' : ''" />
    <div v-if="rows.length" class="comparison" :class="{ update: updating }">
      <div v-if="updating" class="comparison-row header">
        <span>字段</span><span>提交时的原资料</span><span>本次申请</span>
      </div>
      <div v-for="row in rows" :key="row.key" class="comparison-row" :class="{ changed: updating && row.diff }">
        <span>{{ row.label }}</span>
        <span v-if="updating" class="before">{{ row.before }}</span>
        <span class="after">{{ row.after }}</span>
      </div>
    </div>
    <p v-else-if="updating">本次仅追加照片，文字资料保持原样。</p>
    <div v-if="added.length" class="photo-block">
      <h4>本次新增图片 · {{ added.length }} 张</h4>
      <div class="photos">
        <figure v-for="(photo, i) in added" :key="photo.url">
          <el-image :src="photo.url" fit="contain" :preview-src-list="added.map(p => p.url)"
            preview-teleported :initial-index="i" :alt="photo.part">
            <template #error><span class="image-error">图片加载失败</span></template>
          </el-image>
          <figcaption>{{ photo.part }}</figcaption>
        </figure>
      </div>
    </div>
    <details v-if="existing.length && !compact" class="photo-block">
      <summary>查看原有图片（{{ existing.length }} 张，全部保留）</summary>
      <div class="photos">
        <figure v-for="(photo, i) in existing" :key="i">
          <el-image :src="photo.url" fit="contain" :preview-src-list="existing.map(p => p.url)"
            lazy preview-teleported :initial-index="i" :alt="photo.part">
            <template #error><span class="image-error">原图加载失败</span></template>
          </el-image>
          <figcaption>{{ photo.part }}</figcaption>
        </figure>
      </div>
    </details>
    <p v-if="record.status === 0 && !compact" class="review-note">
      {{ updating ? '通过后才更新原档案，保留原图。' : '通过后才加入正式名录。' }}驳回不会改动正式名录。
    </p>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { AppSubmissionVO } from '@/api/app/submission'
import { catalogUrls, imageLabels, speciesLabels, speciesValue } from './species'

const props = defineProps<{ record: AppSubmissionVO; compact?: boolean }>()
const payload = computed(() => props.record.payload)
const updating = computed(() => props.record.moduleType.endsWith('_UPDATE'))
const original = computed(() => payload.value.original || {})
const onlyChanges = ref(!!props.compact)
const comparisons = computed(() => Object.entries(speciesLabels).map(([key, label]) => {
  const before = original.value[key] ?? ''
  const after = payload.value[key] ?? ''
  return {
    key, label, diff: before !== after || (key === 'taxonomy' && original.value.genusId !== payload.value.genusId),
    before: speciesValue(props.record.moduleType, key, before),
    after: updating.value && before && !after ? '清空该项' : speciesValue(props.record.moduleType, key, after)
  }
}))
const changed = computed(() => comparisons.value.filter(row => row.diff).length)
const rows = computed(() => comparisons.value.filter(row => row.diff || (updating.value && !onlyChanges.value)))
const added = computed(() => {
  const photos: Array<{ part: string; imageUrl: string }> = payload.value.addedPhotos || []
  return photos.flatMap(photo => catalogUrls(photo.imageUrl).map(url => ({ url, part: imageLabels[photo.part] || '物种图片' })))
})
const existing = computed(() => Object.entries(imageLabels).flatMap(([key, part]) =>
  catalogUrls(original.value[key]).map(url => ({ url, part }))))
</script>

<style scoped>
.catalog-review {
  padding: 18px;
  color: var(--el-text-color-primary);
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
}
.genus-alert { margin-top: 12px; }
.catalog-review:not(.compact) { margin-bottom: 18px; }
.catalog-heading { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px; }
h3, h4 { font-size: 15px; margin: 0; color: var(--el-text-color-primary); }
p { margin: 7px 0 0; font-size: 13px; line-height: 1.6; color: var(--el-text-color-secondary); overflow-wrap: anywhere; }
.comparison { margin-top: 14px; font-size: 14px; }
.comparison-row { display: grid; grid-template-columns: minmax(88px, 17%) minmax(0, 1fr); border-bottom: 1px solid var(--el-border-color-lighter); }
.update .comparison-row { grid-template-columns: minmax(80px, 17%) repeat(2, minmax(0, 1fr)); }
.comparison-row span { white-space: pre-wrap; overflow-wrap: anywhere; padding: 10px; line-height: 1.6; }
.comparison-row span:first-child, .before { color: var(--el-text-color-regular); }
.header { background: var(--el-fill-color-light); font-weight: 600; }
.changed .after { background: var(--el-color-success-light-9); color: var(--el-text-color-primary); font-weight: 600; }
.photo-block { margin-top: 18px; }
.photos { display: grid; grid-template-columns: repeat(auto-fill, minmax(118px, 1fr)); gap: 10px; margin-top: 12px; }
figure { background: var(--el-fill-color-light); border-radius: 8px; margin: 0; overflow: hidden; }
figure .el-image { display: block; width: 100%; height: 126px; }
figcaption { text-align: center; color: var(--el-text-color-regular); padding: 5px; font-size: 12px; }
.image-error { padding: 10px; color: var(--el-color-danger); font-size: 12px; }
summary { color: var(--el-color-primary); cursor: pointer; }
.review-note { margin-top: 14px; }
.compact { max-height: 39vh; overflow: auto; padding: 12px; margin-bottom: 12px; }
@media (max-width: 530px) {
  .catalog-review { padding: 10px; }
  .comparison-row span { padding: 8px 4px; font-size: 12px; }
  .update .comparison-row { grid-template-columns: 60px repeat(2, minmax(0, 1fr)); }
}
</style>
