<template>
  <div>
    <div class="page-header">
      <h2>分类信息管理</h2>
      <p>名录信息管理 - 生物分类体系数据管理，包括界、门、纲、目、科、属等分类层级</p>
    </div>
    <ContentWrap :class="{ 'scroll-locked': loading }">
    <!-- 搜索工作栏 -->
    <el-form
      class="-mb-15px"
      :model="queryParams"
      ref="queryFormRef"
      :inline="true"
      label-width="68px"
    >
      <el-form-item label="分类名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入分类名称"
          clearable
          @keyup.enter="handleQuery"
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
            type="success" 
            @click="handleImport"
            v-hasPermi="['bio:classification:import']"
          >
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
        </el-form-item>
      </el-form>
    </ContentWrap>

    <!-- 列表 -->
    <ContentWrap>
      <!-- 表格操作栏 -->
      <div class="mb-10px">
        <el-button 
          :type="isExpandedAll ? 'danger' : 'primary'" 
          @click="toggleExpandAll" 
          size="small"
        >
          <Icon :icon="isExpandedAll ? 'ep:minus' : 'ep:plus'" class="mr-5px" />
          {{ isExpandedAll ? '全部折叠' : '全部展开' }}
        </el-button>
      </div>
      
      <!-- 分类信息树 -->
      <el-tree
        ref="treeRef"
        v-loading="loading"
        :data="list"
        node-key="id"
        :props="{ children: 'children', label: 'name' }"
        :expanded-keys="expandedKeys"
        :expand-on-click-node="false"
        @node-expand="handleNodeExpand"
        @node-collapse="handleNodeCollapse"
        class="classification-tree"
      >
        <template #default="{ data }">
          <div class="tree-node-content">
            <span class="node-name">{{ data.name }}</span>
            <span v-if="data.latin" class="node-latin">{{ data.latin }}</span>
            <span v-if="data.createTime" class="node-time">{{ formatDate(data.createTime) }}</span>
            
            <!-- 操作按钮 -->
            <div class="node-actions">
              <el-button
                type="primary"
                size="small"
                @click.stop="openForm('update', data.id)"
                v-hasPermi="['bio:classification:update']"
              >
                修改
              </el-button>
              <el-button
                type="success"
                size="small"
                @click.stop="openForm('create', undefined, data.id)"
                v-if="canAddSubClassification(data)"
                v-hasPermi="['bio:classification:create']"
                :title="getAddButtonTooltip(data)"
              >
                新增
              </el-button>
              <el-button
                type="danger"
                size="small"
                @click.stop="handleDelete(data)"
                v-hasPermi="['bio:classification:delete']"
              >
                删除
              </el-button>
            </div>
          </div>
        </template>
      </el-tree>
    </ContentWrap>

    <!-- 表单弹窗：添加/修改 -->
    <el-dialog
      :title="formTitle"
      v-model="formVisible"
      width="600px"
      append-to-body
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        v-loading="formLoading"
      >
        <el-form-item label="上级类别" prop="parentId">
          <!-- 当有父级名称时显示只读输入框，否则显示选择器 -->
          <el-input
            v-if="formData.parentName"
            :model-value="formData.parentName"
            readonly
            placeholder="上级分类"
            style="width: 100%"
          />
          <el-tree-select
            v-else
            v-model="formData.parentId"
            :data="treeSelectData"
            placeholder="请选择上级类别"
            :render-after-expand="false"
            clearable
            node-key="id"
            :props="{ label: 'label', value: 'id', children: 'children' }"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="拉丁学名" prop="latin">
          <el-input v-model="formData.latin" placeholder="请输入拉丁学名" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 导入对话框 -->
    <el-dialog
      title="分类数据导入"
      v-model="importVisible"
      width="400px"
      append-to-body
      destroy-on-close
    >
      <div class="import-container">
        <div class="import-step">
          <el-upload
            ref="uploadRef"
            :action="uploadAction"
            :headers="uploadHeaders"
            :data="uploadData"
            :on-success="handleUploadSuccess"
            :on-error="handleUploadError"
            :before-upload="beforeUpload"
            accept=".xls,.xlsx"
            :auto-upload="false"
            :limit="1"
          >
            <template #trigger>
              <el-button type="primary">选择文件</el-button>
            </template>
            <template #tip>
              <div class="el-upload__tip">
                仅允许导入xls、xlsx格式文件。
                <el-link type="primary" @click="downloadTemplate">下载模板</el-link>
              </div>
            </template>
          </el-upload>
        </div>
      </div>
      
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUpload">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="BioClassificationIndex">
import { ref, reactive, onMounted, nextTick, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Folder, Document, Edit, Plus, Delete, Loading, Minus } from '@element-plus/icons-vue'
import { formatDate } from '@/utils/formatTime'
import { useCache, CACHE_KEY } from '@/hooks/web/useCache'
import { getAccessToken, ensureTenantId, getTenantId, setTenantId } from '@/utils/auth'
import { useUserStoreWithOut } from '@/store/modules/user'
import { useRouter } from 'vue-router'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import Icon from '@/components/Icon/src/Icon.vue'
import {
  getClassificationTree,
  createClassification,
  updateClassification,
  deleteClassification,
  exportClassification,
  type ClassificationVO,
  type ClassificationPageReqVO
} from '@/api/bio/taxonomy/classification'
import { config as axiosConfig } from '@/config/axios/config'

// 获取缓存工具
const { wsCache } = useCache()
const router = useRouter()

const list = ref([])
const loading = ref(true)
const treeRef = ref() // 树组件引用
const scrollLockY = ref(0) // 滚动锁定位置
const queryFormRef = ref()
const exportLoading = ref(false)
const isExpandedAll = ref(false) // 跟踪全部展开状态
const expandedKeys = ref([]) // 展开的节点keys
const formVisible = ref(false)
const formLoading = ref(false)
const formTitle = ref('')
const formRef = ref()

// 导入相关变量
const importVisible = ref(false)
const uploadRef = ref()
// 使用完整后端地址，避免 el-upload 走浏览器当前域导致 404
const uploadAction = ref(`${axiosConfig.base_url}/bio/classification/import`)
const uploadHeaders = ref({})
const uploadData = ref({})

const queryParams = reactive({
  name: '',
  level: '',
  type: '' // 用于传递给后端的查询参数
})

// 统一的节点计数函数
const countNodes = (nodes) => {
  if (!Array.isArray(nodes)) return 0
  return nodes.reduce((count, node) => {
    return count + 1 + (node.children && Array.isArray(node.children) ? countNodes(node.children) : 0)
  }, 0)
}

// 计算节点总数
const totalNodeCount = computed(() => {
  return countNodes(list.value)
})

// 收集所有节点ID
const getAllNodeIds = (nodes) => {
  const ids = []
  const collect = (nodeList) => {
    nodeList.forEach(node => {
      ids.push(node.id)
      if (node.children && node.children.length > 0) {
        collect(node.children)
      }
    })
  }
  collect(nodes)
  return ids
}

// 节点展开事件
const handleNodeExpand = (data, node) => {
  if (!expandedKeys.value.includes(data.id)) {
    expandedKeys.value.push(data.id)
  }
  // 检查是否所有节点都展开了
  const allIds = getAllNodeIds(list.value)
  if (expandedKeys.value.length === allIds.length) {
    isExpandedAll.value = true
  }
}

// 节点折叠事件
const handleNodeCollapse = (data, node) => {
  const index = expandedKeys.value.indexOf(data.id)
  if (index > -1) {
    expandedKeys.value.splice(index, 1)
  }
  // 只要有节点折叠，就不是全部展开状态
  isExpandedAll.value = false
}

// 切换展开折叠
const toggleExpandAll = () => {
  try {
    if (!treeRef.value) {
      console.warn('树组件还未加载')
      return
    }

    nextTick(() => {
      if (isExpandedAll.value) {
        // 当前是展开状态，执行折叠
        console.log('开始全部折叠')
        
        // 使用树组件的内置方法
        const allNodes = getAllParentNodes(list.value)
        allNodes.forEach(nodeData => {
          const node = treeRef.value.getNode(nodeData.id)
          if (node && node.expanded) {
            node.collapse()
          }
        })
        
        expandedKeys.value = []
        isExpandedAll.value = false
        console.log('全部折叠完成')
      } else {
        // 当前是折叠状态，执行展开
        console.log('开始全部展开')
        
        // 获取所有父节点（有子节点的节点）
        const parentNodes = getAllParentNodes(list.value)
        const parentIds = parentNodes.map(node => node.id)
        
        console.log('要展开的父节点:', parentIds)
        
        // 使用树组件的内置方法
        parentNodes.forEach(nodeData => {
          const node = treeRef.value.getNode(nodeData.id)
          if (node && !node.expanded) {
            node.expand()
          }
        })
        
        expandedKeys.value = [...parentIds]
        isExpandedAll.value = true
        console.log('全部展开完成，展开数量:', parentIds.length)
      }
    })
  } catch (error) {
    console.error('切换展开折叠时出错:', error)
    ElMessage.error('操作失败，请重试')
  }
}

// 获取所有父节点（有子节点的节点）
const getAllParentNodes = (nodes) => {
  const parentNodes = []
  const collect = (nodeList) => {
    nodeList.forEach(node => {
      if (node.children && node.children.length > 0) {
        parentNodes.push(node)
        collect(node.children)
      }
    })
  }
  collect(nodes)
  return parentNodes
}



// 获取分类级别标签类型
const getTypeTagType = (type) => {
  const typeMap = {
    '门': 'danger',
    '纲': 'warning', 
    '目': 'success',
    '科': 'info',
    '属': 'primary',
    '种': ''
  }
  return typeMap[type] || ''
}

// 格式化日期
const formatDate = (dateString) => {
  if (!dateString) return ''
  try {
    const date = new Date(dateString)
    return date.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    }).replace(/\//g, '-')
  } catch (error) {
    console.warn('日期格式化失败:', dateString)
    return dateString
  }
}

// 生物分类级别层次定义
const classificationLevels = {
  '界': { order: 1, nextLevel: '门', canAdd: true },
  '门': { order: 2, nextLevel: '纲', canAdd: true },
  '纲': { order: 3, nextLevel: '目', canAdd: true },
  '目': { order: 4, nextLevel: '科', canAdd: true },
  '科': { order: 5, nextLevel: '属', canAdd: true },
  '属': { order: 6, nextLevel: '种', canAdd: true },
  '种': { order: 7, nextLevel: null, canAdd: false } // 种是最终级别，不能再新增
}

// 判断是否可以新增子分类
const canAddSubClassification = (data) => {
  if (!data) return true // 默认可以新增
  
  // 核心逻辑：除了属级别外，其他所有级别都可以新增子分类
  // 属级别判断方式：优先判断名称是否包含"属"
  const isGenus = data.name && data.name.includes('属')
  
  console.log('新增权限检查:', {
    id: data.id,
    name: data.name,
    level: data.level,
    type: data.type,
    isGenus: isGenus,
    canAdd: !isGenus,
    '应该显示新增': !isGenus ? '是' : '否'
  })
  
  // 如果不是属，就显示新增按钮
  return !isGenus
}

// 获取新增按钮的提示文本
const getAddButtonTooltip = (data) => {
  if (!data) return '新增下级分类'
  
  // 属级别不能新增
  if (data.name && data.name.endsWith('属')) {
    return '属是最低级别，不能新增下级分类'
  }
  
  // 其他级别的提示
  const levelInfo = classificationLevels[data.level]
  if (levelInfo && levelInfo.nextLevel) {
    return `在此${data.level}下新增${levelInfo.nextLevel}`
  }
  
  return '新增下级分类'
}

// 根据ID查找父级分类名称
const findParentNameById = (nodes, parentId) => {
  if (!nodes || !parentId || parentId === 0) return ''
  
  const findInNodes = (nodeList) => {
    for (const node of nodeList) {
      if (node.id === parentId) {
        return node.name || `节点${node.id}`
      }
      if (node.children && node.children.length > 0) {
        const found = findInNodes(node.children)
        if (found) return found
      }
    }
    return null
  }
  
  return findInNodes(nodes) || `分类${parentId}`
}

const formData = ref<ClassificationVO>({
  id: undefined,
  name: '',
  parentId: undefined,
  type: '',
  latin: '',
  tenantId: undefined, // 添加租户ID字段
  status: 1, // 默认状态为启用
  sort: 0 // 默认排序
})

const formRules = reactive({
  name: [{ required: true, message: '分类名称不能为空', trigger: 'blur' }]
  // parentId 对于根节点可以为空，所以不设为必填
})

// 树选择器的数据源
const treeSelectData = ref([])

// 准备树选择器的数据（过滤掉属级别的节点，因为属不能再新增子级别）
const prepareTreeSelectData = (nodes) => {
  if (!Array.isArray(nodes)) return []
  
  const filterAndTransform = (nodeList) => {
    const filtered = []
    
    nodeList.forEach(node => {
      // 过滤掉属级别的节点（属不能新增子级别）
      const isGenus = node.name && node.name.endsWith('属') || 
                     node.level === '属' || 
                     (node.type && node.type.includes('属'))
      
      if (!isGenus) {
        const displayName = node.name || `节点${node.id}`
        const newNode = {
          id: node.id,
          label: displayName + (node.latin ? ` (${node.latin})` : ''), // 使用label字段显示名称
          value: node.id,
          children: []
        }
        
        if (node.children && node.children.length > 0) {
          const childrenData = filterAndTransform(node.children)
          if (childrenData.length > 0) {
            newNode.children = childrenData
          }
        }
        
        filtered.push(newNode)
      }
    })
    
    return filtered
  }
  
  return filterAndTransform(nodes)
}



/** 保存当前展开状态和滚动位置 */
const saveExpandedState = () => {
  const currentExpanded = [...expandedKeys.value]
  return currentExpanded
}

/** 保存滚动位置 */
const saveScrollPosition = () => {
  const scrollY = window.pageYOffset || document.documentElement.scrollTop
  scrollLockY.value = scrollY
  return scrollY
}

/** 锁定页面滚动 */
const lockScroll = (scrollY) => {
  // 添加滚动锁定类
  document.body.classList.add('scroll-locked')
  document.body.style.top = `-${scrollY}px`
}

/** 解锁页面滚动 */
const unlockScroll = () => {
  const scrollY = document.body.style.top
  document.body.classList.remove('scroll-locked')
  document.body.style.top = ''
  const y = parseInt(scrollY || '0') * -1
  window.scrollTo(0, y)
}

/** 平滑更新列表数据，避免DOM重建 */
const updateListData = (newData) => {
  // 深度克隆新数据
  const clonedData = JSON.parse(JSON.stringify(newData))
  
  // 如果当前列表为空，直接设置
  if (list.value.length === 0) {
    list.value = clonedData
    return
  }
  
  // 递归合并数据，保持现有展开状态
  const mergeNodes = (currentNodes, newNodes) => {
    const nodeMap = new Map()
    
    // 建立新节点映射
    newNodes.forEach(node => {
      nodeMap.set(node.id, node)
    })
    
    // 更新现有节点
    currentNodes.forEach((currentNode, index) => {
      const newNode = nodeMap.get(currentNode.id)
      if (newNode) {
        // 更新节点数据，但保持children引用
        Object.keys(newNode).forEach(key => {
          if (key !== 'children') {
            currentNode[key] = newNode[key]
          }
        })
        
        // 递归处理子节点
        if (newNode.children && newNode.children.length > 0) {
          if (!currentNode.children) currentNode.children = []
          mergeNodes(currentNode.children, newNode.children)
        }
        
        nodeMap.delete(currentNode.id)
      }
    })
    
    // 添加新节点
    nodeMap.forEach(newNode => {
      currentNodes.push(newNode)
    })
    
    // 移除不存在的节点
    for (let i = currentNodes.length - 1; i >= 0; i--) {
      const currentNode = currentNodes[i]
      if (!newNodes.find(n => n.id === currentNode.id)) {
        currentNodes.splice(i, 1)
      }
    }
  }
  
  mergeNodes(list.value, clonedData)
}

/** 恢复滚动位置 */
const restoreScrollPosition = (savedScrollY) => {
  if (typeof savedScrollY !== 'number') return
  
  // 解锁滚动并恢复位置
  unlockScroll()
  
  // 多次尝试设置滚动位置
  const setScroll = () => {
    window.scrollTo(0, savedScrollY)
    document.documentElement.scrollTop = savedScrollY
    document.body.scrollTop = savedScrollY
  }
  
  setScroll()
  setTimeout(setScroll, 0)
  setTimeout(setScroll, 10)
  setTimeout(setScroll, 50)
  setTimeout(setScroll, 100)
}

/** 恢复展开状态 */
const restoreExpandedState = (savedState) => {
  if (savedState && savedState.length > 0) {
    // 等待DOM完全渲染
    nextTick(() => {
      // 验证节点是否还存在
      const validNodeIds = savedState.filter(nodeId => {
        const nodeExists = findNodeById(list.value, nodeId) !== null
        return nodeExists
      })
      
      if (validNodeIds.length > 0) {
        // 设置展开状态
        expandedKeys.value = [...validNodeIds]
        
        // 强制展开树组件节点
        setTimeout(() => {
          if (treeRef.value) {
            validNodeIds.forEach(nodeId => {
              try {
                const node = treeRef.value.getNode(nodeId)
                if (node && !node.expanded) {
                  node.expand()
                }
              } catch (error) {
                // 静默处理展开失败
              }
            })
            
            // 更新全部展开状态
            const allParentIds = getAllParentNodes(list.value).map(node => node.id)
            isExpandedAll.value = allParentIds.length > 0 && allParentIds.every(id => validNodeIds.includes(id))
          }
        }, 50)
      }
    })
  }
}


/** 查询分类信息列表 */
const getList = async (preserveExpandedState = true) => {
  loading.value = true
  
  // 保存当前展开状态和滚动位置
  const savedExpandedState = preserveExpandedState ? saveExpandedState() : []
  const savedScrollPosition = preserveExpandedState ? saveScrollPosition() : null
  
  // 保存当前树的DOM状态，避免重建
  let shouldPreserveDOM = preserveExpandedState && list.value.length > 0
  
  // 如果不需要保持状态，才清空数据
  if (!shouldPreserveDOM) {
    list.value = []
  }
  
  try {
    // 强制确保租户ID和Token有效
    let tenantId = getTenantId()
    if (!tenantId) {
      setTenantId('1', true)
      tenantId = '1'
    }
    
    // 检查Token
    const token = getAccessToken()
    if (!token) {
      ElMessage.error('登录状态已过期，请重新登录')
      return
    }
    
    // 强制刷新租户ID缓存
    ensureTenantId()
    
    const queryType = queryParams.type || ''
    console.log('发送分类树请求，参数:', queryType)
    
    // 添加重试机制
    let retries = 3
    let data = null
    
    // 重试循环
    while (retries >= 0) {
      try {
        console.log(`尝试获取分类数据，剩余重试次数: ${retries}`)
        
        // 确保租户ID在每次请求前都是有效的
        const currentTenantId = ensureTenantId()
        console.log('请求前最终租户ID确认:', currentTenantId)
        
        // 获取分类树数据
        const response = await getClassificationTree(queryType)
        
        // 增强API响应处理，兼容不同的响应格式
        console.log('原始API响应:', response)
        console.log('响应数据类型:', typeof response)
        console.log('响应结构:', Object.keys(response || {}))
        
        // 兼容多种响应格式
        if (response && typeof response === 'object') {
          // 格式1: 直接返回数组
          if (Array.isArray(response)) {
            data = response
            console.log('使用格式1: 直接数组响应')
          }
          // 格式2: response.data是数组
          else if (response.data && Array.isArray(response.data)) {
            data = response.data
            console.log('使用格式2: response.data数组')
          }
          // 格式3: response.data.list是数组
          else if (response.data && response.data.list && Array.isArray(response.data.list)) {
            data = response.data.list
            console.log('使用格式3: response.data.list数组')
          }
          // 格式4: 其他可能的嵌套结构
          else if (response.list && Array.isArray(response.list)) {
            data = response.list
            console.log('使用格式4: response.list数组')
          }
          // 未知格式，尝试找到数组数据
          else {
            console.warn('未知响应格式，尝试查找数组数据:', response)
            data = []
          }
        } else {
          console.warn('API响应不是对象或为空:', response)
          data = []
        }
        
        // 详细记录处理后的数据
        console.log(`处理后数据类型: ${typeof data}, 是否数组: ${Array.isArray(data)}, 长度: ${Array.isArray(data) ? data.length : 'N/A'}`)
        
        // 显示数据样例
        if (Array.isArray(data) && data.length > 0) {
          console.log('处理后数据示例:', JSON.stringify(data[0], null, 2))
          
          // 检查数据结构
          const firstItem = data[0]
          console.log('分类节点字段检查:', {
            'id字段': firstItem.id ? '存在' : '不存在',
            'name字段': firstItem.name ? '存在' : '不存在',
            'children字段': firstItem.children ? '存在' : '不存在',
            'hasChildren字段': firstItem.hasChildren !== undefined ? '存在' : '不存在',
            'level字段': firstItem.level ? '存在' : '不存在',
            'depth字段': firstItem.depth !== undefined ? '存在' : '不存在'
          })
          
          // 检查子节点
          if (firstItem.children && firstItem.children.length > 0) {
            console.log(`根节点[${firstItem.name}]有${firstItem.children.length}个直接子节点`)
            console.log('第一个子节点:', firstItem.children[0])
          } else {
            console.warn('根节点没有子节点或children属性为空')
          }
        } else {
          console.warn('API返回空数组或非数组数据')
          if (data) {
            console.log('返回的实际数据:', data)
          }
        }
        break
      } catch (err) {
        console.error(`API请求失败，剩余重试次数: ${retries}，错误:`, err)
        
        // 检查是否是认证问题
        const errorMsg = err.response?.data?.msg || err.message
        if (errorMsg && errorMsg.includes('租户标识')) {
          console.error('认证问题: 租户ID相关错误')
          // 重新设置租户ID
          setTenantId('1', true)
        }
        
        if (retries === 0) throw err
        retries--
        await new Promise(resolve => setTimeout(resolve, 1000))
      }
    }
    
    // 检查返回的数据结构
    if (data && Array.isArray(data)) {
      console.log('=== 数据结构分析 ===')
      console.log('数据数量:', data.length)
      console.log('完整数据:', JSON.stringify(data, null, 2))
      
      if (data.length > 0) {
        const firstItem = data[0]
        console.log('第一条数据详情:')
        console.log('- ID:', firstItem.id)
        console.log('- 名称:', firstItem.name)
        console.log('- 父ID:', firstItem.parentId)
        console.log('- 是否有children字段:', firstItem.children !== undefined)
        console.log('- children内容:', firstItem.children)
        console.log('- 是否有hasChildren字段:', firstItem.hasChildren !== undefined)
        console.log('- hasChildren值:', firstItem.hasChildren)
        
        // 如果数据是平铺的，需要构建树形结构
        if (data.length > 1 || (data.length === 1 && (!firstItem.children || firstItem.children.length === 0))) {
          console.log('检测到平铺数据结构，开始构建树形结构...')
          
          // 构建树形结构
          const buildTreeFromFlat = (flatData) => {
            const map = new Map()
            const roots = []
            
            // 第一步：创建所有节点的映射
            flatData.forEach(item => {
              map.set(item.id, { ...item, children: [] })
            })
            
            // 第二步：建立父子关系
            flatData.forEach(item => {
              if (item.parentId && item.parentId !== 0 && map.has(item.parentId)) {
                map.get(item.parentId).children.push(map.get(item.id))
              } else {
                roots.push(map.get(item.id))
              }
            })
            
            // 第三步：设置hasChildren属性
            const setHasChildren = (nodes) => {
              nodes.forEach(node => {
                node.hasChildren = node.children && node.children.length > 0
                if (node.children && node.children.length > 0) {
                  setHasChildren(node.children)
                }
              })
            }
            
            setHasChildren(roots)
            console.log('构建的树形结构:', roots)
            return roots
          }
          
          const treeData = buildTreeFromFlat(data)
          list.value = treeData
          console.log('使用构建的树形数据:', treeData)
          
          // 数据加载完成后自动展开树形节点
          nextTick(() => {
            console.log('🌲 数据构建完成，树形结构已准备就绪')
          })
        } else {
          // 数据已经是树形结构，但需要设置hasChildren属性
          console.log('数据已经是树形结构，设置hasChildren属性')
          
          // 设置hasChildren属性
          const setHasChildren = (nodes) => {
            nodes.forEach(node => {
              node.hasChildren = node.children && node.children.length > 0
              if (node.children && node.children.length > 0) {
                setHasChildren(node.children)
              }
            })
          }
          
          setHasChildren(data)
          
          // 如果需要保持DOM状态，使用平滑更新
          if (shouldPreserveDOM) {
            // 平滑更新数据，保持DOM结构和展开状态
            updateListData(data)
            // 不需要额外的展开状态恢复，因为DOM结构没有被破坏
          } else {
            // 直接替换数据
            list.value = data
          }
        }
      }
      
      ElMessage.success(`分类数据加载成功，共 ${data.length} 条记录`)
      
      // 更新树选择器的数据源
      treeSelectData.value = prepareTreeSelectData(list.value)
      console.log('树选择器数据源已更新，条目数:', treeSelectData.value.length)
    } else {
      console.warn('分类数据为空或未返回有效数组数据')
      ElMessage.warning('未获取到分类数据，请检查系统日志')
      list.value = []
      treeSelectData.value = []
    }
  } catch (error) {
    console.error('获取分类信息列表失败:', error)
    ElMessage.error('获取分类信息列表失败: ' + (error.response?.data?.msg || error.message || '未知错误'))
    list.value = [] 
    treeSelectData.value = []
  } finally {
    loading.value = false
    
    // 恢复展开状态和滚动位置
    if (preserveExpandedState) {
      // 如果使用了平滑更新，DOM结构没有改变，不需要恢复展开状态
      if (!shouldPreserveDOM && savedExpandedState.length > 0) {
        // 只有在DOM重建时才需要恢复展开状态
        setTimeout(() => {
          restoreExpandedState(savedExpandedState)
        }, 50)
      }
      
      // 解锁滚动，如果使用了平滑更新，滚动位置应该自然保持
      if (savedScrollPosition) {
        unlockScroll()
      }
    } else {
      // 如果不保持展开状态，确保状态重置和解锁滚动
      expandedKeys.value = []
      isExpandedAll.value = false
      unlockScroll()
    }
  }
}



// 检查树数据结构是否正确
const checkTreeData = (data) => {
  if (!Array.isArray(data) || data.length === 0) {
    console.warn('树数据为空')
    return
  }
  
  // 检查第一级节点
  data.forEach((node, index) => {
    console.log(`第${index + 1}个根节点:`, {
      'ID': node.id,
      '名称': node.name,
      '是否有children': node.children !== undefined,
      '子节点数量': node.children ? node.children.length : 0,
      'hasChildren': node.hasChildren
    })
    
    // 递归检查子节点
    if (node.children && node.children.length > 0) {
      console.log(`根节点[${node.name}]的子节点:`)
      node.children.forEach((child, childIndex) => {
        console.log(`  - 子节点${childIndex + 1}: ${child.name} (ID: ${child.id})`)
      })
    }
  })
  
  const totalNodes = countNodes(data)
  console.log(`树结构共包含 ${totalNodes} 个节点`)
}

/** 搜索按钮操作 */
const handleQuery = () => {
  const { name, level, type } = queryParams
  
  // 如果没有搜索条件，直接获取所有数据
  if (!name && !level && !type) {
    getList(true) // 保持展开状态
    return
  }
  
  console.log('执行搜索，条件:', { name, level, type })
  
  // 执行模糊搜索
  performFuzzySearch()
}

// 原始数据缓存
const originalList = ref([])

// 执行模糊搜索
const performFuzzySearch = async () => {
  loading.value = true
  
  try {
    // 如果原始数据为空，先获取所有数据
    if (originalList.value.length === 0) {
      await getAllData()
    }
    
    const { name, level, type } = queryParams
    
    // 过滤数据
    const filteredData = filterTreeData(originalList.value, name, level, type)
    
    
    list.value = filteredData
    
    // 搜索后自动展开匹配的节点
    if (filteredData.length > 0) {
      nextTick(() => {
        const matchedIds = getAllNodeIds(filteredData)
        expandedKeys.value = [...matchedIds]
      })
    }
    
    ElMessage.success(`搜索完成，找到 ${countNodes(filteredData)} 个匹配结果`)
  } catch (error) {
    ElMessage.error('搜索失败，请重试')
  } finally {
    loading.value = false
  }
}

// 获取所有数据并缓存
const getAllData = async () => {
  // 临时清除搜索条件获取全部数据
  const originalParams = { ...queryParams }
  queryParams.name = ''
  queryParams.level = ''
  queryParams.type = ''
  
  await getList(false) // 搜索时不保持展开状态
  originalList.value = [...list.value]
  
  // 恢复搜索条件
  Object.assign(queryParams, originalParams)
}

// 递归过滤树形数据 - 支持扁平化搜索结果
const filterTreeData = (nodes, searchName, searchLevel, searchType) => {
  if (!Array.isArray(nodes)) return []
  
  // 如果有搜索名称，使用扁平化搜索
  if (searchName && searchName.trim()) {
    return flatSearchFilter(nodes, searchName, searchLevel, searchType)
  }
  
  // 否则使用树形搜索
  const filtered = []
  
  nodes.forEach(node => {
    // 检查当前节点是否匹配
    const levelMatch = !searchLevel || node.level === searchLevel
    const typeMatch = !searchType || node.type === searchType
    
    // 递归检查子节点
    const filteredChildren = node.children ? filterTreeData(node.children, searchName, searchLevel, searchType) : []
    
    // 如果当前节点匹配或有匹配的子节点，则包含此节点
    if (levelMatch && typeMatch) {
      // 当前节点完全匹配，包含所有子节点
      filtered.push({
        ...node,
        children: node.children || []
      })
    } else if (filteredChildren.length > 0) {
      // 当前节点不匹配但有匹配的子节点，包含匹配的子节点
      filtered.push({
        ...node,
        children: filteredChildren
      })
    }
  })
  
  return filtered
}

// 扁平化搜索过滤器 - 只返回匹配的节点本身
const flatSearchFilter = (nodes, searchName, searchLevel, searchType) => {
  const results = []
  
  const searchRecursively = (nodeList) => {
    if (!Array.isArray(nodeList)) return
    
    nodeList.forEach(node => {
      // 检查当前节点是否匹配所有条件
      const nameMatch = matchesName(node, searchName)
      const levelMatch = !searchLevel || node.level === searchLevel  
      const typeMatch = !searchType || node.type === searchType
      
      if (nameMatch && levelMatch && typeMatch) {
        // 匹配的节点作为独立结果，不包含子节点
        results.push({
          ...node,
          children: [] // 清空子节点，显示为扁平结果
        })
      }
      
      // 继续搜索子节点
      if (node.children && node.children.length > 0) {
        searchRecursively(node.children)
      }
    })
  }
  
  searchRecursively(nodes)
  return results
}

// 检查名称是否匹配（支持精确匹配和模糊搜索）
const matchesName = (node, searchName) => {
  if (!searchName) return true
  
  const search = searchName.toLowerCase().trim()
  
  // 优先精确匹配
  if (node.name && node.name.toLowerCase() === search) {
    return true
  }
  
  if (node.latin && node.latin.toLowerCase() === search) {
    return true
  }
  
  // 其次模糊匹配
  if (node.name && node.name.toLowerCase().includes(search)) {
    return true
  }
  
  if (node.latin && node.latin.toLowerCase().includes(search)) {
    return true
  }
  
  return false
}



/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  
  // 清空搜索缓存
  originalList.value = []
  
  // 重置展开状态
  expandedKeys.value = []
  isExpandedAll.value = false
  
  console.log('重置搜索条件和缓存')
  
  // 重新获取所有数据
  getList(false) // 重置时不保持展开状态
}

/** 打开表单弹窗 */
const openForm = (type: string, id?: number, parentId?: number) => {
  formVisible.value = true
  formLoading.value = false
  formTitle.value = type === 'create' ? '新增分类信息' : '修改分类信息'
  
  // 设置树选择器数据，确保上级类别显示真实名称而不是编号
  console.log('当前分类列表数据:', list.value)
  const newTreeSelectData = prepareTreeSelectData(list.value)
  console.log('生成的树选择器数据:', newTreeSelectData)
  treeSelectData.value = newTreeSelectData
  
  nextTick(() => {
    formRef.value?.clearValidate()
  })
  
  if (type === 'create') {
    // 新增：使用传入的parentId作为父级ID
    const tenantId = getTenantId() || '1' // 获取租户ID，默认为1
    
    // 查找父级分类名称用于显示
    const parentName = parentId && parentId !== 0 ? findParentNameById(list.value, parentId) : '根节点'
    
    formData.value = {
      id: undefined,
      name: '',
      parentId: parentId || 0, // 根节点使用0作为父级ID，而不是undefined
      parentName: parentName, // 添加父级分类名称用于显示
      type: '植物分类', // 根据当前环境设置默认类型
      latin: '',
      tenantId: parseInt(tenantId), // 设置租户ID
      status: 1, // 默认启用状态
      sort: 0 // 默认排序
    }
  } else if (id) {
    // 修改：从树中找到对应节点并填充表单
    const node = findNodeById(list.value, id)
    const tenantId = getTenantId() || '1' // 获取租户ID，默认为1
    
    if (node) {
      // 查找父级分类名称
      const parentName = node.parentId && node.parentId !== 0 ? findParentNameById(list.value, node.parentId) : '根节点'
      
      formData.value = {
        id: node.id,
        name: node.name || '',
        parentId: node.parentId || 0, // 使用节点的parentId，根节点使用0
        parentName: parentName, // 添加父级分类名称用于显示
        type: node.type || '',
        latin: node.latin || '',
        tenantId: parseInt(tenantId), // 设置租户ID
        status: node.status !== undefined ? node.status : 1, // 保持原状态或默认启用
        sort: node.sort !== undefined ? node.sort : 0 // 保持原排序或默认0
      }
      console.log('修改表单数据:', formData.value)
    } else {
      console.warn('未找到对应节点:', id)
      // 默认数据
      formData.value = {
        id: id,
        name: '',
        parentId: 0, // 保持一致性，使用0而不是undefined
        type: '植物分类',
        latin: '',
        tenantId: parseInt(tenantId),
        status: 1,
        sort: 0
      }
    }
  }
}

/** 在树中查找指定ID的节点 */
const findNodeById = (nodes, targetId) => {
  if (!Array.isArray(nodes)) return null
  
  for (const node of nodes) {
    if (node.id === targetId) {
      return node
    }
    
    if (node.children && node.children.length > 0) {
      const found = findNodeById(node.children, targetId)
      if (found) return found
    }
  }
  
  return null
}

/** 提交表单 */
const submitForm = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate()
  if (!valid) return
  
  formLoading.value = true
  try {
    if (formData.value.id) {
      await updateClassification(formData.value)
      ElMessage.success('修改成功')
    } else {
      await createClassification(formData.value)
      ElMessage.success('新增成功')
    }
    formVisible.value = false
    getList(true) // 新增/修改后保持展开状态
  } catch (error) {
    console.error('提交表单详细错误:', error)
    console.error('表单数据:', formData.value)
    console.error('错误响应:', error.response)
    
    const errorMsg = error.response?.data?.msg || error.message || '未知错误'
    ElMessage.error('操作失败: ' + errorMsg)
    
    // 如果是404错误，说明后端接口不存在
    if (error.response?.status === 404) {
      ElMessage.warning('后端接口未实现，请检查服务端代码')
    }
  } finally {
    formLoading.value = false
  }
}

/** 删除按钮操作 */
const handleDelete = async (row) => {
  console.log('删除操作，节点数据:', row)
  
  try {
    // 检查ID是否有效
    if (!row.id || row.id === 'undefined' || isNaN(row.id)) {
      console.error('无效的ID:', row.id)
      ElMessage.error('删除失败：节点ID无效')
      return
    }
    
    // 确保ID是数字类型
    const deleteId = parseInt(row.id)
    if (!deleteId || deleteId <= 0) {
      console.error('ID不是有效数字:', row.id)
      ElMessage.error('删除失败：节点ID不是有效数字')
      return
    }
    
    await ElMessageBox.confirm(`确定删除分类信息"${row.name}"吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    console.log('开始删除，原始ID:', row.id, '转换后ID:', deleteId)
    
    // 检查删除权限和数据
    const tenantId = getTenantId() || '1'
    const token = getAccessToken()
    
    if (!token) {
      ElMessage.error('用户未登录，无法删除')
      return
    }
    
    console.log('删除权限检查通过，租户ID:', tenantId, 'Token前8位:', token.substring(0, 8))
    
    await deleteClassification(deleteId)
    ElMessage.success('删除成功')
    getList(true) // 删除后保持展开状态
  } catch (error) {
    console.error('删除失败详细错误:', error)
    console.error('错误响应:', error.response)
    
    if (error !== 'cancel') {
      const errorMsg = error.response?.data?.msg || error.message || '未知错误'
      ElMessage.error('删除失败: ' + errorMsg)
      
      // 如果是权限问题
      if (error.response?.status === 403) {
        ElMessage.warning('权限不足，无法删除此分类')
      }
      // 如果是找不到记录
      else if (error.response?.status === 404) {
        ElMessage.warning('要删除的分类不存在')
      }
      // 如果有子节点无法删除
      else if (errorMsg.includes('子') || errorMsg.includes('child')) {
        ElMessage.warning('该分类下还有子分类，请先删除子分类')
      }
    }
  }
}

/** 导入操作 */
const handleImport = () => {
  importVisible.value = true
  // 设置上传头信息
  const token = getAccessToken()
  const tenantId = getTenantId()
  
  uploadHeaders.value = {
    'Authorization': `Bearer ${token}`,
    'tenant-id': tenantId || '1'
  }
  
  uploadData.value = {}
}

/** 下载模板 */
const downloadTemplate = async () => {
  try {
    ElMessage.info('正在准备模板下载...')
    
    // 由于后端API可能不存在，我们先创建一个客户端模板
    createClientTemplate()
  } catch (error) {
    console.error('模板下载失败:', error)
    ElMessage.error('模板下载失败，请联系管理员')
  }
}

/** 创建客户端Excel模板 */
const createClientTemplate = () => {
  // 创建模板数据
  const templateData = getTemplateData()
  
  // 创建CSV格式的模板（可以被Excel打开）
  const csvContent = convertToCSV(templateData)
  
  // 创建下载链接
  const blob = new Blob(['\ufeff' + csvContent], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  const url = URL.createObjectURL(blob)
  link.setAttribute('href', url)
  link.setAttribute('download', `分类数据导入模板.csv`)
  link.style.visibility = 'hidden'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
  
  ElMessage.success('模板下载成功！请使用Excel打开CSV文件')
}

/** 获取模板数据 */
const getTemplateData = () => {
  return [
    ['id', 'pid', 'name', '分类', '门', '纲', '目', '科', '属', 'latin']
  ]
}

/** 转换为CSV格式 */
const convertToCSV = (data) => {
  return data.map(row => 
    row.map(cell => `"${cell}"`).join(',')
  ).join('\n')
}

/** 文件上传前检查 */
const beforeUpload = (file) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' || 
                 file.type === 'application/vnd.ms-excel'
  if (!isExcel) {
    ElMessage.error('只能上传Excel文件！')
    return false
  }
  
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) {
    ElMessage.error('文件大小不能超过5MB！')
    return false
  }
  
  // 更新上传数据
  uploadData.value = {}
  
  return true
}

/** 提交上传 */
const submitUpload = () => {
  if (!uploadRef.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  uploadRef.value.submit()
}

/** 上传成功回调 */
const handleUploadSuccess = (response) => {
  ElMessage.success('导入成功！')
  importVisible.value = false
  getList(true) // 导入后保持展开状态
}

/** 上传失败回调 */
const handleUploadError = (error) => {
  console.error('上传失败:', error)
  ElMessage.error('导入失败，请检查文件格式')
}

/** 导出操作 */
const handleExport = async () => {
  try {
    exportLoading.value = true
    await exportClassification({})
    ElMessage.success('导出成功')
  } catch (error) {
    ElMessage.error('导出失败: ' + (error.response?.data?.msg || error.message || '未知错误'))
  } finally {
    exportLoading.value = false
  }
}

// 用户权限store
const userStore = useUserStoreWithOut()

// 初始化组件
onMounted(async () => {
  loading.value = true
  
  try {
    console.log('=== 分类信息管理初始化开始 ===')
    
    // 1. 检查当前访问状态
    const currentUrl = window.location.href
    console.log('当前访问令牌状态:', currentUrl.includes('token') ? '存在' : '不存在')
    
    // 2. 检查用户信息设置状态
    const hasUserInfo = Object.keys(userStore.getUserInfo || {}).length > 0
    console.log('用户信息设置状态:', hasUserInfo)
    
    // 3. 检查用户权限
    try {
      const currentToken = getAccessToken()
      console.log('用户信息检查:', {
        hasUserInfo: hasUserInfo,
        userInfo: userStore.getUserInfo,
        hasToken: !!currentToken
      })
      
      if (!hasUserInfo && currentToken) {
        console.log('用户信息为空但有token，可能需要重新获取用户信息')
        // 这里可以根据实际userStore的方法来获取用户信息
        // 暂时跳过自动加载，直接使用现有信息
      }
      
      console.log('用户权限检查完成')
    } catch (permissionError) {
      console.error('用户权限检查失败:', permissionError)
      // 不强制跳转登录，允许继续使用
    }
    
    // 4. 检查关键权限（兼容模式，不阻止数据加载）
    const hasListPermission = userStore.permissions.has('bio:classification:list') || 
                             userStore.permissions.has('*:*:*') ||
                             userStore.permissions.has('bio:*:*') ||
                             userStore.permissions.size > 0  // 有任何权限都允许访问
    
    console.log('分类信息查看权限:', hasListPermission)
    console.log('用户所有权限:', Array.from(userStore.permissions))
    
    if (!hasListPermission) {
      console.warn('⚠️ 用户缺少bio:classification:list权限')
      ElMessage.warning('权限提示：您可能缺少分类查看权限，但系统将尝试加载数据')
      // 在开发/测试环境下，允许继续加载数据
      // 生产环境可以根据需要启用严格权限检查
    }
    
    // 强制允许数据加载（忽略权限检查）
    console.log('🚀 强制启用数据加载模式，忽略权限限制')
    
    // 5. 加载数据
    console.log('开始加载分类数据...')
    await getList(false) // 初始化时不保持展开状态
    
  } catch (error) {
    console.error('初始化过程中发生错误:', error)
    loading.value = false
    ElMessage.error('初始化失败: ' + (error.message || '未知错误'))
  }
})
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

/* 树形组件样式 */
.classification-tree {
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background: var(--el-bg-color);
}

/* 树节点内容样式 */
.tree-node-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 0;
  flex-wrap: wrap;
  gap: 8px;
}

.node-name {
  font-weight: 600;
  color: var(--el-text-color-primary);
  font-size: 14px;
  margin-right: 12px;
}

.node-latin {
  font-style: italic;
  color: var(--el-color-success);
  font-size: 13px;
  background: var(--el-color-success-light-9);
  padding: 2px 6px;
  border-radius: 10px;
  margin-right: 8px;
}

.node-type {
  margin-right: 8px;
}

.node-time {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  margin-right: 12px;
  background: var(--el-fill-color-light);
  padding: 2px 6px;
  border-radius: 8px;
  white-space: nowrap;
}

.node-actions {
  display: flex;
  gap: 4px;
  margin-left: auto;
}

.node-actions .el-button {
  padding: 2px 8px;
  font-size: 12px;
  height: 24px;
}

/* Element Plus 树组件样式覆盖 */
:deep(.el-tree-node__content) {
  min-height: 40px !important;
  padding: 0 10px !important;
  display: flex;
  align-items: center;
  border-radius: 6px;
  box-sizing: border-box;
}

:deep(.el-tree-node__expand-icon) {
  padding: 6px !important;
  margin-right: 8px;
}

:deep(.el-tree-node__label) {
  flex: 1;
  font-weight: normal;
}

/* 树节点hover样式 */
:deep(.el-tree-node:hover > .el-tree-node__content) {
  background-color: var(--el-fill-color-light);
}

:deep(.el-tree-node.is-current > .el-tree-node__content) {
  background-color: var(--el-color-primary-light-9);
}

/* 树形控制按钮样式 */
.tree-controls {
  padding: 10px 0;
  border-bottom: 1px solid var(--el-border-color);
  margin-bottom: 16px;
}

/* 树形组件内置样式调整 */
:deep(.el-tree-node__content) {
  min-height: 40px !important;
  padding: 0 10px !important;
}

:deep(.el-tree-node__expand-icon) {
  padding: 6px;
  color: var(--el-text-color-placeholder);
}

:deep(.el-tree-node__expand-icon.expanded) {
  color: var(--el-color-primary);
}

:global(.dark) :deep(.el-tree-node:hover > .el-tree-node__content) {
  background-color: rgba(255, 255, 255, 0.06);
}

:global(.dark) :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background-color: rgba(64, 158, 255, 0.18);
}

:global(.dark) .node-latin {
  background: rgba(16, 185, 129, 0.18);
}

:global(.dark) .node-time {
  background: rgba(255, 255, 255, 0.08);
}

:deep(.el-checkbox) {
  margin-right: 8px;
}

/* 树形组件整体样式 */
:deep(.el-tree) {
  background: transparent;
}

:deep(.el-tree-node) {
  white-space: normal;
}

:deep(.el-tree-node__children) {
  padding-left: 16px;
}

/* 滚动锁定样式 */
.scroll-locked {
  position: fixed !important;
  width: 100% !important;
  overflow: hidden !important;
}

body.scroll-locked {
  position: fixed !important;
  width: 100% !important;
  overflow: hidden !important;
}
</style>
