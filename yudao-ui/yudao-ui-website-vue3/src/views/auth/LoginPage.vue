<template>
  <section>
    <h2>登录</h2>
    <el-card shadow="never">
      <el-form label-width="80px">
        <el-form-item label="账号">
          <el-input placeholder="手机或邮箱" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input type="password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary">登录</el-button>
          <router-link to="/auth/register" class="link">立即注册</router-link>
        </el-form-item>
      </el-form>
    </el-card>
  </section>
</template>

<script setup lang="ts">
</script>

<style scoped>
.link { margin-left: 12px; }
</style>
