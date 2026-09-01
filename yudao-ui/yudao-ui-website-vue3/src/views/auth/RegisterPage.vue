<template>
  <section>
    <h2>注册</h2>
    <el-card shadow="never">
      <el-form label-width="100px">
        <el-form-item label="手机">
          <el-input placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input type="password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input type="password" placeholder="再次输入密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary">注册</el-button>
          <router-link to="/auth/login" class="link">已有账号？登录</router-link>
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
