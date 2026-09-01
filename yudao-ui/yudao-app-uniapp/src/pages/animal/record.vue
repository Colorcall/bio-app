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
        
        <!-- ================= 主表：基础信息与环境参数 ================= -->
        <view class="section-card glass-card">
          <view class="section-header">
            <text class="section-icon">📄</text>
            <text>基本信息</text>
          </view>
          
          <view class="form-item" v-for="field in baseFields" :key="field.key">
            <text class="form-label">{{ field.label }} <text v-if="field.required" class="required">*</text></text>
            
            <!-- 文本/数字输入 -->
            <view class="input-wrap" v-if="field.type === 'input' || field.type === 'number'">
              <input :type="field.type === 'number' ? 'digit' : 'text'" v-model="formData.base[field.key]" :placeholder="field.placeholder || '请输入'" />
            </view>
            
            <!-- 文本域 -->
            <view class="input-wrap textarea-wrap" v-if="field.type === 'textarea'">
              <textarea v-model="formData.base[field.key]" :placeholder="field.placeholder || '请输入'" />
            </view>

            <!-- 日期时间 -->
            <view class="input-wrap date-wrap" v-if="field.type === 'date' || field.type === 'time'">
              <picker :mode="field.type" @change="(e) => formData.base[field.key] = e.detail.value">
                <view class="picker-value">{{ formData.base[field.key] || `选择${field.label}` }}</view>
              </picker>
            </view>
            
            <!-- 定位 -->
            <view class="gps-row" v-if="field.type === 'location'">
              <view class="input-wrap flex-1">
                <input v-model="formData.base.longitude" placeholder="经度" class="gps-input" disabled />
                <input v-model="formData.base.latitude" placeholder="纬度" class="gps-input" disabled />
              </view>
              <button class="gps-btn" @click="fetchGps">🛰 定位</button>
            </view>
            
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
              
              <view class="form-item sub-form-item" v-for="field in subTableConfig.fields" :key="field.key">
                <text class="form-label sub-label">{{ field.label }} <text v-if="field.required" class="required">*</text></text>
                
                <view class="input-wrap sub-input-wrap" v-if="field.type === 'input' || field.type === 'number'">
                  <input :type="field.type === 'number' ? 'digit' : 'text'" v-model="row[field.key]" :placeholder="field.placeholder || '请输入'" />
                </view>

                <view class="input-wrap sub-input-wrap" v-if="field.type === 'select'">
                  <picker :range="field.options" @change="(e) => row[field.key] = field.options[e.detail.value]">
                    <view class="picker-value">{{ row[field.key] || '请选择' }}</view>
                  </picker>
                </view>
                
                <view class="radio-group" v-if="field.type === 'radio'">
                  <view class="radio-item sub-radio" v-for="opt in field.options" :key="opt" 
                        :class="{active: row[field.key] === opt}" @click="row[field.key] = opt">
                    {{ opt }}
                  </view>
                </view>

                <!-- 日期/时间 -->
                <view class="input-wrap sub-input-wrap" v-if="field.type === 'date' || field.type === 'time'">
                  <picker :mode="field.type" @change="(e) => row[field.key] = e.detail.value">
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
                  <view class="upload-btn sub-upload-btn" @click="toggleRecordSub(row, field.key)" :class="{'recording': row['_recording_' + field.key]}">
                    <text class="upload-icon">{{ row['_recording_' + field.key] ? '⏹' : '🎤' }}</text>
                    <text class="upload-txt">{{ row['_recording_' + field.key] ? '停止' : '录音' }}</text>
                  </view>
                  <view class="audio-preview" v-if="row[field.key] && !row['_recording_' + field.key]">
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

        <button class="btn-submit" @click="handleSubmit">保存采集数据</button>
      </view>
    </scroll-view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, reactive, computed } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { animalFormConfigs, FormField } from './form-config';
import { birdMonitorApi } from '@/api/animal/bird-monitor';
import { mammalMonitorApi } from '@/api/animal/mammal-monitor';
import { fishMonitorApi } from '@/api/animal/fish-monitor';
import { amphibMonitorApi } from '@/api/animal/amphib-monitor';
import { reptileMonitorApi } from '@/api/animal/reptile-monitor';
import { fileApi } from '@/api/infra/file';
import { addOfflineRecord, checkOnline } from '@/utils/offline';

export default defineComponent({
  name: 'AnimalRecordForm',
  setup() {
    const animalClass = ref('');
    const method = ref('');
    const isEdit = ref(false);
    const recordId = ref<number | null>(null);

    // 全局页面配置字典
    const pageConfig: Record<string, any> = {
      'bird': { title: '🦅 鸟类', bg: '/static/images/bird_bg.png' },
      'mammal': { title: '🐅 兽类', bg: '/static/images/mammal_bg.png' },
      'fish': { title: '🐟 鱼类', bg: '/static/images/fish_bg.png' },
      'amphibian': { title: '🐸 两栖动物', bg: '/static/images/amphibian_bg.png' },
      'reptile': { title: '🦎 爬行动物', bg: '/static/images/amphibian_bg.png' }
    };

    const methodNames: Record<string, string> = {
      'transect': '样线调查', 'point': '样点法', 'net': '网捕法', 'point_transect': '样点/样线/分区',
      'camera': '红外相机', 'acoustic': '声纹记录', 'measurement': '鸟体测量',
      'adult_catch': '渔获物与生物学测量', 'early_resource': '早期资源', 'sonar': '声呐探测',
      'mark_recap': '标记重捕', 'general': '常规观测', 'recapture': '标记重捕'
    };

    const pageTitle = computed(() => pageConfig[animalClass.value]?.title || '动物');
    const bgImage = computed(() => pageConfig[animalClass.value]?.bg || '/static/images/bird_bg.png');
    const methodName = computed(() => methodNames[method.value] || method.value);

    // 解析配置字典
    const baseFields = ref<FormField[]>([]);
    const subTableConfig = ref<{title: string, fields: FormField[]} | null>(null);

    // 录音相关
    let recorderManager: any = null;
    let innerAudioContext: any = null;
    const currentRecordingTarget = ref<{row: any, key: string} | null>(null);

    try {
      if (typeof uni.getRecorderManager === 'function') {
        recorderManager = uni.getRecorderManager();
        recorderManager.onStop((res: any) => {
          if (currentRecordingTarget.value) {
            currentRecordingTarget.value.row[currentRecordingTarget.value.key] = res.tempFilePath;
            currentRecordingTarget.value.row['_recording_' + currentRecordingTarget.value.key] = false;
            currentRecordingTarget.value = null;
          }
        });
      }
      if (typeof uni.createInnerAudioContext === 'function') {
        innerAudioContext = uni.createInnerAudioContext();
      }
    } catch (e) {
      console.warn('音频API初始化失败或环境不支持', e);
    }

    // 核心表单数据结构 (支持主子表关联)
    const formData = reactive({
      base: {} as Record<string, any>,
      subTables: [] as Array<Record<string, any>>
    });

    onLoad((options: any) => {
      if (options.animalClass) animalClass.value = options.animalClass;
      if (options.method) method.value = options.method;
      
      initFormStructure();

      if (options.id) {
        isEdit.value = true;
        recordId.value = parseInt(options.id);
        fetchRecordData(recordId.value);
      }
    });

    const initFormStructure = () => {
      const config = animalFormConfigs[animalClass.value];
      if (config) {
        baseFields.value = config.baseFields;
        // 如果该动物该方法有专属子表配置，则加载
        if (config.methodSubTables[method.value]) {
          subTableConfig.value = config.methodSubTables[method.value];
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
        }
        
        // 修正下拉框等组件缺少初始记录的情况
        if (formData.subTables.length === 0 && subTableConfig.value) {
          addSubRow();
        }
      } catch (e: any) {
        uni.showToast({ title: '加载失败', icon: 'none' });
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

    const removeSubRow = (index: number) => {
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

    const fetchGps = () => {
      uni.showLoading({ title: '定位中' });
      uni.getLocation({
        type: 'wgs84',
        success: function (res) {
          uni.hideLoading();
          formData.base.longitude = res.longitude.toFixed(6);
          formData.base.latitude = res.latitude.toFixed(6);
          uni.showToast({ title: '定位成功', icon: 'success' });
        },
        fail: function () {
          uni.hideLoading();
          formData.base.longitude = '126.632890';
          formData.base.latitude = '45.722510';
          uni.showToast({ title: '使用模拟定位', icon: 'none' });
        }
      });
    };

    const chooseImage = () => {
      uni.chooseImage({
        count: 1,
        success: (res) => {
          formData.base['attachmentUrls'] = res.tempFilePaths[0];
        }
      });
    };

    const chooseImageSub = (row: any, key: string) => {
      uni.chooseImage({
        count: 1,
        success: (res) => {
          row[key] = res.tempFilePaths[0];
        }
      });
    };

    const toggleRecordSub = (row: any, key: string) => {
      if (!recorderManager) {
        uni.showToast({ title: '当前环境不支持录音功能', icon: 'none' });
        return;
      }
      const isRecordingKey = '_recording_' + key;
      if (row[isRecordingKey]) {
        recorderManager.stop();
        uni.hideToast();
      } else {
        if (currentRecordingTarget.value) {
          uni.showToast({ title: '请先停止当前录音', icon: 'none' });
          return;
        }
        currentRecordingTarget.value = { row, key };
        row[isRecordingKey] = true;
        recorderManager.start({ format: 'mp3' });
        uni.showToast({ title: '录音中...', icon: 'none', duration: 60000 });
      }
    };

    const playAudio = (path: string) => {
      if (!innerAudioContext) {
        uni.showToast({ title: '当前环境不支持音频播放', icon: 'none' });
        return;
      }
      innerAudioContext.src = path;
      innerAudioContext.play();
    };

    const isLocalFile = (path: string) => {
      return path && typeof path === 'string' && (path.startsWith('http://tmp') || path.startsWith('file://') || path.startsWith('wxfile://') || path.startsWith('_doc/'));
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
      }
      return payload;
    };

    // 在线提交：先上传本地文件，再创建/更新
    const submitOnline = async (payload: any) => {
      uni.showLoading({ title: '处理文件中...' });
      const uploadPromises: Promise<void>[] = [];
      if (isLocalFile(payload['attachmentUrls'])) {
        uploadPromises.push(fileApi.uploadFile(payload['attachmentUrls']).then(url => { payload['attachmentUrls'] = url; }));
      }
      formData.subTables.forEach(row => {
        Object.keys(row).forEach(key => {
          if (isLocalFile(row[key])) {
            uploadPromises.push(fileApi.uploadFile(row[key]).then(url => { row[key] = url; }));
          }
        });
      });
      await Promise.all(uploadPromises);

      uni.showLoading({ title: '保存中...' });
      if (animalClass.value === 'bird') {
        if (isEdit.value) await birdMonitorApi.updateBirdMonitor(payload);
        else await birdMonitorApi.createBirdMonitor(payload);
      } else if (animalClass.value === 'mammal') {
        if (isEdit.value) await mammalMonitorApi.updateMammalMonitor(payload);
        else await mammalMonitorApi.createMammalMonitor(payload);
      } else if (animalClass.value === 'fish') {
        if (isEdit.value) await fishMonitorApi.updateFishMonitor(payload);
        else await fishMonitorApi.createFishMonitor(payload);
      } else if (animalClass.value === 'amphibian') {
        if (isEdit.value) await amphibMonitorApi.updateAmphibMonitor(payload);
        else await amphibMonitorApi.createAmphibMonitor(payload);
      } else if (animalClass.value === 'reptile') {
        if (isEdit.value) await reptileMonitorApi.updateReptileMonitor(payload);
        else await reptileMonitorApi.createReptileMonitor(payload);
      }
    };

    // 离线暂存：仅新增场景支持，写入本地离线队列等待同步
    const saveOffline = async (payload: any) => {
      const location = payload.locationName || payload.surveyLocation || '未知地点';
      const time = payload.eventDate || payload.surveyDate || new Date().toLocaleString();
      await addOfflineRecord({
        module: 'animal',
        apiType: animalClass.value,
        title: `${pageTitle.value} · ${methodName.value}`,
        subtitle: `${location} | ${time}`,
        payload
      });
    };

    const handleSubmit = async () => {
      // 简单必填校验示例
      const hasBaseRequired = baseFields.value.filter(f => f.required).every(f => !!formData.base[f.key]);
      if (!hasBaseRequired) {
        uni.showToast({ title: '请填写带 * 号的必填项', icon: 'none' });
        return;
      }

      const payload = buildPayload();
      const online = await checkOnline();

      // 编辑已有记录必须在线（依赖服务端记录ID）
      if (isEdit.value && !online) {
        uni.showToast({ title: '编辑需联网，请联网后重试', icon: 'none' });
        return;
      }

      // 新增 + 离线：直接暂存到本地离线队列
      if (!isEdit.value && !online) {
        try {
          await saveOffline(payload);
          uni.showToast({ title: '已离线暂存，联网后可同步', icon: 'success' });
          setTimeout(() => uni.navigateBack(), 1000);
        } catch (e: any) {
          uni.showToast({ title: '离线暂存失败: ' + (e?.message || '未知错误'), icon: 'none' });
        }
        return;
      }

      // 在线提交；若因网络异常失败，新增场景兜底转离线暂存
      try {
        await submitOnline(payload);
        uni.hideLoading();
        uni.showToast({ title: '保存成功', icon: 'success' });
        setTimeout(() => uni.navigateBack(), 1000);
      } catch (e: any) {
        uni.hideLoading();
        if (!isEdit.value) {
          try {
            await saveOffline(payload);
            uni.showToast({ title: '网络异常，已转为离线暂存', icon: 'none' });
            setTimeout(() => uni.navigateBack(), 1200);
            return;
          } catch (e2) { /* 落库失败则继续走错误提示 */ }
        }
        uni.showToast({ title: '提交失败: ' + (e.message || '未知错误'), icon: 'none' });
      }
    };

    return { 
      animalClass, method, pageTitle, bgImage, methodName, isEdit,
      baseFields, subTableConfig, formData, 
      addSubRow, removeSubRow, fetchGps, chooseImage, chooseImageSub, toggleRecordSub, playAudio, handleSubmit 
    };
  }
});
</script>

<style scoped>
.page-root { display: flex; flex-direction: column; height: 100vh; background: #f0f4f8; }

.top-bar { 
  position: relative; height: 260rpx; background-size: cover; background-position: center;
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

.form-scroll { flex: 1; padding: 30rpx 24rpx; }
.form-wrapper { padding-bottom: 60rpx; }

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
