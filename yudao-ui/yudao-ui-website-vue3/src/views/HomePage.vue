<template>
  <section>
    <div class="hero">
      <div class="hero-bg"></div>
      <div class="hero-content">
        <div class="hero-badge animate-scale">
          <Leaf :size="16" />
          探索生物多样性
        </div>
        <h1 class="hero-title animate-fade-in" style="animation-delay: 0.1s">自然保护区公众网站</h1>
        <p class="hero-subtitle animate-fade-in" style="animation-delay: 0.2s">浏览珍稀物种信息、查看保护区最新资讯、加入公民科学行动，共同守护我们的自然家园。</p>
        <div class="hero-actions">
          <router-link class="btn btn-primary animate-slide-left" style="animation-delay: 0.3s" to="/species">
            <Search :size="18" />
            浏览物种
          </router-link>
          <router-link class="btn btn-outline animate-slide-right" style="animation-delay: 0.3s" to="/news">
            <Newspaper :size="18" />
            查看资讯
          </router-link>
        </div>
      </div>
    </div>

    <div class="stats-section">
      <div class="stats">
        <div
          class="stat stat-plant animate-fade-in"
          style="animation-delay: 0.1s"
          role="button"
          tabindex="0"
          aria-label="查看植物物种"
          @click="goToSpecies('plant')"
          @keydown.enter.prevent="goToSpecies('plant')"
          @keydown.space.prevent="goToSpecies('plant')"
        >
          <div class="stat-icon"><Sprout :size="32" :stroke-width="1.5" /></div>
          <div class="stat-num">{{ stats.plant || 0 }}</div>
          <div class="stat-label">植物物种</div>
        </div>
        <div
          class="stat stat-animal animate-fade-in"
          style="animation-delay: 0.2s"
          role="button"
          tabindex="0"
          aria-label="查看动物物种"
          @click="goToSpecies('animal')"
          @keydown.enter.prevent="goToSpecies('animal')"
          @keydown.space.prevent="goToSpecies('animal')"
        >
          <div class="stat-icon"><Bug :size="32" :stroke-width="1.5" /></div>
          <div class="stat-num">{{ stats.animal || 0 }}</div>
          <div class="stat-label">动物物种</div>
        </div>
        <div
          class="stat stat-fungi animate-fade-in"
          style="animation-delay: 0.3s"
          role="button"
          tabindex="0"
          aria-label="查看真菌物种"
          @click="goToSpecies('fungi')"
          @keydown.enter.prevent="goToSpecies('fungi')"
          @keydown.space.prevent="goToSpecies('fungi')"
        >
          <div class="stat-icon"><Flower2 :size="32" :stroke-width="1.5" /></div>
          <div class="stat-num">{{ stats.fungi || 0 }}</div>
          <div class="stat-label">真菌物种</div>
        </div>
      </div>
    </div>

    <div class="section">
      <div class="section-header">
        <div class="section-title-group">
          <Shield :size="28" :stroke-width="2" class="section-icon" />
          <h2 class="section-title">珍稀保护物种</h2>
        </div>
        <router-link class="section-link" :to="{ path: '/species', query: { protected: '1' } }">查看全部 →</router-link>
      </div>
      <div class="protected-groups">
        <div class="protected-group">
          <div class="protected-group-header">
            <Sprout :size="20" :stroke-width="2" />
            <span>植物物种</span>
          </div>
          <ProtectedSpeciesPanel :species="protectedPlants" type="plant" />
        </div>
        <div class="protected-group">
          <div class="protected-group-header">
            <Bug :size="20" :stroke-width="2" />
            <span>动物物种</span>
          </div>
          <ProtectedSpeciesPanel :species="protectedAnimals" type="animal" />
        </div>
      </div>
    </div>

    <div class="section">
      <div class="quick-links">
        <div class="quick-card animate-fade-in" style="animation-delay: 0.1s">
          <div class="quick-icon"><BookOpen :size="40" :stroke-width="1.5" /></div>
          <h3>物种目录</h3>
          <p>筛选并浏览植物、动物、真菌等物种的详细信息与分类。</p>
          <router-link class="quick-link" to="/species">进入目录 →</router-link>
        </div>
        <div class="quick-card animate-fade-in" style="animation-delay: 0.2s">
          <div class="quick-icon"><Newspaper :size="40" :stroke-width="1.5" /></div>
          <h3>最新资讯</h3>
          <p>了解保护区新闻、科研进展与公众活动通知。</p>
          <router-link class="quick-link" to="/news">查看资讯 →</router-link>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getSpeciesStatistics } from '../api/content'
import { getProtectedSpeciesPage } from '../api/species'
import ProtectedSpeciesPanel from '../components/species/ProtectedSpeciesPanel.vue'
import { Leaf, Search, Newspaper, BookOpen, Sprout, Bug, Flower2, Shield } from 'lucide-vue-next'

const protectedPlants = ref<any[]>([])
const protectedAnimals = ref<any[]>([])
const stats = ref<Record<string, number>>({ plant: 0, animal: 0, fungi: 0 })
const router = useRouter()

async function fetchData() {
  try {
    const [plantRes, animalRes, st] = await Promise.all([
      getProtectedSpeciesPage({ type: 'plant', pageNo: 1, pageSize: 8 }),
      getProtectedSpeciesPage({ type: 'animal', pageNo: 1, pageSize: 8 }),
      getSpeciesStatistics()
    ])
    const plantData = plantRes.data?.data || plantRes.data
    const animalData = animalRes.data?.data || animalRes.data
    const sData = st.data?.data || st.data
    const extractList = (data: any) => {
      const raw = data?.list || data?.records || data?.items || data || []
      return Array.isArray(raw) ? raw : []
    }
    protectedPlants.value = extractList(plantData).slice(0, 8)
    protectedAnimals.value = extractList(animalData).slice(0, 8)
    stats.value = sData || stats.value
  } catch {}
}

function goToSpecies(type: 'plant' | 'animal' | 'fungi') {
  router.push({ path: '/species', query: { type } })
}

onMounted(fetchData)
</script>

<style scoped>
/* Hero Section */
.hero {
  position: relative;
  border-radius: var(--radius-lg);
  overflow: hidden;
  padding: var(--space-16) var(--space-6);
  margin-bottom: var(--space-8);
  background: linear-gradient(135deg, #dbeafe 0%, #e0f2fe 50%, #dcfce7 100%);
}

.hero-bg {
  position: absolute;
  inset: 0;
  background-image: 
    url("data:image/svg+xml,%3Csvg width='60' height='60' viewBox='0 0 60 60' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' fill-rule='evenodd'%3E%3Cg fill='%2322c55e' fill-opacity='0.03'%3E%3Cpath d='M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E"),
    radial-gradient(circle at 20% 50%, rgba(34, 197, 94, 0.08) 0%, transparent 50%),
    radial-gradient(circle at 80% 80%, rgba(59, 130, 246, 0.08) 0%, transparent 50%),
    radial-gradient(circle at 40% 20%, rgba(139, 92, 246, 0.06) 0%, transparent 50%);
  background-size: 60px 60px, 100% 100%, 100% 100%, 100% 100%;
  opacity: 0.7;
  pointer-events: none;
}

.hero-content {
  position: relative;
  max-width: 800px;
  margin: 0 auto;
  text-align: center;
}

.hero-badge {
  display: inline-block;
  background: rgba(255,255,255,0.9);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-full);
  padding: var(--space-2) var(--space-4);
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--green-dark);
  margin-bottom: var(--space-4);
  box-shadow: var(--shadow-sm);
}

.hero-title {
  margin: 0 0 var(--space-4);
  font-size: var(--text-4xl);
  font-weight: 800;
  color: var(--text);
  letter-spacing: -0.02em;
  line-height: 1.2;
}

.hero-subtitle {
  margin: 0 0 var(--space-8);
  font-size: var(--text-lg);
  color: var(--text-muted);
  line-height: 1.7;
  max-width: 640px;
  margin-left: auto;
  margin-right: auto;
}

.hero-actions {
  display: flex;
  gap: var(--space-3);
  justify-content: center;
  flex-wrap: wrap;
}

/* Buttons */
.btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-6);
  border-radius: var(--radius-md);
  font-size: var(--text-base);
  font-weight: 600;
  text-decoration: none;
  transition: all 0.2s ease;
  box-shadow: var(--shadow-sm);
}

.btn-primary {
  background: var(--primary);
  border: 2px solid var(--primary);
  color: #fff;
}
.btn-primary:hover {
  background: var(--primary-dark);
  border-color: var(--primary-dark);
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

.btn-outline {
  background: #fff;
  border: 2px solid var(--border);
  color: var(--text);
}
.btn-outline:hover {
  border-color: var(--primary);
  color: var(--primary);
  transform: translateY(-1px);
}

.btn-icon {
  font-size: var(--text-lg);
}

/* Stats Section */
.stats-section {
  margin-bottom: var(--space-12);
}

.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: var(--space-4);
}

.stat {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
  text-align: center;
  transition: all 0.2s ease;
  box-shadow: var(--shadow-sm);
  cursor: pointer;
}

.stat:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat:focus-visible {
  outline: 3px solid var(--primary-light);
  outline-offset: 2px;
}

.stat-icon {
  font-size: 2.5rem;
  margin-bottom: var(--space-3);
  color: var(--text-muted);
  transition: color 0.3s ease;
}

.stat-plant .stat-icon {
  color: var(--green);
}

.stat-animal .stat-icon {
  color: var(--blue);
}

.stat-fungi .stat-icon {
  color: var(--purple);
}

.stat:hover .stat-icon {
  transform: scale(1.1);
  transition: transform 0.3s ease;
}

.stat-num {
  font-size: var(--text-3xl);
  font-weight: 800;
  color: var(--text);
  margin-bottom: var(--space-2);
}

.stat-label {
  color: var(--text-muted);
  font-size: var(--text-sm);
  font-weight: 500;
}

.stat-plant:hover { border-color: var(--green-light); }
.stat-animal:hover { border-color: var(--blue-light); }
.stat-fungi:hover { border-color: var(--purple-light); }

/* Section */
.section {
  margin-bottom: var(--space-12);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-6);
}

.section-title-group {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.section-icon {
  color: var(--primary);
  flex-shrink: 0;
}

.section-title {
  margin: 0;
  font-size: var(--text-2xl);
  font-weight: 700;
  color: var(--text);
}

.section-link {
  color: var(--primary);
  font-weight: 600;
  text-decoration: none;
  font-size: var(--text-base);
  transition: color 0.15s ease;
}
.section-link:hover {
  color: var(--primary-dark);
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-4);
}

.protected-groups {
  display: grid;
  gap: var(--space-6);
}

.protected-group {
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
}

.protected-group-header {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-weight: 700;
  color: var(--text-muted);
  margin-bottom: var(--space-3);
}

/* Quick Links */
.quick-links {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-4);
}

.quick-card {
  background: var(--bg-subtle);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
  transition: all 0.2s ease;
}

.quick-card:hover {
  background: #fff;
  border-color: var(--primary-light);
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.quick-icon {
  font-size: 2.5rem;
  margin-bottom: var(--space-3);
  color: var(--primary);
  transition: transform 0.3s ease, color 0.3s ease;
}

.quick-card:hover .quick-icon {
  transform: scale(1.1);
  color: var(--primary-dark);
}

.quick-card h3 {
  margin: 0 0 var(--space-2);
  font-size: var(--text-xl);
  font-weight: 700;
  color: var(--text);
}

.quick-card p {
  margin: 0 0 var(--space-4);
  color: var(--text-muted);
  font-size: var(--text-sm);
  line-height: 1.6;
}

.quick-link {
  display: inline-flex;
  align-items: center;
  color: var(--primary);
  font-weight: 600;
  text-decoration: none;
  font-size: var(--text-sm);
  transition: color 0.15s ease;
}
.quick-link:hover {
  color: var(--primary-dark);
}

/* Mobile Responsive */
@media (max-width: 640px) {
  .hero {
    padding: var(--space-8) var(--space-4);
    margin-bottom: var(--space-6);
  }
  
  .hero-title {
    font-size: var(--text-3xl);
  }
  
  .hero-subtitle {
    font-size: var(--text-base);
  }
  
  .hero-actions {
    flex-direction: column;
    width: 100%;
  }
  
  .btn {
    width: 100%;
    justify-content: center;
  }
  
  .stats {
    gap: var(--space-3);
  }
  
  .stat {
    padding: var(--space-4);
  }
  
  .grid {
    grid-template-columns: 1fr;
    gap: var(--space-3);
  }
  
  .quick-links {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 360px) {
  .hero {
    padding: var(--space-6) var(--space-3);
  }
  
  .section {
    margin-bottom: var(--space-8);
  }
}
</style>
