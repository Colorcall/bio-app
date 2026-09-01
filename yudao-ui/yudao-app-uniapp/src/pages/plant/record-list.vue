<template>
  <view class="page-root">
    <!-- 顶部动态背景 Banner -->
    <view class="top-bar" :style="topBarStyle">
      <view class="top-overlay"></view>
      <view class="top-content">
        <view class="top-row">
          <view>
            <text class="top-title">{{ typeTitleMap[monitorType] || '监测记录' }}</text>
            <text class="top-sub">查看已录入的监测数据，点击展开物种明细</text>
          </view>
          <view class="top-actions">
            <view class="top-action-btn glass-btn" @click="handleExport">
              <text class="action-icon">📥</text>
              <text class="action-label">导出表格</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 记录列表 -->
    <view class="list-scroll">
      <view v-if="loading" class="loading-box">
        <text class="loading-spinner">✨</text>
        <text>正在同步云端数据...</text>
      </view>
      <view v-else-if="records.length === 0" class="empty-box glass-card">
        <text class="empty-icon">📋</text>
        <text class="empty-text">暂无{{ getTypeName(monitorType) }}监测记录</text>
        <text class="empty-hint">轻触下方按钮开始野外录入</text>
      </view>
      <view v-else>
        <view class="record-card card-panel" v-for="(rec, idx) in records" :key="rec.id">
          <!-- 记录摘要行 -->
          <view class="rec-header" @click="toggleExpand(idx)">
            <view class="rec-info">
              <view class="rec-top-row">
                <text class="rec-time">{{ formatTime(rec.monitorTime) }}</text>
                <text class="rec-type-tag" :class="'tag-' + rec.type">{{ getTypeName(rec.type) }}</text>
              </view>
              <view class="rec-user-row">
                <text class="rec-user">🧑‍🌾 {{ rec.monitorUser || '--' }}</text>
                <text class="rec-summary" v-if="rec.speciesSummary">🌿 {{ rec.speciesSummary }}</text>
              </view>
              <view class="rec-meta-row">
                <view class="meta-chip" v-if="rec.quadratCode">
                  <text>📍 样方: {{ rec.quadratCode }}</text>
                </view>
                <view class="meta-chip" v-if="rec.weather">
                  <text>☁️ {{ rec.weather }}</text>
                </view>
                <view class="meta-chip" v-if="rec.speciesCount">
                  <text>📊 共{{ rec.speciesCount }}种</text>
                </view>
              </view>
            </view>
            <view class="expand-btn-box" :class="{ 'is-expanded': expandedIdx === idx }">
              <text class="expand-arrow">▼</text>
            </view>
          </view>

          <!-- 展开：物种明细 + 操作按钮 -->
          <view class="species-detail" :class="{ 'show-detail': expandedIdx === idx }">
            <view class="detail-inner" v-if="expandedIdx === idx">
              <view v-if="rec.speciesLoading" class="detail-loading"><text>加载物种数据...</text></view>
              <view v-else-if="!rec.speciesList || rec.speciesList.length === 0" class="detail-empty">
                <text>该记录暂未添加物种数据</text>
              </view>
              <view v-else>
                <view class="species-item" v-for="(sp, si) in rec.speciesList" :key="si">
                  <view class="sp-name-row">
                    <text class="sp-cn">{{ sp.plantNameCn || '--' }}</text>
                    <text class="sp-lat" v-if="sp.plantNameLat">{{ sp.plantNameLat }}</text>
                  </view>
                  
                  <!-- 乔木指标 -->
                  <view class="sp-metrics" v-if="rec.type === 1">
                    <view class="metric-box" v-if="sp.count"><text class="m-label">株数</text><text class="m-val">{{ sp.count }}</text></view>
                    <view class="metric-box" v-if="sp.dbh"><text class="m-label">胸径(cm)</text><text class="m-val">{{ sp.dbh }}</text></view>
                    <view class="metric-box" v-if="sp.height"><text class="m-label">树高(m)</text><text class="m-val">{{ sp.height }}</text></view>
                    <view class="metric-box" v-if="sp.branchHeight"><text class="m-label">枝下高(m)</text><text class="m-val">{{ sp.branchHeight }}</text></view>
                    <view class="metric-box" v-if="sp.crownLength"><text class="m-label">冠幅长(m)</text><text class="m-val">{{ sp.crownLength }}</text></view>
                    <view class="metric-box" v-if="sp.crownWidth"><text class="m-label">冠幅宽(m)</text><text class="m-val">{{ sp.crownWidth }}</text></view>
                  </view>
                  <!-- 灌木指标 -->
                  <view class="sp-metrics" v-else-if="rec.type === 2">
                    <view class="metric-box" v-if="sp.clusterCount"><text class="m-label">株丛数</text><text class="m-val">{{ sp.clusterCount }}</text></view>
                    <view class="metric-box" v-if="sp.maxBaseDiameter"><text class="m-label">最大基径(cm)</text><text class="m-val">{{ sp.maxBaseDiameter }}</text></view>
                    <view class="metric-box" v-if="sp.avgBaseDiameter"><text class="m-label">平均基径(cm)</text><text class="m-val">{{ sp.avgBaseDiameter }}</text></view>
                    <view class="metric-box" v-if="sp.coverage"><text class="m-label">盖度(%)</text><text class="m-val">{{ sp.coverage }}</text></view>
                    <view class="metric-box" v-if="sp.maxHeight"><text class="m-label">最大高(m)</text><text class="m-val">{{ sp.maxHeight }}</text></view>
                    <view class="metric-box" v-if="sp.avgHeight"><text class="m-label">平均高(m)</text><text class="m-val">{{ sp.avgHeight }}</text></view>
                  </view>
                  <!-- 草本指标 -->
                  <view class="sp-metrics" v-else-if="rec.type === 3">
                    <view class="metric-box" v-if="sp.density"><text class="m-label">密度(株/㎡)</text><text class="m-val">{{ sp.density }}</text></view>
                    <view class="metric-box" v-if="sp.coverage"><text class="m-label">盖度(%)</text><text class="m-val">{{ sp.coverage }}</text></view>
                    <view class="metric-box" v-if="sp.abundance"><text class="m-label">多度(%)</text><text class="m-val">{{ sp.abundance }}</text></view>
                    <view class="metric-box" v-if="sp.maxHeight"><text class="m-label">最大高(m)</text><text class="m-val">{{ sp.maxHeight }}</text></view>
                    <view class="metric-box" v-if="sp.avgHeight"><text class="m-label">平均高(m)</text><text class="m-val">{{ sp.avgHeight }}</text></view>
                  </view>
                  
                  <!-- 通用 -->
                  <view class="sp-metrics-row" v-if="sp.phenology || sp.remark">
                    <text class="metric-text" v-if="sp.phenology">🍂 物候: {{ sp.phenology }}</text>
                    <text class="metric-text" v-if="sp.remark">📝 备注: {{ sp.remark }}</text>
                  </view>
                </view>
              </view>

              <!-- 操作按钮区 -->
              <view class="action-bar">
                <view class="action-btn edit-btn" hover-class="btn-hover" @click.stop="handleEdit(rec)">
                  <text>✏️ 编辑记录</text>
                </view>
                <view class="action-btn delete-btn" hover-class="btn-hover" @click.stop="handleDelete(rec)">
                  <text>🗑️ 删除</text>
                </view>
              </view>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 新建监测按钮 -->
    <view class="fab-btn-premium" :class="'fab-type-' + monitorType" hover-class="btn-hover" @click="goToRecord">
      <view class="fab-icon-box">
        <text class="fab-icon">＋</text>
      </view>
      <text class="fab-text">新增{{ getTypeName(monitorType) }}</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { request } from '@/utils/request';

export default defineComponent({
  name: 'RecordList',
  setup() {
    const monitorType = ref(1);
    const loading = ref(false);
    const records = ref<any[]>([]);
    const expandedIdx = ref<number | null>(null);

    const typeTitleMap: Record<number, string> = {
      1: '🌲 乔木层监测记录',
      2: '🌿 灌木层监测记录',
      3: '🌱 草本层监测记录'
    };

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

    const getTypeName = (type: number) => ({ 1: '乔木层', 2: '灌木层', 3: '草本层' }[type] || '未知');

    const formatTime = (t: string) => {
      if (!t) return '--';
      return t.substring(0, 16).replace('T', ' ');
    };

    const fetchRecords = async () => {
      loading.value = true;
      try {
        const data = await request.get('/plant/monitor-record/page', {
          type: monitorType.value, pageNo: 1, pageSize: 50
        });
        if (data && data.list) {
          records.value = data.list.map((r: any) => ({
            ...r,
            speciesList: null,
            speciesLoading: false
          }));
        }
      } catch (e) {
        console.log('获取监测记录失败', e);
      } finally {
        loading.value = false;
      }
    };

    const toggleExpand = async (idx: number) => {
      if (expandedIdx.value === idx) {
        expandedIdx.value = null;
        return;
      }
      expandedIdx.value = idx;
      const rec = records.value[idx];
      if (rec.speciesList) return;

      rec.speciesLoading = true;
      try {
        const detail = await request.get('/plant/monitor-record/detail', { id: rec.id });
        if (detail && detail.speciesData && Array.isArray(detail.speciesData)) {
          rec.speciesList = detail.speciesData;
        } else if (detail && detail.monitorData) {
          try {
            const parsed = typeof detail.monitorData === 'string' ? JSON.parse(detail.monitorData) : detail.monitorData;
            rec.speciesList = parsed.speciesData || parsed.species || [];
          } catch (e) {
            rec.speciesList = [];
          }
        } else {
          rec.speciesList = [];
        }
      } catch (e) {
        console.error('获取物种详情失败', e);
        rec.speciesList = [];
      } finally {
        rec.speciesLoading = false;
      }
    };

    // ========== 编辑 ==========
    const handleEdit = (rec: any) => {
      uni.navigateTo({
        url: `/pages/plant/record?type=${rec.type}&id=${rec.id}`
      });
    };

    // ========== 删除 ==========
    const handleDelete = (rec: any) => {
      uni.showModal({
        title: '确认删除',
        content: `确定删除此条监测记录吗？\n${formatTime(rec.monitorTime)} - ${rec.monitorUser || ''}`,
        confirmColor: '#e53935',
        success: async (res) => {
          if (res.confirm) {
            try {
              await request.delete('/plant/monitor-record/delete', { id: rec.id });
              uni.showToast({ title: '删除成功', icon: 'success' });
              expandedIdx.value = null;
              fetchRecords();
            } catch (e: any) {
              uni.showToast({ title: e?.message || '删除失败', icon: 'none' });
            }
          }
        }
      });
    };

    // ========== 导出 ==========
    const handleExport = async () => {
      const typeNameMap: Record<number, string> = { 1: '乔木层', 2: '灌木层', 3: '草本层' };
      const typeName = typeNameMap[monitorType.value] || '植物';

      uni.showLoading({ title: '正在提取云端数据...' });

      try {
        const allRecords: any[] = [];
        let pageNo = 1;
        const pageSize = 100;
        while (true) {
          const data = await request.get('/plant/monitor-record/page', {
            type: monitorType.value, pageNo, pageSize
          });
          const list = data?.list || [];
          allRecords.push(...list);
          if (list.length < pageSize) break;
          pageNo++;
        }
        if (allRecords.length === 0) {
          uni.hideLoading();
          uni.showToast({ title: '暂无数据可导出', icon: 'none' });
          return;
        }

        const rows: any[][] = [];
        for (const rec of allRecords) {
          let speciesList: any[] = [];
          let d: any = rec;
          try {
            const detail = await request.get('/plant/monitor-record/detail', { id: rec.id });
            if (detail) {
              d = detail;
              if (detail.speciesData && Array.isArray(detail.speciesData)) {
                speciesList = detail.speciesData;
              }
            }
          } catch (e) { /* skip */ }

          const baseRow = [
            d.placeName || d.siteName || '',
            d.placeCode || d.sampleCode || '',
            d.plotArea || '',
            d.quadratCode || '',
            d.quadratSize || '',
            d.longitude || '',
            d.latitude || '',
            d.altitude || '',
            d.weather || '',
            d.monitorTime ? String(d.monitorTime).substring(0, 10) : '',
            d.monitorUser || '',
            d.remark || ''
          ];

          if (speciesList.length === 0) {
            rows.push([...baseRow]);
          } else {
            for (const sp of speciesList) {
              const speciesCols: any[] = [
                sp.plantNameCn || '',
                sp.plantNameLat || ''
              ];

              if (monitorType.value === 1) {
                speciesCols.push(
                  sp.count ?? '', sp.dbh ?? '', sp.height ?? '',
                  sp.branchHeight ?? '', sp.crownLength ?? '', sp.crownWidth ?? ''
                );
              } else if (monitorType.value === 2) {
                speciesCols.push(
                  sp.clusterCount ?? '', sp.maxBaseDiameter ?? '', sp.avgBaseDiameter ?? '',
                  sp.coverage ?? '', sp.maxHeight ?? '', sp.avgHeight ?? ''
                );
              } else {
                speciesCols.push(
                  sp.density ?? '', sp.coverage ?? '', sp.abundance ?? '',
                  sp.maxHeight ?? '', sp.avgHeight ?? ''
                );
              }

              speciesCols.push(sp.phenology || '', sp.remark || '');
              rows.push([...baseRow, ...speciesCols]);
            }
          }
        }

        const commonHeaders = ['地点名称', '样地编号', '样地面积', '样方编号', '样方长×宽', '经度', '纬度', '海拔', '天气', '调查日期', '调查人员', '记录备注'];
        let specHeaders: string[] = [];
        if (monitorType.value === 1) {
          specHeaders = ['中文名', '拉丁名', '株数', '胸径(cm)', '高度(m)', '枝下高(m)', '冠幅长(cm)', '冠幅宽(cm)', '物候期', '物种备注'];
        } else if (monitorType.value === 2) {
          specHeaders = ['中文名', '拉丁名', '株丛数', '最大基径(cm)', '平均基径(cm)', '盖度', '最大高度(m)', '平均高度(m)', '物候期', '物种备注'];
        } else {
          specHeaders = ['中文名', '拉丁名', '密度', '盖度', '多度', '最大高度', '平均高度', '物候期', '物种备注'];
        }
        const headers = [...commonHeaders, ...specHeaders];

        const escapeCsv = (val: any) => {
          const s = String(val ?? '');
          if (s.includes(',') || s.includes('"') || s.includes('\n')) {
            return '"' + s.replace(/"/g, '""') + '"';
          }
          return s;
        };
        const csvContent = '\uFEFF' + [headers, ...rows].map(row => row.map(escapeCsv).join(',')).join('\n');

        // #ifdef H5
        const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
        const blobUrl = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = blobUrl;
        link.download = `${typeName}生态监测记录.csv`;
        link.click();
        URL.revokeObjectURL(blobUrl);
        // #endif

        // #ifndef H5
        uni.showToast({ title: '请在电脑端管理后台导出', icon: 'none', duration: 2500 });
        return;
        // #endif

        uni.hideLoading();
        uni.showToast({ title: `导出成功，共 ${rows.length} 条记录`, icon: 'success' });
      } catch (e: any) {
        uni.hideLoading();
        uni.showToast({ title: e?.message || '导出失败', icon: 'none' });
      }
    };

    const goToRecord = () => {
      uni.navigateTo({
        url: `/pages/plant/record?type=${monitorType.value}`
      });
    };

    onShow(() => {
      const pages = getCurrentPages();
      const page = pages[pages.length - 1] as any;
      const opts = page?.$page?.options || page?.options || {};
      monitorType.value = parseInt(opts.type) || 1;
      expandedIdx.value = null;
      fetchRecords();
    });

    return {
      monitorType, loading, records, expandedIdx, typeTitleMap, topBarStyle,
      getTypeName, formatTime, toggleExpand, goToRecord,
      handleEdit, handleDelete, handleExport
    };
  }
});
</script>

<style scoped>
.page-root { 
  min-height: 100vh; 
  background: #f7fbfa; 
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
  padding-bottom: 200rpx;
}

/* 顶部 Banner */
.top-bar { 
  position: relative;
  height: 380rpx;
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
  padding: 60rpx 40rpx 0;
  height: 100%;
}

.top-row { 
  display: flex; 
  justify-content: space-between; 
  align-items: flex-start; 
}

.top-title { 
  font-size: 42rpx; 
  font-weight: 800; 
  color: #fff; 
  display: block; 
  text-shadow: 0 4rpx 12rpx rgba(0,0,0,0.2);
}

.top-sub { 
  font-size: 24rpx; 
  color: rgba(255,255,255,0.9); 
  margin-top: 12rpx; 
  display: block; 
  font-weight: 500;
}

.top-actions { 
  display: flex; 
  gap: 16rpx; 
}

.glass-btn {
  display: flex; 
  flex-direction: column; 
  align-items: center; 
  background: rgba(255,255,255,0.2); 
  backdrop-filter: blur(10px);
  border-radius: 16rpx; 
  padding: 12rpx 24rpx; 
  border: 1px solid rgba(255,255,255,0.3);
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.1);
}
.glass-btn .action-icon { color: #fff; font-size: 32rpx; margin-bottom: 4rpx;}
.glass-btn .action-label { font-size: 22rpx; color: #fff; font-weight: 600;}

/* 列表区 */
.list-scroll { 
  padding: 0 30rpx; 
  margin-top: -80rpx;
  position: relative;
  z-index: 10;
}

.loading-box, .empty-box { 
  display: flex; 
  flex-direction: column; 
  align-items: center; 
  padding: 100rpx 0; 
  color: #7f8c8d; 
}
.loading-spinner { font-size: 60rpx; animation: spin 2s linear infinite; margin-bottom: 20rpx;}
@keyframes spin { 100% { transform: rotate(360deg); } }

.empty-icon { font-size: 100rpx; margin-bottom: 20rpx; opacity: 0.8;}
.empty-text { font-size: 30rpx; font-weight: 700; color: #2c3e50; }
.empty-hint { font-size: 24rpx; margin-top: 10rpx; }

/* 卡片基类 */
.card-panel {
  background: #ffffff;
  border-radius: 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(0, 0, 0, 0.05);
  margin-bottom: 30rpx;
  overflow: hidden;
  border: 1px solid rgba(0,0,0,0.02);
}
.glass-card {
  background: rgba(255,255,255,0.8);
  backdrop-filter: blur(20px);
}

.rec-header { 
  display: flex; 
  align-items: center; 
  padding: 32rpx 36rpx; 
}
.rec-info { flex: 1; }
.rec-top-row { display: flex; align-items: center; gap: 16rpx; margin-bottom: 12rpx; }
.rec-time { font-size: 32rpx; font-weight: 800; color: #1c2833; }

.rec-type-tag { font-size: 20rpx; padding: 4rpx 16rpx; border-radius: 12rpx; color: #fff; font-weight: 600; }
.tag-1 { background: linear-gradient(135deg, #e53935, #ef5350); }
.tag-2 { background: linear-gradient(135deg, #f57c00, #ff9800); }
.tag-3 { background: linear-gradient(135deg, #2e7d32, #4caf50); }

.rec-user-row {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-bottom: 16rpx;
}
.rec-user { font-size: 24rpx; color: #7f8c8d; font-weight: 500;}
.rec-summary { font-size: 24rpx; color: #43a047; font-weight: 600;}

.rec-meta-row { display: flex; gap: 16rpx; flex-wrap: wrap; }
.meta-chip { 
  font-size: 20rpx; 
  color: #546e7a; 
  background: #f0f4f8; 
  padding: 6rpx 16rpx; 
  border-radius: 12rpx; 
  font-weight: 500;
}

.expand-btn-box {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: #f8f9fa;
  display: flex;
  justify-content: center;
  align-items: center;
  transition: all 0.3s ease;
}
.expand-btn-box.is-expanded {
  background: #e8f5e9;
  transform: rotate(180deg);
}
.expand-arrow { font-size: 24rpx; color: #7f8c8d; }
.is-expanded .expand-arrow { color: #2e7d32; }

/* 展开区域 */
.species-detail {
  max-height: 0;
  opacity: 0;
  overflow: hidden;
  transition: all 0.4s ease;
}
.species-detail.show-detail {
  max-height: 2000px;
  opacity: 1;
}

.detail-inner {
  border-top: 1px solid #f0f0f0; 
  padding: 20rpx 36rpx 30rpx; 
  background: #fafcfb;
}

.detail-loading, .detail-empty { text-align: center; padding: 30rpx 0; color: #95a5a6; font-size: 24rpx; font-weight: 500;}
.species-item { padding: 24rpx 0; border-bottom: 1px dashed #e0e0e0; }
.species-item:last-child { border-bottom: none; padding-bottom: 0;}

.sp-name-row { display: flex; align-items: baseline; gap: 16rpx; margin-bottom: 16rpx; }
.sp-cn { font-size: 30rpx; font-weight: 800; color: #1b5e20; }
.sp-lat { font-size: 22rpx; color: #7f8c8d; font-style: italic; }

.sp-metrics { 
  display: flex; 
  flex-wrap: wrap; 
  gap: 16rpx; 
}

.metric-box {
  background: #fff;
  border: 1px solid #e8f5e9;
  border-radius: 12rpx;
  padding: 8rpx 16rpx;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  min-width: 120rpx;
  box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.02);
}

.m-label { font-size: 18rpx; color: #95a5a6; margin-bottom: 4rpx; }
.m-val { font-size: 24rpx; font-weight: 700; color: #2e7d32; }

.sp-metrics-row {
  margin-top: 16rpx;
  background: #f8f9fa;
  padding: 12rpx 16rpx;
  border-radius: 12rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}
.metric-text { font-size: 22rpx; color: #546e7a; }

/* 操作按钮区 */
.action-bar { 
  display: flex; 
  gap: 24rpx; 
  margin-top: 30rpx; 
}
.action-btn { 
  flex: 1; 
  text-align: center; 
  padding: 20rpx 0; 
  border-radius: 16rpx; 
  font-size: 26rpx; 
  font-weight: 700;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}
.edit-btn { background: #fff; color: #1976d2; border: 1px solid #bbdefb; }
.delete-btn { background: #fff; color: #d32f2f; border: 1px solid #ffcdd2; }

/* 悬浮按钮 */
.fab-btn-premium { 
  position: fixed; 
  bottom: 80rpx; 
  left: 50%;
  transform: translateX(-50%);
  color: #fff; 
  display: flex; 
  align-items: center; 
  padding: 16rpx 40rpx 16rpx 20rpx; 
  border-radius: 60rpx; 
  z-index: 99; 
}
.fab-icon-box {
  width: 60rpx;
  height: 60rpx;
  background: rgba(255,255,255,0.25);
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-right: 16rpx;
}
.fab-icon { font-size: 40rpx; font-weight: 300;}
.fab-text { font-size: 30rpx; font-weight: 700; letter-spacing: 1rpx;}

.fab-type-1 { background: linear-gradient(135deg, #c62828, #e53935); box-shadow: 0 12rpx 30rpx rgba(198,40,40,0.4); }
.fab-type-2 { background: linear-gradient(135deg, #ef6c00, #fb8c00); box-shadow: 0 12rpx 30rpx rgba(239,108,0,0.4); }
.fab-type-3 { background: linear-gradient(135deg, #2e7d32, #43a047); box-shadow: 0 12rpx 30rpx rgba(46,125,50,0.4); }

.btn-hover { opacity: 0.85; transform: scale(0.98); }
</style>
