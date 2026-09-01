<template>
  <ContentWrap>
    <!-- Search Panel -->
    <SearchPanel>
      <el-form :model="queryParams" label-width="68px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="类型">
              <el-select v-model="queryParams.type" placeholder="请选择类型" clearable class="!w-full">
                <el-option label="轮播图" value="banner" />
                <el-option label="统计卡片" value="stat" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item>
              <el-button @click="handleQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
              <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </SearchPanel>

    <!-- Table Toolbar -->
    <ListTableToolbar
      title="轮播图列表"
      :total="list.length"
      @refresh="getList"
      v-model:size="tableSize"
      v-model:columns="tableColumns"
    >
      <template #actions>
        <el-button type="primary" @click="openForm('create')" v-hasPermi="['portal:carousel:create']">
          <Icon icon="ep:plus" class="mr-5px" /> 新增
        </el-button>
      </template>
    </ListTableToolbar>

    <!-- Table -->
    <el-table v-loading="loading" :data="list" :size="tableSize">
      <el-table-column label="ID" align="center" prop="id" width="80" v-if="tableColumns.id" />
      <el-table-column label="图片" align="center" width="120" v-if="tableColumns.image">
        <template #default="scope">
          <el-image
            v-if="scope.row.imageUrl"
            :src="scope.row.imageUrl"
            :preview-src-list="[scope.row.imageUrl]"
            style="width: 80px; height: 60px"
            fit="cover"
          />
        </template>
      </el-table-column>
      <el-table-column label="图片备注" align="center" prop="description" min-width="150" show-overflow-tooltip v-if="tableColumns.description" />
      <el-table-column label="类型" align="center" prop="type" width="100" v-if="tableColumns.type">
        <template #default="scope">
          <el-tag v-if="scope.row.type === 'banner'" type="primary">轮播图</el-tag>
          <el-tag v-else-if="scope.row.type === 'stat'" type="success">统计卡片</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100" v-if="tableColumns.status">
        <template #default="scope">
          <el-tag v-if="scope.row.status === 1" type="success">启用</el-tag>
          <el-tag v-else type="danger">禁用</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="80" v-if="tableColumns.sort" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180" :formatter="dateFormatter" v-if="tableColumns.createTime" />
      <el-table-column label="操作" align="center" width="180" fixed="right" v-if="tableColumns.actions">
        <template #default="scope">
          <el-button link type="primary" @click="openForm('update', scope.row.id)" v-hasPermi="['portal:carousel:update']">
            编辑
          </el-button>
          <el-button link type="danger" @click="handleDelete(scope.row.id)" v-hasPermi="['portal:carousel:delete']">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 表单弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="800px"
      :close-on-click-modal="false"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
      >
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="formData.type">
            <el-radio label="banner">轮播图</el-radio>
            <el-radio label="stat">统计卡片</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="图片备注" prop="description">
          <el-input v-model="formData.description" placeholder="图片备注（可选，例如：森林景观、湿地保护等）" clearable style="width: 600px" />
        </el-form-item>
        <el-form-item label="图片" prop="imageUrl">
          <el-upload
            class="avatar-uploader"
            :action="uploadUrl"
            :headers="uploadHeaders"
            :show-file-list="false"
            :on-success="handleUploadSuccess"
            :before-upload="beforeUpload"
          >
            <img v-if="formData.imageUrl" :src="formData.imageUrl" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="el-upload__tip">建议尺寸：1920x600px，支持jpg、png格式，大小不超过30MB</div>
        </el-form-item>
        <el-form-item label="跳转链接" prop="linkUrl">
          <el-input v-model="formData.linkUrl" placeholder="点击轮播图跳转的链接（可选）" clearable style="width: 600px" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="formData.sort" :min="0" :max="9999" controls-position="right" style="width: 200px" />
          <div class="el-form-item__tip">数字越大越靠前</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>
  </ContentWrap>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { dateFormatter } from '@/utils/formatTime'
import * as CarouselApi from '@/api/portal/carousel'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

defineOptions({ name: 'PortalCarousel' })

const loading = ref(true)
const list = ref([])
const queryParams = reactive({
  type: ''
})

// Table settings
const tableSize = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  id: true,
  image: true,
  description: true,
  type: true,
  status: true,
  sort: true,
  createTime: true,
  actions: true
})

// 上传配置
const uploadUrl = ref(import.meta.env.VITE_BASE_URL + '/admin-api/infra/file/upload')
const uploadHeaders = ref({
  Authorization: 'Bearer ' + getAccessToken(),
  'tenant-id': getTenantId()
})

// 对话框
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formLoading = ref(false)
const formType = ref('')
const formRef = ref()
const formData = ref<CarouselApi.CarouselVO>({
  type: 'banner',
  description: '',
  imageUrl: '',
  linkUrl: '',
  status: 1,
  sort: 0
})

const formRules = reactive({
  type: [{ required: true, message: '类型不能为空', trigger: 'change' }],
  status: [{ required: true, message: '状态不能为空', trigger: 'change' }]
})

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await CarouselApi.getCarouselList()
    let filteredData = data
    if (queryParams.type) {
      filteredData = data.filter((item: any) => item.type === queryParams.type)
    }
    list.value = filteredData
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryParams.type = ''
  getList()
}

/** 打开表单 */
const openForm = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '新增轮播图' : '编辑轮播图'
  formType.value = type
  resetForm()
  if (id) {
    formLoading.value = true
    try {
      formData.value = await CarouselApi.getCarousel(id)
    } finally {
      formLoading.value = false
    }
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    type: 'banner',
    description: '',
    imageUrl: '',
    linkUrl: '',
    status: 1,
    sort: 0
  }
  formRef.value?.resetFields()
}

/** 提交表单 */
const submitForm = async () => {
  await formRef.value?.validate()
  formLoading.value = true
  try {
    if (formType.value === 'create') {
      await CarouselApi.createCarousel(formData.value)
      ElMessage.success('新增成功')
    } else {
      await CarouselApi.updateCarousel(formData.value)
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    await getList()
  } finally {
    formLoading.value = false
  }
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    await ElMessageBox.confirm('确认删除该轮播图吗？', '系统提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await CarouselApi.deleteCarousel(id)
    ElMessage.success('删除成功')
    await getList()
  } catch {}
}

/** 图片上传成功 */
const handleUploadSuccess = (response: any) => {
  if (response.code === 0) {
    formData.value.imageUrl = response.data
    ElMessage.success('上传成功')
  } else {
    ElMessage.error('上传失败：' + response.msg)
  }
}

/** 上传前校验 */
const beforeUpload = (file: any) => {
  const isJPG = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt30M = file.size / 1024 / 1024 < 30

  if (!isJPG) {
    ElMessage.error('上传图片只能是 JPG/PNG 格式!')
    return false
  }
  if (!isLt30M) {
    ElMessage.error('上传图片大小不能超过 30MB!')
    return false
  }
  return true
}

onMounted(() => {
  getList()
})
</script>

<style scoped lang="scss">
:deep(.el-form-item__label) {
  white-space: nowrap;
}


.avatar-uploader .avatar {
  width: 300px;
  height: 180px;
  display: block;
  object-fit: cover;
}

.avatar-uploader .el-upload {
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}

.avatar-uploader .el-upload:hover {
  border-color: var(--el-color-primary);
}

.el-icon.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 300px;
  height: 180px;
  text-align: center;
  line-height: 180px;
}

.el-upload__tip {
  margin-top: 8px;
  color: #999;
  font-size: 12px;
}

.el-form-item__tip {
  margin-top: 4px;
  color: #999;
  font-size: 12px;
}
</style>
