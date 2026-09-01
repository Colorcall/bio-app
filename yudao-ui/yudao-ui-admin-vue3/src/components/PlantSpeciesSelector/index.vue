<template>
  <div class="species-selector">
    <el-select
      v-model="selectedValue"
      :placeholder="placeholder"
      filterable
      remote
      reserve-keyword
      :remote-method="searchSpecies"
      :loading="loading"
      :clearable="clearable"
      :multiple="multiple"
      :allow-create="allowCreate"
      default-first-option
      @change="handleChange"
      @clear="handleClear"
      style="width: 100%"
    >
      <el-option
        v-for="species in speciesOptions"
        :key="species.id"
        :label="getSpeciesLabel(species)"
        :value="species.id"
      >
        <div class="species-option">
          <div class="species-name">{{ species.name }}</div>
          <div class="species-info">
            <span v-if="species.scientificName" class="scientific-name">{{ species.scientificName }}</span>
            <span v-if="species.family" class="family">{{ species.family }}</span>
          </div>
        </div>
      </el-option>
      <template #empty>
        <div class="empty-slot">
          <div v-if="loading">
            <Icon icon="ep:loading" class="loading-icon" />
            搜索中...
          </div>
          <div v-else-if="queryString">
            <div class="no-data">未找到相关物种</div>
            <div v-if="allowCreate" class="create-hint">
              <Icon icon="ep:plus" />
              按回车创建新物种 "{{ queryString }}"
            </div>
          </div>
          <div v-else>
            输入物种名称进行搜索
          </div>
        </div>
      </template>
    </el-select>
    
    <!-- 已选物种显示（多选模式） -->
    <div v-if="multiple && selectedSpecies.length > 0" class="selected-species">
      <div class="selected-title">
        <Icon icon="ep:check" />
        已选择 {{ selectedSpecies.length }} 个物种
      </div>
      <div class="selected-list">
        <el-tag
          v-for="species in selectedSpecies"
          :key="species.id"
          :closable="!readonly"
          @close="removeSpecies(species.id)"
          class="species-tag"
        >
          {{ getSpeciesLabel(species) }}
        </el-tag>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, computed, onMounted } from 'vue'
import { PlantSpeciesApi } from '@/api/plant/species'

interface PlantSpecies {
  id: number
  name: string
  scientificName?: string
  family?: string
  genus?: string
  isCustom?: boolean
}

interface Props {
  modelValue?: number | number[] | null
  placeholder?: string
  clearable?: boolean
  multiple?: boolean
  allowCreate?: boolean
  readonly?: boolean
  layerType?: 'tree' | 'shrub' | 'herb' // 用于筛选特定层的物种
}

interface Emits {
  (e: 'update:modelValue', value: number | number[] | null): void
  (e: 'change', value: number | number[] | null, species: PlantSpecies | PlantSpecies[] | null): void
}

const props = withDefaults(defineProps<Props>(), {
  placeholder: '请输入并选择物种名称',
  clearable: true,
  multiple: false,
  allowCreate: true,
  readonly: false
})

const emit = defineEmits<Emits>()

// 状态管理
const loading = ref(false)
const queryString = ref('')
const speciesOptions = ref<PlantSpecies[]>([])
const selectedValue = ref<any>(null)

// 计算属性
const selectedSpecies = computed(() => {
  if (!props.multiple || !Array.isArray(selectedValue.value)) {
    return []
  }
  return speciesOptions.value.filter(species => 
    (Array.isArray(selectedValue.value) && selectedValue.value?.includes(species.id))
  )
})

// 监听外部值变化
watch(
  () => props.modelValue,
  (newValue) => {
    if (newValue !== undefined) {
      selectedValue.value = newValue
      // 如果有值但选项中没有对应的物种，需要加载
      if (newValue !== null && newValue !== undefined) {
        loadSelectedSpecies(newValue)
      }
    }
  },
  { immediate: true }
)

// 搜索物种
const searchSpecies = async (query: string) => {
  if (!query) {
    speciesOptions.value = []
    return
  }
  
  queryString.value = query
  loading.value = true
  
  try {
    const params: any = {
      name: query,
      pageNo: 1,
      pageSize: 20
    }
    
    // 如果指定了层类型，添加筛选条件
    if (props.layerType) {
      params.layerType = props.layerType
    }
    
    const response = await PlantSpeciesApi.getPlantSpeciesPage(params)
    speciesOptions.value = response.data.list || []
    
    // 如果启用创建模式且没有找到完全匹配的结果，添加创建选项
    if (props.allowCreate && !speciesOptions.value.some(item => 
      item.name.toLowerCase() === query.toLowerCase()
    )) {
      speciesOptions.value.unshift({
        id: -1,
        name: query,
        isCustom: true
      })
    }
  } catch (error) {
    console.error('搜索物种失败:', error)
    speciesOptions.value = []
  } finally {
    loading.value = false
  }
}

// 加载已选择的物种详情
const loadSelectedSpecies = async (value: number | number[]) => {
  if (!value) return
  
  const ids = Array.isArray(value) ? value : [value]
  const missingIds = ids.filter(id => 
    !speciesOptions.value.some(species => species.id === id)
  )
  
  if (missingIds.length === 0) return
  
  try {
    loading.value = true
    const response = await PlantSpeciesApi.getPlantSpeciesByIds(missingIds)
    const loadedSpecies = response.data || []
    
    // 合并到选项中，避免重复
    loadedSpecies.forEach(species => {
      if (!speciesOptions.value.some(existing => existing.id === species.id)) {
        speciesOptions.value.push(species)
      }
    })
  } catch (error) {
    console.error('加载物种详情失败:', error)
  } finally {
    loading.value = false
  }
}

// 处理选择变化
const handleChange = async (value: any) => {
  selectedValue.value = value
  emit('update:modelValue', value)
  
  // 如果选择的是自定义物种（id为-1），需要创建
  if (value === -1 || (Array.isArray(value) && value.includes(-1))) {
    await handleCreateSpecies()
    return
  }
  
  // 获取选中的物种对象
  let selectedSpeciesData: PlantSpecies | PlantSpecies[] | null = null
  
  if (props.multiple && Array.isArray(value)) {
    selectedSpeciesData = speciesOptions.value.filter(species => 
      value.includes(species.id)
    )
  } else if (!props.multiple && typeof value === 'number') {
    selectedSpeciesData = speciesOptions.value.find(species => 
      species.id === value
    ) || null
  }
  
  emit('change', value, selectedSpeciesData)
}

// 处理清空
const handleClear = () => {
  selectedValue.value = props.multiple ? [] : null
  emit('update:modelValue', selectedValue.value)
  emit('change', selectedValue.value, null)
}

// 创建新物种
const handleCreateSpecies = async () => {
  if (!queryString.value || !props.allowCreate) return
  
  try {
    loading.value = true
    const newSpecies: any = {
      name: queryString.value
    }
    
    if (props.layerType) {
      newSpecies.layerType = props.layerType
    }
    
    const response = await PlantSpeciesApi.createPlantSpecies(newSpecies)
    const createdSpecies = response.data
    
    // 更新选项列表
    speciesOptions.value = speciesOptions.value.filter(item => item.id !== -1)
    speciesOptions.value.unshift(createdSpecies)
    
    // 更新选中值
    if (props.multiple) {
      const newValue = Array.isArray(selectedValue.value) 
        ? selectedValue.value.filter(id => id !== -1).concat([createdSpecies.id])
        : [createdSpecies.id]
      selectedValue.value = newValue
      emit('update:modelValue', newValue)
      emit('change', newValue, [createdSpecies])
    } else {
      selectedValue.value = createdSpecies.id
      emit('update:modelValue', createdSpecies.id)
      emit('change', createdSpecies.id, createdSpecies)
    }
    
    queryString.value = ''
  } catch (error) {
    console.error('创建物种失败:', error)
    // 移除临时的创建选项
    speciesOptions.value = speciesOptions.value.filter(item => item.id !== -1)
  } finally {
    loading.value = false
  }
}

// 移除物种（多选模式）
const removeSpecies = (speciesId: number) => {
  if (!props.multiple || !Array.isArray(selectedValue.value)) return
  
  const newValue = selectedValue.value.filter(id => id !== speciesId)
  selectedValue.value = newValue
  emit('update:modelValue', newValue)
  
  const remainingSpecies = speciesOptions.value.filter(species => 
    newValue.includes(species.id)
  )
  emit('change', newValue, remainingSpecies)
}

// 获取物种显示标签
const getSpeciesLabel = (species: PlantSpecies) => {
  if (species.isCustom) {
    return `${species.name} (新建)`
  }
  
  let label = species.name
  if (species.scientificName && species.scientificName !== species.name) {
    label += ` (${species.scientificName})`
  }
  return label
}

// 初始化
onMounted(() => {
  if (props.modelValue) {
    loadSelectedSpecies(props.modelValue)
  }
})
</script>

<style scoped>
.species-selector {
  width: 100%;
}

.species-option {
  padding: 5px 0;
}

.species-name {
  font-weight: 500;
  color: #303133;
  margin-bottom: 2px;
}

.species-info {
  display: flex;
  gap: 10px;
  font-size: 12px;
  color: #909399;
}

.scientific-name {
  font-style: italic;
}

.family {
  color: #67c23a;
}

.empty-slot {
  padding: 10px;
  text-align: center;
  color: #909399;
}

.loading-icon {
  animation: rotate 2s linear infinite;
  margin-right: 5px;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.no-data {
  color: #909399;
  margin-bottom: 5px;
}

.create-hint {
  color: #409eff;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
}

.selected-species {
  margin-top: 10px;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.selected-title {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 14px;
  font-weight: 500;
  color: #606266;
  margin-bottom: 8px;
}

.selected-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.species-tag {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .species-info {
    flex-direction: column;
    gap: 2px;
  }
  
  .selected-list {
    gap: 4px;
  }
  
  .species-tag {
    max-width: 150px;
    font-size: 12px;
  }
}
</style>
