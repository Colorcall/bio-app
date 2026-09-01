<template>
  <div class="chart-panel-wrapper">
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
          <span class="toolbar-label">X轴:</span>
          <el-select v-model="selectedXAxis" size="small" style="width: 150px" @change="handleAxisChange">
            <el-option v-for="col in columns" :key="col" :label="col" :value="col" />
          </el-select>
        </div>
        <div class="toolbar-item">
          <span class="toolbar-label">Y轴:</span>
          <el-select v-model="selectedYAxis" size="small" style="width: 150px" @change="handleAxisChange">
            <el-option v-for="col in columns" :key="col" :label="col" :value="col" />
          </el-select>
        </div>
      </div>
    </div>
    <!-- 图表容器 -->
    <div ref="chartRef" class="chart-panel" :style="{ height: currentHeight + 'px' }"></div>
    <!-- AI生成提示 -->
    <div class="chart-disclaimer">
      <el-icon><Warning /></el-icon>
      图表由AI生成，注意辨识准确度
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, shallowRef, computed } from 'vue'
import { Download, ArrowDown, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'

defineOptions({ name: 'ChartPanel' })

interface Props {
  option: echarts.EChartsOption
  height?: number
  theme?: 'light' | 'dark'
  showToolbar?: boolean
  hideTitle?: boolean
  columns?: string[] // Available columns from data
}

const props = withDefaults(defineProps<Props>(), {
  height: 350,
  theme: 'light',
  showToolbar: true,
  hideTitle: true,
  columns: () => []
})

const emit = defineEmits<{
  (e: 'update:chartType', type: string): void
  (e: 'update:colorScheme', scheme: string): void
  (e: 'update:axes', axes: { xAxis: string; yAxis: string }): void
}>()

const chartRef = ref<HTMLElement>()
const chartInstance = shallowRef<echarts.ECharts>()
const currentHeight = ref(props.height)

// 图表样式控制
const chartType = ref('bar')
const colorScheme = ref('default')
const fontSize = ref(12)
const selectedXAxis = ref('')
const selectedYAxis = ref('')

// 检测原始坐标轴配置
const detectOriginalAxes = () => {
  if (!props.option?.series || !props.columns?.length) return
  
  const series = Array.isArray(props.option.series) ? props.option.series[0] : props.option.series
  if (!series) return

  // Read axis names from the ECharts option if available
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

// 处理图表选项，根据设置修改样式
const processedOption = computed(() => {
  if (!props.option) return {}
  
  const opt = JSON.parse(JSON.stringify(props.option)) // 深拷贝
  
  // 移除标题
  if (props.hideTitle) {
    opt.title = undefined
  }
  
  // 应用配色方案
  opt.color = colorSchemes[colorScheme.value]
  
  // 应用字体大小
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
  
  return opt
})

// 转换图表类型
const convertChartType = (option: any, newType: string) => {
  if (!option?.series) return option
  
  const opt = JSON.parse(JSON.stringify(option))
  const series = Array.isArray(opt.series) ? opt.series : [opt.series]
  
  series.forEach((s: any) => {
    // 清除旧的类型特定属性
    delete s.areaStyle
    delete s.radius
    delete s.center
    delete s.symbolSize
    
    switch (newType) {
      case 'bar':
        s.type = 'bar'
        break
      case 'line':
        s.type = 'line'
        s.smooth = true
        break
      case 'area':
        s.type = 'line'
        s.smooth = true
        s.areaStyle = { opacity: 0.3 }
        break
      case 'pie':
        s.type = 'pie'
        s.radius = '60%'
        s.center = ['50%', '50%']
        // 转换数据格式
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
        // 转换数据格式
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
      case 'scatter':
        s.type = 'scatter'
        s.symbolSize = 10
        break
    }
  })
  
  // 饼图不需要坐标轴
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
}

const resizeChart = () => {
  chartInstance.value?.resize()
}

const handleHeightChange = () => {
  // 延迟 resize 以确保 DOM 更新完成
  setTimeout(() => {
    resizeChart()
  }, 50)
}

// 图表类型切换
const handleChartTypeChange = () => {
  if (!chartInstance.value || !props.option) return
  
  const convertedOption = convertChartType(processedOption.value, chartType.value)
  chartInstance.value.setOption(convertedOption, true)
  emit('update:chartType', chartType.value)
}

// 样式变更（配色、字号）
const handleStyleChange = () => {
  if (!chartInstance.value) return
  
  // 如果是转换过的图表类型，需要重新应用转换
  const baseOption = processedOption.value
  const finalOption = chartType.value !== detectOriginalChartType() 
    ? convertChartType(baseOption, chartType.value)
    : baseOption
  
  chartInstance.value.setOption(finalOption, true)
  emit('update:colorScheme', colorScheme.value)
}

// 坐标轴变更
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
      // SVG 导出
      dataUrl = chartInstance.value.renderToSVGString()
      const blob = new Blob([dataUrl], { type: 'image/svg+xml' })
      const url = URL.createObjectURL(blob)
      filename = `chart_${timestamp}.svg`
      downloadFile(url, filename)
      URL.revokeObjectURL(url)
    } else {
      // PNG/JPEG 导出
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
})

defineExpose({
  getInstance: () => chartInstance.value,
  resize: resizeChart,
  exportChart: handleExport
})
</script>

<style lang="scss" scoped>
.chart-panel-wrapper {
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
</style>
