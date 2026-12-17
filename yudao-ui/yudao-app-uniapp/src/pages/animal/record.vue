<template>
  <view class="page-root">
    <view class="top-bar" :style="{ backgroundImage: `url(${bgImage})` }">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">{{ pageTitle }}采集</text>
        <text class="top-sub">调查方法: {{ methodName }}</text>
      </view>
    </view>

    <scroll-view scroll-y class="form-scroll">
      <view class="form-wrapper">
        <FieldStatus :work="work" :busy="!!rowBeingRecorded || savingDraft || submitting || fetchingLocation"
          :location="animalClass === 'nest' && method === 'observation'" :has-position="!!gpsDisplay"
          :reference="animalClass === 'nest' && method === 'observation' ? '鸟巢现场编号，登录后关联' : animalClass === 'epidemic' ? '巡护站点现场编号' : ''" @save="saveDraft" />
        
        <!-- ================= 主表：基础信息与环境参数 ================= -->
        <view class="section-card glass-card">
          <view class="section-header">
            <text class="section-icon">📄</text>
            <text>基本信息</text>
          </view>
          
          <view class="form-item" v-for="field in baseFields" :key="field.key">
            <text class="form-label">{{ field.label }} <text v-if="field.required" class="required">*</text></text>
            
            <button v-if="!work.trial && (field.key === 'species' || field.key === 'speciesName')" size="mini" class="catalog-pick" @click="speciesTarget = formData.base">从动物名录选择</button>
            <!-- 文本/数字输入 -->
            <view class="input-wrap" v-if="field.type === 'input' || field.type === 'number'">
              <FieldInput :type="field.type === 'number' ? 'digit' : 'text'" v-model="formData.base[field.key]" :placeholder="field.placeholder || '请输入'" />
            </view>
            
            <!-- 文本域 -->
            <view class="input-wrap textarea-wrap" v-if="field.type === 'textarea'">
              <FieldInput multiline v-model="formData.base[field.key]" :placeholder="field.placeholder || '请输入'" />
            </view>

            <!-- 日期时间 -->
            <view class="input-wrap date-wrap" v-if="field.type === 'date' || field.type === 'time'">
              <picker :mode="field.type" @change="setBasePickerValue(field, $event)">
                <view class="picker-value">{{ formData.base[field.key] || `选择${field.label}` }}</view>
              </picker>
            </view>

            <view class="input-wrap date-wrap" v-if="field.type === 'select'">
              <picker :range="optionLabels(field)" @change="setBaseSelectValue(field, $event)">
                <view class="picker-value">{{ selectedOptionLabel(field, formData.base[field.key]) || `请选择${field.label}` }}</view>
              </picker>
            </view>
            <text v-if="field.source && lookupDate" class="offline-entry">离线档案 · {{ formatFieldDate(lookupDate) }}</text>

            <view class="radio-group" v-if="field.type === 'radio'">
              <view
                class="radio-item"
                v-for="opt in field.options || []"
                :key="String(optionValue(opt))"
                :class="{ active: formData.base[field.key] === optionValue(opt) }"
                @click="formData.base[field.key] = optionValue(opt)"
              >
                {{ optionLabel(opt) }}
              </view>
            </view>
            
            <!-- 定位 -->
            <view class="gps-row" v-if="field.type === 'location'">
              <view class="input-wrap flex-1">
                <input :value="gpsDisplay?.lng?.toFixed(6) || ''" placeholder="经度" class="gps-input" disabled />
                <input :value="gpsDisplay?.lat?.toFixed(6) || ''" placeholder="纬度" class="gps-input" disabled />
              </view>
              <button class="gps-btn" @click="fetchGps">{{ fetchingLocation ? '取消' : gpsStatus || gpsDisplay ? '重定位' : '定位' }}</button>
            </view>
            <text v-if="field.type === 'location' && gpsInfo" class="location-info">{{ gpsInfo }}</text>
            <view v-if="field.type === 'location' && ['mammal','amphibian','reptile'].includes(animalClass)" class="gps-target"><text :class="{ active: !gpsEnd }" @click="!fetchingLocation && (gpsEnd = false)">填入起点</text><text :class="{ active: gpsEnd }" @click="!fetchingLocation && (gpsEnd = true)">填入终点</text></view>
            
            <!-- 附件图片 -->
            <view class="image-uploader" v-if="field.type === 'image'">
              <view class="upload-btn" @click="chooseImage">
                <text class="upload-icon">📷</text>
                <text class="upload-txt">拍照/传图</text>
              </view>
              <view class="image-preview" v-if="formData.base[field.key]">
                <image :src="formData.base[field.key]" mode="aspectFill"></image>
              </view>
            </view>
          </view>
        </view>

        <!-- ================= 子表：物种明细 ================= -->
        <view class="section-card glass-card mt-4" v-if="subTableConfig">
          <view class="section-header space-between">
            <view class="flex-row">
              <text class="section-icon">📑</text>
              <text>{{ subTableConfig.title }}</text>
            </view>
            <view class="badge">{{ formData.subTables.length }} 条记录</view>
          </view>
          
          <view class="sub-table-list">
            <view class="sub-record-card" v-for="(row, index) in formData.subTables" :key="index">
              <view class="sub-record-header">
                <text class="record-index">#{{ index + 1 }}</text>
                <text class="record-delete" @click="removeSubRow(index)">删除</text>
              </view>
              
              <button v-if="!work.trial && subTableConfig.fields.some(field => field.key === 'animalId')" size="mini" class="catalog-pick" @click="speciesTarget = row">从动物名录选择</button>
              <text v-if="linkedSpecies(row)" class="catalog-link" @click="row.animalId = ''">解除名录关联</text>
              <view class="form-item sub-form-item" v-for="field in subTableConfig.fields" :key="field.key">
                <text class="form-label sub-label">{{ field.label }} <text v-if="field.required" class="required">*</text></text>
                
                <view class="input-wrap sub-input-wrap" v-if="field.type === 'input' || field.type === 'number'">
                  <FieldInput :type="field.type === 'number' ? 'digit' : 'text'" :model-value="row[field.key]"
                    @update:model-value="setSubInput(row, field.key, $event)"
                    :disabled="linkedSpecies(row) && speciesIdentityFields.includes(field.key)" :placeholder="field.placeholder || '请输入'" />
                </view>

                <view class="input-wrap sub-input-wrap" v-if="field.type === 'select'">
                  <picker :range="optionLabels(field)" @change="setSubSelectValue(row, field, $event)">
                    <view class="picker-value">{{ selectedOptionLabel(field, row[field.key]) || '请选择' }}</view>
                  </picker>
                </view>
                
                <view class="radio-group" v-if="field.type === 'radio'">
                  <view class="radio-item sub-radio" v-for="opt in field.options" :key="String(optionValue(opt))"
                        :class="{active: row[field.key] === optionValue(opt)}" @click="row[field.key] = optionValue(opt)">
                    {{ optionLabel(opt) }}
                  </view>
                </view>

                <!-- 日期/时间 -->
                <view class="input-wrap sub-input-wrap" v-if="field.type === 'date' || field.type === 'time'">
                  <picker :mode="field.type" @change="setSubPickerValue(row, field, $event)">
                    <view class="picker-value">{{ row[field.key] || `选择${field.label}` }}</view>
                  </picker>
                </view>
                
                <!-- 附件图片 -->
                <view class="image-uploader" v-if="field.type === 'image'">
                  <view class="upload-btn sub-upload-btn" @click="chooseImageSub(row, field.key)">
                    <text class="upload-icon">📷</text>
                    <text class="upload-txt">传图</text>
                  </view>
                  <view class="image-preview sub-image-preview" v-if="row[field.key]">
                    <image :src="row[field.key]" mode="aspectFill"></image>
                  </view>
                </view>

                <!-- 音频录制 -->
                <view class="audio-uploader" v-if="field.type === 'audio'">
                  <view class="upload-btn sub-upload-btn" @click="toggleRecordSub(row, field.key)" :class="{'recording': rowBeingRecorded === row}">
                    <text class="upload-icon">{{ rowBeingRecorded === row ? '⏹' : '🎤' }}</text>
                    <text class="upload-txt">{{ recordLabel(row) }}</text>
                  </view>
                  <view class="audio-preview" v-if="row[field.key] && rowBeingRecorded !== row">
                    <view class="audio-play-btn" @click="playAudio(row[field.key])">
                      <text class="play-icon">▶️</text>
                      <text>播放录音</text>
                    </view>
                    <text class="audio-delete" @click="row[field.key] = ''">×</text>
                  </view>
                </view>
              </view>
            </view>
          </view>
          
          <view class="add-row-btn" @click="addSubRow">
            <text class="add-icon">＋</text>
            <text>添加一行记录</text>
          </view>
        </view>

        <view class="draft-actions">
          <button v-if="!work.trial" size="mini" :disabled="!!rowBeingRecorded || submitting || completed || savingDraft" @click="saveDraft">保存草稿</button>
          <button v-if="!work.trial && !isEdit" size="mini" :disabled="!!rowBeingRecorded || submitting || completed || savingDraft || fetchingLocation" @click="handleSubmit(true)">仅保存到手机</button>
          <button v-if="draftAvailable" size="mini" :disabled="!!rowBeingRecorded || submitting || savingDraft" @click="restoreDraft">继续填写</button>
        </view>
        <button class="btn-submit" :loading="submitting" :disabled="!!rowBeingRecorded || submitting || completed || savingDraft" @click="handleSubmit(false)">{{ work.trial ? '保存离线试采' : isEdit ? '保存修改' : '提交审核' }}</button>
        <text v-if="!work.trial" class="offline-entry" @click="openOfflineRecords">前往同步中心，核对已保存的记录 ›</text>
      </view>
    </scroll-view>
    <SurveySpeciesPicker v-if="!work.trial && speciesTarget" kind="animal" @select="selectSpecies" @close="speciesTarget = null" />
  </view>
</template>

<script lang="ts">
import { formatFieldDate } from '@/utils/field-date';
import { validateNumbers } from '@/utils/field-number';
import FieldInput from '@/components/FieldInput.vue';
import FieldStatus from '@/components/FieldStatus.vue';
import { positionNote, reviewPosition, useFieldLocation } from '@/utils/field-location';

import { defineComponent, ref, reactive, computed } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { animalFormConfigs, FormField } from './form-config';
import { birdMonitorApi } from '@/api/animal/bird-monitor';
import { mammalMonitorApi } from '@/api/animal/mammal-monitor';
import { fishMonitorApi } from '@/api/animal/fish-monitor';
import { amphibMonitorApi } from '@/api/animal/amphib-monitor';
import { reptileMonitorApi } from '@/api/animal/reptile-monitor';
import { nestMonitorApi } from '@/api/animal/nest-monitor';
import { epidemicMonitorApi } from '@/api/animal/epidemic-monitor';
import { checkOnline, notifyReviewSaved, saveForReview, uploadLocalFilesInPayload } from '@/utils/offline';
import { accountScope, assertAccountScope } from '@/utils/account-scope';
import { fileApi } from '@/api/infra/file';
import { useSurveyAudio } from '@/utils/survey-audio';
import { useSurveyDraft } from '@/utils/survey-draft';
import { referenceForSurvey, type SpeciesOption } from '@/utils/offline-reference';
import SurveySpeciesPicker from '@/components/SurveySpeciesPicker.vue';
import { applyAnimalPosition, surveyPositions } from '@/utils/survey-location';
import { normalizeAnimalPayload } from '@/utils/animal-payload';

export default defineComponent({
  name: 'AnimalRecordForm',
  components: { FieldInput, SurveySpeciesPicker, FieldStatus },
  setup() {
    const animalClass = ref('');
    const gpsEnd = ref(false);
    const { locating: fetchingLocation, status: gpsStatus, locate } = useFieldLocation();
    const gpsDisplay = computed(() => {
      const points = surveyPositions(animalClass.value, formData.base);
      if (['mammal','amphibian','reptile'].includes(animalClass.value)) return points.find(point => point.label.includes(gpsEnd.value ? '终点' : '起点'));
      return points[0];
    });
    const method = ref('');
    const owner = accountScope();
    const isEdit = ref(false);
    const recordId = ref<number | null>(null);
    const submitting = ref(false), completed = ref(false);
    const openOfflineRecords = () => uni.navigateTo({ url: '/pages/offline/list' });
    const showSavedOffline = (reason: string) => {
      completed.value = true;
      uni.showModal({
        title: '已保存到本地暂存',
        content: `${reason}\n可打开同步中心查看状态、继续同步。`,
        confirmText: '查看暂存', cancelText: '返回列表',
        success: result => result.confirm ? uni.redirectTo({ url: '/pages/offline/list' }) : uni.navigateBack()
      });
    };

    // 全局页面配置字典
    const pageConfig: Record<string, any> = {
      'bird': { title: '🦅 鸟类', bg: '/static/images/bird_bg.png' },
      'mammal': { title: '🐅 兽类', bg: '/static/images/mammal_bg.png' },
      'fish': { title: '🐟 鱼类', bg: '/static/images/fish_bg.png' },
      'amphibian': { title: '🐸 两栖动物', bg: '/static/images/amphibian_bg.png' },
      'reptile': { title: '🦎 爬行动物', bg: '/static/images/amphibian_bg.png' },
      'nest': { title: '🪺 鸟巢监测', bg: '/static/images/bird_bg.png' },
      'epidemic': { title: '🛡️ 疫源疫病监测', bg: '/static/images/mammal_bg.png' }
    };

    const methodNames: Record<string, string> = {
      'transect': '样线调查', 'point': '样点法', 'net': '网捕法', 'point_transect': '样点/样线/分区',
      'camera': '红外相机', 'acoustic': '声纹记录', 'measurement': '鸟体测量',
      'adult_catch': '渔获物与生物学测量', 'early_resource': '早期资源', 'sonar': '声呐探测',
      'mark_recap': '标记重捕', 'general': '常规观测', 'recapture': '标记重捕',
      'archive': '鸟巢档案', 'observation': '单巢监测记录', 'record': '巡护监测记录'
    };

    const pageTitle = computed(() => pageConfig[animalClass.value]?.title || '动物');
    const bgImage = computed(() => pageConfig[animalClass.value]?.bg || '/static/images/bird_bg.png');
    const methodName = computed(() => methodNames[method.value] || method.value);

    // 解析配置字典
    const baseFields = ref<FormField[]>([]);
    const subTableConfig = ref<{title: string, fields: FormField[]} | null>(null);

    // 核心表单数据结构 (支持主子表关联)
    const formData = reactive({
      base: {} as Record<string, any>,
      subTables: [] as Array<Record<string, any>>
    });

    const speciesTarget = ref<Record<string, any> | null>(null);
    const lookupDate = ref(0);
    const speciesIdentityFields = ['animalId', 'speciesName', 'scientificName', 'latinName',
      'chineseName', 'speciesCn', 'speciesSci', 'familyName', 'orderName', 'protectionLevel'];
    // Manual entry of the first digit must not turn the control read-only.
    const manualIds = reactive(new WeakSet<Record<string, any>>());
    const linkedSpecies = (row: Record<string, any>): boolean =>
      !!owner && !!row.animalId && !manualIds.has(row);
    const setSubInput = (row: Record<string, any>, key: string, value: string) => {
      if (key === 'animalId') manualIds.add(row);
      row[key] = value;
    };
    const selectSpecies = (item: SpeciesOption) => {
      const target = speciesTarget.value;
      if (!target) return;
      manualIds.delete(target);
      const fields = target === formData.base ? baseFields.value : subTableConfig.value?.fields || [];
      const pickable = {
        animalId: String(item.id), chineseName: item.chineseName, speciesCn: item.chineseName,
        species: item.chineseName, speciesName: item.chineseName, speciesSci: item.speciesNameLatin,
        scientificName: fields.some(field => field.key === 'latinName') ? item.chineseName : item.speciesNameLatin,
        latinName: item.speciesNameLatin, familyName: item.familyName || '',
        orderName: item.orderName || '', protectionLevel: item.protectionLevel || ''
      };
      for (const { key } of fields) {
        if (Object.prototype.hasOwnProperty.call(pickable, key)) {
          target[key] = pickable[key as keyof typeof pickable];
        }
      }
      speciesTarget.value = null;
    };
    const audio = useSurveyAudio(row => draft.work.ready && !submitting.value && !completed.value &&
      formData.subTables.includes(row) && (draft.work.trial || owner === accountScope()));
    const draft = useSurveyDraft(owner,
      () => `animal:${animalClass.value}:${method.value}:${recordId.value || 'new'}`,
      () => `/pages/animal/record?animalClass=${encodeURIComponent(animalClass.value)}&method=${encodeURIComponent(method.value)}${recordId.value ? '&id=' + recordId.value : ''}`,
      () => `${pageTitle.value} · ${methodName.value}`,
      () => ({ base: formData.base, subTables: formData.subTables }),
      data => { formData.base = data.base; formData.subTables = data.subTables; },
      undefined, audio.interceptBack);

    onLoad(async (options: any) => {
      if (options.animalClass) animalClass.value = options.animalClass;
      if (options.method) method.value = options.method;
      
      isEdit.value = !!options.id;
      recordId.value = isEdit.value ? Number(options.id) : null;
      initFormStructure();
      // Never expose account-bound pickers or load account data in a shared trial.
      baseFields.value = baseFields.value.filter(field => owner || !field.source)
        .map(field => ({ ...field, ...(field.source ? { options: [] } : {}) }));
      if (owner) void loadLookupOptions();
      if (owner && recordId.value && !options.workId && !options.resume) {
        if (await fetchRecordData(recordId.value) === false) return;
      }
      await draft.initialize(options);
    });

    const initFormStructure = () => {
      const config = animalFormConfigs[animalClass.value];
      if (config) {
        const methodConfig = config.methodSubTables[method.value];
        // 鸟巢、疫源疫病属于单表采集业务，不显示可重复添加的子表区域。
        if ((animalClass.value === 'nest' || animalClass.value === 'epidemic') && methodConfig) {
          baseFields.value = methodConfig.fields;
          subTableConfig.value = null;
          return;
        }
        baseFields.value = config.baseFields;
        // 如果该动物该方法有专属子表配置，则加载
        if (methodConfig) {
          subTableConfig.value = methodConfig;
          // 只有新增时默认初始化一行空数据，如果是编辑则不增加
          if (!isEdit.value && formData.subTables.length === 0) {
            addSubRow();
          }
        }
      } else {
        baseFields.value = [
          { key: 'demo', label: '调查地点(Demo)', type: 'input' }
        ];
      }
    };

    const loadLookupOptions = async () => {
      const sourcedFields = baseFields.value.filter((field) => !!field.source);
      if (sourcedFields.length === 0) return;
      try {
        for (const field of sourcedFields) {
          if (field.source === 'nests') {
            const { data: nests, savedAt } = await referenceForSurvey('nests');
            lookupDate.value = savedAt;
            field.options = nests.map((item) => ({
              label: `${item.nestCode || '未编号'} · ${item.location || '未填写地点'}`,
              value: Number(item.id)
            }));
          } else if (field.source === 'epidemicStations') {
            const { data: stations, savedAt } = await referenceForSurvey('epidemicStations');
            lookupDate.value = savedAt;
            field.options = stations.map((item) => ({ label: item.stationName, value: Number(item.id) }));
          }
        }
      } catch (e) {
        uni.showToast({ title: '档案未加载，请联网下载离线资料', icon: 'none' });
      }
    };

    const fetchRecordData = async (id: number) => {
      uni.showLoading({ title: '加载数据中' });
      try {
        if (animalClass.value === 'bird') {
          const res = await birdMonitorApi.getBirdMonitor(id);
          formData.base = res || {};
          // 后端 /get 不返回子表，需单独调子表接口
          if (method.value === 'point_transect') {
            formData.subTables = await birdMonitorApi.getSurveyDetailList(id) || [];
          } else if (method.value === 'measurement') {
            formData.subTables = await birdMonitorApi.getMeasurementList(id) || [];
          } else if (method.value === 'camera') {
            formData.subTables = await birdMonitorApi.getCameraTrapRecordList(id) || [];
          } else if (method.value === 'acoustic') {
            formData.subTables = await birdMonitorApi.getVoiceprintRecordList(id) || [];
          }
        } else if (animalClass.value === 'mammal') {
          const res = await mammalMonitorApi.getMammalMonitor(id);
          formData.base = res || {};
          if (method.value === 'transect') {
            formData.subTables = await mammalMonitorApi.getSpeciesList(id) || [];
          } else if (method.value === 'camera') {
            formData.subTables = await mammalMonitorApi.getCameraTrapList(id) || [];
          }
        } else if (animalClass.value === 'fish') {
          const res = await fishMonitorApi.getFishMonitor(id);
          formData.base = res || {};
          if (method.value === 'adult_catch') formData.subTables = await fishMonitorApi.getObsAdultCatchAList(id) || [];
          else if (method.value === 'early_resource') formData.subTables = await fishMonitorApi.getObsEarlyResourceBList(id) || [];
          else if (method.value === 'sonar') formData.subTables = await fishMonitorApi.getObsSonarCList(id) || [];
          else if (method.value === 'mark_recap') formData.subTables = await fishMonitorApi.getObsMarkRecapDList(id) || [];
        } else if (animalClass.value === 'amphibian') {
          const res = await amphibMonitorApi.getAmphibMonitor(id);
          formData.base = res || {};
          if (method.value === 'general') formData.subTables = await amphibMonitorApi.getObsGeneralAList(id) || [];
          else if (method.value === 'mark_recap') formData.subTables = await amphibMonitorApi.getObsMarkRecapBList(id) || [];
          else if (method.value === 'camera') formData.subTables = await amphibMonitorApi.getCameraTrapCList(id) || [];
        } else if (animalClass.value === 'reptile') {
          const res = await reptileMonitorApi.getReptileMonitor(id);
          formData.base = res || {};
          if (method.value === 'general') formData.subTables = await reptileMonitorApi.getObsGeneralAList(id) || [];
          else if (method.value === 'recapture') formData.subTables = await reptileMonitorApi.getObsRecaptureBList(id) || [];
          else if (method.value === 'camera') formData.subTables = await reptileMonitorApi.getCameraTrapCList(id) || [];
        } else if (animalClass.value === 'nest') {
          formData.base = method.value === 'archive'
            ? (await nestMonitorApi.getNest(id) || {})
            : (await nestMonitorApi.getNestRecord(id) || {});
        } else if (animalClass.value === 'epidemic') {
          formData.base = await epidemicMonitorApi.getRecord(id) || {};
        }
        
        // 修正下拉框等组件缺少初始记录的情况
        if (formData.subTables.length === 0 && subTableConfig.value) {
          addSubRow();
        }
      } catch (e: any) {
        uni.showToast({ title: '加载失败，请返回后重新打开记录', icon: 'none' });
        return false;
      } finally {
        uni.hideLoading();
      }
    };

    const addSubRow = () => {
      const newRow: Record<string, any> = {};
      if (subTableConfig.value) {
        subTableConfig.value.fields.forEach(f => {
          newRow[f.key] = ''; // 初始化空值
        });
      }
      formData.subTables.push(newRow);
    };

    const setBasePickerValue = (field: FormField, event: any) => {
      formData.base[field.key] = event.detail.value;
    };

    type Option = string | { label: string; value: string | number | boolean };
    const optionLabel = (option: Option) => typeof option === 'string' ? option : option.label;
    const optionValue = (option: Option) => typeof option === 'string' ? option : option.value;
    const optionLabels = (field: FormField) => (field.options || []).map(optionLabel);
    const selectedOptionLabel = (field: FormField, value: any) => {
      const option = (field.options || []).find((item) => String(optionValue(item)) === String(value));
      return option ? optionLabel(option) : '';
    };

    const setBaseSelectValue = (field: FormField, event: any) => {
      const option = (field.options || [])[Number(event.detail.value)];
      if (option !== undefined) formData.base[field.key] = optionValue(option);
    };

    const setSubSelectValue = (row: Record<string, any>, field: FormField, event: any) => {
      const option = (field.options || [])[Number(event.detail.value)];
      row[field.key] = option === undefined ? '' : optionValue(option);
    };

    const setSubPickerValue = (row: Record<string, any>, field: FormField, event: any) => {
      row[field.key] = event.detail.value;
    };

    const removeSubRow = (index: number) => {
      if (audio.rowBeingRecorded.value === formData.subTables[index]) {
        uni.showToast({ title: '请先停止录音', icon: 'none' });
        return;
      }
      uni.showModal({
        title: '提示',
        content: '确定删除这条记录吗？',
        success: (res) => {
          if (res.confirm) {
            formData.subTables.splice(index, 1);
          }
        }
      });
    };

    const gpsSlot = computed(() => ['mammal','amphibian','reptile'].includes(animalClass.value)
      ? (gpsEnd.value ? 'end' : 'start') : 'point');
    const gpsInfo = computed(() => positionNote(gpsDisplay.value, draft.work.note.fixes?.[gpsSlot.value]));
    const fetchGps = () => {
      const end = gpsEnd.value, key = gpsSlot.value, version = draft.work.generation;
      locate(fix => {
        if (version !== draft.work.generation || !draft.work.ready) return;
        applyAnimalPosition(formData.base, animalClass.value, fix.longitude, fix.latitude, end);
        draft.work.note.fixes = { ...draft.work.note.fixes, [key]: fix };
      }, gpsDisplay.value);
    };

    const chooseImage = () => {
      uni.chooseImage({
        count: 1, sizeType: ['compressed'],
        success: (res) => {
          if (!draft.work.ready || !res.tempFilePaths[0]) return;
          formData.base['attachmentUrls'] = res.tempFilePaths[0];
        }
      });
    };

    const chooseImageSub = (row: any, key: string) => {
      uni.chooseImage({
        count: 1, sizeType: ['compressed'],
        success: (res) => {
          if (!draft.work.ready || !res.tempFilePaths[0]) return;
          row[key] = res.tempFilePaths[0];
        }
      });
    };

    // 移动端 method 参数 → 后端 observationMethod 中文值映射
    const methodToObservationMethod: Record<string, string> = {
      'point_transect': '样点观测',
      'measurement': '鸟体测量',
      'camera': '红外相机记录',
      'acoustic': '声纹记录'
    };

    // 组装提交后端的 payload（含主子表，文件仍为本地路径，上传时机由在线/离线决定）
    const buildPayload = () => {
      const payload: any = { ...formData.base };
      baseFields.value.forEach((field) => {
        const value = payload[field.key];
        if (field.type === 'number' && value !== '' && value !== null && value !== undefined) {
          payload[field.key] = Number(value);
        }
      });
      if (isEdit.value && recordId.value) {
        payload.id = recordId.value;
      }
      if (animalClass.value === 'bird') {
        // 设置 observationMethod（后端按此字段区分子表类型）
        payload.observationMethod = methodToObservationMethod[method.value] || method.value;
        if (method.value === 'point_transect') payload.surveyDetails = formData.subTables;
        else if (method.value === 'measurement') payload.measurements = formData.subTables;
        else if (method.value === 'camera') payload.cameraTrapRecords = formData.subTables;
        else if (method.value === 'acoustic') payload.voiceprintRecords = formData.subTables;
      } else if (animalClass.value === 'mammal') {
        // 后端 surveyType 中文映射
        const mammalTypeMap: Record<string, string> = { 'transect': '样线调查', 'camera': '红外相机' };
        payload.surveyType = mammalTypeMap[method.value] || method.value;
        if (payload.surveyDate && String(payload.surveyDate).length === 10) {
          payload.surveyDate = `${payload.surveyDate} 00:00:00`;
        }
        if (method.value === 'transect') payload.monitorRecordSpeciess = formData.subTables;
        else if (method.value === 'camera') payload.mammalCameraTraps = formData.subTables;
      } else if (animalClass.value === 'fish') {
        const fishTypeMap: Record<string, string> = {
          'adult_catch': '渔获物', 'early_resource': '早期资源', 'sonar': '声呐', 'mark_recap': '标记重捕'
        };
        payload.surveyType = fishTypeMap[method.value] || method.value;
        if (method.value === 'adult_catch') payload.obsAdultCatchAs = formData.subTables;
        else if (method.value === 'early_resource') payload.obsEarlyResourceBs = formData.subTables;
        else if (method.value === 'sonar') payload.obsSonarCs = formData.subTables;
        else if (method.value === 'mark_recap') payload.obsMarkRecapDs = formData.subTables;
      } else if (animalClass.value === 'amphibian') {
        const amphibTypeMap: Record<string, string> = {
          'general': '样线法', 'mark_recap': '标记重捕', 'camera': '红外相机'
        };
        payload.surveyType = amphibTypeMap[method.value] || method.value;
        if (method.value === 'general') payload.obsGeneralAs = formData.subTables;
        else if (method.value === 'mark_recap') payload.obsMarkRecapBs = formData.subTables;
        else if (method.value === 'camera') payload.cameraTrapCs = formData.subTables;
      } else if (animalClass.value === 'reptile') {
        const reptileTypeMap: Record<string, string> = {
          'general': '样线法', 'recapture': '标记重捕', 'camera': '红外相机'
        };
        payload.surveyType = reptileTypeMap[method.value] || method.value;
        if (method.value === 'general') payload.obsGeneralAs = formData.subTables;
        else if (method.value === 'recapture') payload.obsRecaptureBs = formData.subTables;
        else if (method.value === 'camera') payload.cameraTrapCs = formData.subTables;
      } else if (animalClass.value === 'epidemic' && payload.monitorDate && String(payload.monitorDate).length === 10) {
        payload.monitorDate = `${payload.monitorDate} 00:00:00`;
      }
      return normalizeAnimalPayload(animalClass.value, payload);
    };

    const normalizeListAttachments = (payload: any) => {
      if ((animalClass.value === 'nest' || animalClass.value === 'epidemic')
          && typeof payload.attachmentUrls === 'string' && payload.attachmentUrls) {
        payload.attachmentUrls = [payload.attachmentUrls];
      }
    };

    const offlineApiType = () => {
      if (animalClass.value === 'nest') return method.value === 'archive' ? 'nest' : 'nest-record';
      if (animalClass.value === 'epidemic') return 'epidemic-record';
      return animalClass.value;
    };

    const updateOnline = async (payload: any) => {
      await uploadLocalFilesInPayload(payload, path => {
        assertAccountScope(owner);
        return fileApi.uploadFile(draft.files.get(path) || path);
      });
      normalizeListAttachments(payload);
      assertAccountScope(owner);
      if (animalClass.value === 'bird') await birdMonitorApi.updateBirdMonitor(payload);
      else if (animalClass.value === 'mammal') await mammalMonitorApi.updateMammalMonitor(payload);
      else if (animalClass.value === 'fish') await fishMonitorApi.updateFishMonitor(payload);
      else if (animalClass.value === 'amphibian') await amphibMonitorApi.updateAmphibMonitor(payload);
      else if (animalClass.value === 'reptile') await reptileMonitorApi.updateReptileMonitor(payload);
      else if (animalClass.value === 'nest' && method.value === 'archive') await nestMonitorApi.updateNest(payload);
      else if (animalClass.value === 'nest') await nestMonitorApi.updateNestRecord(payload);
      else if (animalClass.value === 'epidemic') await epidemicMonitorApi.updateRecord(payload);
    };

    const handleSubmit = async (local = false) => {
      if (audio.rowBeingRecorded.value || submitting.value || completed.value || draft.saving.value || fetchingLocation.value) return;
      if (draft.work.trial) return draft.save();
      const requiredFields = baseFields.value.filter(field => field.required);
      if (requiredFields.some(field => !String(formData.base[field.key] ?? '').trim())) {
        uni.showToast({ title: '请填写带 * 号的必填项', icon: 'none' });
        return;
      }
      try {
        validateNumbers(baseFields.value, formData.base);
        const fields = subTableConfig.value?.fields;
        if (fields) formData.subTables.forEach((row, i) => validateNumbers(fields, row, `第 ${i + 1} 行`));
      } catch (error: any) {
        uni.showToast({ title: error.message, icon: 'none' });
        return;
      }
      submitting.value = true;
      try {
        assertAccountScope(owner);
        if (isEdit.value && !await checkOnline()) {
          await draft.save();
          if (!draft.work.failed) uni.showToast({ title: '修改已存草稿，联网后再提交', icon: 'none' });
          return;
        }
        if (!await draft.beginSubmit(!local)) return;
        const payload = JSON.parse(JSON.stringify(buildPayload()));
        if (isEdit.value) {
          await updateOnline(payload);
          uni.showToast({ title: '保存成功', icon: 'success' });
        } else {
          const location = payload.locationName || payload.surveyLocation || payload.siteName || payload.waterBody
            || payload.location || payload.patrolRoute || '未知地点';
          const time = payload.eventDate || payload.surveyDate || payload.monitorDate || formatFieldDate(Date.now(), true);
          const status = await saveForReview({
            module: 'animal', apiType: offlineApiType(),
            title: `${pageTitle.value} · ${methodName.value}`, subtitle: `${location} | ${time}`, payload: reviewPosition(payload, animalClass.value, draft.work.note.fixes)
          }, owner, draft.clientRecordId.value, local, draft.files);
          if (status !== 'submitted') {
            if (await draft.finish() === false) return;
            showSavedOffline(status === 'pending' ? '已存到手机，请在同步中心选择同步方式。' : '请在同步中心重试并确认结果。');
            return;
          }
          notifyReviewSaved(status);
        }
        if (await draft.finish() === false) return;
        completed.value = true;
        setTimeout(() => uni.navigateBack(), 1000);
      } catch (e: any) {
        uni.showModal({ title: '尚未保存，请勿关闭表单', content: e?.message || '请检查本机存储空间后重试', showCancel: false });
      } finally {
        submitting.value = false;
      }
    };

    return { 
      animalClass, method, pageTitle, bgImage, methodName, isEdit,
      speciesTarget, speciesIdentityFields, selectSpecies, linkedSpecies, setSubInput, lookupDate,
      work: draft.work, draftAvailable: draft.available, savingDraft: draft.saving, saveDraft: draft.save, restoreDraft: draft.restore,
      submitting, completed, openOfflineRecords, formatFieldDate, gpsEnd, gpsDisplay, gpsInfo, gpsStatus, fetchingLocation,
      baseFields, subTableConfig, formData, 
      addSubRow, removeSubRow, setBasePickerValue, setBaseSelectValue,
      optionLabel, optionValue, optionLabels, selectedOptionLabel,
      setSubSelectValue, setSubPickerValue,
      fetchGps, chooseImage, chooseImageSub, ...audio, handleSubmit
    };
  }
});
</script>

<style scoped>
.location-info {display:block;padding:12rpx 0;color:#526b60;font-size:24rpx;line-height:1.5;}
.catalog-pick { margin: 10rpx 0; color: #286142; }
.catalog-link { padding: 12rpx; color: #686048; font-size: 23rpx; }
.draft-actions { display: flex; justify-content: flex-end; gap: 12rpx; margin: 18rpx 0; }
.draft-actions button { margin: 0; color: #286142; }

.gps-target { display:flex; gap:20rpx; padding-top:16rpx; font-size:24rpx; color:#738376; }.gps-target text { padding:14rpx 20rpx; background:#f0f4ee; border-radius:10rpx; }.gps-target .active { color:#fff; background:#32724e; }
.offline-entry { display: block; margin-top: 24rpx; color: #32694c; font-size: 24rpx; text-align: center; }
.page-root { display: flex; flex-direction: column; height: calc(100vh - var(--window-top, 0px) - var(--window-bottom, 0px)); background: #f0f4f8; }

.top-bar {
  flex-shrink: 0; position: relative; height: 260rpx; background-size: cover; background-position: center;
  border-radius: 0 0 40rpx 40rpx; box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.1);
}
.top-overlay {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.15) 0%, rgba(0,0,0,0.7) 100%);
  border-radius: 0 0 40rpx 40rpx; z-index: 1;
}
.top-content { position: relative; z-index: 2; padding: 60rpx 40rpx 0; }
.top-title { font-size: 44rpx; font-weight: 800; color: #fff; display: block; text-shadow: 0 4rpx 8rpx rgba(0,0,0,0.3); }
.top-sub { font-size: 26rpx; color: rgba(255,255,255,0.9); margin-top: 12rpx; display: block; }

.form-scroll { flex: 1; min-height: 0; width: 100%; box-sizing: border-box; }
.form-wrapper { padding: 30rpx 24rpx calc(60rpx + env(safe-area-inset-bottom)); }

.section-card { background: #fff; border-radius: 24rpx; padding: 36rpx 28rpx; box-shadow: 0 6rpx 20rpx rgba(0,0,0,0.03); }
.mt-4 { margin-top: 24rpx; }
.section-header { margin-bottom: 30rpx; display: flex; align-items: center; font-size: 30rpx; font-weight: 800; color: #1e293b; }
.space-between { justify-content: space-between; }
.flex-row { display: flex; align-items: center; }
.section-icon { margin-right: 12rpx; font-size: 34rpx; }
.badge { background: #e0e7ff; color: #4338ca; font-size: 22rpx; padding: 4rpx 16rpx; border-radius: 100rpx; font-weight: 600; }

.form-item { margin-bottom: 32rpx; }
.form-label { font-size: 26rpx; font-weight: 600; color: #334155; margin-bottom: 16rpx; display: block; }
.required { color: #ef4444; margin-left: 4rpx; }

.input-wrap { background: #f8fafc; border-radius: 16rpx; padding: 20rpx 24rpx; border: 1px solid #e2e8f0; transition: all 0.2s; }
.input-wrap input, .picker-value { font-size: 28rpx; color: #0f172a; width: 100%; min-height: 40rpx; }
.textarea-wrap { padding: 24rpx; }
.textarea-wrap textarea { font-size: 28rpx; color: #0f172a; width: 100%; height: 160rpx; line-height: 1.5; }

/* 子表特有样式 */
.sub-table-list { display: flex; flex-direction: column; gap: 24rpx; }
.sub-record-card { background: #f8fafc; border: 1px dashed #cbd5e1; border-radius: 16rpx; padding: 24rpx; position: relative; }
.sub-record-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24rpx; border-bottom: 1px solid #e2e8f0; padding-bottom: 16rpx; }
.record-index { font-size: 26rpx; font-weight: 700; color: #475569; }
.record-delete { font-size: 24rpx; color: #ef4444; font-weight: 600; background: #fee2e2; padding: 4rpx 16rpx; border-radius: 8rpx; }
.sub-form-item { margin-bottom: 24rpx; }
.sub-form-item:last-child { margin-bottom: 0; }
.sub-label { font-size: 24rpx; color: #64748b; margin-bottom: 12rpx; }
.sub-input-wrap { padding: 16rpx 20rpx; background: #fff; border-color: #cbd5e1; }

.add-row-btn { margin-top: 24rpx; background: #eef2ff; color: #4f46e5; border: 1px dashed #a5b4fc; border-radius: 16rpx; padding: 24rpx 0; text-align: center; font-size: 28rpx; font-weight: 600; display: flex; justify-content: center; align-items: center; transition: background 0.2s; }
.add-row-btn:active { background: #e0e7ff; }
.add-icon { font-size: 36rpx; margin-right: 8rpx; font-weight: normal; }

.radio-group { display: flex; flex-wrap: wrap; gap: 16rpx; }
.radio-item { background: #f1f5f9; color: #475569; padding: 12rpx 24rpx; border-radius: 100rpx; font-size: 26rpx; border: 1px solid transparent; transition: all 0.2s; }
.radio-item.active { background: #e0e7ff; color: #4f46e5; border-color: #818cf8; font-weight: 600; }
.sub-radio { padding: 10rpx 20rpx; font-size: 24rpx; }

.gps-row { display: flex; align-items: center; gap: 16rpx; }
.flex-1 { flex: 1; display: flex; flex-direction: column; gap: 12rpx; padding: 16rpx; }
.gps-input { font-size: 24rpx !important; color: #64748b !important; }
.gps-btn { background: #4f46e5; color: #fff; font-size: 24rpx; padding: 0 24rpx; height: 80rpx; line-height: 80rpx; border-radius: 12rpx; font-weight: 600; box-shadow: 0 4rpx 12rpx rgba(79,70,229,0.3); margin: 0; }

.image-uploader { display: flex; align-items: center; gap: 24rpx; }
.upload-btn { width: 140rpx; height: 140rpx; background: #f8fafc; border: 1px dashed #cbd5e1; border-radius: 16rpx; display: flex; flex-direction: column; justify-content: center; align-items: center; }
.sub-upload-btn { width: 100rpx; height: 100rpx; }
.upload-icon { font-size: 40rpx; margin-bottom: 8rpx; color: #94a3b8; }
.sub-upload-btn .upload-icon { font-size: 32rpx; margin-bottom: 4rpx; }
.upload-txt { font-size: 22rpx; color: #64748b; }
.image-preview { width: 140rpx; height: 140rpx; border-radius: 16rpx; overflow: hidden; border: 1px solid #e2e8f0; }
.sub-image-preview { width: 100rpx; height: 100rpx; }
.image-preview image { width: 100%; height: 100%; }

/* 音频录制样式 */
.recording { border-color: #ef4444 !important; background: #fee2e2 !important; }
.recording .upload-icon { color: #ef4444; animation: pulse 1s infinite; }
.recording .upload-txt { color: #ef4444; }

.audio-uploader { display: flex; align-items: center; gap: 24rpx; }
.audio-preview { display: flex; align-items: center; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 100rpx; padding: 16rpx 40rpx; position: relative; margin-left: 12rpx;}
.audio-play-btn { display: flex; align-items: center; gap: 12rpx; font-size: 28rpx; color: #4f46e5; font-weight: 600; cursor: pointer; }
.play-icon { font-size: 36rpx; }
.audio-delete { position: absolute; right: -16rpx; top: -16rpx; width: 44rpx; height: 44rpx; background: #ef4444; color: #fff; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 26rpx; cursor: pointer; border: 2px solid #fff; box-shadow: 0 2rpx 8rpx rgba(239,68,68,0.3); }

@keyframes pulse {
  0% { opacity: 1; }
  50% { opacity: 0.5; }
  100% { opacity: 1; }
}

.btn-submit { background: linear-gradient(135deg, #4f46e5, #7c3aed); color: #fff; border-radius: 20rpx; font-size: 32rpx; font-weight: 700; padding: 16rpx 0; margin-top: 40rpx; box-shadow: 0 10rpx 24rpx rgba(124,58,237,0.3); border: none; letter-spacing: 2rpx; }
</style>
