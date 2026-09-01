<template>
  <div class="user-layout">
    <el-menu class="user-menu" router>
      <el-menu-item index="/user">仪表盘</el-menu-item>
      <el-menu-item index="/user/profile">个人资料</el-menu-item>
    </el-menu>
    <div class="user-content">
      <router-view />
    </div>
  </div>
</template>
<script setup lang="ts"></script>
<style scoped>
.user-layout { display:flex; gap:24px; }
.user-menu { width:200px; }
.user-content { flex:1; }
</style>
