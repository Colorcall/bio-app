<template>
  <div v-show="getShow" class="login-form-wrapper">
    <!-- Card Container with shadcn-style -->
    <div class="login-card">
      <el-form
        ref="formLogin"
        :model="loginData.loginForm"
        :rules="LoginRules"
        class="login-form"
        label-position="top"
        label-width="120px"
        size="large"
      >
        <!-- Header Section -->
        <div class="login-header">
          <LoginFormTitle style="width: 100%" />
          <p class="login-subtitle">欢迎回来，请登录您的账户</p>
        </div>

        <!-- Form Fields with improved spacing -->
        <div class="login-form-content">
          <el-form-item v-if="loginData.tenantEnable === 'true'" prop="tenantName" class="form-item-enhanced">
            <template #label>
              <span class="form-label">用户名称</span>
            </template>
            <el-input
              v-model="loginData.loginForm.tenantName"
              :placeholder="t('login.tenantNamePlaceholder')"
              :prefix-icon="iconHouse"
              class="enhanced-input"
              link
              type="primary"
            />
          </el-form-item>

          <el-form-item prop="username" class="form-item-enhanced">
            <template #label>
              <span class="form-label">用户名</span>
            </template>
            <el-input
              v-model="loginData.loginForm.username"
              :placeholder="t('login.usernamePlaceholder')"
              :prefix-icon="iconAvatar"
              class="enhanced-input"
            />
          </el-form-item>

          <el-form-item prop="password" class="form-item-enhanced">
            <template #label>
              <span class="form-label">密码</span>
            </template>
            <el-input
              v-model="loginData.loginForm.password"
              :placeholder="t('login.passwordPlaceholder')"
              :prefix-icon="iconLock"
              class="enhanced-input"
              show-password
              type="password"
              @keyup.enter="getCode()"
            />
          </el-form-item>

          <!-- Remember & Forget Row -->
          <div class="remember-forget-row">
            <el-checkbox v-model="loginData.loginForm.rememberMe" class="remember-checkbox">
              {{ t('login.remember') }}
            </el-checkbox>
            <el-link
              type="primary"
              class="forget-link"
              @click="setLoginState(LoginStateEnum.RESET_PASSWORD)"
            >
              {{ t('login.forgetPassword') }}
            </el-link>
          </div>

          <!-- Login Button -->
          <el-form-item class="login-button-item">
            <XButton
              :loading="loginLoading"
              :title="t('login.login')"
              class="w-[100%] login-button-enhanced"
              type="primary"
              @click="getCode()"
            />
          </el-form-item>

          <Verify
            v-if="loginData.captchaEnable === 'true'"
            ref="verify"
            :captchaType="captchaType"
            :imgSize="{ width: '400px', height: '200px' }"
            mode="pop"
            @success="handleLogin"
          />

          <!-- Alternative Login Methods -->
          <div class="alternative-methods">
            <el-button
              class="alt-method-btn"
              @click="setLoginState(LoginStateEnum.MOBILE)"
            >
              <Icon icon="ep:iphone" :size="18" class="mr-2" />
              {{ t('login.btnMobile') }}
            </el-button>
            <el-button
              class="alt-method-btn"
              @click="setLoginState(LoginStateEnum.QR_CODE)"
            >
              <Icon icon="ep:qr-code" :size="18" class="mr-2" />
              {{ t('login.btnQRCode') }}
            </el-button>
            <el-button
              class="alt-method-btn"
              @click="setLoginState(LoginStateEnum.REGISTER)"
            >
              <Icon icon="ep:user-filled" :size="18" class="mr-2" />
              {{ t('login.btnRegister') }}
            </el-button>
          </div>

          <!-- Social Login -->
          <div class="social-login-section">
            <div class="divider-with-text">
              <span class="divider-text">{{ t('login.otherLogin') }}</span>
            </div>
            <div class="social-icons">
              <div
                v-for="(item, key) in socialList"
                :key="key"
                class="social-icon-wrapper"
                @click="doSocialLogin(item.type)"
              >
                <Icon
                  :icon="item.icon"
                  :size="24"
                  class="social-icon"
                />
              </div>
            </div>
          </div>
        </div>
      </el-form>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { ElLoading } from 'element-plus'
import LoginFormTitle from './LoginFormTitle.vue'
import type { RouteLocationNormalizedLoaded } from 'vue-router'

import { useIcon } from '@/hooks/web/useIcon'

import * as authUtil from '@/utils/auth'
import { usePermissionStore } from '@/store/modules/permission'
import * as LoginApi from '@/api/login'
import { LoginStateEnum, useFormValid, useLoginState } from './useLogin'

defineOptions({ name: 'LoginForm' })

const { t } = useI18n()
const message = useMessage()
const iconHouse = useIcon({ icon: 'ep:house' })
const iconAvatar = useIcon({ icon: 'ep:avatar' })
const iconLock = useIcon({ icon: 'ep:lock' })
const formLogin = ref()
const { validForm } = useFormValid(formLogin)
const { setLoginState, getLoginState } = useLoginState()
const { currentRoute, push } = useRouter()
const permissionStore = usePermissionStore()
const redirect = ref<string>('')
const loginLoading = ref(false)
const verify = ref()
const captchaType = ref('blockPuzzle') // blockPuzzle 滑块 clickWord 点击文字

const getShow = computed(() => unref(getLoginState) === LoginStateEnum.LOGIN)

const LoginRules = {
  tenantName: [required],
  username: [required],
  password: [required]
}
const loginData = reactive({
  isShowPassword: false,
  captchaEnable: import.meta.env.VITE_APP_CAPTCHA_ENABLE,
  tenantEnable: import.meta.env.VITE_APP_TENANT_ENABLE,
  loginForm: {
    tenantName: import.meta.env.VITE_APP_DEFAULT_LOGIN_TENANT || '',
    username: import.meta.env.VITE_APP_DEFAULT_LOGIN_USERNAME || '',
    password: import.meta.env.VITE_APP_DEFAULT_LOGIN_PASSWORD || '',
    captchaVerification: '',
    rememberMe: true // 默认记录我。如果不需要，可手动修改
  }
})

const socialList = [
  { icon: 'ant-design:wechat-filled', type: 30 },
  { icon: 'ant-design:dingtalk-circle-filled', type: 20 },
  { icon: 'ant-design:github-filled', type: 0 },
  { icon: 'ant-design:alipay-circle-filled', type: 0 }
]

// 获取验证码
const getCode = async () => {
  // 情况一，未开启：则直接登录
  if (loginData.captchaEnable === 'false') {
    await handleLogin({})
  } else {
    // 情况二，已开启：则展示验证码；只有完成验证码的情况，才进行登录
    // 弹出验证码
    verify.value.show()
  }
}
// 获取租户 ID
const getTenantId = async () => {
  if (loginData.tenantEnable === 'true') {
    const tenantName = loginData.loginForm.tenantName
    if (!tenantName || !tenantName.trim()) {
      throw new Error('请输入租户名称')
    }
    const res = await LoginApi.getTenantIdByName(tenantName)
    if (!res) {
      throw new Error('租户名称不存在')
    }
    authUtil.setTenantId(res)
  }
}
// 记住我
const getLoginFormCache = () => {
  const loginForm = authUtil.getLoginForm()
  if (loginForm) {
    loginData.loginForm = {
      ...loginData.loginForm,
      username: loginForm.username ? loginForm.username : loginData.loginForm.username,
      password: loginForm.password ? loginForm.password : loginData.loginForm.password,
      rememberMe: loginForm.rememberMe,
      tenantName: loginForm.tenantName ? loginForm.tenantName : loginData.loginForm.tenantName
    }
  }
}
// 根据域名，获得租户信息
const getTenantByWebsite = async () => {
  const website = location.host
  const res = await LoginApi.getTenantByWebsite(website)
  if (res) {
    loginData.loginForm.tenantName = res.name
    authUtil.setTenantId(res.id)
  }
}
const loading = ref() // ElLoading.service 返回的实例
// 登录
const handleLogin = async (params: any) => {
  // Guard: If captcha is enabled but captchaVerification is missing, show error and return
  if (loginData.captchaEnable === 'true' && (!params.captchaVerification || params.captchaVerification === '')) {
    ElMessage.error('请先完成验证码验证')
    loginLoading.value = false
    return
  }
  loginLoading.value = true
  try {
    await getTenantId()
    const data = await validForm()
    if (!data) {
      return
    }
    const loginDataLoginForm = { ...loginData.loginForm }
    loginDataLoginForm.captchaVerification = params.captchaVerification
    const res = await LoginApi.login(loginDataLoginForm)
    if (!res) {
      return
    }
    loading.value = ElLoading.service({
      lock: true,
      text: '正在加载系统中...',
      background: 'rgba(0, 0, 0, 0.7)'
    })
    if (loginDataLoginForm.rememberMe) {
      authUtil.setLoginForm(loginDataLoginForm)
    } else {
      authUtil.removeLoginForm()
    }
    authUtil.setToken(res)
    if (!redirect.value) {
      redirect.value = '/'
    }
    // 判断是否为SSO登录
    if (redirect.value.indexOf('sso') !== -1) {
      window.location.href = window.location.href.replace('/login?redirect=', '')
    } else {
      await push({ path: redirect.value || permissionStore.addRouters[0].path })
    }
  } catch (err: any) {
    message.error(err?.message || err || '登录失败，请稍后重试')
    console.error('Login error:', err)
  } finally {
    loginLoading.value = false
    if (loading.value && typeof loading.value.close === 'function') {
      loading.value.close();
    }
  }
}

// 社交登录
const doSocialLogin = async (type: number) => {
  if (type === 0) {
    message.error('此方式未配置')
  } else {
    loginLoading.value = true
    if (loginData.tenantEnable === 'true') {
      // 尝试先通过 tenantName 获取租户
      await getTenantId()
      // 如果获取不到，则需要弹出提示，进行处理
      if (!authUtil.getTenantId()) {
        try {
          const data = await message.prompt('请输入租户名称', t('common.reminder'))
          if (data?.action !== 'confirm') throw 'cancel'
          const res = await LoginApi.getTenantIdByName(data.value)
          authUtil.setTenantId(res)
        } catch (error) {
          if (error === 'cancel') return
        } finally {
          loginLoading.value = false
        }
      }
    }
    // 计算 redirectUri
    // 注意: type、redirect 需要先 encode 一次，否则钉钉回调会丢失。
    // 配合 social-login.vue#getUrlValue() 使用
    const redirectUri =
      location.origin +
      '/social-login?' +
      encodeURIComponent(`type=${type}&redirect=${redirect.value || '/'}`)

    // 进行跳转
    window.location.href = await LoginApi.socialAuthRedirect(type, encodeURIComponent(redirectUri))
  }
}
watch(
  () => currentRoute.value,
  (route: RouteLocationNormalizedLoaded) => {
    redirect.value = route?.query?.redirect as string
  },
  {
    immediate: true
  }
)
onMounted(() => {
  getLoginFormCache()
  getTenantByWebsite()
})
</script>

<style lang="scss" scoped>
// Shadcn-inspired Login Form Styles
.login-form-wrapper {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-card {
  width: 100%;
  max-width: 440px;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 40px 36px;
  box-shadow: 
    0 0 0 1px rgba(0, 0, 0, 0.03),
    0 2px 4px rgba(0, 0, 0, 0.05),
    0 12px 24px rgba(0, 0, 0, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.8);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    box-shadow: 
      0 0 0 1px rgba(0, 0, 0, 0.04),
      0 4px 8px rgba(0, 0, 0, 0.06),
      0 16px 32px rgba(0, 0, 0, 0.12);
  }
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.login-subtitle {
  margin-top: 12px;
  font-size: 14px;
  color: #64748b;
  font-weight: 400;
  line-height: 1.5;
}

.login-form-content {
  width: 100%;
}

// Enhanced Form Items
.form-item-enhanced {
  margin-bottom: 24px;

  :deep(.el-form-item__label) {
    padding-bottom: 8px;
    font-weight: 500;
    font-size: 14px;
    color: #1e293b;
    line-height: 1.5;
  }
}

.form-label {
  font-weight: 500;
  font-size: 14px;
  color: #1e293b;
}

// Enhanced Inputs with shadcn style
:deep(.enhanced-input) {
  .el-input__wrapper {
    border-radius: 10px !important;
    border: 1.5px solid #e2e8f0 !important;
    background: #ffffff !important;
    box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05) !important;
    padding: 8px 12px !important;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1) !important;

    &:hover {
      border-color: #cbd5e1 !important;
      box-shadow: 0 2px 4px rgba(0, 0, 0, 0.08) !important;
    }

    &.is-focus {
      border-color: #10b981 !important;
      box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.1) !important;
    }
  }

  .el-input__inner {
    font-size: 15px;
    height: 40px;
    line-height: 40px;
  }

  .el-input__prefix {
    font-size: 18px;
    color: #64748b;
  }
}

// Remember & Forget Row
.remember-forget-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  margin-top: -8px;
}

.remember-checkbox {
  :deep(.el-checkbox__label) {
    font-size: 14px;
    color: #64748b;
    font-weight: 400;
  }

  :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
    background-color: #10b981 !important;
    border-color: #10b981 !important;
  }
}

.forget-link {
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;

  &:hover {
    text-decoration: underline;
  }
}

// Enhanced Login Button
.login-button-item {
  margin-bottom: 20px;
}

:deep(.login-button-enhanced) {
  height: 48px !important;
  border-radius: 10px !important;
  font-size: 15px !important;
  font-weight: 600 !important;
  background: linear-gradient(135deg, #10b981 0%, #059669 100%) !important;
  border: none !important;
  box-shadow: 0 4px 12px rgba(16, 185, 129, 0.3) !important;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1) !important;

  &:hover {
    background: linear-gradient(135deg, #059669 0%, #047857 100%) !important;
    transform: translateY(-1px);
    box-shadow: 0 6px 20px rgba(16, 185, 129, 0.4) !important;
  }

  &:active {
    transform: translateY(0);
  }
}

// Alternative Methods
.alternative-methods {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 24px;
}

.alt-method-btn {
  height: 40px;
  border-radius: 8px;
  border: 1.5px solid #e2e8f0;
  background: #ffffff;
  color: #64748b;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 12px;

  &:hover {
    border-color: #10b981;
    color: #10b981;
    background: rgba(16, 185, 129, 0.05);
  }

  :deep(.iconify) {
    margin-right: 4px;
  }
}

// Social Login Section
.social-login-section {
  margin-top: 28px;
}

.divider-with-text {
  position: relative;
  text-align: center;
  margin-bottom: 20px;

  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 50%;
    width: 100%;
    height: 1px;
    background: linear-gradient(to right, transparent, #e2e8f0 20%, #e2e8f0 80%, transparent);
  }
}

.divider-text {
  position: relative;
  display: inline-block;
  padding: 0 16px;
  background: rgba(255, 255, 255, 0.98);
  font-size: 13px;
  color: #94a3b8;
  font-weight: 500;
  z-index: 1;
}

.social-icons {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
}

.social-icon-wrapper {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  border: 1.5px solid #e2e8f0;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    border-color: #10b981;
    background: rgba(16, 185, 129, 0.05);
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);

    .social-icon {
      color: #10b981 !important;
    }
  }
}

.social-icon {
  color: #64748b;
  transition: color 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

// Dark Mode Styles
.dark {
  .login-card {
    background: rgba(15, 23, 42, 0.95);
    border: 1px solid rgba(255, 255, 255, 0.1);
    box-shadow: 
      0 0 0 1px rgba(255, 255, 255, 0.05),
      0 2px 4px rgba(0, 0, 0, 0.2),
      0 12px 24px rgba(0, 0, 0, 0.3);
  }

  .login-subtitle {
    color: #94a3b8;
  }

  .form-label {
    color: #e2e8f0;
  }

  :deep(.form-item-enhanced .el-form-item__label) {
    color: #e2e8f0;
  }

  :deep(.enhanced-input) {
    .el-input__wrapper {
      background: rgba(30, 41, 59, 0.6) !important;
      border-color: rgba(255, 255, 255, 0.1) !important;

      &:hover {
        border-color: rgba(255, 255, 255, 0.2) !important;
        background: rgba(30, 41, 59, 0.8) !important;
      }

      &.is-focus {
        border-color: #10b981 !important;
        background: rgba(30, 41, 59, 0.8) !important;
      }
    }

    .el-input__inner {
      color: #e2e8f0;
    }

    .el-input__prefix {
      color: #94a3b8;
    }
  }

  .remember-checkbox :deep(.el-checkbox__label) {
    color: #94a3b8;
  }

  .alt-method-btn {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.1);
    color: #94a3b8;

    &:hover {
      background: rgba(16, 185, 129, 0.1);
      border-color: #10b981;
      color: #10b981;
    }
  }

  .divider-with-text::before {
    background: linear-gradient(to right, transparent, rgba(255, 255, 255, 0.1) 20%, rgba(255, 255, 255, 0.1) 80%, transparent);
  }

  .divider-text {
    background: rgba(15, 23, 42, 0.95);
    color: #64748b;
  }

  .social-icon-wrapper {
    background: rgba(30, 41, 59, 0.6);
    border-color: rgba(255, 255, 255, 0.1);

    &:hover {
      background: rgba(16, 185, 129, 0.1);
      border-color: #10b981;
    }
  }

  .social-icon {
    color: #94a3b8;
  }
}

// Responsive adjustments
@media (max-width: 768px) {
  .login-card {
    padding: 32px 24px;
    border-radius: 20px;
  }

  .alternative-methods {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .alt-method-btn {
    width: 100%;
  }
}
</style>
