<template>
  <div class="interactive-chart-wrapper">
    <!-- 图表工具栏 -->
    <div v-if="showToolbar" class="chart-toolbar">
      <div class="toolbar-row">
        <!-- 图表类型 -->
        <div class="toolbar-item">
          <span class="toolbar-label">图表:</span>
          <el-select v-model="chartType" size="small" style="width: 100px" @change="handleChartTypeChange">
            <el-option label="柱状图" value="bar" />
            <el-option label="折线图" value="line" />
            <el-option label="饼图" value="pie" />
            <el-option label="环形图" value="doughnut" />
            <el-option label="面积图" value="area" />
            <el-option label="散点图" value="scatter" />
          </el-select>
        </div>

        <!-- 配色方案 -->
        <div class="toolbar-item">
          <span class="toolbar-label">配色:</span>
          <el-select v-model="colorScheme" size="small" style="width: 100px" @change="handleStyleChange">
            <el-option label="默认蓝" value="default" />
            <el-option label="森林绿" value="forest" />
            <el-option label="海洋蓝" value="ocean" />
            <el-option label="日落橙" value="sunset" />
            <el-option label="紫罗兰" value="violet" />
            <el-option label="多彩" value="colorful" />
          </el-select>
        </div>

        <!-- 字体大小 -->
        <div class="toolbar-item">
          <span class="toolbar-label">字号:</span>
          <el-select v-model="fontSize" size="small" style="width: 80px" @change="handleStyleChange">
            <el-option label="小" :value="10" />
            <el-option label="中" :value="12" />
            <el-option label="大" :value="14" />
            <el-option label="特大" :value="16" />
          </el-select>
        </div>

        <!-- 尺寸调整 -->
        <div class="toolbar-item">
          <span class="toolbar-label">高度:</span>
          <el-slider
            v-model="currentHeight"
            :min="200"
            :max="800"
            :step="50"
            style="width: 100px"
            @change="handleHeightChange"
          />
          <span class="size-label">{{ currentHeight }}px</span>
        </div>

        <!-- 导出按钮 -->
        <div class="toolbar-item">
          <el-dropdown @command="handleExport">
            <el-button size="small" type="primary">
              <el-icon><Download /></el-icon>
              导出
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="png">PNG 格式</el-dropdown-item>
                <el-dropdown-item command="jpeg">JPEG 格式</el-dropdown-item>
                <el-dropdown-item command="svg">SVG 格式</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>

      <!-- 坐标轴选择 -->
      <div v-if="columns?.length > 0 && chartType !== 'pie' && chartType !== 'doughnut'" class="toolbar-row" style="margin-top: 8px">
        <div class="toolbar-item">
          <span class="toolbar-label">X 轴:</span>
          <el-select v-model="selectedXAxis" size="small" style="width: 150px" @change="handleAxisChange">
            <el-option v-for="col in columns" :key="col" :label="col" :value="col" />
          </el-select>
        </div>
        <div class="toolbar-item">
          <span class="toolbar-label">Y 轴:</span>
          <el-select v-model="selectedYAxis" size="small" style="width: 150px" @change="handleAxisChange">
            <el-option v-for="col in columns" :key="col" :label="col" :value="col" />
          </el-select>
        </div>
      </div>
    </div>

    <!-- 增强工具栏（缩放、筛选、下钻） -->
    <div class="enhanced-toolbar">
      <el-button-group>
        <el-tooltip content="放大">
          <el-button size="small" @click="handleZoomIn">
            <el-icon><ZoomIn /></el-icon>
          </el-button>
        </el-tooltip>
        <el-tooltip content="缩小">
          <el-button size="small" @click="handleZoomOut">
            <el-icon><ZoomOut /></el-icon>
          </el-button>
        </el-tooltip>
        <el-tooltip content="重置">
          <el-button size="small" @click="handleReset">
            <el-icon><RefreshRight /></el-icon>
          </el-button>
        </el-tooltip>
        <el-divider direction="vertical" />
        <el-tooltip content="数据筛选">
          <el-button size="small" @click="showFilterPanel = !showFilterPanel">
            <el-icon><Filter /></el-icon>
            筛选
          </el-button>
        </el-tooltip>
        <el-tooltip content="数据下钻">
          <el-button size="small" @click="handleDrillDown" :disabled="!canDrillDown">
            <el-icon><DArrowRight /></el-icon>
            下钻
          </el-button>
        </el-tooltip>
        <el-tooltip content="全屏">
          <el-button size="small" @click="handleFullscreen">
            <el-icon><FullScreen /></el-icon>
          </el-button>
        </el-tooltip>
      </el-button-group>

      <!-- 筛选面板 -->
      <el-collapse-transition>
        <div v-if="showFilterPanel" class="filter-panel">
          <div class="filter-item" v-for="(filter, idx) in activeFilters" :key="idx">
            <span class="filter-label">{{ filter.column }}:</span>
            <el-select v-model="filter.values" multiple collapse-tags collapse-tags-tooltip
                       size="small" style="width: 200px" @change="applyFilters">
              <el-option v-for="val in getFilterOptions(filter.column)" :key="val" :label="val" :value="val" />
            </el-select>
            <el-button size="small" text type="danger" @click="removeFilter(idx)">
              <el-icon><Close /></el-icon>
            </el-button>
          </div>
          <el-button size="small" @click="addFilter">
            <el-icon><Plus /></el-icon>
            添加筛选
          </el-button>
        </div>
      </el-collapse-transition>
    </div>

    <!-- 图表容器 -->
    <div ref="chartRef" class="chart-panel" :style="{ height: currentHeight + 'px' }"></div>

    <!-- AI 生成提示 -->
    <div class="chart-disclaimer">
      <el-icon><Warning /></el-icon>
      图表由 AI 生成，注意辨识准确度
    </div>

    <!-- 全屏容器 -->
    <teleport to="body">
      <div v-if="isFullscreen" class="fullscreen-chart" @click.self="handleExitFullscreen">
        <div class="fullscreen-header">
          <span class="fullscreen-title">{{ title || '图表预览' }}</span>
          <el-button size="small" @click="handleExitFullscreen">
            <el-icon><Close /></el-icon>
            关闭
          </el-button>
        </div>
        <div ref="fullscreenChartRef" class="fullscreen-content"></div>
      </div>
    </teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, shallowRef, computed, nextTick } from 'vue'
import {
  Download, ArrowDown, Warning, ZoomIn, ZoomOut, RefreshRight, Filter, DArrowRight,
  FullScreen, Close, Plus
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'

defineOptions({ name: 'InteractiveChart' })

interface Props {
  option: echarts.EChartsOption
  title?: string
  height?: number
  theme?: 'light' | 'dark'
  showToolbar?: boolean
  hideTitle?: boolean
  columns?: string[]
  data?: Record<string, any>[]
  enableDrillDown?: boolean
  drillDownLevels?: string[]
}

const props = withDefaults(defineProps<Props>(), {
  height: 350,
  theme: 'light',
  showToolbar: true,
  hideTitle: true,
  columns: () => [],
  data: () => [],
  enableDrillDown: false,
  drillDownLevels: () => ['year', 'month', 'day']
})

const emit = defineEmits<{
  (e: 'update:chartType', type: string): void
  (e: 'update:colorScheme', scheme: string): void
  (e: 'update:axes', axes: { xAxis: string; yAxis: string }): void
  (e: 'drilldown', level: string, filters: Record<string, any[]>): void
  (e: 'filter-change', filters: Record<string, any[]>): void
}>()

const chartRef = ref<HTMLElement>()
const fullscreenChartRef = ref<HTMLElement>()
const chartInstance = shallowRef<echarts.ECharts>()
const fullscreenInstance = shallowRef<echarts.ECharts>()
const currentHeight = ref(props.height)
const isFullscreen = ref(false)

// 图表样式控制
const chartType = ref('bar')
const colorScheme = ref('default')
const fontSize = ref(12)
const selectedXAxis = ref('')
const selectedYAxis = ref('')

// 筛选和下钻
const showFilterPanel = ref(false)
const activeFilters = ref<Array<{ column: string; values: any[] }>>([])
const drillDownLevel = ref(0)
const canDrillDown = computed(() => props.enableDrillDown && drillDownLevel.value < props.drillDownLevels.length - 1)

// 缩放状态
const zoomState = ref({
  xAxisRange: [0, 1] as [number, number],
  scale: 1
})

// 配色方案定义
const colorSchemes: Record<string, string[]> = {
  default: ['#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de', '#3ba272', '#fc8452', '#9a60b4'],
  forest: ['#2d5a27', '#4a7c59', '#6b9b4e', '#8fbc8f', '#a8d5a2', '#c1e6b8', '#d4f0cd', '#e8f9e2'],
  ocean: ['#003f5c', '#2f4b7c', '#665191', '#a05195', '#d45087', '#f95d6a', '#ff7c43', '#ffa600'],
  sunset: ['#ff6b35', '#f7c59f', '#efa00b', '#d65108', '#591f0a', '#1e3d59', '#f5f0e1', '#ff9f1c'],
  violet: ['#7c3aed', '#8b5cf6', '#a78bfa', '#c4b5fd', '#ddd6fe', '#ede9fe', '#f5f3ff', '#6d28d9'],
  colorful: ['#e41a1c', '#377eb8', '#4daf4a', '#984ea3', '#ff7f00', '#ffff33', '#a65628', '#f781bf']
}

// 检测原始图表类型
const detectOriginalChartType = () => {
  if (!props.option?.series) return 'bar'
  const series = Array.isArray(props.option.series) ? props.option.series[0] : props.option.series
  if (!series) return 'bar'
  const type = (series as any).type || 'bar'
  if (type === 'pie' && (series as any).radius && Array.isArray((series as any).radius)) {
    return 'doughnut'
  }
  if (type === 'line' && (series as any).areaStyle) {
    return 'area'
  }
  return type
}

// 检测原始坐标轴
const detectOriginalAxes = () => {
  if (!props.option?.series || !props.columns?.length) return
  const series = Array.isArray(props.option.series) ? props.option.series[0] : props.option.series
  if (!series) return

  const xAxisCfg = props.option.xAxis && (Array.isArray(props.option.xAxis) ? props.option.xAxis[0] : props.option.xAxis)
  const yAxisCfg = props.option.yAxis && (Array.isArray(props.option.yAxis) ? props.option.yAxis[0] : props.option.yAxis)

  const xName = (xAxisCfg as any)?.name
  const yName = (yAxisCfg as any)?.name

  if (xName && props.columns.includes(xName)) {
    selectedXAxis.value = xName
  } else if (props.columns.length > 0) {
    selectedXAxis.value = props.columns[0]
  }

  if (yName && props.columns.includes(yName)) {
    selectedYAxis.value = yName
  } else if (props.columns.length > 1) {
    selectedYAxis.value = props.columns[1]
  }
}

// 处理图表选项
const processedOption = computed(() => {
  if (!props.option) return {}

  const opt = JSON.parse(JSON.stringify(props.option))

  if (props.hideTitle) {
    opt.title = undefined
  }

  opt.color = colorSchemes[colorScheme.value]

  if (opt.xAxis) {
    const xAxis = Array.isArray(opt.xAxis) ? opt.xAxis : [opt.xAxis]
    xAxis.forEach((axis: any) => {
      if (axis.axisLabel) axis.axisLabel.fontSize = fontSize.value
      else axis.axisLabel = { fontSize: fontSize.value }
    })
  }
  if (opt.yAxis) {
    const yAxis = Array.isArray(opt.yAxis) ? opt.yAxis : [opt.yAxis]
    yAxis.forEach((axis: any) => {
      if (axis.axisLabel) axis.axisLabel.fontSize = fontSize.value
      else axis.axisLabel = { fontSize: fontSize.value }
    })
  }
  if (opt.legend) {
    opt.legend.textStyle = { ...opt.legend.textStyle, fontSize: fontSize.value }
  }

  // 应用缩放
  if (opt.xAxis && zoomState.value.xAxisRange) {
    const xAxis = Array.isArray(opt.xAxis) ? opt.xAxis[0] : opt.xAxis
    if (xAxis.data) {
      const start = Math.floor(xAxis.data.length * zoomState.value.xAxisRange[0])
      const end = Math.ceil(xAxis.data.length * zoomState.value.xAxisRange[1])
      xAxis.data = xAxis.data.slice(start, end)
      // 同步更新 series 数据
      if (opt.series) {
        const series = Array.isArray(opt.series) ? opt.series : [opt.series]
        series.forEach((s: any) => {
          if (s.data) {
            s.data = s.data.slice(start, end)
          }
        })
      }
    }
  }

  return opt
})

// 转换图表类型
const convertChartType = (option: any, newType: string) => {
  if (!option?.series) return option

  const opt = JSON.parse(JSON.stringify(option))
  const series = Array.isArray(opt.series) ? opt.series : [opt.series]

  series.forEach((s: any) => {
    delete s.areaStyle
    delete s.radius
    delete s.center
    delete s.symbolSize

    switch (newType) {
      case 'bar': s.type = 'bar'; break
      case 'line': s.type = 'line'; s.smooth = true; break
      case 'area': s.type = 'line'; s.smooth = true; s.areaStyle = { opacity: 0.3 }; break
      case 'pie':
        s.type = 'pie'
        s.radius = '60%'
        s.center = ['50%', '50%']
        if (opt.xAxis && s.data) {
          const xData = Array.isArray(opt.xAxis) ? opt.xAxis[0].data : opt.xAxis.data
          if (xData) {
            s.data = s.data.map((val: any, idx: number) => ({
              name: xData[idx],
              value: typeof val === 'object' ? val.value : val
            }))
          }
        }
        break
      case 'doughnut':
        s.type = 'pie'
        s.radius = ['40%', '70%']
        s.center = ['50%', '50%']
        if (opt.xAxis && s.data) {
          const xData = Array.isArray(opt.xAxis) ? opt.xAxis[0].data : opt.xAxis.data
          if (xData) {
            s.data = s.data.map((val: any, idx: number) => ({
              name: xData[idx],
              value: typeof val === 'object' ? val.value : val
            }))
          }
        }
        break
      case 'scatter': s.type = 'scatter'; s.symbolSize = 10; break
    }
  })

  if (newType === 'pie' || newType === 'doughnut') {
    opt.xAxis = undefined
    opt.yAxis = undefined
    opt.grid = undefined
  }

  opt.series = series
  return opt
}

const initChart = () => {
  if (!chartRef.value) return

  chartInstance.value = echarts.init(chartRef.value, props.theme)
  chartType.value = detectOriginalChartType()
  detectOriginalAxes()
  chartInstance.value.setOption(processedOption.value)

  // 绑定缩放事件
  chartInstance.value.on('globalout', () => {
    // 可以在这里添加 tooltip 相关逻辑
  })
}

const initFullscreenChart = async () => {
  if (!fullscreenChartRef.value) return
  await nextTick()
  fullscreenInstance.value = echarts.init(fullscreenChartRef.value, props.theme)
  fullscreenInstance.value.setOption(processedOption.value)
}

const resizeChart = () => {
  chartInstance.value?.resize()
  fullscreenInstance.value?.resize()
}

const handleHeightChange = () => {
  setTimeout(() => {
    resizeChart()
  }, 50)
}

const handleChartTypeChange = () => {
  if (!chartInstance.value || !props.option) return

  const convertedOption = convertChartType(processedOption.value, chartType.value)
  chartInstance.value.setOption(convertedOption, true)
  emit('update:chartType', chartType.value)
}

const handleStyleChange = () => {
  if (!chartInstance.value) return

  const baseOption = processedOption.value
  const finalOption = chartType.value !== detectOriginalChartType()
    ? convertChartType(baseOption, chartType.value)
    : baseOption

  chartInstance.value.setOption(finalOption, true)
  emit('update:colorScheme', colorScheme.value)
}

const handleAxisChange = () => {
  if (!chartInstance.value || !selectedXAxis.value || !selectedYAxis.value) return

  emit('update:axes', { xAxis: selectedXAxis.value, yAxis: selectedYAxis.value })
}

// 导出图片
const handleExport = (format: 'png' | 'jpeg' | 'svg') => {
  if (!chartInstance.value) {
    ElMessage.warning('图表尚未加载')
    return
  }

  try {
    let dataUrl: string
    let filename: string
    const timestamp = new Date().toISOString().slice(0, 10)

    if (format === 'svg') {
      dataUrl = chartInstance.value.renderToSVGString()
      const blob = new Blob([dataUrl], { type: 'image/svg+xml' })
      const url = URL.createObjectURL(blob)
      filename = `chart_${timestamp}.svg`
      downloadFile(url, filename)
      URL.revokeObjectURL(url)
    } else {
      dataUrl = chartInstance.value.getDataURL({
        type: format,
        pixelRatio: 2,
        backgroundColor: format === 'jpeg' ? '#fff' : undefined
      })
      filename = `chart_${timestamp}.${format}`
      downloadFile(dataUrl, filename)
    }

    ElMessage.success(`已导出 ${format.toUpperCase()} 格式图片`)
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败')
  }
}

const downloadFile = (url: string, filename: string) => {
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

// 缩放功能
const handleZoomIn = () => {
  if (!chartInstance.value) return

  const currentOption = chartInstance.value.getOption()
  const xAxis = Array.isArray(currentOption.xAxis) ? currentOption.xAxis[0] : currentOption.xAxis

  if (xAxis && xAxis.data) {
    const range = zoomState.value.xAxisRange[1] - zoomState.value.xAxisRange[0]
    if (range > 0.2) {
      const center = (zoomState.value.xAxisRange[0] + zoomState.value.xAxisRange[1]) / 2
      const newRange = range * 0.7
      zoomState.value.xAxisRange = [
        Math.max(0, center - newRange / 2),
        Math.min(1, center + newRange / 2)
      ]
      chartInstance.value.setOption(processedOption.value)
    }
  } else {
    ElMessage.warning('当前图表不支持缩放')
  }
}

const handleZoomOut = () => {
  if (!chartInstance.value) return

  const range = zoomState.value.xAxisRange[1] - zoomState.value.xAxisRange[0]
  if (range < 1) {
    const center = (zoomState.value.xAxisRange[0] + zoomState.value.xAxisRange[1]) / 2
    const newRange = Math.min(1, range * 1.5)
    zoomState.value.xAxisRange = [
      Math.max(0, center - newRange / 2),
      Math.min(1, center + newRange / 2)
    ]
    chartInstance.value.setOption(processedOption.value)
  }
}

const handleReset = () => {
  zoomState.value = { xAxisRange: [0, 1], scale: 1 }
  chartInstance.value?.setOption(processedOption.value)
  activeFilters.value = []
  drillDownLevel.value = 0
  ElMessage.success('已重置')
}

// 筛选功能
const getFilterOptions = (column: string) => {
  if (!props.data || !column) return []
  const values = new Set(props.data.map(row => row[column]))
  return Array.from(values)
}

const addFilter = () => {
  if (props.columns && props.columns.length > 0) {
    activeFilters.value.push({ column: props.columns[0], values: [] })
  }
}

const removeFilter = (idx: number) => {
  activeFilters.value.splice(idx, 1)
  applyFilters()
}

const applyFilters = () => {
  emit('filter-change', Object.fromEntries(
    activeFilters.value.map(f => [f.column, f.values])
  ))
  ElMessage.success('筛选已应用')
}

// 下钻功能
const handleDrillDown = () => {
  if (!canDrillDown.value) return

  const nextLevel = props.drillDownLevels[drillDownLevel.value + 1]
  drillDownLevel.value++

  emit('drilldown', nextLevel, Object.fromEntries(
    activeFilters.value.map(f => [f.column, f.values])
  ))

  ElMessage.success(`已下钻到${nextLevel}维度`)
}

// 全屏功能
const handleFullscreen = async () => {
  isFullscreen.value = true
  await nextTick()
  await initFullscreenChart()
}

const handleExitFullscreen = () => {
  isFullscreen.value = false
  fullscreenInstance.value?.dispose()
  fullscreenInstance.value = undefined
}

watch(() => props.option, (newOption) => {
  if (chartInstance.value && newOption) {
    const opt = props.hideTitle ? { ...newOption, title: undefined } : newOption
    chartInstance.value.setOption(opt, true)
    detectOriginalAxes()
  }
}, { deep: true })

watch(() => props.columns, () => {
  detectOriginalAxes()
}, { deep: true })

watch(() => props.height, (newHeight) => {
  currentHeight.value = newHeight
  setTimeout(resizeChart, 50)
})

onMounted(() => {
  initChart()
  window.addEventListener('resize', resizeChart)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeChart)
  chartInstance.value?.dispose()
  fullscreenInstance.value?.dispose()
})

defineExpose({
  getInstance: () => chartInstance.value,
  resize: resizeChart,
  exportChart: handleExport,
  refresh: () => chartInstance.value?.setOption(processedOption.value)
})
</script>

<style lang="scss" scoped>
.interactive-chart-wrapper {
  width: 100%;
}

.chart-toolbar {
  padding: 10px 12px;
  margin-bottom: 8px;
  background: var(--el-fill-color-lighter);
  border-radius: 6px;

  .toolbar-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 16px;
  }

  .toolbar-item {
    display: flex;
    align-items: center;
    gap: 6px;

    .toolbar-label {
      font-size: 12px;
      color: var(--el-text-color-regular);
      white-space: nowrap;
    }

    .size-label {
      font-size: 11px;
      color: var(--el-text-color-secondary);
      min-width: 45px;
    }
  }
}

.enhanced-toolbar {
  padding: 8px 12px;
  margin-bottom: 8px;
  background: var(--el-fill-color-light);
  border-radius: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;

  .filter-panel {
    width: 100%;
    margin-top: 8px;
    padding: 12px;
    background: var(--el-bg-color);
    border-radius: 4px;

    .filter-item {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;

      &:last-child {
        margin-bottom: 0;
      }

      .filter-label {
        font-size: 12px;
        color: var(--el-text-color-regular);
        white-space: nowrap;
      }
    }
  }
}

.chart-panel {
  width: 100%;
  min-height: 200px;
  transition: height 0.2s ease;
}

.chart-disclaimer {
  margin-top: 8px;
  padding: 6px 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-lighter);
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 6px;

  .el-icon {
    font-size: 14px;
    color: var(--el-color-warning);
  }
}

.fullscreen-chart {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.85);
  z-index: 9999;
  display: flex;
  flex-direction: column;

  .fullscreen-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 24px;
    background: var(--el-bg-color);

    .fullscreen-title {
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }
  }

  .fullscreen-content {
    flex: 1;
    padding: 24px;
    background: var(--el-bg-color);
  }
}
</style>
