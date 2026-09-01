<template>
  <ul class="navbar-nav ms-auto gap-lg-3">
    <li class="nav-item">
      <router-link class="nav-link" to="/">首页</router-link>
    </li>
    <li class="nav-item">
      <router-link class="nav-link" to="/species">物种</router-link>
    </li>
    <li class="nav-item">
      <router-link class="nav-link" to="/news">资讯</router-link>
    </li>
    <li class="nav-item">
      <router-link class="nav-link" to="/quiz">测验</router-link>
    </li>
    <li class="nav-item">
      <router-link class="nav-link" to="/user">我的</router-link>
    </li>
  </ul>
</template>
<script setup lang="ts"></script>
<style scoped>
.nav-link {
  font-weight: 500;
  color: #334155 !important;
  position: relative;
  padding: 0.5rem 0 !important;
  margin: 0 0.75rem;
  transition: color 0.15s ease;
}

.nav-link:hover {
  color: #2563eb !important;
}

.router-link-active.nav-link {
  color: #2563eb !important;
}

.router-link-active.nav-link::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 4px;
  height: 2px;
  background: #2563eb;
  border-radius: 2px;
}

@media (max-width: 992px) {
  .navbar-nav {
    gap: 0.5rem;
    padding-top: 1rem;
    border-top: 1px solid #e5e7eb;
  }

  .nav-link {
    margin: 0;
    padding: 0.75rem 0 !important;
  }
}
</style>
