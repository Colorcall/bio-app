<template>
  <Dialog 
    :title="dialogTitle" 
    v-model="dialogVisible" 
    width="980px" 
    draggable
    class="monitor-form-dialog"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="96px"
      v-loading="formLoading"
      class="plant-monitor-form"
    >
      <!-- 基础信息区块 -->
      <div class="form-section basic-info-section">
        <div class="section-title">
          <el-icon class="section-icon"><InfoFilled /></el-icon>
          基础信息
        </div>
        <div class="section-content">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="地点名称" prop="siteName">
                <el-input
                  v-model="formData.siteName"
                  placeholder="请输入地点名称"
                  :disabled="basicInfoLocked"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样地编号" prop="sampleCode">
                <el-input
                  v-model="formData.sampleCode"
                  :readonly="true"
                  placeholder="点击设置样地编号（支持自动生成或自定义）"
                  :disabled="basicInfoLocked"
                  class="sample-code-input"
                  style="width: 100%"
                  @click.stop.prevent="handleSampleCodeClick"
                  @focus="handleSampleCodeFocus"
                  @keydown.enter.prevent="handleSampleCodeClick"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="样地面积" prop="plotArea">
                <el-input
                  v-model="formData.plotArea"
                  placeholder="请输入样地面积（如：400m²）"
                  :disabled="basicInfoLocked"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样方编号" prop="quadratCode">
                <el-input
                  v-model="formData.quadratCode"
                  :readonly="true"
                  placeholder="点击设置样方编号（默认关联样地编号）"
                  :disabled="quadratCodeLocked"
                  class="sample-code-input"
                  style="width: 100%"
                  @click.stop.prevent="handleQuadratCodeClick"
                  @focus="handleQuadratCodeFocus"
                  @keydown.enter.prevent="handleQuadratCodeClick"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="样方长×宽" prop="quadratSize">
                <el-input
                  v-model="formData.quadratSize"
                  :placeholder="typeConfig?.type === 1 ? '如：20×20' : typeConfig?.type === 2 ? '如：10×10' : '如：1×1'"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="经度" prop="longitude">
                <el-input
                  v-model="formData.longitude"
                  placeholder="请输入经度"
                  :disabled="basicInfoLocked"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="纬度" prop="latitude">
                <el-input
                  v-model="formData.latitude"
                  placeholder="请输入纬度"
                  :disabled="basicInfoLocked"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="海拔(m)" prop="altitude">
                <el-input-number
                  v-model="formData.altitude"
                  placeholder="请输入海拔"
                  :min="0"
                  :controls="false"
                  :disabled="basicInfoLocked"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 调查信息区块 -->
      <div class="form-section survey-info-section">
        <div class="section-title">
          <el-icon class="section-icon"><User /></el-icon>
          调查信息
        </div>
        <div class="section-content">
          <el-row :gutter="16">
            <el-col :span="8">
              <el-form-item label="调查人员" prop="surveyPersonnel" required>
                <el-input
                  v-model="formData.surveyPersonnel"
                  placeholder="请输入调查人员姓名"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="调查日期" prop="monitorTime" required>
                <el-date-picker
                  v-model="formData.monitorTime"
                  type="date"
                  placeholder="选择调查日期"
                  format="YYYY-MM-DD"
                  style="width: 100%"
                  value-format="YYYY-MM-DD"
                />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="天气" prop="weather">
                <el-input
                  v-model="formData.weather"
                  placeholder="请输入天气情况"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- 样方照片区块 -->
      <div class="form-section upload-section">
        <div class="section-title">
          <el-icon class="section-icon"><Picture /></el-icon>
          样方照片
        </div>
        <div class="section-content">
          <div class="upload-area">
            <el-upload
              ref="uploadRef"
              :http-request="httpUpload"
              list-type="picture-card"
              :file-list="fileList"
              :on-remove="handleRemove"
              :on-preview="handlePreview"
              :before-upload="beforeUpload"
              multiple
              class="upload-component"
            >
              <el-icon class="upload-icon"><Plus /></el-icon>
              <div class="upload-text">点击上传</div>
            </el-upload>
            <el-dialog v-model="previewVisible" title="图片预览" width="80%">
              <img :src="previewImageUrl" alt="Preview Image" class="preview-image" />
            </el-dialog>
          </div>
        </div>
      </div>

      <!-- 物种信息区块 -->
      <div class="form-section species-section">
        <div class="section-title">
          <el-icon class="section-icon"><CollectionTag /></el-icon>
          {{ typeConfig?.name }}物种信息
          <div class="species-count">共 {{ speciesList.length }} 个物种</div>
        </div>
        
        <div class="section-content">
          <!-- 物种管理按钮组 -->
          <div class="species-toolbar">
            <el-button type="primary" @click="openAddSpeciesDialog">
              <el-icon><Plus /></el-icon>
              添加物种
            </el-button>
            <el-button v-if="false" type="success" @click="importSpeciesData">
              <el-icon><Upload /></el-icon>
              批量导入
            </el-button>
            <el-button v-if="false" type="info" @click="exportSpeciesData">
              <el-icon><Download /></el-icon>
              批量导出
            </el-button>
            <el-button type="warning" @click="clearAllSpecies">
              <el-icon><Delete /></el-icon>
              清空列表
            </el-button>
          </div>

          <!-- 物种列表表格 -->
          <el-table :data="speciesList" border stripe max-height="300" size="small" class="species-table">
            <el-table-column type="index" label="序号" width="60" align="center" />
            <el-table-column label="中文名" width="120">
              <template #default="{ row }">
                {{ row.plantNameCn || row.plant?.chineseName || '' }}
              </template>
            </el-table-column>
            <el-table-column label="拉丁名" width="150">
              <template #default="{ row }">
                {{ row.plantNameLat || row.plant?.latinName || '' }}
              </template>
            </el-table-column>
            <!-- 已按需求隐藏：科、属列 -->
            <!-- <el-table-column label="科" prop="plant.family" width="100" /> -->
            <!-- <el-table-column label="属" prop="plant.genus" width="100" /> -->
            
            <!-- 动态字段列 -->
            <el-table-column 
              v-for="field in tableFields"
              :key="field.key"
              :label="field.label" 
              :prop="field.key"
              width="120"
            >
              <template #default="scope">
                <el-input-number 
                  v-if="field.type === 'input-number'"
                  v-model="scope.row[field.key]" 
                  :min="field.min || 0" 
                  :max="field.max"
                  :controls="false"
                  size="small"
                  class="w-full"
                />
                <el-input
                  v-else-if="field.type === 'input'"
                  v-model="scope.row[field.key]"
                  :placeholder="field.placeholder"
                  size="small"
                />
              </template>
            </el-table-column>
            
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="scope">
                <el-button 
                  type="primary" 
                  size="small" 
                  @click="editSpecies(scope.$index)"
                  link
                >
                  修改
                </el-button>
                <el-button 
                  type="danger" 
                  size="small" 
                  @click="removeSpecies(scope.$index)"
                  link
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 备注信息区块 -->
      <div class="form-section remark-section">
        <div class="section-title">
          <el-icon class="section-icon"><EditPen /></el-icon>
          备注信息
        </div>
        <div class="section-content">
          <el-form-item label="备注" prop="remark">
            <el-input
              v-model="formData.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入备注信息"
            />
          </el-form-item>
        </div>
      </div>
    </el-form>

    <!-- 添加物种对话框 -->
    <el-dialog v-model="addSpeciesDialogVisible" title="添加物种" width="600px">
      <el-form :model="newSpecies" label-width="100px">
        <el-form-item label="直接填写">
          <el-checkbox v-model="addManualInput" @change="onToggleAddManual">直接填写物种</el-checkbox>
        </el-form-item>
        <el-form-item label="选择植物" v-if="!addManualInput" required>
          <el-select
            v-model="selectedPlantId"
            placeholder="搜索并选择植物"
            filterable
            remote
            :remote-method="searchPlants"
            :loading="plantSelectLoading"
            class="w-full"
            @change="handlePlantChange"
          >
            <el-option
              v-for="plant in plantOptions"
              :key="plant.id"
              :label="`${plant.chineseName} (${plant.latinName})`"
              :value="plant.id"
            />
          </el-select>
        </el-form-item>
        <template v-else>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="中文名">
                <el-input v-model="newSpecies.plant.chineseName" placeholder="请输入中文名" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="拉丁名" required>
                <el-input v-model="newSpecies.plant.latinName" placeholder="请输入拉丁名(必填)" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>
        
        <!-- 已按需求隐藏：添加物种对话框中的科、属显示行 -->
        <!--
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="科">
              <el-input v-model="newSpecies.plant.family" readonly class="readonly-input" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="属">
              <el-input v-model="newSpecies.plant.genus" readonly class="readonly-input" />
            </el-form-item>
          </el-col>
        </el-row>
        -->
        
        <!-- 动态字段 -->
        <template v-for="field in dialogFields" :key="field.key">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="field.label" :required="field.required">
                <el-input-number 
                  v-if="field.type === 'input-number'"
                  v-model="newSpecies[field.key]" 
                  :min="field.min || 0" 
                  :max="field.max"
                  :placeholder="field.placeholder"
                  class="w-full"
                />
                <el-input
                  v-else-if="field.type === 'input'"
                  v-model="newSpecies[field.key]"
                  :placeholder="field.placeholder"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </template>
        
        <!-- 照片名字段已移除：物种不需要传照片 -->
        
        <el-form-item label="备注">
          <el-input 
            v-model="newSpecies.remark" 
            type="textarea" 
            :rows="2" 
            placeholder="备注信息"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="addSpeciesDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="addSpecies">确定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 编辑物种对话框 -->
    <el-dialog v-model="editSpeciesDialogVisible" title="编辑物种" width="600px">
      <el-form :model="editingSpecies" label-width="100px">
        <el-form-item label="直接填写">
          <el-checkbox v-model="editManualInput" @change="onToggleEditManual">直接填写物种</el-checkbox>
        </el-form-item>
        <el-form-item label="选择植物" v-if="!editManualInput" required>
          <el-select
            v-model="editingSpecies.plant_id"
            placeholder="搜索并选择植物"
            filterable
            remote
            :remote-method="searchEditSpeciesPlants"
            :loading="editPlantSelectLoading"
            class="w-full"
            @change="handleEditPlantChange"
          >
            <el-option
              v-for="plant in editPlantOptions"
              :key="plant.id"
              :label="`${plant.chineseName} (${plant.latinName})`"
              :value="plant.id"
            />
        </el-select>
        </el-form-item>
        <template v-else>
          <!-- 增加空值保护：仅在 editingSpecies.plant 已初始化时渲染名称输入框，避免切换勾选瞬间访问 undefined -->
          <el-row v-if="editingSpecies && editingSpecies.plant" :gutter="20">
            <el-col :span="12">
              <el-form-item label="中文名">
                <el-input v-model="editingSpecies.plant.chineseName" placeholder="请输入中文名" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="拉丁名" required>
                <el-input v-model="editingSpecies.plant.latinName" placeholder="请输入拉丁名(必填)" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>
        
        <!-- 已按需求隐藏：编辑物种对话框中的科、属显示行 -->
        <!--
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="科">
              <el-input v-model="editingSpecies.plant.family" readonly class="readonly-input" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="属">
              <el-input v-model="editingSpecies.plant.genus" readonly class="readonly-input" />
            </el-form-item>
          </el-col>
        </el-row>
        -->
        
        <!-- 动态字段 -->
        <template v-for="field in dialogFields" :key="field.key">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item :label="field.label" :required="field.required">
                <el-input-number 
                  v-if="field.type === 'input-number'"
                  v-model="editingSpecies[field.key]" 
                  :min="field.min || 0" 
                  :max="field.max"
                  class="w-full"
                />
                <el-input
                  v-else-if="field.type === 'input'"
                  v-model="editingSpecies[field.key]"
                  :placeholder="field.placeholder"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </template>
        
        <!-- 照片名字段已移除：物种不需要传照片 -->
        
        <el-form-item label="备注">
          <el-input 
            v-model="editingSpecies.remark" 
            type="textarea" 
            :rows="2" 
            placeholder="备注信息"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cancelEditSpecies">取消</el-button>
          <el-button type="primary" @click="saveEditedSpecies">保存</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog
      v-model="siteCodeDialogVisible"
      :title="siteCodeDialogTitle"
      width="720px"
      append-to-body
      class="code-generator-dialog"
    >
      <div class="site-code-dialog">
        <div class="code-mode-switch">
          <div
            class="code-mode-tab"
            :class="{ active: siteCodeMode === 'auto' }"
            @click="handleSiteCodeModeChange('auto')"
          >自动生成</div>
          <div
            class="code-mode-tab"
            :class="{ active: siteCodeMode === 'custom' }"
            @click="handleSiteCodeModeChange('custom')"
          >自定义填写</div>
        </div>

        <template v-if="siteCodeMode === 'auto'">
          <div class="code-input-row">
            <div class="code-input-col">
              <label class="code-label">编号前缀</label>
              <el-input
                v-model="siteCodeDraftPrefix"
                maxlength="8"
                clearable
                placeholder="SLYD"
                @blur="handleSiteCodeDraftPrefixBlur"
              />
              <div class="code-hint">1-8位</div>
            </div>
            <div class="code-separator">-</div>
            <div class="code-input-col">
              <label class="code-label">序列号</label>
              <el-input
                v-model="siteCodeDraftSerial"
                placeholder="003"
                maxlength="10"
                @input="handleSiteCodeDraftSerialInput"
              />
              <div class="code-hint">1-10位数字</div>
            </div>
          </div>

          <div v-if="siteCodePreview" class="code-result-row">
            <label class="code-label">生成编号</label>
            <el-input
              v-model="siteCodeDraftGeneratedCode"
              placeholder="可直接修改"
            />
            <div class="code-hint">自动拼接，也可手动修改</div>
          </div>

          <el-checkbox v-model="siteCodeDraftUseDefault" class="code-save-checkbox">
            将当前编号前缀设为默认值
          </el-checkbox>
        </template>

        <template v-else>
          <div class="code-custom-row">
            <label class="code-label">自定义编号</label>
            <el-input
              v-model="siteCodeDraftCustomCode"
              maxlength="64"
              placeholder="请输入完整的样地编号"
            />
          </div>
        </template>
      </div>

      <template #footer>
        <div class="dialog-footer code-dialog-footer">
          <el-button @click="cancelSiteCodeDialog" class="cancel-btn">取消</el-button>
          <el-button type="success" :loading="siteCodeGenerating" @click="confirmSiteCodeDialog" class="confirm-btn">
            确认
          </el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog
      v-model="quadratCodeDialogVisible"
      :title="quadratCodeDialogTitle"
      width="720px"
      append-to-body
      class="code-generator-dialog"
    >
      <div class="site-code-dialog">
        <div class="code-mode-switch">
          <div
            class="code-mode-tab"
            :class="{ active: quadratCodeMode === 'auto' }"
            @click="quadratCodeMode = 'auto'"
          >自动生成</div>
          <div
            class="code-mode-tab"
            :class="{ active: quadratCodeMode === 'custom' }"
            @click="quadratCodeMode = 'custom'"
          >自定义填写</div>
        </div>

        <template v-if="quadratCodeMode === 'auto'">
          <div class="code-input-row">
            <div class="code-input-col">
              <label class="code-label">编号前缀</label>
              <el-input
                v-model="quadratCodeDraftPrefix"
                readonly
                maxlength="49"
                placeholder="继承样地编号"
                class="readonly-input"
              />
              <div class="code-hint">自动继承样地编号</div>
            </div>
            <div class="code-separator">-</div>
            <div class="code-input-col">
              <label class="code-label">序列号</label>
              <el-input
                v-model="quadratCodeDraftSerial"
                placeholder="001"
                maxlength="10"
                @input="handleQuadratCodeDraftSerialInput"
              />
              <div class="code-hint">1-10位数字</div>
            </div>
          </div>

          <div v-if="quadratCodePreview" class="code-result-row">
            <label class="code-label">生成编号</label>
            <el-input
              v-model="quadratCodeDraftGeneratedCode"
              placeholder="可直接修改"
            />
            <div class="code-hint">自动拼接，也可手动修改</div>
          </div>
        </template>

        <template v-else>
          <div class="code-custom-row">
            <label class="code-label">自定义编号</label>
            <el-input
              v-model="quadratCodeDraftCustomCode"
              maxlength="50"
              placeholder="请输入完整的样方编号"
            />
          </div>
        </template>
      </div>

      <template #footer>
        <div class="dialog-footer code-dialog-footer">
          <el-button @click="cancelQuadratCodeDialog" class="cancel-btn">取消</el-button>
          <el-button type="success" :loading="quadratCodeGenerating" @click="confirmQuadratCodeDialog" class="confirm-btn">
            确认
          </el-button>
        </div>
      </template>
    </el-dialog>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">
          确定
        </el-button>
      </div>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { ref, reactive, computed, watch, onMounted, nextTick } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadUserFile } from 'element-plus'
import { InfoFilled, User, Picture, CollectionTag, EditPen, Plus, Upload, Download, Delete } from '@element-plus/icons-vue'
import { Dialog } from '@/components/Dialog'
import * as UserApi from '@/api/system/user'
import * as PlantApi from '@/api/plant/bio/plant'
import * as SiteApi from '@/api/plant/site'
import * as QuadratApi from '@/api/plant/quadrat'
import * as TreeMonitorApi from '@/api/plant/monitor/tree'
import * as ShrubMonitorApi from '@/api/plant/monitor/shrub'
import * as HerbMonitorApi from '@/api/plant/monitor/herb'
import * as FileApi from '@/api/infra/file'
import { getMonitorTypeConfig, type MonitorTypeConfig } from './config/fieldConfig'

// 组件属性
interface Props {
  type: number // 监测类型：1-乔木层, 2-灌木层, 3-草本层
  requireSpecies?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  type: 1,
  requireSpecies: true
})

// 组件事件
const emit = defineEmits(['success'])

// 获取类型配置
const typeConfig = computed<MonitorTypeConfig | undefined>(() => {
  return getMonitorTypeConfig(props.type)
})

// 过滤后的字段集合（表格用：排除 photoName）
const tableFields = computed(() => (typeConfig.value?.fields || []).filter(f => f.key !== 'photoName'))

// 过滤后的字段集合（表单对话框用：排除 photoName 与 remark）
const dialogFields = computed(() => (typeConfig.value?.fields || []).filter(f => f.key !== 'photoName' && f.key !== 'remark'))

// 对话框相关
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formLoading = ref(false)
const siteCodeDialogVisible = ref(false)
const siteCodeDialogTitle = computed(() => `设置${typeConfig.value?.name || ''}样地编号`)
const siteCodeMode = ref<'auto' | 'custom'>('auto')
const siteCodeDialogTriggerLocked = ref(false)
const siteCodePrefix = ref('')
const siteCodeSerial = ref('')
const useDefaultSiteCodePrefix = ref(false)
const siteCodeGenerating = ref(false)
const generatedSiteCode = ref('')
const siteCodeDraftPrefix = ref('')
const siteCodeDraftSerial = ref('')
const siteCodeDraftGeneratedCode = ref('')
const siteCodeDraftCustomCode = ref('')
const siteCodeDraftUseDefault = ref(false)
const SITE_CODE_DEFAULT_PREFIX_KEY = 'plant_monitor_site_default_prefix_'
const siteCodeStorageKey = computed(() => `${SITE_CODE_DEFAULT_PREFIX_KEY}${props.type}`)
const siteCodePreview = computed(() => {
  if (siteCodeMode.value === 'custom') {
    return siteCodeDraftCustomCode.value.trim()
  }
  const prefix = siteCodeDraftPrefix.value.trim()
  const serial = siteCodeDraftSerial.value.trim()
  if (prefix && serial) {
    return `${prefix}-${serial}`
  }
  return ''
})
const quadratCodeDialogVisible = ref(false)
const quadratCodeDialogTitle = computed(() => `设置${typeConfig.value?.name || ''}样方编号`)
const quadratCodeMode = ref<'auto' | 'custom'>('auto')
const quadratCodeDialogTriggerLocked = ref(false)
const quadratCodePrefix = ref('')
const quadratCodeSerial = ref('')
const quadratCodeGenerating = ref(false)
const generatedQuadratCode = ref('')
const quadratCodeDraftPrefix = ref('')
const quadratCodeDraftSerial = ref('')
const quadratCodeDraftGeneratedCode = ref('')
const quadratCodeDraftCustomCode = ref('')
const quadratCodePreview = computed(() => {
  if (quadratCodeMode.value === 'custom') {
    return quadratCodeDraftCustomCode.value.trim()
  }
  const prefix = quadratCodeDraftPrefix.value.trim()
  const serial = quadratCodeDraftSerial.value.trim()
  if (prefix && serial) {
    return `${prefix}-${serial}`
  }
  return ''
})

// 表单模式和记录ID
const formType = ref('create')
const recordId = ref<number | undefined>()
const basicInfoLocked = ref(false)
const quadratCodeLocked = ref(false)
const presetSiteId = ref<number | undefined>()

type OpenPreset = {
  siteId?: number
  siteName?: string
  sampleCode?: string
  quadratCode?: string
  plotArea?: string
  longitude?: string | number
  latitude?: string | number
  altitude?: string | number
  lockBasicInfo?: boolean
  lockQuadratCode?: boolean
}

// 表单数据
type PlantMonitorFormData = {
  siteName: string
  sampleCode: string
  quadratCode: string
  quadratSize: string
  plotArea: string
  longitude: string
  latitude: string
  altitude?: number
  samplePhoto: string
  surveyPersonnel: string
  monitorTime: string
  weather: string
  remark: string
}

const formData = ref<PlantMonitorFormData>({
  siteName: '',
  sampleCode: '',
  quadratCode: '',
  quadratSize: '',
  plotArea: '',
  longitude: '',
  latitude: '',
  altitude: undefined,
  samplePhoto: '',
  surveyPersonnel: '',
  monitorTime: '',
  weather: '',
  remark: ''
})

// 表单验证规则
const formRules = reactive({
  surveyPersonnel: [{ required: true, message: '请输入调查人员姓名', trigger: 'blur' }],
  monitorTime: [{ required: true, message: '请选择调查日期', trigger: 'blur' }],
  siteName: [{ required: true, message: '请输入地点名称', trigger: 'blur' }],
  sampleCode: [{ required: true, message: '请输入样地编号', trigger: 'blur' }],
  quadratCode: [{ required: true, message: '请输入样方编号', trigger: 'blur' }]
})

const formRef = ref()

const normalizeToList = (val: any): any[] => {
  if (Array.isArray(val)) return val
  if (Array.isArray(val?.list)) return val.list
  if (Array.isArray(val?.data)) return val.data
  return []
}

const normalizeTextValue = (value: unknown) => {
  if (value === null || value === undefined) return ''
  return String(value)
}

const normalizeNumberValue = (value: unknown) => {
  if (value === null || value === undefined || value === '') return undefined
  const num = Number(value)
  return Number.isNaN(num) ? undefined : num
}

const validateSiteCodePrefix = (prefix: string) => /^[A-Za-z0-9]{1,8}$/.test(prefix.trim())
const validateSiteCodeSerial = (serial: string) => /^\d{1,10}$/.test(serial.trim())
const normalizeSiteCodeSerial = (serial: string) => serial.replace(/\D/g, '').slice(0, 10)
const validateQuadratCodePrefix = (prefix: string) => {
  const normalized = prefix.trim()
  return normalized.length > 0 && normalized.length < 50
}

const saveDefaultSiteCodePrefix = () => {
  if (typeof window === 'undefined') return
  if (useDefaultSiteCodePrefix.value && validateSiteCodePrefix(siteCodePrefix.value)) {
    window.localStorage.setItem(siteCodeStorageKey.value, siteCodePrefix.value.trim())
  } else {
    window.localStorage.removeItem(siteCodeStorageKey.value)
  }
}

const loadDefaultSiteCodePrefix = () => {
  if (typeof window === 'undefined') return
  const saved = window.localStorage.getItem(siteCodeStorageKey.value) || ''
  if (saved) {
    siteCodePrefix.value = saved
    useDefaultSiteCodePrefix.value = true
  } else {
    siteCodePrefix.value = ''
    useDefaultSiteCodePrefix.value = false
  }
}

const syncSiteCodeAssistant = (sampleCode?: string) => {
  generatedSiteCode.value = ''
  siteCodeSerial.value = ''
  const value = (sampleCode || '').trim()
  const match = value.match(/^([A-Za-z0-9]{1,8})-(\d{1,10})$/)
  if (match) {
    siteCodePrefix.value = match[1]
    siteCodeSerial.value = match[2]
    generatedSiteCode.value = value
  }
}

const syncQuadratCodeAssistant = (quadratCode?: string) => {
  generatedQuadratCode.value = ''
  quadratCodeSerial.value = ''
  const value = (quadratCode || '').trim()
  const match = value.match(/^(.+)-(\d{1,10})$/)
  if (match) {
    quadratCodePrefix.value = match[1]
    quadratCodeSerial.value = match[2]
    generatedQuadratCode.value = value
    return
  }
  quadratCodePrefix.value = formData.value.sampleCode.trim()
}

const clearQuadratCodeIfDerivedFromSample = (sampleCode?: string) => {
  const normalizedSampleCode = (sampleCode || '').trim()
  if (!normalizedSampleCode) {
    return
  }
  const currentQuadratCode = formData.value.quadratCode.trim()
  if (!currentQuadratCode.startsWith(`${normalizedSampleCode}-`)) {
    return
  }
  formData.value.quadratCode = ''
  syncQuadratCodeAssistant('')
}

const generateSiteCode = async (silent = false) => {
  const prefix = siteCodeDraftPrefix.value.trim()
  if (!validateSiteCodePrefix(prefix)) {
    ElMessage.warning('编号前缀仅支持 1~8 位字母或数字')
    return
  }
  const placeName = formData.value.siteName.trim()
  if (!placeName) {
    ElMessage.warning('请先输入地点名称')
    return
  }
  siteCodeGenerating.value = true
  try {
    const data = await SiteApi.getNextSiteCode(prefix, props.type, placeName)
    siteCodeDraftPrefix.value = data.prefix
    siteCodeDraftSerial.value = data.serial
    siteCodeDraftGeneratedCode.value = data.fullCode
    if (!silent) {
      ElMessage.success(`已生成样地编号：${data.fullCode}`)
    }
  } catch (error) {
    console.error('生成样地编号失败:', error)
    ElMessage.error('生成样地编号失败')
  } finally {
    siteCodeGenerating.value = false
  }
}

const generateQuadratCode = async (silent = false) => {
  const prefix = quadratCodeDraftPrefix.value.trim()
  if (!validateQuadratCodePrefix(prefix)) {
    ElMessage.warning('请先设置样地编号')
    return
  }
  quadratCodeGenerating.value = true
  try {
    const data = await QuadratApi.getNextQuadratCode(prefix, props.type)
    quadratCodeDraftPrefix.value = data.prefix
    quadratCodeDraftSerial.value = data.serial
    quadratCodeDraftGeneratedCode.value = data.fullCode
    if (!silent) {
      ElMessage.success(`已生成样方编号：${data.fullCode}`)
    }
  } catch (error) {
    console.error('生成样方编号失败:', error)
    ElMessage.error('生成样方编号失败')
  } finally {
    quadratCodeGenerating.value = false
  }
}

const handleSiteCodeDraftSerialInput = (value: string) => {
  const normalized = normalizeSiteCodeSerial(value || '')
  if (siteCodeDraftSerial.value !== normalized) {
    siteCodeDraftSerial.value = normalized
  }
  if (siteCodeMode.value !== 'auto') {
    return
  }
  const prefix = siteCodeDraftPrefix.value.trim()
  siteCodeDraftGeneratedCode.value =
    validateSiteCodePrefix(prefix) && validateSiteCodeSerial(normalized) ? `${prefix}-${normalized}` : ''
}

const handleQuadratCodeDraftSerialInput = (value: string) => {
  const normalized = normalizeSiteCodeSerial(value || '')
  if (quadratCodeDraftSerial.value !== normalized) {
    quadratCodeDraftSerial.value = normalized
  }
  if (quadratCodeMode.value !== 'auto') {
    return
  }
  const prefix = quadratCodeDraftPrefix.value.trim()
  quadratCodeDraftGeneratedCode.value =
    validateQuadratCodePrefix(prefix) && validateSiteCodeSerial(normalized) ? `${prefix}-${normalized}` : ''
}

watch([siteCodeDraftPrefix, siteCodeDraftSerial], ([prefix, serial]) => {
  if (siteCodeMode.value !== 'auto') return
  const p = (prefix || '').trim()
  const s = (serial || '').trim()
  if (p && s) {
    siteCodeDraftGeneratedCode.value = `${p}-${s}`
  } else {
    siteCodeDraftGeneratedCode.value = ''
  }
})

watch([quadratCodeDraftPrefix, quadratCodeDraftSerial], ([prefix, serial]) => {
  if (quadratCodeMode.value !== 'auto') return
  const p = (prefix || '').trim()
  const s = (serial || '').trim()
  if (p && s) {
    quadratCodeDraftGeneratedCode.value = `${p}-${s}`
  } else {
    quadratCodeDraftGeneratedCode.value = ''
  }
})

const handleSiteCodeModeChange = async (mode: 'auto' | 'custom') => {
  if (mode === 'auto') {
    siteCodeDraftCustomCode.value = ''
    if (validateSiteCodePrefix(siteCodeDraftPrefix.value)) {
      await generateSiteCode(true)
    } else {
      siteCodeDraftSerial.value = ''
      siteCodeDraftGeneratedCode.value = ''
    }
    return
  }
  siteCodeDraftSerial.value = ''
  siteCodeDraftGeneratedCode.value = ''
  if (!siteCodeDraftCustomCode.value.trim()) {
    siteCodeDraftCustomCode.value = formData.value.sampleCode || ''
  }
}

const handleSiteCodeDraftPrefixBlur = async () => {
  if (siteCodeMode.value !== 'auto') return
  if (!validateSiteCodePrefix(siteCodeDraftPrefix.value)) {
    siteCodeDraftSerial.value = ''
    siteCodeDraftGeneratedCode.value = ''
    if (siteCodeDraftUseDefault.value) {
      siteCodeDraftUseDefault.value = false
    }
    return
  }
  await generateSiteCode(true)
}

const lockSiteCodeDialogTrigger = () => {
  siteCodeDialogTriggerLocked.value = true
  window.setTimeout(() => {
    siteCodeDialogTriggerLocked.value = false
  }, 200)
}

const openSiteCodeDialog = async () => {
  if (basicInfoLocked.value || siteCodeDialogVisible.value || siteCodeDialogTriggerLocked.value) {
    return
  }
  loadDefaultSiteCodePrefix()
  siteCodeDialogVisible.value = true
  siteCodeDraftUseDefault.value = useDefaultSiteCodePrefix.value

  const currentCode = (formData.value.sampleCode || '').trim()
  const matched = currentCode.match(/^([A-Za-z0-9]{1,8})-(\d{1,10})$/)
  if (matched) {
    if (formType.value === 'update') {
      siteCodeMode.value = 'custom'
      siteCodeDraftPrefix.value = matched[1]
      siteCodeDraftSerial.value = matched[2]
      siteCodeDraftGeneratedCode.value = currentCode
      siteCodeDraftCustomCode.value = currentCode
      return
    }
    siteCodeMode.value = 'auto'
    siteCodeDraftPrefix.value = matched[1]
    siteCodeDraftCustomCode.value = ''
    await generateSiteCode(true)
    return
  }

  if (currentCode) {
    siteCodeMode.value = 'custom'
    siteCodeDraftPrefix.value = siteCodePrefix.value || ''
    siteCodeDraftSerial.value = ''
    siteCodeDraftGeneratedCode.value = ''
    siteCodeDraftCustomCode.value = currentCode
    return
  }

  siteCodeMode.value = 'auto'
  siteCodeDraftPrefix.value = siteCodePrefix.value || ''
  siteCodeDraftCustomCode.value = ''
  if (validateSiteCodePrefix(siteCodeDraftPrefix.value)) {
    await generateSiteCode(true)
  } else {
    siteCodeDraftSerial.value = ''
    siteCodeDraftGeneratedCode.value = ''
  }
}

const lockQuadratCodeDialogTrigger = () => {
  quadratCodeDialogTriggerLocked.value = true
  window.setTimeout(() => {
    quadratCodeDialogTriggerLocked.value = false
  }, 200)
}

const openQuadratCodeDialog = async () => {
  if (quadratCodeLocked.value || quadratCodeDialogVisible.value || quadratCodeDialogTriggerLocked.value) {
    return
  }
  const sampleCode = formData.value.sampleCode.trim()
  if (!sampleCode) {
    ElMessage.warning('请先设置样地编号')
    return
  }
  quadratCodeDialogVisible.value = true
  quadratCodeDraftPrefix.value = sampleCode

  const currentCode = (formData.value.quadratCode || '').trim()
  if (currentCode) {
    quadratCodeMode.value = 'custom'
    const matched = currentCode.match(/^(.+)-(\d{1,10})$/)
    quadratCodeDraftSerial.value = matched ? matched[2] : ''
    quadratCodeDraftGeneratedCode.value = currentCode
    quadratCodeDraftCustomCode.value = currentCode
    return
  }

  quadratCodeMode.value = 'auto'
  quadratCodeDraftSerial.value = ''
  quadratCodeDraftGeneratedCode.value = ''
  quadratCodeDraftCustomCode.value = ''
  await generateQuadratCode(true)
}

const handleSampleCodeClick = () => {
  if (basicInfoLocked.value) {
    return
  }
  void openSiteCodeDialog()
}

const handleSampleCodeFocus = () => {
  if (basicInfoLocked.value || siteCodeDialogTriggerLocked.value) {
    return
  }
  void openSiteCodeDialog()
}

const handleQuadratCodeClick = () => {
  if (quadratCodeLocked.value) {
    return
  }
  void openQuadratCodeDialog()
}

const handleQuadratCodeFocus = () => {
  if (quadratCodeLocked.value || quadratCodeDialogTriggerLocked.value) {
    return
  }
  void openQuadratCodeDialog()
}

const cancelSiteCodeDialog = () => {
  lockSiteCodeDialogTrigger()
  siteCodeDialogVisible.value = false
  nextTick(() => {
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
  })
}

const cancelQuadratCodeDialog = () => {
  lockQuadratCodeDialogTrigger()
  quadratCodeDialogVisible.value = false
  nextTick(() => {
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
  })
}

const confirmSiteCodeDialog = async () => {
  if (siteCodeMode.value === 'auto') {
    const finalCode = siteCodeDraftGeneratedCode.value.trim()
    if (!finalCode) {
      ElMessage.warning('请先输入编号前缀和序列号生成编号')
      return
    }
    const previousSampleCode = formData.value.sampleCode
    formData.value.sampleCode = finalCode
    siteCodePrefix.value = siteCodeDraftPrefix.value.trim()
    siteCodeSerial.value = siteCodeDraftSerial.value.trim()
    generatedSiteCode.value = finalCode
    clearQuadratCodeIfDerivedFromSample(previousSampleCode)
    useDefaultSiteCodePrefix.value = siteCodeDraftUseDefault.value
    saveDefaultSiteCodePrefix()
    lockSiteCodeDialogTrigger()
    siteCodeDialogVisible.value = false
    await nextTick()
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
    return
  }

  const customCode = siteCodeDraftCustomCode.value.trim()
  if (!customCode) {
    ElMessage.warning('请输入自定义样地编号')
    return
  }
  const previousSampleCode = formData.value.sampleCode
  formData.value.sampleCode = customCode
  syncSiteCodeAssistant(customCode)
  clearQuadratCodeIfDerivedFromSample(previousSampleCode)
  lockSiteCodeDialogTrigger()
  siteCodeDialogVisible.value = false
  await nextTick()
  const activeElement = document.activeElement as HTMLElement | null
  activeElement?.blur?.()
}

const confirmQuadratCodeDialog = async () => {
  if (quadratCodeMode.value === 'auto') {
    const finalCode = quadratCodeDraftGeneratedCode.value.trim()
    if (!finalCode) {
      ElMessage.warning('请先输入序列号生成编号')
      return
    }
    if (finalCode.length > 50) {
      ElMessage.warning('样方编号长度不能超过 50 位')
      return
    }
    formData.value.quadratCode = finalCode
    syncQuadratCodeAssistant(finalCode)
    lockQuadratCodeDialogTrigger()
    quadratCodeDialogVisible.value = false
    await nextTick()
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
    return
  }

  const customCode = quadratCodeDraftCustomCode.value.trim()
  if (!customCode) {
    ElMessage.warning('请输入自定义样方编号')
    return
  }
  if (customCode.length > 50) {
    ElMessage.warning('样方编号长度不能超过 50 位')
    return
  }
  formData.value.quadratCode = customCode
  syncQuadratCodeAssistant(customCode)
  lockQuadratCodeDialogTrigger()
  quadratCodeDialogVisible.value = false
  await nextTick()
  const activeElement = document.activeElement as HTMLElement | null
  activeElement?.blur?.()
}

const initSiteCodeAssistantForCreate = async () => {
  loadDefaultSiteCodePrefix()
  if (formData.value.sampleCode) {
    syncSiteCodeAssistant(formData.value.sampleCode)
    return
  }
  siteCodeSerial.value = ''
  generatedSiteCode.value = ''
}

const initQuadratCodeAssistantForCreate = async () => {
  if (formData.value.quadratCode) {
    syncQuadratCodeAssistant(formData.value.quadratCode)
    return
  }
  quadratCodePrefix.value = formData.value.sampleCode.trim()
  quadratCodeSerial.value = ''
  generatedQuadratCode.value = ''
}

// 用户选项 (保留用于物种管理功能)
const userOptions = ref<UserApi.UserVO[]>([])

// 物种列表
interface SpeciesItem {
  plant_id: number
  plant: {
    id: number
    chineseName: string
    latinName: string
    family: string
    genus: string
  }
  [key: string]: any // 动态字段
}

const speciesList = ref<SpeciesItem[]>([])

// 文件上传 — 走 axios 实例（FileApi），自动处理 baseURL / token / 租户头，无跨域问题
const httpUpload = async (options: any) => {
  const fd = new FormData()
  fd.append('file', options.file)
  try {
    const res = await FileApi.updateFile(fd)
    // FileApi.updateFile 返回的 res 已经是 CommonResult.data（即 url 字符串）
    const url = typeof res === 'string' ? res : (res as any)?.data || (res as any)?.url
    if (url) {
      // 给 el-upload 文件对象设置 url，便于预览
      if (options.file) {
        ;(options as any).onSuccess?.({ data: url })
      }
      formData.value.samplePhoto = url
      ElMessage.success('上传成功')
    } else {
      ;(options as any).onError?.(new Error('上传成功但未返回有效的图片地址'))
      ElMessage.warning('上传成功但未返回有效的图片地址')
    }
  } catch (err: any) {
    ;(options as any).onError?.(err)
    ElMessage.error('上传失败: ' + (err?.message || '未知错误'))
  }
}
const fileList = ref<UploadUserFile[]>([])
// 图片URL列表已移除，使用 formData.samplePhoto 作为封面
const previewVisible = ref(false)
const previewImageUrl = ref('')

// 添加物种对话框
const addSpeciesDialogVisible = ref(false)
const newSpecies = ref<SpeciesItem>({
  plant_id: 0,
  plant: {
    id: 0,
    chineseName: '',
    latinName: '',
    family: '',
    genus: ''
  }
})

// 添加对话框：是否直接填写物种
const addManualInput = ref(false)

// 编辑物种对话框
const editSpeciesDialogVisible = ref(false)
const editingSpecies = ref<SpeciesItem>({
  plant_id: 0,
  plant: {
    id: 0,
    chineseName: '',
    latinName: '',
    family: '',
    genus: ''
  }
})
const editingIndex = ref(-1)
// 编辑对话框：是否直接填写物种
const editManualInput = ref(false)

// 植物选择
const plantOptions = ref<PlantApi.PlantVO[]>([])
const editPlantOptions = ref<PlantApi.PlantVO[]>([])
const selectedPlantId = ref<number>()
const plantSelectLoading = ref(false)
const editPlantSelectLoading = ref(false)

// 初始化用户选项
const initUserOptions = async () => {
  try {
    const users = await UserApi.getSimpleUserList()
    userOptions.value = users || []
  } catch (error) {
    console.error('获取用户列表失败:', error)
  }
}

// 初始化新物种对象
const initNewSpecies = (): SpeciesItem => {
  const species: SpeciesItem = {
    plant_id: 0,
    plant: {
      id: 0,
      chineseName: '',
      latinName: '',
      family: '',
      genus: ''
    }
  }

  // 根据类型初始化动态字段
  typeConfig.value?.fields?.forEach(field => {
    if (field.type === 'input-number') {
      species[field.key] = 0
    } else {
      species[field.key] = ''
    }
  })

  return species
}

// 搜索植物
const searchPlants = async (query: string) => {
  if (!query) {
    plantOptions.value = []
    return
  }
  
  plantSelectLoading.value = true
  try {
    const data = await PlantApi.getPlantListByNameApi(query)
    plantOptions.value = data || []
  } catch (error) {
    console.error('搜索植物失败:', error)
  } finally {
    plantSelectLoading.value = false
  }
}

// 搜索编辑物种植物
const searchEditSpeciesPlants = async (query: string) => {
  if (!query) {
    editPlantOptions.value = []
    return
  }
  
  editPlantSelectLoading.value = true
  try {
    const data = await PlantApi.getPlantListByNameApi(query)
    editPlantOptions.value = data || []
  } catch (error) {
    console.error('搜索植物失败:', error)
  } finally {
    editPlantSelectLoading.value = false
  }
}

// 处理植物选择变化
const handlePlantChange = (plantId: number) => {
  const plant = plantOptions.value.find(p => p.id === plantId)
  if (plant) {
    newSpecies.value.plant_id = plant.id
    newSpecies.value.plant = {
      id: plant.id,
      chineseName: plant.chineseName,
      latinName: plant.latinName,
      family: plant.family,
      genus: plant.genus
    }
    // 顶层名称同步，确保表格即时显示
    ;(newSpecies.value as any).plantNameCn = plant.chineseName
    ;(newSpecies.value as any).plantNameLat = plant.latinName
  }
}

// 处理编辑植物选择变化
const handleEditPlantChange = (plantId: number) => {
  const plant = editPlantOptions.value.find(p => p.id === plantId)
  if (plant) {
    editingSpecies.value.plant_id = plant.id
    editingSpecies.value.plant = {
      id: plant.id,
      chineseName: plant.chineseName,
      latinName: plant.latinName,
      family: plant.family,
      genus: plant.genus
    }
    // 顶层名称同步，确保表格即时显示
    ;(editingSpecies.value as any).plantNameCn = plant.chineseName
    ;(editingSpecies.value as any).plantNameLat = plant.latinName
  }
}

// 在“直接填写物种”与“选择植物”两种模式之间切换（添加对话框）
const onToggleAddManual = (val: boolean) => {
  if (val) {
    // 切到手动：清空选择结果，仅保留输入框
    selectedPlantId.value = undefined
    newSpecies.value.plant_id = 0
    newSpecies.value.plant = {
      id: 0,
      chineseName: '',
      latinName: '',
      family: '',
      genus: ''
    }
  } else {
    // 切回选择：清空手动名称
    newSpecies.value.plant.chineseName = ''
    newSpecies.value.plant.latinName = ''
  }
}

// 在“直接填写物种”与“选择植物”两种模式之间切换（编辑对话框）
const onToggleEditManual = (val: boolean) => {
  const anyEditing = editingSpecies.value as any

  if (val) {
    // 切到手动：
    // 1) 记录当前库植物信息，便于之后切回选择模式恢复
    if (!anyEditing._originPlantId && (editingSpecies.value.plant_id || anyEditing.plantId || editingSpecies.value.plant?.id)) {
      anyEditing._originPlantId = editingSpecies.value.plant_id || anyEditing.plantId || editingSpecies.value.plant?.id || 0
      anyEditing._originPlantNameCn = anyEditing.plantNameCn || anyEditing.chineseName || editingSpecies.value.plant?.chineseName || ''
      anyEditing._originPlantNameLat = anyEditing.plantNameLat || anyEditing.latinName || editingSpecies.value.plant?.latinName || ''
    }

    // 2) 移除 plant_id，进入手动模式，但保留当前名称供编辑
    editingSpecies.value.plant_id = 0
    if (!editingSpecies.value.plant) {
      editingSpecies.value.plant = {
        id: 0,
        chineseName: anyEditing.plantNameCn || anyEditing.chineseName || anyEditing._originPlantNameCn || '',
        latinName: anyEditing.plantNameLat || anyEditing.latinName || anyEditing._originPlantNameLat || '',
        family: '',
        genus: ''
      }
    }
  } else {
    // 切回选择模式：
    if (anyEditing._originPlantId) {
      // 有原始库植物：恢复原始选择
      editingSpecies.value.plant_id = anyEditing._originPlantId
      editingSpecies.value.plant = {
        id: anyEditing._originPlantId,
        chineseName: anyEditing._originPlantNameCn || anyEditing.plantNameCn || '',
        latinName: anyEditing._originPlantNameLat || anyEditing.plantNameLat || '',
        family: '',
        genus: ''
      }

      // 同步下拉选项，确保 el-select 显示“中文名 (拉丁名)”
      const labelCn = editingSpecies.value.plant.chineseName
      const labelLat = editingSpecies.value.plant.latinName
      editPlantOptions.value = [
        {
          id: editingSpecies.value.plant_id,
          chineseName: labelCn || labelLat,
          latinName: labelLat,
          family: '',
          genus: ''
        } as PlantApi.PlantVO
      ]
    } else {
      // 原本就是手动物种：清空 plant，仅保留“搜索并选择植物”入口
      editingSpecies.value.plant_id = 0
      editingSpecies.value.plant = { id: 0, chineseName: '', latinName: '', family: '', genus: '' }
      editPlantOptions.value = []
    }
  }
}

// 打开添加物种对话框
const openAddSpeciesDialog = () => {
  newSpecies.value = initNewSpecies()
  selectedPlantId.value = undefined
  plantOptions.value = []
  addManualInput.value = false
  addSpeciesDialogVisible.value = true
}

// 添加物种
const addSpecies = () => {
  // 两种路径：有 plant_id 或 手动填写
  if (!newSpecies.value.plant_id) {
    // 手动：拉丁名必填
    if (!newSpecies.value.plant.latinName || !newSpecies.value.plant.latinName.trim()) {
      ElMessage.warning('未选择植物时，拉丁名必填')
      return
    }
    // 可选：避免重复（按拉丁名判断）
    const dupManual = speciesList.value.find(item => !item.plant_id && (item.plant?.latinName || '').trim() === newSpecies.value.plant.latinName.trim())
    if (dupManual) {
      ElMessage.warning('该拉丁名的物种已在列表中')
      return
    }
  } else {
    // 选择：避免相同 plant_id 重复
    const exists = speciesList.value.find(item => item.plant_id === newSpecies.value.plant_id)
    if (exists) {
      ElMessage.warning('该物种已存在')
      return
    }
  }

  // 扁平化名称字段，便于表格立即显示
  const added = { ...newSpecies.value } as any
  added.plantNameCn = added.plantNameCn ?? added.plant?.chineseName ?? ''
  added.plantNameLat = added.plantNameLat ?? added.plant?.latinName ?? ''
  speciesList.value.push(added)
  addSpeciesDialogVisible.value = false
  ElMessage.success('添加物种成功')
}

// 编辑物种
const editSpecies = (index: number) => {
  editingIndex.value = index
  editingSpecies.value = { ...speciesList.value[index] } as any
  editPlantOptions.value = []

  const anyEditing = editingSpecies.value as any
  // 统一兜底：无论库物种还是手动物种，先确保有一个 plant 对象，避免模板访问 undefined
  if (!editingSpecies.value.plant) {
    const plantNameCn = anyEditing.plantNameCn || anyEditing.chineseName || ''
    const plantNameLat = anyEditing.plantNameLat || anyEditing.latinName || ''
    const plantId = anyEditing.plantId || editingSpecies.value.plant_id || 0
    editingSpecies.value.plant = {
      id: plantId,
      chineseName: plantNameCn,
      latinName: plantNameLat,
      family: '',
      genus: ''
    }
  }

  // 兼容后端返回的 plantId / plantName 字段，判断是否已选择过植物
  const hasPlantId = !!(
    editingSpecies.value.plant_id ||
    anyEditing.plantId ||
    editingSpecies.value.plant?.id
  )

  editManualInput.value = !hasPlantId

  if (editManualInput.value) {
    // 手动编辑模式：确保 editingSpecies.plant 不为 undefined，避免模板访问时报错
    if (!editingSpecies.value.plant) {
      const plantNameCn = anyEditing.plantNameCn || anyEditing.chineseName || ''
      const plantNameLat = anyEditing.plantNameLat || anyEditing.latinName || ''
      editingSpecies.value.plant = {
        id: anyEditing.plantId || editingSpecies.value.plant_id || 0,
        chineseName: plantNameCn,
        latinName: plantNameLat,
        family: '',
        genus: ''
      }
    }
  } else {
    // 选择植物模式：如果只有 plantId，则回填到 plant_id，保证下拉框初始选中正确
    if (!editingSpecies.value.plant_id && anyEditing.plantId) {
      editingSpecies.value.plant_id = anyEditing.plantId
    }

    // 构造下拉框初始选项，显示“中文名 (拉丁名)”而不是纯数字 ID
    const labelCn = anyEditing.plantNameCn || anyEditing.chineseName || editingSpecies.value.plant?.chineseName || ''
    const labelLat = anyEditing.plantNameLat || anyEditing.latinName || editingSpecies.value.plant?.latinName || ''
    if (editingSpecies.value.plant_id && (labelCn || labelLat)) {
      editPlantOptions.value = [
        {
          id: editingSpecies.value.plant_id,
          chineseName: labelCn || labelLat,
          latinName: labelLat,
          family: '',
          genus: ''
        } as PlantApi.PlantVO
      ]
    }
  }

  editSpeciesDialogVisible.value = true
}

// 保存编辑的物种
const saveEditedSpecies = () => {
  if (!editingSpecies.value.plant_id) {
    // 手动编辑：拉丁名必填
    if (!editingSpecies.value.plant.latinName || !editingSpecies.value.plant.latinName.trim()) {
      ElMessage.warning('未选择植物时，拉丁名必填')
      return
    }
    // 不与其它手动项重复（按拉丁名判重）
    const dupManual = speciesList.value.find((item, idx) => !item.plant_id && (item.plant?.latinName || '').trim() === editingSpecies.value.plant.latinName.trim() && idx !== editingIndex.value)
    if (dupManual) {
      ElMessage.warning('该拉丁名的物种已在列表中')
      return
    }
  } else {
    // 选择：避免与其他相同 plant_id 重复
    const exists = speciesList.value.find((item, index) => 
      item.plant_id === editingSpecies.value.plant_id && index !== editingIndex.value
    )
    if (exists) {
      ElMessage.warning('该物种已存在')
      return
    }
  }

  // 扁平化名称字段，便于表格立即显示
  const edited = { ...editingSpecies.value } as any
  // 始终以对话框中的 plant 中文名/拉丁名为主，确保修改后列表立即更新
  edited.plantNameCn = edited.plant?.chineseName ?? edited.plantNameCn ?? ''
  edited.plantNameLat = edited.plant?.latinName ?? edited.plantNameLat ?? ''
  speciesList.value[editingIndex.value] = edited
  editSpeciesDialogVisible.value = false
  ElMessage.success('编辑物种成功')
}

// 取消编辑物种
const cancelEditSpecies = () => {
  editSpeciesDialogVisible.value = false
}

// 删除物种
const removeSpecies = async (index: number) => {
  try {
    await ElMessageBox.confirm('确定要删除这个物种吗?', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    speciesList.value.splice(index, 1)
    ElMessage.success('删除成功')
  } catch {
    // 用户取消
  }
}

// 清空所有物种
const clearAllSpecies = async () => {
  try {
    await ElMessageBox.confirm('确定要清空所有物种吗?', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    speciesList.value = []
    ElMessage.success('清空成功')
  } catch {
    // 用户取消
  }
}

// 批量导入物种
const importSpeciesData = () => {
  ElMessage.info('导入功能开发中...')
}

// 批量导出物种
const exportSpeciesData = () => {
  if (speciesList.value.length === 0) {
    ElMessage.warning('没有可导出的数据')
    return
  }
  ElMessage.info('导出功能开发中...')
}

// 图片上传相关
const beforeUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('上传图片大小不能超过 5MB!')
    return false
  }
  return true
}

// handleUploadSuccess 不再需要（httpUpload 内部已处理），保留空函数防止模板残留引用
const handleUploadSuccess = (_response: any, _file?: any) => { /* noop */ }

const handleRemove = (file: any) => {
  // 如果移除的是当前封面图，则尝试用剩余第一张作为封面，否则清空
  const url = file?.url || file?.response?.data || file?.response?.data?.url
  if (url && formData.value.samplePhoto === url) {
    const remain = (fileList.value as any[]).filter(f => (f.url || f.response?.data || f.response?.data?.url) !== url)
    formData.value.samplePhoto = remain.length > 0 ? (remain[0].url || remain[0]?.response?.data || remain[0]?.response?.data?.url) : ''
  }
}

const handlePreview = (file: any) => {
  previewImageUrl.value = file.url
  previewVisible.value = true
}

// 表单提交
const submitForm = async () => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
    
    // 验证物种数据
    if (props.requireSpecies && speciesList.value.length === 0) {
      ElMessage.warning('请至少添加一个物种')
      return
    }

    // 验证调查人员
    if (!formData.value.surveyPersonnel.trim()) {
      ElMessage.warning('请输入调查人员姓名')
      return
    }

    formLoading.value = true
    
    // 构建提交数据
    // 后端必填字段：monitorUser（监测人员）、monitorTime（LocalDateTime）
    const mt = formData.value.monitorTime
    const normalizedMonitorTime = mt && String(mt) !== '0'
      ? (String(mt).length === 10
          ? `${String(mt)} 00:00:00`
          : String(mt))
      : ''

    const submitData = {
      type: props.type,
      siteId: presetSiteId.value,
      // 顶层不再附带 siteId/quadratId/plantId，按后端方案B主表直存，物种走 speciesData
      monitorTime: normalizedMonitorTime,
      monitorUser: formData.value.surveyPersonnel, // 映射到后端顶层字段
      weather: formData.value.weather, // 顶层同步天气，后端直接读取
      samplePhoto: formData.value.samplePhoto,
      // 主表基础信息（顶层传输）
      placeName: formData.value.siteName,
      placeCode: formData.value.sampleCode,
      quadratCode: formData.value.quadratCode,
      quadratSize: formData.value.quadratSize,
      plotArea: formData.value.plotArea,
      longitude: formData.value.longitude,
      latitude: formData.value.latitude,
      altitude: formData.value.altitude,
      speciesData: speciesList.value.map((s: any) => ({
        // 行ID：用于后端差异更新（保留/修改/删除）
        id: s.id ?? s.speciesId ?? undefined,
        // 后端需要的植物标识与名称
        plantId: s.plant_id ?? s.plantId ?? s.plant?.id ?? null,
        plantNameCn: s.plantNameCn ?? s.plant?.chineseName ?? s.chineseName ?? '',
        plantNameLat: s.plantNameLat ?? s.plant?.latinName ?? s.latinName ?? '',

        // 乔木层字段
        count: s.count ?? undefined,
        dbh: s.dbh ?? undefined,
        height: s.height ?? undefined,
        branchHeight: s.branchHeight ?? undefined,
        crownLength: s.crownLength ?? undefined,
        crownWidth: s.crownWidth ?? undefined,

        // 灌木层字段
        clusterCount: s.clusterCount ?? undefined,
        maxBaseDiameter: s.maxBaseDiameter ?? undefined,
        avgBaseDiameter: s.avgBaseDiameter ?? undefined,
        maxHeight: s.maxHeight ?? undefined,
        avgHeight: s.avgHeight ?? undefined,

        // 草本层字段
        density: s.density ?? undefined,
        coverage: s.coverage ?? undefined,
        abundance: s.abundance ?? undefined,

        // 通用
        phenology: s.phenology ?? '',
        remark: s.remark ?? ''
      })),
      remark: formData.value.remark
    }

    // 调试日志：确认提交的数据结构
    console.log('[PlantMonitorForm] 提交数据:', {
      type: submitData.type,
      speciesDataLength: submitData.speciesData?.length || 0,
      speciesData: submitData.speciesData
    })

    // 调用后端API
    if (formType.value === 'create') {
      // 创建记录
      if (props.type === 1) {
        // 乔木层
        await TreeMonitorApi.createTreeMonitorRecordApi(submitData)
      } else if (props.type === 2) {
        // 灌木层
        await ShrubMonitorApi.createShrubMonitorRecordApi(submitData)
      } else if (props.type === 3) {
        // 草本层
        await HerbMonitorApi.createHerbMonitorRecordApi(submitData)
      }
    } else {
      // 更新记录
      ;(submitData as any).id = recordId.value
      if (props.type === 1) {
        // 乔木层
        await TreeMonitorApi.updateTreeMonitorRecordApi(submitData)
      } else if (props.type === 2) {
        // 灌木层
        await ShrubMonitorApi.updateShrubMonitorRecordApi(submitData)
      } else if (props.type === 3) {
        // 草本层
        await HerbMonitorApi.updateHerbMonitorRecordApi(submitData)
      }
    }
    
    ElMessage.success('提交成功')
    // 向父组件回传更新后的关键信息，便于主列表立即局部刷新
    emit('success', { id: recordId.value, type: props.type, monitorTime: normalizedMonitorTime })
    dialogVisible.value = false
    
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage.error('提交失败')
  } finally {
    formLoading.value = false
  }
}

// 重置表单
const resetForm = () => {
  presetSiteId.value = undefined
  basicInfoLocked.value = false
  quadratCodeLocked.value = false
  siteCodeDialogVisible.value = false
  siteCodeDialogTriggerLocked.value = false
  siteCodeMode.value = 'auto'
  siteCodePrefix.value = ''
  siteCodeSerial.value = ''
  useDefaultSiteCodePrefix.value = false
  siteCodeGenerating.value = false
  generatedSiteCode.value = ''
  siteCodeDraftPrefix.value = ''
  siteCodeDraftSerial.value = ''
  siteCodeDraftGeneratedCode.value = ''
  siteCodeDraftCustomCode.value = ''
  siteCodeDraftUseDefault.value = false
  quadratCodeDialogVisible.value = false
  quadratCodeDialogTriggerLocked.value = false
  quadratCodeMode.value = 'auto'
  quadratCodePrefix.value = ''
  quadratCodeSerial.value = ''
  quadratCodeGenerating.value = false
  generatedQuadratCode.value = ''
  quadratCodeDraftPrefix.value = ''
  quadratCodeDraftSerial.value = ''
  quadratCodeDraftGeneratedCode.value = ''
  quadratCodeDraftCustomCode.value = ''
  formData.value = {
    siteName: '',
    sampleCode: '',
    quadratCode: '',
    quadratSize: '',
    plotArea: '',
    longitude: '',
    latitude: '',
    altitude: undefined,
    samplePhoto: '',
    surveyPersonnel: '',
    monitorTime: '',
    weather: '',
    remark: ''
  }
  speciesList.value = []
  fileList.value = []
  
  if (formRef.value) {
    formRef.value.resetFields()
  }
}

const applyPreset = (preset?: OpenPreset) => {
  if (!preset) return
  presetSiteId.value = preset.siteId
  if (preset.siteName !== undefined) {
    formData.value.siteName = preset.siteName
  }
  if (preset.sampleCode !== undefined) {
    formData.value.sampleCode = preset.sampleCode
    syncSiteCodeAssistant(preset.sampleCode)
  }
  if (preset.quadratCode !== undefined) {
    formData.value.quadratCode = preset.quadratCode
    syncQuadratCodeAssistant(preset.quadratCode)
  }
  if (preset.plotArea !== undefined) {
    formData.value.plotArea = normalizeTextValue(preset.plotArea)
  }
  if (preset.longitude !== undefined) {
    formData.value.longitude = normalizeTextValue(preset.longitude)
  }
  if (preset.latitude !== undefined) {
    formData.value.latitude = normalizeTextValue(preset.latitude)
  }
  if (preset.altitude !== undefined) {
    formData.value.altitude = normalizeNumberValue(preset.altitude)
  }
  basicInfoLocked.value = !!preset.lockBasicInfo
  quadratCodeLocked.value = !!preset.lockQuadratCode
}

// 打开表单
const open = (type: string, id?: number, preset?: OpenPreset) => {
  resetForm()
  formType.value = type
  recordId.value = id
  dialogTitle.value = type === 'create' ? `新增${typeConfig.value?.name}监测记录` : `编辑${typeConfig.value?.name}监测记录`
  dialogVisible.value = true

  if (type === 'update' && preset) {
    applyPreset(preset)
  }

  if (type === 'create') {
    applyPreset(preset)
    void initSiteCodeAssistantForCreate()
    void initQuadratCodeAssistantForCreate()
  }

  if (type === 'update' && id) {
    // 获取数据并填充表单（使用详情接口，含 speciesData）
    formLoading.value = true
    ;(async () => {
      try {
        let detail: any
        if (props.type === 1) {
          detail = await (TreeMonitorApi as any).getTreeMonitorRecordDetailApi(id)
        } else if (props.type === 2) {
          detail = await (ShrubMonitorApi as any).getShrubMonitorRecordDetailApi(id)
        } else {
          detail = await (HerbMonitorApi as any).getHerbMonitorRecordDetailApi(id)
        }

        // 绑定主表字段（优先用主表字段，兼容可能存在的别名）
        formData.value.siteName = detail?.placeName || detail?.siteName || ''
        formData.value.sampleCode = detail?.placeCode || detail?.sampleCode || ''
        syncSiteCodeAssistant(formData.value.sampleCode)
        formData.value.quadratCode = detail?.quadratCode || ''
        syncQuadratCodeAssistant(formData.value.quadratCode)
        formData.value.quadratSize = detail?.quadratSize || ''
        formData.value.plotArea = detail?.plotArea || ''
        formData.value.longitude = detail?.longitude || ''
        formData.value.latitude = detail?.latitude || ''
        // 高度为数字型，避免 InputNumber 报 string→number 警告
        formData.value.altitude = detail?.altitude !== undefined && detail?.altitude !== null
          ? (isNaN(Number(detail.altitude)) ? undefined : Number(detail.altitude))
          : undefined
        formData.value.surveyPersonnel = detail?.monitorUser || detail?.surveyPersonnel || ''
        const mt = detail?.monitorTime
        if (mt === 0 || mt === '0' || mt === null || mt === undefined) {
          formData.value.monitorTime = ''
        } else if (typeof mt === 'number') {
          const ms = mt > 1e12 ? mt : mt * 1000
          formData.value.monitorTime = dayjs(ms).format('YYYY-MM-DD')
        } else if (typeof mt === 'string') {
          const s = mt.trim()
          if (/^\d{13}$/.test(s)) {
            formData.value.monitorTime = dayjs(Number(s)).format('YYYY-MM-DD')
          } else if (/^\d{10}$/.test(s)) {
            formData.value.monitorTime = dayjs(Number(s) * 1000).format('YYYY-MM-DD')
          } else if (s.length >= 10) {
            formData.value.monitorTime = s.slice(0, 10)
          } else {
            formData.value.monitorTime = ''
          }
        } else {
          formData.value.monitorTime = ''
        }
        formData.value.weather = detail?.weather || ''
        formData.value.remark = detail?.remark || ''

        // 绑定物种列表（直接使用详情返回的 speciesData，包含每行 id）
        // 为避免列缺失导致不显示，按类型补齐默认字段
        let rawSpecies = Array.isArray(detail?.speciesData) ? detail.speciesData : []
        // 若详情未返回 speciesData（旧数据），尝试从 monitorData 解析回显，确保编辑时能看见原有物种
        if (!rawSpecies.length) {
          try {
            const md = typeof detail?.monitorData === 'string' ? JSON.parse(detail.monitorData) : (detail?.monitorData || null)
            const mdList = md && (Array.isArray(md.speciesData) ? md.speciesData : (Array.isArray(md.species) ? md.species : []))
            rawSpecies = Array.isArray(mdList) ? mdList : []
          } catch (e) {
            console.warn('[PlantMonitorForm] 回显兼容：monitorData 解析失败', e)
          }
        }
        const normalize = (it: any) => ({ ...it })
        if (props.type === 1) {
          const defaults = { id: undefined, plantId: undefined, plantNameCn: '', plantNameLat: '', count: undefined, dbh: undefined, height: undefined, branchHeight: undefined, crownLength: undefined, crownWidth: undefined, phenology: '', remark: '' }
          speciesList.value = rawSpecies.map((it: any) => ({ ...defaults, ...normalize(it) }))
        } else if (props.type === 2) {
          const defaults = { id: undefined, plantId: undefined, plantNameCn: '', plantNameLat: '', clusterCount: undefined, maxBaseDiameter: undefined, avgBaseDiameter: undefined, coverage: undefined, maxHeight: undefined, avgHeight: undefined, phenology: '', remark: '' }
          speciesList.value = rawSpecies.map((it: any) => ({ ...defaults, ...normalize(it) }))
        } else {
          const defaults = { id: undefined, plantId: undefined, plantNameCn: '', plantNameLat: '', density: undefined, coverage: undefined, abundance: undefined, maxHeight: undefined, avgHeight: undefined, phenology: '', remark: '' }
          speciesList.value = rawSpecies.map((it: any) => ({ ...defaults, ...normalize(it) }))
        }

        // 调试输出，便于定位为空问题
        if (process.env.NODE_ENV !== 'production') {
          console.group('[PlantMonitorForm] detail for edit')
          console.log('type=', props.type, 'id=', id)
          console.log('detail keys=', Object.keys(detail || {}))
          console.log('speciesData size=', rawSpecies.length)
          console.log('speciesList bound size=', speciesList.value.length)
          console.groupEnd()
        }

        // 绑定样方封面图
        if (detail?.samplePhoto) {
          formData.value.samplePhoto = detail.samplePhoto
          fileList.value = [{
            name: 'cover',
            url: detail.samplePhoto,
            status: 'success',
            uid: Date.now()
          } as any]
        }
      } catch (error) {
        console.error('加载编辑数据失败:', error)
        ElMessage.error('加载数据失败')
      } finally {
        formLoading.value = false
      }
    })()
  }
}

// 监听类型变化
watch(() => props.type, () => {
  // 类型变化时重置表单
  if (dialogVisible.value) {
    resetForm()
  }
})

// 暴露方法
defineExpose({ open })

// 初始化
onMounted(() => {
  initUserOptions()
})
</script>

<style lang="scss" scoped>
.monitor-form-dialog {
  .plant-monitor-form {
    .form-section {
      margin-bottom: 16px;
      border: 1px solid var(--app-border);
      border-radius: var(--app-radius-sm);
      background: var(--app-surface);
      box-shadow: var(--app-shadow-sm);

      --section-accent: var(--el-color-primary);

      .section-title {
        display: flex;
        align-items: center;
        padding: 10px 12px;
        background: var(--el-fill-color-light);
        border-bottom: 1px solid var(--app-border);
        border-left: 3px solid var(--section-accent);
        color: var(--app-text);
        font-weight: 500;
        font-size: 13px;

        .section-icon {
          margin-right: 6px;
          font-size: 14px;
          color: var(--section-accent);
        }

        .species-count {
          margin-left: auto;
          font-size: 12px;
          color: var(--app-text-muted);
        }
      }

      .section-content {
        padding: 12px 16px;
        
        .el-form-item {
          margin-bottom: 12px;
          
          :deep(.el-form-item__label) {
            font-size: 12px;
            color: var(--app-text-secondary);
            font-weight: 500;
            white-space: nowrap;
          }
          
          :deep(.el-input__wrapper) {
            border-radius: 4px;
          }
          
          :deep(.el-select .el-input__wrapper) {
            border-radius: 4px;
          }
        }
      }

      &.basic-info-section .section-title {
        --section-accent: var(--el-color-primary);
      }

      &.survey-info-section .section-title {
        --section-accent: var(--el-color-success);
      }

      &.upload-section .section-title {
        --section-accent: var(--el-color-warning);
      }

      &.species-section .section-title {
        --section-accent: var(--el-color-danger);
      }
    }

    .species-toolbar {
      display: flex;
      gap: 8px;
      margin-bottom: 16px;
    }

    .species-table {
      border-radius: 6px;
      overflow: hidden;
    }

    .upload-area {
      .upload-component {
        :deep(.el-upload--picture-card) {
          width: 100px;
          height: 100px;
          border-radius: 6px;
          background: var(--el-fill-color-light);
        }

        .upload-icon {
          font-size: 28px;
          color: #8c939d;
        }

        .upload-text {
          margin-top: 8px;
          color: #8c939d;
          font-size: 12px;
        }
      }

      .preview-image {
        width: 100%;
        height: auto;
      }
    }
  }

  .dialog-footer {
    display: flex;
    justify-content: flex-end;
    gap: 12px;
  }
}
</style>

<style lang="scss">
.code-generator-dialog {
  .el-dialog__header {
    margin: 0;
    padding: 20px 24px 16px;
    border-bottom: 1px solid #f0f0f0;
  }

  .el-dialog__title {
    font-size: 16px;
    font-weight: 600;
    color: #1f2937;
  }

  .el-dialog__body {
    padding: 24px;
  }

  .el-dialog__footer {
    padding: 0 24px 20px;
  }

  .site-code-dialog {
    .code-mode-switch {
      display: flex;
      gap: 0;
      margin-bottom: 24px;
      border: 1px solid #dcdfe6;
      border-radius: 6px;
      overflow: hidden;

      .code-mode-tab {
        flex: 1;
        text-align: center;
        padding: 10px 0;
        font-size: 14px;
        color: #606266;
        cursor: pointer;
        transition: all 0.2s ease;
        background: #fff;
        user-select: none;

        &:not(:last-child) {
          border-right: 1px solid #dcdfe6;
        }

        &.active {
          background: #67c23a;
          color: #fff;
          font-weight: 500;
        }

        &:not(.active):hover {
          background: #f5f7fa;
        }
      }
    }

    .code-input-row {
      display: flex;
      flex-direction: row;
      flex-wrap: nowrap;
      align-items: flex-start;
      gap: 20px;
      margin-bottom: 24px;
    }

    .code-input-col {
      flex: 1 1 0%;
      min-width: 0;
    }

    .code-label {
      display: block;
      color: #333;
      font-size: 14px;
      font-weight: 500;
      margin-bottom: 12px;
    }

    .code-hint {
      margin-top: 8px;
      color: #999;
      font-size: 12px;
    }

    .code-result-row {
      margin-bottom: 20px;
      padding: 16px;
      background: #f6ffed;
      border: 1px solid #b7eb8f;
      border-radius: 6px;
    }

    .code-custom-row {
      margin-bottom: 20px;
    }

    .code-separator {
      flex-shrink: 0;
      padding-top: 32px;
      color: #999;
      font-size: 18px;
      font-weight: 400;
      line-height: 40px;
    }

    .el-input__wrapper {
      min-height: 44px;
      border-radius: 4px;
    }

    .el-input__inner {
      font-size: 16px;
      font-weight: 400;
      color: #333;
    }

    .code-save-checkbox {
      margin-top: 4px;
      color: #333;
      font-size: 14px;

      .el-checkbox__label {
        color: #333;
        font-weight: 400;
      }
    }
  }

  .readonly-input {
    .el-input__wrapper {
      background-color: #f8fafc !important;
    }

    .el-input__inner {
      color: #64748b;
      cursor: not-allowed;
    }
  }

  .code-dialog-footer {
    display: flex;
    justify-content: flex-end;
    gap: 12px;

    .cancel-btn {
      min-width: 80px;
      height: 36px;
      border-radius: 4px;
      border-color: #dcdfe6;
      color: #606266;
      font-size: 14px;

      &:hover {
        border-color: #c0c4cc;
        background-color: #f5f7fa;
      }
    }

    .confirm-btn {
      min-width: 80px;
      height: 36px;
      border-radius: 4px;
      border: none;
      background-color: #67c23a;
      color: #fff;
      font-size: 14px;

      &:hover {
        background-color: #85ce61;
      }

      &:active {
        background-color: #5daf34;
      }
    }
  }
}
</style>
