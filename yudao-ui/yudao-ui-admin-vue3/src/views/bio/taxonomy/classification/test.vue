<template>
  <div>
    <h1>分类信息管理测试页面</h1>
    <p>当前时间: {{ currentTime }}</p>
    <p>页面渲染正常!</p>
    <el-button @click="testAlert">测试按钮</el-button>
  </div>
</template>

<script lang="ts" setup>
import { ref, onMounted } from 'vue'

defineOptions({ name: 'ClassificationTest' })

const currentTime = ref('')

const testAlert = () => {
  alert('测试按钮工作正常!')
}

onMounted(() => {
  currentTime.value = new Date().toLocaleString()
  console.log('分类信息管理测试页面已挂载')
})
</script>
