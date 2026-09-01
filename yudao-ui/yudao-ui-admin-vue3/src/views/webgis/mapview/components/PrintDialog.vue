<template>
  <el-dialog
  :model-value="visible"
  @update:model-value="val => emit('update:visible', val)"
  title="地图导出选项"
  width="600px"
  :close-on-click-modal="false"
>
    <el-form :model="localPrintOptions" label-width="120px" label-position="left">
      <!-- Format Selection -->
      <el-form-item label="导出格式">
        <el-select v-model="localPrintOptions.format" style="width: 100%">
          <el-option
            v-for="format in exportFormats"
            :key="format.value"
            :label="format.label"
            :value="format.value"
          />
        </el-select>
      </el-form-item>
      <!-- Paper Size -->
      <el-form-item label="纸张大小">
        <el-select v-model="localPrintOptions.paperSize" style="width: 100%">
          <el-option
            v-for="size in paperSizes"
            :key="size.value"
            :label="size.label"
            :value="size.value"
          />
        </el-select>
      </el-form-item>
      <!-- Orientation -->
      <el-form-item label="方向">
        <el-radio-group v-model="localPrintOptions.orientation">
          <el-radio value="portrait">纵向</el-radio>
          <el-radio value="landscape">横向</el-radio>
        </el-radio-group>
      </el-form-item>
      <!-- DPI Setting (for quality) -->
      <el-form-item label="分辨率 (DPI)">
        <el-slider
          v-model="localPrintOptions.dpi"
          :min="72"
          :max="300"
          :step="1"
          show-input
        />
      </el-form-item>
      <!-- Custom Dimensions (only for custom paper size) -->
      <template v-if="localPrintOptions.paperSize === 'custom'">
        <el-form-item label="宽度 (px)">
          <el-input-number v-model="localPrintOptions.width" :min="100" :max="4000" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="高度 (px)">
          <el-input-number v-model="localPrintOptions.height" :min="100" :max="4000" :step="10" style="width: 100%" />
        </el-form-item>
      </template>
      <!-- Title -->
      <el-form-item label="显示标题">
        <el-switch v-model="localPrintOptions.showTitle" />
      </el-form-item>
      <el-form-item label="标题" v-if="localPrintOptions.showTitle">
        <el-input v-model="localPrintOptions.title" />
      </el-form-item>
      <!-- Map Elements -->
      <el-form-item label="显示比例尺">
        <el-switch v-model="localPrintOptions.showScale" />
      </el-form-item>
      <!-- Image quality for JPG -->
      <el-form-item label="图像质量" v-if="localPrintOptions.format === 'jpg'">
        <el-slider
          v-model="localPrintOptions.quality"
          :min="0.1"
          :max="1"
          :step="0.1"
          show-input
        />
      </el-form-item>
    </el-form>
    <!-- Dialog Footer -->
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="onCancel">取消</el-button>
        <el-button type="primary" @click="onPrint">导出地图</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch, toRefs } from 'vue';

const props = defineProps({
  visible: Boolean,
  printOptions: Object,
  exportFormats: Array,
  paperSizes: Array
});
const emit = defineEmits(['update:visible', 'print', 'cancel', 'update:printOptions']);

// Local copy of printOptions
const localPrintOptions = reactive({ ...props.printOptions });

// Sync prop changes to local state
watch(() => props.printOptions, (newVal) => {
  Object.assign(localPrintOptions, newVal);
}, { deep: true });

// Emit changes to parent
watch(localPrintOptions, (newVal) => {
  emit('update:printOptions', { ...newVal });
}, { deep: true });

const onCancel = () => {
  emit('update:visible', false);
  emit('cancel');
};
const onPrint = () => {
  emit('print');
};
</script>

<style scoped>
.dialog-footer {
  text-align: right;
  margin-top: 15px;
}
</style>
