<template>
  <div
    :class="prefixCls"
    class="relative h-[100%] overflow-hidden"
  >
    <!-- Animated Nature Background -->
    <div class="absolute inset-0 bio-gradient-bg">
      <!-- Floating Nature Elements -->
      <div class="floating-elements">
        <div class="leaf leaf-1">
          <svg viewBox="0 0 24 24" fill="currentColor" class="w-8 h-8 text-white/20">
            <path d="M17,8C8,10 5.9,16.17 3.82,21.34L5.71,22L6.66,19.7C7.14,19.87 7.64,20 8,20C19,20 22,3 22,3C21,5 14,5.25 9,6.25C4,7.25 2,11.5 2,13.5C2,15.5 3.75,17.25 3.75,17.25C7,8 17,8 17,8Z"/>
          </svg>
        </div>
        <div class="leaf leaf-2">
          <svg viewBox="0 0 24 24" fill="currentColor" class="w-6 h-6 text-white/15">
            <path d="M17,8C8,10 5.9,16.17 3.82,21.34L5.71,22L6.66,19.7C7.14,19.87 7.64,20 8,20C19,20 22,3 22,3C21,5 14,5.25 9,6.25C4,7.25 2,11.5 2,13.5C2,15.5 3.75,17.25 3.75,17.25C7,8 17,8 17,8Z"/>
          </svg>
        </div>
        <div class="leaf leaf-3">
          <svg viewBox="0 0 24 24" fill="currentColor" class="w-10 h-10 text-white/12">
            <path d="M17,8C8,10 5.9,16.17 3.82,21.34L5.71,22L6.66,19.7C7.14,19.87 7.64,20 8,20C19,20 22,3 22,3C21,5 14,5.25 9,6.25C4,7.25 2,11.5 2,13.5C2,15.5 3.75,17.25 3.75,17.25C7,8 17,8 17,8Z"/>
          </svg>
        </div>
        <div class="bird bird-1">
          <svg viewBox="0 0 24 24" fill="currentColor" class="w-5 h-5 text-white/18">
            <path d="M23,11.5L19.95,10.37C19.69,9.22 19.04,8.56 19.04,8.56C19.04,8.56 16.97,6.3 16.97,6.3C16.97,6.3 14.73,5 11.97,5C11.97,5 8.74,5.67 8.74,5.67L7.44,6.11L8.21,6.6L6.5,7.95L7.32,8.41L5.92,9.19L6.65,9.55L4.27,11.31L5.03,11.71L1,14.5L5,13.5L5.23,13.94L8,12.5L8.23,12.94L12,10.5L12.23,10.94L16,8.5L23,11.5Z"/>
          </svg>
        </div>
        <div class="bird bird-2">
          <svg viewBox="0 0 24 24" fill="currentColor" class="w-4 h-4 text-white/15">
            <path d="M23,11.5L19.95,10.37C19.69,9.22 19.04,8.56 19.04,8.56C19.04,8.56 16.97,6.3 16.97,6.3C16.97,6.3 14.73,5 11.97,5C11.97,5 8.74,5.67 8.74,5.67L7.44,6.11L8.21,6.6L6.5,7.95L7.32,8.41L5.92,9.19L6.65,9.55L4.27,11.31L5.03,11.71L1,14.5L5,13.5L5.23,13.94L8,12.5L8.23,12.94L12,10.5L12.23,10.94L16,8.5L23,11.5Z"/>
          </svg>
        </div>
      </div>
    </div>

    <div class="relative mx-auto h-full flex">
      <!-- Left Panel - Biodiversity Showcase -->
      <div
        :class="`${prefixCls}__left flex-1 relative p-30px lt-xl:hidden overflow-hidden`"
      >
        <div class="relative z-10 h-full flex flex-col">
          <!-- Logo + Title -->
          <div class="flex items-center">
            <div class="w-14 h-14 rounded-2xl bg-white/20 backdrop-blur-sm flex items-center justify-center mr-4 shadow-lg">
              <img alt="" class="h-10 w-10" src="@/assets/imgs/logo.png" />
            </div>
            <div>
              <span class="text-2xl font-bold text-white drop-shadow-lg">{{ underlineToHump(appStore.getTitle) }}</span>
              <div class="text-sm text-white/80 mt-1">生物多样性信息管理平台</div>
            </div>
          </div>

          <!-- Main Content -->
          <div class="flex-1 flex flex-col items-center justify-center">
            <TransitionGroup
              appear
              enter-active-class="animate__animated animate__fadeInUp"
              tag="div"
              class="text-center"
            >
              <!-- Biodiversity Icons Circle -->
              <div key="0" class="bio-icons-circle mb-8">
                <div class="icon-ring">
                  <div class="bio-icon bio-icon-1">
                    <svg viewBox="0 0 24 24" fill="currentColor" class="w-8 h-8">
                      <path d="M13,2.05V4.05C17.39,4.59 20.5,8.58 19.96,12.97C19.5,16.61 16.64,19.5 13,19.93V21.93C18.5,21.38 22.5,16.5 21.95,11C21.5,6.25 17.73,2.5 13,2.05M5.67,19.74C7.18,21 9.04,21.79 11,22V20C9.58,19.82 8.23,19.25 7.1,18.37L5.67,19.74M7.1,5.74C8.22,4.84 9.57,4.26 11,4.06V2.06C9.05,2.25 7.19,3 5.67,4.26L7.1,5.74M5.69,7.1L4.26,5.67C3,7.19 2.25,9.04 2.05,11H4.05C4.24,9.58 4.8,8.23 5.69,7.1M4.06,13H2.06C2.26,14.96 3.03,16.81 4.27,18.33L5.69,16.9C4.81,15.77 4.24,14.42 4.06,13M10,16.5L16,12L10,7.5V16.5Z"/>
                    </svg>
                  </div>
                  <div class="bio-icon bio-icon-2">
                    <svg viewBox="0 0 24 24" fill="currentColor" class="w-8 h-8">
                      <path d="M17,8C8,10 5.9,16.17 3.82,21.34L5.71,22L6.66,19.7C7.14,19.87 7.64,20 8,20C19,20 22,3 22,3C21,5 14,5.25 9,6.25C4,7.25 2,11.5 2,13.5C2,15.5 3.75,17.25 3.75,17.25C7,8 17,8 17,8Z"/>
                    </svg>
                  </div>
                  <div class="bio-icon bio-icon-3">
                    <svg viewBox="0 0 24 24" fill="currentColor" class="w-8 h-8">
                      <path d="M12.5,2C17,2 17.11,5.57 14.75,6.75C13.76,7.24 13.32,8.29 13.13,9.22C13.61,9.42 14.03,9.73 14.35,10.13C18.05,8.13 22.03,8.92 22.03,12.5C22.03,17 18.46,17.1 17.28,14.73C16.78,13.74 15.72,13.3 14.79,13.11C14.59,13.59 14.28,14 13.88,14.34C15.87,18.03 15.08,22 11.5,22C7,22 6.91,18.42 9.27,17.24C10.25,16.75 10.69,15.71 10.89,14.79C10.4,14.59 9.97,14.27 9.65,13.87C5.96,15.85 2,15.07 2,11.5C2,7 5.56,6.89 6.74,9.26C7.24,10.25 8.29,10.68 9.22,10.87C9.41,10.39 9.73,9.97 10.14,9.65C8.15,5.96 8.94,2 12.5,2Z"/>
                    </svg>
                  </div>
                  <div class="bio-icon bio-icon-4">
                    <svg viewBox="0 0 24 24" fill="currentColor" class="w-8 h-8">
                      <path d="M6.05,8.05C5.63,8.05 5.22,8.17 4.86,8.41C4.15,8.9 3.95,9.87 4.41,10.59C4.69,11 5.13,11.27 5.62,11.33L6.12,9.91C5.87,9.84 5.7,9.61 5.7,9.35C5.7,9.04 5.95,8.79 6.26,8.79C6.57,8.79 6.82,9.04 6.82,9.35C6.82,9.64 6.59,9.89 6.3,9.91L5.8,11.33C6.74,11.42 7.55,10.75 7.64,9.81C7.73,8.87 7.06,8.05 6.12,7.96C6.1,7.96 6.07,7.96 6.05,7.96V8.05M9,22V21C9,19.9 9.9,19 11,19H13C14.1,19 15,19.9 15,21V22H9M12,2A9,9 0 0,1 21,11C21,14.03 19.55,16.73 17.31,18.45L16.78,17.89C17,17.29 17.09,16.65 17,16C16.85,14.67 16,13.59 14.96,13.16C14.96,13.16 14.96,13.16 14.96,13.16C14.85,11.58 13.84,10.21 12.36,9.56C11.67,9.26 10.87,9.15 10.09,9.31C9.32,9.46 8.61,9.84 8.07,10.4C6.77,11.76 6.58,13.87 7.58,15.46C7.75,15.73 7.96,15.97 8.2,16.18L7.66,17.64C7.32,17.93 7,18.26 6.73,18.61L6.68,18.45C4.45,16.73 3,14.03 3,11A9,9 0 0,1 12,2M10.53,10.97C10.97,10.85 11.43,10.87 11.85,11.04C12.71,11.38 13.28,12.2 13.32,13.12C12.41,13.08 11.55,13.39 10.92,13.97C10.09,14.77 9.84,15.95 10.27,16.97C9.5,16.89 8.88,16.4 8.57,15.71C8.27,15.05 8.26,14.31 8.54,13.64C8.7,13.24 8.96,12.89 9.29,12.62C9.65,12.32 10.09,12.1 10.53,12V10.97Z"/>
                    </svg>
                  </div>
                </div>
                <div class="center-icon">
                  <svg viewBox="0 0 24 24" fill="currentColor" class="w-12 h-12 text-white">
                    <path d="M12 3l9 8h-2v10h-5v-6H10v6H5V11H3l9-8z" />
                  </svg>
                </div>
              </div>

              <h1 key="1" class="text-4xl font-bold text-white mb-4 drop-shadow-lg">
                守护地球生命
              </h1>
              <p key="2" class="text-xl text-white/90 mb-6 max-w-md">
                保护生物多样性，共建美丽家园
              </p>
              <div key="3" class="flex items-center justify-center space-x-6 text-white/80 text-sm">
                <div class="flex items-center space-x-2">
                  <svg viewBox="0 0 24 24" fill="currentColor" class="w-5 h-5 text-green-300">
                    <path d="M17,8C8,10 5.9,16.17 3.82,21.34L5.71,22L6.66,19.7C7.14,19.87 7.64,20 8,20C19,20 22,3 22,3C21,5 14,5.25 9,6.25C4,7.25 2,11.5 2,13.5C2,15.5 3.75,17.25 3.75,17.25C7,8 17,8 17,8Z"/>
                  </svg>
                  <span>植物物种</span>
                </div>
                <div class="flex items-center space-x-2">
                  <svg viewBox="0 0 24 24" fill="currentColor" class="w-5 h-5 text-amber-300">
                    <path d="M18.5,3.5L20,5L14,11L20,17L18.5,18.5L12.5,12.5L6.5,18.5L5,17L11,11L5,5L6.5,3.5L12.5,9.5L18.5,3.5M12.5,2C13,2.26 13.5,2.62 14,3L12.5,4.5L11,3C11.5,2.62 12,2.26 12.5,2M4.5,12.5C4.24,12 3.88,11.5 3.5,11L5,9.5L6.5,11C6.12,11.5 5.76,12 5.5,12.5H4.5M19.5,12.5C19.24,12 18.88,11.5 18.5,11L20,9.5L21.5,11C21.12,11.5 20.76,12 20.5,12.5H19.5M12.5,22C12,21.74 11.5,21.38 11,21L12.5,19.5L14,21C13.5,21.38 13,21.74 12.5,22Z"/>
                  </svg>
                  <span>动物监测</span>
                </div>
                <div class="flex items-center space-x-2">
                  <svg viewBox="0 0 24 24" fill="currentColor" class="w-5 h-5 text-blue-300">
                    <path d="M20.5,3L20.34,3.03L15,5.1L9,3L3.36,4.9C3.15,4.97 3,5.15 3,5.38V20.5A0.5,0.5 0 0,0 3.5,21L3.66,20.97L9,18.9L15,21L20.64,19.1C20.85,19.03 21,18.85 21,18.62V3.5A0.5,0.5 0 0,0 20.5,3M15,19L9,16.89V5L15,7.11V19Z"/>
                  </svg>
                  <span>GIS地图</span>
                </div>
              </div>
            </TransitionGroup>
          </div>

          <!-- Bottom Stats -->
          <div class="grid grid-cols-3 gap-4 mt-8">
            <div class="stat-card">
              <div class="text-2xl font-bold text-white">3000+</div>
              <div class="text-xs text-white/70">物种记录</div>
            </div>
            <div class="stat-card">
              <div class="text-2xl font-bold text-white">500+</div>
              <div class="text-xs text-white/70">监测样地</div>
            </div>
            <div class="stat-card">
              <div class="text-2xl font-bold text-white">50+</div>
              <div class="text-xs text-white/70">合作机构</div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Panel - Login Form -->
      <div
        class="relative flex-1 p-30px lt-sm:p-10px overflow-x-hidden overflow-y-auto login-right-panel"
      >
        <!-- Top Bar -->
        <div
          class="flex items-center justify-between at-2xl:justify-end at-xl:justify-end mb-8"
          style="color: var(--el-text-color-primary);"
        >
          <div class="flex items-center at-2xl:hidden at-xl:hidden">
            <div class="w-12 h-12 rounded-xl bg-gradient-to-br from-green-500 to-emerald-600 flex items-center justify-center mr-3 shadow-lg">
              <img alt="" class="h-8 w-8" src="@/assets/imgs/logo.png" />
            </div>
            <div>
              <span class="text-lg font-bold text-slate-800 dark:text-white">{{ underlineToHump(appStore.getTitle) }}</span>
              <div class="text-xs text-slate-500 dark:text-slate-400">生物多样性平台</div>
            </div>
          </div>
          <div class="flex items-center justify-end space-x-10px h-48px">
            <ThemeSwitch />
            <LocaleDropdown />
          </div>
        </div>

        <!-- Login Forms Container -->
        <Transition appear enter-active-class="animate__animated animate__fadeIn">
          <div class="login-forms-container">
            <LoginForm />
            <Suspense><MobileForm v-if="loginState === LoginStateEnum.MOBILE" /></Suspense>
            <Suspense><QrCodeForm v-if="loginState === LoginStateEnum.QR_CODE" /></Suspense>
            <Suspense><RegisterForm v-if="loginState === LoginStateEnum.REGISTER" /></Suspense>
            <Suspense><SSOLoginVue v-if="loginState === LoginStateEnum.SSO" /></Suspense>
            <Suspense><ForgetPasswordForm v-if="loginState === LoginStateEnum.RESET_PASSWORD" /></Suspense>
          </div>
        </Transition>
      </div>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { defineAsyncComponent, computed } from 'vue'
import { underlineToHump } from '@/utils'
import { useDesign } from '@/hooks/web/useDesign'
import { useAppStore } from '@/store/modules/app'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { LocaleDropdown } from '@/layout/components/LocaleDropdown'
import LoginForm from './components/LoginForm.vue'
import { LoginStateEnum, useLoginState } from './components/useLogin'

const MobileForm = defineAsyncComponent(() => import('./components/MobileForm.vue'))
const QrCodeForm = defineAsyncComponent(() => import('./components/QrCodeForm.vue'))
const RegisterForm = defineAsyncComponent(() => import('./components/RegisterForm.vue'))
const SSOLoginVue = defineAsyncComponent(() => import('./components/SSOLogin.vue'))
const ForgetPasswordForm = defineAsyncComponent(() => import('./components/ForgetPasswordForm.vue'))

defineOptions({ name: 'Login' })

const { t } = useI18n()
const appStore = useAppStore()
const { getPrefixCls } = useDesign()
const prefixCls = getPrefixCls('login')
const { getLoginState } = useLoginState()
const loginState = computed(() => unref(getLoginState))
</script>

<style lang="scss" scoped>
$prefix-cls: #{$namespace}-login;

.#{$prefix-cls} {
  overflow: auto;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 50%, #e2e8f0 100%);

  &__left {
    background: transparent;
  }
}

// Shadcn-inspired Gradient Background - Slate/Neutral tones for consistency
.bio-gradient-bg {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 25%, #334155 50%, #475569 75%, #64748b 100%);
  
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background: 
      radial-gradient(circle at 20% 80%, rgba(16, 185, 129, 0.12) 0%, transparent 50%),
      radial-gradient(circle at 80% 20%, rgba(59, 130, 246, 0.08) 0%, transparent 50%),
      radial-gradient(circle at 40% 40%, rgba(139, 92, 246, 0.06) 0%, transparent 40%);
  }
}

// Right panel styling - Enhanced visibility with shadcn aesthetic
.login-right-panel {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.98) 0%, rgba(249, 250, 251, 0.98) 100%);
  backdrop-filter: blur(20px);
  box-shadow: -4px 0 24px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
}

// Login forms container
.login-forms-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  max-width: 520px;
  margin: 0 auto;
  padding: 20px 0;
}

// Floating Elements Animation
.floating-elements {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}

.leaf {
  position: absolute;
  animation: float-leaf 20s ease-in-out infinite;
  
  &-1 {
    top: 10%;
    left: 15%;
    animation-delay: 0s;
  }
  
  &-2 {
    top: 60%;
    left: 25%;
    animation-delay: -7s;
  }
  
  &-3 {
    top: 30%;
    right: 20%;
    animation-delay: -14s;
  }
}

.bird {
  position: absolute;
  animation: fly-bird 25s linear infinite;
  
  &-1 {
    top: 20%;
    animation-delay: 0s;
  }
  
  &-2 {
    top: 40%;
    animation-delay: -12s;
  }
}

@keyframes float-leaf {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
    opacity: 0.3;
  }
  25% {
    transform: translateY(-20px) rotate(10deg);
    opacity: 0.5;
  }
  50% {
    transform: translateY(-10px) rotate(-5deg);
    opacity: 0.4;
  }
  75% {
    transform: translateY(-30px) rotate(15deg);
    opacity: 0.5;
  }
}

@keyframes fly-bird {
  0% {
    left: -5%;
    transform: translateY(0) scaleX(1);
  }
  49% {
    transform: translateY(-30px) scaleX(1);
  }
  50% {
    left: 105%;
    transform: translateY(-30px) scaleX(-1);
  }
  100% {
    left: -5%;
    transform: translateY(0) scaleX(-1);
  }
}

// Biodiversity Icons Circle
.bio-icons-circle {
  position: relative;
  width: 200px;
  height: 200px;
  margin: 0 auto;
}

.icon-ring {
  position: absolute;
  inset: 0;
  animation: rotate-ring 30s linear infinite;
}

.bio-icon {
  position: absolute;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(16px);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  border: 1.5px solid rgba(255, 255, 255, 0.25);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &:hover {
    background: rgba(255, 255, 255, 0.25);
    transform: scale(1.1);
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.2);
  }
  
  &-1 {
    top: 0;
    left: 50%;
    transform: translateX(-50%);
  }
  
  &-2 {
    top: 50%;
    right: 0;
    transform: translateY(-50%);
  }
  
  &-3 {
    bottom: 0;
    left: 50%;
    transform: translateX(-50%);
  }
  
  &-4 {
    top: 50%;
    left: 0;
    transform: translateY(-50%);
  }
}

.center-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 88px;
  height: 88px;
  border-radius: 50%;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.95) 0%, rgba(255, 255, 255, 0.85) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.2);
  animation: pulse-glow 3s ease-in-out infinite;
  border: 2px solid rgba(255, 255, 255, 0.3);
  
  svg {
    color: #334155;
  }
}

@keyframes rotate-ring {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

@keyframes pulse-glow {
  0%, 100% {
    box-shadow: 0 10px 40px rgba(16, 185, 129, 0.4);
    transform: translate(-50%, -50%) scale(1);
  }
  50% {
    box-shadow: 0 15px 50px rgba(16, 185, 129, 0.6);
    transform: translate(-50%, -50%) scale(1.05);
  }
}

// Stats Card - Shadcn style with better contrast
.stat-card {
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(16px);
  border-radius: 16px;
  padding: 20px 16px;
  text-align: center;
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  
  &:hover {
    background: rgba(255, 255, 255, 0.2);
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
    border-color: rgba(255, 255, 255, 0.3);
  }
  
  .text-2xl {
    font-weight: 700;
    letter-spacing: -0.02em;
  }
  
  .text-xs {
    opacity: 0.9;
    font-weight: 500;
  }
}

// Dark mode adjustments - Consistent shadcn slate theme
.dark {
  .bio-gradient-bg {
    background: linear-gradient(135deg, #020617 0%, #0f172a 25%, #1e293b 50%, #334155 75%, #475569 100%);
    
    &::before {
      background: 
        radial-gradient(circle at 20% 80%, rgba(16, 185, 129, 0.15) 0%, transparent 50%),
        radial-gradient(circle at 80% 20%, rgba(59, 130, 246, 0.1) 0%, transparent 50%),
        radial-gradient(circle at 40% 40%, rgba(139, 92, 246, 0.08) 0%, transparent 40%);
    }
  }
  
  .#{$prefix-cls} {
    background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #334155 100%);
  }
  
  .login-right-panel {
    background: linear-gradient(135deg, rgba(15, 23, 42, 0.98) 0%, rgba(30, 41, 59, 0.98) 100%);
    backdrop-filter: blur(20px);
    box-shadow: -4px 0 24px rgba(0, 0, 0, 0.3);
  }
  
  .center-icon {
    background: linear-gradient(135deg, rgba(51, 65, 85, 0.95) 0%, rgba(71, 85, 105, 0.85) 100%);
    border-color: rgba(255, 255, 255, 0.15);
    
    svg {
      color: #e2e8f0;
    }
  }
  
  .stat-card {
    background: rgba(255, 255, 255, 0.08);
    border-color: rgba(255, 255, 255, 0.1);
    
    &:hover {
      background: rgba(255, 255, 255, 0.12);
      border-color: rgba(255, 255, 255, 0.15);
    }
  }
}
</style>

<style lang="scss">
.dark .login-form {
  .el-divider__text {
    background-color: transparent;
  }

  .el-card {
    background-color: var(--login-bg-color);
  }
}

// Login form enhancements - Better visibility
.login-form {
  .el-input__wrapper {
    border-radius: 12px !important;
    transition: all 0.3s ease;
    background-color: rgba(255, 255, 255, 0.9) !important;
    border: 1px solid rgba(16, 185, 129, 0.2) !important;
    
    &:hover {
      border-color: rgba(16, 185, 129, 0.5) !important;
      box-shadow: 0 2px 8px rgba(16, 185, 129, 0.15) !important;
    }
    
    &.is-focus {
      border-color: #10b981 !important;
      box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.2) !important;
    }
  }
  
  .el-button--primary {
    background: linear-gradient(135deg, #10b981 0%, #059669 100%) !important;
    border: none !important;
    border-radius: 12px !important;
    height: 48px !important;
    font-size: 16px !important;
    font-weight: 600 !important;
    transition: all 0.3s ease !important;
    box-shadow: 0 4px 12px rgba(16, 185, 129, 0.3) !important;
    
    &:hover {
      background: linear-gradient(135deg, #059669 0%, #047857 100%) !important;
      transform: translateY(-2px);
      box-shadow: 0 6px 20px rgba(16, 185, 129, 0.4) !important;
    }
  }
  
  .el-checkbox__input.is-checked .el-checkbox__inner {
    background-color: #10b981 !important;
    border-color: #10b981 !important;
  }
  
  .el-link--primary {
    color: #10b981 !important;
    font-weight: 500 !important;
    
    &:hover {
      color: #059669 !important;
    }
  }
}

// Dark mode form enhancements
.dark .login-form {
  .el-input__wrapper {
    background-color: rgba(255, 255, 255, 0.1) !important;
    border: 1px solid rgba(16, 185, 129, 0.3) !important;
    
    &:hover {
      border-color: rgba(16, 185, 129, 0.6) !important;
      background-color: rgba(255, 255, 255, 0.15) !important;
    }
    
    &.is-focus {
      border-color: #10b981 !important;
      background-color: rgba(255, 255, 255, 0.15) !important;
      box-shadow: 0 0 0 3px rgba(16, 185, 129, 0.25) !important;
    }
  }
  
  .el-input__inner {
    color: #fff !important;
  }
}
</style>