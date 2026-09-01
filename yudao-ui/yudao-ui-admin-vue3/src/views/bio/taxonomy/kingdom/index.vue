<template>
  <div>
    <ContentWrap>
      <!-- 搜索工作区 -->
      <el-form
        ref="queryFormRef"
        :model="queryParams"
        :inline="true"
        label-width="68px"
        class="-mb-15px"
      >
        <el-form-item label="界名称" prop="kingdomName">
          <el-input
            v-model="queryParams.kingdomName"
            placeholder="请输入界名称"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="拉丁名" prop="latinName">
          <el-input
            v-model="queryParams.latinName"
            placeholder="请输入拉丁名"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="创建时间" prop="createTime">
          <el-date-picker
            v-model="queryParams.createTime"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
            class="!w-240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Icon icon="ep:search" class="mr-5px" /> 搜索
          </el-button>
          <el-button @click="resetQuery">
            <Icon icon="ep:refresh" class="mr-5px" /> 重置
          </el-button>
          <el-button
            type="primary"
            plain
            @click="openForm('create')"
            v-hasPermi="['bio:kingdom:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleExport"
            :loading="exportLoading"
            v-hasPermi="['bio:kingdom:export']"
          >
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </el-form-item>
      </el-form>
    </ContentWrap>

    <!-- 列表 -->
    <ContentWrap>
      <el-table v-loading="loading" :data="list">
        <el-table-column label="界编号" align="center" prop="id" />
        <el-table-column label="界名称" align="center" prop="kingdomName" />
        <el-table-column label="拉丁名" align="center" prop="latinName" />
        <el-table-column label="描述" align="center" prop="description" :show-overflow-tooltip="true" />
        <el-table-column
          label="创建时间"
          align="center"
          prop="createTime"
          width="180"
          :formatter="dateFormatter"
        />
        <el-table-column label="操作" align="center" width="180" fixed="right">
          <template #default="scope">
            <el-button
              link
              type="primary"
              @click="openForm('update', scope.row.id)"
              v-hasPermi="['bio:kingdom:update']"
            >
              编辑
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(scope.row.id)"
              v-hasPermi="['bio:kingdom:delete']"
            >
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
    <el-dialog
      :title="formTitle"
      v-model="formVisible"
      width="500px"
      append-to-body
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="80px"
      >
        <el-form-item label="界名称" prop="kingdomName">
          <el-input v-model="formData.kingdomName" placeholder="请输入界名称" />
        </el-form-item>
        <el-form-item label="拉丁名" prop="latinName">
          <el-input v-model="formData.latinName" placeholder="请输入拉丁名" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            placeholder="请输入描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script lang="ts" setup>
import { dateFormatter } from '@/utils/formatTime'
import * as KingdomApi from '@/api/bio/taxonomy/kingdom'
import { reactive, ref, unref } from 'vue'
import { useMessage } from '@/hooks/web/useMessage'
import download from '@/utils/download'
import type { FormInstance } from 'element-plus'

const { elMessage: message, elMessageBox: messageBox } = useMessage()
const queryFormRef = ref() // 搜索表单
const formRef = ref<FormInstance>() // 弹窗表单
const loading = ref(false) // 列表加载状态
const total = ref(0) // 总条数
const list = ref([]) // 列表数据
const formVisible = ref(false) // 弹窗是否显示
const formLoading = ref(false) // 弹窗提交状态
const formTitle = ref('') // 弹窗标题
const formType = ref('') // 表单类型 create/update
const exportLoading = ref(false) // 导出加载中
const queryParams = reactive({
  kingdomName: undefined,
  latinName: undefined,
  createTime: [],
  pageNo: 1,
  pageSize: 10
})

const formData = reactive({
  id: undefined,
  kingdomName: '',
  latinName: '',
  description: ''
})

// 表单校验规则
const formRules = reactive({
  kingdomName: [{ required: true, message: '界名称不能为空', trigger: 'blur' }],
  latinName: [{ required: true, message: '拉丁名不能为空', trigger: 'blur' }]
})

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const res = await KingdomApi.getKingdomPage(queryParams)
    list.value = res.list
    total.value = res.total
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
  queryFormRef.value.resetFields()
  handleQuery()
}

/** 打开表单 */
const openForm = async (type: string, id?: number) => {
  formType.value = type
  formTitle.value = type === 'create' ? '新增生物界' : '编辑生物界'
  formVisible.value = true
  
  // 重置表单
  formData.id = undefined
  formData.kingdomName = ''
  formData.latinName = ''
  formData.description = ''
  
  // 如果是编辑，需要查询详情
  if (type === 'update' && id) {
    try {
      const res = await KingdomApi.getKingdom(id)
      Object.assign(formData, res)
    } catch (error) {
      console.error(error)
    }
  }
}

/** 提交表单 */
const submitForm = async () => {
  // 表单校验
  if (!formRef.value) return
  await formRef.value.validate()

  formLoading.value = true
  try {
    // 提交表单
    if (formType.value === 'create') {
      await KingdomApi.createKingdom(formData)
      message.success('新增成功')
    } else {
      await KingdomApi.updateKingdom(formData)
      message.success('修改成功')
    }
    formVisible.value = false
    // 刷新列表
    await getList()
  } finally {
    formLoading.value = false
  }
}

/** 删除操作 */
const handleDelete = async (id: number) => {
  try {
    // 确认删除
    await messageBox.confirm('确认要删除该生物界吗?', '提示', {
      type: 'warning'
    })
    // 执行删除
    await KingdomApi.deleteKingdom(id)
    message.success('删除成功')
    // 刷新列表
    await getList()
  } catch (error) {
    console.error(error)
  }
}

/** 导出操作 */
const handleExport = async () => {
  try {
    exportLoading.value = true
    const res = await KingdomApi.exportKingdom(queryParams)
    download.excel(res, '生物界列表')
  } catch (error) {
    console.error(error)
  } finally {
    exportLoading.value = false
  }
}

// 初始化数据
getList()
</script>
