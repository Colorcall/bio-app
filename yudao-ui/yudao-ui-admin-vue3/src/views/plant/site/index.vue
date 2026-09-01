<template>
  <div class="app-container">
    <ContentWrap>
      <!-- ====== 顶部标题 + 操作栏 ====== -->
      <div class="page-header">
        <div class="page-header-main">
          <h2 class="page-title">样地管理</h2>
          <p class="page-subtitle">植物监测系统 - 样地信息维护、类型管理与监测记录入口</p>
        </div>
      </div>

      <!-- ====== 筛选栏 ====== -->
      <div class="filter-bar">
        <div class="filter-panel-title">
          <div class="filter-panel-heading">快速筛选</div>
          <div class="filter-panel-desc">支持按地点名称、样方编号与监测类型快速定位样地</div>
        </div>
        <div class="filter-panel-body">
          <el-input
            v-model="siteQuery.name"
            placeholder="搜索地点名称"
            clearable
            prefix-icon="ep:search"
            class="filter-input"
            @keyup.enter="handleSiteQuery"
            @clear="handleSiteQuery"
          />
          <el-input
            v-model="siteQuery.code"
            placeholder="搜索样方编号"
            clearable
            prefix-icon="ep:key"
            class="filter-input"
            @keyup.enter="handleSiteQuery"
            @clear="handleSiteQuery"
          />
          <el-select
            v-model="siteQuery.type"
            placeholder="全部类型"
            clearable
            class="filter-select"
            @change="handleSiteQuery"
          >
            <el-option :value="1" label="乔木层" />
            <el-option :value="2" label="灌木层" />
            <el-option :value="3" label="草本层" />
          </el-select>
          <div class="filter-actions">
            <el-button type="primary" class="filter-btn is-search" @click="handleSiteQuery">
              <Icon icon="ep:search" class="mr-5px" />搜索
            </el-button>
            <el-button class="filter-btn" @click="resetSiteQuery">
              <Icon icon="ep:refresh-right" class="mr-5px" />重置
            </el-button>
          </div>
        </div>
      </div>

      <!-- ====== 数据表格 ====== -->
      <div class="table-panel">
        <div class="table-panel-header">
          <div class="table-panel-heading">
            <div>
              <div class="table-panel-title">样地列表</div>
            </div>
            <div class="table-panel-summary">共 {{ siteTotal }} 条记录</div>
          </div>
          <div class="table-toolbar-actions">
            <el-button type="primary" class="table-toolbar-btn is-primary" @click="openSiteForm('create')" v-hasPermi="['plant:monitor-site:create']">
              <Icon icon="ep:plus" class="mr-5px" />新建样地
            </el-button>
            <el-button class="table-toolbar-btn" @click="openFixDialog" v-hasPermi="['plant:monitor-record:update']">
              <Icon icon="ep:tools" class="mr-5px" />修复记录
            </el-button>
            <el-button class="table-toolbar-btn" @click="openSiteExportDialog" :loading="siteExportLoading" v-hasPermi="['plant:monitor-site:export']">
              <Icon icon="ep:download" class="mr-5px" />导出数据
            </el-button>
            <el-button
              v-if="multipleSelection.length > 0"
              type="danger"
              class="table-toolbar-btn"
              @click="handleSiteBatchDelete"
              v-hasPermi="['plant:monitor-site:delete']"
            >
              <Icon icon="ep:delete" class="mr-5px" />批量删除 ({{ multipleSelection.length }})
            </el-button>
          </div>
        </div>
        <el-table
          v-loading="siteLoading"
          :data="siteList"
          class="data-table"
          stripe
          border
          :header-cell-style="{ background: '#f8fafc', color: '#475569', fontWeight: '700', textAlign: 'center' }"
          @selection-change="handleSiteSelectionChange"
        >
        <el-table-column type="selection" width="50" align="center" fixed="left" />
        <el-table-column label="序号" type="index" width="60" align="center" fixed="left" />
        <el-table-column label="地点名称" min-width="190" align="center">
          <template #default="{ row }">
            <div class="name-cell is-centered">
              <span class="name-main">{{ row.placeName || row.name || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="样地编号" width="200" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="site-code-badge" style="display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:176px;text-align:center;">{{ row.placeCode || row.code || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="监测类型" width="150" align="center">
          <template #default="{ row }">
            <span v-if="row.type" class="type-badge" :class="`is-type-${row.type}`">
              {{ TYPE_LABELS[row.type] || row.type }}
            </span>
            <span v-else class="na-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="涉及样方数" width="118" align="center">
          <template #default="{ row }">
            <span class="quadrat-count-pill">{{ row.quadratCount ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="样地面积" min-width="120" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.plotArea || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="经度" min-width="140" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.longitudeText || row.longitude || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="纬度" min-width="140" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.latitudeText || row.latitude || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="海拔(m)" min-width="100" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.altitudeText || row.altitude || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最近调查日期" min-width="130" align="center">
          <template #default="{ row }">
            <span>{{ getSiteMonitorDate(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最近调查人员" min-width="130" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.monitorUser || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="天气" min-width="90" align="center" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.weather || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="380" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button
                type="primary"
                size="small"
                @click.stop="openDrawer(row, 'view')"
              >样地详情</el-button>
              <el-button
                type="success"
                size="small"
                @click.stop="openRecordCreateForSite(row)"
                v-hasPermi="['plant:monitor-record:create']"
              >创建样方</el-button>
              <el-button
                type="warning"
                size="small"
                @click.stop="openDrawer(row, 'edit')"
                v-hasPermi="['plant:monitor-site:update']"
              >编辑</el-button>
              <el-button
                type="danger"
                size="small"
                @click.stop="handleSiteDelete(row.id)"
                v-hasPermi="['plant:monitor-site:delete']"
              >删除</el-button>
            </div>
          </template>
        </el-table-column>
        </el-table>

        <div class="pagination-shell">
          <Pagination
            :total="siteTotal"
            v-model:page="siteQuery.pageNo"
            v-model:limit="siteQuery.pageSize"
            @pagination="getSiteList"
            class="mt-12px"
          />
        </div>
      </div>
    </ContentWrap>

    <!-- ========== 样地表单弹窗 ========== -->
    <Dialog v-model="siteFormVisible" :title="siteFormTitle" width="760">
      <el-form ref="siteFormRef" :model="siteForm" :rules="siteFormRules" label-width="100px">
        <el-form-item label="监测类型" prop="type">
          <el-select v-model="siteForm.type" class="!w-full" placeholder="请选择监测类型" :disabled="siteFormTypeDisabled">
            <el-option :value="1" label="乔木层" />
            <el-option :value="2" label="灌木层" />
            <el-option :value="3" label="草本层" />
          </el-select>
          <div v-if="siteFormTypeDisabled" class="text-12px text-gray-400 mt-4px">该样地已有监测记录，不允许修改类型</div>
        </el-form-item>
        <el-form-item label="地点名称" prop="placeName">
          <el-input v-model="siteForm.placeName" placeholder="请输入地点名称" />
        </el-form-item>
        <el-form-item label="样地编号" prop="placeCode">
          <el-input
            v-model="siteForm.placeCode"
            :readonly="true"
            placeholder="点击设置样地编号（支持自动生成或自定义）"
            class="sample-code-input"
            @click.stop.prevent="handleSitePlaceCodeClick"
            @focus="handleSitePlaceCodeFocus"
            @keydown.enter.prevent="handleSitePlaceCodeClick"
          />
        </el-form-item>
        <el-form-item label="样地面积" prop="plotArea">
          <el-input v-model="siteForm.plotArea" placeholder="请输入样地面积（如：400m²）" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="经度" prop="longitude">
              <el-input
                v-model="siteForm.longitude"
                placeholder="请输入经度"
                inputmode="decimal"
                class="!w-full"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="纬度" prop="latitude">
              <el-input
                v-model="siteForm.latitude"
                placeholder="请输入纬度"
                inputmode="decimal"
                class="!w-full"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="海拔(m)" prop="altitude">
              <el-input-number
                v-model="siteForm.altitude"
                :min="0"
                :controls="false"
                class="!w-full"
                placeholder="请输入海拔"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="siteFormType === 'update'" label="描述" prop="description">
          <el-input v-model="siteForm.description" type="textarea" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="siteFormVisible = false">取 消</el-button>
        <el-button type="primary" :loading="siteFormLoading" @click="submitSiteForm(false)">
          {{ siteFormType === 'create' ? '保存样地' : '保存' }}
        </el-button>
        <el-button
          v-if="siteFormType === 'create'"
          type="success"
          :loading="siteFormLoading"
          @click="submitSiteForm(true)"
        >
          下一步创建样方
        </el-button>
      </template>
    </Dialog>

    <el-dialog
      v-model="siteFormCodeDialogVisible"
      :title="siteFormCodeDialogTitle"
      width="720px"
      append-to-body
      class="code-generator-dialog"
    >
      <div class="site-code-dialog">
        <div class="code-mode-switch">
          <div
            class="code-mode-tab"
            :class="{ active: siteFormCodeMode === 'auto' }"
            @click="handleSiteFormCodeModeChange('auto')"
          >自动生成</div>
          <div
            class="code-mode-tab"
            :class="{ active: siteFormCodeMode === 'custom' }"
            @click="handleSiteFormCodeModeChange('custom')"
          >自定义填写</div>
        </div>

        <template v-if="siteFormCodeMode === 'auto'">
          <div class="code-input-row">
            <div class="code-input-col">
              <label class="code-label">编号前缀</label>
              <el-input
                v-model="siteFormCodeDraftPrefix"
                maxlength="8"
                clearable
                placeholder="SLYD"
                @blur="handleSiteFormCodeDraftPrefixBlur"
              />
              <div class="code-hint">1-8位</div>
            </div>
            <div class="code-separator">-</div>
            <div class="code-input-col">
              <label class="code-label">序列号</label>
              <el-input
                v-model="siteFormCodeDraftSerial"
                placeholder="003"
                maxlength="10"
                @input="handleSiteFormCodeDraftSerialInput"
              />
              <div class="code-hint">1-10位数字</div>
            </div>
          </div>

          <div v-if="siteFormCodePreview" class="code-result-row">
            <label class="code-label">生成编号</label>
            <el-input
              v-model="siteFormCodeDraftGeneratedCode"
              placeholder="可直接修改"
            />
            <div class="code-hint">自动拼接，也可手动修改</div>
          </div>

          <el-checkbox v-model="siteFormCodeDraftUseDefault" class="code-save-checkbox">
            将当前编号前缀设为默认值
          </el-checkbox>
        </template>

        <template v-else>
          <div class="code-custom-row">
            <label class="code-label">自定义编号</label>
            <el-input
              v-model="siteFormCodeDraftCustomCode"
              maxlength="50"
              placeholder="请输入完整的样地编号"
            />
          </div>
        </template>
      </div>

      <template #footer>
        <div class="dialog-footer code-dialog-footer">
          <el-button @click="cancelSiteFormCodeDialog" class="cancel-btn">取消</el-button>
          <el-button type="success" :loading="siteFormCodeGenerating" @click="confirmSiteFormCodeDialog" class="confirm-btn">
            确认
          </el-button>
        </div>
      </template>
    </el-dialog>

    <Dialog v-model="fixDialogVisible" title="修复未绑定监测记录" width="520">
      <el-form :model="fixForm" label-width="110px">
        <el-form-item label="监测类型">
          <el-select v-model="fixForm.type" clearable placeholder="全部类型" class="!w-full">
            <el-option :value="1" label="乔木层" />
            <el-option :value="2" label="灌木层" />
            <el-option :value="3" label="草本层" />
          </el-select>
        </el-form-item>
        <el-form-item label="最多修复条数">
          <el-input-number v-model="fixForm.limit" :min="1" :max="5000" :controls="false" class="!w-full" />
        </el-form-item>
        <el-form-item label="仅统计不落库">
          <el-switch v-model="fixForm.dryRun" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="fixDialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="fixLoading" @click="submitFix">执 行</el-button>
      </template>
    </Dialog>

    <Dialog v-model="siteExportDialogVisible" title="导出数据" width="620">
      <div class="site-export-dialog">
        <div class="site-export-intro">
          <div class="site-export-intro-badge">Export Center</div>
          <div class="site-export-intro-title">选择导出内容与范围</div>
          <div class="site-export-intro-desc">你可以导出样地清单，也可以将多个样地下的监测记录一次性导出，并按监测类型自动拆分工作表。</div>
        </div>

        <el-form label-width="0" class="site-export-form">
          <div class="site-export-section">
            <div class="site-export-section-title">导出内容</div>
            <div class="site-export-choice-grid is-mode">
              <label class="site-export-choice-card" :class="{ 'is-active': siteExportForm.mode === 'site' }">
                <input v-model="siteExportForm.mode" type="radio" class="site-export-choice-input" value="site" @change="handleSiteExportModeChange('site')" />
                <div class="site-export-choice-icon">📄</div>
                <div class="site-export-choice-main">
                  <div class="site-export-choice-title">样地清单</div>
                  <div class="site-export-choice-desc">导出首页看到的样地基础信息，适合台账留存与名单整理。</div>
                </div>
              </label>
              <label class="site-export-choice-card" :class="{ 'is-active': siteExportForm.mode === 'record' }">
                <input v-model="siteExportForm.mode" type="radio" class="site-export-choice-input" value="record" @change="handleSiteExportModeChange('record')" />
                <div class="site-export-choice-icon">🌿</div>
                <div class="site-export-choice-main">
                  <div class="site-export-choice-title">监测记录</div>
                  <div class="site-export-choice-desc">导出样地下全部监测记录，并按乔木层、灌木层、草本层自动分 Sheet。</div>
                </div>
              </label>
            </div>
          </div>

          <div class="site-export-section">
            <div class="site-export-section-title">导出范围</div>
            <div class="site-export-choice-grid">
              <label class="site-export-chip" :class="{ 'is-active': siteExportForm.scope === 'filter' }">
                <input v-model="siteExportForm.scope" type="radio" class="site-export-choice-input" value="filter" />
                <span class="site-export-chip-title">当前筛选结果</span>
                <span class="site-export-chip-desc">按当前筛选条件导出</span>
              </label>
              <label v-if="siteExportForm.mode === 'site'" class="site-export-chip" :class="{ 'is-active': siteExportForm.scope === 'page' }">
                <input v-model="siteExportForm.scope" type="radio" class="site-export-choice-input" value="page" />
                <span class="site-export-chip-title">当前页</span>
                <span class="site-export-chip-desc">仅导出当前列表页</span>
              </label>
              <label class="site-export-chip" :class="{ 'is-active': siteExportForm.scope === 'selected' }">
                <input v-model="siteExportForm.scope" type="radio" class="site-export-choice-input" value="selected" />
                <span class="site-export-chip-title">已选样地</span>
                <span class="site-export-chip-desc">按勾选样地导出</span>
              </label>
            </div>

            <div class="site-export-summary-row">
              <div class="site-export-summary-card">
                <div class="site-export-summary-label">当前模式</div>
                <div class="site-export-summary-value">{{ siteExportForm.mode === 'site' ? '样地清单' : '监测记录' }}</div>
              </div>
              <div class="site-export-summary-card">
                <div class="site-export-summary-label">当前范围</div>
                <div class="site-export-summary-value">
                  {{ siteExportForm.scope === 'filter' ? '当前筛选结果' : siteExportForm.scope === 'page' ? '当前页' : '已选样地' }}
                </div>
              </div>
              <div class="site-export-summary-card">
                <div class="site-export-summary-label">已选样地</div>
                <div class="site-export-summary-value">{{ multipleSelection.length }} 个</div>
              </div>
            </div>

            <div class="site-export-tip-card" v-if="siteExportForm.scope === 'selected'">
              已按勾选样地导出，当前共选择 {{ multipleSelection.length }} 个样地。
            </div>
            <div class="site-export-tip-card is-highlight" v-else-if="siteExportForm.mode === 'record'">
              监测记录会导出样地下的全部记录，而不是仅导出首页当前显示的表格行。
            </div>
          </div>

          <div v-if="siteExportForm.mode === 'record'" class="site-export-feature-card">
            <div class="site-export-feature-icon">🗂️</div>
            <div class="site-export-feature-main">
              <div class="site-export-feature-title">按监测类型拆分 Sheet</div>
              <div class="site-export-feature-desc">乔木层、灌木层、草本层会分别导出到独立工作表，更适合后续查看、汇总和分析。</div>
            </div>
          </div>

          <div class="site-export-note-card">
            <div class="site-export-note-title">导出说明</div>
            <div class="site-export-note-desc">如果你只想导出首页看到的样地列表，请选择“样地清单”；如果你要导出这些样地下的全部监测记录，请选择“监测记录”。</div>
          </div>
        </el-form>
      </div>

      <template #footer>
        <div class="site-export-footer">
          <el-button class="site-export-footer-btn is-secondary" @click="siteExportDialogVisible = false">取 消</el-button>
          <el-button class="site-export-footer-btn is-primary" type="primary" :loading="siteExportLoading" @click="submitSiteExport">开 始 导 出</el-button>
        </div>
      </template>
    </Dialog>

    <!-- ========== 监测记录抽屉 ========== -->
    <el-drawer v-model="drawerVisible" :title="drawerTitle" size="78%" direction="rtl" :destroy-on-close="false" class="site-record-drawer">
      <template v-if="currentSite">
        <!-- 样地基础信息卡片 -->
        <div class="drawer-summary-card mb-16px">
          <div class="drawer-summary-main">
            <div class="drawer-summary-title-row">
              <div class="drawer-summary-heading">
                <div class="drawer-summary-eyebrow">{{ drawerMode === 'edit' ? '样地综合编辑' : '样地监测概览' }}</div>
                <div class="drawer-summary-mainline">
                  <div class="drawer-summary-title">{{ currentSite.placeName || currentSite.name || '-' }}</div>
                  <el-tag v-if="currentSite.type" :type="typeTagColor(currentSite.type)" size="large" effect="plain" class="drawer-type-tag drawer-type-tag--hero">
                    {{ TYPE_LABELS[currentSite.type] || currentSite.type }}
                  </el-tag>
                </div>
                <div v-if="drawerMode === 'edit'" class="drawer-summary-subtitle">
                  在下方继续维护当前样地的样方与物种记录
                </div>
              </div>
              <div class="drawer-summary-actions">
                <el-button
                  v-if="drawerMode === 'edit'"
                  type="primary"
                  @click="handleDrawerSiteEdit"
                  v-hasPermi="['plant:monitor-site:update']"
                >
                  编辑样地信息
                </el-button>
                <el-button
                  v-if="drawerMode === 'edit'"
                  @click="switchDrawerMode('view')"
                >
                  返回详情
                </el-button>
                <el-button
                  v-else
                  type="warning"
                  plain
                  @click="switchDrawerMode('edit')"
                  v-hasPermi="['plant:monitor-site:update']"
                >
                  进入编辑
                </el-button>
                <span v-if="!currentSite.type" class="text-gray-400 drawer-type-empty">未设置监测类型</span>
              </div>
            </div>
            <div class="drawer-summary-meta">
              <div class="drawer-meta-item">
                <span class="drawer-meta-label">记录总数</span>
                <span class="drawer-meta-value">{{ recordTotal }}</span>
              </div>
              <div class="drawer-meta-item">
                <span class="drawer-meta-label">当前样地编号</span>
                <span class="drawer-meta-value">{{ currentSite.placeCode || currentSite.code || '-' }}</span>
              </div>
              <div class="drawer-meta-item">
                <span class="drawer-meta-label">记录状态</span>
                <span class="drawer-meta-value">{{ recordTotal > 0 ? '已建立监测记录' : '暂未录入记录' }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 样地未设置 type 时的提示 -->
        <el-alert
          v-if="!currentSite.type"
          title="该样地尚未设置监测类型，请先编辑样地并设置类型后再管理监测记录。"
          type="warning"
          show-icon
          :closable="false"
          class="mb-12px drawer-inline-tip drawer-inline-tip--warning"
        />
        <template v-else>
          <el-alert
            v-if="drawerMode === 'edit'"
            title="当前为综合编辑模式：可先点“编辑样地信息”修改样地基础信息，再在下方逐条编辑样方与物种记录。"
            type="info"
            show-icon
            :closable="false"
            class="mb-12px drawer-inline-tip"
          />
          <!-- 监测记录列表 -->
          <div class="drawer-toolbar mb-12px">
            <div class="drawer-toolbar-main">
              <div class="drawer-toolbar-top">
                <div class="drawer-toolbar-title-group">
                  <div class="drawer-toolbar-title">监测记录列表</div>
                  <div class="drawer-toolbar-subtitle">按日期、样方编号和调查人员筛选当前样地记录</div>
                  <div class="drawer-toolbar-chips">
                    <div class="drawer-toolbar-chip">
                      <span class="drawer-toolbar-chip-label">记录数</span>
                      <span class="drawer-toolbar-chip-value">{{ recordTotal }}</span>
                    </div>
                    <div v-if="currentSite?.type" class="drawer-toolbar-chip">
                      <span class="drawer-toolbar-chip-label">监测层级</span>
                      <span class="drawer-toolbar-chip-value">{{ TYPE_LABELS[currentSite.type] || currentSite.type }}</span>
                    </div>
                    <div class="drawer-toolbar-chip" :class="{ 'drawer-toolbar-chip--active': recordMultipleSelection.length > 0 }">
                      <span class="drawer-toolbar-chip-label">已选记录</span>
                      <span class="drawer-toolbar-chip-value">{{ recordMultipleSelection.length }}</span>
                    </div>
                  </div>
                </div>
                <div class="drawer-toolbar-right">
                  <el-button
                    v-if="recordMultipleSelection.length > 0"
                    type="danger"
                    plain
                    size="small"
                    @click="handleRecordBatchDelete"
                    v-hasPermi="['plant:monitor-record:delete']"
                  >
                    <Icon icon="ep:delete" class="mr-5px" /> 批量删除 ({{ recordMultipleSelection.length }})
                  </el-button>
                  <el-button
                    type="primary"
                    size="small"
                    @click="handleRecordCreate"
                    v-hasPermi="['plant:monitor-record:create']"
                  >
                    <Icon icon="ep:plus" class="mr-5px" /> 新增记录
                  </el-button>
                  <el-button
                    type="success"
                    plain
                    size="small"
                    @click="handleRecordExport"
                    :loading="recordExportLoading"
                    v-hasPermi="['plant:monitor-record:export']"
                  >
                    <Icon icon="ep:download" class="mr-5px" /> 导出
                  </el-button>
                </div>
              </div>

              <div class="drawer-toolbar-filters">
                <div class="drawer-toolbar-left">
                  <el-input
                    v-model="recordQuery.quadratCodeLike"
                    placeholder="搜索样方编号"
                    clearable
                    class="drawer-filter-input"
                    @keyup.enter="handleRecordQuery"
                    @clear="handleRecordQuery"
                  />
                  <el-input
                    v-model="recordQuery.monitorUser"
                    placeholder="搜索调查人员"
                    clearable
                    class="drawer-filter-input"
                    @keyup.enter="handleRecordQuery"
                    @clear="handleRecordQuery"
                  />
                  <el-date-picker
                    v-model="recordTimeRange"
                    type="daterange"
                    unlink-panels
                    :shortcuts="monitorDateRangeShortcuts"
                    range-separator="至"
                    start-placeholder="开始日期"
                    end-placeholder="结束日期"
                    format="YYYY-MM-DD"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    size="small"
                    class="drawer-date-picker"
                    @change="handleRecordTimeChange"
                  />
                </div>
                <div class="drawer-toolbar-filter-actions">
                  <el-button @click="handleRecordQuery">
                    <Icon icon="ep:search" class="mr-5px" /> 搜索
                  </el-button>
                  <el-button @click="resetRecordQuery">
                    <Icon icon="ep:refresh-right" class="mr-5px" /> 重置
                  </el-button>
                </div>
              </div>
            </div>
          </div>

          <div class="record-table-panel">
            <el-table
              v-loading="recordLoading"
              :data="recordList"
              row-key="id"
              border
              stripe
              size="default"
              class="record-main-table"
              @selection-change="handleRecordTableSelectionChange"
            >
              <el-table-column type="selection" width="48" align="center" />
              <el-table-column type="expand" width="40">
                <template #default="{ row }">
                  <div class="record-expand-wrap">
                    <div class="record-expand-header">
                      <span class="record-expand-title">物种明细</span>
                      <span v-if="row.type !== currentSite?.type" class="record-expand-alert">
                        记录类型({{ TYPE_LABELS[row.type] }})与当前样地类型不一致
                      </span>
                    </div>
                    <div v-if="row._detailLoading" v-loading="true" class="record-expand-loading"></div>
                    <div v-else-if="row._speciesData && row._speciesData.length > 0">
                      <el-table :data="row._speciesData" size="small" border stripe class="species-inner-table">
                        <el-table-column label="中文名" prop="plantNameCn" min-width="100" show-overflow-tooltip />
                        <el-table-column label="拉丁名" prop="plantNameLat" min-width="130" show-overflow-tooltip />
                        <el-table-column
                          v-for="field in getRecordSpeciesFields(row.type)"
                          :key="`${row.type}-${field.key}`"
                          :label="field.label"
                          :prop="field.key"
                          min-width="100"
                          show-overflow-tooltip
                          align="center"
                        />
                      </el-table>
                    </div>
                    <el-empty v-else description="暂无物种明细" :image-size="36" />
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="样方编号" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">
                  <span class="cell-code">#{{ row.id }} {{ getRecordQuadratCode(row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="监测类型" width="100" align="center">
                <template #default="{ row }">
                  <el-tag
                    v-if="row.type || currentSite?.type"
                    :type="typeTagColor(Number(row.type || currentSite?.type))"
                    effect="plain"
                    size="small"
                  >
                    {{ TYPE_LABELS[row.type] || TYPE_LABELS[currentSite?.type || 0] || '—' }}
                  </el-tag>
                  <span v-else class="cell-na">—</span>
                </template>
              </el-table-column>
              <el-table-column label="调查日期" width="110" align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ getRecordMonitorDate(row) }}</template>
              </el-table-column>
              <el-table-column label="调查人员" width="100" align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ getRecordMonitorUser(row) }}</template>
              </el-table-column>
              <el-table-column label="天气" width="80" align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ getRecordWeather(row) }}</template>
              </el-table-column>
              <el-table-column label="样方长×宽" width="110" align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ getRecordQuadratSize(row) }}</template>
              </el-table-column>
              <el-table-column label="物种数量" width="90" align="center">
                <template #default="{ row }">
                  <span class="cell-count">{{ getRecordSpeciesCount(row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="样方照片" width="90" align="center">
                <template #default="{ row }">
                  <el-image
                    v-if="getRecordSamplePhoto(row)"
                    :src="getRecordSamplePhoto(row)"
                    :preview-src-list="[getRecordSamplePhoto(row)!]"
                    preview-teleported
                    fit="cover"
                    class="cell-photo"
                  />
                  <span v-else class="cell-na">—</span>
                </template>
              </el-table-column>
              <el-table-column label="备注" min-width="140" show-overflow-tooltip>
                <template #default="{ row }">
                  <span class="cell-remark">{{ getRecordRemark(row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button
                    link
                    type="primary"
                    size="small"
                    @click="handleRecordEdit(row)"
                    v-hasPermi="['plant:monitor-record:update']"
                  >
                    {{ drawerMode === 'edit' ? '编辑样方/物种' : '编辑' }}
                  </el-button>
                  <el-button
                    link
                    type="danger"
                    size="small"
                    @click="handleRecordDelete(row.id)"
                    v-hasPermi="['plant:monitor-record:delete']"
                  >
                    删除
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <div v-if="!recordLoading && recordList.length === 0" class="drawer-empty-state">
              <div class="drawer-empty-icon">🌿</div>
              <div class="drawer-empty-title">当前样地还没有监测记录</div>
              <div class="drawer-empty-desc">你可以先新增记录，或通过上方筛选条件切换查看当前样地的历史数据。</div>
            </div>
          </div>

          <Pagination
            :total="recordTotal"
            v-model:page="recordQuery.pageNo"
            v-model:limit="recordQuery.pageSize"
            @pagination="getRecordList"
          />
        </template>
      </template>
    </el-drawer>

    <ExportFieldSelector
      ref="recordExportFieldSelectorRef"
      title="选择监测记录导出字段"
      @confirm="handleRecordExportConfirm"
    />

    <PlantMonitorForm ref="treeRecordFormRef" :type="1" :require-species="false" @success="handleRecordFormSuccess" />
    <PlantMonitorForm ref="shrubRecordFormRef" :type="2" :require-species="false" @success="handleRecordFormSuccess" />
    <PlantMonitorForm ref="herbRecordFormRef" :type="3" :require-species="false" @success="handleRecordFormSuccess" />
  </div>
</template>

<script setup lang="ts">
import dayjs from 'dayjs'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import PlantMonitorForm from '@/views/plant/monitor/components/PlantMonitorForm.vue'
import ExportFieldSelector from '@/views/plant/monitor/components/ExportFieldSelector.vue'
import download from '@/utils/download'
import { checkPermi } from '@/utils/permission'
import request from '@/config/axios'
import * as SiteApi from '@/api/plant/site'
import {
  treeExportFieldGroups,
  shrubExportFieldGroups,
  herbExportFieldGroups,
  type ExportFieldGroup
} from '@/views/plant/monitor/components/config/exportFieldConfig'
import { getFieldsConfig } from '@/views/plant/monitor/components/config/fieldConfig'
import {
  TYPE_LABELS,
  getMonitorRecordPageApi,
  getMonitorRecordDetailApi,
  deleteMonitorRecordApi,
  fixUnboundSitesApi
} from '@/api/plant/monitor/record'
import {
  getPlantMonitorRecordChangeVersion,
  onPlantMonitorRecordChanged
} from '@/utils/plantMonitorRecordSync'

defineOptions({ name: 'PlantSiteManagement' })

const message = useMessage()
const { t } = useI18n()
let lastHandledRecordChangeVersion = getPlantMonitorRecordChangeVersion()
let removePlantMonitorRecordChangeListener: (() => void) | undefined

// ==================== 样地列表 ====================
const siteLoading = ref(false)
const siteTotal = ref(0)
const siteList = ref<any[]>([])
const currentSite = ref<any>(null)
const siteExportLoading = ref(false)
const siteExportDialogVisible = ref(false)
const multipleSelection = ref<any[]>([])

const siteExportForm = reactive({
  mode: 'site' as 'site' | 'record',
  scope: 'filter' as 'filter' | 'page' | 'selected'
})

const siteQuery = reactive({
  pageNo: 1,
  pageSize: 10,
  name: undefined as string | undefined,
  code: undefined as string | undefined,
  type: undefined as number | undefined
})

const getSiteList = async () => {
  siteLoading.value = true
  try {
    const data = await SiteApi.getSitePage(siteQuery as any)
    siteList.value = data.list || []
    siteTotal.value = data.total || 0
  } finally {
    siteLoading.value = false
  }
}

const handleSiteQuery = () => {
  siteQuery.pageNo = 1
  getSiteList()
}

const resetSiteQuery = () => {
  siteQuery.name = undefined
  siteQuery.code = undefined
  siteQuery.type = undefined
  handleSiteQuery()
}

const handleSiteSelectionChange = (selection: any[]) => {
  multipleSelection.value = selection
}

const handleSiteBatchDelete = async () => {
  if (multipleSelection.value.length === 0) {
    message.warning('请选择要删除的样地')
    return
  }
  try {
    await message.delConfirm(`确定要删除选中的 ${multipleSelection.value.length} 个样地吗？`)
    await Promise.all(multipleSelection.value.map((item: any) => SiteApi.deleteSite(item.id)))
    message.success(t('common.delSuccess'))
    multipleSelection.value = []
    await getSiteList()
  } catch {}
}

const handleSiteDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await SiteApi.deleteSite(id)
    message.success(t('common.delSuccess'))
    if (currentSite.value?.id === id) {
      currentSite.value = null
      drawerVisible.value = false
    }
    await getSiteList()
  } catch {}
}

const openSiteExportDialog = () => {
  siteExportForm.mode = 'site'
  siteExportForm.scope = multipleSelection.value.length > 0 ? 'selected' : 'filter'
  siteExportDialogVisible.value = true
}

const handleSiteExportModeChange = (mode: 'site' | 'record') => {
  if (mode === 'record' && siteExportForm.scope === 'page') {
    siteExportForm.scope = multipleSelection.value.length > 0 ? 'selected' : 'filter'
  }
}

const getSiteIdsByScope = () => {
  if (siteExportForm.scope === 'selected') {
    return multipleSelection.value.map((item: any) => item.id).filter((id: number | undefined) => !!id)
  }
  if (siteExportForm.scope === 'page') {
    return siteList.value.map((item: any) => item.id).filter((id: number | undefined) => !!id)
  }
  return []
}

const submitSiteExport = async () => {
  const scopedIds = getSiteIdsByScope()
  if (siteExportForm.mode === 'record' && siteExportForm.scope === 'page') {
    message.warning('监测记录导出不支持“当前页”，请改用“当前筛选结果”或“已选样地”')
    return
  }
  if (siteExportForm.mode === 'record' && !checkPermi(['plant:monitor-record:export'])) {
    message.warning('你没有“监测记录导出”权限，请联系管理员开通 plant:monitor-record:export 权限')
    return
  }
  if (siteExportForm.scope === 'selected' && scopedIds.length === 0) {
    message.warning('请先勾选要导出的样地')
    return
  }
  if (siteExportForm.scope === 'page' && scopedIds.length === 0) {
    message.warning('当前页没有可导出的样地')
    return
  }

  try {
    siteExportLoading.value = true
    if (siteExportForm.mode === 'site') {
      const params: Record<string, any> = {
        name: siteQuery.name,
        code: siteQuery.code,
        type: siteQuery.type
      }
      if (siteExportForm.scope !== 'filter') {
        params.ids = scopedIds
      }
      const data = await SiteApi.exportSite(params as any)
      download.excel(data, '样地清单.xls')
    } else {
      const params: Record<string, any> = {
        name: siteQuery.name,
        code: siteQuery.code
      }
      if (siteExportForm.scope !== 'filter') {
        params.siteIds = scopedIds
      }
      const data = await SiteApi.exportSiteRecords(params as any)
      download.excel(data, '样地监测记录.xlsx')
    }
    siteExportDialogVisible.value = false
    message.success('已开始下载导出文件')
  } finally {
    siteExportLoading.value = false
  }
}

// ==================== 样地表单 ====================
const siteFormVisible = ref(false)
const siteFormTitle = ref('')
const siteFormLoading = ref(false)
const siteFormType = ref<'create' | 'update'>('create')
const siteFormRef = ref()
const siteForm = ref<any>({})
const siteFormTypeDisabled = ref(false)
const siteFormCodeDialogVisible = ref(false)
const siteFormCodeMode = ref<'auto' | 'custom'>('auto')
const siteFormCodeDialogTriggerLocked = ref(false)
const siteFormCodePrefix = ref('')
const siteFormCodeSerial = ref('')
const siteFormUseDefaultCodePrefix = ref(false)
const siteFormCodeGenerating = ref(false)
const siteFormCodeDraftPrefix = ref('')
const siteFormCodeDraftSerial = ref('')
const siteFormCodeDraftGeneratedCode = ref('')
const siteFormCodeDraftCustomCode = ref('')
const siteFormCodeDraftUseDefault = ref(false)
const SITE_FORM_CODE_DEFAULT_PREFIX_KEY = 'plant_monitor_site_default_prefix_'
const siteFormCodeDialogTitle = computed(() => {
  const typeLabel = TYPE_LABELS[siteForm.value?.type]
  return typeLabel ? `设置${typeLabel}样地编号` : '设置样地编号'
})
const siteFormCodeStorageKey = computed(() => `${SITE_FORM_CODE_DEFAULT_PREFIX_KEY}${siteForm.value?.type ?? 'unknown'}`)
const siteFormCodePreview = computed(() => {
  if (siteFormCodeMode.value === 'custom') {
    return siteFormCodeDraftCustomCode.value.trim()
  }
  const prefix = siteFormCodeDraftPrefix.value.trim()
  const serial = siteFormCodeDraftSerial.value.trim()
  if (prefix && serial) {
    return `${prefix}-${serial}`
  }
  return ''
})
const siteFormRules = reactive({
  type: [{ required: true, message: '监测类型不能为空', trigger: 'change' }],
  placeName: [{ required: true, message: '地点名称不能为空', trigger: 'blur' }],
  placeCode: [{ required: true, message: '样地编号不能为空', trigger: 'blur' }]
})

const normalizeSiteDecimalValue = (value: any, fieldLabel: string) => {
  if (value === undefined || value === null) return undefined
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : undefined
  }
  const text = String(value).trim()
  if (!text) return undefined
  const normalized = Number(text)
  if (!Number.isFinite(normalized)) {
    throw new Error(`${fieldLabel}请输入有效数字`)
  }
  return normalized
}

const validateSiteFormCodePrefix = (prefix: string) => /^[A-Za-z0-9]{1,8}$/.test(prefix.trim())
const validateSiteFormCodeSerial = (serial: string) => /^\d{1,10}$/.test(serial.trim())
const normalizeSiteFormCodeSerial = (serial: string) => serial.replace(/\D/g, '').slice(0, 10)

const saveDefaultSiteFormCodePrefix = () => {
  if (typeof window === 'undefined') return
  if (siteFormUseDefaultCodePrefix.value && validateSiteFormCodePrefix(siteFormCodePrefix.value)) {
    window.localStorage.setItem(siteFormCodeStorageKey.value, siteFormCodePrefix.value.trim())
  } else {
    window.localStorage.removeItem(siteFormCodeStorageKey.value)
  }
}

const loadDefaultSiteFormCodePrefix = () => {
  if (typeof window === 'undefined') return
  const saved = window.localStorage.getItem(siteFormCodeStorageKey.value) || ''
  if (saved) {
    siteFormCodePrefix.value = saved
    siteFormUseDefaultCodePrefix.value = true
  } else {
    siteFormCodePrefix.value = ''
    siteFormUseDefaultCodePrefix.value = false
  }
}

const syncSiteFormCodeAssistant = (code?: string) => {
  siteFormCodeSerial.value = ''
  const value = (code || '').trim()
  const match = value.match(/^([A-Za-z0-9]{1,8})-(\d{1,10})$/)
  if (match) {
    siteFormCodePrefix.value = match[1]
    siteFormCodeSerial.value = match[2]
  }
}

const resetSiteFormCodeState = () => {
  siteFormCodeDialogVisible.value = false
  siteFormCodeMode.value = 'auto'
  siteFormCodeDialogTriggerLocked.value = false
  siteFormCodePrefix.value = ''
  siteFormCodeSerial.value = ''
  siteFormUseDefaultCodePrefix.value = false
  siteFormCodeGenerating.value = false
  siteFormCodeDraftPrefix.value = ''
  siteFormCodeDraftSerial.value = ''
  siteFormCodeDraftGeneratedCode.value = ''
  siteFormCodeDraftCustomCode.value = ''
  siteFormCodeDraftUseDefault.value = false
}

const generateSiteFormCode = async (silent = false) => {
  if (!siteForm.value.type) {
    if (!silent) {
      message.warning('请先选择监测类型')
    }
    return
  }
  const prefix = siteFormCodeDraftPrefix.value.trim()
  if (!validateSiteFormCodePrefix(prefix)) {
    if (!silent) {
      message.warning('编号前缀仅支持 1~8 位字母或数字')
    }
    return
  }
  const placeName = (siteForm.value.placeName || '').trim()
  if (!placeName) {
    if (!silent) {
      message.warning('请先输入地点名称')
    }
    return
  }
  siteFormCodeGenerating.value = true
  try {
    const data = await SiteApi.getNextSiteCode(prefix, siteForm.value.type, placeName)
    siteFormCodeDraftPrefix.value = data.prefix
    siteFormCodeDraftSerial.value = data.serial
    siteFormCodeDraftGeneratedCode.value = data.fullCode
    if (!silent) {
      message.success(`已生成样地编号：${data.fullCode}`)
    }
  } finally {
    siteFormCodeGenerating.value = false
  }
}

const handleSiteFormCodeDraftSerialInput = (value: string) => {
  const normalized = normalizeSiteFormCodeSerial(value || '')
  if (siteFormCodeDraftSerial.value !== normalized) {
    siteFormCodeDraftSerial.value = normalized
  }
  if (siteFormCodeMode.value !== 'auto') {
    return
  }
  const prefix = siteFormCodeDraftPrefix.value.trim()
  siteFormCodeDraftGeneratedCode.value =
    validateSiteFormCodePrefix(prefix) && validateSiteFormCodeSerial(normalized) ? `${prefix}-${normalized}` : ''
}

watch([siteFormCodeDraftPrefix, siteFormCodeDraftSerial], ([prefix, serial]) => {
  if (siteFormCodeMode.value !== 'auto') return
  const p = (prefix || '').trim()
  const s = (serial || '').trim()
  if (p && s) {
    siteFormCodeDraftGeneratedCode.value = `${p}-${s}`
  } else {
    siteFormCodeDraftGeneratedCode.value = ''
  }
})

const handleSiteFormCodeModeChange = async (mode: 'auto' | 'custom') => {
  siteFormCodeMode.value = mode
  if (mode === 'auto') {
    siteFormCodeDraftCustomCode.value = ''
    if (validateSiteFormCodePrefix(siteFormCodeDraftPrefix.value) && (siteForm.value.placeName || '').trim()) {
      await generateSiteFormCode(true)
    } else {
      siteFormCodeDraftSerial.value = ''
      siteFormCodeDraftGeneratedCode.value = ''
    }
    return
  }
  siteFormCodeDraftSerial.value = ''
  siteFormCodeDraftGeneratedCode.value = ''
  if (!siteFormCodeDraftCustomCode.value.trim()) {
    siteFormCodeDraftCustomCode.value = siteForm.value.placeCode || ''
  }
}

const handleSiteFormCodeDraftPrefixBlur = async () => {
  if (siteFormCodeMode.value !== 'auto') return
  if (!validateSiteFormCodePrefix(siteFormCodeDraftPrefix.value)) {
    siteFormCodeDraftSerial.value = ''
    siteFormCodeDraftGeneratedCode.value = ''
    if (siteFormCodeDraftUseDefault.value) {
      siteFormCodeDraftUseDefault.value = false
    }
    return
  }
  if (!(siteForm.value.placeName || '').trim()) {
    siteFormCodeDraftSerial.value = ''
    siteFormCodeDraftGeneratedCode.value = ''
    return
  }
  await generateSiteFormCode(true)
}

const lockSiteFormCodeDialogTrigger = () => {
  siteFormCodeDialogTriggerLocked.value = true
  window.setTimeout(() => {
    siteFormCodeDialogTriggerLocked.value = false
  }, 200)
}

const openSiteFormCodeDialog = async () => {
  if (siteFormCodeDialogVisible.value || siteFormCodeDialogTriggerLocked.value) {
    return
  }
  if (!siteForm.value.type) {
    message.warning('请先选择监测类型')
    return
  }
  loadDefaultSiteFormCodePrefix()
  siteFormCodeDialogVisible.value = true
  siteFormCodeDraftUseDefault.value = siteFormUseDefaultCodePrefix.value

  const currentCode = (siteForm.value.placeCode || '').trim()
  const matched = currentCode.match(/^([A-Za-z0-9]{1,8})-(\d{1,10})$/)
  if (matched) {
    if (siteFormType.value === 'update') {
      siteFormCodeMode.value = 'custom'
      siteFormCodeDraftPrefix.value = matched[1]
      siteFormCodeDraftSerial.value = matched[2]
      siteFormCodeDraftGeneratedCode.value = currentCode
      siteFormCodeDraftCustomCode.value = currentCode
      return
    }
    siteFormCodeMode.value = 'auto'
    siteFormCodeDraftPrefix.value = matched[1]
    siteFormCodeDraftCustomCode.value = ''
    if ((siteForm.value.placeName || '').trim()) {
      await generateSiteFormCode(true)
    } else {
      siteFormCodeDraftSerial.value = ''
      siteFormCodeDraftGeneratedCode.value = ''
    }
    return
  }

  if (currentCode) {
    siteFormCodeMode.value = 'custom'
    siteFormCodeDraftPrefix.value = siteFormCodePrefix.value || ''
    siteFormCodeDraftSerial.value = ''
    siteFormCodeDraftGeneratedCode.value = ''
    siteFormCodeDraftCustomCode.value = currentCode
    return
  }

  siteFormCodeMode.value = 'auto'
  siteFormCodeDraftPrefix.value = siteFormCodePrefix.value || ''
  siteFormCodeDraftCustomCode.value = ''
  if (validateSiteFormCodePrefix(siteFormCodeDraftPrefix.value) && (siteForm.value.placeName || '').trim()) {
    await generateSiteFormCode(true)
  } else {
    siteFormCodeDraftSerial.value = ''
    siteFormCodeDraftGeneratedCode.value = ''
  }
}

const handleSitePlaceCodeClick = () => {
  void openSiteFormCodeDialog()
}

const handleSitePlaceCodeFocus = () => {
  if (siteFormCodeDialogTriggerLocked.value) {
    return
  }
  void openSiteFormCodeDialog()
}

const cancelSiteFormCodeDialog = () => {
  lockSiteFormCodeDialogTrigger()
  siteFormCodeDialogVisible.value = false
  nextTick(() => {
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
  })
}

const confirmSiteFormCodeDialog = async () => {
  if (siteFormCodeMode.value === 'auto') {
    const finalCode = siteFormCodeDraftGeneratedCode.value.trim()
    if (!finalCode) {
      message.warning((siteForm.value.placeName || '').trim() ? '请先输入编号前缀和序列号生成编号' : '请先输入地点名称')
      return
    }
    siteForm.value.placeCode = finalCode
    siteFormCodePrefix.value = siteFormCodeDraftPrefix.value.trim()
    siteFormCodeSerial.value = siteFormCodeDraftSerial.value.trim()
    siteFormUseDefaultCodePrefix.value = siteFormCodeDraftUseDefault.value
    saveDefaultSiteFormCodePrefix()
    siteFormRef.value?.clearValidate?.('placeCode')
    lockSiteFormCodeDialogTrigger()
    siteFormCodeDialogVisible.value = false
    await nextTick()
    const activeElement = document.activeElement as HTMLElement | null
    activeElement?.blur?.()
    return
  }

  const customCode = siteFormCodeDraftCustomCode.value.trim()
  if (!customCode) {
    message.warning('请输入自定义样地编号')
    return
  }
  siteForm.value.placeCode = customCode
  syncSiteFormCodeAssistant(customCode)
  siteFormRef.value?.clearValidate?.('placeCode')
  lockSiteFormCodeDialogTrigger()
  siteFormCodeDialogVisible.value = false
  await nextTick()
  const activeElement = document.activeElement as HTMLElement | null
  activeElement?.blur?.()
}

const fixDialogVisible = ref(false)
const fixLoading = ref(false)
const fixForm = ref({
  type: undefined as number | undefined,
  limit: 500,
  dryRun: false
})

const openFixDialog = () => {
  fixForm.value = {
    type: siteQuery.type,
    limit: 500,
    dryRun: false
  }
  fixDialogVisible.value = true
}

const submitFix = async () => {
  try {
    await message.confirm('确认执行修复吗？')
    fixLoading.value = true
    const resp = await fixUnboundSitesApi(fixForm.value)
    const scanned = (resp as any)?.scannedCount ?? 0
    const fixed = (resp as any)?.fixedCount ?? 0
    const skipped = (resp as any)?.skippedCount ?? 0
    const dryRun = (resp as any)?.dryRun ? '是' : '否'
    message.alertSuccess(`扫描${scanned}条，修复${fixed}条，跳过${skipped}条。dryRun=${dryRun}`)
    fixDialogVisible.value = false
    await getSiteList()
    if (drawerVisible.value) {
      await getRecordList()
    }
  } catch (err: any) {
    const reason = (err?.toString?.() || err) as any
    if (reason === 'cancel' || reason === 'close') {
      return
    }
    console.error('修复未绑定记录失败:', err)
    const msg = err?.message || err?.msg || String(err || '')
    message.error(msg || '修复未绑定记录失败')
  } finally {
    fixLoading.value = false
  }
}

const openRecordCreateForSite = async (site: any) => {
  const latestSite = site?.id ? await SiteApi.getSite(site.id).catch(() => undefined) : undefined
  const sourceSite = latestSite ? { ...site, ...latestSite } : site
  if (!sourceSite?.type) {
    message.warning('请先为当前样地设置监测类型')
    return
  }
  const formRef = getRecordFormRefByType(sourceSite.type)
  if (!formRef?.open) {
    message.error('监测记录表单未加载完成，请稍后再试')
    return
  }
  formRef.open('create', undefined, {
    siteId: sourceSite.id,
    siteName: sourceSite.placeName || sourceSite.name || '',
    sampleCode: sourceSite.placeCode || sourceSite.code || '',
    plotArea: sourceSite.plotArea || '',
    longitude: sourceSite.longitude ?? sourceSite.longitudeText ?? '',
    latitude: sourceSite.latitude ?? sourceSite.latitudeText ?? '',
    altitude: sourceSite.altitude ?? sourceSite.altitudeText ?? undefined,
    lockBasicInfo: true,
    lockQuadratCode: false
  })
}

const openSiteForm = async (type: 'create' | 'update', id?: number) => {
  resetSiteFormCodeState()
  siteFormVisible.value = true
  siteFormType.value = type
  siteFormTitle.value = type === 'create' ? '新建样地' : '编辑样地'
  siteFormTypeDisabled.value = false
  siteForm.value = {
    id: undefined,
    name: '',
    code: '',
    type: undefined,
    placeName: '',
    placeCode: '',
    plotArea: '',
    longitude: '',
    latitude: '',
    altitude: undefined,
    description: ''
  }
  siteFormRef.value?.clearValidate()
  if (type === 'update' && id) {
    const data = await SiteApi.getSite(id)
    siteForm.value = { ...siteForm.value, ...data }
    siteForm.value.placeName = (data as any)?.placeName || (data as any)?.name || ''
    siteForm.value.placeCode = (data as any)?.placeCode || (data as any)?.code || ''
    siteForm.value.plotArea = (data as any)?.plotArea || ''
    siteForm.value.longitude =
      (data as any)?.longitude !== undefined && (data as any)?.longitude !== null
        ? String((data as any).longitude)
        : ''
    siteForm.value.latitude =
      (data as any)?.latitude !== undefined && (data as any)?.latitude !== null
        ? String((data as any).latitude)
        : ''
    siteForm.value.altitude =
      (data as any)?.altitude !== undefined && (data as any)?.altitude !== null
        ? Number((data as any).altitude)
        : undefined
    siteForm.value.name = siteForm.value.placeName
    siteForm.value.code = siteForm.value.placeCode
    // 判断是否禁用 type：已有 type 且该样地有监测记录时禁用
    if (data.type != null) {
      try {
        const recordData = await getMonitorRecordPageApi({ siteId: id, pageNo: 1, pageSize: 1 })
        if (recordData.total > 0) {
          siteFormTypeDisabled.value = true
        }
      } catch {}
    }
  }
  syncSiteFormCodeAssistant(siteForm.value.placeCode)
}

const submitSiteForm = async (nextStep = false) => {
  const valid = await siteFormRef.value.validate()
  if (!valid) return
  siteFormLoading.value = true
  try {
    const payload: any = { ...siteForm.value }
    payload.name = payload.placeName
    payload.code = payload.placeCode
    payload.plotArea = payload.plotArea?.trim?.() || payload.plotArea || ''
    payload.longitude = normalizeSiteDecimalValue(payload.longitude, '经度')
    payload.latitude = normalizeSiteDecimalValue(payload.latitude, '纬度')
    payload.altitude = normalizeSiteDecimalValue(payload.altitude, '海拔')
    if (siteFormType.value === 'create') {
      const id = await SiteApi.createSite(payload)
      message.success(t('common.createSuccess'))
      siteFormVisible.value = false
      await getSiteList()
      if (nextStep) {
        await openRecordCreateForSite({
          ...payload,
          id
        })
      }
    } else {
      await SiteApi.updateSite(payload)
      message.success(t('common.updateSuccess'))
      siteFormVisible.value = false
      await getSiteList()
      if (currentSite.value?.id === payload.id) {
        const latestSite = await SiteApi.getSite(payload.id).catch(() => undefined)
        if (latestSite) {
          currentSite.value = { ...currentSite.value, ...latestSite }
        } else {
          currentSite.value = { ...currentSite.value, ...payload }
        }
        updateDrawerTitle(currentSite.value)
      }
    }
  } finally {
    siteFormLoading.value = false
  }
}

// ==================== 抽屉：监测记录 ====================
const drawerVisible = ref(false)
const drawerMode = ref<'view' | 'edit'>('view')
const drawerTitle = ref('')
const treeRecordFormRef = ref()
const shrubRecordFormRef = ref()
const herbRecordFormRef = ref()
const recordExportFieldSelectorRef = ref()

const monitorDateRangeShortcuts = [
  {
    text: '最近3个月',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 3)
      return [start, end]
    }
  },
  {
    text: '最近半年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 6)
      return [start, end]
    }
  },
  {
    text: '最近1年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 1)
      return [start, end]
    }
  },
  {
    text: '最近3年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 3)
      return [start, end]
    }
  },
  {
    text: '最近5年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 5)
      return [start, end]
    }
  }
]

const updateDrawerTitle = (site?: any) => {
  const placeName = site?.placeName || site?.name || ''
  const placeCode = site?.placeCode || site?.code || ''
  drawerTitle.value = `${drawerMode.value === 'edit' ? '编辑样地' : '监测记录'} - ${placeName}${placeCode ? ' / ' + placeCode : ''}`
}

const switchDrawerMode = (mode: 'view' | 'edit') => {
  drawerMode.value = mode
  updateDrawerTitle(currentSite.value)
}

const handleDrawerSiteEdit = () => {
  if (!currentSite.value?.id) return
  openSiteForm('update', currentSite.value.id)
}

const openDrawer = (site: any, mode: 'view' | 'edit' = 'view') => {
  currentSite.value = site
  drawerMode.value = mode
  console.log('[site-drawer] openDrawer row =', {
    id: site?.id,
    type: site?.type,
    placeName: site?.placeName,
    placeCode: site?.placeCode,
    name: site?.name,
    code: site?.code,
    mode
  })
  updateDrawerTitle(site)
  drawerVisible.value = true
  // 重置并加载记录
  recordTimeRange.value = null
  recordQuery.pageNo = 1
  getRecordList()
}

// ==================== 监测记录列表 ====================
const recordLoading = ref(false)
const recordTotal = ref(0)
const recordList = ref<any[]>([])
const recordExportLoading = ref(false)
const recordTimeRange = ref<string[] | null>(null)
const recordMultipleSelection = ref<any[]>([])
const recordSelectedIds = ref<number[]>([])
const recordListVersion = ref(0)

const recordQuery = reactive({
  pageNo: 1,
  pageSize: 10,
  siteId: undefined as number | undefined,
  type: undefined as number | undefined,
  monitorTime: undefined as string[] | undefined,
  quadratCodeLike: undefined as string | undefined,
  monitorUser: undefined as string | undefined
})

const typeTagColor = (type: number) => {
  return type === 1 ? 'success' : type === 2 ? 'warning' : type === 3 ? '' : 'info'
}

const monitorDataOf = (row: any) => {
  if (!row) return null
  const md = row.monitorData
  if (!md) return null
  if (typeof md === 'object') return md
  if (typeof md !== 'string') return null
  try {
    return JSON.parse(md)
  } catch {
    return null
  }
}

const normalizeRecordValue = (value: any) => {
  if (value === undefined || value === null) return undefined
  if (typeof value === 'string') {
    const trimmed = value.trim()
    if (!trimmed || trimmed === 'null' || trimmed === 'undefined') return undefined
    return trimmed
  }
  return value
}

const pickRecordValue = (source: any, keys: string[]) => {
  if (!source) return undefined
  for (const key of keys) {
    const value = normalizeRecordValue(source?.[key])
    if (value !== undefined) return value
  }
  return undefined
}

const getRecordField = (row: any, key: string, aliases: string[] = []) => {
  const keys = [key, ...aliases]
  const topValue = pickRecordValue(row, keys)
  if (topValue !== undefined) return topValue
  const md = monitorDataOf(row)
  return pickRecordValue(md, keys)
}

const syncRecordDisplayFields = (row: any, source: any) => {
  if (!row || !source) return
  const assignIfPresent = (targetKey: string, value: any) => {
    const normalized = normalizeRecordValue(value)
    if (normalized !== undefined) {
      row[targetKey] = normalized
    }
  }

  assignIfPresent('quadratCode', pickRecordValue(source, ['quadratCode']))
  assignIfPresent('quadratSize', pickRecordValue(source, ['quadratSize']))
  assignIfPresent('monitorTime', pickRecordValue(source, ['monitorTime', 'surveyDate']))
  assignIfPresent('monitorUserName', pickRecordValue(source, ['monitorUserName', 'surveyPersonnel']))
  assignIfPresent('monitorUser', pickRecordValue(source, ['monitorUser', 'surveyPersonnel']))
  assignIfPresent('weather', pickRecordValue(source, ['weather']))
  assignIfPresent('samplePhoto', pickRecordValue(source, ['samplePhoto']))
  assignIfPresent('remark', pickRecordValue(source, ['remark', 'description']))
  if (!row.monitorData && source.monitorData) {
    row.monitorData = source.monitorData
  }
}

const formatDate = (dt: string | string[] | Date | number | null | undefined) => {
  if (dt === null || dt === undefined || dt === '') return ''
  if (typeof dt === 'number') {
    const ms = dt > 1e12 ? dt : dt * 1000
    if (dayjs(ms).isValid()) return dayjs(ms).format('YYYY-MM-DD')
    return ''
  }
  if (typeof dt === 'string') {
    const value = dt.trim()
    if (!value) return ''
    if (/^\d{13}$/.test(value)) {
      return dayjs(Number(value)).format('YYYY-MM-DD')
    }
    if (/^\d{10}$/.test(value)) {
      return dayjs(Number(value) * 1000).format('YYYY-MM-DD')
    }
    if (/^\d{4}-\d{1,2}-\d{1,2}/.test(value)) {
      return value.slice(0, 10)
    }
    if (dayjs(value).isValid()) {
      return dayjs(value).format('YYYY-MM-DD')
    }
    return value.slice(0, 10)
  }
  if (Array.isArray(dt)) {
    const [year, month, day] = dt
    if (year && month && day) {
      return `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
    }
    return ''
  }
  if (dt instanceof Date && !Number.isNaN(dt.getTime())) {
    return dt.toISOString().slice(0, 10)
  }
  return ''
}

const getSiteMonitorDate = (row: any) => {
  const value =
    pickRecordValue(row, ['monitorTime', 'surveyDate', 'latestMonitorTime']) ??
    pickRecordValue(monitorDataOf(row), ['monitorTime', 'surveyDate'])
  if (value === null || value === undefined) return '—'
  if (typeof value === 'number') {
    return formatDate(value) || '—'
  }
  if (Array.isArray(value) || typeof value === 'string' || value instanceof Date) {
    return formatDate(value) || '—'
  }
  if (typeof value === 'object') {
    const year = value.year
    const month = value.monthValue ?? value.month
    const day = value.dayOfMonth ?? value.day
    if (year && month && day) {
      return `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`
    }
  }
  return '—'
}

const getRecordQuadratCode = (row: any) => {
  return String(getRecordField(row, 'quadratCode') ?? '—')
}

const getRecordQuadratSize = (row: any) => {
  const value = getRecordField(row, 'quadratSize')
  return value || '—'
}

const getRecordMonitorUser = (row: any) => {
  const value =
    pickRecordValue(row, ['monitorUserName', 'surveyPersonnel']) ??
    pickRecordValue(monitorDataOf(row), ['monitorUserName', 'surveyPersonnel', 'monitorUser']) ??
    pickRecordValue(row, ['monitorUser'])
  return value ? String(value) : '—'
}

const getRecordMonitorDate = (row: any) => {
  const value = row?.monitorTime ?? getRecordField(row, 'surveyDate') ?? getRecordField(row, 'monitorTime')
  return formatDate(value) || '—'
}

const getRecordWeather = (row: any) => {
  const value = getRecordField(row, 'weather')
  return value ? String(value) : '—'
}

const getRecordSamplePhoto = (row: any): string | undefined => {
  if (!row) return undefined
  if (row.samplePhoto && String(row.samplePhoto).trim() !== '') return row.samplePhoto
  const md = monitorDataOf(row)
  if (md) {
    if (md.samplePhoto && String(md.samplePhoto).trim() !== '') return md.samplePhoto
    if (Array.isArray(md.images) && md.images.length > 0) {
      const first = md.images[0]
      if (typeof first === 'string') return first
      if (first && typeof first.url === 'string') return first.url
    }
  }
  return undefined
}

const getRecordRemark = (row: any) => {
  const value = getRecordField(row, 'remark', ['description'])
  return value ? String(value) : '—'
}

const getRecordSpeciesCount = (row: any) => {
  if (Array.isArray(row?._speciesData) && row._speciesData.length > 0) return row._speciesData.length
  if (typeof row?.speciesCount === 'number') return row.speciesCount
  return 0
}

const getRecordSpeciesFields = (type?: number) => {
  const normalizedType = Number(type || currentSite.value?.type || 0)
  if (!normalizedType) return []
  return getFieldsConfig(normalizedType).filter((field) => field.key !== 'photoName')
}

const normalizeRecordSpeciesItem = (item: any, type?: number) => {
  if (!item || typeof item !== 'object') return item
  const normalizedType = Number(type || currentSite.value?.type || 0)
  const normalized = { ...item }
  const plant = item?.plant && typeof item.plant === 'object' ? item.plant : undefined
  const plantNameCn =
    pickRecordValue(item, ['plantNameCn', 'plantChineseName', 'plantName']) ??
    pickRecordValue(plant, ['chineseName', 'nameCn', 'plantNameCn'])
  const plantNameLat =
    pickRecordValue(item, ['plantNameLat', 'plantLatinName', 'latinName']) ??
    pickRecordValue(plant, ['latinName', 'nameLat', 'plantNameLat'])
  const remark = pickRecordValue(item, ['remark', 'speciesRemark'])
  const count = pickRecordValue(item, ['count', 'plantCount'])
  if (plantNameCn !== undefined) normalized.plantNameCn = plantNameCn
  if (plantNameLat !== undefined) normalized.plantNameLat = plantNameLat
  if (remark !== undefined) normalized.remark = remark
  if (count !== undefined) normalized.count = count
  if (normalizedType === 1) {
    const crownLength = pickRecordValue(item, ['crownLength'])
    const crownWidth = pickRecordValue(item, ['crownWidth'])
    if (crownLength !== undefined) normalized.crownLength = crownLength
    if (crownWidth !== undefined) normalized.crownWidth = crownWidth
  }
  return normalized
}

const normalizeRecordSpeciesList = (list: any, type?: number) => {
  if (!Array.isArray(list)) return []
  return list
    .filter((item) => item && typeof item === 'object')
    .map((item) => normalizeRecordSpeciesItem(item, type))
}

const getRecordSpeciesSource = (source: any, type?: number) => {
  const payload = source?.data && typeof source.data === 'object' ? source.data : source
  if (!payload) return []
  if (Array.isArray(payload?.speciesData)) return normalizeRecordSpeciesList(payload.speciesData, type || payload?.type)
  if (Array.isArray(payload?.species)) return normalizeRecordSpeciesList(payload.species, type || payload?.type)
  const md = monitorDataOf(payload) || payload?.monitorDataObj
  if (md) {
    if (Array.isArray(md.speciesData)) return normalizeRecordSpeciesList(md.speciesData, type || payload?.type)
    if (Array.isArray(md.species)) return normalizeRecordSpeciesList(md.species, type || payload?.type)
  }
  return []
}

const commitRecordRow = (row: any, version?: number) => {
  if (version !== undefined && version !== recordListVersion.value) return row
  if (!row?.id) return row
  const index = recordList.value.findIndex((item: any) => item?.id === row.id)
  if (index < 0) return row
  const nextRow = {
    ...recordList.value[index],
    ...row,
    _speciesData: Array.isArray(row._speciesData) ? [...row._speciesData] : [],
    _detailLoading: !!row._detailLoading
  }
  recordList.value.splice(index, 1, nextRow)
  return nextRow
}

const loadRecordSpeciesData = async (row: any, version = recordListVersion.value) => {
  if (version !== recordListVersion.value) return
  if (!row?.id) {
    row._speciesData = []
    row._detailLoading = false
    commitRecordRow(row, version)
    return
  }
  if (Array.isArray(row._speciesData) && row._speciesData.length > 0) {
    row._detailLoading = false
    commitRecordRow(row, version)
    return
  }
  const localSpecies = getRecordSpeciesSource(row, row?.type)
  if (localSpecies.length > 0) {
    row._speciesData = localSpecies
    syncRecordDisplayFields(row, row)
    row.speciesCount = localSpecies.length
    row._detailLoading = false
    commitRecordRow(row, version)
    return
  }
  row._detailLoading = true
  row = commitRecordRow(row, version)
  if (version !== recordListVersion.value) return
  try {
    const detail = await getMonitorRecordDetailApi(row.id)
    if (version !== recordListVersion.value) return
    const detailType = Number(detail?.type || row.type || currentSite.value?.type || 0) || row.type
    const speciesData = getRecordSpeciesSource(detail, detailType)
    syncRecordDisplayFields(row, detail)
    row._speciesData = speciesData
    row.type = detailType
    row.speciesCount = speciesData.length
  } catch {
    if (version !== recordListVersion.value) return
    row._speciesData = []
  } finally {
    if (version !== recordListVersion.value) return
    row._detailLoading = false
    commitRecordRow(row, version)
  }
}

const getRecordList = async () => {
  if (!currentSite.value?.id || !currentSite.value?.type) {
    recordList.value = []
    recordTotal.value = 0
    return
  }
  recordLoading.value = true
  const currentVersion = recordListVersion.value + 1
  recordListVersion.value = currentVersion
  try {
    recordQuery.siteId = currentSite.value.id
    recordQuery.type = currentSite.value.type
    recordQuery.monitorTime = recordTimeRange.value || undefined
    const params = {
      pageNo: recordQuery.pageNo,
      pageSize: recordQuery.pageSize,
      siteId: recordQuery.siteId,
      type: recordQuery.type,
      monitorTime: recordQuery.monitorTime,
      quadratCodeLike: recordQuery.quadratCodeLike,
      monitorUser: recordQuery.monitorUser
    }
    console.log('[site-drawer] getRecordList query =', {
      ...params,
      currentSite: {
        id: currentSite.value?.id,
        type: currentSite.value?.type,
        placeName: currentSite.value?.placeName,
        placeCode: currentSite.value?.placeCode,
        name: currentSite.value?.name,
        code: currentSite.value?.code
      }
    })
    const data = await getMonitorRecordPageApi(params)
    console.log('[site-drawer] getRecordList response =', {
      total: data?.total,
      listSize: data?.list?.length,
      firstRow: data?.list?.[0]
    })
    const list = (data.list || []).map((item: any) => ({
      ...item,
      type: Number(item?.type || currentSite.value?.type || 0) || item?.type,
      _detailLoading: false,
      _speciesData: getRecordSpeciesSource(item, item?.type || currentSite.value?.type)
    }))
    list.forEach((row: any) => syncRecordDisplayFields(row, row))
    recordList.value = list
    recordSelectedIds.value = []
    recordMultipleSelection.value = []
    recordTotal.value = data.total || 0
    recordList.value.forEach((row: any) => {
      void loadRecordSpeciesData(row, currentVersion)
    })
  } catch (error) {
    console.error('[site-drawer] getRecordList failed =', error)
    recordList.value = []
    recordTotal.value = 0
    message.error('加载监测记录失败，请稍后重试')
  } finally {
    recordLoading.value = false
  }
}

const handleRecordQuery = () => {
  recordQuery.pageNo = 1
  getRecordList()
}

const resetRecordQuery = () => {
  recordQuery.quadratCodeLike = undefined
  recordQuery.monitorUser = undefined
  recordTimeRange.value = null
  handleRecordQuery()
}

const handleRecordTimeChange = () => {
  recordQuery.pageNo = 1
  getRecordList()
}

const handleRecordTableSelectionChange = (selection: any[]) => {
  recordMultipleSelection.value = selection
  recordSelectedIds.value = selection.map((item: any) => Number(item?.id)).filter(Boolean)
}

const getRecordFormRefByType = (type?: number) => {
  if (type === 1) return treeRecordFormRef.value
  if (type === 2) return shrubRecordFormRef.value
  if (type === 3) return herbRecordFormRef.value
  return undefined
}

const handleRecordCreate = () => {
  openRecordCreateForSite(currentSite.value)
}

const handleRecordEdit = async (row: any) => {
  const recordType = row?.type || currentSite.value?.type
  const formRef = getRecordFormRefByType(recordType)
  if (!formRef?.open) {
    message.error('监测记录表单未加载完成，请稍后再试')
    return
  }
  const latestSite = currentSite.value?.id ? await SiteApi.getSite(currentSite.value.id).catch(() => undefined) : undefined
  const sourceSite = latestSite ? { ...currentSite.value, ...latestSite } : currentSite.value
  formRef.open('update', row.id, {
    siteId: sourceSite?.id,
    siteName: sourceSite?.placeName || sourceSite?.name || '',
    sampleCode: sourceSite?.placeCode || sourceSite?.code || '',
    plotArea: sourceSite?.plotArea || '',
    longitude: sourceSite?.longitude ?? sourceSite?.longitudeText ?? '',
    latitude: sourceSite?.latitude ?? sourceSite?.latitudeText ?? '',
    altitude: sourceSite?.altitude ?? sourceSite?.altitudeText ?? undefined,
    lockBasicInfo: true,
    lockQuadratCode: false
  })
}

const handleRecordFormSuccess = async () => {
  recordQuery.pageNo = 1
  await getRecordList()
  await getSiteList()
}

const handleRecordBatchDelete = async () => {
  if (recordMultipleSelection.value.length === 0) {
    message.warning('请选择要删除的监测记录')
    return
  }
  try {
    await message.delConfirm(`确定要删除选中的 ${recordMultipleSelection.value.length} 条监测记录吗？`)
    await Promise.all(recordMultipleSelection.value.map((item: any) => deleteMonitorRecordApi(item.id)))
    message.success(t('common.delSuccess'))
    recordMultipleSelection.value = []
    await getRecordList()
    await getSiteList()
  } catch {}
}

const handleRecordDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await deleteMonitorRecordApi(id)
    message.success(t('common.delSuccess'))
    await getRecordList()
    await getSiteList()
  } catch {}
}

const handleRecordExport = async () => {
  if (!currentSite.value?.id) return
  const groups = getExportGroupsByType(currentSite.value?.type)
  if (!groups.length) {
    message.warning('当前样地类型不支持导出')
    return
  }
  recordExportFieldSelectorRef.value?.open(groups)
}

const getExportGroupsByType = (type?: number): ExportFieldGroup[] => {
  if (type === 1) return treeExportFieldGroups
  if (type === 2) return shrubExportFieldGroups
  if (type === 3) return herbExportFieldGroups
  return []
}

const handleRecordExportConfirm = async (selectedFields: string[]) => {
  if (!currentSite.value?.id) return
  try {
    recordExportLoading.value = true
    const params: Record<string, any> = {
      siteId: currentSite.value.id,
      type: currentSite.value.type,
      selectedFields
    }
    if (recordTimeRange.value) {
      params.monitorTime = recordTimeRange.value
    }
    if (recordQuery.quadratCodeLike) {
      params.quadratCodeLike = recordQuery.quadratCodeLike
    }
    if (recordQuery.monitorUser) {
      params.monitorUser = recordQuery.monitorUser
    }
    const searchParams = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value === undefined || value === null || value === '') return
      if (Array.isArray(value)) {
        value.forEach((item) => {
          if (item !== undefined && item !== null && item !== '') {
            searchParams.append(key, String(item))
          }
        })
        return
      }
      searchParams.append(key, String(value))
    })
    const data = await request.download<Blob>({
      url: `/plant/monitor-record/export-by-type?${searchParams.toString()}`,
      responseType: 'blob'
    })
    const typeName = TYPE_LABELS[currentSite.value.type] || ''
    download.excel(data, `监测记录_${currentSite.value.name}_${typeName}.xlsx`)
    message.success('已开始下载导出文件')
  } finally {
    recordExportLoading.value = false
  }
}

const refreshSiteAfterRecordChanged = async () => {
  await getSiteList()
  if (drawerVisible.value && currentSite.value?.id) {
    await getRecordList()
  }
}

onMounted(() => {
  getSiteList()
  removePlantMonitorRecordChangeListener = onPlantMonitorRecordChanged(async (payload) => {
    if (!payload?.version || payload.version <= lastHandledRecordChangeVersion) return
    lastHandledRecordChangeVersion = payload.version
    await refreshSiteAfterRecordChanged()
  })
})

onActivated(async () => {
  const currentVersion = getPlantMonitorRecordChangeVersion()
  if (currentVersion > lastHandledRecordChangeVersion) {
    lastHandledRecordChangeVersion = currentVersion
    await refreshSiteAfterRecordChanged()
    return
  }
  await refreshSiteAfterRecordChanged()
})

onUnmounted(() => {
  removePlantMonitorRecordChangeListener?.()
})
</script>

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
      cursor: pointer;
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

  .code-dialog-footer {
    display: flex;
    justify-content: flex-end;
    gap: 12px;

    .cancel-btn {
      min-width: 80px;
      height: 36px;
      border-radius: 4px;
    }

    .confirm-btn {
      min-width: 80px;
      height: 36px;
      border-radius: 4px;
    }
  }
}
</style>

<style lang="scss" scoped>
/* ===================== 顶部标题栏 ===================== */
.page-header {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  padding: 20px 24px;
  margin-bottom: 20px;
  border-radius: 8px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;

  .page-header-main {
    min-width: 0;
  }

  .page-title {
    margin: 0 0 8px 0;
    font-size: 24px;
    font-weight: 600;
    line-height: 1;
  }

  .page-subtitle {
    margin: 0;
    font-size: 14px;
    opacity: 0.9;
  }

  .page-header-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 10px;
    flex-wrap: wrap;
  }
}

.header-action-btn {
  min-width: 108px;
  height: 42px;
  padding: 0 18px;
  border-radius: 6px;
  font-weight: 500;

  &.is-primary {
    background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
    border: none;
  }

  &:not(.is-primary) {
    background: #fff;
  }
}

/* ===================== 筛选栏 ===================== */
.filter-bar {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-bottom: 18px;
  padding: 20px 22px;
  border-radius: 20px;
  background: #ffffff;
  border: 1px solid #edf2f7;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.04);

  .filter-panel-title {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .filter-panel-heading {
    font-size: 16px;
    font-weight: 700;
    color: #1e293b;
  }

  .filter-panel-desc {
    font-size: 12px;
    color: #94a3b8;
  }

  .filter-panel-body {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }

  .filter-input {
    width: 240px;
  }

  .filter-select {
    width: 160px;
  }

  .filter-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-left: auto;
  }
}

.filter-btn {
  min-width: 92px;
  height: 40px;
  border-radius: 12px;
  font-weight: 600;

  &.is-search {
    background: linear-gradient(135deg, #10b981 0%, #059669 100%);
    border-color: transparent;
    box-shadow: 0 12px 20px rgba(16, 185, 129, 0.22);
  }
}

.table-panel {
  padding: 0;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e4e7ed;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.06);
}

.table-panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 20px;
  border-bottom: 1px solid #e4e7ed;
}

.table-panel-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.table-panel-title {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}

.table-panel-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: #909399;
}

.table-panel-summary {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 34px;
  padding: 0 14px;
  border-radius: 999px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  color: #475569;
  font-size: 13px;
  font-weight: 600;
}

.table-toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: flex-end;
}

.sample-code-input {
  :deep(.el-input__wrapper) {
    cursor: pointer;
  }

  :deep(.el-input__inner) {
    cursor: pointer;
  }
}

.table-toolbar-btn {
  min-width: 108px;
  height: 40px;
  padding: 0 16px;
  border-radius: 6px;
  font-weight: 500;

  &.is-primary {
    background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
    border: none;
  }
}

/* ===================== 数据表格 ===================== */
.data-table {
  width: 100%;
  border-radius: 6px;
  overflow: hidden;
  font-size: 15px;

  :deep(.el-table__header-wrapper th) {
    height: 50px;
  }

  :deep(.el-table th) {
    background-color: #f8fafc !important;
    color: #475569;
    font-weight: 700;
    font-size: 14px;
    border-bottom: 1px solid #e8edf5;
  }

  :deep(.el-table__row) {
    &:hover > td {
      background-color: #f8fbff !important;
    }
  }

  :deep(.el-table__cell) {
    padding: 10px 0;
  }

  :deep(.el-table td) {
    border-bottom-color: #eef2f7;
  }

  :deep(.cell) {
    padding-left: 14px;
    padding-right: 14px;
  }
}

/* ===================== 单元格 ===================== */
.name-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;

  &.is-centered {
    align-items: center;
    text-align: center;
  }

  .name-main {
    font-size: 16px;
    font-weight: 700;
    color: #1f2937;
    line-height: 1.3;
  }

  .name-sub {
    font-size: 12px;
    color: #909399;
    line-height: 1;
  }
}

.site-code-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  max-width: 100%;
  min-height: 34px;
  padding: 0 14px;
  border-radius: 12px;
  background: linear-gradient(180deg, #fbfcfe 0%, #f3f6fb 100%);
  border: 1px solid #dfe6f0;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.85);
  font-size: 15px;
  font-weight: 600;
  font-family: 'SFMono-Regular', Consolas, monospace;
  color: #475569;
  letter-spacing: 0.4px;
  white-space: nowrap;
}

.type-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  position: relative;
  min-width: 108px;
  min-height: 44px;
  padding: 0 16px 0 20px;
  border-radius: 14px;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: 0.2px;
  background: #ffffff;
  border: 1px solid transparent;
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.06);

  &::before {
    content: '';
    position: absolute;
    left: 10px;
    top: 50%;
    transform: translateY(-50%);
    width: 4px;
    height: 22px;
    border-radius: 999px;
    background: currentColor;
    opacity: 0.9;
  }

  &.is-type-1 {
    color: #15803d;
    background: linear-gradient(135deg, #f3fcf6 0%, #e8f8ee 100%);
    border-color: #ccebd7;
  }

  &.is-type-2 {
    color: #c2410c;
    background: linear-gradient(135deg, #fff6ee 0%, #ffeddc 100%);
    border-color: #f3d0b3;
  }

  &.is-type-3 {
    color: #1d4ed8;
    background: linear-gradient(135deg, #eef5ff 0%, #dfeeff 100%);
    border-color: #c6dcff;
  }
}

.quadrat-count-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 34px;
  height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  background: linear-gradient(180deg, #f8fbff 0%, #eef5ff 100%);
  border: 1px solid #c8dafc;
  color: #2563eb;
  font-size: 13px;
  font-weight: 700;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.8);
}

.na-text {
  color: #c0c4cc;
  font-size: 14px;
}

/* ===================== 操作列 ===================== */
.action-buttons {
  display: flex;
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}

.action-buttons :deep(.el-button) {
  margin: 0;
  padding: 6px 12px;
  font-size: 13px;
  white-space: nowrap;
}

.pagination-shell {
  display: flex;
  justify-content: center;
  padding: 18px 20px 20px;
  border-top: 1px solid #e4e7ed;
}

/* ===================== 抽屉样式 ===================== */
.site-record-drawer {
  :deep(.el-drawer__header) {
    margin-bottom: 0;
    padding: 14px 20px 10px;
    border-bottom: 1px solid #eef2f7;
  }

  :deep(.el-drawer__title) {
    font-size: 18px;
    font-weight: 700;
    color: #1f2937;
  }

  :deep(.el-drawer__body) {
    padding: 12px 14px 14px;
    background: linear-gradient(180deg, #f8fafc 0%, #fdfefe 20%, #ffffff 100%);
  }
}

.drawer-summary-card {
  padding: 12px 14px;
  border-radius: 16px;
  background: linear-gradient(135deg, #ffffff 0%, #fbfdff 55%, #f6faff 100%);
  border: 1px solid #e8eef6;
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.04);
  margin-bottom: 10px;
}

.drawer-summary-heading {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.drawer-summary-mainline {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.drawer-summary-eyebrow {
  font-size: 10px;
  color: #64748b;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.drawer-summary-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.drawer-summary-title {
  font-size: 20px;
  font-weight: 800;
  color: #0f172a;
  line-height: 1.15;
}

.drawer-summary-subtitle {
  max-width: 460px;
  font-size: 11px;
  color: #64748b;
  line-height: 1.5;
}

.drawer-type-tag {
  border-radius: 999px;
  padding: 0 14px;
  height: 34px;
  line-height: 32px;
  font-weight: 700;
}

.drawer-type-tag--hero {
  padding: 0 14px;
  height: 32px;
  line-height: 30px;
  font-size: 12px;
  font-weight: 800;
  box-shadow: 0 6px 12px rgba(15, 23, 42, 0.06);
}

.drawer-type-empty {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 32px;
  padding: 0 12px;
  border-radius: 999px;
  background: #f8fafc;
  border: 1px dashed #dbe2ea;
  font-size: 12px;
}

.drawer-summary-meta {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.drawer-meta-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid #e8eef5;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.drawer-meta-label {
  font-size: 10px;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.drawer-meta-value {
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.drawer-inline-tip {
  :deep(.el-alert) {
    border-radius: 12px;
  }

  :deep(.el-alert__content) {
    padding: 2px 0;
  }

  :deep(.el-alert__title) {
    font-size: 12px;
    line-height: 1.5;
  }
}

.drawer-inline-tip--warning {
  :deep(.el-alert) {
    background: #fffaf0;
    border-color: #fde6b4;
  }
}

.drawer-toolbar {
  display: block;
  margin-bottom: 10px;
  padding: 16px 18px;
  border-radius: 18px;
  background: linear-gradient(135deg, #ffffff 0%, #fbfdff 55%, #f6faff 100%);
  border: 1px solid #e5edf7;
  box-shadow: 0 12px 24px rgba(15, 23, 42, 0.05);
}

.drawer-toolbar-main {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.drawer-toolbar-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.drawer-toolbar-filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid #f1f5f9;
}

.drawer-toolbar-filter-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.drawer-toolbar-left,
.drawer-toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.site-export-dialog {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.site-export-intro {
  padding: 20px 22px;
  border-radius: 20px;
  background: linear-gradient(135deg, #f0f9ff 0%, #f8faff 48%, #eefbf4 100%);
  border: 1px solid #dbeafe;
  box-shadow: 0 14px 30px rgba(15, 23, 42, 0.06);
}

.site-export-intro-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.1);
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.site-export-intro-title {
  margin-bottom: 8px;
  font-size: 24px;
  font-weight: 800;
  color: #0f172a;
  line-height: 1.2;
}

.site-export-intro-desc {
  font-size: 13px;
  line-height: 1.75;
  color: #475569;
}

.site-export-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.site-export-section {
  padding: 18px;
  border-radius: 18px;
  background: #fff;
  border: 1px solid #e8eef5;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.04);
}

.site-export-section-title {
  margin-bottom: 14px;
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
}

.site-export-choice-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.site-export-choice-grid.is-mode {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.site-export-choice-input {
  position: absolute;
  opacity: 0;
  pointer-events: none;
}

.site-export-choice-card,
.site-export-chip {
  position: relative;
  cursor: pointer;
  transition: all 0.2s ease;
}

.site-export-choice-card {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border-radius: 16px;
  border: 1px solid #e5e7eb;
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
}

.site-export-choice-card:hover,
.site-export-chip:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.06);
}

.site-export-choice-card.is-active,
.site-export-chip.is-active {
  border-color: #34d399;
  background: linear-gradient(180deg, #f0fdf4 0%, #ecfdf5 100%);
  box-shadow: 0 12px 26px rgba(16, 185, 129, 0.12);
}

.site-export-choice-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 14px;
  background: #f8fafc;
  font-size: 18px;
  flex-shrink: 0;
}

.site-export-choice-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.site-export-choice-title,
.site-export-chip-title,
.site-export-feature-title,
.site-export-note-title {
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.site-export-choice-desc,
.site-export-chip-desc,
.site-export-feature-desc,
.site-export-note-desc {
  font-size: 12px;
  line-height: 1.7;
  color: #64748b;
}

.site-export-chip {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 88px;
  padding: 14px 16px;
  border-radius: 14px;
  border: 1px solid #e5e7eb;
  background: #fff;
}

.site-export-summary-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}

.site-export-summary-card {
  padding: 14px 16px;
  border-radius: 14px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
}

.site-export-summary-label {
  margin-bottom: 6px;
  font-size: 11px;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.06em;
}

.site-export-summary-value {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.site-export-tip-card,
.site-export-feature-card,
.site-export-note-card {
  padding: 16px 18px;
  border-radius: 16px;
  border: 1px solid #e6eef7;
  background: #fff;
}

.site-export-tip-card {
  margin-top: 14px;
  font-size: 13px;
  line-height: 1.7;
  color: #475569;
  background: #f8fafc;
}

.site-export-tip-card.is-highlight {
  background: linear-gradient(135deg, #eff6ff 0%, #f0fdf4 100%);
  border-color: #bfdbfe;
}

.site-export-feature-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  background: linear-gradient(135deg, #f8fafc 0%, #fefce8 100%);
}

.site-export-feature-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.8);
  font-size: 20px;
  flex-shrink: 0;
}

.site-export-feature-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.site-export-note-card {
  background: #fcfcfd;
}

.site-export-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  width: 100%;
}

.site-export-footer-btn {
  min-width: 108px;
  height: 40px;
  border-radius: 12px;
  font-weight: 700;
}

.site-export-footer-btn.is-secondary {
  border-color: #dbe3ec;
  background: #fff;
  color: #475569;
}

.site-export-footer-btn.is-primary {
  box-shadow: 0 10px 20px rgba(16, 185, 129, 0.18);
}

.drawer-toolbar-title-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 220px;
}

.drawer-toolbar-title {
  font-size: 18px;
  font-weight: 800;
  color: #0f172a;
}

.drawer-toolbar-subtitle {
  font-size: 11px;
  color: #64748b;
  line-height: 1.5;
}

.drawer-toolbar-chips {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 2px;
}

.drawer-toolbar-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 32px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(248, 250, 252, 0.92);
  border: 1px solid #e2e8f0;
}

.drawer-toolbar-chip--active {
  background: #eff6ff;
  border-color: #bfdbfe;
}

.drawer-toolbar-chip-label {
  font-size: 11px;
  color: #64748b;
}

.drawer-toolbar-chip-value {
  font-size: 12px;
  font-weight: 700;
  color: #0f172a;
}

.drawer-filter-input {
  width: 150px;
}

.drawer-date-picker {
  width: 280px;
}

.record-table-panel {
  position: relative;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #ebeef5;
}

.record-main-table {
  width: 100%;
  border-radius: 8px;

  :deep(.el-table__header th) {
    background: #fafafa;
    color: #606266;
    font-size: 13px;
    font-weight: 600;
  }

  :deep(.el-table__row td) {
    font-size: 13px;
    color: #303133;
  }

  :deep(.el-table__expanded-cell) {
    padding: 16px 20px 16px 60px;
    background: #fafbfc;
  }
}

.cell-code {
  font-weight: 600;
  color: #303133;
}

.cell-count {
  display: inline-flex;
  min-width: 20px;
  height: 20px;
  align-items: center;
  justify-content: center;
  padding: 0 6px;
  border-radius: 10px;
  background: #ecf5ff;
  color: #409eff;
  font-size: 12px;
  font-weight: 600;
}

.cell-photo {
  width: 36px;
  height: 36px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
  cursor: pointer;
}

.cell-remark {
  color: #909399;
}

.cell-na {
  color: #c0c4cc;
}

.record-expand-wrap {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.record-expand-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.record-expand-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.record-expand-alert {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  background: #fef0f0;
  color: #f56c6c;
  border: 1px solid #fde2e2;
}

.record-expand-loading {
  min-height: 60px;
}

.species-inner-table {
  border-radius: 4px;

  :deep(.el-table__header th) {
    background: #f5f7fa;
    color: #606266;
    font-size: 12px;
  }

  :deep(.el-table__cell) {
    padding: 6px 0;
  }
}

.drawer-empty-state {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -40%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: min(360px, calc(100% - 48px));
  padding: 28px 24px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid #edf2f7;
  box-shadow: 0 16px 36px rgba(15, 23, 42, 0.08);
  pointer-events: none;
}

.drawer-empty-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54px;
  height: 54px;
  border-radius: 18px;
  background: linear-gradient(135deg, #ecfdf5 0%, #d1fae5 100%);
  font-size: 26px;
}

.drawer-empty-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.drawer-empty-desc {
  font-size: 13px;
  line-height: 1.7;
  color: #64748b;
  text-align: center;
}

/* ===================== 响应式 ===================== */
@media (max-width: 900px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .filter-bar {
    .filter-panel-body,
    .filter-actions {
      width: 100%;
    }

    .filter-actions {
      margin-left: 0;
      justify-content: flex-start;
    }

    .filter-input,
    .filter-select,
    .filter-actions {
      width: 100%;
    }
  }

  .table-panel-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .table-toolbar-actions {
    width: 100%;
    justify-content: flex-start;
  }

  .drawer-summary-title-row,
  .drawer-toolbar-top,
  .drawer-toolbar-filters {
    flex-direction: column;
    align-items: stretch;
  }

  .drawer-toolbar-right,
  .drawer-toolbar-filter-actions {
    justify-content: flex-start;
  }

  .drawer-date-picker {
    width: 100%;
  }

  .drawer-filter-input {
    width: 100%;
  }
}


</style>
