<template>
  <el-config-provider>
    <div class="app d-flex flex-column min-vh-100 bg-body">
      <AppHeader />
      <main class="main flex-grow-1 py-5">
        <div class="container">
          <router-view />
        </div>
      </main>
      <AppFooter />
    </div>
  </el-config-provider>
</template>

<script setup lang="ts">
import AppHeader from '@/components/layout/AppHeader.vue'
import AppFooter from '@/components/layout/AppFooter.vue'
</script>

<style scoped>
.app {
  background: var(--bg);
}

.main {
  min-height: 60vh;
}

@media (max-width: 640px) {
  .main {
    padding: var(--space-6) 0 !important;
  }
}
</style>
