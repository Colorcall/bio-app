<template>
  <view class="page-root field-page">
    <!-- 顶部动态背景 Banner -->
    <view class="top-bar">
      <view class="top-content">
        <text class="field-kicker">FIELD RECORDS / 监测档案</text>
        <view class="top-row">
          <view>
            <text class="top-title">{{ typeTitleMap[monitorType] || '监测记录' }}</text>
            <text class="top-sub">正式监测记录 · 点击卡片查看详情</text>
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
      <view class="record-search"><uni-icons type="search" size="19" color="#7c8d76" /><input v-model="searchQuery" placeholder="搜索已加载记录：样方、人员、日期" /></view>
      <view class="list-caption"><text>已加载 {{ records.length }} 条记录</text><text @click="openSubmissions" class="field-link">查看提交进度 ›</text></view>
      <view v-if="loading" class="loading-box">
        <uni-icons class="loading-spinner" type="spinner-cycle" size="27" color="#809d70" />
        <text>正在同步云端数据...</text>
      </view>
      <view v-else-if="loadError" class="field-error" @click="fetchRecords">{{ loadError }} · 点击重试</view>
      <view v-else-if="records.length === 0" class="empty-box glass-card">
        <uni-icons type="compose" size="42" color="#809d70" />
        <text class="empty-text">暂无{{ getTypeName(monitorType) }}监测记录</text>
        <text class="empty-hint">轻触下方按钮开始野外录入</text>
      </view>
      <view v-else>
        <view v-if="!filteredRecords.length" class="field-empty">没有匹配的记录，请换一个关键词。</view>
        <view class="record-card card-panel" v-for="{ rec, idx } in filteredRecords" :key="rec.id">
          <!-- 记录摘要行 -->
          <view class="rec-header" @click="toggleExpand(idx)">
            <view class="record-thumbnail"><image v-if="rec.samplePhoto && !rec.thumbFailed" :src="rec.samplePhoto" mode="aspectFill" @error="rec.thumbFailed = true" /><uni-icons v-else type="compose" size="25" color="#648257" /></view>
            <view class="rec-info">
              <view class="rec-top-row">
                <text class="rec-time">{{ formatTime(rec.monitorTime) }}</text>
                <text class="rec-type-tag" :class="'tag-' + rec.type">{{ getTypeName(rec.type) }}</text>
              </view>
              <view class="rec-user-row">
                <text class="rec-user">调查人 · {{ rec.monitorUser || '--' }}</text>
                <text class="rec-summary" v-if="rec.speciesSummary">{{ rec.speciesSummary }}</text>
              </view>
              <view class="rec-meta-row">
                <view class="meta-chip" v-if="rec.quadratCode">
                  <text>样方 · {{ rec.quadratCode }}</text>
                </view>
                <view class="meta-chip" v-if="rec.weather">
                  <text>{{ rec.weather }}</text>
                </view>
                <view class="meta-chip" v-if="rec.speciesCount">
                  <text>共{{ rec.speciesCount }}种</text>
                </view>
              </view>
            </view>
            <view class="expand-btn-box" :class="{ 'is-expanded': expandedIdx === idx }">
              <uni-icons class="expand-arrow" type="bottom" size="16" color="#5f7c5c" />
            </view>
          </view>

          <!-- 展开：物种明细 + 操作按钮 -->
          <view class="species-detail" :class="{ 'show-detail': expandedIdx === idx }">
            <view class="detail-inner" v-if="expandedIdx === idx">
              <view class="detail-section-head"><text class="detail-section-title">现场照片</text><text class="detail-section-caption">FIELD PHOTO</text></view>
              <view v-if="rec.samplePhoto && !rec.photoFailed" class="record-photo-card" @click.stop="previewRecordPhoto(rec.samplePhoto)">
                <image class="record-photo" :src="rec.samplePhoto" mode="aspectFill" @error="rec.photoFailed = true" />
                <view class="record-photo-caption">
                  <text>样方现场照片</text>
                  <text class="record-photo-tip">点击查看大图</text>
                </view>
              </view>
              <view v-else class="detail-empty" @click="rec.photoFailed = false">{{ rec.photoFailed ? '照片暂时无法加载，点击重试' : '未附现场照片' }}</view>
              <view class="detail-section-head"><text class="detail-section-title">调查档案</text><text class="detail-section-caption">FIELD NOTES</text></view>
              <view class="detail-info-grid"><view v-for="item in basicInfo(rec)" :key="item.label"><text>{{ item.label }}</text><text>{{ item.value }}</text></view></view>
              <text v-if="rec.detail?.remark || rec.remark" class="detail-remark">备注：{{ rec.detail?.remark || rec.remark }}</text>
              <view class="detail-section-head"><text class="detail-section-title">物种与监测指标</text><text class="detail-section-caption">OBSERVATIONS</text></view>
              <view v-if="rec.speciesLoading" class="detail-loading"><text>加载物种数据...</text></view>
              <view v-else-if="rec.detailError" class="field-error" @click="retryDetail(idx)">详情加载失败 · 点击重试</view>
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
                    <view class="metric-box" v-if="sp.count != null && sp.count !== ''"><text class="m-label">株数</text><text class="m-val">{{ sp.count }}</text></view>
                    <view class="metric-box" v-if="sp.dbh != null && sp.dbh !== ''"><text class="m-label">胸径(cm)</text><text class="m-val">{{ sp.dbh }}</text></view>
                    <view class="metric-box" v-if="sp.height != null && sp.height !== ''"><text class="m-label">树高(m)</text><text class="m-val">{{ sp.height }}</text></view>
                    <view class="metric-box" v-if="sp.branchHeight != null && sp.branchHeight !== ''"><text class="m-label">枝下高(m)</text><text class="m-val">{{ sp.branchHeight }}</text></view>
                    <view class="metric-box" v-if="sp.crownLength != null && sp.crownLength !== ''"><text class="m-label">冠幅长(m)</text><text class="m-val">{{ sp.crownLength }}</text></view>
                    <view class="metric-box" v-if="sp.crownWidth != null && sp.crownWidth !== ''"><text class="m-label">冠幅宽(m)</text><text class="m-val">{{ sp.crownWidth }}</text></view>
                  </view>
                  <!-- 灌木指标 -->
                  <view class="sp-metrics" v-else-if="rec.type === 2">
                    <view class="metric-box" v-if="sp.clusterCount != null && sp.clusterCount !== ''"><text class="m-label">株丛数</text><text class="m-val">{{ sp.clusterCount }}</text></view>
                    <view class="metric-box" v-if="sp.maxBaseDiameter != null && sp.maxBaseDiameter !== ''"><text class="m-label">最大基径(cm)</text><text class="m-val">{{ sp.maxBaseDiameter }}</text></view>
                    <view class="metric-box" v-if="sp.avgBaseDiameter != null && sp.avgBaseDiameter !== ''"><text class="m-label">平均基径(cm)</text><text class="m-val">{{ sp.avgBaseDiameter }}</text></view>
                    <view class="metric-box" v-if="sp.coverage != null && sp.coverage !== ''"><text class="m-label">盖度(%)</text><text class="m-val">{{ sp.coverage }}</text></view>
                    <view class="metric-box" v-if="sp.maxHeight != null && sp.maxHeight !== ''"><text class="m-label">最大高(m)</text><text class="m-val">{{ sp.maxHeight }}</text></view>
                    <view class="metric-box" v-if="sp.avgHeight != null && sp.avgHeight !== ''"><text class="m-label">平均高(m)</text><text class="m-val">{{ sp.avgHeight }}</text></view>
                  </view>
                  <!-- 草本指标 -->
                  <view class="sp-metrics" v-else-if="rec.type === 3">
                    <view class="metric-box" v-if="sp.density != null && sp.density !== ''"><text class="m-label">密度(株/㎡)</text><text class="m-val">{{ sp.density }}</text></view>
                    <view class="metric-box" v-if="sp.coverage != null && sp.coverage !== ''"><text class="m-label">盖度(%)</text><text class="m-val">{{ sp.coverage }}</text></view>
                    <view class="metric-box" v-if="sp.abundance != null && sp.abundance !== ''"><text class="m-label">多度(%)</text><text class="m-val">{{ sp.abundance }}</text></view>
                    <view class="metric-box" v-if="sp.maxHeight != null && sp.maxHeight !== ''"><text class="m-label">最大高(m)</text><text class="m-val">{{ sp.maxHeight }}</text></view>
                    <view class="metric-box" v-if="sp.avgHeight != null && sp.avgHeight !== ''"><text class="m-label">平均高(m)</text><text class="m-val">{{ sp.avgHeight }}</text></view>
                  </view>
                  
                  <!-- 通用 -->
                  <view class="sp-metrics-row" v-if="sp.phenology || sp.remark">
                    <text class="metric-text" v-if="sp.phenology">物候: {{ sp.phenology }}</text>
                    <text class="metric-text" v-if="sp.remark">备注: {{ sp.remark }}</text>
                  </view>
                </view>
              </view>

              <!-- 操作按钮区 -->
              <view class="action-bar">
                <view class="action-btn" @click.stop="viewMap(rec)"><text>地图位置</text></view>
                <view class="action-btn edit-btn" hover-class="btn-hover" @click.stop="handleEdit(rec)">
                  <text>编辑记录</text>
                </view>
                <view class="action-btn delete-btn" hover-class="btn-hover" @click.stop="handleDelete(rec)">
                  <text>删除记录</text>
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
import { formatFieldDate } from '@/utils/field-date';
import { surveyMapUrl } from '@/api/webgis/survey-records';

export default defineComponent({
  name: 'RecordList',
  setup() {
    const viewMap = (rec: any) => uni.navigateTo({ url: surveyMapUrl('plant', rec.id) });
    const monitorType = ref(1);
    const loading = ref(false);
    const records = ref<any[]>([]);
    const expandedIdx = ref<number | null>(null);
    const searchQuery = ref(''), loadError = ref('');
    const filteredRecords = computed(() => records.value.map((rec, idx) => ({ rec, idx })).filter(({ rec }) => `${rec.quadratCode || ''} ${rec.monitorUser || ''} ${formatFieldDate(rec.monitorTime)} ${rec.speciesSummary || ''}`.toLowerCase().includes(searchQuery.value.trim().toLowerCase())));
    const openSubmissions = () => uni.navigateTo({ url: '/pages/submission/list' });
    const basicInfo = (rec: any) => {
      const data = { ...rec, ...rec.detail };
      return [
        { label: '调查日期', value: formatFieldDate(data.monitorTime) || '未填写' },
        { label: '调查人员', value: data.monitorUser || '未填写' },
        { label: '样方编号', value: data.quadratCode || '未填写' },
        { label: '调查地点', value: data.placeName || '未填写' },
        { label: '天气', value: data.weather || '未填写' },
        { label: '样方面积', value: data.plotArea != null && data.plotArea !== '' ? `${data.plotArea} ㎡` : '未填写' },
        { label: '经度', value: data.longitude ?? '未填写' },
        { label: '纬度', value: data.latitude ?? '未填写' }
      ];
    };

    const typeTitleMap: Record<number, string> = {
      1: '乔木层监测记录',
      2: '灌木层监测记录',
      3: '草本层监测记录'
    };


    const getTypeName = (type: number) => ({ 1: '乔木层', 2: '灌木层', 3: '草本层' }[type] || '未知');

    const formatTime = (t: unknown) => formatFieldDate(t) || '日期未填写';

    const previewRecordPhoto = (url: string) => {
      if (!url) return;
      uni.previewImage({ current: url, urls: [url] });
    };

    const fetchRecords = async () => {
      loading.value = true;
      loadError.value = '';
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
        loadError.value = '记录加载失败，请检查网络';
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
      rec.detailError = false;
      try {
        const detail = await request.get('/plant/monitor-record/detail', { id: rec.id });
        if (!detail) throw new Error('记录不存在');
        rec.detail = detail;
        rec.samplePhoto = detail.samplePhoto || rec.samplePhoto;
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
        rec.detailError = true;
        rec.speciesList = null;
      } finally {
        rec.speciesLoading = false;
      }
    };

    const retryDetail = (idx: number) => { expandedIdx.value = null; toggleExpand(idx); };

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
      monitorType.value = parseInt(opts.type || opts.monitorType) || 1;
      expandedIdx.value = null;
      fetchRecords();
    });

    return {
      searchQuery, filteredRecords, loadError, fetchRecords, retryDetail, basicInfo, openSubmissions,
      monitorType, loading, records, expandedIdx, typeTitleMap,
      getTypeName, formatTime, previewRecordPhoto, toggleExpand, goToRecord,
      handleEdit, handleDelete, handleExport, viewMap
    };
  }
});
</script>

<style scoped>
.page-root { min-height: 100vh; background: #f7f8f4; padding-bottom: calc(180rpx + env(safe-area-inset-bottom)); }
.top-content { padding: 32rpx 28rpx 26rpx; }.field-kicker { font-size: 19rpx; color: #7b8b77; letter-spacing: 2rpx; }.top-row { display: flex; justify-content: space-between; align-items: center; gap: 16rpx; margin-top: 15rpx; }.top-row>view:first-child { min-width: 0; flex: 1; }.top-title { display: block; font-size: 40rpx; color: #213f2e; font-weight: 700; }.top-sub { display: block; color: #6f806a; font-size: 24rpx; line-height: 1.6; margin-top: 12rpx; }.glass-btn { background: #e6eeda; border-radius: 12rpx; padding: 22rpx 18rpx; }.action-icon { display: none; }.action-label { color: #476e47; font-size: 24rpx; white-space: nowrap; }
.list-scroll { padding: 0 28rpx; }.record-search { display: flex; gap: 14rpx; align-items: center; background: white; border: 1px solid #dfe7d9; border-radius: 14rpx; padding: 18rpx 20rpx; }.record-search input { flex: 1; min-width: 0; font-size: 25rpx; height: 48rpx; }.list-caption { display: flex; justify-content: space-between; align-items: center; gap: 12rpx; padding: 24rpx 2rpx; color: #7a8b72; font-size: 23rpx; }
.loading-box,.empty-box { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 80rpx 24rpx; gap: 18rpx; color: #7a8b72; text-align: center; font-size: 25rpx; }.empty-box { border: 1px dashed #d2dec6; background: #edf2e6; border-radius: 18rpx; }.empty-text { font-size: 29rpx; color: #385b3b; font-weight: 600; }.empty-hint { font-size: 24rpx; color: #718868; }
.record-card { background: white; border: 1px solid #dde5d6; border-radius: 22rpx; margin-bottom: 22rpx; overflow: hidden; }.rec-header { display: flex; align-items: center; padding: 24rpx; gap: 20rpx; }.record-thumbnail { width: 106rpx; height: 138rpx; border-radius: 12rpx; flex-shrink: 0; background: #e8efdf; display: flex; align-items: center; justify-content: center; overflow: hidden; }.record-thumbnail image { width: 100%; height: 100%; }.rec-info { flex: 1; min-width: 0; }.rec-top-row { display: flex; flex-wrap: wrap; align-items: center; gap: 10rpx; margin-bottom: 12rpx; }.rec-time { display: block; font-size: 28rpx; font-weight: 650; color: #253e2d; }.rec-type-tag { background: #eaf2e3; color: #54713f; border-radius: 7rpx; padding: 4rpx 10rpx; font-size: 21rpx; }.rec-user-row { display: flex; flex-wrap: wrap; gap: 8rpx; margin-bottom: 12rpx; }.rec-user,.rec-summary { font-size: 24rpx; color: #73836a; overflow-wrap: anywhere; }.rec-meta-row { display: flex; flex-wrap: wrap; gap: 8rpx; }.meta-chip { background: #f2f5ed; color: #698159; border-radius: 7rpx; padding: 5rpx 9rpx; font-size: 21rpx; }.expand-btn-box { width: 48rpx; height: 72rpx; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }.expand-btn-box.is-expanded { transform: rotate(180deg); }
.species-detail { max-height: 0; opacity: 0; overflow: hidden; }.species-detail.show-detail { max-height: none; opacity: 1; }.detail-inner { border-top: 1px solid #edf0e6; padding: 0 24rpx 26rpx; background: #fff; }.detail-section-head { display: flex; align-items: center; justify-content: space-between; gap: 10rpx; padding: 28rpx 0 20rpx; }.detail-section-title { font-size: 28rpx; font-weight: 600; color: #2a4730; }.detail-section-title::before { content: ''; display: inline-block; width: 5rpx; height: 23rpx; background: #96aa70; vertical-align: middle; margin-right: 12rpx; border-radius: 3rpx; }.detail-section-caption { font-size: 18rpx; letter-spacing: 2rpx; color: #99a48b; }
.record-photo-card { position: relative; overflow: hidden; border-radius: 15rpx; background: #eef2e8; }.record-photo { display: block; width: 100%; height: 380rpx; }.record-photo-caption { position: absolute; left: 0; right: 0; bottom: 0; display: flex; justify-content: space-between; gap: 14rpx; padding: 38rpx 20rpx 18rpx; background: linear-gradient(transparent,#142f20c9); color: #fff; font-size: 24rpx; }.record-photo-tip { font-size: 22rpx; color: #e7eadf; }
.detail-info-grid { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 24rpx 20rpx; background: #f3f5ef; padding: 24rpx; border-radius: 14rpx; }.detail-info-grid text { display: block; font-size: 26rpx; overflow-wrap: anywhere; color: #344e37; }.detail-info-grid text:first-child { font-size: 23rpx; color: #7a8a70; margin-bottom: 9rpx; }.detail-remark { display: block; color: #7c714e; background: #f7f2e6; border-left: 4rpx solid #cfbb83; border-radius: 0 10rpx 10rpx 0; padding: 20rpx; margin-top: 22rpx; font-size: 25rpx; line-height: 1.7; overflow-wrap: anywhere; }.detail-loading,.detail-empty { padding: 32rpx 20rpx; text-align: center; color: #7b8a72; font-size: 24rpx; background: #f3f5ee; border-radius: 12rpx; }
.species-item { background: #f7f9f3; border: 1px solid #e3eadb; padding: 24rpx; border-radius: 16rpx; margin-bottom: 20rpx; }.sp-name-row { display: flex; flex-direction: column; gap: 7rpx; margin-bottom: 22rpx; }.sp-cn { font-size: 33rpx; font-weight: 650; color: #345a39; }.sp-lat { font-size: 24rpx; color: #7e9172; font-style: italic; overflow-wrap: anywhere; }.sp-metrics { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 14rpx; }.metric-box { display: flex; flex-direction: column; min-width: 0; padding: 17rpx; background: #fff; border-radius: 10rpx; border: 1px solid #e5eadd; }.m-label { font-size: 23rpx; color: #77856d; }.m-val { font-size: 34rpx; font-weight: 650; margin-top: 7rpx; color: #325938; font-variant-numeric: tabular-nums; }.sp-metrics-row { display: flex; flex-direction: column; gap: 10rpx; margin-top: 18rpx; }.metric-text { color: #6a7c5e; font-size: 24rpx; overflow-wrap: anywhere; }
.action-bar { display: flex; gap: 16rpx; padding-top: 24rpx; margin-top: 8rpx; border-top: 1px solid #e7ecdf; }.action-btn { flex: 1; text-align: center; padding: 23rpx 0; border-radius: 12rpx; font-size: 26rpx; }.edit-btn { background: #eaf2e3; color: #426641; }.delete-btn { background: transparent; color: #ac6757; border: 1px solid #e7d9d0; }
.fab-btn-premium { position: fixed; display: flex; align-items: center; justify-content: center; gap: 12rpx; left: 28rpx; right: 28rpx; bottom: calc(24rpx + env(safe-area-inset-bottom)); z-index: 99; border-radius: 16rpx; background: #21573f; color: white; box-shadow: 0 6rpx 20rpx #204c2922; padding: 23rpx; }.fab-icon-box { display: flex; align-items: center; justify-content: center; }.fab-icon { font-size: 38rpx; line-height: 1.1; }.fab-text { font-size: 28rpx; font-weight: 600; }.btn-hover { opacity: .85; }
@media (prefers-reduced-motion: no-preference) { .species-detail { transition: opacity .18s; }.expand-btn-box { transition: transform .18s; } }
</style>
