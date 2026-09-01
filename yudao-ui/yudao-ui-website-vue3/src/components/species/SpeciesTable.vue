<template>
  <el-table :data="list" size="small" border>
    <el-table-column prop="name" label="名称" min-width="160">
      <template #default="{ row }">
        <router-link :to="getDetailPath(row)">{{ row.name || row.commonName || '-' }}</router-link>
      </template>
    </el-table-column>
    <el-table-column prop="latinName" label="学名" min-width="160" />
    <el-table-column prop="family" label="科" min-width="120" />
    <el-table-column prop="genus" label="属" min-width="120" />
  </el-table>
</template>

<script setup lang="ts">
const props = defineProps<{ list: any[]; type: 'plant' | 'animal' | 'fungi' }>()
function getDetailPath(row: any) {
  const id = row?.id || row?.speciesId || row?.uuid || ''
  return `/species/detail/${props.type}/${id}`
}
</script>
