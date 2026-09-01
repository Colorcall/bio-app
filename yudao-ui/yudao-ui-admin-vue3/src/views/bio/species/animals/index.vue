<template>
  <div>
    <div class="page-header">
      <h2>动物名录</h2>
      <p>名录信息管理 - 动物物种名录数据管理，包括物种信息、分类体系、图片视频资源等</p>
    </div>
    <SearchPanel v-model:advanced="advanced">
      <template #default="{ advanced: adv }">
        <el-form
          ref="queryFormRef"
          :model="queryParams"
          :inline="true"
          label-width="84px"
          class="nowrap-form-labels"
        >
          <el-form-item label="动物名称" prop="chineseName">
            <el-input v-model="queryParams.chineseName" placeholder="请输入动物名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="拉丁名" prop="speciesNameLatin">
            <el-input v-model="queryParams.speciesNameLatin" placeholder="请输入拉丁名" clearable @keyup.enter="handleQuery" />
          </el-form-item>

          <template v-if="adv">
            <el-form-item label="门" prop="phylumName">
              <el-select v-model="queryParams.phylumName" placeholder="请选择门" clearable style="width: 120px">
                <el-option v-for="item in phylumOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="纲" prop="className">
              <el-select v-model="queryParams.className" placeholder="请选择纲" clearable style="width: 120px">
                <el-option v-for="item in classOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="目" prop="orderName">
              <el-select v-model="queryParams.orderName" placeholder="请选择目" clearable style="width: 120px">
                <el-option v-for="item in orderOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="科" prop="familyName">
              <el-select v-model="queryParams.familyName" placeholder="请选择科" clearable style="width: 120px">
                <el-option v-for="item in familyOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="属" prop="genusName">
              <el-select v-model="queryParams.genusName" placeholder="请选择属" clearable style="width: 120px">
                <el-option v-for="item in genusOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="创建日期" prop="createTime">
              <el-date-picker
                v-model="queryParams.createTime"
                type="daterange"
                value-format="YYYY-MM-DD HH:mm:ss"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
              />
            </el-form-item>
          </template>

          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Icon icon="ep:search" class="mr-5px" /> 查询
            </el-button>
            <el-button type="default" @click="resetQuery">
              <Icon icon="ep:refresh" class="mr-5px" /> 重置
            </el-button>
          </el-form-item>
        </el-form>
      </template>
    </SearchPanel>

    <!-- 列表 -->
    <ContentWrap>
      <ListTableToolbar
        title="动物列表"
        :total="total"
        v-model="tableSize"
        :show-column-setting="true"
        :columns="columns"
        @update:columns="onColumnsUpdate"
        @refresh="getList"
      >
        <template #actions>
          <el-button type="primary" @click="openForm('create')">
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button type="success" @click="handleImport" v-hasPermi="['bio:animals:import']">
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
          <el-button type="danger" @click="handleDelete(undefined, true)" :disabled="multiple">
            <Icon icon="ep:delete" class="mr-5px" /> 批量删除
          </el-button>
          <el-button type="success" @click="handleExport" :loading="exportLoading">
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
          <el-button type="warning" @click="handleBatchUploadImages" v-hasPermi="['bio:animals:batch-upload']">
            <Icon icon="ep:picture" class="mr-5px" /> 批量上传图片
          </el-button>
          <el-button type="warning" @click="handleBatchUploadVideos" v-hasPermi="['bio:animals:batch-upload-video']">
            <Icon icon="ep:video-camera" class="mr-5px" /> 批量上传视频
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table
        v-loading="loading"
        :data="list"
        :stripe="true"
        :border="true"
        :size="tableSize"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" align="center" width="50" />
        <el-table-column label="序号" type="index" width="80" align="center" />
        <el-table-column v-if="isColVisible('chineseName')" label="动物名称" prop="chineseName" min-width="120" />
        <el-table-column v-if="isColVisible('speciesNameLatin')" label="拉丁名" prop="speciesNameLatin" min-width="150" />
        <el-table-column v-if="isColVisible('images')" label="图片信息" align="center" width="100">
          <template #default="scope">
            <div v-if="getImageCount(scope.row) > 0" class="image-info">
              <el-image
                :src="getFirstImage(scope.row)"
                style="width: 40px; height: 40px; border-radius: 4px; cursor: pointer"
                fit="cover"
                :preview-src-list="getImageList(scope.row)"
                :preview-teleported="true"
              />
              <div class="image-count" v-if="getImageCount(scope.row) > 1">
                {{ getImageCount(scope.row) }}张
              </div>
            </div>
            <span v-else style="color: #ccc; font-size: 12px">暂无图片</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('videos')" label="视频信息" align="center" width="100">
          <template #default="scope">
            <div v-if="getVideoCount(scope.row) > 0" class="video-info">
              <Icon icon="ep:video-camera" style="font-size: 24px; color: #409EFF; cursor: pointer" @click="playVideo(scope.row)" />
              <div class="video-count" v-if="getVideoCount(scope.row) > 1">
                {{ getVideoCount(scope.row) }}个
              </div>
            </div>
            <span v-else style="color: #ccc; font-size: 12px">暂无视频</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('displayed')" label="是否显示" align="center" width="100">
          <template #default="scope">
            <el-switch
              v-model="scope.row.displayed"
              :active-value="true"
              :inactive-value="false"
              @change="(val) => handleStatusChange(scope.row.animalId, val)"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('createTime')" label="创建时间" align="center" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('recordTime')" label="记录时间" align="center" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.recordTime || scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('actions')" label="操作" align="center" width="140">
          <template #default="scope">
            <el-button link type="primary" @click="openForm('update', scope.row.animalId)">
              编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(scope.row.animalId)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- 分页 -->
      <Pagination
        :total="total"
        v-model:page="queryParams.pageNo"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </ContentWrap>

    <!-- 表单弹窗 -->
    <AnimalForm ref="formRef" @success="getList" />
    
    <!-- 导入弹窗 -->
    <AnimalImport ref="importRef" @success="getList" />
    
    <!-- 批量上传图片弹窗 -->
    <BatchUploadImages ref="batchUploadRef" @success="getList" />
    
    <!-- 批量上传视频弹窗 -->
    <BatchUploadVideos ref="batchUploadVideosRef" @success="getList" />
  </div>
</template>

<script setup lang="ts" name="Animal">
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAnimalPage, deleteAnimal, exportAnimal, updateAnimalDisplayStatus } from '@/api/bio/species/animal'
import { getClassificationsByLevel, getChildClassificationsByParent } from '@/api/bio/taxonomy/classification'
import { formatDate } from '@/utils/formatTime'
import { getAccessToken } from '@/utils/auth'
import AnimalForm from './AnimalForm.vue'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import Icon from '@/components/Icon/src/Icon.vue'
import Pagination from '@/components/Pagination/index.vue'
import AnimalImport from './AnimalImport.vue' // 导入 AnimalImport 组件
import BatchUploadImages from './BatchUploadImages.vue' // 批量上传图片组件
import BatchUploadVideos from './BatchUploadVideos.vue' // 批量上传视频组件
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

const loading = ref(true)
const list = ref<any[]>([])
const total = ref(0)
const formRef = ref()
const importRef = ref()
const batchUploadRef = ref()
const batchUploadVideosRef = ref()
const exportLoading = ref(false)
const queryFormRef = ref()
const multipleSelection = ref<any[]>([])
const multiple = ref(true)

const advanced = ref(true)

type TableSize = 'large' | 'default' | 'small'
type ColumnSetting = {
  key: string
  label: string
  visible: boolean
  disabled?: boolean
}

const tableSize = ref<TableSize>('default')
const columns = ref<ColumnSetting[]>([
  { key: 'chineseName', label: '动物名称', visible: true, disabled: true },
  { key: 'speciesNameLatin', label: '拉丁名', visible: true },
  { key: 'images', label: '图片信息', visible: true },
  { key: 'videos', label: '视频信息', visible: true },
  { key: 'displayed', label: '是否显示', visible: true },
  { key: 'createTime', label: '创建时间', visible: true },
  { key: 'recordTime', label: '记录时间', visible: true },
  { key: 'actions', label: '操作', visible: true, disabled: true }
])

const onColumnsUpdate = (v: ColumnSetting[]) => {
  columns.value = v
}

const isColVisible = (key: string) => {
  const col = columns.value.find((c) => c.key === key)
  return col ? col.visible : true
}

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  chineseName: '',
  speciesNameLatin: '',
  phylumName: '',
  className: '',
  orderName: '',
  familyName: '',
  genusName: '',
  imageFirst: true,
  createTime: []
})

// 分类筛选选项
const phylumOptions = ref([])
const classOptions = ref([])
const orderOptions = ref([])
const familyOptions = ref([])
const genusOptions = ref([])

/** 加载门分类选项 */
const loadPhylumOptions = async () => {
  try {
    const res = await getClassificationsByLevel('phylum', '动物分类')
    phylumOptions.value = res || []
  } catch (error) {
    console.error('加载门选项失败:', error)
  }
}

/** 监听门选择变化，加载对应的纲 */
watch(() => queryParams.phylumName, async (newVal) => {
  queryParams.className = ''
  queryParams.orderName = ''
  queryParams.familyName = ''
  queryParams.genusName = ''
  classOptions.value = []
  orderOptions.value = []
  familyOptions.value = []
  genusOptions.value = []
  
  if (newVal) {
    try {
      const res = await getChildClassificationsByParent('phylum', newVal, '动物分类')
      classOptions.value = res || []
    } catch (error) {
      console.error('加载纲选项失败:', error)
    }
  }
})

/** 监听纲选择变化，加载对应的目 */
watch(() => queryParams.className, async (newVal) => {
  queryParams.orderName = ''
  queryParams.familyName = ''
  queryParams.genusName = ''
  orderOptions.value = []
  familyOptions.value = []
  genusOptions.value = []
  
  if (newVal) {
    try {
      const res = await getChildClassificationsByParent('class', newVal, '动物分类')
      orderOptions.value = res || []
    } catch (error) {
      console.error('加载目选项失败:', error)
    }
  }
})

/** 监听目选择变化，加载对应的科 */
watch(() => queryParams.orderName, async (newVal) => {
  queryParams.familyName = ''
  queryParams.genusName = ''
  familyOptions.value = []
  genusOptions.value = []
  
  if (newVal) {
    try {
      const res = await getChildClassificationsByParent('order', newVal, '动物分类')
      familyOptions.value = res || []
    } catch (error) {
      console.error('加载科选项失败:', error)
    }
  }
})

/** 监听科选择变化，加载对应的属 */
watch(() => queryParams.familyName, async (newVal) => {
  queryParams.genusName = ''
  genusOptions.value = []
  
  if (newVal) {
    try {
      const res = await getChildClassificationsByParent('family', newVal, '动物分类')
      genusOptions.value = res || []
    } catch (error) {
      console.error('加载属选项失败:', error)
    }
  }
})

/** 查询动物列表 */
const getList = async () => {
  loading.value = true
  try {
    console.log('🔍 动物列表查询开始，参数:', queryParams)
    const response = await getAnimalPage(queryParams)
    console.log('📡 API响应:', response)
    
    // axios拦截器已经处理了响应，response就是data部分
    if (response && response.list !== undefined) {
      console.log('✅ 响应数据结构正常:', response)
      list.value = response.list || []
      total.value = response.total || 0
      console.log(`📊 列表数据: ${list.value.length} 条记录，总数: ${total.value}`)
    } else {
      console.error('❌ API响应格式异常:', response)
      list.value = []
      total.value = 0
    }
  } catch (error: any) {
    console.error('❌ 动物列表查询失败:', error)
    ElMessage.error('查询动物列表失败: ' + (error.message || '未知错误'))
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 多选框选中数据 */
const handleSelectionChange = (selection) => {
  multipleSelection.value = selection
  multiple.value = !selection.length
}

/** 打开表单 */
const openForm = (type: string, id?: number) => {
  formRef.value?.open(type, id)
}

/** 修改动物显示状态 */
const handleStatusChange = async (id: number, status: boolean) => {
  try {
    await updateAnimalDisplayStatus(id, status)
    ElMessage.success('修改成功')
    getList() // 刷新列表
  } catch (error) {
    ElMessage.error('修改失败')
    getList() // 重新加载原数据
  }
}

/** 删除按钮操作 */
const handleDelete = (id?: number, batch?: boolean) => {
  const animalIds = id ? [id] : multipleSelection.value.map(item => item.animalId)
  if (!animalIds.length) {
    ElMessage.warning('请至少选择一条记录')
    return
  }
  
  ElMessageBox.confirm('确认要删除选中的数据吗？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      if (id) {
        await deleteAnimal(id)
      } else {
        // 批量删除
        for (const animalId of animalIds) {
          await deleteAnimal(animalId)
        }
      }
      ElMessage.success('删除成功')
      getList()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

/** 导出按钮操作 */
const handleExport = () => {
  exportLoading.value = true
  try {
    exportAnimal(queryParams)
    ElMessage.success('导出操作执行成功')
  } finally {
    exportLoading.value = false
  }
}

/** 导入按钮操作 */
const handleImport = () => {
  importRef.value?.open()
}

/** 批量上传图片 */
const handleBatchUploadImages = () => {
  batchUploadRef.value?.open()
}

/** 批量上传视频 */
const handleBatchUploadVideos = () => {
  batchUploadVideosRef.value?.open()
}

onMounted(() => {
  getList()
  loadPhylumOptions()
})
/** 解析图片URL字符串为数组 */
const parseImageUrls = (urlString: string): string[] => {
  if (!urlString) return []
  return urlString.split(',')
    .filter(url => url.trim())
    .map(url => {
      const trimmedUrl = url.trim()
      // 如果URL是相对路径，添加基础URL
      if (trimmedUrl && !trimmedUrl.startsWith('http') && !trimmedUrl.startsWith('/')) {
        return `/admin-api/infra/file/${trimmedUrl}`
      }
      // 如果URL已经包含完整路径，直接使用
      return trimmedUrl
    })
}

/** 获取动物的所有图片列表 */
const getImageList = (animal: any): string[] => {
  const images: string[] = []
  
  // 处理每个图片字段，支持多张图片（逗号分隔）
  // 只包含表单中的6个图片字段
  images.push(...parseImageUrls(animal.appearanceImageUrl || ''))
  images.push(...parseImageUrls(animal.headImageUrl || ''))
  images.push(...parseImageUrls(animal.bodyImageUrl || ''))
  images.push(...parseImageUrls(animal.habitatImageUrl || ''))
  images.push(...parseImageUrls(animal.limpsImageUrl || ''))
  images.push(...parseImageUrls(animal.tailImageUrl || ''))
  
  return images
}

/** 获取动物的图片数量 */
const getImageCount = (animal: any): number => {
  return getImageList(animal).length
}

/** 获取动物的第一张图片 */
const getFirstImage = (animal: any): string => {
  const images = getImageList(animal)
  return images.length > 0 ? images[0] : ''
}

/** 获取动物的视频列表 */
const getVideoList = (animal: any): string[] => {
  const videos: string[] = []
  if (animal.videoUrls) {
    const videoArray = animal.videoUrls.split(',').filter(url => url.trim())
    videos.push(...videoArray)
  }
  return videos
}

/** 获取动物的视频数量 */
const getVideoCount = (animal: any): number => {
  return getVideoList(animal).length
}

/** 播放视频 */
const playVideo = (animal: any) => {
  const videos = getVideoList(animal)
  console.log('🎥 播放视频 - 动物:', animal.chineseName)
  console.log('🎥 视频列表:', videos)
  
  if (videos.length > 0) {
    const token = getAccessToken()
    const videoUrlWithToken = `${videos[0]}?access-token=${token}`
    
    // 创建Video.js播放器窗口 - 支持多视频
    const newWindow = window.open('', '_blank', 'width=950,height=800')
    if (newWindow) {
      // 生成视频列表和播放选项
      const videoListHTML = videos.map((url, index) => 
        `<li>
          <button class="video-btn" data-index="${index}" data-url="${url}">
            <span class="video-icon">🎥</span> 视频 ${index + 1}
          </button>
        </li>`
      ).join('')
      
      const firstVideoUrl = videoUrlWithToken
      
      // 使用Video.js播放器，支持多视频切换
      const htmlContent = `<!DOCTYPE html>
<html>
<head>
    <title>${animal.chineseName} - 视频播放 (${videos.length}个视频)</title>
    <meta charset="UTF-8">
    <link href="https://vjs.zencdn.net/8.8.0/video-js.css" rel="stylesheet" />
    <style>
        body { margin: 0; padding: 20px; background: #f5f5f5; font-family: Arial, sans-serif; }
        .container { background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); max-width: 900px; margin: 0 auto; }
        .video-js { width: 100%; height: 500px; margin-bottom: 20px; }
        .vjs-big-play-button { left: 50%; top: 50%; transform: translate(-50%, -50%); }
        
        .video-list { background: #f8f9fa; border-radius: 6px; padding: 15px; margin-bottom: 15px; }
        .video-list h3 { margin: 0 0 10px 0; color: #333; font-size: 16px; }
        .video-list ul { list-style: none; padding: 0; margin: 0; display: flex; flex-wrap: wrap; gap: 10px; }
        .video-btn { background: #e9ecef; border: 2px solid #dee2e6; padding: 8px 12px; border-radius: 4px; cursor: pointer; display: flex; align-items: center; gap: 5px; transition: all 0.2s; }
        .video-btn:hover { background: #dee2e6; }
        .video-btn.active { background: #007bff; color: white; border-color: #0056b3; }
        .video-icon { font-size: 14px; }
        
        .info { padding: 10px; background: #f8f9fa; border-radius: 4px; font-size: 12px; color: #666; margin-top: 10px; }
        .error-msg { color: #e74c3c; background: #fdf2f2; padding: 15px; border-radius: 4px; margin-top: 10px; }
        .download-btn { background: #3498db; color: white; padding: 6px 12px; border: none; border-radius: 4px; cursor: pointer; text-decoration: none; display: inline-block; margin: 5px 5px 0 0; font-size: 12px; }
        .download-btn:hover { background: #2980b9; }
    </style>
</head>
<body>
    <div class="container">
        <h2>${animal.chineseName} - 视频播放</h2>
        
        <div class="video-list">
            <h3>📹 视频列表 (共${videos.length}个视频):</h3>
            <ul>
                ${videoListHTML}
            </ul>
        </div>
        
        <video-js
            id="video-player"
            class="vjs-default-skin"
            controls
            preload="auto"
            data-setup="{}"
            playsinline>
            <source src="${firstVideoUrl}" type="video/mp4" />
            <p class="vjs-no-js">
                若要观看此视频，请启用 JavaScript 并考虑升级到
                <a href="https://videojs.com/html5-video-support/" target="_blank">支持HTML5视频的浏览器</a>。
            </p>
        </video-js>
        
        <div class="info">
            <strong>视频信息:</strong><br/>
            动物: ${animal.chineseName}<br/>
            当前播放: <span id="current-video">视频 1</span><br/>
            URL: <span id="current-url">${videos[0]}</span><br/>
            <div id="codec-info"></div>
        </div>
        <div id="error-container"></div>
    </div>

    <script src="https://vjs.zencdn.net/8.8.0/video.min.js"><\/script>
    <script>
        const videos = ${JSON.stringify(videos)};
        const token = "${token}";
        let currentVideoIndex = 0;
        
        const player = videojs("video-player", {
            fluid: true,
            playbackRates: [0.7, 1.0, 1.5, 2.0],
            volume: 0.6,
            errorDisplay: false
        });

        // 切换视频函数
        function switchVideo(index) {
            if (index >= 0 && index < videos.length) {
                currentVideoIndex = index;
                const newUrl = videos[index] + "?access-token=" + token;
                
                // 更新播放器源
                player.src({ type: 'video/mp4', src: newUrl });
                
                // 更新UI显示
                document.getElementById("current-video").textContent = "视频 " + (index + 1);
                document.getElementById("current-url").textContent = videos[index];
                
                // 更新按钮状态
                document.querySelectorAll(".video-btn").forEach((btn, i) => {
                    btn.classList.toggle("active", i === index);
                });
                
                console.log("切换到视频 " + (index + 1) + ":", newUrl);
            }
        }
        
        // 视频按钮点击事件
        document.querySelectorAll(".video-btn").forEach((btn, index) => {
            btn.addEventListener("click", () => switchVideo(index));
        });
        
        // 初始化第一个视频为激活状态
        switchVideo(0);

        // 检测视频编码信息
        player.ready(() => {
            const video = player.tech().el();
            video.addEventListener("loadedmetadata", function() {
                const codecInfo = document.getElementById("codec-info");
                if (video.videoTracks && video.videoTracks.length > 0) {
                    const track = video.videoTracks[0];
                    codecInfo.innerHTML = "编码: " + (track.label || "未知") + " | 分辨率: " + video.videoWidth + "x" + video.videoHeight;
                } else {
                    codecInfo.innerHTML = "分辨率: " + video.videoWidth + "x" + video.videoHeight;
                }
            });
        });

        // 错误处理 - 针对H.265兼容性问题
        player.on("error", function() {
            const error = player.error();
            console.error("Video.js播放错误:", error);
            
            const errorContainer = document.getElementById("error-container");
            let errorMsg = "视频播放失败";
            let suggestion = "";
            
            if (error && error.code === 4) {
                errorMsg = "视频格式不支持";
                suggestion = "此视频可能使用了H.265/HEVC编码，您的浏览器可能不支持。建议使用Chrome或下载视频用其他播放器播放。";
            }
            
            const currentUrl = videos[currentVideoIndex] + "?access-token=" + token;
            const downloadButtons = videos.map((url, index) => 
                '<a href="' + url + '?access-token=' + token + '" class="download-btn" download>下载视频 ' + (index + 1) + '</a>'
            ).join('');
            
            errorContainer.innerHTML = 
                "<div class=\\"error-msg\\">" +
                "<strong>⚠️ " + errorMsg + "</strong><br/>" +
                suggestion +
                "<br/><br/>" + downloadButtons +
                "</div>";
        });

        // 窗口关闭时停止播放
        window.addEventListener("beforeunload", function() {
            if (player) {
                player.dispose();
            }
        });
    <\/script>
</body>
</html>`
      
      newWindow.document.write(htmlContent)
      newWindow.document.close()
    } else {
      // 弹窗被阻止时显示提示
      ElMessage.warning('请允许弹窗后重试，或直接下载视频文件')
      // 提供下载链接作为备选
      const link = document.createElement('a')
      link.href = videoUrlWithToken
      link.download = `${animal.chineseName}-视频.mp4`
      link.click()
    }
  } else {
    ElMessage.warning('该动物暂无视频资料')
  }
}
</script>

<style scoped>
.page-header {
  margin-bottom: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: #ffffff;
}

.page-header h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
}

.page-header p {
  margin: 0;
  font-size: 14px;
  opacity: 0.9;
}

.nowrap-form-labels :deep(.el-form-item__label) {
  white-space: nowrap;
}

.el-tag + .el-tag {
  margin-left: 8px;
}
/* 图片信息样式 */
.image-info {
  position: relative;
  display: inline-block;
}

.image-count {
  position: absolute;
  bottom: -2px;
  right: -2px;
  background: #409eff;
  color: white;
  font-size: 10px;
  padding: 1px 4px;
  border-radius: 8px;
  line-height: 1.2;
  min-width: 16px;
  text-align: center;
}

/* 视频信息样式 */
.video-info {
  position: relative;
  display: inline-block;
}

.video-count {
  position: absolute;
  bottom: -2px;
  right: -2px;
  background: #67c23a;
  color: white;
  font-size: 10px;
  padding: 1px 4px;
  border-radius: 8px;
  line-height: 1.2;
  min-width: 16px;
  text-align: center;
}
</style>
