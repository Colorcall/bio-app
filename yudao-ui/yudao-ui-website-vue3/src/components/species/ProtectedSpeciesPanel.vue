<template>
  <div class="protected-panel">
    <div v-if="species.length === 0" class="empty-state">
      <Shield :size="48" :stroke-width="1.5" />
      <p>暂无珍稀保护物种数据</p>
    </div>
    
    <div v-else class="species-grid">
      <div
        v-for="(item, index) in species"
        :key="item.id || item.uuid || index"
        class="grid-card animate-fade-in"
        :class="`card-${getType(item)}`"
        :style="{ animationDelay: `${index * 0.08}s` }"
      >
        <router-link :to="detailPath(item)" class="card-link">
          <!-- Type Badge -->
          <div class="type-badge" :class="`badge-${getType(item)}`">
            <component :is="getTypeIcon(item)" :size="16" :stroke-width="2" />
            <span>{{ getTypeLabel(item) }}</span>
          </div>
          
          <!-- Image -->
          <div class="card-image">
            <img :src="getImage(item)" :alt="getName(item)" />
          </div>
          
          <!-- Content -->
          <div class="card-content">
            <h3 class="species-name">{{ getName(item) }}</h3>
            <p v-if="getLatinName(item)" class="latin-name">{{ getLatinName(item) }}</p>
            
            <!-- Status and Info -->
            <div class="card-footer">
              <div v-if="getStatusLabel(item)" class="status-badge" :class="getStatusClass(item)">
                <Shield :size="12" :stroke-width="2.5" />
                <span>{{ getStatusLabel(item) }}</span>
              </div>
              <div v-if="getFamilyName(item)" class="family-tag">
                {{ getFamilyName(item) }}
              </div>
            </div>
          </div>
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Shield, Sprout, Bug, Flower2 } from 'lucide-vue-next'

const props = defineProps<{
  species: any[]
  type?: 'plant' | 'animal' | 'fungi'
}>()

const typeIcons = {
  plant: Sprout,
  animal: Bug,
  fungi: Flower2
}

function getImage(item: any): string {
  return item?.thumbnail || item?.cover || item?.imageUrl || item?.image1 || 
         'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="400" height="300"%3E%3Crect fill="%23f3f4f6" width="400" height="300"/%3E%3Ctext x="50%25" y="50%25" text-anchor="middle" dy=".3em" fill="%239ca3af" font-family="sans-serif" font-size="18"%3E暂无图片%3C/text%3E%3C/svg%3E'
}

function getName(item: any): string {
  return item?.name || item?.commonName || item?.title || '未知物种'
}

function getLatinName(item: any): string {
  return item?.latinName || item?.scientificName || ''
}

function getType(item: any): string {
  // Try to detect from item data first
  const itemType = item?.type || item?.category || item?.speciesType
  if (itemType) {
    const normalized = String(itemType).toLowerCase()
    if (normalized.includes('plant') || normalized.includes('植物')) return 'plant'
    if (normalized.includes('animal') || normalized.includes('动物')) return 'animal'
    if (normalized.includes('fungi') || normalized.includes('真菌')) return 'fungi'
  }
  // Fallback to props or default
  return props.type || 'plant'
}

function getTypeLabel(item: any): string {
  const type = getType(item)
  const labels = { plant: '植物', animal: '动物', fungi: '真菌' }
  return labels[type as keyof typeof labels] || '物种'
}

function getTypeIcon(item: any) {
  const type = getType(item)
  return typeIcons[type as keyof typeof typeIcons] || Sprout
}

function getFamilyName(item: any): string {
  return item?.family || item?.familyName || ''
}

function detailPath(item: any): string {
  const id = item?.id ?? item?.speciesId ?? item?.uuid ?? ''
  const type = getType(item)
  return `/species/detail/${type}/${id}`
}

function normalizeStatus(s: string): string {
  const v = String(s || '').toUpperCase()
  if (/CR|极危/.test(v)) return 'CR'
  if (/EN|濒危/.test(v)) return 'EN'
  if (/VU|易危/.test(v)) return 'VU'
  if (/NT|近危/.test(v)) return 'NT'
  if (/国家一级|一级/.test(v)) return 'L1'
  if (/国家二级|二级/.test(v)) return 'L2'
  return ''
}

function getStatusLabel(item: any): string {
  const raw = item?.endangeredLevel || item?.iucn || item?.protectionLevel || item?.status || ''
  const code = normalizeStatus(raw)
  switch (code) {
    case 'CR': return '极危物种'
    case 'EN': return '濒危物种'
    case 'VU': return '易危物种'
    case 'NT': return '近危物种'
    case 'L1': return '国家一级保护'
    case 'L2': return '国家二级保护'
    default: return '受保护物种'
  }
}

function getStatusClass(item: any): string {
  const raw = item?.endangeredLevel || item?.iucn || item?.protectionLevel || item?.status || ''
  const code = normalizeStatus(raw)
  return code ? `status-${code.toLowerCase()}` : 'status-default'
}
</script>

<style scoped>
.protected-panel {
  width: 100%;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-16) var(--space-4);
  color: var(--text-light);
  background: var(--bg-subtle);
  border-radius: var(--radius-lg);
  border: 2px dashed var(--border);
}

.empty-state p {
  margin: var(--space-4) 0 0;
  font-size: var(--text-base);
}

.species-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-4);
}

.grid-card {
  position: relative;
  border-radius: var(--radius-lg);
  overflow: hidden;
  background: var(--bg);
  border: 2px solid var(--border);
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
}

.grid-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}

.card-plant {
  border-color: var(--green-light);
}

.card-animal {
  border-color: var(--blue-light);
}

.card-fungi {
  border-color: var(--purple-light);
}

.grid-card:hover.card-plant {
  border-color: var(--green);
  box-shadow: 0 8px 24px rgba(34, 197, 94, 0.15);
}

.grid-card:hover.card-animal {
  border-color: var(--blue);
  box-shadow: 0 8px 24px rgba(59, 130, 246, 0.15);
}

.grid-card:hover.card-fungi {
  border-color: var(--purple);
  box-shadow: 0 8px 24px rgba(139, 92, 246, 0.15);
}

.card-link {
  display: flex;
  flex-direction: column;
  flex: 1;
  text-decoration: none;
  color: inherit;
}

/* Type Badge */
.type-badge {
  position: absolute;
  top: var(--space-3);
  left: var(--space-3);
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-full);
  font-size: var(--text-xs);
  font-weight: 600;
  backdrop-filter: blur(8px);
  box-shadow: var(--shadow-md);
}

.badge-plant {
  background: rgba(34, 197, 94, 0.95);
  color: #fff;
}

.badge-animal {
  background: rgba(59, 130, 246, 0.95);
  color: #fff;
}

.badge-fungi {
  background: rgba(139, 92, 246, 0.95);
  color: #fff;
}

.card-image {
  position: relative;
  width: 100%;
  padding-top: 75%; /* 4:3 aspect ratio */
  overflow: hidden;
  background: var(--bg-muted);
}

.card-image img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.grid-card:hover .card-image img {
  transform: scale(1.08);
}

.card-content {
  padding: var(--space-4);
  flex: 1;
  display: flex;
  flex-direction: column;
}

.species-name {
  margin: 0 0 var(--space-2);
  font-size: var(--text-lg);
  font-weight: 700;
  color: var(--text);
  line-height: 1.3;
}

.latin-name {
  margin: 0 0 var(--space-3);
  font-size: var(--text-xs);
  font-style: italic;
  color: var(--text-muted);
  line-height: 1.4;
}

.card-footer {
  margin-top: auto;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius);
  font-size: var(--text-xs);
  font-weight: 600;
  line-height: 1;
}

.status-cr {
  background: #fef2f2;
  color: #991b1b;
  border: 1px solid #fecaca;
}

.status-en {
  background: #fff7ed;
  color: #9a3412;
  border: 1px solid #fed7aa;
}

.status-vu {
  background: #fffbeb;
  color: #92400e;
  border: 1px solid #fde68a;
}

.status-nt {
  background: #f0fdf4;
  color: #166534;
  border: 1px solid #bbf7d0;
}

.status-l1 {
  background: #fef2f2;
  color: #991b1b;
  border: 1px solid #fecaca;
}

.status-l2 {
  background: #fff7ed;
  color: #9a3412;
  border: 1px solid #fed7aa;
}

.status-default {
  background: #eff6ff;
  color: #1e40af;
  border: 1px solid #bfdbfe;
}

.family-tag {
  padding: var(--space-1) var(--space-2);
  background: var(--bg-subtle);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  font-size: var(--text-xs);
  color: var(--text-muted);
  line-height: 1;
}

/* Mobile Responsive */
@media (max-width: 1200px) {
  .species-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .species-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .species-grid {
    grid-template-columns: 1fr;
  }
  
  .card-content {
    padding: var(--space-3);
  }
  
  .species-name {
    font-size: var(--text-base);
  }
}

@media (max-width: 360px) {
  .species-grid {
    gap: var(--space-3);
  }
}
</style>
