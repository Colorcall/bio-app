import router from './router'
import type { RouteRecordRaw } from 'vue-router'
import { isRelogin } from '@/config/axios/service'
import { getAccessToken } from '@/utils/auth'
import { useTitle } from '@/hooks/web/useTitle'
import { useNProgress } from '@/hooks/web/useNProgress'
import { usePageLoading } from '@/hooks/web/usePageLoading'
import { useDictStoreWithOut } from '@/store/modules/dict'
import { useUserStoreWithOut } from '@/store/modules/user'
import { usePermissionStoreWithOut } from '@/store/modules/permission'

const { start, done } = useNProgress()

const { loadStart, loadDone } = usePageLoading()

const parseURL = (
  url: string | null | undefined
): { basePath: string; paramsObject: { [key: string]: string } } => {
  if (url == null) return { basePath: '', paramsObject: {} }

  // 兼容绝对地址与相对地址
  try {
    const abs = new URL(url, window.location.origin)
    const paramsObject: { [key: string]: string } = {}
    abs.searchParams.forEach((value, key) => {
      paramsObject[key] = value
    })
    return { basePath: abs.pathname, paramsObject }
  } catch (e) {
    // 回退：简单拆分
    const questionMarkIndex = url.indexOf('?')
    let basePath = url
    const paramsObject: { [key: string]: string } = {}
    if (questionMarkIndex !== -1) {
      basePath = url.substring(0, questionMarkIndex)
      const queryString = url.substring(questionMarkIndex + 1)
      const searchParams = new URLSearchParams(queryString)
      searchParams.forEach((value, key) => {
        paramsObject[key] = value
      })
    }
    return { basePath, paramsObject }
  }
}

// 路由不重定向白名单
const whiteList = [
  '/login',
  '/social-login',
  '/auth-redirect',
  '/bind',
  '/register',
  '/oauthLogin/gitee',
  // Allow anonymous access to WebGIS viewer for debugging without backend auth
  '/webgis',
  '/webgis/map-viewer'
]

// 路由加载前
router.beforeEach(async (to, from, next) => {
  start()
  loadStart()
  // Allow anonymous access to WebGIS viewer for debugging (prefix match)
  if (to.path.startsWith('/webgis')) {
    next()
    return
  }
  if (getAccessToken()) {
    if (to.path === '/login') {
      next({ path: '/' })
    } else {
      // 获取所有字典
      const dictStore = useDictStoreWithOut()
      const userStore = useUserStoreWithOut()
      const permissionStore = usePermissionStoreWithOut()
      
      try {
        // Try to load dictionary data, but continue if it fails
        if (!dictStore.getIsSetDict) {
          try {
            await dictStore.setDictMap()
          } catch (error) {
            console.warn('Failed to load dictionary data, continuing with limited functionality', error)
          }
        }
        
        if (!userStore.getIsSetUser) {
          isRelogin.show = true
          
          try {
            await userStore.setUserInfoAction()
            // 后端过滤菜单
            await permissionStore.generateRoutes()
            try {
              const hideUnwanted = (routes: any[]) => {
                routes.forEach((r: any) => {
                  if ((r.path === '/env-monitor') || r.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理') {
                    if (Array.isArray(r.children)) {
                      r.children.forEach((c: any) => {
                        const t = c?.meta?.title || ''
                        if (t === '气象监测' || t === '水文监测管理') {
                          c.meta = { ...(c.meta || {}), hidden: true }
                        }
                      })
                    }
                  }
                  if (Array.isArray(r.children)) hideUnwanted(r.children)
                })
              }
              hideUnwanted((permissionStore as any).routers as any[])
            } catch (e) {}
            try {
              const ensureEnvMenuInStore = () => {
                const findEnv = (routes: any[]): any | undefined => {
                  for (const r of routes) {
                    if (r?.path === '/env-monitor' || r?.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理') return r
                    if (Array.isArray(r?.children)) {
                      const got = findEnv(r.children)
                      if (got) return got
                    }
                  }
                  return undefined
                }
                const rootRouters = (permissionStore as any).routers as any[]
                const env = findEnv(rootRouters)
                if (env) {
                  env.meta = { ...(env.meta || {}), hidden: false }
                  env.children = Array.isArray(env.children) ? env.children : []
                  const hasPath = (p: string) => env.children.some((c: any) => c?.path === p)
                  if (!hasPath('meteorology')) {
                    env.children.push({ path: 'meteorology', name: 'EnvMeteorologyDynamic', meta: { title: '气象监测记录' } })
                  }
                  if (!hasPath('hydrology')) {
                    env.children.push({ path: 'hydrology', name: 'EnvHydrologyDynamic', meta: { title: '水文监测记录' } })
                  }
                }
              }
              ensureEnvMenuInStore()
            } catch (e) {}
            permissionStore.getAddRouters.forEach((route) => {
              router.addRoute(route as unknown as RouteRecordRaw) // 动态添加可访问路由表
            })
            
            // Ensure Bio AI routes are always available (re-add to ensure they're not shadowed)
            const bioAiRoute = {
              path: '/bio-ai',
              name: 'BioAIDynamic',
              component: () => import('@/layout/Layout.vue'),
              meta: { hidden: true },
              children: [
                {
                  path: 'knowledge/documents/:id',
                  name: 'BioAiKnowledgeDocumentsDynamic',
                  component: () => import('@/views/bio-ai/knowledge/documents.vue'),
                  meta: { title: '文档管理', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/knowledge' }
                },
                {
                  path: 'knowledge/search/:id',
                  name: 'BioAiKnowledgeSearchDynamic',
                  component: () => import('@/views/bio-ai/knowledge/search.vue'),
                  meta: { title: '向量检索', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/knowledge' }
                },
                {
                  path: 'workflow/designer/:id?',
                  name: 'BioAiWorkflowDesignerDynamic',
                  component: () => import('@/views/bio-ai/workflow/designer.vue'),
                  meta: { title: '工作流设计器', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                },
                {
                  path: 'workflow/marketplace',
                  name: 'BioAiWorkflowMarketplaceDynamic',
                  component: () => import('@/views/bio-ai/workflow/marketplace.vue'),
                  meta: { title: '模板市场', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                },
                {
                  path: 'workflow/jobs',
                  name: 'BioAiJobMonitorDynamic',
                  component: () => import('@/views/bio-ai/workflow/jobs.vue'),
                  meta: { title: '任务监控', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                }
              ]
            }
            router.addRoute(bioAiRoute as unknown as RouteRecordRaw)

            const envRoute = {
              path: '/env-monitor',
              name: 'EnvMonitorDynamic',
              component: () => import('@/layout/Layout.vue'),
              redirect: '/env-monitor/station',
              meta: { hidden: false },
              children: [
                {
                  path: 'station',
                  name: 'EnvStationDynamic',
                  component: () => import('@/views/env/station/index.vue'),
                  meta: { title: '监测站点' }
                },
                {
                  path: 'water-quality',
                  name: 'EnvWaterQualityDynamic',
                  component: () => import('@/views/shuizhi/waterquality/index.vue'),
                  meta: { title: '水质监测记录' }
                },
                {
                  path: 'meteorology',
                  name: 'EnvMeteorologyDynamic',
                  component: () => import('@/views/meteorology/station.vue'),
                  meta: { title: '气象监测记录' }
                },
                {
                  path: 'hydrology',
                  name: 'EnvHydrologyDynamic',
                  component: () => import('@/views/sw/hydrology/index.vue'),
                  meta: { title: '水文监测记录' }
                },
                {
                  path: 'sw/hydrology',
                  name: 'EnvHydrologyCompat',
                  component: () => import('@/views/sw/hydrology/index.vue'),
                  meta: { title: '水文监测记录', hidden: true }
                }
              ]
            }
            router.addRoute(envRoute as unknown as RouteRecordRaw)
            if (!router.hasRoute('EnvHydrologyCompatTop')) {
              router.addRoute({
                path: '/env-monitor/sw/hydrology',
                name: 'EnvHydrologyCompatTop',
                component: () => import('@/views/sw/hydrology/index.vue'),
                meta: { title: '水文监测记录', hidden: true }
              } as unknown as RouteRecordRaw)
            }
            try {
              const removeNames: string[] = []
              router.getRoutes().forEach((r) => {
                const n = r.name as string | undefined
                if (!n) return
                if (r.path === '/env-monitor' && n !== 'EnvMonitorDynamic') removeNames.push(n)
                if (r.path === '/env-monitor/meteorology' && n !== 'EnvMeteorologyDynamic') removeNames.push(n)
                if (r.path === '/env-monitor/sw') removeNames.push(n)
                if (r.path.startsWith('/env-monitor/meteorology/')) removeNames.push(n)
                if (r.path.startsWith('/env-monitor/sw/')) {
                  if (n !== 'EnvHydrologyCompatTop' && n !== 'EnvHydrologyCompat') removeNames.push(n)
                }
                if (r.path === '/sw' || r.path.startsWith('/sw/')) removeNames.push(n)
              })
              Array.from(new Set(removeNames)).forEach((n) => { if (router.hasRoute(n)) router.removeRoute(n) })
            } catch (e) {}
            try {
              const ensureEnvMenuInStore = () => {
                const findEnv = (routes: any[]): any | undefined => {
                  for (const r of routes) {
                    if (r?.path === '/env-monitor' || r?.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理') return r
                    if (Array.isArray(r?.children)) {
                      const got = findEnv(r.children)
                      if (got) return got
                    }
                  }
                  return undefined
                }
                const rootRouters = (permissionStore as any).routers as any[]
                const env = findEnv(rootRouters)
                if (env) {
                  env.meta = { ...(env.meta || {}), hidden: false }
                  env.children = Array.isArray(env.children) ? env.children : []
                  const hasPath = (p: string) => env.children.some((c: any) => c?.path === p)
                  if (!hasPath('meteorology')) {
                    env.children.push({ path: 'meteorology', name: 'EnvMeteorologyDynamic', meta: { title: '气象监测记录' } })
                  }
                  if (!hasPath('hydrology')) {
                    env.children.push({ path: 'hydrology', name: 'EnvHydrologyDynamic', meta: { title: '水文监测记录' } })
                  }
                }
              }
              ensureEnvMenuInStore()
            } catch (e) {}
            try {
              const hideUnwanted = (routes: any[]) => {
                routes.forEach((r: any) => {
                  if ((r.path === '/env-monitor') || r.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理') {
                    if (Array.isArray(r.children)) {
                      r.children.forEach((c: any) => {
                        const t = c?.meta?.title || ''
                        if (t === '气象监测' || t === '水文监测管理') {
                          c.meta = { ...(c.meta || {}), hidden: true }
                        }
                      })
                    }
                  }
                  if (Array.isArray(r.children)) hideUnwanted(r.children)
                })
              }
              hideUnwanted((permissionStore as any).routers as any[])
            } catch (e) {}
            try {
              const hideUnwanted = (routes: any[]) => {
                routes.forEach((r: any) => {
                  if ((r.path === '/env-monitor') || r.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理') {
                    if (Array.isArray(r.children)) {
                      r.children.forEach((c: any) => {
                        const t = c?.meta?.title || ''
                        if (t === '气象监测' || t === '水文监测管理') {
                          c.meta = { ...(c.meta || {}), hidden: true }
                        }
                      })
                    }
                  }
                  if (Array.isArray(r.children)) hideUnwanted(r.children)
                })
              }
              hideUnwanted((permissionStore as any).routers as any[])
            } catch (e) {}
          } catch (error) {
            console.warn('Failed to load user data or routes, continuing with limited functionality', error)
            // Add basic WebGIS and Bio routes even if backend is unavailable
            const fallbackRoutes = [
              // WebGIS routes
              {
                path: '/webgis',
                name: 'WebGIS',
                component: () => import('@/layout/Layout.vue'),
                redirect: '/webgis/map-viewer',
                meta: { title: 'WebGIS', icon: 'ep:map' },
                children: [
                  {
                    path: 'map-viewer',
                    name: 'MapViewer',
                    component: () => import('@/views/webgis/mapview/index.vue'),
                    meta: { title: 'Map Viewer' }
                  },
                  {
                    path: 'layers',
                    name: 'Layers',
                    component: () => import('@/views/webgis/layer/index.vue'),
                    meta: { title: 'Layers' }
                  },
                  {
                    path: 'datasources',
                    name: 'Datasources',
                    component: () => import('@/views/webgis/datasource/index.vue'),
                    meta: { title: 'Data Sources' }
                  }
                ]
              },
              // Bio routes
              {
                path: '/bio',
                name: 'Bio',
                component: () => import('@/layout/Layout.vue'),
                redirect: '/bio/species/animal',
                meta: { title: '生物多样性', icon: 'ep:cherry' },
                children: [
                  {
                    path: 'species/animal',
                    name: 'BioAnimals',
                    component: () => import('@/views/bio/species/animals/index.vue'),
                    meta: { title: '动物管理', icon: 'ep:mouse' }
                  },
                  {
                    path: 'species/plant',
                    name: 'BioPlants',
                    component: () => import('@/views/bio/species/plant/index.vue'),
                    meta: { title: '植物管理', icon: 'ep:orange' }
                  },
                  {
                    path: 'taxonomy/classification',
                    name: 'BioTaxonomyClassification',
                    component: () => import('@/views/bio/taxonomy/classification/index.vue'),
                    meta: { title: '分类层级', icon: 'ep:grid' }
                  },
                  {
                    path: 'taxonomy/kingdom',
                    name: 'BioTaxonomyKingdom',
                    component: () => import('@/views/bio/taxonomy/kingdom/index.vue'),
                    meta: { title: '界管理', icon: 'ep:folder' }
                  }
                ]
              },
              // Website routes
              {
                path: '/website',
                name: 'Website',
                component: () => import('@/layout/Layout.vue'),
                redirect: '/website/news',
                meta: { title: '网页管理', icon: 'ep:monitor' },
                children: [
                  {
                    path: 'news',
                    name: 'WebsiteNews',
                    component: () => import('@/views/website/news/index.vue'),
                    meta: { title: '新闻管理', icon: 'ep:document' }
                  }
                ]
              },
              // Bio AI routes (knowledge base search, documents, workflow, etc.)
              {
                path: '/bio-ai',
                name: 'BioAI',
                component: () => import('@/layout/Layout.vue'),
                meta: { title: '生物AI', icon: 'ep:cpu', hidden: true },
                children: [
                  {
                    path: 'knowledge/documents/:id',
                    name: 'BioAiKnowledgeDocuments',
                    component: () => import('@/views/bio-ai/knowledge/documents.vue'),
                    meta: { title: '文档管理', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/knowledge' }
                  },
                  {
                    path: 'knowledge/search/:id',
                    name: 'BioAiKnowledgeSearch',
                    component: () => import('@/views/bio-ai/knowledge/search.vue'),
                    meta: { title: '向量检索', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/knowledge' }
                  },
                  {
                    path: 'workflow/designer/:id?',
                    name: 'BioAiWorkflowDesigner',
                    component: () => import('@/views/bio-ai/workflow/designer.vue'),
                    meta: { title: '工作流设计器', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                  },
                  {
                    path: 'workflow/marketplace',
                    name: 'BioAiWorkflowMarketplace',
                    component: () => import('@/views/bio-ai/workflow/marketplace.vue'),
                    meta: { title: '模板市场', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                  },
                  {
                    path: 'workflow/jobs',
                    name: 'BioAiJobMonitor',
                    component: () => import('@/views/bio-ai/workflow/jobs.vue'),
                    meta: { title: '任务监控', noCache: true, hidden: true, canTo: true, activeMenu: '/bio-ai/workflow' }
                  }
                ]
              }
            ]
            
            // Add fallback routes to router
            fallbackRoutes.forEach((route) => {
              router.addRoute(route as unknown as RouteRecordRaw)
            })
          } finally {
            isRelogin.show = false
          }
          
          const redirectPath = from.query.redirect || to.path
          const redirect = decodeURIComponent(redirectPath as string)
          const { basePath, paramsObject: query } = parseURL(redirect)
          const nextData = to.path === basePath ? { ...to, replace: true } : { path: basePath, query }
          next(nextData)
        } else {
          try {
            const hasMonitor = router.hasRoute('EnvMonitorDynamic')
            const hasHydrology = router.hasRoute('EnvHydrologyDynamic')
            const hasCompat = router.hasRoute('EnvHydrologyCompat')
            if (!hasMonitor) {
              const envRouteEnsure = {
                path: '/env-monitor',
                name: 'EnvMonitorDynamic',
                component: () => import('@/layout/Layout.vue'),
                redirect: '/env-monitor/station',
                meta: { hidden: false },
                children: [
                  { path: 'station', name: 'EnvStationDynamic', component: () => import('@/views/env/station/index.vue'), meta: { title: '监测站点' } },
                  { path: 'water-quality', name: 'EnvWaterQualityDynamic', component: () => import('@/views/shuizhi/waterquality/index.vue'), meta: { title: '水质监测记录' } },
                  { path: 'meteorology', name: 'EnvMeteorologyDynamic', component: () => import('@/views/meteorology/station.vue'), meta: { title: '气象监测记录' } },
                  
                  { path: 'hydrology', name: 'EnvHydrologyDynamic', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录' } },
                  { path: 'sw/hydrology', name: 'EnvHydrologyCompat', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录', hidden: true } }
                ]
              }
              router.addRoute(envRouteEnsure as unknown as RouteRecordRaw)
              if (!router.hasRoute('EnvHydrologyCompatTop')) {
                router.addRoute({ path: '/env-monitor/sw/hydrology', name: 'EnvHydrologyCompatTop', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录', hidden: true } } as unknown as RouteRecordRaw)
              }
            } else {
              const hasMeteorology = router.hasRoute('EnvMeteorologyDynamic')
              if (!hasHydrology) {
                router.addRoute('EnvMonitorDynamic', { path: 'hydrology', name: 'EnvHydrologyDynamic', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录' } } as unknown as RouteRecordRaw)
              }
              if (!hasMeteorology) {
                router.addRoute('EnvMonitorDynamic', { path: 'meteorology', name: 'EnvMeteorologyDynamic', component: () => import('@/views/meteorology/station.vue'), meta: { title: '气象监测记录' } } as unknown as RouteRecordRaw)
              }
              if (!hasCompat) {
                router.addRoute('EnvMonitorDynamic', { path: 'sw/hydrology', name: 'EnvHydrologyCompat', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录', hidden: true } } as unknown as RouteRecordRaw)
              }
              if (!router.hasRoute('EnvHydrologyCompatTop')) {
                router.addRoute({ path: '/env-monitor/sw/hydrology', name: 'EnvHydrologyCompatTop', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录', hidden: true } } as unknown as RouteRecordRaw)
              }
            }
            try {
              const removeNames: string[] = []
              router.getRoutes().forEach((r) => {
                const n = r.name as string | undefined
                if (!n) return
                if (r.path === '/env-monitor' && n !== 'EnvMonitorDynamic') removeNames.push(n)
                if (r.path === '/env-monitor/meteorology' && n !== 'EnvMeteorologyDynamic') removeNames.push(n)
                if (r.path === '/env-monitor/sw') removeNames.push(n)
                if (r.path.startsWith('/env-monitor/meteorology/')) removeNames.push(n)
                if (r.path.startsWith('/env-monitor/sw/')) {
                  if (n !== 'EnvHydrologyCompatTop' && n !== 'EnvHydrologyCompat') removeNames.push(n)
                }
                if (r.path === '/sw' || r.path.startsWith('/sw/')) removeNames.push(n)
              })
              Array.from(new Set(removeNames)).forEach((n) => { if (router.hasRoute(n)) router.removeRoute(n) })
            } catch (e) {}
          } catch (e) {}
          if (!to.matched || to.matched.length === 0) {
            return next({ ...to, replace: true })
          }
          return next()
        }
      } catch (error) {
        console.error('Unhandled error in router guard:', error)
        next()
      }
    }
  } else {
    if (whiteList.indexOf(to.path) !== -1) {
      next()
    } else {
      next(`/login?redirect=${to.fullPath}`) // 否则全部重定向到登录页
    }
  }
})

router.afterEach((to) => {
  useTitle(to?.meta?.title as string)
  done() // 结束Progress
  loadDone()
})
