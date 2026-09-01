<template>
  <ContentWrap>
    <!-- Page Header -->
    <div class="mb-6">
      <h2 class="text-2xl font-semibold text-gray-800 dark:text-gray-100 mb-2">网站配置</h2>
      <p class="text-sm text-gray-500 dark:text-gray-400">配置网站的基本信息、首页内容和页脚信息</p>
    </div>

    <el-alert
      class="mb-6"
      title="首页轮播图请前往【网页管理】-【轮播图管理】进行配置"
      type="info"
      :closable="false"
      show-icon
    />

    <!-- Configuration Form -->
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="140px"
      v-loading="formLoading"
    >
      <!-- ==================== SECTION 1: 基础信息 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">1</span>
          <span class="section-title">基础信息</span>
        </div>
        <div class="section-line"></div>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center">
            <div class="icon-wrapper bg-blue-500">
              <Icon icon="ep:setting" class="text-white" />
            </div>
            <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">网站基本信息</span>
          </div>
        </template>
        
        <div class="space-y-4">
          <el-form-item label="网站名称" prop="websiteName">
            <el-input
              v-model="formData.websiteName"
              placeholder="请输入网站名称"
              clearable
              class="max-w-md"
            />
          </el-form-item>

          <el-form-item label="网站Logo" prop="websiteLogo">
            <div>
              <UploadImg
                v-model="formData.websiteLogo"
                :limit="1"
                :is-show-tip="false"
              />
              <div class="flex items-center text-xs text-gray-500 mt-2">
                <Icon icon="ep:info-filled" class="mr-1" />
                建议尺寸：200x50px，支持 jpg、png 格式
              </div>
            </div>
          </el-form-item>
        </div>
      </el-card>

      <!-- ==================== SECTION 2: 首页横幅 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">2</span>
          <span class="section-title">首页横幅</span>
        </div>
        <div class="section-line"></div>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center">
            <div class="icon-wrapper bg-purple-500">
              <Icon icon="ep:picture" class="text-white" />
            </div>
            <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">首页顶部横幅配置</span>
          </div>
        </template>

        <div class="space-y-4">
          <el-form-item label="横幅标题" prop="bannerTitle">
            <el-input
              v-model="formData.bannerTitle"
              placeholder="请输入横幅标题"
              clearable
              class="max-w-2xl"
            />
          </el-form-item>

          <el-form-item label="横幅副标题" prop="bannerSubtitle">
            <el-input
              v-model="formData.bannerSubtitle"
              type="textarea"
              :rows="2"
              placeholder="请输入横幅副标题"
              class="max-w-2xl"
            />
          </el-form-item>
        </div>
      </el-card>

      <!-- ==================== SECTION 3: 统计卡片 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">3</span>
          <span class="section-title">首页统计卡片</span>
        </div>
        <div class="section-line"></div>
        <el-tag size="small" type="success" class="ml-3">4个卡片</el-tag>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center justify-between">
            <div class="flex items-center">
              <div class="icon-wrapper bg-green-500">
                <Icon icon="ep:data-line" class="text-white" />
              </div>
              <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">统计数据展示卡片</span>
            </div>
            <span class="text-sm text-gray-500">配置首页展示的4个统计卡片</span>
          </div>
        </template>

        <!-- Stat Card Component -->
        <div v-for="i in 4" :key="i" class="mb-6 last:mb-0">
          <div class="stat-card-container">
            <div class="flex items-center mb-4">
              <div 
                class="stat-card-badge"
                :class="{
                  'bg-blue-500': i === 1,
                  'bg-green-500': i === 2,
                  'bg-purple-500': i === 3,
                  'bg-orange-500': i === 4
                }"
              >
                {{ i }}
              </div>
              <h4 class="font-medium text-gray-800 dark:text-gray-200">统计卡片 {{ i }}</h4>
            </div>
            
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
              <el-form-item label="标题" :prop="`statCard${i}Title`" label-width="80px">
                <el-input
                  v-model="formData[`statCard${i}Title`]"
                  placeholder="例如：物种总数"
                  clearable
                />
              </el-form-item>

              <el-form-item label="描述" :prop="`statCard${i}Description`" label-width="80px">
                <el-input
                  v-model="formData[`statCard${i}Description`]"
                  placeholder="例如：450+ 在保护区记录在册"
                  clearable
                />
              </el-form-item>

              <el-form-item label="图标" :prop="`statCard${i}Icon`" label-width="80px">
                <el-select v-model="formData[`statCard${i}Icon`]" placeholder="选择图标" clearable>
                  <el-option
                    v-for="icon in iconOptions"
                    :key="icon.value"
                    :label="icon.label"
                    :value="icon.value"
                  >
                    <div class="flex items-center">
                      <Icon :icon="`lucide:${icon.value}`" class="mr-2" />
                      <span>{{ icon.label }}</span>
                    </div>
                  </el-option>
                </el-select>
              </el-form-item>

              <el-form-item label="配色" :prop="`statCard${i}IconColor`" label-width="80px">
                <el-select v-model="formData[`statCard${i}IconColor`]" placeholder="选择配色" clearable>
                  <el-option
                    v-for="color in colorOptions"
                    :key="color.value"
                    :label="color.label"
                    :value="color.value"
                  >
                    <div class="flex items-center">
                      <span class="inline-block w-5 h-5 rounded mr-2" :class="color.preview"></span>
                      <span>{{ color.label }}</span>
                    </div>
                  </el-option>
                </el-select>
              </el-form-item>

              <el-form-item label="背景图" :prop="`statCard${i}Image`" label-width="80px" class="col-span-full">
                <UploadImg
                  v-model="formData[`statCard${i}Image`]"
                  :limit="1"
                  :is-show-tip="false"
                />
              </el-form-item>
            </div>
          </div>
        </div>
      </el-card>

      <!-- ==================== SECTION 4: 保护区信息 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">4</span>
          <span class="section-title">保护区信息</span>
        </div>
        <div class="section-line"></div>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center">
            <div class="icon-wrapper bg-emerald-500">
              <Icon icon="ep:location" class="text-white" />
            </div>
            <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">保护区详细信息</span>
          </div>
        </template>

        <div class="space-y-4">
          <el-form-item label="保护区简介" prop="reserveIntro">
            <el-input
              v-model="formData.reserveIntro"
              type="textarea"
              :rows="3"
              placeholder="在首页展示的保护区简介"
              class="max-w-2xl"
            />
          </el-form-item>

          <el-form-item label="保护区地址" prop="reserveAddress">
            <el-input
              v-model="formData.reserveAddress"
              type="textarea"
              :rows="2"
              placeholder="保护区详细地址"
              class="max-w-2xl"
            />
          </el-form-item>

          <el-form-item label="背景图" prop="reserveInfoBackgroundImage">
            <div>
              <UploadImg
                v-model="formData.reserveInfoBackgroundImage"
                :limit="1"
                :is-show-tip="false"
              />
              <div class="flex items-center text-xs text-gray-500 mt-2">
                <Icon icon="ep:info-filled" class="mr-1" />
                首页"保护区信息"部分的背景图，建议尺寸：1200x800px
              </div>
            </div>
          </el-form-item>

          <el-form-item label="成立年份" prop="establishmentYear">
            <el-input
              v-model="formData.establishmentYear"
              placeholder="例如：1985"
              clearable
              class="max-w-xs"
            />
          </el-form-item>
        </div>
      </el-card>

      <!-- ==================== SECTION 5: 关于页面 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">5</span>
          <span class="section-title">关于页面</span>
        </div>
        <div class="section-line"></div>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center">
            <div class="icon-wrapper bg-indigo-500">
              <Icon icon="ep:document" class="text-white" />
            </div>
            <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">关于我们页面内容</span>
          </div>
        </template>

        <div class="space-y-4">
          <el-form-item label="关于我们" prop="aboutContent">
            <el-input
              v-model="formData.aboutContent"
              type="textarea"
              :rows="4"
              placeholder="关于我们的详细内容"
              class="max-w-2xl"
            />
          </el-form-item>

          <el-form-item label="页面副标题" prop="aboutSubtitle">
            <el-input
              v-model="formData.aboutSubtitle"
              placeholder="例如：国家级自然保护区 - 信息与访客指南"
              clearable
              class="max-w-2xl"
            />
          </el-form-item>

          <el-form-item label="Hero背景图" prop="aboutPageHeroImage">
            <div>
              <UploadImg
                v-model="formData.aboutPageHeroImage"
                :limit="1"
                :is-show-tip="false"
              />
              <div class="flex items-center text-xs text-gray-500 mt-2">
                <Icon icon="ep:info-filled" class="mr-1" />
                关于页面顶部的Hero背景图，建议尺寸：1920x400px
              </div>
            </div>
          </el-form-item>

          <div class="grid grid-cols-1 gap-4">
            <el-form-item label="我们的使命" prop="mission">
              <el-input
                v-model="formData.mission"
                type="textarea"
                :rows="3"
                placeholder="例如：紧跟保护优先、科学管理、合理利用、持续发展的原则..."
                class="max-w-2xl"
              />
            </el-form-item>

            <el-form-item label="我们的愿景" prop="vision">
              <el-input
                v-model="formData.vision"
                type="textarea"
                :rows="3"
                placeholder="例如：创建一个人与自然和谐共存的世界..."
                class="max-w-2xl"
              />
            </el-form-item>

            <el-form-item label="我们的价值观" prop="coreValues">
              <el-input
                v-model="formData.coreValues"
                type="textarea"
                :rows="3"
                placeholder="例如：保护、科学卓越、环境管理、公众教育和社区参与..."
                class="max-w-2xl"
              />
            </el-form-item>
          </div>
        </div>
      </el-card>

      <!-- ==================== SECTION 6: 页脚信息 ==================== -->
      <div class="section-divider">
        <div class="section-badge">
          <span class="section-number">6</span>
          <span class="section-title">页脚信息</span>
        </div>
        <div class="section-line"></div>
      </div>

      <el-card class="mb-10" shadow="hover">
        <template #header>
          <div class="flex items-center">
            <div class="icon-wrapper bg-cyan-500">
              <Icon icon="ep:connection" class="text-white" />
            </div>
            <span class="ml-3 font-semibold text-gray-700 dark:text-gray-200">网站页脚联系信息</span>
          </div>
        </template>

        <div class="space-y-4">
          <el-form-item label="页脚简介" prop="footerIntro">
            <el-input
              v-model="formData.footerIntro"
              type="textarea"
              :rows="2"
              placeholder="请输入页脚简介"
              class="max-w-2xl"
            />
          </el-form-item>

          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <el-form-item label="联系邮箱" prop="contactEmail">
              <el-input
                v-model="formData.contactEmail"
                type="email"
                placeholder="请输入联系邮箱"
                clearable
              />
            </el-form-item>

            <el-form-item label="联系电话" prop="contactPhone">
              <el-input
                v-model="formData.contactPhone"
                type="tel"
                placeholder="请输入联系电话"
                clearable
              />
            </el-form-item>
          </div>

          <el-form-item label="开放时间" prop="openHours">
            <el-input
              v-model="formData.openHours"
              placeholder="例如：每日开放：上午8点 - 下午6点"
              clearable
              class="max-w-md"
            />
          </el-form-item>

          <el-form-item label="版权文本" prop="copyrightText">
            <el-input
              v-model="formData.copyrightText"
              placeholder="例如：© 2025 保护区。保留所有权利。"
              clearable
              class="max-w-2xl"
            />
          </el-form-item>
        </div>
      </el-card>

      <!-- Submit Button -->
      <div class="flex justify-center pt-6 pb-4">
        <el-button
          type="primary"
          size="large"
          :loading="formLoading"
          @click="submitForm"
          class="px-16 py-3"
        >
          <Icon icon="ep:check" class="mr-2" />
          保存所有配置
        </el-button>
      </div>
    </el-form>
  </ContentWrap>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getWebsiteConfig, saveWebsiteConfig, WebsiteConfigVO } from '@/api/portal/websiteConfig'
import { UploadImg } from '@/components/UploadFile'

defineOptions({ name: 'PortalWebsiteConfig' })

const formLoading = ref(false)
const formRef = ref()
const formData = ref<WebsiteConfigVO>({
  websiteName: '',
  websiteLogo: '',
  websiteDescription: '',
  bannerTitle: '',
  bannerSubtitle: '',
  reserveIntro: '',
  reserveAddress: '',
  reserveInfoBackgroundImage: '',
  aboutContent: '',
  aboutSubtitle: '',
  aboutPageHeroImage: '',
  mission: '',
  vision: '',
  coreValues: '',
  establishmentYear: '',
  footerIntro: '',
  contactEmail: '',
  contactPhone: '',
  openHours: '',
  copyrightText: '',
  statCard1Title: '',
  statCard1Description: '',
  statCard1Icon: '',
  statCard1IconColor: '',
  statCard1Image: '',
  statCard2Title: '',
  statCard2Description: '',
  statCard2Icon: '',
  statCard2IconColor: '',
  statCard2Image: '',
  statCard3Title: '',
  statCard3Description: '',
  statCard3Icon: '',
  statCard3IconColor: '',
  statCard3Image: '',
  statCard4Title: '',
  statCard4Description: '',
  statCard4Icon: '',
  statCard4IconColor: '',
  statCard4Image: ''
})

const formRules = ref({
  websiteName: [
    { required: true, message: '网站名称不能为空', trigger: 'blur' }
  ],
  contactEmail: [
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
})

const iconOptions = [
  { label: '叶子', value: 'leaf' },
  { label: '树木', value: 'trees' },
  { label: '用户', value: 'users' },
  { label: '盾牌', value: 'shield' },
  { label: '鸟类', value: 'bird' },
  { label: '兔子', value: 'rabbit' },
  { label: '昆虫', value: 'bug' },
  { label: '地图标记', value: 'map-pin' },
  { label: '日历', value: 'calendar' },
  { label: '生态', value: 'sprout' }
]

const colorOptions = [
  { label: '深绿色', value: 'bg-[#637951] text-white', preview: 'bg-[#637951]' },
  { label: '浅蓝色', value: 'bg-[#7BC5E3] text-[#1a3a1f]', preview: 'bg-[#7BC5E3]' },
  { label: '浅黄色', value: 'bg-[#EEDC96] text-[#3d4a35]', preview: 'bg-[#EEDC96]' },
  { label: '棕色', value: 'bg-[#8B7355] text-white', preview: 'bg-[#8B7355]' },
  { label: '橙色', value: 'bg-[#E67E22] text-white', preview: 'bg-[#E67E22]' },
  { label: '紫色', value: 'bg-[#9B59B6] text-white', preview: 'bg-[#9B59B6]' },
  { label: '深灰色', value: 'bg-[#34495E] text-white', preview: 'bg-[#34495E]' },
  { label: '绿色', value: 'bg-[#27AE60] text-white', preview: 'bg-[#27AE60]' }
]

const getConfig = async () => {
  formLoading.value = true
  try {
    const data = await getWebsiteConfig()
    if (data) {
      formData.value = data
    }
  } finally {
    formLoading.value = false
  }
}

const submitForm = async () => {
  const valid = await formRef.value.validate()
  if (!valid) return

  formLoading.value = true
  try {
    await saveWebsiteConfig(formData.value)
    ElMessage.success('保存成功')
    await getConfig()
  } finally {
    formLoading.value = false
  }
}

onMounted(() => {
  getConfig()
})
</script>

<style scoped>
:deep(.el-form-item__label) {
  font-weight: 500;
}

:deep(.el-card__header) {
  padding: 18px 24px;
  background: linear-gradient(to right, rgba(var(--el-color-primary-rgb), 0.05), transparent);
  border-bottom: 2px solid rgba(var(--el-color-primary-rgb), 0.1);
}

/* Enhanced card spacing for better section separation */
:deep(.el-card) {
  margin-bottom: 48px !important;
  border-radius: 12px;
  transition: all 0.3s ease;
}

:deep(.el-card:hover) {
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
  transform: translateY(-2px);
}

/* Section divider styling */
.section-divider {
  display: flex;
  align-items: center;
  margin: 56px 0 32px 0;
  gap: 16px;
}

.section-badge {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 20px;
  background: linear-gradient(135deg, var(--el-color-primary), var(--el-color-primary-light-3));
  border-radius: 24px;
  box-shadow: 0 4px 16px rgba(var(--el-color-primary-rgb), 0.25);
  flex-shrink: 0;
}

.section-number {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 700;
}

.section-title {
  color: white;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.section-line {
  flex: 1;
  height: 3px;
  background: linear-gradient(to right, var(--el-color-primary-light-5), transparent);
  border-radius: 2px;
}

/* Icon Wrapper */
.icon-wrapper {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

/* Stat Card Container */
.stat-card-container {
  padding: 24px;
  background: linear-gradient(135deg, rgba(var(--el-color-primary-rgb), 0.02), rgba(var(--el-color-primary-rgb), 0.05));
  border-radius: 12px;
  border: 2px solid rgba(var(--el-color-primary-rgb), 0.1);
  transition: all 0.3s ease;
}

.stat-card-container:hover {
  border-color: rgba(var(--el-color-primary-rgb), 0.3);
  box-shadow: 0 4px 12px rgba(var(--el-color-primary-rgb), 0.1);
}

.stat-card-badge {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  color: white;
  margin-right: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}
</style>
