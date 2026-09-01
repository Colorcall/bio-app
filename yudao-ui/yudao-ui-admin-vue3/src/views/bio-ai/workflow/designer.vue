<template>
  <div class="workflow-designer">
    <el-page-header @back="$router.push('/bio-ai/workflow/list')">
      <template #content>
        <span>{{ isEdit ? '编辑工作流' : '新建工作流' }}</span>
      </template>
      <template #extra>
        <el-button @click="saveWorkflow" :loading="saving">保存</el-button>
        <el-button type="primary" @click="saveAndActivate" :loading="saving">保存并激活</el-button>
      </template>
    </el-page-header>

    <div class="designer-container">
      <!-- 左侧节点工具箱 -->
      <div class="toolbox">
        <div class="toolbox-title">节点类型</div>
        <div
          v-for="node in nodeTypes"
          :key="node.type"
          class="node-item"
          draggable="true"
          @dragstart="onDragStart($event, node.type)"
        >
          <el-icon :size="20"><component :is="node.icon" /></el-icon>
          <span>{{ node.label }}</span>
        </div>
        
        <el-divider />
        
        <div class="toolbox-title">模板</div>
        <el-button size="small" @click="showTemplates = true" style="width: 100%">
          从模板创建
        </el-button>
      </div>

      <!-- 中间画布 -->
      <div class="canvas" @drop="onDrop" @dragover.prevent>
        <div class="workflow-info">
          <el-input v-model="workflow.name" placeholder="工作流名称" style="width: 300px" />
          <el-input
            v-model="workflow.description"
            placeholder="描述（可选）"
            style="width: 400px; margin-left: 12px"
          />
        </div>
        
        <div class="canvas-placeholder" v-if="workflow.nodes.length === 0">
          <el-icon :size="64" :color="'var(--el-text-color-placeholder)'"><Connection /></el-icon>
          <p>从左侧拖拽节点到此处开始设计工作流</p>
        </div>

        <!-- 简单节点列表展示（实际项目应使用VueFlow等库实现DAG） -->
        <div v-else class="nodes-list">
          <div
            v-for="(node, index) in workflow.nodes"
            :key="node.id"
            class="node-card"
            :class="{ selected: selectedNode?.id === node.id }"
            @click="selectNode(node)"
          >
            <div class="node-header">
              <span class="node-type">{{ getNodeTypeLabel(node.type) }}</span>
              <el-button link type="danger" @click.stop="removeNode(index)">
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <div class="node-name">{{ node.name }}</div>
          </div>
        </div>
      </div>

      <!-- 右侧配置面板 -->
      <div class="config-panel" v-if="selectedNode">
        <div class="panel-title">节点配置</div>
        <el-form :model="selectedNode" label-width="80px" size="small">
          <el-form-item label="名称">
            <el-input v-model="selectedNode.name" />
          </el-form-item>
          
          <template v-if="selectedNode.type === 'llm'">
            <el-form-item label="模型">
              <el-input v-model="selectedNode.model" placeholder="deepseek-chat" />
            </el-form-item>
            <el-form-item label="提示词">
              <el-input
                v-model="selectedNode.promptTemplate"
                type="textarea"
                :rows="4"
                placeholder="支持 {{变量}} 模板"
              />
            </el-form-item>
          </template>

          <template v-if="selectedNode.type === 'tool'">
            <el-form-item label="工具">
              <el-select v-model="selectedNode.toolName" style="width: 100%">
                <el-option
                  v-for="tool in tools"
                  :key="tool.name"
                  :label="tool.description"
                  :value="tool.name"
                />
              </el-select>
            </el-form-item>
          </template>

          <template v-if="selectedNode.type === 'condition'">
            <el-form-item label="条件表达式">
              <el-input v-model="selectedNode.conditionExpr" placeholder="e.g. result.count > 0" />
            </el-form-item>
          </template>

          <template v-if="selectedNode.type === 'human'">
            <el-form-item label="提示信息">
              <el-input v-model="selectedNode.humanPrompt" type="textarea" :rows="2" />
            </el-form-item>
            <el-form-item label="超时(秒)">
              <el-input-number v-model="selectedNode.timeoutSeconds" :min="60" />
            </el-form-item>
          </template>

          <template v-if="selectedNode.type === 'code'">
            <el-form-item label="Python代码">
              <el-input
                v-model="selectedNode.code"
                type="textarea"
                :rows="6"
                placeholder="def execute(context):\n    return result"
              />
            </el-form-item>
          </template>
        </el-form>
      </div>
    </div>

    <!-- 模板选择对话框 -->
    <el-dialog v-model="showTemplates" title="选择模板" width="700px">
      <el-tabs>
        <el-tab-pane label="示例工作流">
          <div class="template-list">
            <div
              v-for="ex in examples"
              :key="ex.id"
              class="template-item"
              @click="useExample(ex.id)"
            >
              <div class="template-name">{{ ex.name }}</div>
              <div class="template-desc">{{ ex.description }}</div>
              <div class="template-meta">
                <el-tag size="small">{{ ex.nodeCount }} 节点</el-tag>
                <el-tag v-if="ex.hasCondition" size="small" type="warning">条件分支</el-tag>
                <el-tag v-if="ex.hasHumanReview" size="small" type="info">人工审核</el-tag>
              </div>
            </div>
            <el-empty v-if="examples.length === 0" description="暂无示例" />
          </div>
        </el-tab-pane>
        <el-tab-pane label="模板库">
          <div class="template-list">
            <div
              v-for="tpl in templates"
              :key="tpl.id"
              class="template-item"
              @click="useTemplate(tpl.id)"
            >
              <div class="template-name">{{ tpl.name }}</div>
              <div class="template-desc">{{ tpl.description }}</div>
              <div class="template-meta">{{ tpl.nodeCount }} 个节点</div>
            </div>
            <el-empty v-if="templates.length === 0" description="暂无模板" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Connection, Close, ChatDotRound, Tools, QuestionFilled, User, Document } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { WorkflowVO, WorkflowNode, ToolDefinition, WorkflowTemplate } from '@/api/bio-ai/types'
import type { ExampleInfo } from '@/api/bio-ai/workflow'
import { WorkflowApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiWorkflowDesigner' })

const route = useRoute()
const router = useRouter()
const workflowId = route.params.id as string | undefined
const isEdit = computed(() => !!workflowId)

const saving = ref(false)
const showTemplates = ref(false)
const selectedNode = ref<WorkflowNode | null>(null)
const tools = ref<ToolDefinition[]>([])
const templates = ref<WorkflowTemplate[]>([])
const examples = ref<ExampleInfo[]>([])

const workflow = reactive<Partial<WorkflowVO>>({
  name: '',
  description: '',
  nodes: [],
  edges: []
})

const nodeTypes = [
  { type: 'start', label: '开始', icon: 'Connection' },
  { type: 'end', label: '结束', icon: 'Connection' },
  { type: 'llm', label: 'LLM调用', icon: 'ChatDotRound' },
  { type: 'tool', label: '工具调用', icon: 'Tools' },
  { type: 'condition', label: '条件分支', icon: 'QuestionFilled' },
  { type: 'human', label: '人工确认', icon: 'User' },
  { type: 'code', label: '代码执行', icon: 'Document' }
]

const getNodeTypeLabel = (type: string) => {
  return nodeTypes.find(n => n.type === type)?.label || type
}

const onDragStart = (e: DragEvent, type: string) => {
  e.dataTransfer?.setData('nodeType', type)
}

const onDrop = (e: DragEvent) => {
  const type = e.dataTransfer?.getData('nodeType')
  if (type) {
    const newNode: WorkflowNode = {
      id: `node_${Date.now()}`,
      name: getNodeTypeLabel(type),
      type: type as any,
      config: {},
      positionX: e.offsetX,
      positionY: e.offsetY
    }
    workflow.nodes?.push(newNode)
    selectNode(newNode)
  }
}

const selectNode = (node: WorkflowNode) => {
  selectedNode.value = node
}

const removeNode = (index: number) => {
  workflow.nodes?.splice(index, 1)
  selectedNode.value = null
}

const loadWorkflow = async () => {
  if (!workflowId) return
  try {
    const res = await WorkflowApi.getWorkflow(workflowId)
    if (res) {
      Object.assign(workflow, res)
    }
  } catch (error) {
    ElMessage.error('加载工作流失败')
  }
}

const loadTools = async () => {
  try {
    const res = await WorkflowApi.getToolList()
    if (Array.isArray(res)) tools.value = res
  } catch (error) {
    console.error('加载工具失败:', error)
  }
}

const loadTemplates = async () => {
  try {
    const res = await WorkflowApi.getTemplateList()
    if (Array.isArray(res)) templates.value = res
  } catch (error) {
    console.error('加载模板失败:', error)
  }
}

const loadExamples = async () => {
  try {
    const res = await WorkflowApi.getExampleList()
    if (Array.isArray(res)) {
      examples.value = res
    } else if (res && (res as any).code === 0) {
      examples.value = (res as any).data
    }
  } catch (error) {
    console.error('加载示例失败:', error)
  }
}

const useExample = async (exampleId: string) => {
  try {
    const res = await WorkflowApi.createFromExample(exampleId, workflow.name || undefined) as any
    const wf = res?.id ? res : res?.data
    if (wf?.id) {
      router.push(`/bio-ai/workflow/designer/${wf.id}`)
      ElMessage.success('从示例创建成功')
    }
    showTemplates.value = false
  } catch (error) {
    ElMessage.error('使用示例失败')
  }
}

const saveWorkflow = async () => {
  if (!workflow.name) {
    ElMessage.warning('请输入工作流名称')
    return
  }
  saving.value = true
  try {
    if (isEdit.value && workflowId) {
      await WorkflowApi.updateWorkflow(workflowId, workflow as any)
    } else {
      const res = await WorkflowApi.createWorkflow(workflow as any) as any
      const created = res?.id ? res : res?.data
      if (created?.id) {
        router.replace(`/bio-ai/workflow/designer/${created.id}`)
      }
    }
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const saveAndActivate = async () => {
  await saveWorkflow()
  if (workflowId || workflow.id) {
    try {
      await WorkflowApi.activateWorkflow(workflowId || (workflow as any).id)
      ElMessage.success('工作流已激活')
    } catch (error) {
      ElMessage.error('激活失败')
    }
  }
}

const useTemplate = async (templateId: string) => {
  try {
    const res = await WorkflowApi.useTemplate(templateId, workflow.name || undefined) as any
    const wf = res?.id ? res : res?.data
    if (wf?.id) {
      router.push(`/bio-ai/workflow/designer/${wf.id}`)
    }
    showTemplates.value = false
  } catch (error) {
    ElMessage.error('使用模板失败')
  }
}

onMounted(() => {
  loadWorkflow()
  loadTools()
  loadTemplates()
  loadExamples()
})
</script>

<style lang="scss" scoped>
.workflow-designer {
  padding: 16px;
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;

  .designer-container {
    flex: 1;
    display: flex;
    gap: 16px;
    margin-top: 16px;
    overflow: hidden;
  }

  .toolbox {
    width: 180px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 12px;
    overflow-y: auto;

    .toolbox-title {
      font-weight: 500;
      margin-bottom: 12px;
      color: var(--el-text-color-regular);
    }

    .node-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 8px 12px;
      margin-bottom: 8px;
      background: var(--el-fill-color-light);
      border-radius: 4px;
      cursor: grab;
      transition: all 0.2s;

      &:hover {
        background: var(--el-color-primary-light-9);
        color: var(--el-color-primary);
      }
    }
  }

  .canvas {
    flex: 1;
    background: var(--el-fill-color-light);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 16px;
    overflow: auto;

    .workflow-info {
      display: flex;
      margin-bottom: 16px;
    }

    .canvas-placeholder {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 300px;
      color: var(--el-text-color-placeholder);
    }

    .nodes-list {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;

      .node-card {
        width: 150px;
        padding: 12px;
        background: var(--el-bg-color);
        border: 2px solid var(--el-border-color-light);
        border-radius: 8px;
        cursor: pointer;

        &.selected {
          border-color: var(--el-color-primary);
        }

        .node-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 8px;

          .node-type {
            font-size: 12px;
            color: var(--el-text-color-secondary);
          }
        }

        .node-name {
          font-weight: 500;
        }
      }
    }
  }

  .config-panel {
    width: 280px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 16px;
    overflow-y: auto;

    .panel-title {
      font-weight: 500;
      margin-bottom: 16px;
      padding-bottom: 12px;
      border-bottom: 1px solid var(--el-border-color-light);
    }
  }

  .template-list {
    .template-item {
      padding: 12px;
      border: 1px solid var(--el-border-color-light);
      border-radius: 8px;
      margin-bottom: 12px;
      cursor: pointer;

      &:hover {
        border-color: var(--el-color-primary);
        background: var(--el-color-primary-light-9);
      }

      .template-name {
        font-weight: 500;
        margin-bottom: 4px;
      }

      .template-desc {
        font-size: 13px;
        color: var(--el-text-color-regular);
        margin-bottom: 4px;
      }

      .template-meta {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }
  }
}
</style>
