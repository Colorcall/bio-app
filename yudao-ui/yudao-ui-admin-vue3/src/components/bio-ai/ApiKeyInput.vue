<template>
  <div class="api-key-input">
    <el-input
      v-model="inputValue"
      :type="showKey ? 'text' : 'password'"
      :placeholder="placeholder"
      :disabled="disabled"
      clearable
    >
      <template #suffix>
        <el-icon class="toggle-btn" @click="showKey = !showKey">
          <View v-if="showKey" />
          <Hide v-else />
        </el-icon>
      </template>
    </el-input>
    <div v-if="verifyStatus" class="verify-status">
      <el-tag v-if="verifyStatus === 'success'" type="success" size="small">
        <el-icon><CircleCheck /></el-icon>
        已验证
      </el-tag>
      <el-tag v-else-if="verifyStatus === 'failed'" type="danger" size="small">
        <el-icon><CircleClose /></el-icon>
        验证失败
      </el-tag>
      <el-tag v-else-if="verifyStatus === 'verifying'" type="warning" size="small">
        <el-icon class="is-loading"><Loading /></el-icon>
        验证中
      </el-tag>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { View, Hide, CircleCheck, CircleClose, Loading } from '@element-plus/icons-vue'

interface Props {
  modelValue?: string
  placeholder?: string
  disabled?: boolean
  verifyStatus?: 'success' | 'failed' | 'verifying' | null
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '请输入 API Key',
  disabled: false,
  verifyStatus: null
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const showKey = ref(false)

const inputValue = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})
</script>

<style lang="scss" scoped>
.api-key-input {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;

  .el-input {
    flex: 1;
  }

  .toggle-btn {
    cursor: pointer;
    color: #909399;

    &:hover {
      color: #409eff;
    }
  }

  .verify-status {
    flex-shrink: 0;

    .is-loading {
      animation: rotate 1s linear infinite;
    }

    @keyframes rotate {
      from { transform: rotate(0deg); }
      to { transform: rotate(360deg); }
    }
  }
}
</style>
