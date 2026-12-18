<template>
  <ContentWrap>
    <div class="page-heading">
      <div>
        <h2>App 数据审核</h2>
        <p>审核移动端提交的动植物名录变更及各类监测数据</p>
      </div>
      <el-tag type="warning" effect="dark" size="large">待审核 {{ pendingCount }} 条</el-tag>
    </div>

    <el-form ref="queryFormRef" :model="queryParams" inline label-width="72px">
      <el-form-item label="业务类型" prop="moduleType">
        <el-select v-model="queryParams.moduleType" clearable placeholder="全部类型" class="!w-200px">
          <el-option v-for="item in moduleOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="审核状态" prop="status">
        <el-select v-model="queryParams.status" clearable placeholder="全部状态" class="!w-150px">
          <el-option label="待审核" :value="0" />
          <el-option label="已通过" :value="1" />
          <el-option label="已驳回" :value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="数据标题" prop="bizTitle">
        <el-input v-model="queryParams.bizTitle" clearable placeholder="请输入标题" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="提交人" prop="submitterName">
        <el-input v-model="queryParams.submitterName" clearable placeholder="请输入提交人" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery"><Icon icon="ep:search" class="mr-5px" />查询</el-button>
        <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" />重置</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" row-key="id">
      <el-table-column label="提交编号" prop="submissionNo" min-width="180" show-overflow-tooltip />
      <el-table-column label="业务类型" prop="moduleType" width="130">
        <template #default="{ row }"><el-tag effect="plain">{{ moduleLabel(row.moduleType) }}</el-tag></template>
      </el-table-column>
      <el-table-column label="数据标题" prop="bizTitle" min-width="180" show-overflow-tooltip />
      <el-table-column label="摘要" prop="bizSummary" min-width="220" show-overflow-tooltip />
      <el-table-column label="提交人" prop="submitterName" width="110" />
      <el-table-column label="提交时间" prop="submitTime" width="175" :formatter="dateFormatter" />
      <el-table-column label="状态" prop="status" width="100" align="center">
        <template #default="{ row }"><el-tag :type="statusMeta(row.status).type">{{ statusMeta(row.status).label }}</el-tag></template>
      </el-table-column>
      <el-table-column label="审核人" prop="reviewerName" width="110" />
      <el-table-column label="操作" fixed="right" width="210" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.id)">查看</el-button>
          <template v-if="row.status === 0">
            <el-button link type="success" @click="openReview(row, true)">通过</el-button>
            <el-button link type="danger" @click="openReview(row, false)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <Pagination :total="total" v-model:page="queryParams.pageNo" v-model:limit="queryParams.pageSize" @pagination="getList" />
  </ContentWrap>

  <el-drawer
    v-model="detailVisible"
    :with-header="false"
    size="min(920px, 94vw)"
    destroy-on-close
    class="submission-detail-drawer"
  >
    <template v-if="detail">
      <header class="detail-hero" :class="moduleTone(detail.moduleType)">
        <div class="hero-toolbar">
          <div class="module-badge">
            <span class="module-emoji">{{ moduleEmoji(detail.moduleType) }}</span>
            <span>{{ moduleLabel(detail.moduleType) }}</span>
          </div>
          <el-button class="drawer-close" circle aria-label="关闭详情" @click="detailVisible = false">
            <Icon icon="ep:close" />
          </el-button>
        </div>

        <div class="hero-copy">
          <div>
            <p class="hero-kicker">移动端数据提交</p>
            <h2>{{ detail.bizTitle || '未命名提交' }}</h2>
            <p class="hero-summary">{{ detail.bizSummary || '由调查人员从移动端提交，等待管理端核验。' }}</p>
          </div>
          <div class="status-card" :class="`status-${detail.status}`">
            <Icon :icon="statusIcon(detail.status)" />
            <div>
              <span>当前状态</span>
              <strong>{{ statusMeta(detail.status).label }}</strong>
            </div>
          </div>
        </div>

        <div class="hero-meta-grid">
          <div class="hero-meta-item">
            <Icon icon="ep:postcard" />
            <div><span>提交编号</span><strong>{{ detail.submissionNo }}</strong></div>
          </div>
          <div class="hero-meta-item">
            <Icon icon="ep:user" />
            <div><span>提交人</span><strong>{{ detail.submitterName || '未记录' }}</strong></div>
          </div>
          <div class="hero-meta-item">
            <Icon icon="ep:calendar" />
            <div><span>提交时间</span><strong>{{ formatTime(detail.submitTime) }}</strong></div>
          </div>
        </div>
      </header>

      <main class="detail-content">
        <div v-if="detail.status === 0 && detail.editFields?.length" class="correction-bar">
          <span>{{ isSpecies(detail.moduleType) ? '可先校对物种资料，保存后再单独审核。' : '可先修正调查信息和观测明细，保存后再审核。' }}</span>
          <el-button type="primary" @click="editVisible = true">
            <Icon icon="ep:edit" class="mr-5px" />编辑数据
          </el-button>
        </div>
        <section v-if="detail.editHistory?.length" class="detail-section">
          <div class="section-heading">
            <span class="section-icon"><Icon icon="ep:clock" /></span>
            <div><h3>修改记录</h3><p>共 {{ detail.editHistory.length }} 次，最新修改排在前面</p></div>
          </div>
          <el-collapse>
            <el-collapse-item v-for="(entry, n) in detail.editHistory" :key="n" :name="n">
              <template #title>
                <span>{{ formatTime(entry.createdAt) }} · {{ entry.editorName }} · 修改 {{ entry.changes.length }} 项</span>
              </template>
              <p v-if="entry.reason" class="mb-10px">修改说明：{{ entry.reason }}</p>
              <el-table :data="entry.changes" size="small">
                <el-table-column label="字段" min-width="140"><template #default="{ row }">{{ editFieldLabel(row.path) }}</template></el-table-column>
                <el-table-column label="修改前" min-width="140"><template #default="{ row }">{{ formatValue(row.path, row.before) }}</template></el-table-column>
                <el-table-column label="修改后" min-width="140"><template #default="{ row }">{{ formatValue(row.path, row.after) }}</template></el-table-column>
              </el-table>
            </el-collapse-item>
          </el-collapse>
        </section>
        <SpeciesReview v-if="isSpecies(detail.moduleType)" :key="detail.id" :record="detail" />
        <template v-else>
        <section v-if="payloadFields.length" class="detail-section">
          <div class="section-heading">
            <span class="section-icon"><Icon icon="ep:document" /></span>
            <div>
              <h3>调查概况</h3>
              <p>本次提交的基础调查信息</p>
            </div>
          </div>
          <div class="field-grid">
            <div
              v-for="item in payloadFields"
              :key="item.key"
              class="field-item"
              :class="{ 'field-item--wide': isWideField(item.key), 'field-item--empty': item.empty }"
            >
              <span>{{ item.label }}</span>
              <strong>{{ item.displayValue }}</strong>
            </div>
          </div>
        </section>

        <section v-if="detail.payload.identityCorrections?.length" class="detail-section">
          <h3>调查信息修正记录</h3>
          <article v-for="(change, index) in detail.payload.identityCorrections" :key="index" class="identity-history">
            <p>{{ change.correctionTime }} · {{ change.corrector }}</p><p>修正原因：{{ change.reason }}</p>
            <el-table :data="identityFields.map(field => ({ label: field.label, before: change.before?.[field.key], after: change.after?.[field.key] }))" size="small">
              <el-table-column prop="label" label="字段" /><el-table-column prop="before" label="修正前" /><el-table-column prop="after" label="修正后" />
            </el-table>
          </article>
        </section>
        <section v-for="section in collectionSections" :key="section.key" class="detail-section">
          <div class="section-heading section-heading--between">
            <div class="section-heading-main">
              <span class="section-icon"><Icon icon="ep:list" /></span>
              <div>
                <h3>{{ section.title }}</h3>
                <p>逐条核对物种、数量和现场观测信息</p>
              </div>
            </div>
            <span class="record-count">{{ section.rows.length }} 条</span>
          </div>

          <div class="record-stack">
            <article v-for="(row, rowIndex) in section.rows" :key="rowIndex" class="record-card">
              <div class="record-card__header">
                <span class="record-index">{{ String(rowIndex + 1).padStart(2, '0') }}</span>
                <div>
                  <h4>{{ recordTitle(row, rowIndex) }}</h4>
                  <p v-if="recordSubtitle(row)">{{ recordSubtitle(row) }}</p>
                </div>
              </div>
              <div v-if="isRecord(row)" class="field-grid field-grid--compact">
                <div
                  v-for="item in recordFields(row)"
                  :key="item.key"
                  class="field-item"
                  :class="{ 'field-item--wide': isWideField(item.key), 'field-item--empty': item.empty }"
                >
                  <span>{{ item.label }}</span>
                  <strong>{{ item.displayValue }}</strong>
                </div>
              </div>
              <div v-else class="primitive-value">{{ formatValue('', row) }}</div>
            </article>
          </div>
        </section>

        <section v-if="noteFields.length" class="detail-section">
          <div class="section-heading">
            <span class="section-icon"><Icon icon="ep:chat-line-square" /></span>
            <div>
              <h3>现场说明</h3>
              <p>调查人员填写的备注和补充描述</p>
            </div>
          </div>
          <div class="note-stack">
            <div v-for="item in noteFields" :key="item.key" class="note-card">
              <span>{{ item.label }}</span>
              <p>{{ item.displayValue }}</p>
            </div>
          </div>
        </section>

        <section v-if="attachmentItems.length" class="detail-section">
          <div class="section-heading section-heading--between">
            <div class="section-heading-main">
              <span class="section-icon"><Icon icon="ep:paperclip" /></span>
              <div>
                <h3>现场附件</h3>
                <p>查看提交的照片、音频或其他文件</p>
              </div>
            </div>
            <span class="record-count">{{ attachmentItems.length }} 个</span>
          </div>
          <div class="attachment-grid">
            <div v-for="item in attachmentItems" :key="`${item.path}-${item.url}`" class="attachment-card">
              <template v-if="item.temporary">
                <span class="attachment-icon attachment-icon--warning"><Icon icon="ep:warning" /></span>
                <div class="attachment-copy">
                  <strong>{{ item.label }}</strong>
                  <span>临时附件已失效，无法在管理端预览</span>
                  <el-button
                    v-if="detail.status === 0"
                    class="attachment-replace"
                    link
                    type="primary"
                    @click="openAttachmentReplacement(item)"
                  >
                    <Icon icon="ep:upload" class="mr-4px" />重新上传图片
                  </el-button>
                </div>
              </template>
              <template v-else-if="item.image">
                <el-image
                  class="attachment-image"
                  :src="item.url"
                  :preview-src-list="previewImageUrls"
                  fit="cover"
                  preview-teleported
                />
                <div class="attachment-copy">
                  <strong>{{ item.label }}</strong>
                  <span>点击图片可放大查看</span>
                </div>
              </template>
              <template v-else>
                <span class="attachment-icon"><Icon icon="ep:document" /></span>
                <div class="attachment-copy">
                  <strong>{{ item.label }}</strong>
                  <a :href="item.url" target="_blank" rel="noopener noreferrer">打开附件</a>
                </div>
              </template>
            </div>
          </div>
        </section>
        </template>

        <section v-if="detail.status !== 0 && (detail.reviewerName || detail.reviewComment)" class="detail-section">
          <div class="section-heading">
            <span class="section-icon"><Icon icon="ep:stamp" /></span>
            <div>
              <h3>审核记录</h3>
              <p>{{ detail.reviewerName || '管理员' }} · {{ formatTime(detail.reviewTime) }}</p>
            </div>
          </div>
          <div class="review-result" :class="`review-result--${detail.status}`">
            <strong>{{ statusMeta(detail.status).label }}</strong>
            <p>{{ detail.reviewComment || '审核人未填写补充意见。' }}</p>
            <span v-if="detail.bizId">正式业务数据 ID：{{ detail.bizId }}</span>
          </div>
        </section>

        <el-collapse class="raw-data-collapse">
          <el-collapse-item name="raw">
            <template #title>
              <div class="raw-data-title">
                <Icon icon="ep:coin" />
                <span>当前提交数据</span>
                <small>仅供技术核对</small>
              </div>
            </template>
            <div class="raw-data-toolbar">
              <span>JSON 数据</span>
              <el-button link type="primary" @click.stop="copyPayload">
                <Icon icon="ep:copy-document" class="mr-4px" />复制
              </el-button>
            </div>
            <pre class="payload-box">{{ JSON.stringify(detail.payload, null, 2) }}</pre>
          </el-collapse-item>
        </el-collapse>
      </main>
    </template>

    <template #footer>
      <div v-if="detail" class="detail-footer">
        <div class="footer-hint">
          <Icon :icon="detail.status === 0 ? 'ep:info-filled' : 'ep:circle-check-filled'" />
          <span>{{ detail.status === 0 ? '请确认数据真实、完整后再进行审核' : '该提交已完成审核' }}</span>
        </div>
        <div class="footer-actions">
          <el-button @click="detailVisible = false">关闭</el-button>
          <template v-if="detail.status === 0">
            <el-button v-if="detail.editFields?.length" type="primary" @click="editVisible = true">编辑数据</el-button>
            <el-button type="danger" plain @click="openReview(detail, false)">
              <Icon icon="ep:close-bold" class="mr-5px" />驳回修改
            </el-button>
            <el-button type="success" @click="openReview(detail, true)">
              <Icon icon="ep:check" class="mr-5px" />审核通过
            </el-button>
          </template>
        </div>
      </div>
    </template>
  </el-drawer>

  <SubmissionEditor v-if="editVisible && detail" :record="detail" :field-label="fieldLabel"
    :section-labels="collectionTitleMap" @cancel="editVisible = false" @saved="afterEdit" />

  <el-dialog
    v-model="attachmentDialogVisible"
    title="补充现场附件"
    width="460px"
    destroy-on-close
    append-to-body
  >
    <div class="replacement-dialog">
      <div class="replacement-notice">
        <Icon icon="ep:picture-filled" />
        <div>
          <strong>重新选择原始图片</strong>
          <p>上传成功后会替换这条待审核数据中的临时地址，并立即显示在附件区域。</p>
        </div>
      </div>
      <UploadImg
        v-model="replacementUrl"
        width="220px"
        height="160px"
        :file-size="10"
        :show-delete="true"
        :show-btn-text="true"
      >
        <template #tip>支持 JPG、PNG、GIF，大小不超过 10MB</template>
      </UploadImg>
    </div>
    <template #footer>
      <el-button @click="attachmentDialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="attachmentSaving" :disabled="!replacementUrl" @click="saveAttachmentReplacement">
        保存并替换
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="reviewVisible" align-center :title="reviewApproved ? '审核前核对' : '驳回数据'" :width="reviewCheck?.conflictId || isSpecies(reviewCandidate?.moduleType) ? 'min(820px,94vw)' : 'min(520px,94vw)'">
    <div v-if="reviewApproved" v-loading="reviewChecking">
      <el-alert v-if="reviewError" :title="reviewError" type="error" :closable="false" show-icon class="mb-16px" />
      <SpeciesReview v-if="reviewCandidate && isSpecies(reviewCandidate.moduleType)"
        :key="reviewCandidate.id" :record="reviewCandidate" compact />
      <template v-if="reviewCheck?.conflictId">
        <el-alert :title="reviewCheck.message" type="warning" :closable="false" show-icon class="mb-16px" />
        <el-table :data="reviewCheck.fields" size="small" max-height="300" class="review-comparison">
          <el-table-column prop="label" label="调查字段" width="130" />
          <el-table-column prop="submitted" label="本次提交" />
          <el-table-column :label="`已有正式记录 #${reviewCheck.conflictId}`"><template #default="{ row }"><span :class="{ 'conflicting-value': row.different }">{{ row.existing }}</span></template></el-table-column>
        </el-table>
        <p class="review-help">如果是同一次调查的补充数据，请核对后驳回本次重复提交，在正式记录中维护。只有编号、日期等原填写有误时才修正，请勿为了通过审核随意改号。</p>
        <el-button v-if="reviewCandidate?.moduleType === 'ANIMAL_MAMMAL'" @click="openIdentityCorrection">修正填错的调查信息</el-button>
      </template>
      <template v-if="reviewCheck && !reviewCheck.canApprove && !reviewCheck.conflictId">
        <el-alert :title="reviewCheck.message || '采集信息需要核对'" type="warning" :closable="false" show-icon />
        <p class="review-help">这条记录仍在待审核列表中。问题解决后可重新核对。需要采集员补充信息时，请取消本次操作，再选择驳回并写明原因。</p>
      </template>
      <el-button
        v-if="!reviewChecking && (reviewError || (reviewCheck && !reviewCheck.canApprove && !reviewCheck.conflictId))"
        @click="loadReviewCheck"
      >重新核对</el-button>
    </div>
    <el-alert v-if="reviewApproved && reviewCheck?.canApprove && !reviewError && !reviewChecking" :title="isSpecies(reviewCandidate?.moduleType) ? '确认通过后，申请内容将写入正式物种名录。' : '通过后，数据将自动写入对应的正式业务表。'" type="success" :closable="false" show-icon />
    <el-form class="mt-20px" label-width="82px">
      <el-form-item :label="reviewApproved ? '审核意见' : '驳回原因'" :required="!reviewApproved">
        <el-input v-model="reviewComment" type="textarea" :rows="4" maxlength="500" show-word-limit :placeholder="reviewApproved ? '可填写审核说明' : '请填写需要修改的内容'" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="reviewVisible = false">取消</el-button>
      <el-button :type="reviewApproved ? 'success' : 'danger'" :loading="reviewLoading" :disabled="reviewApproved && (reviewChecking || !reviewCheck?.canApprove)" @click="submitReview">确认{{ reviewApproved ? '通过' : '驳回' }}</el-button>
    </template>
  </el-dialog>
  <el-dialog v-model="identityVisible" title="修正待审核调查信息" width="min(600px,94vw)" :close-on-click-modal="!identitySaving">
    <el-alert title="仅修正本条待审核提交；物种明细、附件及已有正式记录保留。保存后仍需人工确认审核。" type="info" :closable="false" class="mb-16px" />
    <el-form label-width="110px" :model="identityForm">
      <el-form-item label="调查活动编号" required><el-input v-model="identityForm.recordCode" maxlength="64" /></el-form-item>
      <el-form-item label="调查日期时间" required><el-date-picker v-model="identityForm.surveyDate" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
      <el-form-item v-for="field in identityFields.slice(2)" :key="field.key" :label="field.label"><el-input v-model="identityForm[field.key]" :maxlength="field.key === 'surveyLocation' ? 200 : 100" /></el-form-item>
      <el-form-item label="修正原因" required><el-input v-model="identityForm.reason" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="说明原信息填写错误的依据" /></el-form-item>
    </el-form>
    <template #footer><el-button :disabled="identitySaving" @click="identityVisible = false">取消</el-button><el-button type="primary" :loading="identitySaving" @click="saveIdentityCorrection">保存并重新核对</el-button></template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { formatDate } from '@/utils/formatTime'
import { UploadImg } from '@/components/UploadFile'
import SpeciesReview from './SpeciesReview.vue'
import { isSpecies, speciesLabels, speciesModules, speciesValue } from './species'
import SubmissionEditor from './SubmissionEditor.vue'
import * as SubmissionApi from '@/api/app/submission'
import type { AppSubmissionVO } from '@/api/app/submission'

defineOptions({ name: 'AppSubmissionReview' })

const message = useMessage()
const loading = ref(false)
const list = ref<AppSubmissionVO[]>([])
const total = ref(0)
const queryFormRef = ref()
const queryParams = reactive({ pageNo: 1, pageSize: 10, moduleType: undefined as string | undefined, status: undefined as number | undefined, bizTitle: '', submitterName: '' })
const detailVisible = ref(false)
const detail = ref<AppSubmissionVO | null>(null)
const editVisible = ref(false)
const reviewVersion = ref<string>()
const reviewVisible = ref(false)
const reviewApproved = ref(true)
const reviewComment = ref('')
const reviewId = ref<number>()
const reviewLoading = ref(false)
const reviewChecking = ref(false)
const reviewError = ref('')
const reviewCheck = ref<SubmissionApi.SubmissionReviewCheck | null>(null)
const reviewCandidate = ref<AppSubmissionVO | null>(null)
let reviewRevision = 0
const identityVisible = ref(false), identitySaving = ref(false)
const identityForm = reactive<Record<string, string>>({ recordCode: '', surveyDate: '', noteTaker: '', surveyLocation: '', sampleLinenumber: '', reason: '' })
const identityFields = [
  { key: 'recordCode', label: '调查活动编号' }, { key: 'surveyDate', label: '调查日期时间' },
  { key: 'noteTaker', label: '记录人' }, { key: 'surveyLocation', label: '调查地点' }, { key: 'sampleLinenumber', label: '样线编号' }
]
const attachmentDialogVisible = ref(false)
const attachmentSaving = ref(false)
const replacementTarget = ref<AttachmentItem | null>(null)
const replacementUrl = ref('')

const moduleOptions = [
  ...speciesModules,
  { value: 'PLANT_SITE', label: '植物样地' },
  { value: 'PLANT_QUADRAT', label: '植物样方' },
  { value: 'PLANT_MONITOR', label: '植物监测' },
  { value: 'ANIMAL_BIRD', label: '鸟类调查' },
  { value: 'ANIMAL_MAMMAL', label: '兽类调查' },
  { value: 'ANIMAL_FISH', label: '鱼类调查' },
  { value: 'ANIMAL_AMPHIBIAN', label: '两栖类调查' },
  { value: 'ANIMAL_REPTILE', label: '爬行类调查' },
  { value: 'ANIMAL_NEST', label: '鸟巢档案' },
  { value: 'ANIMAL_NEST_RECORD', label: '单巢监测记录' },
  { value: 'ANIMAL_EPIDEMIC_RECORD', label: '疫源疫病监测' },
  { value: 'ENV_METEOROLOGY', label: '气象监测' },
  { value: 'ENV_HYDROLOGY', label: '水文监测' },
  { value: 'ENV_WATER_QUALITY', label: '水质监测' },
  { value: 'ENV_STATION', label: '监测站' }
]

interface DisplayField {
  key: string
  label: string
  displayValue: string
  empty: boolean
}

interface AttachmentItem {
  path: string
  label: string
  url: string
  temporary: boolean
  image: boolean
}

const fieldLabelMap: Record<string, string> = {
  bizTitle: '数据标题', bizSummary: '摘要', plantNameLat: '植物拉丁名',
  fieldLocationProof: '定位来源与核对（采集端记录）',
  id: '数据 ID',
  reportId: '观测报告 ID',
  recordCode: '调查活动编号',
  surveyCode: '调查活动编号',
  eventDate: '调查日期',
  surveyDate: '调查日期',
  recordDate: '监测日期',
  usageDate: '使用日期',
  observer: '观测/记录者',
  observers: '观测人员',
  recorder: '记录人员',
  noteTaker: '记录人',
  monitorUser: '调查人员',
  observationGoal: '观测目标',
  observationMethod: '调查方法',
  surveyType: '调查类型',
  locationName: '地点名称',
  surveyLocation: '调查地点',
  siteName: '样地名称',
  stationName: '监测站名称',
  nestCode: '巢编号',
  nestId: '所属鸟巢 ID',
  nestType: '巢类型',
  supportType: '依托物',
  height: '巢距地高度（m）',
  installDate: '人工巢搭建日期',
  firstFoundYear: '首次发现年度',
  monitorYear: '监测年度',
  monitorDate: '监测日期',
  season: '季节',
  isOccupied: '是否营巢（占用）',
  chickCount: '幼鸟/孵化数',
  fledgeCount: '出飞数',
  breedingResult: '繁殖结果',
  populationCount: '种群数量',
  ecoFeatures: '生态特征',
  patrolRoute: '巡护路线（观测点）',
  waterBody: '水体名称',
  sectionName: '断面/样点名称',
  monitoringArea: '监测区域/栅格',
  placeName: '地点名称',
  placeCode: '地点编码',
  name: '名称',
  code: '编码',
  sampleCode: '样方/样线/样点编号',
  samplePointCode: '样点编号',
  sampleLinenumber: '样线编号',
  quadratCode: '样方编码',
  quadratSize: '样方尺寸',
  plotArea: '样方面积',
  siteId: '样地 ID',
  quadratId: '样方 ID',
  type: '监测类型',
  length: '长度（m）',
  width: '宽度（m）',
  area: '面积（㎡）',
  longitude: '经度',
  latitude: '纬度',
  gpsLon: '经度',
  gpsLat: '纬度',
  gpsStartLon: '起点经度',
  gpsStartLat: '起点纬度',
  gpsEndLon: '终点经度',
  gpsEndLat: '终点纬度',
  lonEnd: '终点经度',
  latEnd: '终点纬度',
  longitudeLatitudeStartingPointSpline: '样线起点经纬度',
  longitudeLatitudeSampleLineStop: '样线终点经纬度',
  coordinate: '站点坐标',
  altitude: '海拔（m）',
  altitudeM: '海拔（m）',
  weather: '天气',
  temperature: '温度（℃）',
  airTempC: '气温（℃）',
  airTemperatureC: '空气温度（℃）',
  airHumidityPct: '空气湿度（%）',
  humidityPercent: '湿度（%）',
  windLevel: '风力',
  windSpeedMs: '风速（m/s）',
  windDirectionDeg: '风向（°）',
  rainfallMm: '雨量（mm）',
  atmosphericPressureHpa: '大气压力（hPa）',
  batteryVoltageV: '电池电压（V）',
  habitat: '栖息生境',
  habitatType: '生境类型',
  microHabitat: '具体生境',
  shoreVeg: '岸边植被类型',
  shoreVegType: '岸边植被类型',
  substrateType: '底质类型',
  disturbanceType: '人为干扰类型',
  disturbanceIntensity: '人为干扰强度',
  startTime: '开始时间',
  endTime: '结束时间',
  timeStart: '开始时间',
  timePoint: '探测时间点',
  monitorTime: '监测时间',
  animalId: '动物物种 ID',
  latinName: '拉丁名',
  scientificName: '学名/种名',
  speciesName: '物种名',
  speciesCn: '中文名',
  speciesSci: '学名',
  chineseName: '中文名',
  plantNameCn: '植物中文名',
  plantNameLatin: '植物拉丁名',
  familyName: '科',
  orderName: '目',
  protectionLevel: '保护级别',
  count: '数量',
  countAdult: '成体数量',
  countJuvenile: '幼体数量',
  countSubadult: '亚成体数量',
  countLarva: '幼体数量',
  countTadpole: '蝌蚪数量',
  countEgg: '卵数量',
  countFemale: '雌性数量',
  countMale: '雄性数量',
  countJuv: '幼体数量',
  individualCount: '个体数量',
  eggCount: '鱼卵数',
  larvaCount: '仔鱼数',
  juvenileCount: '稚鱼数',
  distanceMeasure: '距离信息',
  behaviorType: '行为类型',
  sex: '性别',
  ageClass: '年龄阶段',
  weightG: '体重（g）',
  bodyWeightG: '体重（g）',
  bodyLengthCm: '体长（cm）',
  totalLengthCm: '全长（cm）',
  tailLengthCm: '尾长（cm）',
  wingLengthCm: '翅长（cm）',
  tarsusLengthCm: '跗跖长（cm）',
  billLengthCm: '喙长（cm）',
  irisColor: '虹膜颜色',
  collectionCode: '采集编号',
  collectionMethod: '采集方式',
  cameraCode: '相机编号',
  setupDate: '安放日期',
  retrievalDate: '回收日期',
  cameraStatus: '相机工作状态',
  captureDate: '拍摄日期',
  captureTime: '拍摄时间',
  shootTime: '拍摄时间',
  fileName: '文件名',
  fileType: '文件类型',
  isEffective: '是否有效',
  recordingCode: '录音编号',
  recordingDurationSec: '录音时长（秒）',
  deviceModel: '设备型号',
  coordinateElevationStartPointSpline: '样线起点海拔',
  coordinateElevationEndPointSpline: '样线终点海拔',
  lengthAlongSample: '沿样线长度（m）',
  traceType: '痕迹类型',
  traceCount: '痕迹数量',
  slope: '坡度',
  slopeOrientation: '坡向',
  slopePosition: '坡位',
  dominantTreeSpecies: '优势树种',
  forestAge: '森林年龄',
  perspective: '透视度',
  waterTempC: '水温（℃）',
  waterTemperatureC: '水温（℃）',
  waterPh: 'pH 值',
  ph: 'pH 值',
  phValue: 'pH 值',
  dissolvedOxygenMgL: '溶解氧（mg/L）',
  doValue: '溶氧量（mg/L）',
  codMgL: 'COD（mg/L）',
  turbidityNtu: '浊度（NTU）',
  conductivityMsCm: '电导率（mS/cm）',
  conductivityUsCm: '电导率（µs/cm）',
  transparencyCm: '透明度（cm）',
  waterDepthM: '水深（m）',
  waterDepthCm: '水深（cm）',
  averageVelocityMs: '平均流速（m/s）',
  averageFlowM3s: '平均流量（m³/s）',
  cumulativeFlowM3: '累计流量（m³）',
  totalDissolvedSolidsGL: '总溶解固体（g/L）',
  chlorophyllUgL: '叶绿素（μg/L）',
  cyanobacteriaUgL: '蓝绿藻（μg/L）',
  ammoniumIonMgL: '铵离子（mg/L）',
  ammoniaNitrogenMgL: '氨氮（mg/L）',
  salinityPpt: '盐度（ppt）',
  suspendedSolidsMgL: '悬浮物（mg/L）',
  stationId: '设备编号',
  stationType: '监测类型',
  maintenanceFrequency: '维修次数',
  status: '运行状态',
  remark: '备注',
  remarks: '备注',
  notes: '备注',
  description: '补充说明',
  habitatDesc: '生境/干扰描述',
  disturbance: '人为干扰',
  attachment: '附属设备',
  attachmentUrls: '现场附件',
  remarkMedia: '备注附件',
  photoFile: '标本照片',
  mediaSequence: '照片/视频',
  recordingUrl: '录音文件'
}

const collectionTitleMap: Record<string, string> = {
  surveyDetails: '观测明细',
  measurements: '鸟体测量明细',
  cameraTrapRecords: '红外相机记录',
  voiceprintRecords: '声纹记录',
  monitorRecordSpeciess: '物种观测明细',
  mammalCameraTraps: '红外相机记录',
  obsAdultCatchAs: '渔获物与生物学测量',
  obsEarlyResourceBs: '早期资源明细',
  obsSonarCs: '声呐探测明细',
  obsMarkRecapDs: '标记重捕明细',
  obsGeneralAs: '常规观测明细',
  obsMarkRecapBs: '标记重捕明细',
  obsRecaptureBs: '标记重捕明细',
  cameraTrapCs: '红外相机记录',
  speciesData: '植物物种明细'
}

const noteKeys = new Set(['notes', 'remark', 'remarks', 'description', 'habitatDesc', 'disturbance'])
const mediaKeyPattern = /(attachmentUrls?|remarkMedia|photoFile|mediaSequence|recordingUrl)$/i
const mediaValuePattern = /^(blob:|data:image\/|https?:\/\/|file:\/\/|wxfile:\/\/|_doc\/|http:\/\/tmp)/i
const temporaryValuePattern = /^(blob:|file:\/\/|wxfile:\/\/|_doc\/|http:\/\/tmp)/i

const isRecord = (value: unknown): value is Record<string, any> =>
  !!value && typeof value === 'object' && !Array.isArray(value)

const fieldLabel = (key: string) => {
  if (isSpecies(detail.value?.moduleType) && key === 'genusId') return '所属分类'
  if (isSpecies(detail.value?.moduleType) && speciesLabels[key]) return speciesLabels[key]
  if (detail.value?.moduleType === 'ANIMAL_NEST_RECORD' && key === 'eggCount') return '产卵数'
  if (detail.value?.moduleType === 'ANIMAL_EPIDEMIC_RECORD' && key === 'stationId') return '监测站 ID'
  return fieldLabelMap[key] || key.replace(/([a-z0-9])([A-Z])/g, '$1 $2').replaceAll('_', ' ')
}

const editFieldLabel = (path: string) => {
  const row = /^(\w+)\[(\d+)\]\.(\w+)$/.exec(path)
  return row
    ? (collectionTitleMap[row[1]] || row[1]) + ' ' + (Number(row[2]) + 1) + ' · ' + fieldLabel(row[3])
    : fieldLabel(path)
}

const isEmptyValue = (value: unknown) => value === undefined || value === null || value === ''

const formatValue = (key: string, value: unknown): string => {
  if (detail.value && isSpecies(detail.value.moduleType)) return speciesValue(detail.value.moduleType, key, value)
  if (isEmptyValue(value)) return '未填写'
  if (typeof value === 'boolean') return value ? '是' : '否'
  if (key === 'type' && detail.value?.moduleType === 'PLANT_MONITOR') {
    return ({ 1: '乔木层', 2: '灌木层', 3: '草本层' } as Record<string, string>)[String(value)] || String(value)
  }
  if (key === 'status' && detail.value?.moduleType === 'ENV_STATION') {
    return Number(value) === 1 ? '启用' : '停用'
  }
  if (key === 'nestType') return ({ 1: '人工巢', 2: '自然巢' } as Record<string, string>)[String(value)] || String(value)
  if (key === 'supportType') return ({ 1: '电线杆', 2: '树木', 3: '铁塔', 4: '人工招引架', 5: '建筑物' } as Record<string, string>)[String(value)] || String(value)
  if (key === 'status' && detail.value?.moduleType === 'ANIMAL_NEST') {
    return ({ 1: '完好', 2: '损毁', 3: '废弃' } as Record<string, string>)[String(value)] || String(value)
  }
  if (key === 'season') return ({ breeding: '繁殖季', winter: '冬季' } as Record<string, string>)[String(value)] || String(value)
  if (key === 'breedingResult') return ({ 1: '成功', 2: '失败', 3: '未繁殖' } as Record<string, string>)[String(value)] || String(value)
  if (Array.isArray(value)) return value.map((item) => String(item)).join('、')
  if (isRecord(value)) return JSON.stringify(value)
  return String(value)
}

const isMediaField = (key: string, value: unknown) =>
  mediaKeyPattern.test(key) &&
  ((typeof value === 'string' && mediaValuePattern.test(value)) || Array.isArray(value))

const toDisplayFields = (source: Record<string, any>, includeNotes = false): DisplayField[] =>
  Object.entries(source)
    .filter(([key, value]) => {
      if (Array.isArray(value) || isRecord(value) || isMediaField(key, value)) return false
      if (!includeNotes && noteKeys.has(key)) return false
      return true
    })
    .map(([key, value]) => ({
      key,
      label: fieldLabel(key),
      displayValue: formatValue(key, value),
      empty: isEmptyValue(value)
    }))

const payloadFields = computed(() => detail.value?.payload ? toDisplayFields(detail.value.payload) : [])
const noteFields = computed(() => {
  if (!detail.value?.payload) return []
  return Object.entries(detail.value.payload)
    .filter(([key, value]) => noteKeys.has(key) && !isEmptyValue(value))
    .map(([key, value]) => ({ key, label: fieldLabel(key), displayValue: formatValue(key, value), empty: false }))
})
const collectionSections = computed(() => {
  if (!detail.value?.payload) return []
  return Object.entries(detail.value.payload)
    .filter(([key, value]) => key !== 'identityCorrections' && Array.isArray(value) && value.length > 0 && !mediaKeyPattern.test(key))
    .map(([key, value]) => ({ key, title: collectionTitleMap[key] || fieldLabel(key), rows: value as any[] }))
})

const attachmentItems = computed<AttachmentItem[]>(() => {
  const result: AttachmentItem[] = []
  const walk = (value: unknown, path = '', parentKey = '') => {
    if (typeof value === 'string') {
      if (mediaKeyPattern.test(parentKey) && mediaValuePattern.test(value)) {
        const audioOrVideo = /(recording|audio|video)/i.test(parentKey + value)
        result.push({
          path,
          label: fieldLabel(parentKey),
          url: value,
          temporary: temporaryValuePattern.test(value),
          image: !audioOrVideo
        })
      }
      return
    }
    if (Array.isArray(value)) {
      value.forEach((item, index) => walk(item, `${path}[${index}]`, parentKey))
      return
    }
    if (isRecord(value)) {
      Object.entries(value).forEach(([key, child]) => walk(child, path ? `${path}.${key}` : key, key))
    }
  }
  walk(detail.value?.payload || {})
  return result
})

const previewImageUrls = computed(() =>
  attachmentItems.value.filter((item) => item.image && !item.temporary).map((item) => item.url)
)

const isWideField = (key: string) =>
  /description|notes|remark|disturbance|habitatDesc|coordinate|longitudeLatitude/i.test(key)

const recordFields = (row: Record<string, any>) => toDisplayFields(row, true)
const recordTitle = (row: unknown, index: number) => {
  if (!isRecord(row)) return `第 ${index + 1} 条记录`
  return row.scientificName || row.speciesName || row.speciesCn || row.chineseName || row.plantNameCn ||
    row.sampleCode || row.collectionCode || row.cameraCode || `第 ${index + 1} 条记录`
}
const recordSubtitle = (row: unknown) => {
  if (!isRecord(row)) return ''
  const latin = row.latinName || row.speciesSci || row.plantNameLatin
  const code = row.sampleCode || row.animalId || row.tagCode
  return [latin, code ? `编号 ${code}` : ''].filter(Boolean).join(' · ')
}

const moduleEmoji = (value: string) => ({
  SPECIES_ANIMAL_CREATE: '🐾', SPECIES_ANIMAL_UPDATE: '🐾',
  SPECIES_PLANT_CREATE: '🌿', SPECIES_PLANT_UPDATE: '🌿',
  PLANT_SITE: '🌿', PLANT_QUADRAT: '🌱', PLANT_MONITOR: '🌳',
  ANIMAL_BIRD: '🐦', ANIMAL_MAMMAL: '🐾', ANIMAL_FISH: '🐟',
  ANIMAL_AMPHIBIAN: '🐸', ANIMAL_REPTILE: '🦎', ANIMAL_NEST: '🪺',
  ANIMAL_NEST_RECORD: '🪺', ANIMAL_EPIDEMIC_RECORD: '🛡️',
  ENV_METEOROLOGY: '🌦️', ENV_HYDROLOGY: '🌊', ENV_WATER_QUALITY: '💧', ENV_STATION: '📡'
} as Record<string, string>)[value] || '📋'

const moduleTone = (value: string) => {
  if (value.startsWith('PLANT_') || value.startsWith('SPECIES_PLANT_')) return 'tone-plant'
  if (value.startsWith('ANIMAL_') || value.startsWith('SPECIES_ANIMAL_')) return 'tone-animal'
  return 'tone-environment'
}

const statusIcon = (status: number) => {
  if (status === 1) return 'ep:circle-check-filled'
  if (status === 2) return 'ep:circle-close-filled'
  return status === 3 ? 'ep:loading' : 'ep:clock'
}

const copyPayload = async () => {
  if (!detail.value) return
  try {
    await navigator.clipboard.writeText(JSON.stringify(detail.value.payload, null, 2))
    message.success('原始数据已复制')
  } catch {
    message.warning('复制失败，请手动选择文本')
  }
}

const openAttachmentReplacement = (item: AttachmentItem) => {
  replacementTarget.value = item
  replacementUrl.value = ''
  attachmentDialogVisible.value = true
}

const saveAttachmentReplacement = async () => {
  if (!detail.value || !replacementTarget.value || !replacementUrl.value) return
  attachmentSaving.value = true
  try {
    await SubmissionApi.replaceAppSubmissionAttachment({
      id: detail.value.id,
      path: replacementTarget.value.path,
      url: replacementUrl.value
    })
    detail.value = await SubmissionApi.getAppSubmission(detail.value.id)
    attachmentDialogVisible.value = false
    message.success('附件已补充，可以正常预览')
  } finally {
    attachmentSaving.value = false
  }
}

const pendingCount = ref(0)
const moduleLabel = (value: string) => moduleOptions.find((item) => item.value === value)?.label || value
const statusMeta = (status: number): { label: string; type: 'warning' | 'success' | 'danger' | 'info' } => {
  if (status === 1) return { label: '已通过', type: 'success' }
  if (status === 2) return { label: '已驳回', type: 'danger' }
  if (status === 3) return { label: '处理中', type: 'info' }
  return { label: '待审核', type: 'warning' }
}
const formatTime = (value?: string) => value ? formatDate(new Date(value), 'YYYY-MM-DD HH:mm:ss') : '—'
const dateFormatter = (_row: any, _column: any, value: string) => formatTime(value)

const getList = async () => {
  loading.value = true
  try {
    const [data, pendingData] = await Promise.all([
      SubmissionApi.getAppSubmissionPage(queryParams),
      SubmissionApi.getAppSubmissionPage({ pageNo: 1, pageSize: 1, status: 0 })
    ])
    list.value = data.list
    total.value = data.total
    pendingCount.value = pendingData.total
  } finally {
    loading.value = false
  }
}
const handleQuery = () => { queryParams.pageNo = 1; getList() }
const resetQuery = () => { queryFormRef.value?.resetFields(); queryParams.status = undefined; handleQuery() }
const openDetail = async (id: number) => { detail.value = await SubmissionApi.getAppSubmission(id); detailVisible.value = true }
const afterEdit = async (updated: AppSubmissionVO) => {
  editVisible.value = false
  detail.value = updated
  message.success('修改已保存，仍为待审核。核对后可点击审核通过。')
  await getList()
}
const openReview = (row: AppSubmissionVO, approved: boolean) => {
  reviewRevision++
  reviewChecking.value = false
  reviewVersion.value = row.editVersion
  reviewId.value = row.id
  reviewApproved.value = approved
  reviewComment.value = ''
  reviewVisible.value = true
  reviewCheck.value = null; reviewCandidate.value = null; reviewError.value = ''
  if (approved) loadReviewCheck()
}
const loadReviewCheck = async () => {
  if (!reviewId.value) return
  const revision = ++reviewRevision, id = reviewId.value
  reviewChecking.value = true; reviewError.value = ''; reviewCheck.value = null
  try {
    const [check, candidate] = await Promise.all([SubmissionApi.checkAppSubmissionReview(id), SubmissionApi.getAppSubmission(id)])
    if (revision !== reviewRevision) return
    if (reviewVersion.value && reviewVersion.value !== candidate.editVersion) {
      reviewError.value = '这条数据刚刚被修改，请关闭弹窗，重新查看最新内容后再审核。'
      if (detail.value?.id === id) detail.value = candidate
      await getList()
      return
    }
    reviewCheck.value = check; reviewCandidate.value = candidate
    reviewVersion.value = candidate.editVersion
  } catch (error: any) { if (revision === reviewRevision) reviewError.value = error?.message || String(error || '审核前核对失败，请重试') }
  finally { if (revision === reviewRevision) reviewChecking.value = false }
}
const openIdentityCorrection = () => {
  if (!reviewCandidate.value) return
  for (const field of identityFields) identityForm[field.key] = String(reviewCandidate.value.payload[field.key] ?? '')
  identityForm.reason = ''; identityVisible.value = true
}
const saveIdentityCorrection = async () => {
  if (!reviewCandidate.value || identitySaving.value) return
  if (!identityForm.recordCode.trim() || !identityForm.surveyDate || !identityForm.reason.trim()) { message.warning('请填写调查编号、日期时间和修正原因'); return }
  identitySaving.value = true
  try {
    await SubmissionApi.correctAppSubmissionIdentity({
      id: reviewCandidate.value.id, recordCode: identityForm.recordCode.trim(), surveyDate: identityForm.surveyDate,
      noteTaker: identityForm.noteTaker, surveyLocation: identityForm.surveyLocation, sampleLinenumber: identityForm.sampleLinenumber,
      reason: identityForm.reason.trim(), payloadVersion: reviewCandidate.value.payloadVersion || ''
    })
    message.success('调查信息已修正，仍为待审核；修正前后资料已保留')
    reviewVersion.value = undefined
    identityVisible.value = false; await loadReviewCheck(); await getList()
    if (detail.value?.id === reviewId.value) detail.value = await SubmissionApi.getAppSubmission(reviewId.value!)
  } catch { /* The request interceptor displays the business error; keep the form. */ }
  finally { identitySaving.value = false }
}
const submitReview = async () => {
  if (!reviewId.value) return
  if (reviewLoading.value || (reviewApproved.value && (!reviewCheck.value?.canApprove || reviewChecking.value))) return
  if (!reviewApproved.value && !reviewComment.value.trim()) {
    message.warning('请填写驳回原因')
    return
  }
  reviewLoading.value = true
  try {
    await SubmissionApi.reviewAppSubmission({ id: reviewId.value, editVersion: reviewVersion.value, approved: reviewApproved.value, comment: reviewComment.value.trim() || undefined })
    const approvedText = isSpecies(reviewCandidate.value?.moduleType) ? '审核通过，物种名录已更新' : '审核通过，数据已写入正式业务表'
    message.success(reviewApproved.value ? approvedText : '已驳回该数据')
    reviewVisible.value = false
    detailVisible.value = false
    await getList()
  } catch (error: any) {
    const failure = error?.message || String(error || '审核未完成，提交仍保留，请核对后重试')
    if (reviewApproved.value) await loadReviewCheck()
    reviewError.value = failure
  } finally {
    reviewLoading.value = false
  }
}

onMounted(getList)
</script>

<style scoped>
.conflicting-value { color:#b65f1e; font-weight:600; }.review-help { font-size:13px; color:#7d7160; line-height:1.8; margin:16px 0; }.review-comparison { margin:16px 0; }.identity-history { margin:16px 0; padding:16px; background:#f4f8f5; border-radius:10px; font-size:13px; }
.page-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-heading h2 {
  margin: 0;
  color: #1f2937;
  font-size: 22px;
}

.page-heading p {
  margin: 8px 0 0;
  color: #84909b;
}

:deep(.submission-detail-drawer .el-drawer__body) {
  padding: 0;
  background: #f4f7f6;
}

:deep(.submission-detail-drawer .el-drawer__footer) {
  padding: 0;
  border-top: 1px solid #e5ebe8;
  background: rgba(255, 255, 255, 0.96);
}

.correction-bar {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 18px;
  border-radius: 12px;
  color: var(--el-text-color-regular);
  background: var(--el-color-primary-light-9);
  font-size: 14px;
  line-height: 1.6;
}
.footer-actions { flex-wrap: wrap; justify-content: flex-end; row-gap: 8px; }
.footer-actions .el-button + .el-button { margin-left: 0; }
.correction-bar .el-button { flex-shrink: 0; }

.detail-hero {
  --accent: #1677a3;
  --accent-soft: #eaf6fb;
  position: relative;
  overflow: hidden;
  padding: 24px 30px 26px;
  border-bottom: 1px solid rgba(20, 64, 86, 0.08);
  background:
    radial-gradient(circle at 88% 8%, rgba(255, 255, 255, 0.9) 0 8%, transparent 9%),
    linear-gradient(135deg, #eef8fb 0%, #f8fbfc 55%, #eaf4f9 100%);
}

.detail-hero.tone-plant {
  --accent: #16704a;
  --accent-soft: #e8f6ef;
  background:
    radial-gradient(circle at 88% 8%, rgba(255, 255, 255, 0.88) 0 8%, transparent 9%),
    linear-gradient(135deg, #eaf7ef 0%, #f8fbf9 55%, #e8f4ee 100%);
}

.detail-hero.tone-animal {
  --accent: #2f6a92;
  --accent-soft: #e9f3fa;
}

.detail-hero.tone-environment {
  --accent: #087b78;
  --accent-soft: #e7f7f6;
  background:
    radial-gradient(circle at 88% 8%, rgba(255, 255, 255, 0.88) 0 8%, transparent 9%),
    linear-gradient(135deg, #e8f7f6 0%, #f7fbfb 55%, #e9f5f5 100%);
}

.hero-toolbar,
.hero-copy,
.hero-meta-grid,
.section-heading,
.section-heading-main,
.record-card__header,
.detail-footer,
.footer-actions,
.footer-hint,
.raw-data-title,
.raw-data-toolbar {
  display: flex;
  align-items: center;
}

.hero-toolbar {
  justify-content: space-between;
  margin-bottom: 18px;
}

.module-badge {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 7px 12px 7px 8px;
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.7);
  box-shadow: 0 4px 18px rgba(31, 61, 50, 0.06);
  color: var(--accent);
  font-size: 13px;
  font-weight: 700;
  backdrop-filter: blur(8px);
}

.module-emoji {
  display: grid;
  width: 26px;
  height: 26px;
  place-items: center;
  border-radius: 50%;
  background: var(--accent-soft);
  font-size: 16px;
}

.drawer-close {
  border-color: rgba(43, 67, 58, 0.1);
  background: rgba(255, 255, 255, 0.76);
  color: #53645d;
}

.hero-copy {
  gap: 28px;
  justify-content: space-between;
}

.hero-kicker {
  margin: 0 0 6px;
  color: var(--accent);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
}

.hero-copy h2 {
  margin: 0;
  color: #17342c;
  font-size: 24px;
  line-height: 1.35;
}

.hero-summary {
  margin: 9px 0 0;
  color: #6b7f78;
  font-size: 14px;
}

.status-card {
  display: flex;
  flex: 0 0 auto;
  gap: 11px;
  align-items: center;
  min-width: 132px;
  padding: 13px 16px;
  border: 1px solid #f4d79a;
  border-radius: 14px;
  background: rgba(255, 250, 237, 0.88);
  color: #bd7510;
}

.status-card > :first-child {
  font-size: 25px;
}

.status-card div {
  display: flex;
  flex-direction: column;
}

.status-card span {
  margin-bottom: 2px;
  color: #9f8b65;
  font-size: 11px;
}

.status-card strong {
  font-size: 15px;
}

.status-card.status-1 {
  border-color: #b9e2cb;
  background: rgba(238, 250, 243, 0.9);
  color: #16804d;
}

.status-card.status-2 {
  border-color: #f0c1bd;
  background: rgba(255, 243, 242, 0.9);
  color: #c44e47;
}

.hero-meta-grid {
  display: grid;
  grid-template-columns: 1.35fr 0.75fr 1fr;
  gap: 10px;
  margin-top: 22px;
}

.hero-meta-item {
  display: flex;
  gap: 10px;
  align-items: center;
  min-width: 0;
  padding: 12px 14px;
  border: 1px solid rgba(255, 255, 255, 0.82);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.58);
}

.hero-meta-item > :first-child {
  flex: 0 0 auto;
  color: var(--accent);
  font-size: 18px;
}

.hero-meta-item div {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.hero-meta-item span {
  color: #83918c;
  font-size: 11px;
}

.hero-meta-item strong {
  overflow: hidden;
  margin-top: 2px;
  color: #314840;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.detail-content {
  padding: 24px 28px 36px;
}

.detail-section {
  margin-bottom: 18px;
  padding: 22px;
  border: 1px solid #e5ebe8;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 8px 26px rgba(36, 64, 53, 0.045);
}

.section-heading {
  gap: 12px;
  margin-bottom: 18px;
}

.section-heading--between {
  justify-content: space-between;
}

.section-heading-main {
  gap: 12px;
}

.section-icon {
  display: grid;
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 11px;
  background: #edf7f3;
  color: #16704a;
  font-size: 19px;
}

.section-heading h3 {
  margin: 0;
  color: #243c34;
  font-size: 16px;
}

.section-heading p {
  margin: 4px 0 0;
  color: #95a19d;
  font-size: 12px;
}

.record-count {
  flex: 0 0 auto;
  padding: 5px 10px;
  border-radius: 999px;
  background: #f0f4f2;
  color: #667871;
  font-size: 12px;
  font-weight: 600;
}

.field-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.field-item {
  min-width: 0;
  padding: 12px 14px;
  border: 1px solid #e9eeec;
  border-radius: 11px;
  background: #fafcfb;
}

.field-item > span {
  display: block;
  margin-bottom: 6px;
  color: #8b9994;
  font-size: 11px;
}

.field-item > strong {
  display: block;
  overflow-wrap: anywhere;
  color: #263e36;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.45;
}

.field-item--wide {
  grid-column: span 2;
}

.field-item--empty > strong {
  color: #b5bfbb;
  font-weight: 400;
}

.record-stack,
.note-stack {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.record-card {
  overflow: hidden;
  border: 1px solid #e4ebe7;
  border-radius: 13px;
  background: #fcfdfd;
}

.record-card__header {
  gap: 11px;
  padding: 14px 16px;
  border-bottom: 1px solid #e9eeec;
  background: linear-gradient(90deg, #f0f8f4 0%, #fafcfb 100%);
}

.record-index {
  display: grid;
  width: 31px;
  height: 31px;
  place-items: center;
  border-radius: 9px;
  background: #16704a;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.record-card__header h4 {
  margin: 0;
  color: #274138;
  font-size: 14px;
}

.record-card__header p {
  margin: 3px 0 0;
  color: #8c9a95;
  font-size: 11px;
  font-style: italic;
}

.field-grid--compact {
  padding: 14px;
}

.field-grid--compact .field-item {
  background: #fff;
}

.primitive-value {
  padding: 16px;
  color: #40574f;
}

.note-card {
  padding: 16px 18px;
  border-left: 3px solid #63a989;
  border-radius: 0 11px 11px 0;
  background: #f5faf7;
}

.note-card span {
  color: #56806d;
  font-size: 11px;
  font-weight: 700;
}

.note-card p {
  margin: 7px 0 0;
  color: #30483f;
  font-size: 14px;
  line-height: 1.65;
  white-space: pre-wrap;
}

.attachment-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.attachment-card {
  display: flex;
  gap: 12px;
  align-items: center;
  min-width: 0;
  padding: 12px;
  border: 1px solid #e8eeeb;
  border-radius: 12px;
  background: #fafcfb;
}

.attachment-icon {
  display: grid;
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  place-items: center;
  border-radius: 10px;
  background: #eaf4f0;
  color: #27795a;
  font-size: 22px;
}

.attachment-icon--warning {
  background: #fff5e4;
  color: #ce8117;
}

.attachment-image {
  flex: 0 0 auto;
  width: 64px;
  height: 54px;
  border-radius: 9px;
}

.attachment-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.attachment-copy strong {
  color: #31483f;
  font-size: 13px;
}

.attachment-copy span,
.attachment-copy a {
  overflow: hidden;
  margin-top: 5px;
  color: #929f9a;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-copy a {
  color: #1971a3;
}

.attachment-replace {
  align-self: flex-start;
  height: auto;
  margin-top: 7px;
  padding: 0;
  font-size: 12px;
}

.replacement-dialog {
  display: flex;
  flex-direction: column;
  gap: 22px;
  align-items: center;
  padding: 4px 0 8px;
}

.replacement-notice {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  width: 100%;
  padding: 14px 16px;
  border: 1px solid #d9ebe3;
  border-radius: 12px;
  background: #f2faf6;
  color: #247453;
  box-sizing: border-box;
}

.replacement-notice > :first-child {
  flex: 0 0 auto;
  margin-top: 2px;
  font-size: 22px;
}

.replacement-notice strong {
  color: #285443;
  font-size: 14px;
}

.replacement-notice p {
  margin: 5px 0 0;
  color: #71837b;
  font-size: 12px;
  line-height: 1.55;
}

.review-result {
  padding: 16px 18px;
  border: 1px solid #bbe0ca;
  border-radius: 12px;
  background: #f0faf4;
}

.review-result--2 {
  border-color: #f0c8c4;
  background: #fff5f4;
}

.review-result strong {
  color: #197448;
}

.review-result--2 strong {
  color: #bf5149;
}

.review-result p {
  margin: 8px 0;
  color: #51675f;
  line-height: 1.6;
}

.review-result span {
  color: #93a09b;
  font-size: 12px;
}

.raw-data-collapse {
  overflow: hidden;
  border: 1px solid #e1e8e5;
  border-radius: 14px;
  background: #fff;
}

:deep(.raw-data-collapse .el-collapse-item__header) {
  height: 58px;
  padding: 0 18px;
  border-bottom: 0;
  background: #fafcfb;
}

:deep(.raw-data-collapse .el-collapse-item__wrap) {
  border-bottom: 0;
}

:deep(.raw-data-collapse .el-collapse-item__content) {
  padding: 0 16px 16px;
}

.raw-data-title {
  gap: 8px;
  color: #4d635b;
  font-size: 13px;
  font-weight: 600;
}

.raw-data-title small {
  color: #a0aca7;
  font-size: 11px;
  font-weight: 400;
}

.raw-data-toolbar {
  justify-content: space-between;
  margin-bottom: 8px;
  color: #8c9994;
  font-size: 11px;
}

.payload-box {
  max-height: 42vh;
  overflow: auto;
  margin: 0;
  padding: 16px;
  border: 1px solid #e3e9e6;
  border-radius: 10px;
  background: #18221f;
  color: #d9e9e1;
  font-size: 12px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-all;
}

.detail-footer {
  justify-content: space-between;
  min-height: 72px;
  padding: 12px 72px 12px 24px;
}

.footer-hint {
  gap: 8px;
  color: #81908a;
  font-size: 12px;
}

.footer-hint > :first-child {
  color: #4f9274;
  font-size: 17px;
}

.footer-actions {
  gap: 8px;
}

@media (max-width: 760px) {
  .detail-hero,
  .detail-content {
    padding-right: 18px;
    padding-left: 18px;
  }

  .hero-copy {
    align-items: flex-start;
    flex-direction: column;
  }

  .hero-meta-grid,
  .field-grid,
  .attachment-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .detail-footer {
    align-items: flex-end;
  }

  .footer-hint {
    max-width: 220px;
  }
}

@media (max-width: 520px) {
  .hero-meta-grid,
  .field-grid,
  .attachment-grid {
    grid-template-columns: 1fr;
  }

  .field-item--wide {
    grid-column: span 1;
  }

  .detail-section {
    padding: 17px;
  }

  .footer-hint {
    display: none;
  }

  .detail-footer {
    justify-content: flex-end;
    padding: 12px 68px 12px 14px;
  }
}
</style>
