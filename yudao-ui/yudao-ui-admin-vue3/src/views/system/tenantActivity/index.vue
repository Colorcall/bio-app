<template>
  <ContentWrap>
    <div class="tenant-activity-dashboard">
      <!-- 页面标题 -->
      <div class="dashboard-header">
        <div class="header-title">
          <Icon icon="ep:monitor" class="title-icon" />
          <span>{{ isSuperAdmin ? '租户活动看板' : '租户经营概览' }}</span>
          <el-tag v-if="isSuperAdmin" type="danger" size="small" class="admin-tag">超级管理员</el-tag>
          <el-tag v-else type="success" size="small" class="admin-tag">{{ myActivity?.tenantName }}</el-tag>
        </div>
        <div class="header-actions">
          <span class="last-refresh" v-if="lastRefreshTime">
            上次刷新：{{ formatDate(lastRefreshTime) }}
          </span>
          <el-button type="primary" :loading="loading" @click="fetchData" :icon="RefreshRight">
            刷新
          </el-button>
        </div>
      </div>

      <!-- 全局统计汇总 -->
      <el-row :gutter="16" class="summary-row" v-loading="loading">
        <el-col :span="4">
          <div class="summary-card card-blue">
            <div class="card-icon"><Icon icon="ep:office-building" /></div>
            <div class="card-content">
              <div class="card-value">{{ tenantList.length }}</div>
              <div class="card-label">活跃租户</div>
            </div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="summary-card card-green">
            <div class="card-icon"><Icon icon="ep:collection-tag" /></div>
            <div class="card-content">
              <div class="card-value">{{ totalSpecies }}</div>
              <div class="card-label">物种总数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="summary-card card-purple">
            <div class="card-icon"><Icon icon="ep:camera" /></div>
            <div class="card-content">
              <div class="card-value">{{ totalMedia }}</div>
              <div class="card-label">媒体总数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="summary-card card-orange">
            <div class="card-icon"><Icon icon="ep:data-line" /></div>
            <div class="card-content">
              <div class="card-value">{{ totalMonitor }}</div>
              <div class="card-label">监测记录</div>
            </div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="summary-card card-teal">
            <div class="card-icon"><Icon icon="ep:user" /></div>
            <div class="card-content">
              <div class="card-value">{{ totalUsers }}</div>
              <div class="card-label">总用户数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="4">
          <div class="summary-card card-red">
            <div class="card-icon"><Icon icon="ep:coordinate" /></div>
            <div class="card-content">
              <div class="card-value">{{ totalRoles }}</div>
              <div class="card-label">总角色数</div>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 租户视图：直接显示当前租户详情 -->
      <div v-if="!isSuperAdmin && myActivity" class="tenant-view-wrap" v-loading="loading">
        <el-row :gutter="20">
          <el-col :span="8">
            <div class="section-title"><Icon icon="ep:pie-chart" /> 资源分布</div>
            <div class="detail-stats-card">
              <el-descriptions :column="1" border size="default" direction="vertical">
                <el-descriptions-item label="🌿 植物物种">{{ myActivity.plantCount }}</el-descriptions-item>
                <el-descriptions-item label="🐾 动物物种">{{ myActivity.animalCount }}</el-descriptions-item>
                <el-descriptions-item label="👤 系统用户">{{ myActivity.userCount }}</el-descriptions-item>
                <el-descriptions-item label="🔑 系统角色">{{ myActivity.roleCount }}</el-descriptions-item>
                <el-descriptions-item label="📍 业务样地">{{ myActivity.plantSiteCount }}</el-descriptions-item>
                <el-descriptions-item label="📋 监测记录">{{ (myActivity.plantMonitorCount || 0) + (myActivity.animalMonitorCount || 0) }}</el-descriptions-item>
                <el-descriptions-item label="📷 媒体文件">{{ myActivity.mediaCount }}</el-descriptions-item>
              </el-descriptions>
            </div>
          </el-col>
          <el-col :span="16">
            <div class="section-title"><Icon icon="ep:timer" /> 最近动态（干了什么）</div>
            <div class="timeline-wrap">
              <el-timeline v-if="myActivity.recentActivities?.length > 0">
                <el-timeline-item
                  v-for="(item, idx) in myActivity.recentActivities"
                  :key="idx"
                  :timestamp="formatDate(item.createTime)"
                  placement="top"
                  :type="getActivityType(item.type)"
                >
                  <div class="timeline-content">
                    <el-tag :type="getActivityTagType(item.type)" size="small" class="activity-tag">
                      {{ item.typeLabel }}
                    </el-tag>
                    <span class="activity-name">{{ item.name }}</span>
                    <span class="activity-creator" v-if="item.creator">
                      by {{ item.creator }}
                    </span>
                  </div>
                </el-timeline-item>
              </el-timeline>
              <el-empty v-else description="暂无操作记录" />
            </div>
          </el-col>
        </el-row>
      </div>

      <!-- 管理员视图：租户卡片列表 -->
      <template v-if="isSuperAdmin">
        <div class="section-title">
          <Icon icon="ep:tickets" />
          <span>各租户动态</span>
          <el-input
            v-model="searchKeyword"
            placeholder="搜索租户名称..."
            style="width: 220px; margin-left: 16px;"
            clearable
            :prefix-icon="Search"
            size="small"
          />
        </div>

      <el-row :gutter="16" v-loading="loading" class="tenant-cards">
        <el-col
          v-for="tenant in filteredTenants"
          :key="tenant.tenantId"
          :xl="8" :lg="8" :md="12" :sm="24"
          class="tenant-card-col"
        >
          <div class="tenant-card" :class="{ 'card-disabled': tenant.status === 1 }">
            <!-- 租户头部 -->
            <div class="tenant-card-header">
              <div class="tenant-info">
                <el-avatar :size="40" class="tenant-avatar">
                  {{ tenant.tenantName?.charAt(0) || 'T' }}
                </el-avatar>
                <div class="tenant-meta">
                  <div class="tenant-name">{{ tenant.tenantName }}</div>
                  <div class="tenant-contact">
                    <Icon icon="ep:user" class="meta-icon" />{{ tenant.contactName || '未设置' }}
                  </div>
                </div>
              </div>
              <div class="tenant-status-wrap">
                <el-tag :type="tenant.status === 0 ? 'success' : 'danger'" size="small">
                  {{ tenant.status === 0 ? '正常' : '停用' }}
                </el-tag>
              </div>
            </div>

            <!-- 最近7天活动提示 -->
            <div class="recent-badge" v-if="tenant.recentSpeciesAdded > 0 || tenant.recentMonitorAdded > 0">
              <el-tag type="warning" size="small" effect="plain">
                近7天：+{{ tenant.recentSpeciesAdded }} 物种 / +{{ tenant.recentMonitorAdded }} 监测
              </el-tag>
            </div>

            <!-- 统计数据网格 -->
            <div class="stats-grid">
              <div class="stat-item">
                <div class="stat-value text-green">{{ tenant.plantCount }}</div>
                <div class="stat-label">🌿 植物</div>
              </div>
              <div class="stat-item">
                <div class="stat-value text-blue">{{ tenant.animalCount }}</div>
                <div class="stat-label">🐾 动物</div>
              </div>
              <div class="stat-item">
                <div class="stat-value text-orange">{{ tenant.fungiCount }}</div>
                <div class="stat-label">🍄 真菌</div>
              </div>
              <div class="stat-item">
                <div class="stat-value text-teal">{{ tenant.userCount }}</div>
                <div class="stat-label">👤 用户</div>
              </div>
              <div class="stat-item">
                <div class="stat-value text-red">{{ tenant.roleCount }}</div>
                <div class="stat-label">🔑 角色</div>
              </div>
              <div class="stat-item">
                <div class="stat-value text-purple">{{ (tenant.plantMonitorCount || 0) + (tenant.animalMonitorCount || 0) }}</div>
                <div class="stat-label">📋 监测</div>
              </div>
            </div>

            <!-- 最后活跃 -->
            <div class="last-active">
              <Icon icon="ep:clock" class="clock-icon" />
              <span v-if="tenant.lastActiveTime">
                最近活动：{{ formatRelativeTime(tenant.lastActiveTime) }}
              </span>
              <span v-else class="no-activity">暂无操作记录</span>
            </div>

            <!-- 操作按钮 -->
            <div class="card-actions">
              <el-button
                type="primary"
                size="small"
                plain
                @click="openDetail(tenant)"
                :icon="View"
              >
                查看详情
              </el-button>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 空状态 -->
      <el-empty
        v-if="!loading && filteredTenants.length === 0"
        description="暂无租户数据"
      />
      </template>
    </div>

    <!-- 详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      :title="`${selectedTenant?.tenantName} - 最近活动记录`"
      size="520px"
      destroy-on-close
    >
      <div v-loading="detailLoading" class="drawer-content">
        <!-- 详情统计 -->
        <div class="detail-stats" v-if="selectedDetail">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="🌿 植物物种">{{ selectedDetail.plantCount }}</el-descriptions-item>
            <el-descriptions-item label="🐾 动物物种">{{ selectedDetail.animalCount }}</el-descriptions-item>
            <el-descriptions-item label="👤 系统用户">{{ selectedDetail.userCount }}</el-descriptions-item>
            <el-descriptions-item label="🔑 系统角色">{{ selectedDetail.roleCount }}</el-descriptions-item>
            <el-descriptions-item label="📍 植物样地">{{ selectedDetail.plantSiteCount }}</el-descriptions-item>
            <el-descriptions-item label="📋 监测记录">{{ (selectedDetail.plantMonitorCount || 0) + (selectedDetail.animalMonitorCount || 0) }}</el-descriptions-item>
            <el-descriptions-item label="📷 媒体文件">{{ selectedDetail.mediaCount }}</el-descriptions-item>
            <el-descriptions-item label="近7天新增物种">
              <el-tag type="warning">+{{ selectedDetail.recentSpeciesAdded }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 时间线 -->
        <div class="section-title" style="margin-top: 20px;">
          <Icon icon="ep:timer" />
          <span>最近 10 条操作记录</span>
        </div>

        <el-timeline v-if="selectedDetail?.recentActivities?.length > 0">
          <el-timeline-item
            v-for="(item, idx) in selectedDetail.recentActivities"
            :key="idx"
            :timestamp="formatDate(item.createTime)"
            placement="top"
            :type="getActivityType(item.type)"
          >
            <div class="timeline-content">
              <el-tag :type="getActivityTagType(item.type)" size="small" class="activity-tag">
                {{ item.typeLabel }}
              </el-tag>
              <span class="activity-name">{{ item.name }}</span>
              <span class="activity-creator" v-if="item.creator">
                by {{ item.creator }}
              </span>
            </div>
          </el-timeline-item>
        </el-timeline>

        <el-empty
          v-else-if="!detailLoading"
          description="该租户暂无操作记录"
          :image-size="80"
        />
      </div>
    </el-drawer>
  </ContentWrap>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { RefreshRight, Search, View } from '@element-plus/icons-vue'
import { getTenantActivityList, getTenantActivityDetail, getMyTenantActivity, type TenantActivityVO } from '@/api/system/tenantActivity'
import { formatDate } from '@/utils/formatTime'
import { getTenantId } from '@/utils/auth'

defineOptions({ name: 'TenantActivityDashboard' })

const isSuperAdmin = computed(() => Number(getTenantId()) === 1)
const loading = ref(false)
const detailLoading = ref(false)
const tenantList = ref<TenantActivityVO[]>([])
const myActivity = ref<TenantActivityVO | null>(null)
const lastRefreshTime = ref<string | null>(null)
const searchKeyword = ref('')
const drawerVisible = ref(false)
const selectedTenant = ref<TenantActivityVO | null>(null)
const selectedDetail = ref<TenantActivityVO | null>(null)

// 汇总统计
const totalSpecies = computed(() => {
  if (isSuperAdmin.value) {
    return tenantList.value.reduce((s, t) => s + (t.plantCount || 0) + (t.animalCount || 0) + (t.fungiCount || 0), 0)
  }
  return (myActivity.value?.plantCount || 0) + (myActivity.value?.animalCount || 0) + (myActivity.value?.fungiCount || 0)
})
const totalMedia = computed(() => {
  if (isSuperAdmin.value) {
    return tenantList.value.reduce((s, t) => s + (t.mediaCount || 0), 0)
  }
  return myActivity.value?.mediaCount || 0
})
const totalMonitor = computed(() => {
  if (isSuperAdmin.value) {
    return tenantList.value.reduce((s, t) => s + (t.plantMonitorCount || 0) + (t.animalMonitorCount || 0), 0)
  }
  return (myActivity.value?.plantMonitorCount || 0) + (myActivity.value?.animalMonitorCount || 0)
})
const totalUsers = computed(() => {
  if (isSuperAdmin.value) {
    return tenantList.value.reduce((s, t) => s + (t.userCount || 0), 0)
  }
  return myActivity.value?.userCount || 0
})
const totalRoles = computed(() => {
  if (isSuperAdmin.value) {
    return tenantList.value.reduce((s, t) => s + (t.roleCount || 0), 0)
  }
  return myActivity.value?.roleCount || 0
})

// 搜索过滤
const filteredTenants = computed(() => {
  if (!searchKeyword.value) return tenantList.value
  return tenantList.value.filter(t =>
    t.tenantName?.includes(searchKeyword.value) ||
    t.contactName?.includes(searchKeyword.value)
  )
})

// 获取列表数据
const fetchData = async () => {
  loading.value = true
  try {
    if (isSuperAdmin.value) {
      tenantList.value = await getTenantActivityList()
    } else {
      myActivity.value = await getMyTenantActivity()
    }
    lastRefreshTime.value = new Date().toISOString()
  } catch (e) {
    console.error('获取活动概览失败', e)
  } finally {
    loading.value = false
  }
}

// 打开详情抽屉
const openDetail = async (tenant: TenantActivityVO) => {
  selectedTenant.value = tenant
  drawerVisible.value = true
  detailLoading.value = true
  try {
    selectedDetail.value = await getTenantActivityDetail(tenant.tenantId)
  } finally {
    detailLoading.value = false
  }
}

// 相对时间
const formatRelativeTime = (timeStr: string) => {
  if (!timeStr) return '未知'
  const now = new Date()
  const time = new Date(timeStr)
  const diff = now.getTime() - time.getTime()
  const mins = Math.floor(diff / 60000)
  const hours = Math.floor(mins / 60)
  const days = Math.floor(hours / 24)
  if (days > 0) return `${days} 天前`
  if (hours > 0) return `${hours} 小时前`
  if (mins > 0) return `${mins} 分钟前`
  return '刚刚'
}

// 活动类型样式映射
const getActivityType = (type: string) => {
  const map: Record<string, any> = {
    species_plant: 'success',
    species_animal: 'primary',
    species_fungi: 'warning',
    monitor_plant: 'info',
    monitor_animal: 'info',
    site: 'primary',
    image: 'warning',
    role: 'danger',
    user: 'info'
  }
  return map[type] || 'info'
}

const getActivityTagType = (type: string) => {
  const map: Record<string, any> = {
    species_plant: 'success',
    species_animal: 'primary',
    species_fungi: 'warning',
    monitor_plant: '',
    monitor_animal: '',
    site: 'info',
    image: 'warning',
    role: 'danger',
    user: 'success'
  }
  return map[type] || ''
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped lang="scss">
.tenant-activity-dashboard {
  padding: 4px 0;
}

/* 页面标题 */
.dashboard-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--el-border-color-light);

  .header-title {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 18px;
    font-weight: 600;
    color: var(--el-text-color-primary);

    .title-icon {
      font-size: 22px;
      color: var(--el-color-primary);
    }

    .admin-tag {
      font-size: 11px;
    }
  }

  .header-actions {
    display: flex;
    align-items: center;
    gap: 12px;

    .last-refresh {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }
}

/* 汇总卡片 */
.summary-row {
  margin-bottom: 24px;
}

.summary-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
  border-radius: 10px;
  color: #fff;
  box-shadow: 0 2px 12px rgba(0,0,0,0.1);
  transition: transform 0.2s;

  &:hover {
    transform: translateY(-2px);
  }

  .card-icon {
    font-size: 32px;
    opacity: 0.9;
  }

  .card-value {
    font-size: 28px;
    font-weight: 700;
    line-height: 1;
  }

  .card-label {
    font-size: 13px;
    opacity: 0.85;
    margin-top: 4px;
  }

  &.card-blue { background: linear-gradient(135deg, #667eea, #764ba2); }
  &.card-green { background: linear-gradient(135deg, #11998e, #38ef7d); }
  &.card-purple { background: linear-gradient(135deg, #9b59b6, #c0392b); }
  &.card-orange { background: linear-gradient(135deg, #f7971e, #ffd200); }
  &.card-teal { background: linear-gradient(135deg, #2af598, #009efd); }
  &.card-red { background: linear-gradient(135deg, #f093fb, #f5576c); }
}

/* 分区标题 */
.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

/* 租户卡片 */
.tenant-cards {
  margin-top: 8px;
}

.tenant-card-col {
  margin-bottom: 16px;
}

.tenant-card {
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 12px;
  padding: 18px;
  transition: all 0.25s;
  height: 100%;

  &:hover {
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
    border-color: var(--el-color-primary-light-5);
    transform: translateY(-2px);
  }

  &.card-disabled {
    opacity: 0.6;
    background: var(--el-fill-color-light);
  }
}

.tenant-card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;

  .tenant-info {
    display: flex;
    gap: 10px;
    align-items: center;
  }

  .tenant-avatar {
    flex-shrink: 0;
    background: linear-gradient(135deg, var(--el-color-primary), var(--el-color-primary-light-3));
    font-weight: 700;
    font-size: 16px;
  }

  .tenant-name {
    font-weight: 600;
    font-size: 15px;
    color: var(--el-text-color-primary);
  }

  .tenant-contact {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 3px;
    display: flex;
    align-items: center;
    gap: 3px;
  }

  .meta-icon {
    font-size: 12px;
  }
}

/* 最近活动提示 */
.recent-badge {
  margin-bottom: 12px;
}

/* 统计网格 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 12px;
  padding: 12px;
  background: var(--el-fill-color-lighter);
  border-radius: 8px;

  .stat-item {
    text-align: center;

    .stat-value {
      font-size: 20px;
      font-weight: 700;
      line-height: 1.2;
    }

    .stat-label {
      font-size: 11px;
      color: var(--el-text-color-secondary);
      margin-top: 2px;
    }
  }
}

.text-green { color: #27ae60; }
.text-blue { color: #2980b9; }
.text-orange { color: #e67e22; }
.text-purple { color: #8e44ad; }
.text-teal { color: #16a085; }
.text-red { color: #e74c3c; }

/* 最后活跃 */
.last-active {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 12px;

  .clock-icon {
    font-size: 13px;
  }

  .no-activity {
    font-style: italic;
    opacity: 0.6;
  }
}

/* 操作按钮 */
.card-actions {
  display: flex;
  justify-content: flex-end;
}

/* 详情抽屉 */
.drawer-content {
  padding: 4px;

  .detail-stats {
    margin-bottom: 8px;
  }
}

.timeline-content {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;

  .activity-tag {
    flex-shrink: 0;
  }

  .activity-name {
    font-size: 13px;
    color: var(--el-text-color-primary);
    font-weight: 500;
  }

  .activity-creator {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
}

.tenant-view-wrap {
  margin-top: 10px;
}

.detail-stats-card {
  padding: 10px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.timeline-wrap {
  padding: 20px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  max-height: 600px;
  overflow-y: auto;
}
</style>
