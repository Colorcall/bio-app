<template>
  <Dialog :title="'乔木层监测记录详情'" v-model="dialogVisible" width="800px">
    <Descriptions :data="detailData" :schema="schema" />
    
    <el-divider content-position="center">乔木层监测数据</el-divider>
    
    <el-descriptions :column="2" border>
      <template v-for="(value, key) in monitorData" :key="key">
        <el-descriptions-item :label="formatFieldName(key)">
          {{ formatFieldValue(key, value) }}
        </el-descriptions-item>
      </template>
    </el-descriptions>
    
    <template v-if="plantImages && plantImages.length > 0">
      <el-divider content-position="center">植物图片</el-divider>
      
      <el-carousel :interval="4000" type="card" height="300px">
        <el-carousel-item v-for="(image, index) in plantImages" :key="index">
          <el-image 
            :src="image.url" 
            fit="contain"
            :preview-src-list="plantImages.map(img => img.url)"
            :initial-index="index"
          >
            <template #error>
              <div class="image-slot">
                <Icon icon="ep:picture" class="el-icon--document" />
                <span>加载失败</span>
              </div>
            </template>
          </el-image>
          <div class="image-caption">{{ image.caption || '植物图片' }}</div>
        </el-carousel-item>
      </el-carousel>
    </template>
    
    <template v-if="monitorImages && monitorImages.length > 0">
      <el-divider content-position="center">监测现场图片</el-divider>
      
      <el-carousel :interval="4000" type="card" height="300px">
        <el-carousel-item v-for="(image, index) in monitorImages" :key="index">
          <el-image 
            :src="image.url" 
            fit="contain"
            :preview-src-list="monitorImages.map(img => img.url)"
            :initial-index="index"
          >
            <template #error>
              <div class="image-slot">
                <Icon icon="ep:picture" class="el-icon--document" />
                <span>加载失败</span>
              </div>
            </template>
          </el-image>
          <div class="image-caption">{{ image.caption || '监测图片' }}</div>
        </el-carousel-item>
      </el-carousel>
    </template>
    
    <template v-if="hasTaxonomy">
      <el-divider content-position="center">植物分类学信息</el-divider>
      
      <el-descriptions :column="2" border>
        <el-descriptions-item label="界" v-if="hasTaxonomyField('kingdom')">
          {{ (plantTaxonomy as PlantTaxonomyVO).kingdom.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).kingdom.latinName }})
        </el-descriptions-item>
        <el-descriptions-item label="门" v-if="hasTaxonomyField('phylum')">
          {{ (plantTaxonomy as PlantTaxonomyVO).phylum.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).phylum.latinName }})
        </el-descriptions-item>
        <el-descriptions-item label="纲" v-if="hasTaxonomyField('class')">
          {{ (plantTaxonomy as PlantTaxonomyVO).class.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).class.latinName }})
        </el-descriptions-item>
        <el-descriptions-item label="目" v-if="hasTaxonomyField('order')">
          {{ (plantTaxonomy as PlantTaxonomyVO).order.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).order.latinName }})
        </el-descriptions-item>
        <el-descriptions-item label="科" v-if="hasTaxonomyField('family')">
          {{ (plantTaxonomy as PlantTaxonomyVO).family.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).family.latinName }})
        </el-descriptions-item>
        <el-descriptions-item label="属" v-if="hasTaxonomyField('genus')">
          {{ (plantTaxonomy as PlantTaxonomyVO).genus.chineseName }} ({{ (plantTaxonomy as PlantTaxonomyVO).genus.latinName }})
        </el-descriptions-item>
      </el-descriptions>
    </template>

    <template #footer>
      <el-button @click="dialogVisible = false">关 闭</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { dateFormatter } from '@/utils/formatTime'
import * as TreeMonitorApi from '@/api/plant/monitor/tree'
import * as PlantApi from '@/api/plant/bio/plant'
import { PlantTaxonomyVO, MonitorImageVO } from '@/api/plant/types'

defineOptions({ name: 'TreeMonitorDetail' })

const dialogVisible = ref(false) // 弹窗的是否展示
const loading = ref(false) // 详情加载中
const detailData = ref({}) // 详情数据
const monitorData = ref({}) // 监测数据
const plantImages = ref<{ id: number; url: string; caption?: string; createTime?: Date }[]>([]) // 植物图片
const monitorImages = ref<MonitorImageVO[]>([]) // 监测现场图片
const plantTaxonomy = ref<Partial<PlantTaxonomyVO>>({}) // 植物分类学信息

// 详情显示规则
const schema = reactive([
  {
    field: 'id',
    label: '编号'
  },
  {
    field: 'createTime',
    label: '创建时间',
    formatter: (val, row, column) => {
      return dateFormatter(row, column, val)
    }
  },
  {
    field: 'siteName',
    label: '监测点位'
  },
  {
    field: 'quadratName',
    label: '样方'
  },
  {
    field: 'plantName',
    label: '植物名称',
    render: (_, row) => {
      if (row.plantLatinName) {
        return `${row.plantName} (${row.plantLatinName})`
      }
      return row.plantName
    }
  },
  {
    field: 'monitorTime',
    label: '监测时间',
    formatter: (val, row, column) => {
      return dateFormatter(row, column, val)
    }
  },
  {
    field: 'monitorUserName',
    label: '监测人员'
  },
  {
    field: 'templateName',
    label: '监测模板'
  },
  // {
  //   field: 'taskName',
  //   label: '监测任务'
  // }, // 任务管理功能已停用
  {
    field: 'remark',
    label: '备注'
  }
])

// 格式化字段名称
const formatFieldName = (key: string): string => {
  const fieldNameMap: Record<string, string> = {
    dbh: '胸径(cm)',
    height: '树高(m)',
    crownWidth: '冠幅(m)',
    branchHeight: '枝下高(m)',
    status: '树木状态'
  }
  return fieldNameMap[key] || key
}

// 格式化字段值
const formatFieldValue = (key: string, value: any): string => {
  if (key === 'status') {
    const statusMap: Record<string, string> = {
      healthy: '健康',
      normal: '一般',
      poor: '较差',
      endangered: '濒危',
      dead: '死亡'
    }
    return statusMap[value] || value
  }
  return value
}

// 检查是否有分类学信息
const hasTaxonomy = computed(() => {
  return plantTaxonomy.value && typeof plantTaxonomy.value === 'object' && Object.keys(plantTaxonomy.value).length > 0
})

// 检查分类学特定字段是否存在
const hasTaxonomyField = (field: string): boolean => {
  return hasTaxonomy.value && 
         field in plantTaxonomy.value && 
         plantTaxonomy.value[field] && 
         typeof plantTaxonomy.value[field] === 'object' &&
         'chineseName' in plantTaxonomy.value[field] && 
         'latinName' in plantTaxonomy.value[field]
}

// 获取植物详情（包括分类信息和图片）
const getPlantDetail = async (plantId: number) => {
  try {
    // 获取植物详情
    const res = await PlantApi.getPlantDetailApi(plantId)
    if (res.data) {
      plantTaxonomy.value = res.data.taxonomy || {}
      plantImages.value = res.data.images || []
    }
  } catch (error) {
    console.error('获取植物详情失败', error)
  }
}

// 获取监测记录相关图片
const getMonitorImages = async (recordId: number) => {
  try {
    // 获取监测记录图片
    const res = await TreeMonitorApi.getMonitorImagesApi(recordId)
    monitorImages.value = res.data || []
  } catch (error) {
    console.error('获取监测记录图片失败', error)
  }
}

// 打开详情弹窗
const open = async (id: number) => {
  dialogVisible.value = true
  loading.value = true
  
  try {
    // 获取监测记录详情
    const res = await TreeMonitorApi.getTreeMonitorRecordApi(id)
    detailData.value = res.data || {}
    monitorData.value = res.data?.monitorData || {}
    
    // 获取植物详情（分类学和图片）
    if (res.data?.plantId) {
      await getPlantDetail(res.data.plantId)
    }
    
    // 获取监测记录图片
    await getMonitorImages(id)
  } catch (error) {
    console.error('获取乔木层监测记录详情失败', error)
  } finally {
    loading.value = false
  }
}

defineExpose({ open }) // 提供 open 方法
</script>

<style scoped>
.image-slot {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #909399;
}

.image-caption {
  text-align: center;
  padding: 8px 0;
  background-color: rgba(0, 0, 0, 0.5);
  color: white;
  position: absolute;
  bottom: 0;
  width: 100%;
}

.el-carousel__item {
  display: flex;
  justify-content: center;
  align-items: center;
}
</style>
