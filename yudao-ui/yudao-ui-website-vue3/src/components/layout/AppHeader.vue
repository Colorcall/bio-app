<template>
  <header class="header sticky-top shadow-sm bg-white">
    <nav class="navbar navbar-expand-lg navbar-light bg-white py-3">
      <div class="container">
        <router-link to="/" class="navbar-brand fw-bold text-primary d-flex align-items-center">
          <img v-if="tenant.logo" :src="tenant.logo" alt="logo" class="brand-logo me-2" />
          <span>{{ tenant.name || 'Biodiversity' }}</span>
        </router-link>
        <button
          class="navbar-toggler"
          type="button"
          data-bs-toggle="collapse"
          data-bs-target="#mainNav"
          aria-controls="mainNav"
          aria-expanded="false"
          aria-label="Toggle navigation"
        >
          <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
          <AppNavigation />
        </div>
      </div>
    </nav>
  </header>
</template>
<script setup lang="ts">
import AppNavigation from './AppNavigation.vue'
import { useTenantStore } from '@/stores/tenant'
import { getCurrentTenant } from '@/api/tenant'
import { onMounted } from 'vue'

const store = useTenantStore()
const tenant = store

onMounted(async () => {
  try {
    const { data } = await getCurrentTenant()
    if (data) {
      store.setTenantInfo({ name: data.name, logo: data.logo })
    }
  } catch (e) {
    // ignore
  }
})
</script>
<style scoped>
.header {
  border-bottom: 1px solid #edf2f7;
}

.navbar-brand {
  letter-spacing: 0.5px;
}

.brand-logo {
  height: 28px;
  width: auto;
}

.navbar-toggler {
  border-color: rgba(0, 0, 0, 0.1);
}

.navbar-toggler:focus {
  box-shadow: none;
}
</style>
