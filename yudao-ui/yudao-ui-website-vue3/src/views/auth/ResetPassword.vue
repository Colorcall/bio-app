<template>
  <section>
    <h2>重置密码</h2>
    <el-card shadow="never">
      <el-form label-width="100px">
        <el-form-item label="账号">
          <el-input placeholder="手机号或邮箱" />
        </el-form-item>
        <el-form-item label="验证码">
          <el-input placeholder="输入验证码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input type="password" placeholder="设置新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary">提交</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </section>
</template>
<script setup lang="ts"></script>
