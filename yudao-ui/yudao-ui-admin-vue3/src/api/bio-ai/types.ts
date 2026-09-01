/**
 * Bio AI Service - TypeScript类型定义
 * 
 * 与后端 bio-ai-service API 对应的类型定义
 */

// ========== 通用类型 ==========

/** 通用响应格式 */
export interface CommonResult<T = any> {
  code: number
  msg: string
  data: T
}

/** 分页参数 */
export interface PageParam {
  pageNo: number
  pageSize: number
}

/** 分页结果 */
export interface PageResult<T> {
  list: T[]
  total: number
}

// ========== 模型配置类型 ==========

/** LLM服务商 */
export type LLMProvider = 'deepseek' | 'qwen' | 'openai' | 'zhipu' | 'baidu' | 'custom'

/** API Key状态 */
export type ApiKeyStatus = 'active' | 'disabled' | 'invalid'

/** API Key配置 */
export interface ApiKeyVO {
  id: string
  provider: LLMProvider
  name: string
  maskedKey: string        // 遮蔽后的key: sk-****1234
  baseUrl: string
  status: ApiKeyStatus
  availableModels: string[]
  lastVerified?: string
  createdAt: string
  updatedAt: string
}

/** 创建API Key请求 */
export interface ApiKeyCreateRequest {
  provider: LLMProvider
  apiKey: string           // 明文传输，后端加密存储
  baseUrl?: string
  name?: string
}

/** 更新API Key请求 */
export interface ApiKeyUpdateRequest {
  apiKey?: string
  baseUrl?: string
  name?: string
}

/** API Key验证结果 */
export interface ApiKeyVerifyResult {
  valid: boolean
  message: string
  availableModels?: string[]
}

/** 模型类型 */
export type ModelType = 'chat' | 'embedding'

/** 模型状态 */
export type ModelStatus = 'enabled' | 'disabled'

/** 模型配置 */
export interface ModelVO {
  id: string
  name: string              // 模型名称 e.g. deepseek-chat
  displayName: string       // 显示名称
  provider: LLMProvider
  type: ModelType
  priority: number          // 优先级(1=主模型)
  status: ModelStatus
  config: {
    temperature?: number
    maxTokens?: number
    topP?: number
  }
  createdAt: string
}

/** 模型配置请求 */
export interface ModelConfigRequest {
  temperature?: number
  maxTokens?: number
  topP?: number
  priority?: number
  status?: ModelStatus
}

// ========== 知识库类型 ==========

/** 知识库状态 */
export type KnowledgeBaseStatus = 'ready' | 'processing' | 'error'

/** 知识库信息 */
export interface KnowledgeBaseVO {
  id: string
  name: string
  description?: string
  embeddingModel: string
  documentCount: number
  vectorCount: number
  status: KnowledgeBaseStatus
  config: {
    chunkSize: number
    chunkOverlap: number
    topK: number
    scoreThreshold: number
  }
  createdAt: string
  updatedAt: string
}

/** 创建知识库请求 */
export interface KnowledgeBaseCreateRequest {
  name: string
  description?: string
  embeddingModel?: string
  chunkSize?: number
  chunkOverlap?: number
  topK?: number
  scoreThreshold?: number
}

/** 更新知识库请求 */
export interface KnowledgeBaseUpdateRequest {
  name?: string
  description?: string
  topK?: number
  scoreThreshold?: number
}

/** 文档状态 */
export type DocumentStatus = 'pending' | 'processing' | 'completed' | 'failed'

/** 文档信息 */
export interface DocumentVO {
  id: string
  knowledgeBaseId: string
  filename: string
  fileType: string
  fileSize: number
  status: DocumentStatus
  chunkCount: number
  errorMessage?: string
  createdAt: string
  processedAt?: string
}

/** 向量搜索结果 */
export interface VectorSearchResult {
  content: string
  score: number
  metadata: {
    documentId: string
    filename: string
    pageNumber?: number
    chunkIndex: number
  }
}

/** 向量搜索请求 */
export interface VectorSearchRequest {
  query: string
  topK?: number
  scoreThreshold?: number
}

// ========== 对话类型 ==========

/** 消息角色 */
export type MessageRole = 'user' | 'assistant' | 'system'

/** 会话信息 */
export interface ConversationVO {
  id: string
  title: string
  knowledgeBaseIds: string[]
  modelId: string
  messageCount: number
  createdAt: string
  updatedAt: string
}

/** 消息信息 */
export interface MessageVO {
  id: string
  conversationId: string
  role: MessageRole
  content: string
  sources?: SourceReference[]
  createdAt: string
}

/** 来源引用 */
export interface SourceReference {
  documentId: string
  filename: string
  content: string
  score: number
  pageNumber?: number
}

/** 对话请求 */
export interface ChatRequest {
  message: string
  conversationId?: string
  knowledgeBaseIds?: string[]
  modelId?: string
  stream?: boolean
  useRag?: boolean
  useWiki?: boolean
  enableContext?: boolean
  topK?: number
}

/** 对话响应 */
export interface ChatResponse {
  conversationId: string
  messageId: string
  content: string
  sources?: SourceReference[]
  model: string
  usage?: {
    promptTokens: number
    completionTokens: number
    totalTokens: number
  }
}

// ========== 数据分析类型 ==========

/** 分析类型 */
export type AnalysisType = 
  | 'species_distribution' 
  | 'biodiversity_index' 
  | 'conservation_status'
  | 'habitat_assessment'
  | 'threat_analysis'
  | 'custom'

/** 快速分析请求 */
export interface QuickAnalysisRequest {
  question: string
  analysisType?: AnalysisType
  // Phase 1: NL enhancement
  custom_context?: string
  output_style?: string
  custom_concepts?: string[]
}

/** 快速分析响应 */
export interface QuickAnalysisResponse {
  answer: string
  analysisType: AnalysisType
  data?: any
  chartConfig?: ChartConfig
}

/** 图表配置 */
export interface ChartConfig {
  type: 'line' | 'bar' | 'pie' | 'scatter' | 'radar'
  title: string
  data: any
  options?: any
}

/** 生物多样性指标 */
export interface BiodiversityMetrics {
  shannonIndex: number        // 香农指数
  simpsonIndex: number        // 辛普森指数
  margalefIndex: number       // 马格列夫丰富度指数
  pielouIndex: number         // 皮尔洛均匀度指数
  speciesCount: number        // 物种数
  individualCount: number     // 个体数
  dominantSpecies: string[]   // 优势种
}

// ========== 报告类型 ==========

/** 报告状态 */
export type ReportStatus = 'pending' | 'generating' | 'completed' | 'failed'

/** 报告格式 */
export type ReportFormat = 'html' | 'pdf' | 'markdown'

/** 报告信息 */
export interface ReportVO {
  id: string
  title: string
  analysisType: AnalysisType
  status: ReportStatus
  format: ReportFormat
  includeCharts: boolean
  includeAiInsights: boolean
  downloadUrl?: string
  createdAt: string
  completedAt?: string
}

/** 生成报告请求 */
export interface ReportGenerateRequest {
  title: string
  analysisType: AnalysisType
  format?: ReportFormat
  includeCharts?: boolean
  includeAiInsights?: boolean
  parameters?: Record<string, any>
}

/** 报告模板 */
export interface ReportTemplateVO {
  id: string
  name: string
  description: string
  analysisType: AnalysisType
  config: Record<string, any>
}

// ========== 数据源类型 ==========

/** 数据源类型 */
export type DatasourceType = 'mysql' | 'postgresql' | 'sqlite'

/** 数据源状态 */
export type DatasourceStatus = 'connected' | 'disconnected' | 'unknown'

/** 数据源信息 */
export interface DatasourceVO {
  id: string
  tenantId?: number
  tenantName?: string
  name: string
  type: DatasourceType
  host: string
  port: number
  database: string
  username: string
  description?: string
  status: DatasourceStatus
  tableCount: number
  lastConnectedAt?: string
  createdAt: string
  updatedAt: string
}

/** 创建数据源请求 */
export interface DatasourceCreateRequest {
  name: string
  type: DatasourceType
  host: string
  port: number
  database: string
  username: string
  password: string
  description?: string
  target_tenant_id?: number
}

/** 更新数据源请求 */
export interface DatasourceUpdateRequest {
  name?: string
  host?: string
  port?: number
  database?: string
  username?: string
  password?: string
  description?: string
}

/** 测试数据源连接请求 */
export interface DatasourceTestRequest {
  type: DatasourceType
  host: string
  port: number
  database: string
  username: string
  password: string
}

/** 测试数据源连接结果 */
export interface DatasourceTestResult {
  success: boolean
  message: string
  latencyMs?: number
  version?: string
}

/** 列信息 */
export interface ColumnInfo {
  name: string
  type: string
  nullable: boolean
  default?: string
  comment?: string
  isPrimaryKey: boolean
  isForeignKey: boolean
  foreignKeyRef?: string
}

/** 表结构信息 */
export interface TableSchema {
  name: string
  comment?: string
  columns: ColumnInfo[]
  primaryKeys: string[]
  foreignKeys: Record<string, string>
  rowCount?: number
  sampleData?: Record<string, any>[]
}

/** 数据库Schema */
export interface DatabaseSchema {
  datasourceId: string
  database: string
  tables: TableSchema[]
  extractedAt: string
}

// ========== 数据对话类型 ==========

/** 数据对话请求 */
export interface DataChatRequest {
  datasourceId: string
  question: string
  showSql?: boolean
  interpretResult?: boolean
}

/** 数据对话响应 */
export interface DataChatResponse {
  question: string
  sql?: string
  columns: string[]
  rows: Record<string, any>[]
  rowCount: number
  executionTimeMs: number
  interpretation?: string
  followupQuestions?: string[]
  success: boolean
  error?: string
}

/** 执行SQL请求 */
export interface SqlExecuteRequest {
  datasourceId: string
  sql: string
}

/** 执行SQL响应 */
export interface SqlExecuteResponse {
  sql: string
  columns: string[]
  rows: Record<string, any>[]
  rowCount: number
  executionTimeMs: number
  success: boolean
  error?: string
  truncated: boolean
}

// ========== BI分析类型 ==========

/** 图表类型 */
export type BIChartType = 'bar' | 'line' | 'pie' | 'scatter' | 'area' | 'table' | 'metric' | 'heatmap'

/** 意图类型 */
export type BIIntentType = 'aggregation' | 'comparison' | 'trend' | 'distribution' | 'ranking' | 'correlation' | 'detail'

/** 聚合类型 */
export type BIAggregation = 'sum' | 'avg' | 'count' | 'max' | 'min' | 'distinct'

/** 排序方向 */
export type BISortOrder = 'asc' | 'desc'

/** 可视化规格 */
export interface BIVizSpec {
  chartType: BIChartType
  title: string
  xAxis?: string
  yAxis?: string
  series?: string[]
  aggregation?: BIAggregation
  groupBy?: string[]
  sortBy?: string
  sortOrder?: BISortOrder
  colorScheme?: string
  showLegend?: boolean
  showDataLabels?: boolean
}

/** 语义分析 */
export interface BISemanticAnalysis {
  intent: BIIntentType
  entities: string[]
  timeRange?: string
  filters?: Record<string, any>
  metrics?: string[]
  dimensions?: string[]
  confidence: number
}

/** SQL计划 */
export interface BISQLPlan {
  originalQuestion: string
  generatedSql: string
  rewrittenSql?: string
  permissionApplied: boolean
  deptIds?: number[]
  explanation?: string
}

/** 数据结果 */
export interface BIDataResult {
  columns: string[]
  rows: Record<string, any>[]
  rowCount: number
  executionTimeMs: number
  truncated: boolean
}

/** BI输出元数据 */
export interface BIOutputMeta {
  generatedAt: string
  modelUsed: string
  processingTimeMs: number
  cached: boolean
}

/** BI分析请求 */
export interface BIAnalyzeRequest {
  question: string
  datasourceId: string | number
  enableViz?: boolean
  enableInsights?: boolean
  maxRows?: number
  primaryTables?: string[]
  /** 指定分析技能（如 'trend_analysis'），不填则自动选择 */
  skill?: string
  /** 技能选择模式: auto=自动, manual=手动, hybrid=混合 */
  skillMode?: 'auto' | 'manual' | 'hybrid'
}

/** BI分析响应 */
export interface BIAnalyzeResponse {
  semantic: BISemanticAnalysis
  sqlPlan: BISQLPlan
  data: BIDataResult
  viz?: BIVizSpec
  insights?: string[]
  followups?: string[]
  /** 技能生成的分析摘要 */
  reportDraft?: string
  /** 使用的分析技能名称 */
  skillName?: string
  meta: BIOutputMeta
}

/** 可用的分析技能定义 */
export interface SkillOption {
  value: string
  label: string
  description: string
  icon?: string
}

// ========== 工作流类型 ==========

/** 节点类型 */
export type NodeType = 
  | 'start'
  | 'end'
  | 'llm'
  | 'tool'
  | 'condition'
  | 'parallel'
  | 'human'
  | 'code'
  | 'merge'

/** 工作流状态 */
export type WorkflowStatus = 'draft' | 'active' | 'disabled' | 'archived'

/** 执行状态 */
export type ExecutionStatus = 
  | 'pending'
  | 'running'
  | 'waiting'
  | 'completed'
  | 'failed'
  | 'cancelled'
  | 'timeout'

/** 工作流节点 */
export interface WorkflowNode {
  id: string
  name: string
  type: NodeType
  config: Record<string, any>
  promptTemplate?: string
  model?: string
  temperature?: number
  toolName?: string
  toolParams?: Record<string, any>
  conditionExpr?: string
  code?: string
  humanPrompt?: string
  timeoutSeconds?: number
  positionX: number
  positionY: number
}

/** 工作流边 */
export interface WorkflowEdge {
  id: string
  sourceNodeId: string
  targetNodeId: string
  conditionValue?: string
  label?: string
}

/** 工作流定义 */
export interface WorkflowVO {
  id: string
  name: string
  description?: string
  nodes: WorkflowNode[]
  edges: WorkflowEdge[]
  inputSchema: Record<string, any>
  outputSchema: Record<string, any>
  status: WorkflowStatus
  version: number
  executionCount: number
  successCount: number
  createdAt: string
  updatedAt: string
}

/** 创建工作流请求 */
export interface WorkflowCreateRequest {
  name: string
  description?: string
  nodes?: WorkflowNode[]
  edges?: WorkflowEdge[]
  inputSchema?: Record<string, any>
}

/** 更新工作流请求 */
export interface WorkflowUpdateRequest {
  name?: string
  description?: string
  nodes?: WorkflowNode[]
  edges?: WorkflowEdge[]
  inputSchema?: Record<string, any>
  status?: WorkflowStatus
}

/** 执行工作流请求 */
export interface WorkflowExecuteRequest {
  inputData?: Record<string, any>
  asyncMode?: boolean
}

/** 节点执行记录 */
export interface NodeExecution {
  nodeId: string
  nodeName: string
  nodeType: NodeType
  status: ExecutionStatus
  inputData: Record<string, any>
  outputData: Record<string, any>
  error?: string
  startedAt?: string
  completedAt?: string
  durationMs?: number
}

/** 工作流执行记录 */
export interface WorkflowExecutionVO {
  id: string
  workflowId: string
  workflowName: string
  status: ExecutionStatus
  currentNodeId?: string
  inputData: Record<string, any>
  outputData: Record<string, any>
  context: Record<string, any>
  nodeExecutions: NodeExecution[]
  error?: string
  startedAt?: string
  completedAt?: string
  durationMs?: number
}

/** 工作流执行摘要 */
export interface WorkflowExecutionSummary {
  id: string
  workflowId: string
  workflowName: string
  status: ExecutionStatus
  startedAt?: string
  completedAt?: string
  durationMs?: number
  nodeCount: number
  error?: string
}

/** 人工确认请求 */
export interface HumanConfirmRequest {
  executionId: string
  nodeId: string
  action: 'approve' | 'reject'
  comment?: string
  data?: Record<string, any>
}

/** 工具参数定义 */
export interface ToolParameter {
  name: string
  type: string
  description: string
  required: boolean
  default?: any
}

/** 工具定义 */
export interface ToolDefinition {
  name: string
  description: string
  category: string
  parameters: ToolParameter[]
}

/** 工作流模板 */
export interface WorkflowTemplate {
  id: string
  name: string
  description: string
  nodeCount: number
  category: string
}

// ========== 分析结果存储类型 ==========

/** 已保存的BI分析结果 (对应 bio_ai_analysis_result 表) */
export interface SavedAnalysisResult {
  id: string
  tenant_id: number
  user_id: number | null
  datasource_id: string | null
  question: string
  title: string | null
  sql_text: string | null
  data: BIDataResult | null
  viz: BIVizSpec | null
  semantic: BISemanticAnalysis | null
  sql_plan: BISQLPlan | null
  insights: string[]
  followups: string[]
  report_draft: string | null
  skill_name: string | null
  row_count: number | null
  latency_ms: number | null
  model_name: string | null
  status: string
  created_at: string
  // Phase 1: versioning
  parent_id?: string | null
  version?: number
  refinement_notes?: string | null
  analysis_thread_id?: string | null
  // Phase 1: NL enhancement
  custom_context?: string | null
  output_style?: string
  // Phase 1: concepts
  custom_concepts?: string[]
}

/** 保存分析结果请求 */
export interface SaveAnalysisResultRequest {
  title?: string
  question: string
  datasource_id?: string | number
  data?: BIDataResult
  viz?: BIVizSpec
  semantic?: BISemanticAnalysis
  sql_plan?: BISQLPlan
  insights?: string[]
  followups?: string[]
  report_draft?: string
  skill_name?: string
  meta?: Record<string, any>
  // Phase 1
  parent_id?: string
  version?: number
  refinement_notes?: string
  analysis_thread_id?: string
  custom_context?: string
  output_style?: string
  custom_concepts?: string[]
}

/** 优化分析请求 */
export interface RefineAnalysisRequest {
  refinement_notes: string
  custom_context?: string
  output_style?: string
  custom_concepts?: string[]
}
