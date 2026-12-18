<template>
  <FieldMap v-if="options" ref="map" :entry-action="options.action" :survey-kind="options.surveyKind"
    :survey-record-id="options.recordId" />
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { onBackPress, onLoad } from '@dcloudio/uni-app';
import FieldMap from '@/components/FieldMap.vue';

// Dedicated links from survey details still open a full-screen, back-navigable map.
const options = ref<{ action?: string; surveyKind?: string; recordId?: string }>();
const map = ref<{ dismissPanel: () => boolean } | null>(null);
onLoad(query => {
  options.value = {
    action: String(query?.action || ''),
    surveyKind: String(query?.surveyKind || ''),
    recordId: String(query?.recordId || '')
  };
});
onBackPress(event => event.from !== 'navigateBack' && !!map.value?.dismissPanel());
</script>
