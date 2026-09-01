<template>
  <div class="time-slider-widget">
    <!-- Layer Selection -->
    <div class="widget-section">
      <div class="section-label">时序图层</div>
      <el-select v-model="selectedLayerId" placeholder="选择支持时序的图层" @change="handleLayerChange" class="full-width">
        <el-option
          v-for="layer in temporalLayers"
          :key="layer.id"
          :label="layer.name"
          :value="layer.id"
        />
      </el-select>
    </div>

    <template v-if="selectedLayer && hasTemporalSupport">
      <!-- Time Range Info -->
      <div class="time-range-info">
        <el-tag type="info" size="small">
          {{ formatDateTime(timeConfig.startTime) }} - {{ formatDateTime(timeConfig.endTime) }}
        </el-tag>
      </div>

      <!-- Time Slider -->
      <div class="time-slider-container">
        <el-slider
          v-model="currentTimeValue"
          :min="0"
          :max="timeSteps.length - 1"
          :step="1"
          :marks="timeMarks"
          :format-tooltip="formatSliderTooltip"
          @change="handleTimeChange"
        />
      </div>

      <!-- Current Time Display -->
      <div class="current-time-display">
        <el-icon class="time-icon"><Clock /></el-icon>
        <span class="time-value">{{ currentTimeDisplay }}</span>
      </div>

      <!-- Playback Controls -->
      <div class="playback-controls">
        <el-button-group>
          <el-button :icon="DArrowLeft" size="small" @click="stepBackward" title="上一步" />
          <el-button 
            :icon="isPlaying ? VideoPause : VideoPlay" 
            size="small" 
            :type="isPlaying ? 'danger' : 'primary'"
            @click="togglePlayback"
            :title="isPlaying ? '暂停' : '播放'"
          />
          <el-button :icon="DArrowRight" size="small" @click="stepForward" title="下一步" />
        </el-button-group>
        
        <el-select v-model="playbackSpeed" size="small" class="speed-select">
          <el-option label="0.5x" :value="2000" />
          <el-option label="1x" :value="1000" />
          <el-option label="2x" :value="500" />
          <el-option label="4x" :value="250" />
        </el-select>
      </div>

      <!-- Time Granularity -->
      <div class="widget-section">
        <div class="section-label">时间粒度</div>
        <el-radio-group v-model="timeGranularity" size="small" @change="updateTimeSteps">
          <el-radio-button label="hour">小时</el-radio-button>
          <el-radio-button label="day">天</el-radio-button>
          <el-radio-button label="week">周</el-radio-button>
          <el-radio-button label="month">月</el-radio-button>
          <el-radio-button label="year">年</el-radio-button>
        </el-radio-group>
      </div>

      <!-- Custom Date Range -->
      <div class="widget-section">
        <div class="section-label">自定义时间范围</div>
        <el-date-picker
          v-model="customDateRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          size="small"
          class="full-width"
          @change="handleCustomRangeChange"
        />
      </div>

      <!-- Loop Option -->
      <div class="widget-section">
        <el-checkbox v-model="loopPlayback">循环播放</el-checkbox>
      </div>
    </template>

    <div v-else-if="selectedLayerId" class="empty-state">
      <el-icon class="empty-icon" :size="48"><Clock /></el-icon>
      <p class="empty-text">该图层不支持时序数据</p>
      <p class="empty-hint">仅支持启用了TIME维度的WMS图层</p>
    </div>
    <div v-else class="empty-state">
      <el-icon class="empty-icon" :size="48"><Clock /></el-icon>
      <p class="empty-text">请选择图层</p>
      <p class="empty-hint">选择一个支持时序的图层进行时间控制</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onUnmounted, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { VideoPlay, VideoPause, DArrowLeft, DArrowRight, Clock } from '@element-plus/icons-vue'
import request from '@/config/axios'

interface LayerInfo {
  id: number
  name: string
  type?: string
  leaflet?: any
  serviceType?: string
  url?: string
  timeExtent?: {
    start: string
    end: string
  }
}

interface TimeConfig {
  startTime: Date
  endTime: Date
  currentTime: Date
}

const props = defineProps<{
  layers: LayerInfo[]
  map?: any
}>()

const emit = defineEmits<{
  (e: 'time-changed', layerId: number, time: Date): void
}>()

const selectedLayerId = ref<number | null>(null)
const currentTimeValue = ref(0)
const isPlaying = ref(false)
const playbackSpeed = ref(1000)
const timeGranularity = ref<'hour' | 'day' | 'week' | 'month' | 'year'>('day')
const loopPlayback = ref(true)
const customDateRange = ref<[Date, Date] | null>(null)

let playbackTimer: ReturnType<typeof setInterval> | null = null

const timeConfig = ref<TimeConfig>({
  startTime: new Date(Date.now() - 30 * 24 * 60 * 60 * 1000), // 30 days ago
  endTime: new Date(),
  currentTime: new Date()
})

// Backend temporal layers list
const backendTemporalLayers = ref<LayerInfo[]>([])

// Load temporal layers from backend on mount
onMounted(async () => {
  try {
    const response = await request.get({ url: '/webgis/layer/temporal/list' })
    if (response && Array.isArray(response)) {
      backendTemporalLayers.value = response
      console.log('[TimeSlider] Loaded temporal layers from backend:', response.length)
    }
  } catch (error) {
    console.error('[TimeSlider] Failed to load temporal layers:', error)
  }
})

// Filter layers that support temporal data (from backend or have timeExtent)
const temporalLayers = computed(() => {
  // Merge backend temporal layers with layers that have timeExtent
  const backendIds = new Set(backendTemporalLayers.value.map(l => l.id))
  
  return props.layers.filter(layer => {
    return backendIds.has(layer.id) || layer.timeExtent
  })
})

const selectedLayer = computed(() => {
  if (!selectedLayerId.value) return null
  return props.layers.find(l => l.id === selectedLayerId.value)
})

const hasTemporalSupport = computed(() => {
  // For now, assume all WMS layers might support TIME
  return selectedLayer.value?.serviceType === 'wms' || 
         selectedLayer.value?.type === 'wms' ||
         selectedLayer.value?.timeExtent
})

// Generate time steps based on granularity
const timeSteps = computed(() => {
  const steps: Date[] = []
  const start = timeConfig.value.startTime.getTime()
  const end = timeConfig.value.endTime.getTime()
  
  let interval: number
  switch (timeGranularity.value) {
    case 'hour': interval = 60 * 60 * 1000; break
    case 'day': interval = 24 * 60 * 60 * 1000; break
    case 'week': interval = 7 * 24 * 60 * 60 * 1000; break
    case 'month': interval = 30 * 24 * 60 * 60 * 1000; break
    case 'year': interval = 365 * 24 * 60 * 60 * 1000; break
    default: interval = 24 * 60 * 60 * 1000
  }
  
  // Limit to max 100 steps for performance
  const maxSteps = 100
  const actualInterval = Math.max(interval, (end - start) / maxSteps)
  
  for (let t = start; t <= end; t += actualInterval) {
    steps.push(new Date(t))
  }
  
  return steps
})

// Slider marks for key positions
const timeMarks = computed(() => {
  if (timeSteps.value.length <= 5) {
    const marks: Record<number, string> = {}
    timeSteps.value.forEach((step, index) => {
      marks[index] = formatShortDate(step)
    })
    return marks
  }
  // Show marks at 0%, 25%, 50%, 75%, 100%
  const len = timeSteps.value.length - 1
  return {
    0: formatShortDate(timeSteps.value[0]),
    [Math.floor(len * 0.25)]: '',
    [Math.floor(len * 0.5)]: formatShortDate(timeSteps.value[Math.floor(len * 0.5)]),
    [Math.floor(len * 0.75)]: '',
    [len]: formatShortDate(timeSteps.value[len])
  }
})

const currentTimeDisplay = computed(() => {
  const step = timeSteps.value[currentTimeValue.value]
  return step ? formatDateTime(step) : '-'
})

const formatDateTime = (date: Date): string => {
  if (!date) return '-'
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const formatShortDate = (date: Date): string => {
  if (!date) return ''
  if (timeGranularity.value === 'hour') {
    return date.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit' })
  }
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

const formatSliderTooltip = (value: number): string => {
  const step = timeSteps.value[value]
  return step ? formatDateTime(step) : ''
}

const handleLayerChange = async () => {
  if (!selectedLayer.value) return
  
  // Try to fetch temporal extent from backend
  try {
    const response = await request.get({ 
      url: '/webgis/layer/temporal/extent',
      params: { layerId: selectedLayerId.value }
    })
    
    if (response && response.timeEnabled) {
      console.log('[TimeSlider] Loaded temporal extent from backend:', response)
      
      if (response.timeStart) {
        timeConfig.value.startTime = new Date(response.timeStart)
      }
      if (response.timeEnd) {
        timeConfig.value.endTime = new Date(response.timeEnd)
      }
      if (response.timeDefault) {
        timeConfig.value.currentTime = new Date(response.timeDefault)
      }
      
      // Parse time steps if available
      if (response.timeSteps) {
        try {
          const steps = JSON.parse(response.timeSteps)
          console.log('[TimeSlider] Parsed time steps:', steps.length)
        } catch (e) {
          console.error('[TimeSlider] Failed to parse time steps:', e)
        }
      }
    }
  } catch (error) {
    console.warn('[TimeSlider] Failed to load temporal extent from backend:', error)
    
    // Fallback to local timeExtent if available
    if (selectedLayer.value.timeExtent) {
      timeConfig.value.startTime = new Date(selectedLayer.value.timeExtent.start)
      timeConfig.value.endTime = new Date(selectedLayer.value.timeExtent.end)
    }
  }
  
  currentTimeValue.value = 0
  stopPlayback()
}

const handleTimeChange = (value: number) => {
  const newTime = timeSteps.value[value]
  if (!newTime || !selectedLayer.value) return
  
  timeConfig.value.currentTime = newTime
  applyTimeToLayer(newTime)
}

const applyTimeToLayer = (time: Date) => {
  if (!selectedLayer.value || !selectedLayer.value.leaflet) return
  
  const isoTime = time.toISOString()
  const layer = selectedLayer.value.leaflet
  
  try {
    // For WMS layers, update the TIME parameter
    if (layer.setParams) {
      layer.setParams({ TIME: isoTime }, false)
      layer.redraw()
      console.log('[TimeSlider] Applied time to WMS layer:', selectedLayer.value.name, isoTime)
    }
    
    emit('time-changed', selectedLayerId.value!, time)
  } catch (error) {
    console.error('[TimeSlider] Error applying time:', error)
  }
}

const updateTimeSteps = () => {
  currentTimeValue.value = 0
}

const handleCustomRangeChange = (range: [Date, Date] | null) => {
  if (!range) return
  timeConfig.value.startTime = range[0]
  timeConfig.value.endTime = range[1]
  currentTimeValue.value = 0
}

const togglePlayback = () => {
  if (isPlaying.value) {
    stopPlayback()
  } else {
    startPlayback()
  }
}

const startPlayback = () => {
  isPlaying.value = true
  playbackTimer = setInterval(() => {
    if (currentTimeValue.value < timeSteps.value.length - 1) {
      currentTimeValue.value++
      handleTimeChange(currentTimeValue.value)
    } else if (loopPlayback.value) {
      currentTimeValue.value = 0
      handleTimeChange(0)
    } else {
      stopPlayback()
    }
  }, playbackSpeed.value)
}

const stopPlayback = () => {
  isPlaying.value = false
  if (playbackTimer) {
    clearInterval(playbackTimer)
    playbackTimer = null
  }
}

const stepForward = () => {
  if (currentTimeValue.value < timeSteps.value.length - 1) {
    currentTimeValue.value++
    handleTimeChange(currentTimeValue.value)
  }
}

const stepBackward = () => {
  if (currentTimeValue.value > 0) {
    currentTimeValue.value--
    handleTimeChange(currentTimeValue.value)
  }
}

// Watch playback speed changes
watch(playbackSpeed, () => {
  if (isPlaying.value) {
    stopPlayback()
    startPlayback()
  }
})

onUnmounted(() => {
  stopPlayback()
})
</script>

<style lang="scss" scoped>
.time-slider-widget {
  padding: 10px;
  
  .widget-section {
    margin-bottom: 16px;
    
    .section-label {
      font-size: 13px;
      color: rgba(255, 255, 255, 0.7);
      margin-bottom: 8px;
      font-weight: 500;
    }
    
    .full-width {
      width: 100%;
    }
  }
  
  .time-range-info {
    margin-bottom: 16px;
    text-align: center;
  }
  
  .time-slider-container {
    padding: 0 10px;
    margin: 20px 0;
  }
  
  .current-time-display {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 12px;
    background: rgba(64, 158, 255, 0.1);
    border-radius: 8px;
    margin: 16px 0;
    
    .time-icon {
      color: #409EFF;
      font-size: 18px;
    }
    
    .time-value {
      font-size: 14px;
      font-weight: 500;
      color: rgba(255, 255, 255, 0.9);
    }
  }
  
  .playback-controls {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    margin: 16px 0;
    
    .speed-select {
      width: 80px;
    }
  }
  
  :deep(.el-slider__marks-text) {
    font-size: 10px;
    color: rgba(255, 255, 255, 0.6);
  }
  
  // Empty state styling
  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 20px;
    text-align: center;
    
    .empty-icon {
      color: rgba(255, 255, 255, 0.3);
      margin-bottom: 16px;
    }
    
    .empty-text {
      font-size: 14px;
      font-weight: 500;
      color: rgba(255, 255, 255, 0.85);
      margin: 0 0 8px 0;
    }
    
    .empty-hint {
      font-size: 12px;
      color: rgba(255, 255, 255, 0.5);
      margin: 0;
      line-height: 1.5;
    }
  }
}
</style>
