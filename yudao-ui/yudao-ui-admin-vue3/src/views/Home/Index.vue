<template>
  <div class="biodiversity-dashboard">
    <!-- Section 1: Welcome Header with Stats -->
    <el-card shadow="never" class="welcome-card">
      <el-skeleton :loading="loading" animated>
        <el-row :gutter="16" justify="space-between">
          <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="flex items-center">
              <el-avatar :src="avatar" :size="70" class="mr-16px">
                <img src="@/assets/imgs/avatar.gif" alt="" />
              </el-avatar>
              <div>
                <div class="text-20px font-bold">
                  欢迎来到自然保护区生物多样性系统，{{ username }}！
                </div>
                <div class="mt-10px text-14px text-gray-500">
                  保护区生态监测平台
                </div>
              </div>
            </div>
          </el-col>
          <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="flex items-center lt-sm:mt-10px stats-row">
              <div class="stat-item" style="--stat-color: #10b981;">
                <div class="stat-icon"><Icon icon="mdi:leaf" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">植物物种</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="bioStats.plantCount" :duration="2600" />
                    <span v-if="bioStats.plantTrend" :class="['trend-indicator', getTrendClass(bioStats.plantTrend)]">
                      {{ formatTrend(bioStats.plantTrend) }}
                    </span>
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #f59e0b;">
                <div class="stat-icon"><Icon icon="mdi:paw" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">动物物种</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="bioStats.animalCount" :duration="2600" />
                    <span v-if="bioStats.animalTotalTrend" :class="['trend-indicator', getTrendClass(bioStats.animalTotalTrend)]">
                      {{ formatTrend(bioStats.animalTotalTrend) }}
                    </span>
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #8b5cf6;">
                <div class="stat-icon"><Icon icon="mdi:mushroom" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">真菌物种</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="bioStats.fungiCount" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #3b82f6;">
                <div class="stat-icon"><Icon icon="ep:collection" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">物种总数</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="bioStats.totalSpecies" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #06b6d4;">
                <div class="stat-icon"><Icon icon="ep:location" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">监测点位</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="bioStats.plantSiteCount || 0" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #10b981;">
                <div class="stat-icon"><Icon icon="ep:picture" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">植物图片</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="mediaStats.plantPicCount" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #8b5cf6;">
                <div class="stat-icon"><Icon icon="mdi:mushroom" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">真菌图片</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="mediaStats.fungiPicCount" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #f59e0b;">
                <div class="stat-icon"><Icon icon="ep:picture" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">动物图片</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="mediaStats.animalPicCount" :duration="2600" />
                  </div>
                </div>
              </div>
              <div class="stat-item" style="--stat-color: #3b82f6;">
                <div class="stat-icon"><Icon icon="ep:video-camera" :size="20" /></div>
                <div class="stat-content">
                  <div class="stat-label">动物视频</div>
                  <div class="stat-value-row">
                    <CountTo class="stat-value" :start-val="0" :end-val="mediaStats.animalVideoCount" :duration="2600" />
                  </div>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-skeleton>
    </el-card>

    <!-- Section 2: Plant Protection + Animal Protection + WebGIS Stats -->
    <el-row class="mt-16px equal-height-row" :gutter="16">
      <!-- Plant Protection Level Distribution -->
      <el-col :xl="8" :lg="8" :md="8" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="chart-card compact-chart">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="mdi:leaf" :size="16" />植物保护级别分布</span>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <Echart :options="plantProtectionPieOptions" :height="200" />
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- Animal Protection Level Distribution -->
      <el-col :xl="8" :lg="8" :md="8" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="chart-card compact-chart">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="mdi:paw" :size="16" />动物保护级别分布</span>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <Echart :options="animalProtectionPieOptions" :height="200" />
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- Quick Access (moved from row 2) -->
      <el-col :xl="8" :lg="8" :md="8" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="shortcut-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:lightning" :size="16" />快捷入口</span>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <el-row :gutter="8">
              <el-col v-for="item in displayShortcuts" :key="item.name" :span="12" class="mb-8px">
                <div
                  class="shortcut-item compact"
                  :style="{ borderColor: item.color }"
                  @click="handleShortcutClick(item.url)"
                >
                  <Icon :icon="item.icon" :size="20" :style="{ color: item.color }" />
                  <span class="shortcut-name">{{ item.name }}</span>
                </div>
              </el-col>
            </el-row>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>

    <!-- Section 3: Plant Monitoring + Animal Monitoring + Environment Monitoring + WebGIS Stats -->
    <el-row class="equal-height-row" :gutter="16">
      <!-- Plant Monitoring Stats -->
      <el-col :xl="6" :lg="6" :md="12" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="monitor-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="mdi:sprout" :size="16" />植物监测统计</span>
              <el-link type="primary" :underline="false" @click="goToPlantMonitor">查看详情</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="monitor-stats-vertical">
              <div class="monitor-stat-item-v plant">
                <div class="monitor-stat-icon"><Icon icon="mdi:pine-tree" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.plantRecordCount || 0 }}
                    <span v-if="bioStats.plantTrend !== undefined && bioStats.plantTrend !== null" :class="['trend-badge', getTrendClass(bioStats.plantTrend)]">
                      {{ formatTrend(bioStats.plantTrend) }}
                    </span>
                  </div>
                  <div class="monitor-stat-label">植物记录</div>
                </div>
              </div>
              <div class="monitor-stat-item-v plant">
                <div class="monitor-stat-icon"><Icon icon="mdi:forest" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.plantSiteCount || 0 }}
                  </div>
                  <div class="monitor-stat-label">监测点位</div>
                </div>
              </div>
              <div class="monitor-stat-item-v plant">
                <div class="monitor-stat-icon"><Icon icon="ep:picture" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.plantQuadratCount || 0 }}
                  </div>
                  <div class="monitor-stat-label">样方数量</div>
                </div>
              </div>
            </div>
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- Animal Monitoring Stats -->
      <el-col :xl="6" :lg="6" :md="12" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="monitor-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="mdi:paw" :size="16" />动物监测统计</span>
              <el-link type="primary" :underline="false" @click="goToAnimalMonitor">查看详情</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="monitor-stats-vertical">
              <div class="monitor-stat-item-v animal">
                <div class="monitor-stat-icon"><Icon icon="mdi:paw" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.mammalRecordCount || 0 }}
                    <span v-if="bioStats.mammalTrend !== undefined && bioStats.mammalTrend !== null" :class="['trend-badge', getTrendClass(bioStats.mammalTrend)]">
                      {{ formatTrend(bioStats.mammalTrend) }}
                    </span>
                  </div>
                  <div class="monitor-stat-label">兽类记录</div>
                </div>
              </div>
              <div class="monitor-stat-item-v animal">
                <div class="monitor-stat-icon"><Icon icon="mdi:bird" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.birdRecordCount || 0 }}
                    <span v-if="bioStats.birdTrend !== undefined && bioStats.birdTrend !== null" :class="['trend-badge', getTrendClass(bioStats.birdTrend)]">
                      {{ formatTrend(bioStats.birdTrend) }}
                    </span>
                  </div>
                  <div class="monitor-stat-label">鸟类记录</div>
                </div>
              </div>
              <div class="monitor-stat-item-v animal">
                <div class="monitor-stat-icon"><Icon icon="ep:data-analysis" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">
                    {{ bioStats.animalRecordCount || 0 }}
                    <span v-if="bioStats.animalTotalTrend !== undefined && bioStats.animalTotalTrend !== null" :class="['trend-badge', getTrendClass(bioStats.animalTotalTrend)]">
                      {{ formatTrend(bioStats.animalTotalTrend) }}
                    </span>
                  </div>
                  <div class="monitor-stat-label">总记录数</div>
                </div>
              </div>
            </div>
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- Environment Monitoring Stats -->
      <el-col :xl="6" :lg="6" :md="12" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="monitor-card env-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:water" :size="16" />环境监测统计</span>
              <el-link type="primary" :underline="false" @click="goToEnvMonitor">查看详情</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="env-stats-vertical">
              <div class="env-stat-item-v water">
                <div class="env-stat-icon"><Icon icon="ep:water" :size="20" /></div>
                <div class="env-stat-content">
                  <div class="env-stat-value">
                    {{ bioStats.waterQualityRecordCount || 0 }}
                    <span v-if="bioStats.waterQualityTrend !== undefined && bioStats.waterQualityTrend !== null" :class="['trend-badge', getTrendClass(bioStats.waterQualityTrend)]">
                      {{ formatTrend(bioStats.waterQualityTrend) }}
                    </span>
                  </div>
                  <div class="env-stat-label">水质监测记录</div>
                </div>
              </div>
              <div class="env-stat-item-v hydrology">
                <div class="env-stat-icon"><Icon icon="mdi:waves" :size="20" /></div>
                <div class="env-stat-content">
                  <div class="env-stat-value">
                    {{ bioStats.hydrologyRecordCount || 0 }}
                    <span v-if="bioStats.hydrologyTrend !== undefined && bioStats.hydrologyTrend !== null" :class="['trend-badge', getTrendClass(bioStats.hydrologyTrend)]">
                      {{ formatTrend(bioStats.hydrologyTrend) }}
                    </span>
                  </div>
                  <div class="env-stat-label">水文监测记录</div>
                </div>
              </div>
              <div class="env-stat-item-v meteorology">
                <div class="env-stat-icon"><Icon icon="mdi:weather-cloudy" :size="20" /></div>
                <div class="env-stat-content">
                  <div class="env-stat-value">
                    {{ bioStats.meteorologyRecordCount || 0 }}
                    <span v-if="bioStats.meteorologyTrend !== undefined && bioStats.meteorologyTrend !== null" :class="['trend-badge', getTrendClass(bioStats.meteorologyTrend)]">
                      {{ formatTrend(bioStats.meteorologyTrend) }}
                    </span>
                  </div>
                  <div class="env-stat-label">气象监测记录</div>
                </div>
              </div>
            </div>
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- WebGIS Stats -->
      <el-col :xl="6" :lg="6" :md="12" :sm="24" :xs="24" class="mb-16px">
        <el-card shadow="never" class="webgis-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:map-location" :size="16" />WebGIS 统计</span>
              <el-link type="primary" :underline="false" @click="goToWebGIS">查看地图</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="webgis-stats-vertical">
              <div class="webgis-stat-item-v">
                <div class="webgis-stat-icon"><Icon icon="ep:data-analysis" :size="20" /></div>
                <div class="webgis-stat-content">
                  <div class="webgis-stat-value">{{ bioStats.webgisLayerCount || 0 }}</div>
                  <div class="webgis-stat-label">图层数</div>
                </div>
              </div>
              <div class="webgis-stat-item-v">
                <div class="webgis-stat-icon"><Icon icon="ep:coin" :size="20" /></div>
                <div class="webgis-stat-content">
                  <div class="webgis-stat-value">{{ bioStats.webgisDatasourceCount || 0 }}</div>
                  <div class="webgis-stat-label">数据源</div>
                </div>
              </div>
              <div class="webgis-stat-item-v">
                <div class="webgis-stat-icon"><Icon icon="ep:map-location" :size="20" /></div>
                <div class="webgis-stat-content">
                  <div class="webgis-stat-value">{{ webgisStats.mapConfigCount }}</div>
                  <div class="webgis-stat-label">地图配置</div>
                </div>
              </div>
            </div>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>

    <!-- AI Service Stats (conditional - only show if tenant has bio-ai permission) -->
    <el-row class="equal-height-row" :gutter="16" v-if="hasBioAiPermission">
      <el-col :span="24" class="mb-16px">
        <el-card shadow="never" class="monitor-card ai-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:cpu" :size="16" />AI 服务统计</span>
              <el-link type="primary" :underline="false" @click="goToBioAi">进入 AI</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="monitor-stats-vertical" style="flex-direction: row; justify-content: space-around;">
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="mdi:brain" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.modelCount }}</div>
                  <div class="monitor-stat-label">配置模型</div>
                </div>
              </div>
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="ep:collection" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.knowledgeBaseCount }}</div>
                  <div class="monitor-stat-label">知识库</div>
                </div>
              </div>
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="ep:chat-dot-round" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.conversationCount }}</div>
                  <div class="monitor-stat-label">对话数</div>
                </div>
              </div>
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="ep:document" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.documentCount }}</div>
                  <div class="monitor-stat-label">文档数</div>
                </div>
              </div>
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="ep:notebook" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.wikiArticleCount }}</div>
                  <div class="monitor-stat-label">Wiki文章</div>
                </div>
              </div>
              <div class="monitor-stat-item-v ai">
                <div class="monitor-stat-icon"><Icon icon="ep:data-analysis" :size="20" /></div>
                <div class="monitor-stat-content">
                  <div class="monitor-stat-value">{{ bioAiStats.reportCount }}</div>
                  <div class="monitor-stat-label">报告数</div>
                </div>
              </div>
            </div>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>

    <!-- Section 4: Monthly Trend + Notifications -->
    <el-row class="equal-height-row" :gutter="16" justify="space-between">
      <!-- Left Column: Monthly Trend -->
      <el-col :xl="16" :lg="16" :md="24" :sm="24" :xs="24" class="mb-16px">
        <!-- Monthly Monitoring Trend -->
        <el-card shadow="never" class="chart-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:data-analysis" :size="16" />月度监测趋势</span>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <Echart :options="monthlyTrendOptions" :height="280" />
          </el-skeleton>
        </el-card>
      </el-col>

      <!-- Right Column: Notifications -->
      <el-col :xl="8" :lg="8" :md="24" :sm="24" :xs="24" class="mb-16px">
        <!-- Notifications -->
        <el-card shadow="never" class="notify-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:bell" :size="16" />通知</span>
              <el-link type="primary" :underline="false" @click="goToNotify">查看全部</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div v-for="(notify, index) in notifications" :key="index" class="notify-item" @click="handleNotifyClick(notify)">
              <div class="notify-icon" :class="notify.readStatus ? 'read' : 'unread'">
                <Icon icon="ep:message" :size="18" />
              </div>
              <div class="notify-content">
                <div class="notify-title" :class="{ 'font-bold': !notify.readStatus }">
                  {{ notify.templateNickname }}
                </div>
                <div class="notify-text">{{ notify.templateContent }}</div>
                <div class="notify-time">{{ formatNotifyTime(notify.createTime) }}</div>
              </div>
            </div>
            <el-empty v-if="notifications.length === 0" description="暂无通知" :image-size="60" />
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>

    <!-- Section 5: Recent Activities -->
    <el-row :gutter="16">
      <el-col :span="24" class="mb-16px">
        <el-card shadow="never" class="activity-card">
          <template #header>
            <div class="card-header">
              <span class="card-title"><Icon class="card-title__icon" icon="ep:timer" :size="16" />最近监测活动</span>
              <el-link type="primary" :underline="false" @click="goToMonitor">查看更多</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <div class="activity-list">
              <div v-for="(activity, index) in recentActivities" :key="index" class="activity-item-h">
                <div class="activity-icon" :class="`activity-${activity.type}`">
                  <Icon :icon="getActivityIcon(activity.type)" :size="18" />
                </div>
                <div class="activity-content">
                  <div class="activity-title">{{ activity.siteName }} - {{ activity.typeName }}</div>
                  <div class="activity-meta">
                    <span>{{ activity.monitorUser }}</span>
                    <span>{{ formatActivityTime(activity.monitorTime) }}</span>
                  </div>
                </div>
              </div>
              <el-empty v-if="recentActivities.length === 0" description="暂无监测活动" />
            </div>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script lang="ts" setup>
import type { EChartsOption } from 'echarts'
import * as echarts from 'echarts'
import { useUserStore } from '@/store/modules/user'
import { usePermissionStore } from '@/store/modules/permission'
import { useRouter } from 'vue-router'
import {
  getBioDashboardOverview,
  getBioStatisticsOverview,
  getBioMediaStatisticsOverview,
  getBioProtectionLevels,
  getPlantStatisticsOverview,
  getPlantMonthlyTrend,
  getPlantRecentActivities,
  getAnimalStatisticsOverview,
  getAnimalMonthlyTrend,
  getAnimalRecentActivities,
  getEnvStatisticsOverview,
  getWebGISStatisticsOverview,
  type BioStatisticsOverviewVO,
  type BioMediaStatisticsOverviewVO,
  type PlantRecentActivityVO,
  type AnimalRecentActivityVO,
  type WebGISStatisticsOverviewVO
} from '@/api/home/biodiversity'
import { getBioAiStatisticsOverview, type BioAiStatisticsOverviewVO } from '@/api/bio-ai/statistics'
import { getWikiStats } from '@/api/bio-ai/wiki'
import { getReportList } from '@/api/bio-ai/report'
import { getMyNotifyMessagePage, type NotifyMessageVO } from '@/api/system/notify/message'

defineOptions({ name: 'Home' })

const router = useRouter()
const userStore = useUserStore()
const permissionStore = usePermissionStore()
const loading = ref(true)
const avatar = userStore.getUser.avatar
const username = userStore.getUser.nickname

// 检查是否有 AI 服务授权（通过检查动态路由中是否有 bio-ai 菜单权限）
// 注意：使用 getAddRouters（动态路由）而非 getRouters（总路由），
// 因为 bio-ai 可能在静态路由中定义，但只有被分配权限的租户才会在动态路由中有此项
const hasBioAiPermission = computed(() => {
  const routers = permissionStore.getAddRouters
  const checkPath = (routes: any[]): boolean => {
    for (const route of routes) {
      if (route.path === '/bio-ai' || route.path === 'bio-ai') {
        return true
      }
      if (route.children && route.children.length > 0) {
        if (checkPath(route.children)) return true
      }
    }
    return false
  }
  return checkPath(routers)
})

// Statistics data - unified from getBioDashboardOverview
const bioStats = ref<BioStatisticsOverviewVO>({
  plantCount: 0,
  animalCount: 0,
  fungiCount: 0,
  totalSpecies: 0,
  plantSiteCount: 0,
  plantQuadratCount: 0,
  plantRecordCount: 0,
  plantTrend: 0,
  mammalRecordCount: 0,
  birdRecordCount: 0,
  animalRecordCount: 0,
  mammalTrend: 0,
  birdTrend: 0,
  animalTotalTrend: 0,
  waterQualityRecordCount: 0,
  hydrologyRecordCount: 0,
  meteorologyRecordCount: 0,
  envTotalRecords: 0,
  envStationCount: 0,
  waterQualityTrend: 0,
  hydrologyTrend: 0,
  meteorologyTrend: 0,
  envTotalTrend: 0,
  webgisLayerCount: 0,
  webgisDatasourceCount: 0
})

const mediaStats = ref<BioMediaStatisticsOverviewVO>({
  plantPicCount: 0,
  fungiPicCount: 0,
  animalPicCount: 0,
  animalVideoCount: 0
})

const webgisStats = ref<WebGISStatisticsOverviewVO>({
  layerCount: 0,
  datasourceCount: 0,
  mapConfigCount: 0
})

const bioAiStats = ref<BioAiStatisticsOverviewVO>({
  modelCount: 0,
  knowledgeBaseCount: 0,
  documentCount: 0,
  conversationCount: 0,
  wikiArticleCount: 0,
  reportCount: 0
})

const recentActivities = ref<(PlantRecentActivityVO | AnimalRecentActivityVO | any)[]>([])
const notifications = ref<NotifyMessageVO[]>([])

// 保护级别映射（统一显示）
const protectionLevelLabels: Record<string, string> = {
  '0': '国家一级保护',
  '1': '国家二级保护',
  '2': '地方重点保护',
  '3': '三有保护',
  '4': '非保护',
  '5': '省级保护',
  '6': '普通物种'
}

// 获取保护级别中文描述
const getProtectionLevelLabel = (level: string | number | undefined): string => {
  if (level === undefined || level === null) return '普通物种'
  const levelStr = String(level)
  // 如果已经是中文，直接返回
  if (/[\u4e00-\u9fa5]/.test(levelStr)) return levelStr
  // 如果是逗号分隔的多个值，转换每个值再用逗号连接
  if (levelStr.includes(',')) {
    return levelStr.split(',').map(l => protectionLevelLabels[l.trim()] || l.trim()).join(',')
  }
  return protectionLevelLabels[levelStr] || levelStr
}

// Chart options - Plant Protection Level
const plantProtectionPieOptions = ref<EChartsOption>({
  tooltip: {
    trigger: 'item',
    formatter: '{b}: {c} ({d}%)',
    backgroundColor: 'rgba(255, 255, 255, 0.95)',
    borderColor: 'rgba(0, 0, 0, 0.1)',
    borderWidth: 1,
    textStyle: {
      color: '#374151'
    },
    extraCssText: 'box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); border-radius: 8px;'
  },
  legend: {
    orient: 'horizontal',
    bottom: 0,
    left: 'center',
    itemWidth: 12,
    itemHeight: 12,
    itemStyle: {
      borderWidth: 0
    },
    textStyle: {
      fontSize: 11,
      color: '#6b7280'
    }
  },
  color: ['#10b981', '#34d399', '#6ee7b7', '#84cc16', '#06b6d4', '#3b82f6'],
  series: [{
    type: 'pie',
    radius: ['40%', '65%'],
    center: ['50%', '45%'],
    avoidLabelOverlap: false,
    itemStyle: {
      borderRadius: 8,
      borderWidth: 2,
      borderColor: '#fff',
      shadowBlur: 8,
      shadowColor: 'rgba(0, 0, 0, 0.1)'
    },
    label: {
      show: false
    },
    emphasis: {
      label: {
        show: true,
        fontSize: 13,
        fontWeight: 'bold',
        color: '#1f2937'
      },
      itemStyle: {
        shadowBlur: 16,
        shadowOffsetX: 0,
        shadowOffsetY: 4
      }
    },
    animationType: 'scale',
    animationEasing: 'elasticOut',
    animationDelay: () => Math.random() * 200,
    data: []
  }]
})

// Chart options - Animal Protection Level
const animalProtectionPieOptions = ref<EChartsOption>({
  tooltip: {
    trigger: 'item',
    formatter: '{b}: {c} ({d}%)',
    backgroundColor: 'rgba(255, 255, 255, 0.95)',
    borderColor: 'rgba(0, 0, 0, 0.1)',
    borderWidth: 1,
    textStyle: {
      color: '#374151'
    },
    extraCssText: 'box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); border-radius: 8px;'
  },
  legend: {
    orient: 'horizontal',
    bottom: 0,
    left: 'center',
    itemWidth: 12,
    itemHeight: 12,
    itemStyle: {
      borderWidth: 0
    },
    textStyle: {
      fontSize: 11,
      color: '#6b7280'
    }
  },
  color: ['#f59e0b', '#fbbf24', '#f97316', '#ec4899', '#8b5cf6', '#3b82f6'],
  series: [{
    type: 'pie',
    radius: ['40%', '65%'],
    center: ['50%', '45%'],
    avoidLabelOverlap: false,
    itemStyle: {
      borderRadius: 8,
      borderWidth: 2,
      borderColor: '#fff',
      shadowBlur: 8,
      shadowColor: 'rgba(0, 0, 0, 0.1)'
    },
    label: {
      show: false
    },
    emphasis: {
      label: {
        show: true,
        fontSize: 13,
        fontWeight: 'bold',
        color: '#1f2937'
      },
      itemStyle: {
        shadowBlur: 16,
        shadowOffsetX: 0,
        shadowOffsetY: 4
      }
    },
    animationType: 'scale',
    animationEasing: 'elasticOut',
    animationDelay: () => Math.random() * 200,
    data: []
  }]
})

const monthlyTrendOptions = ref<EChartsOption>({
  tooltip: {
    trigger: 'axis',
    axisPointer: {
      type: 'shadow',
      shadowStyle: {
        color: 'rgba(0, 0, 0, 0.05)'
      }
    },
    backgroundColor: 'rgba(255, 255, 255, 0.95)',
    borderColor: 'rgba(0, 0, 0, 0.1)',
    borderWidth: 1,
    textStyle: {
      color: '#374151'
    },
    extraCssText: 'box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); border-radius: 8px;'
  },
  legend: {
    data: ['乔木层', '灌木层', '草本层', '兽类', '鸟类'],
    top: 0,
    itemWidth: 12,
    itemHeight: 12,
    textStyle: {
      fontSize: 12,
      color: '#6b7280'
    },
    itemStyle: {
      borderWidth: 0
    }
  },
  grid: {
    left: '3%',
    right: '4%',
    bottom: '3%',
    top: '15%',
    containLabel: true
  },
  xAxis: {
    type: 'category',
    data: [],
    axisLine: {
      lineStyle: {
        color: '#e5e7eb'
      }
    },
    axisTick: {
      show: false
    },
    axisLabel: {
      color: '#6b7280',
      fontSize: 11
    }
  },
  yAxis: {
    type: 'value',
    name: '记录数',
    nameTextStyle: {
      color: '#6b7280',
      fontSize: 11
    },
    axisLine: {
      show: false
    },
    axisTick: {
      show: false
    },
    axisLabel: {
      color: '#6b7280',
      fontSize: 11
    },
    splitLine: {
      lineStyle: {
        color: '#f3f4f6',
        type: 'dashed'
      }
    }
  },
  series: [
    {
      name: '乔木层',
      type: 'bar',
      stack: 'total',
      data: [],
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#10b981' },
          { offset: 1, color: '#34d399' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(16, 185, 129, 0.3)'
        }
      }
    },
    {
      name: '灌木层',
      type: 'bar',
      stack: 'total',
      data: [],
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#3b82f6' },
          { offset: 1, color: '#60a5fa' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(59, 130, 246, 0.3)'
        }
      }
    },
    {
      name: '草本层',
      type: 'bar',
      stack: 'total',
      data: [],
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#f59e0b' },
          { offset: 1, color: '#fbbf24' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(245, 158, 11, 0.3)'
        }
      }
    },
    {
      name: '兽类',
      type: 'bar',
      data: [],
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#f97316' },
          { offset: 1, color: '#fb923c' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(249, 115, 22, 0.3)'
        }
      }
    },
    {
      name: '鸟类',
      type: 'bar',
      data: [],
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#ec4899' },
          { offset: 1, color: '#f472b6' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(236, 72, 153, 0.3)'
        }
      }
    }
  ]
})

// Shortcuts
const shortcuts = ref([
  { name: '植物名录', icon: 'ep:document', url: '/bio/species/plant', color: '#10b981' },
  { name: '动物名录', icon: 'mdi:paw', url: '/bio/species/animal', color: '#f59e0b' },
  { name: '真菌名录', icon: 'mdi:mushroom', url: '/bio/species/fungi', color: '#8b5cf6' },
  { name: '监测站点', icon: 'ep:location', url: '/env-monitor/station', color: '#06b6d4' },
  { name: '乔木监测', icon: 'mdi:tree', url: '/plant-monitor/tree', color: '#10b981' },
  { name: 'WebGIS 地图', icon: 'ep:map-location', url: '/webgis/map-view', color: '#3b82f6' }
])

// AI Service shortcut (shown only when authorized)
const aiShortcut = { name: 'AI工作台', icon: 'ep:cpu', url: '/bio-ai/workbench', color: '#3b82f6' }

// Display shortcuts with conditional AI entry
const displayShortcuts = computed(() => {
  if (hasBioAiPermission.value) {
    return [...shortcuts.value, aiShortcut]
  }
  return shortcuts.value
})

// Helper functions
const getActivityIcon = (type: string) => {
  switch (type) {
    case 'tree':
      return 'mdi:pine-tree'
    case 'shrub':
      return 'mdi:tree'
    case 'herb':
      return 'mdi:grass'
    case 'mammal':
      return 'mdi:paw'
    case 'bird':
      return 'mdi:bird'
    case 'water_quality':
      return 'ep:water'
    case 'hydrology':
      return 'mdi:waves'
    case 'meteorology':
      return 'mdi:weather-cloudy'
    default:
      return 'ep:document'
  }
}

// Get trend class (for traffic-light indicators)
const getTrendClass = (trend: number | undefined): string => {
  if (trend === undefined || trend === null) return 'trend-stable'
  if (trend > 0) return 'trend-up'
  if (trend < 0) return 'trend-down'
  return 'trend-stable'
}

// Format trend display
const formatTrend = (trend: number | undefined): string => {
  if (trend === undefined || trend === null) return ''
  const sign = trend > 0 ? '+' : ''
  return `${sign}${trend}%`
}

const formatActivityTime = (time: Date | string) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  return date.toLocaleDateString()
}

const handleShortcutClick = (url: string) => {
  router.push(url)
}

const goToMonitor = () => {
  router.push('/plant/monitor/tree')
}

const goToPlantMonitor = () => {
  router.push('/plant-monitor/tree')
}

const goToAnimalMonitor = () => {
  router.push('/animal-monitor/mammal')
}

const goToEnvMonitor = () => {
  router.push('/env/station')
}

const goToWebGIS = () => {
  router.push('/webgis/mapview')
}

const goToBioAi = () => {
  router.push('/bio-ai/workbench')
}

const goToNotify = () => {
  router.push('/user/notify-message')
}

const handleNotifyClick = () => {
  router.push('/user/notify-message')
}

const formatNotifyTime = (time: Date | string) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const hours = Math.floor(diff / (1000 * 60 * 60))
  if (hours < 1) return '刚刚'
  if (hours < 24) return `${hours}小时前`
  const days = Math.floor(hours / 24)
  if (days < 7) return `${days}天前`
  return date.toLocaleDateString('zh-CN')
}

const loadAllData = async () => {
  loading.value = true
  try {
    // 尝试使用新的 dashboard-overview 端点，如果 404 则回退到单独的 API 调用
    let dashboardRes: BioStatisticsOverviewVO

    try {
      dashboardRes = await getBioDashboardOverview()
    } catch (e: any) {
      // 如果是 404 错误，回退到旧的 API 调用方式（静默处理，不提示用户）
      if (e.response?.status === 404) {
        // 分别调用各个模块的 API
        const [bioRes, plantRes, animalRes, envRes, webgisRes] = await Promise.all([
          getBioStatisticsOverview().catch(() => ({ plantCount: 0, animalCount: 0, fungiCount: 0, totalSpecies: 0 })),
          getPlantStatisticsOverview().catch(() => ({ siteCount: 0, quadratCount: 0, totalRecords: 0, totalTrend: 0 })),
          getAnimalStatisticsOverview().catch(() => ({ mammalRecordCount: 0, birdRecordCount: 0, totalRecords: 0, mammalTrend: 0, birdTrend: 0, totalTrend: 0 })),
          getEnvStatisticsOverview().catch(() => ({ waterQualityRecordCount: 0, hydrologyRecordCount: 0, meteorologyRecordCount: 0, totalRecords: 0, stationCount: 0, waterQualityTrend: 0, hydrologyTrend: 0, meteorologyTrend: 0, totalTrend: 0 })),
          getWebGISStatisticsOverview().catch(() => ({ layerCount: 0, datasourceCount: 0, mapConfigCount: 0 }))
        ])

        dashboardRes = {
          ...bioRes,
          plantSiteCount: plantRes.siteCount,
          plantQuadratCount: plantRes.quadratCount,
          plantRecordCount: plantRes.totalRecords,
          plantTrend: plantRes.totalTrend,
          mammalRecordCount: animalRes.mammalRecordCount,
          birdRecordCount: animalRes.birdRecordCount,
          animalRecordCount: animalRes.totalRecords,
          mammalTrend: animalRes.mammalTrend,
          birdTrend: animalRes.birdTrend,
          animalTotalTrend: animalRes.totalTrend,
          waterQualityRecordCount: envRes.waterQualityRecordCount,
          hydrologyRecordCount: envRes.hydrologyRecordCount,
          meteorologyRecordCount: envRes.meteorologyRecordCount,
          envTotalRecords: envRes.totalRecords,
          envStationCount: envRes.stationCount,
          waterQualityTrend: envRes.waterQualityTrend,
          hydrologyTrend: envRes.hydrologyTrend,
          meteorologyTrend: envRes.meteorologyTrend,
          envTotalTrend: envRes.totalTrend,
          webgisLayerCount: webgisRes.layerCount,
          webgisDatasourceCount: webgisRes.datasourceCount
        }
      } else {
        // 其他错误也静默处理，使用默认值
        dashboardRes = {
          plantCount: 0, animalCount: 0, fungiCount: 0, totalSpecies: 0,
          plantSiteCount: 0, plantQuadratCount: 0, plantRecordCount: 0, plantTrend: 0,
          mammalRecordCount: 0, birdRecordCount: 0, animalRecordCount: 0,
          mammalTrend: 0, birdTrend: 0, animalTotalTrend: 0,
          waterQualityRecordCount: 0, hydrologyRecordCount: 0, meteorologyRecordCount: 0,
          envTotalRecords: 0, envStationCount: 0,
          waterQualityTrend: 0, hydrologyTrend: 0, meteorologyTrend: 0, envTotalTrend: 0,
          webgisLayerCount: 0, webgisDatasourceCount: 0
        }
      }
    }

    const [
      mediaRes,
      webgisRes,
      plantActivitiesRes,
      animalActivitiesRes,
      plantProtectionRes,
      animalProtectionRes,
      trendRes,
      animalTrendRes,
      notifyRes
    ] = await Promise.all([
      getBioMediaStatisticsOverview().catch(() => ({ plantPicCount: 0, fungiPicCount: 0, animalPicCount: 0, animalVideoCount: 0 })),
      getWebGISStatisticsOverview().catch(() => ({ layerCount: 0, datasourceCount: 0, mapConfigCount: 0 })),
      getPlantRecentActivities(5).catch(() => []),
      getAnimalRecentActivities(5).catch(() => []),
      getBioProtectionLevels('plant').catch(() => ({ levels: [] })),
      getBioProtectionLevels('animal').catch(() => ({ levels: [] })),
      getPlantMonthlyTrend(6).catch(() => ({ months: [], treeRecords: [], shrubRecords: [], herbRecords: [] })),
      getAnimalMonthlyTrend(6).catch(() => ({ months: [], mammalRecords: [], birdRecords: [] })),
      getMyNotifyMessagePage({ pageNo: 1, pageSize: 5 }).catch(() => ({ list: [] }))
    ])

    bioStats.value = dashboardRes
    mediaStats.value = mediaRes
    webgisStats.value = webgisRes

    // Merge plant and animal activities, sort by monitorTime
    const allActivities = [...(plantActivitiesRes || []), ...(animalActivitiesRes || [])]
    recentActivities.value = allActivities.sort((a, b) => {
      const timeA = new Date(a.monitorTime).getTime()
      const timeB = new Date(b.monitorTime).getTime()
      return timeB - timeA
    }).slice(0, 5)

    notifications.value = notifyRes.list || []

    // Update plant protection level pie chart
    if (plantProtectionRes.levels && plantProtectionRes.levels.length > 0) {
      const pieData = plantProtectionRes.levels.map(item => ({
        name: getProtectionLevelLabel(item.level),
        value: item.count
      }))
      plantProtectionPieOptions.value.series![0].data = pieData
    }

    if (animalProtectionRes.levels && animalProtectionRes.levels.length > 0) {
      const pieData = animalProtectionRes.levels.map(item => ({
        name: getProtectionLevelLabel(item.level),
        value: item.count
      }))
      animalProtectionPieOptions.value.series![0].data = pieData
    }

    // Update monthly trend chart with plant + animal data
    if (trendRes.months && trendRes.months.length > 0) {
      monthlyTrendOptions.value.xAxis!.data = trendRes.months
      monthlyTrendOptions.value.series![0].data = trendRes.treeRecords
      monthlyTrendOptions.value.series![1].data = trendRes.shrubRecords
      monthlyTrendOptions.value.series![2].data = trendRes.herbRecords
      monthlyTrendOptions.value.series![3].data = animalTrendRes.mammalRecords || []
      monthlyTrendOptions.value.series![4].data = animalTrendRes.birdRecords || []
    }
  } catch (error) {
    // 静默处理所有错误，确保页面正常显示
    console.debug('Load dashboard data completed with fallback')
  } finally {
    loading.value = false
  }

  // AI stats loaded independently so it never blocks the main dashboard
  if (hasBioAiPermission.value) {
    const timeoutPromise = new Promise<never>((_, reject) =>
      setTimeout(() => reject(new Error('AI stats timeout')), 8000)
    )
    Promise.race([
      Promise.all([
        getBioAiStatisticsOverview(),
        getWikiStats().catch(() => null),
        getReportList({ pageNo: 1, pageSize: 1 }).catch(() => null)
      ]),
      timeoutPromise
    ])
      .then(([aiRes, wikiRes, reportRes]) => {
        bioAiStats.value = {
          ...bioAiStats.value,
          ...aiRes,
          wikiArticleCount: wikiRes?.data?.total_pages || bioAiStats.value.wikiArticleCount || 0,
          reportCount: reportRes?.data?.total || bioAiStats.value.reportCount || 0
        }
      })
      .catch(() => {})
  }
}

loadAllData()
</script>

<style lang="scss" scoped>
.biodiversity-dashboard {
  padding: 0;
}

.welcome-card {
  background: linear-gradient(
    135deg,
    color-mix(in srgb, var(--app-primary) 10%, var(--app-surface) 90%) 0%,
    color-mix(in srgb, var(--app-info) 10%, var(--app-surface) 90%) 100%
  );
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.8;
    transform: scale(1.05);
  }
}

@keyframes fly {
  0%, 100% {
    transform: translateX(0) translateY(0);
  }
  25% {
    transform: translateX(5px) translateY(-3px);
  }
  75% {
    transform: translateX(-5px) translateY(3px);
  }
}

.stats-row {
  display: flex;
  gap: 16px;
  flex-wrap: nowrap;
  justify-content: flex-start;
  height: auto;
  min-height: 70px;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: thin;
}

.stats-row::-webkit-scrollbar {
  height: 6px;
}

.stats-row::-webkit-scrollbar-thumb {
  background: color-mix(in srgb, var(--app-text) 15%, transparent);
  border-radius: 6px;
}

.stat-item {
  display: flex;
  align-items: center;
  padding: 8px 14px;
  background: var(--app-surface);
  border-radius: var(--app-radius-md);
  box-shadow: var(--app-shadow-sm);
  border: 1px solid var(--app-border);
  height: 64px;
  min-width: 140px;
  flex: 0 0 auto;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    box-shadow: var(--app-shadow-md), 0 4px 12px rgba(0, 0, 0, 0.08);
    transform: translateY(-3px) scale(1.02);
    border-color: color-mix(in srgb, var(--stat-color) 30%, var(--app-border));

    .stat-icon {
      transform: rotate(-5deg) scale(1.1);
      background: color-mix(in srgb, var(--stat-color) 20%, transparent);
    }

    .stat-content .stat-value {
      color: color-mix(in srgb, var(--stat-color) 85%, #000);
    }
  }

  .stat-icon {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    margin-right: 10px;
    background: color-mix(in srgb, var(--stat-color) 12%, transparent);
    transition: all 0.3s ease;
  }

  .stat-content {
    .stat-label {
      font-size: 12px;
      color: var(--app-text-muted);
      margin-bottom: 4px;
      white-space: nowrap;
    }

    .stat-value-row {
      display: flex;
      align-items: center;
      gap: 6px;
      flex-wrap: wrap;

      .stat-value {
        font-size: 24px;
        font-weight: bold;
        color: var(--stat-color);
        transition: color 0.3s ease;
      }

      .trend-indicator {
        font-size: 11px;
        padding: 2px 5px;
        border-radius: 4px;
        font-weight: 600;
        white-space: nowrap;

        &.trend-up {
          background: rgba(16, 185, 129, 0.1);
          color: #10b981;
        }

        &.trend-down {
          background: rgba(239, 68, 68, 0.1);
          color: #ef4444;
        }

        &.trend-stable {
          background: rgba(245, 158, 11, 0.1);
          color: #f59e0b;
        }
      }
    }
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--app-text);
}

.card-title__icon {
  color: var(--app-text-secondary);
}

.chart-card, .shortcut-card, .activity-card, .webgis-card, .notify-card {
  border-radius: var(--app-radius-md);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    box-shadow: var(--app-shadow-lg);
    transform: translateY(-2px);
  }
}

.chart-card {
  &:hover {
    border-color: color-mix(in srgb, var(--app-primary) 20%, var(--app-border));
  }
}

.shortcut-card {
  &:hover {
    border-color: color-mix(in srgb, var(--app-accent) 20%, var(--app-border));
  }
}

.activity-card {
  &:hover {
    border-color: color-mix(in srgb, var(--app-info) 20%, var(--app-border));
  }
}

.equal-height-row {
  display: flex;
  flex-wrap: wrap;

  > .el-col {
    display: flex;

    > .el-card {
      flex: 1;
      display: flex;
      flex-direction: column;

      :deep(.el-card__body) {
        flex: 1;
        display: flex;
        flex-direction: column;
        justify-content: center;
      }
    }
  }
}

.compact-chart {
  :deep(.el-card__body) {
    padding: 12px;
  }
}

.shortcut-item {
  display: flex;
  align-items: center;
  padding: 12px;
  background: var(--app-surface-2);
  border-radius: var(--app-radius-md);
  border-left: 3px solid;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    background: linear-gradient(135deg, var(--app-surface-hover) 0%, color-mix(in srgb, var(--stat-color, var(--app-primary)) 8%, transparent) 100%);
    transform: translateX(6px) scale(1.02);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);

    .shortcut-name {
      font-weight: 600;
    }
  }

  .shortcut-name {
    margin-left: 8px;
    font-size: 14px;
    color: var(--app-text);
    transition: all 0.3s ease;
  }

  &.compact {
    padding: 8px 10px;

    .shortcut-name {
      margin-left: 6px;
      font-size: 13px;
    }
  }
}

.activity-item {
  display: flex;
  align-items: flex-start;
  padding: 12px 0;
  border-bottom: 1px solid var(--app-divider);

  &:last-child {
    border-bottom: none;
  }

  .activity-icon {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
    margin-right: 12px;

    &.activity-tree { background: color-mix(in srgb, var(--app-primary) 12%, transparent); }
    &.activity-shrub { background: color-mix(in srgb, var(--app-info) 12%, transparent); }
    &.activity-herb { background: color-mix(in srgb, var(--app-accent) 12%, transparent); }
  }

  .activity-content {
    flex: 1;

    .activity-title {
      font-size: 14px;
      font-weight: 500;
      margin-bottom: 4px;
    }

    .activity-meta {
      font-size: 12px;
      color: var(--app-text-muted);
      display: flex;
      justify-content: space-between;
    }
  }
}

.webgis-stats {
  display: flex;
  justify-content: space-around;
  padding: 16px 0;

  .webgis-stat-item {
    text-align: center;

    .webgis-stat-value {
      font-size: 28px;
      font-weight: bold;
      color: var(--app-info);
    }

    .webgis-stat-label {
      font-size: 12px;
      color: var(--app-text-muted);
      margin-top: 4px;
    }
  }
}

.full-height {
  height: 100%;

  :deep(.el-card__body) {
    display: flex;
    flex-direction: column;
    justify-content: center;
    height: calc(100% - 60px);
  }
}

.monitor-card {
  border-radius: var(--app-radius-md);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    box-shadow: var(--app-shadow-lg);
    transform: translateY(-2px);
  }

  &.env-card {
    .card-title__icon {
      color: var(--app-success);
    }
  }

  &.ai-card {
    &:hover {
      border-color: color-mix(in srgb, var(--app-info) 30%, var(--app-border));
    }
  }
}

.monitor-stats-vertical {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 4px 0;

  .monitor-stat-item-v {
    display: flex;
    align-items: center;
    padding: 10px 12px;
    background: var(--app-surface-2);
    border-radius: var(--app-radius-md);
    border-left: 3px solid var(--app-primary);

    &.plant {
      border-left-color: var(--app-primary);

      .monitor-stat-value {
        color: var(--app-primary);
      }
    }

    &.animal {
      border-left-color: var(--app-accent);

      .monitor-stat-value {
        color: var(--app-accent);
      }
    }

    &.ai {
      border-left-color: var(--app-info);

      .monitor-stat-value {
        color: var(--app-info);
      }
    }

    &.env {
      border-left-color: var(--app-success);

      .monitor-stat-value {
        color: var(--app-success);
      }
    }

    .monitor-stat-icon {
      font-size: 20px;
      margin-right: 12px;
    }

    .monitor-stat-content {
      .monitor-stat-value {
        font-size: 20px;
        font-weight: bold;
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;

        .trend-badge {
          font-size: 12px;
          padding: 2px 6px;
          border-radius: 4px;
          font-weight: 600;

          &.trend-up {
            background: rgba(16, 185, 129, 0.1);
            color: #10b981;
          }

          &.trend-down {
            background: rgba(239, 68, 68, 0.1);
            color: #ef4444;
          }

          &.trend-stable {
            background: rgba(245, 158, 11, 0.1);
            color: #f59e0b;
          }
        }
      }

      .monitor-stat-label {
        font-size: 12px;
        color: var(--app-text-muted);
        margin-top: 2px;
      }
    }
  }
}

.env-stats-vertical {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 4px 0;

  .env-stat-item-v {
    display: flex;
    align-items: center;
    padding: 10px 12px;
    background: var(--app-surface-2);
    border-radius: var(--app-radius-md);
    border-left: 3px solid var(--app-success);

    &.water {
      border-left-color: #06b6d4;

      .env-stat-value {
        color: #06b6d4;
      }
    }

    &.hydrology {
      border-left-color: #3b82f6;

      .env-stat-value {
        color: #3b82f6;
      }
    }

    &.meteorology {
      border-left-color: #f59e0b;

      .env-stat-value {
        color: #f59e0b;
      }
    }

    .env-stat-icon {
      font-size: 20px;
      margin-right: 12px;
    }

    .env-stat-content {
      .env-stat-value {
        font-size: 20px;
        font-weight: bold;
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;

        .trend-badge {
          font-size: 12px;
          padding: 2px 6px;
          border-radius: 4px;
          font-weight: 600;

          &.trend-up {
            background: rgba(16, 185, 129, 0.1);
            color: #10b981;
          }

          &.trend-down {
            background: rgba(239, 68, 68, 0.1);
            color: #ef4444;
          }

          &.trend-stable {
            background: rgba(245, 158, 11, 0.1);
            color: #f59e0b;
          }
        }
      }

      .env-stat-label {
        font-size: 12px;
        color: var(--app-text-muted);
        margin-top: 2px;
      }
    }
  }
}

.webgis-stats-vertical {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 4px 0;

  .webgis-stat-item-v {
    display: flex;
    align-items: center;
    padding: 10px 12px;
    background: var(--app-surface-2);
    border-radius: var(--app-radius-md);
    border-left: 3px solid var(--app-info);

    .webgis-stat-icon {
      font-size: 20px;
      margin-right: 12px;
    }

    .webgis-stat-content {
      .webgis-stat-value {
        font-size: 20px;
        font-weight: bold;
        color: var(--app-info);
      }

      .webgis-stat-label {
        font-size: 12px;
        color: var(--app-text-muted);
        margin-top: 2px;
      }
    }
  }
}

.notify-card {
  border-radius: var(--app-radius-md);
}

.notify-item {
  display: flex;
  align-items: flex-start;
  padding: 12px 0;
  border-bottom: 1px solid var(--app-divider);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    background: var(--app-surface-hover);
    padding-left: 8px;
    border-radius: var(--app-radius-sm);
  }

  &:last-child {
    border-bottom: none;
  }

  .notify-icon {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
    margin-right: 12px;
    transition: transform 0.3s ease;

    &.unread {
      background: color-mix(in srgb, var(--app-info) 12%, transparent);
      animation: pulse 2s infinite;
    }
    &.read { background: var(--app-surface-2); }

    &:hover {
      transform: scale(1.1);
    }
  }

  .notify-content {
    flex: 1;
    min-width: 0;

    .notify-title {
      font-size: 14px;
      color: var(--app-text);
      margin-bottom: 4px;
    }

    .notify-text {
      font-size: 12px;
      color: var(--app-text-secondary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      margin-bottom: 4px;
    }

    .notify-time {
      font-size: 12px;
      color: var(--app-text-muted);
    }
  }
}

.activity-list {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.activity-item-h {
  display: flex;
  align-items: flex-start;
  padding: 12px 16px;
  background: var(--app-surface-2);
  border-radius: var(--app-radius-md);
  min-width: 280px;
  flex: 1;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    background: linear-gradient(135deg, var(--app-surface-hover) 0%, color-mix(in srgb, var(--app-primary) 8%, transparent) 100%);
    transform: translateX(4px) scale(1.01);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);

    .activity-icon {
      transform: scale(1.1) rotate(5deg);
    }
  }

  .activity-icon {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
    margin-right: 12px;
    transition: transform 0.3s ease;

    &.activity-tree { background: color-mix(in srgb, var(--app-primary) 12%, transparent); }
    &.activity-shrub { background: color-mix(in srgb, var(--app-info) 12%, transparent); }
    &.activity-herb { background: color-mix(in srgb, var(--app-accent) 12%, transparent); }
    &.activity-mammal { background: color-mix(in srgb, var(--app-accent) 12%, transparent); }
    &.activity-bird { background: color-mix(in srgb, #ec4899 12%, transparent); }
  }

  .activity-content {
    flex: 1;

    .activity-title {
      font-size: 14px;
      font-weight: 500;
      margin-bottom: 4px;
    }

    .activity-meta {
      font-size: 12px;
      color: var(--app-text-muted);
      display: flex;
      justify-content: space-between;
    }
  }
}

@media (max-width: 768px) {
  .stats-row {
    flex-wrap: wrap;
    gap: 8px;
  }

  .stat-item {
    flex: 1;
    min-width: 140px;
  }
}
</style>
