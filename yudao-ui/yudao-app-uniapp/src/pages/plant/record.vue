<template>
  <view class="page-root">
    <!-- 顶部动态背景 Banner -->
    <view class="top-bar" :style="topBarStyle">
      <view class="top-overlay"></view>
      <view class="top-content">
        <text class="top-title">{{ getTypeName(monitorType) }} — {{ isEdit ? '编辑记录' : '野外录入' }}</text>
        <text class="top-sub">{{ isEdit ? '修改已有监测数据，保持数据准确性' : '请先选择样方，随后填写物种监测数据' }}</text>
      </view>
    </view>

    <view class="form-scroll">
      <!-- 第一部分：选择样方 -->
      <view class="section card-panel glass-card">
        <view class="section-header-box">
          <text class="section-icon">📐</text>
          <text class="section-title">选择样方</text>
        </view>
        <view class="quadrat-selector">
          <view v-if="quadratLoading" class="loading-hint">
            <text class="loading-spinner">✨</text>
            <text>正在检索样方列表...</text>
          </view>
          <view v-else-if="quadratOptions.length === 0" class="loading-hint empty-hint-box">
            <text>暂无{{ getTypeName(monitorType) }}样方，请先在样地管理中创建</text>
          </view>
          <view v-else class="quad-options">
            <view
              class="quad-opt"
              :class="{ selected: selectedQuadrat && selectedQuadrat.id === q.id }"
              v-for="q in quadratOptions"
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
          <text class="section-icon">📝</text>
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
        </view>

        <view class="form-item">
          <text class="form-label">调查人员 <text class="required">*</text></text>
          <!-- 重要修改：不再用外层view包input，而是直接将样式给input -->
          <input class="styled-input" v-model="form.monitorUser" placeholder="如：张三, 李四" placeholder-class="input-placeholder" />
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
      </view>

      <!-- 第三部分：物种数据录入 -->
      <view class="section card-panel glass-card" v-if="selectedQuadrat">
        <view class="section-header-box row-between">
          <view style="display:flex; align-items:center;">
            <text class="section-icon">🌿</text>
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

          <!-- 通用：名称 -->
          <view class="sp-form-grid">
            <view class="sp-form-item full">
              <text class="sp-label">中文名 <text class="required">*</text></text>
              <!-- 重要修改：移除不必要的嵌套结构，直接样式应用到input本身 -->
              <input class="sp-input" v-model="sp.plantNameCn" placeholder="输入物种中文名" placeholder-class="input-placeholder" />
            </view>
            <view class="sp-form-item full">
              <text class="sp-label">拉丁学名</text>
              <input class="sp-input" v-model="sp.plantNameLat" placeholder="输入物种拉丁名" placeholder-class="input-placeholder" />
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
      <view class="submit-area" v-if="selectedQuadrat">
        <button class="submit-btn" :class="'btn-type-' + monitorType" hover-class="btn-hover" @click="handleSubmit" :loading="submitting">
          {{ isEdit ? '保存修改并同步至云端' : '确认提交' + getTypeName(monitorType) + '数据' }}
        </button>
      </view>

      <view style="height: 80rpx;"></view>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted, computed } from 'vue';
import { request } from '@/utils/request';

export default defineComponent({
  name: 'PlantRecord',
  setup() {
    const monitorType = ref(1);
    const editId = ref<number | null>(null);
    const isEdit = ref(false);
    const submitting = ref(false);
    const quadratLoading = ref(false);
    const quadratOptions = ref<any[]>([]);
    const selectedQuadrat = ref<any>(null);
    const weathers = ['晴', '多云', '阴', '小雨', '大雨', '雪'];

    const form = ref({
      monitorDate: '', monitorUser: '', weather: '', remark: ''
    });

    const speciesList = ref<any[]>([]);

    const typeTitleMap: Record<number, string> = {
      1: '🌲 乔木层',
      2: '🌿 灌木层',
      3: '🌱 草本层'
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
      try {
        const siteData = await request.get('/plant/monitor-site/page', { pageNo: 1, pageSize: 100 });
        const sites = siteData?.list || [];
        const allQuadrats: any[] = [];
        for (const site of sites) {
          try {
            const qs = await request.get('/plant/quadrat/list-by-site', { siteId: site.id });
            if (qs && Array.isArray(qs)) {
              for (const q of qs) {
                if (q.type === monitorType.value) {
                  allQuadrats.push({
                    id: q.id, name: q.name, code: q.code, type: q.type,
                    length: q.length, width: q.width, area: q.area || (q.length * q.width),
                    siteId: q.siteId, siteName: site.name, siteCode: site.code,
                    placeName: site.placeName, placeCode: site.placeCode,
                    longitude: site.longitude, latitude: site.latitude, altitude: site.altitude
                  });
                }
              }
            }
          } catch (e) { /* skip */ }
        }
        quadratOptions.value = allQuadrats;
      } catch (e) {
        console.log('加载样方失败', e);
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
          form.value.monitorDate = String(detail.monitorTime).substring(0, 10);
        }
        form.value.monitorUser = detail.monitorUser || '';
        form.value.weather = detail.weather || '';
        form.value.remark = detail.remark || '';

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

    const buildSpeciesPayload = () => {
      return speciesList.value.map((s: any) => {
        const item: any = {
          plantNameCn: s.plantNameCn, plantNameLat: s.plantNameLat || '',
          phenology: s.phenology || '', remark: s.remark || ''
        };
        if (s.id) item.id = s.id; // 编辑模式保留物种行ID
        if (monitorType.value === 1) {
          if (s.count) item.count = parseInt(s.count);
          if (s.dbh) item.dbh = parseFloat(s.dbh);
          if (s.height) item.height = parseFloat(s.height);
          if (s.branchHeight) item.branchHeight = parseFloat(s.branchHeight);
          if (s.crownLength) item.crownLength = parseFloat(s.crownLength);
          if (s.crownWidth) item.crownWidth = parseFloat(s.crownWidth);
        } else if (monitorType.value === 2) {
          if (s.clusterCount) item.clusterCount = parseInt(s.clusterCount);
          if (s.maxBaseDiameter) item.maxBaseDiameter = parseFloat(s.maxBaseDiameter);
          if (s.avgBaseDiameter) item.avgBaseDiameter = parseFloat(s.avgBaseDiameter);
          if (s.coverage) item.coverage = parseFloat(s.coverage);
          if (s.maxHeight) item.maxHeight = parseFloat(s.maxHeight);
          if (s.avgHeight) item.avgHeight = parseFloat(s.avgHeight);
        } else {
          if (s.density) item.density = parseFloat(s.density);
          if (s.coverage) item.coverage = parseFloat(s.coverage);
          if (s.abundance) item.abundance = parseFloat(s.abundance);
          if (s.maxHeight) item.maxHeight = parseFloat(s.maxHeight);
          if (s.avgHeight) item.avgHeight = parseFloat(s.avgHeight);
        }
        return item;
      });
    };

    const handleSubmit = async () => {
      if (!selectedQuadrat.value) {
        uni.showToast({ title: '请先选择样方', icon: 'none' }); return;
      }
      if (!form.value.monitorDate) {
        uni.showToast({ title: '请选择监测时间', icon: 'none' }); return;
      }
      if (!form.value.monitorUser) {
        uni.showToast({ title: '请填写调查人员', icon: 'none' }); return;
      }
      if (speciesList.value.length === 0 || speciesList.value.some(s => !s.plantNameCn)) {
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
        remark: form.value.remark,
        speciesData: mappedSpecies
      };

      submitting.value = true;
      try {
        if (isEdit.value && editId.value) {
          payload.id = editId.value;
          await request.put('/plant/monitor-record/update', payload);
          uni.showToast({ title: '更新成功！', icon: 'success' });
        } else {
          await request.post('/plant/monitor-record/create', payload);
          uni.showToast({ title: '提交成功！', icon: 'success' });
        }
        setTimeout(() => { uni.navigateBack(); }, 1500);
      } catch (e: any) {
        console.error('提交失败详情:', e);
        uni.showToast({ title: e?.message || '提交失败', icon: 'none', duration: 3000 });
      } finally {
        submitting.value = false;
      }
    };

    onMounted(() => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const opts = page?.$page?.options || page?.options || {};
      monitorType.value = parseInt(opts.type) || 1;

      // 检查编辑模式
      if (opts.id) {
        editId.value = parseInt(opts.id);
        isEdit.value = true;
      }

      fetchQuadrats();

      // 编辑模式下加载已有数据
      if (isEdit.value && editId.value) {
        loadExistingRecord(editId.value);
      }
    });

    return {
      monitorType, isEdit, submitting, quadratLoading, quadratOptions, selectedQuadrat, topBarStyle,
      form, speciesList, weathers, getTypeName, onDateChange, selectQuadrat,
      addSpecies, removeSpecies, handleSubmit
    };
  }
});
</script>

<style scoped>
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
</style>
