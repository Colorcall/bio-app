<template>
  <view class="page-root field-page">
    <!-- 顶部动态背景 Banner -->
    <view class="top-bar">
      <view class="top-content">
        <text class="field-kicker">PLANT SURVEY / 植物监测</text>
        <text class="top-title">{{ getTypeName(monitorType) }} — {{ isEdit ? '编辑记录' : '野外录入' }}</text>
        <text class="top-sub">{{ isEdit ? '修改已有监测数据，保持数据准确性' : '请先选择样方，随后填写物种监测数据' }}</text>
      </view>
    </view>

    <view class="form-scroll">
      <view v-if="availableDraft" class="draft-notice">
        <view><text>发现一份本地草稿</text><text class="field-caption">{{ formatFieldDate(availableDraft.updatedAt) }} 保存</text></view>
        <button @click="restoreDraft">继续填写</button>
      </view>
      <view v-if="savedAt" class="saved-hint">草稿已保存于 {{ formatFieldDate(savedAt) }}，仅保存在当前设备。</view>
      <!-- 第一部分：选择样方 -->
      <view class="section card-panel glass-card">
        <view class="section-header-box">
          <text class="section-step">01</text>
          <text class="section-title">选择样方</text>
        </view>
        <view class="quadrat-selector">
          <text v-if="referenceDate" class="field-caption">离线样方 · {{ new Date(referenceDate).toLocaleDateString() }}</text>
          <view v-if="quadratLoading" class="loading-hint">
            <text class="loading-spinner">✨</text>
            <text>正在检索样方列表...</text>
          </view>
          <view v-else-if="quadratError" class="field-error" @click="fetchQuadrats">{{ quadratError }} · 点击重试</view>
          <view v-else-if="quadratOptions.length === 0" class="loading-hint empty-hint-box">
            <text>暂无{{ getTypeName(monitorType) }}样方，请先在样地管理中创建</text>
          </view>
          <view v-else class="quad-options">
            <input class="quadrat-search styled-input" v-model="quadratQuery" placeholder="搜索样方名称或编号" />
            <view
              class="quad-opt"
              :class="{ selected: selectedQuadrat && selectedQuadrat.id === q.id }"
              v-for="q in filteredQuadrats"
              :key="q.id"
              @click="selectQuadrat(q)"
            >
              <view class="q-content">
                <text class="q-name">{{ q.name }}</text>
                <text class="q-code">{{ q.code }}</text>
              </view>
              <view class="q-size-tag">
                <text>{{ q.length }}×{{ q.width }}m</text>
              </view>
            </view>
          </view>
        </view>
      </view>

      <!-- 第二部分：基础信息 -->
      <view class="section card-panel glass-card" v-if="selectedQuadrat">
        <view class="section-header-box">
          <text class="section-step">02</text>
          <text class="section-title">基础信息</text>
        </view>

        <view class="readonly-info">
          <view class="ro-item"><text class="ro-label">样方编号</text><text class="ro-val">{{ selectedQuadrat.code }}</text></view>
          <view class="ro-item"><text class="ro-label">样方大小</text><text class="ro-val">{{ selectedQuadrat.length }}×{{ selectedQuadrat.width }}m</text></view>
          <view class="ro-item"><text class="ro-label">样方面积</text><text class="ro-val">{{ selectedQuadrat.area || (selectedQuadrat.length * selectedQuadrat.width) }} ㎡</text></view>
        </view>

        <view class="form-item">
          <text class="form-label">监测时间 <text class="required">*</text></text>
          <picker mode="date" :value="form.monitorDate" @change="onDateChange">
            <view class="styled-input picker-input">
              <text :class="{'placeholder-text': !form.monitorDate}">{{ form.monitorDate || '请选择监测日期' }}</text>
              <text class="picker-arrow">▼</text>
            </view>
          </picker>
          <text v-if="showErrors && !form.monitorDate" class="validation-hint">请选择监测日期</text>
        </view>

        <view class="form-item">
          <text class="form-label">调查人员 <text class="required">*</text></text>
          <!-- 重要修改：不再用外层view包input，而是直接将样式给input -->
          <input class="styled-input" v-model="form.monitorUser" placeholder="如：张三, 李四" placeholder-class="input-placeholder" />
          <text v-if="showErrors && !form.monitorUser.trim()" class="validation-hint">请填写调查人员</text>
        </view>

        <view class="form-item">
          <text class="form-label">天气情况</text>
          <view class="weather-picker">
            <view class="w-opt" :class="{ active: form.weather === w }" v-for="w in weathers" :key="w" @click="form.weather = w">{{ w }}</view>
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">记录备注</text>
          <textarea class="styled-textarea" v-model="form.remark" placeholder="添加备注信息..." placeholder-class="input-placeholder" />
        </view>

        <view class="form-item">
          <text class="form-label">样方现场照片</text>
          <view v-if="form.samplePhoto" class="photo-preview-wrap">
            <image class="photo-preview" :src="form.samplePhoto" mode="aspectFill" @click="previewPhoto" />
            <view class="photo-actions">
              <view class="photo-action replace" @click="choosePhoto">重新拍摄/选择</view>
              <view class="photo-action remove" @click="removePhoto">删除照片</view>
            </view>
          </view>
          <view v-else class="photo-picker" @click="choosePhoto">
            <uni-icons type="camera" size="30" color="#477653" />
            <text class="photo-picker-title">拍摄或选择样方照片</text>
            <text class="photo-picker-tip">提交时上传；保存草稿会保留当前照片</text>
          </view>
        </view>
      </view>

      <!-- 第三部分：物种数据录入 -->
      <view class="section card-panel glass-card" v-if="selectedQuadrat">
        <view class="section-header-box row-between">
          <view style="display:flex; align-items:center;">
            <text class="section-step">03</text>
            <text class="section-title">物种数据 <text class="count-badge">{{ speciesList.length }}</text></text>
          </view>
          <view class="add-species-btn glass-btn-small" @click="addSpecies">
            <text class="btn-icon">＋</text>
            <text>添加物种</text>
          </view>
        </view>

        <view v-if="speciesList.length === 0" class="empty-species-box">
          <text class="empty-hint">请点击右上方按钮添加调查到的植物物种</text>
        </view>

        <view class="species-card" v-for="(sp, idx) in speciesList" :key="idx">
          <view class="sp-card-header">
            <text class="sp-num">物种 #{{ idx + 1 }}</text>
            <view class="sp-del-btn" @click="removeSpecies(idx)">
              <text>✕ 移除</text>
            </view>
          </view>

            <view class="catalog-actions">
              <button size="mini" @click="speciesTarget = sp">从植物名录选择</button>
              <text v-if="sp.plantId" @click="sp.plantId = null">解除名录关联</text>
            </view>
          <!-- 通用：名称 -->
          <view class="sp-form-grid">
            <view class="sp-form-item full">
              <text class="sp-label">中文名 <text class="required">*</text></text>
              <!-- 重要修改：移除不必要的嵌套结构，直接样式应用到input本身 -->
              <input class="sp-input" v-model="sp.plantNameCn" :disabled="!!sp.plantId" placeholder="输入物种中文名" placeholder-class="input-placeholder" />
              <text v-if="showErrors && !sp.plantNameCn.trim()" class="validation-hint">请填写物种中文名</text>
            </view>
            <view class="sp-form-item full">
              <text class="sp-label">拉丁学名</text>
              <input class="sp-input" v-model="sp.plantNameLat" :disabled="!!sp.plantId" placeholder="输入物种拉丁名" placeholder-class="input-placeholder" />
            </view>
          </view>

          <!-- 乔木层指标 -->
          <view class="sp-form-grid" v-if="monitorType === 1">
            <view class="sp-form-item"><text class="sp-label">株数</text><input class="sp-input" type="number" v-model="sp.count" placeholder="株" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">胸径(cm)</text><input class="sp-input" type="digit" v-model="sp.dbh" placeholder="DBH" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">树高(m)</text><input class="sp-input" type="digit" v-model="sp.height" placeholder="H" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">枝下高(m)</text><input class="sp-input" type="digit" v-model="sp.branchHeight" placeholder="Hsub" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">冠幅长(m)</text><input class="sp-input" type="digit" v-model="sp.crownLength" placeholder="L" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">冠幅宽(m)</text><input class="sp-input" type="digit" v-model="sp.crownWidth" placeholder="W" placeholder-class="input-placeholder"/></view>
          </view>

          <!-- 灌木层指标 -->
          <view class="sp-form-grid" v-if="monitorType === 2">
            <view class="sp-form-item"><text class="sp-label">株丛数</text><input class="sp-input" type="number" v-model="sp.clusterCount" placeholder="丛" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">最大基径(cm)</text><input class="sp-input" type="digit" v-model="sp.maxBaseDiameter" placeholder="MaxD" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">平均基径(cm)</text><input class="sp-input" type="digit" v-model="sp.avgBaseDiameter" placeholder="AvgD" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">盖度(%)</text><input class="sp-input" type="number" v-model="sp.coverage" placeholder="0-100" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">最大高(m)</text><input class="sp-input" type="digit" v-model="sp.maxHeight" placeholder="MaxH" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">平均高(m)</text><input class="sp-input" type="digit" v-model="sp.avgHeight" placeholder="AvgH" placeholder-class="input-placeholder"/></view>
          </view>

          <!-- 草本层指标 -->
          <view class="sp-form-grid" v-if="monitorType === 3">
            <view class="sp-form-item"><text class="sp-label">密度(株/㎡)</text><input class="sp-input" type="digit" v-model="sp.density" placeholder="D" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">盖度(%)</text><input class="sp-input" type="number" v-model="sp.coverage" placeholder="0-100" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">多度(%)</text><input class="sp-input" type="digit" v-model="sp.abundance" placeholder="Abd" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">最大高(m)</text><input class="sp-input" type="digit" v-model="sp.maxHeight" placeholder="MaxH" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">平均高(m)</text><input class="sp-input" type="digit" v-model="sp.avgHeight" placeholder="AvgH" placeholder-class="input-placeholder"/></view>
          </view>

          <!-- 通用：物候/备注 -->
          <view class="sp-form-grid">
            <view class="sp-form-item"><text class="sp-label">物候</text><input class="sp-input" v-model="sp.phenology" placeholder="如：花期" placeholder-class="input-placeholder"/></view>
            <view class="sp-form-item"><text class="sp-label">备注</text><input class="sp-input" v-model="sp.remark" placeholder="备注" placeholder-class="input-placeholder"/></view>
          </view>
        </view>
      </view>

      <!-- 提交 -->
      <view class="submit-area">
        <button class="draft-btn" @click="saveDraft" :loading="savingDraft" :disabled="savingDraft || submitting || completed">保存草稿</button>
        <button class="submit-btn" hover-class="btn-hover" @click="handleSubmit" :loading="submitting" :disabled="submitting || savingDraft || completed">
          {{ isEdit ? '保存修改' : '提交审核' }}
        </button>
      </view>

      <view style="height: 80rpx;"></view>
    </view>
    <SurveySpeciesPicker v-if="speciesTarget" kind="plant" @select="selectSpecies" @close="speciesTarget = null" />
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted, onBeforeUnmount, computed } from 'vue';
import { onBackPress } from '@dcloudio/uni-app';
import { readPlantDraft, savePlantDraft, removePlantDraft, type PlantDraft } from '@/utils/plant-draft';
import { formatFieldDate } from '@/utils/field-date';
import { request } from '@/utils/request';
import { plantMonitorApi } from '@/api/plant/monitor';
import { fileApi } from '@/api/infra/file';
import { checkOnline, newSubmissionId, notifyReviewSaved, saveForReview } from '@/utils/offline';
import { accountScope, assertAccountScope } from '@/utils/account-scope';
import { referenceForSurvey, type SpeciesOption } from '@/utils/offline-reference';
import SurveySpeciesPicker from '@/components/SurveySpeciesPicker.vue';

export default defineComponent({
  name: 'PlantRecord',
  components: { SurveySpeciesPicker },
  setup() {
    const monitorType = ref(1);
    const owner = accountScope();
    const clientRecordId = ref(newSubmissionId());
    const speciesTarget = ref<any>(null);
    const selectSpecies = (item: SpeciesOption) => {
      if (!speciesTarget.value) return;
      Object.assign(speciesTarget.value, {
        plantId: item.id, plantNameCn: item.chineseName, plantNameLat: item.speciesNameLatin
      });
      speciesTarget.value = null;
    };
    const referenceDate = ref(0);
    const editId = ref<number | null>(null);
    const isEdit = ref(false);
    const submitting = ref(false);
    const quadratLoading = ref(false);
    const quadratOptions = ref<any[]>([]);
    const quadratQuery = ref(''), quadratError = ref('');
    const filteredQuadrats = computed(() => quadratOptions.value.filter(q => `${q.name} ${q.code} ${q.siteName}`.toLowerCase().includes(quadratQuery.value.trim().toLowerCase())));
    const selectedQuadrat = ref<any>(null);
    const weathers = ['晴', '多云', '阴', '小雨', '大雨', '雪'];

    const form = ref({
      monitorDate: '', monitorUser: '', weather: '', remark: '', samplePhoto: ''
    });

    const speciesList = ref<any[]>([]);
    const availableDraft = ref<PlantDraft | null>(null);
    const savingDraft = ref(false), savedAt = ref(0), showErrors = ref(false), completed = ref(false);
    const baseline = ref('');
    const snapshot = () => JSON.stringify([selectedQuadrat.value, form.value, speciesList.value]);
    let allowLeave = false;
    const restoredPhotoUrls: string[] = [];
    const saveDraft = async () => {
      if (savingDraft.value || submitting.value || completed.value) return;
      if (!baseline.value) { uni.showToast({ title: '页面数据仍在加载，请稍后保存', icon: 'none' }); return; }
      if (availableDraft.value) {
        const answer = await new Promise<boolean>(resolve => uni.showModal({ title: '覆盖原有草稿？', content: '当前填写内容将替换这份草稿。也可以取消后选择「继续填写」恢复原稿。', success: result => resolve(!!result.confirm), fail: () => resolve(false) }));
        if (!answer) return;
      }
      savingDraft.value = true;
      const savedSnapshot = snapshot();
      try {
        assertAccountScope(owner);
        const draft = await savePlantDraft({ clientRecordId: clientRecordId.value, type: monitorType.value, editId: editId.value, form: form.value, quadrat: selectedQuadrat.value, species: speciesList.value });
        savedAt.value = draft.updatedAt; availableDraft.value = null; baseline.value = savedSnapshot;
        uni.showToast({ title: '草稿已保存在本机', icon: 'success' });
      } catch (error: any) { uni.showToast({ title: error?.message || '草稿保存失败，请检查存储空间', icon: 'none' }); }
      finally { savingDraft.value = false; }
    };
    const restoreDraft = async () => {
      const draft = availableDraft.value;
      if (!draft) return;
      if (baseline.value && baseline.value !== snapshot()) {
        const answer = await new Promise<boolean>(resolve => uni.showModal({ title: '恢复已保存草稿？', content: '当前未保存的修改将被草稿替换。', success: result => resolve(!!result.confirm), fail: () => resolve(false) }));
        if (!answer) return;
      }
      try {
        assertAccountScope(owner);
        const restored = { ...form.value, ...draft.form };
        // #ifdef H5
        if (restored.samplePhoto?.startsWith('data:')) {
          const photo = await (await fetch(restored.samplePhoto)).blob();
          restored.samplePhoto = URL.createObjectURL(photo); restoredPhotoUrls.push(restored.samplePhoto);
        }
        // #endif
        assertAccountScope(owner);
        if (draft.clientRecordId) clientRecordId.value = draft.clientRecordId;
        form.value = restored; selectedQuadrat.value = draft.quadrat; speciesList.value = draft.species;
        savedAt.value = draft.updatedAt; availableDraft.value = null; baseline.value = snapshot();
      } catch { uni.showToast({ title: '草稿恢复失败，原草稿仍保留', icon: 'none' }); }
    };
    onBackPress(() => {
      if (allowLeave || !baseline.value || baseline.value === snapshot()) return false;
      uni.showModal({ title: '还有未保存的内容', content: '离开会丢失本次未保存的修改。建议先取消返回并保存草稿。', confirmText: '离开', cancelText: '继续填写', success: result => { if (result.confirm) { allowLeave = true; uni.navigateBack(); } } });
      return true;
    });
    onBeforeUnmount(() => {
      // #ifdef H5
      restoredPhotoUrls.forEach(url => URL.revokeObjectURL(url));
      // #endif
    });

    const typeTitleMap: Record<number, string> = {
      1: '乔木层',
      2: '灌木层',
      3: '草本层'
    };

    const getTypeName = (type: number) => (typeTitleMap[type] || '植物');

    const topBarStyle = computed(() => {
      let bgUrl = '';
      if (monitorType.value === 1) {
        bgUrl = '/static/images/tree_bg.png'; // 乔木（森林）
      } else if (monitorType.value === 2) {
        bgUrl = '/static/images/shrub_bg.png'; // 灌木（林间小道）
      } else {
        bgUrl = '/static/images/herb_bg.png'; // 草本（草地）
      }
      return `background-image: url('${bgUrl}');`;
    });

    const onDateChange = (e: any) => {
      form.value.monitorDate = e.detail.value;
    };

    // 加载所有匹配当前监测类型的样方
    const fetchQuadrats = async () => {
      quadratLoading.value = true;
      quadratError.value = '';
      try {
        const plots = await referenceForSurvey('plots');
        assertAccountScope(owner);
        quadratOptions.value = plots.data.quadrats.filter(q => Number(q.type) === monitorType.value);
        referenceDate.value = plots.savedAt;
      } catch (e: any) {
        quadratError.value = e?.message || '样方加载失败，请联网下载离线资料';
      } finally {
        quadratLoading.value = false;
      }
    };

    // 编辑模式：加载已有记录
    const loadExistingRecord = async (id: number) => {
      try {
        const detail = await request.get('/plant/monitor-record/detail', { id });
        if (!detail) return;

        // 回填基础信息
        if (detail.monitorTime) {
          form.value.monitorDate = formatFieldDate(detail.monitorTime, true);
        }
        form.value.monitorUser = detail.monitorUser || '';
        form.value.weather = detail.weather || '';
        form.value.remark = detail.remark || '';
        form.value.samplePhoto = detail.samplePhoto || '';

        // 等样方列表加载完后自动选中
        const waitAndSelect = () => {
          if (quadratLoading.value) {
            setTimeout(waitAndSelect, 200);
            return;
          }
          if (detail.quadratId) {
            const matched = quadratOptions.value.find((q: any) => q.id === detail.quadratId);
            if (matched) {
              selectedQuadrat.value = matched;
            } else {
              // 样方不在列表中，构造虚拟对象
              selectedQuadrat.value = {
                id: detail.quadratId, name: detail.quadratName || '',
                code: detail.quadratCode || '', length: 0, width: 0, area: 0,
                siteId: detail.siteId, siteName: '', siteCode: '',
                placeName: detail.placeName || '', placeCode: detail.placeCode || ''
              };
            }
          }
        };
        waitAndSelect();

        // 回填物种数据
        if (detail.speciesData && Array.isArray(detail.speciesData) && detail.speciesData.length > 0) {
          speciesList.value = detail.speciesData.map((sp: any) => ({
            id: sp.id || null,
            plantId: sp.plantId || null,
            plantNameCn: sp.plantNameCn || '',
            plantNameLat: sp.plantNameLat || '',
            phenology: sp.phenology || '',
            remark: sp.remark || '',
            count: sp.count != null ? String(sp.count) : '',
            dbh: sp.dbh != null ? String(sp.dbh) : '',
            height: sp.height != null ? String(sp.height) : '',
            branchHeight: sp.branchHeight != null ? String(sp.branchHeight) : '',
            crownLength: sp.crownLength != null ? String(sp.crownLength) : '',
            crownWidth: sp.crownWidth != null ? String(sp.crownWidth) : '',
            clusterCount: sp.clusterCount != null ? String(sp.clusterCount) : '',
            maxBaseDiameter: sp.maxBaseDiameter != null ? String(sp.maxBaseDiameter) : '',
            avgBaseDiameter: sp.avgBaseDiameter != null ? String(sp.avgBaseDiameter) : '',
            coverage: sp.coverage != null ? String(sp.coverage) : '',
            maxHeight: sp.maxHeight != null ? String(sp.maxHeight) : '',
            avgHeight: sp.avgHeight != null ? String(sp.avgHeight) : '',
            density: sp.density != null ? String(sp.density) : '',
            abundance: sp.abundance != null ? String(sp.abundance) : '',
          }));
        }
      } catch (e) {
        console.error('加载记录详情失败', e);
        uni.showToast({ title: '加载记录失败', icon: 'none' });
      }
    };

    const selectQuadrat = (q: any) => {
      selectedQuadrat.value = q;
      if (speciesList.value.length === 0) addSpecies();
    };

    const addSpecies = () => {
      const row: any = { plantNameCn: '', plantNameLat: '', phenology: '', remark: '' };
      if (monitorType.value === 1) {
        Object.assign(row, { count: '', dbh: '', height: '', branchHeight: '', crownLength: '', crownWidth: '' });
      } else if (monitorType.value === 2) {
        Object.assign(row, { clusterCount: '', maxBaseDiameter: '', avgBaseDiameter: '', coverage: '', maxHeight: '', avgHeight: '' });
      } else {
        Object.assign(row, { density: '', coverage: '', abundance: '', maxHeight: '', avgHeight: '' });
      }
      speciesList.value.push(row);
    };

    const removeSpecies = (idx: number) => {
      speciesList.value.splice(idx, 1);
    };

    const keepPhotoLocally = (tempFilePath: string): Promise<string> => {
      // H5 使用浏览器临时地址；原生 App / 小程序尽量转为可跨页面保留的本地文件。
      // #ifdef H5
      return Promise.resolve(tempFilePath);
      // #endif
      // #ifndef H5
      if (typeof uni.saveFile !== 'function') return Promise.resolve(tempFilePath);
      return new Promise((resolve) => {
        uni.saveFile({
          tempFilePath,
          success: (result: any) => resolve(result.savedFilePath || tempFilePath),
          fail: () => resolve(tempFilePath)
        });
      });
      // #endif
    };

    const choosePhoto = () => {
      uni.chooseImage({
        count: 1,
        sizeType: ['compressed'],
        sourceType: ['camera', 'album'],
        success: async (result: any) => {
          const tempFilePath = result.tempFilePaths?.[0];
          if (!tempFilePath) return;
          form.value.samplePhoto = await keepPhotoLocally(tempFilePath);
        },
        fail: (error: any) => {
          if (!String(error?.errMsg || '').includes('cancel')) {
            uni.showToast({ title: '无法读取照片，请检查相机和相册权限', icon: 'none' });
          }
        }
      });
    };

    const previewPhoto = () => {
      if (!form.value.samplePhoto) return;
      uni.previewImage({ current: form.value.samplePhoto, urls: [form.value.samplePhoto] });
    };

    const removePhoto = () => {
      form.value.samplePhoto = '';
    };

    const isLocalPhoto = (path: any): path is string => {
      if (!path || typeof path !== 'string') return false;
      return path.startsWith('http://tmp') || path.startsWith('file://')
        || path.startsWith('wxfile://') || path.startsWith('blob:') || path.startsWith('data:')
        || path.startsWith('_doc/') || path.startsWith('content://');
    };

    const uploadPhotoIfNeeded = async (payload: any) => {
      if (isLocalPhoto(payload.samplePhoto)) {
        payload.samplePhoto = await fileApi.uploadFile(payload.samplePhoto);
      }
    };

    const buildSpeciesPayload = () => {
      const filled = (value: any) => value !== '' && value !== null && value !== undefined;
      return speciesList.value.map((s: any) => {
        const item: any = {
          plantNameCn: s.plantNameCn, plantNameLat: s.plantNameLat || '',
          phenology: s.phenology || '', remark: s.remark || ''
        };
        if (s.plantId) item.plantId = Number(s.plantId);
        if (s.id) item.id = s.id; // 编辑模式保留物种行ID
        if (monitorType.value === 1) {
          if (filled(s.count)) item.count = parseInt(s.count);
          if (filled(s.dbh)) item.dbh = parseFloat(s.dbh);
          if (filled(s.height)) item.height = parseFloat(s.height);
          if (filled(s.branchHeight)) item.branchHeight = parseFloat(s.branchHeight);
          if (filled(s.crownLength)) item.crownLength = parseFloat(s.crownLength);
          if (filled(s.crownWidth)) item.crownWidth = parseFloat(s.crownWidth);
        } else if (monitorType.value === 2) {
          if (filled(s.clusterCount)) item.clusterCount = parseInt(s.clusterCount);
          if (filled(s.maxBaseDiameter)) item.maxBaseDiameter = parseFloat(s.maxBaseDiameter);
          if (filled(s.avgBaseDiameter)) item.avgBaseDiameter = parseFloat(s.avgBaseDiameter);
          if (filled(s.coverage)) item.coverage = parseFloat(s.coverage);
          if (filled(s.maxHeight)) item.maxHeight = parseFloat(s.maxHeight);
          if (filled(s.avgHeight)) item.avgHeight = parseFloat(s.avgHeight);
        } else {
          if (filled(s.density)) item.density = parseFloat(s.density);
          if (filled(s.coverage)) item.coverage = parseFloat(s.coverage);
          if (filled(s.abundance)) item.abundance = parseFloat(s.abundance);
          if (filled(s.maxHeight)) item.maxHeight = parseFloat(s.maxHeight);
          if (filled(s.avgHeight)) item.avgHeight = parseFloat(s.avgHeight);
        }
        return item;
      });
    };

    const handleSubmit = async () => {
      if (submitting.value || savingDraft.value || completed.value) return;
      showErrors.value = true;
      if (!selectedQuadrat.value) {
        uni.showToast({ title: '请先选择样方', icon: 'none' }); return;
      }
      if (!form.value.monitorDate) {
        uni.showToast({ title: '请选择监测时间', icon: 'none' }); return;
      }
      if (!form.value.monitorUser.trim()) {
        uni.showToast({ title: '请填写调查人员', icon: 'none' }); return;
      }
      if (speciesList.value.length === 0 || speciesList.value.some(s => !s.plantNameCn.trim())) {
        uni.showToast({ title: '请填写至少一条物种数据的中文名', icon: 'none' }); return;
      }

      const q = selectedQuadrat.value;
      const mappedSpecies = buildSpeciesPayload();

      const payload: any = {
        siteId: q.siteId,
        quadratId: q.id,
        placeName: q.placeName || q.siteName,
        placeCode: q.placeCode || q.siteCode,
        quadratCode: q.code,
        quadratSize: `${q.length}×${q.width}`,
        plotArea: `${q.area || (q.length * q.width)}`,
        longitude: q.longitude ? String(q.longitude) : '',
        latitude: q.latitude ? String(q.latitude) : '',
        altitude: q.altitude ? String(q.altitude) : '',
        type: monitorType.value,
        monitorTime: form.value.monitorDate + ' 00:00:00',
        monitorUser: form.value.monitorUser,
        weather: form.value.weather,
        samplePhoto: form.value.samplePhoto || undefined,
        remark: form.value.remark,
        speciesData: mappedSpecies
      };

      submitting.value = true;
      try {
        assertAccountScope(owner);
        if (isEdit.value && editId.value) {
          const online = await checkOnline();
          if (!online) {
            uni.showToast({ title: '修改已有记录需要联网', icon: 'none' });
            return;
          }
          payload.id = editId.value;
          assertAccountScope(owner);
          await uploadPhotoIfNeeded(payload);
          assertAccountScope(owner);
          await plantMonitorApi.updateMonitorRecord(payload);
          uni.showToast({ title: '更新成功！', icon: 'success' });
        } else {
          notifyReviewSaved(await saveForReview({
            module: 'plant', apiType: 'monitor-record',
            title: `${getTypeName(monitorType.value)}监测`,
            subtitle: `${q.siteName || q.placeName || '未知样地'} | ${form.value.monitorDate}`,
            payload
          }, owner, clientRecordId.value));
        }
        completed.value = true; allowLeave = true; baseline.value = snapshot();
        try { if (!availableDraft.value && owner === accountScope()) removePlantDraft(monitorType.value, editId.value); } catch { /* Do not re-submit if storage cleanup fails. */ }
        setTimeout(() => { uni.navigateBack(); }, 1500);
      } catch (e: any) {
        console.error('提交失败详情:', e);
        uni.showToast({ title: e?.message || '提交失败', icon: 'none', duration: 3000 });
      } finally {
        submitting.value = false;
      }
    };

    onMounted(async () => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const opts = page?.$page?.options || page?.options || {};
      monitorType.value = parseInt(opts.type) || 1;

      // 检查编辑模式
      if (opts.id) {
        editId.value = parseInt(opts.id);
        isEdit.value = true;
      }

      await fetchQuadrats();

      // 编辑模式下加载已有数据
      if (isEdit.value && editId.value) {
        await loadExistingRecord(editId.value);
      }
      baseline.value = snapshot();
      try { availableDraft.value = readPlantDraft(monitorType.value, editId.value) || null; } catch { /* Corrupt storage must not prevent collecting. */ }
      if (opts.draft === '1') await restoreDraft();
    });

    return {
      availableDraft, savingDraft, savedAt, saveDraft, restoreDraft, showErrors, completed,
      speciesTarget, selectSpecies, referenceDate,
      quadratQuery, quadratError, filteredQuadrats, fetchQuadrats, formatFieldDate,
      monitorType, isEdit, submitting, quadratLoading, quadratOptions, selectedQuadrat, topBarStyle,
      form, speciesList, weathers, getTypeName, onDateChange, selectQuadrat,
      addSpecies, removeSpecies, choosePhoto, previewPhoto, removePhoto, handleSubmit
    };
  }
});
</script>

<style scoped>
.catalog-actions { display: flex; gap: 16rpx; align-items: center; margin-bottom: 16rpx; }
.catalog-actions button { margin: 0; color: #286142; }
.catalog-actions text { color: #686048; font-size: 23rpx; }

.page-root { 
  min-height: 100vh; 
  background: #f7fbfa; 
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
}

/* 顶部 Banner */
.top-bar { 
  position: relative;
  height: 320rpx;
  background-size: cover;
  background-position: center;
  border-radius: 0 0 48rpx 48rpx;
  box-shadow: 0 10rpx 30rpx rgba(0,0,0,0.1);
  overflow: hidden;
}

.top-overlay {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.7) 100%);
  z-index: 1;
}

.top-content {
  position: relative;
  z-index: 2;
  padding: 80rpx 40rpx 0;
}

.top-title { 
  font-size: 44rpx; 
  font-weight: 800; 
  color: #fff; 
  display: block; 
  text-shadow: 0 4rpx 12rpx rgba(0,0,0,0.2);
}

.top-sub { 
  font-size: 24rpx; 
  color: rgba(255,255,255,0.9); 
  margin-top: 16rpx; 
  display: block; 
  font-weight: 500;
  line-height: 1.5;
}

/* 表单容器 */
.form-scroll { 
  padding: 0 30rpx 40rpx; 
  margin-top: -60rpx;
  position: relative;
  z-index: 10;
}

/* 卡片基类 */
.card-panel {
  background: #ffffff;
  border-radius: 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(0, 0, 0, 0.05);
  margin-bottom: 30rpx;
  padding: 30rpx;
  border: 1px solid rgba(0,0,0,0.02);
}
.glass-card {
  background: rgba(255,255,255,0.95);
  backdrop-filter: blur(20px);
}

.section-header-box {
  display: flex;
  align-items: center;
  margin-bottom: 24rpx;
  border-bottom: 1px solid #f0f0f0;
  padding-bottom: 16rpx;
}
.row-between { justify-content: space-between; }
.section-icon { font-size: 32rpx; margin-right: 12rpx; }
.section-title { font-size: 30rpx; font-weight: 800; color: #1b5e20; }
.count-badge { background: #e8f5e9; color: #2e7d32; font-size: 20rpx; padding: 2rpx 12rpx; border-radius: 20rpx; margin-left: 10rpx;}

/* 样方选择 */
.quadrat-selector { width: 100%; }
.loading-hint { display: flex; flex-direction: column; align-items: center; padding: 60rpx 0; color: #7f8c8d; font-size: 26rpx; }
.loading-spinner { font-size: 40rpx; animation: spin 2s linear infinite; margin-bottom: 12rpx;}
@keyframes spin { 100% { transform: rotate(360deg); } }

.empty-hint-box { padding: 40rpx; background: #f8f9fa; border-radius: 16rpx; text-align: center; }

.quad-options { display: flex; flex-wrap: wrap; gap: 20rpx; }
.quad-opt { 
  background: #f8f9fa; 
  border: 2rpx solid #e0e0e0; 
  border-radius: 16rpx; 
  padding: 20rpx; 
  width: calc(50% - 10rpx);
  box-sizing: border-box;
  position: relative;
  transition: all 0.2s ease;
}
.quad-opt.selected { 
  background: #e8f5e9; 
  border-color: #4caf50; 
  box-shadow: 0 4rpx 12rpx rgba(76, 175, 80, 0.15);
}
.q-content { display: flex; flex-direction: column;}
.q-name { font-size: 28rpx; font-weight: 700; color: #2c3e50; margin-bottom: 4rpx; }
.q-code { font-size: 22rpx; color: #7f8c8d; }
.q-size-tag { 
  position: absolute;
  top: 20rpx;
  right: 20rpx;
  background: rgba(46, 125, 50, 0.1);
  color: #2e7d32;
  font-size: 18rpx;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
  font-weight: 600;
}

/* 基础信息只读展示区 */
.readonly-info { 
  background: #f0f4f8; 
  border-radius: 16rpx; 
  padding: 24rpx; 
  margin-bottom: 30rpx; 
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}
.ro-item { display: flex; justify-content: space-between; align-items: center; }
.ro-label { font-size: 24rpx; color: #546e7a; font-weight: 500;}
.ro-val { font-size: 26rpx; color: #1c2833; font-weight: 700; }

/* 表单输入框重构：解决点击无响应问题 */
.form-item { margin-bottom: 30rpx; }
.form-label { font-size: 26rpx; color: #34495e; margin-bottom: 12rpx; display: block; font-weight: 600; }
.required { color: #e53935; margin-left: 4rpx;}

/* 重点：将高度、padding直接加在 input 元素上，防止点击外层 wrapper 无效 */
.styled-input {
  width: 100%;
  height: 88rpx;
  line-height: 88rpx;
  background: #f8f9fa;
  border: 1px solid #e0e0e0;
  border-radius: 16rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #2c3e50;
  box-sizing: border-box;
  transition: all 0.3s;
}
.styled-input:focus { border-color: #4caf50; background: #fff; box-shadow: 0 0 0 4rpx rgba(76,175,80,0.1); }
.input-placeholder { color: #bdc3c7; font-size: 28rpx; }

.picker-input { display: flex; justify-content: space-between; align-items: center; }
.placeholder-text { color: #bdc3c7; }
.picker-arrow { color: #95a5a6; font-size: 24rpx;}

.styled-textarea {
  width: 100%;
  height: 180rpx;
  background: #f8f9fa;
  border: 1px solid #e0e0e0;
  border-radius: 16rpx;
  padding: 24rpx;
  font-size: 28rpx;
  color: #2c3e50;
  box-sizing: border-box;
}

/* 样方现场照片 */
.photo-picker {
  min-height: 220rpx;
  border: 2rpx dashed #9bc7a7;
  border-radius: 20rpx;
  background: #f3faf5;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 30rpx;
  box-sizing: border-box;
}
.photo-picker-icon { font-size: 54rpx; margin-bottom: 12rpx; }
.photo-picker-title { color: #246b39; font-size: 28rpx; font-weight: 700; }
.photo-picker-tip { color: #82918a; font-size: 22rpx; margin-top: 10rpx; text-align: center; line-height: 1.5; }
.photo-preview-wrap { overflow: hidden; border: 1rpx solid #dfe9e2; border-radius: 20rpx; background: #f8faf9; }
.photo-preview { display: block; width: 100%; height: 360rpx; background: #edf2ef; }
.photo-actions { display: flex; border-top: 1rpx solid #e5ece7; }
.photo-action { flex: 1; padding: 22rpx 10rpx; text-align: center; font-size: 24rpx; font-weight: 700; }
.photo-action.replace { color: #2e7d32; }
.photo-action.remove { color: #c62828; border-left: 1rpx solid #e5ece7; }

/* 天气选择 */
.weather-picker { display: flex; flex-wrap: wrap; gap: 16rpx; }
.w-opt { 
  background: #f8f9fa; 
  border: 1px solid #e0e0e0; 
  border-radius: 12rpx; 
  padding: 12rpx 28rpx; 
  font-size: 26rpx; 
  color: #546e7a; 
  transition: all 0.2s;
}
.w-opt.active { background: #e8f5e9; color: #1b5e20; border-color: #4caf50; font-weight: 700; }

/* 按钮样式 */
.glass-btn-small {
  display: flex;
  align-items: center;
  background: #e8f5e9;
  color: #2e7d32;
  padding: 10rpx 24rpx;
  border-radius: 40rpx;
  font-size: 24rpx;
  font-weight: 600;
  border: 1px solid #c8e6c9;
}
.btn-icon { margin-right: 8rpx; font-size: 28rpx; }

/* 物种卡片 */
.empty-species-box { text-align: center; padding: 40rpx; background: #f8f9fa; border-radius: 16rpx; margin-bottom: 20rpx;}
.species-card { 
  background: #fafcfb; 
  border: 1px solid #e0e0e0; 
  border-radius: 20rpx; 
  padding: 24rpx; 
  margin-bottom: 24rpx; 
}
.sp-card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20rpx; border-bottom: 1px dashed #e0e0e0; padding-bottom: 16rpx;}
.sp-num { font-size: 28rpx; font-weight: 800; color: #2e7d32; }
.sp-del-btn { background: #ffebee; color: #c62828; padding: 6rpx 16rpx; border-radius: 10rpx; font-size: 22rpx; font-weight: 600;}

.sp-form-grid { display: flex; flex-wrap: wrap; gap: 16rpx; margin-bottom: 16rpx; }
.sp-form-item { flex: 1; min-width: 45%; }
.sp-form-item.full { min-width: 100%; flex-basis: 100%; }
.sp-label { font-size: 22rpx; color: #546e7a; display: block; margin-bottom: 8rpx; font-weight: 600;}

/* 物种输入的直接样式 */
.sp-input { 
  width: 100%;
  height: 72rpx;
  line-height: 72rpx;
  background: #fff; 
  border: 1px solid #e0e0e0; 
  border-radius: 12rpx; 
  padding: 0 20rpx; 
  font-size: 26rpx;
  color: #2c3e50;
  box-sizing: border-box;
}
.sp-input:focus { border-color: #4caf50; box-shadow: 0 0 0 3rpx rgba(76,175,80,0.1); }

/* 提交区 */
.submit-area { margin-top: 40rpx; }
.submit-btn { 
  width: 100%; 
  height: 100rpx; 
  line-height: 100rpx; 
  border-radius: 50rpx; 
  color: #fff; 
  font-size: 32rpx; 
  font-weight: 800; 
  border: none; 
  box-shadow: 0 8rpx 24rpx rgba(0,0,0,0.15);
}
.btn-type-1 { background: linear-gradient(135deg, #c62828, #e53935); }
.btn-type-2 { background: linear-gradient(135deg, #e65100, #fb8c00); }
.btn-type-3 { background: linear-gradient(135deg, #2e7d32, #43a047); }
.btn-hover { opacity: 0.9; transform: scale(0.98); }
/* Field collection visual system */
.page-root { background: var(--field-bg); color: var(--field-ink); }
.top-bar { height: auto; border-radius: 0; box-shadow: none; background: transparent; }
.top-content { padding: 32rpx 30rpx 28rpx; }
.top-title { color: var(--field-ink); text-shadow: none; font-size: 40rpx; margin-top: 14rpx; font-weight: 700; }
.top-sub { color: var(--field-muted); font-size: 25rpx; }
.form-scroll { margin-top: 0; padding: 0 28rpx calc(150rpx + env(safe-area-inset-bottom)); }
.card-panel { border: 1px solid var(--field-border); border-radius: 22rpx; padding: 26rpx; box-shadow: none; margin-bottom: 24rpx; }
.glass-card { background: white; backdrop-filter: none; }
.section-title { color: var(--field-ink); font-weight: 700; }
.section-step { color: #738b64; background: #edf3e8; border-radius: 10rpx; padding: 6rpx 10rpx; font-size: 22rpx; margin-right: 14rpx; }
.quad-options { gap: 14rpx; max-height: 460rpx; overflow-y: auto; }
.quadrat-search { flex: 0 0 100%; }
.quad-opt { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; width: 100%; background: white; border-color: #e2e8de; }
.quad-opt.selected { background: #edf4e8; border-color: #7da876; box-shadow: none; }
.q-content { min-width: 0; }.q-name { overflow-wrap: anywhere; }.q-size-tag { position: static; flex-shrink: 0; font-size: 22rpx; }
.readonly-info { background: #f2f5ee; padding: 20rpx; }.ro-val { font-weight: 500; }
.styled-input,.styled-textarea,.sp-input { border-color: #dce4d8; border-radius: 12rpx; background: #fbfcf9; color: var(--field-ink); }
.sp-input { min-height: 84rpx; }.sp-label { font-size: 25rpx; }.input-placeholder,.placeholder-text { color: #899585; }
.w-opt { padding: 14rpx 24rpx; background: white; }.w-opt.active { border-color: #7da876; background: #edf4e8; color: var(--field-brand); }
.species-card { background: #fafbf7; border-color: #e2e8dc; padding: 20rpx; }.sp-del-btn { background: transparent; color: #a85c46; min-height: 56rpx; display: flex; align-items: center; }
.sp-form-grid { gap: 18rpx; }.sp-form-item { min-width: 0; flex-basis: calc(50% - 9rpx); }.glass-btn-small { border-radius: 12rpx; padding: 12rpx 18rpx; background: #edf4e8; border: 0; }
.photo-picker { background: #f6f9f2; border-color: #aebfa4; min-height: 190rpx; }.photo-picker-title { font-weight: 500; }.photo-action { font-weight: 500; }
.submit-area { position: fixed; bottom: 0; left: 0; right: 0; z-index: 50; margin: 0; padding: 18rpx 28rpx calc(18rpx + env(safe-area-inset-bottom)); background: white; border-top: 1px solid #e1e8df; display: flex; gap: 18rpx; }
.submit-btn,.draft-btn { margin: 0; border-radius: 14rpx; line-height: 88rpx; height: 88rpx; font-size: 28rpx; font-weight: 600; box-shadow: none; }
.submit-btn { flex: 1.4; background: var(--field-brand); }.draft-btn { flex: 1; color: var(--field-brand); background: #edf3e8; padding: 0 12rpx; }
.submit-btn::after,.draft-btn::after { border: 0; }.submit-btn[disabled],.draft-btn[disabled] { opacity: .55; }
.validation-hint { display: block; color: #ad4d36; font-size: 23rpx; margin-top: 10rpx; }
.draft-notice { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; padding: 22rpx; background: #eaf2e3; border-radius: 16rpx; font-size: 26rpx; margin-bottom: 24rpx; }.draft-notice text { display: block; }.draft-notice button { font-size: 24rpx; margin: 0; color: #27664b; background: white; line-height: 72rpx; flex-shrink: 0; }.draft-notice button::after { border: 0; }.saved-hint { font-size: 23rpx; color: #677c5f; padding: 0 4rpx 22rpx; }
</style>
