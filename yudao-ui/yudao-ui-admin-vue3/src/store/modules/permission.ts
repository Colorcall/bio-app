import { defineStore } from 'pinia'
import { store } from '@/store'
import { cloneDeep } from 'lodash-es'
import remainingRouter from '@/router/modules/remaining'
import { flatMultiLevelRoutes, generateRoute } from '@/utils/routerHelper'
import { CACHE_KEY, useCache } from '@/hooks/web/useCache'

const { wsCache } = useCache()

export interface PermissionState {
  routers: AppRouteRecordRaw[]
  addRouters: AppRouteRecordRaw[]
  menuTabRouters: AppRouteRecordRaw[]
}

export const usePermissionStore = defineStore('permission', {
  state: (): PermissionState => ({
    routers: [],
    addRouters: [],
    menuTabRouters: []
  }),
  getters: {
    getRouters(): AppRouteRecordRaw[] {
      return this.routers
    },
    getAddRouters(): AppRouteRecordRaw[] {
      return flatMultiLevelRoutes(cloneDeep(this.addRouters))
    },
    getMenuTabRouters(): AppRouteRecordRaw[] {
      return this.menuTabRouters
    }
  },
  actions: {
    async generateRoutes(): Promise<unknown> {
      return new Promise<void>(async (resolve) => {
        // 获得菜单列表，它在登录的时候，setUserInfoAction 方法中已经进行获取
        let res: AppCustomRouteRecordRaw[] = []
        const roleRouters = wsCache.get(CACHE_KEY.ROLE_ROUTERS)
        if (roleRouters) {
          res = roleRouters as AppCustomRouteRecordRaw[]
        }
        const routerMap: AppRouteRecordRaw[] = generateRoute(res)
        // Ensure Env Monitor menu has four peer children and hide legacy directories
        try {
          const findRoute = (routes: any[], predicate: (r: any) => boolean): any | undefined => {
            for (const r of routes) {
              if (predicate(r)) return r
              if (Array.isArray(r?.children)) {
                const got = findRoute(r.children, predicate)
                if (got) return got
              }
            }
            return undefined
          }
          const env = findRoute(routerMap as any[], (r) => r?.path === '/env-monitor' || r?.name === 'EnvMonitorDynamic' || r?.meta?.title === '环境监测管理')
          if (env) {
            env.meta = { ...(env.meta || {}), hidden: false }
            env.children = Array.isArray(env.children) ? env.children : []
            const getChild = (p: string) => env.children.find((c: any) => c?.path === p)
            const getChildByTitle = (t: string) => env.children.find((c: any) => (c?.meta?.title || '') === t)
            // Meteorology: replace legacy directory or add if missing
            const met = getChild('meteorology') || getChildByTitle('气象监测记录')
            if (met) {
              met.name = 'EnvMeteorologyDynamic'
              met.component = () => import('@/views/meteorology/station.vue')
              met.meta = { ...(met.meta || {}), title: '气象监测记录', hidden: false, alwaysShow: false }
              met.path = 'meteorology'
              if (met.children) met.children = []
            } else {
              env.children.push({ path: 'meteorology', name: 'EnvMeteorologyDynamic', component: () => import('@/views/meteorology/station.vue'), meta: { title: '气象监测记录' } })
            }
            // Hydrology: replace legacy directory or add if missing
            const hyd = getChild('hydrology') || getChildByTitle('水文监测记录')
            if (hyd) {
              hyd.name = 'EnvHydrologyDynamic'
              hyd.component = () => import('@/views/sw/hydrology/index.vue')
              hyd.meta = { ...(hyd.meta || {}), title: '水文监测记录', hidden: false, alwaysShow: false }
              hyd.path = 'hydrology'
              if (hyd.children) hyd.children = []
            } else {
              env.children.push({ path: 'hydrology', name: 'EnvHydrologyDynamic', component: () => import('@/views/sw/hydrology/index.vue'), meta: { title: '水文监测记录' } })
            }
            // Hide legacy directory menus under Env Monitor
            env.children.forEach((c: any) => {
              const t = c?.meta?.title || ''
              if (t === '气象监测' || t === '水文监测管理') {
                c.meta = { ...(c.meta || {}), hidden: true }
              }
            })
          }
          // Hide top-level legacy '/sw' menu if present
          const swRoot = findRoute(routerMap as any[], (r) => r?.path === '/sw' || r?.meta?.title === '水文监测管理')
          if (swRoot) {
            swRoot.meta = { ...(swRoot.meta || {}), hidden: true }
          }
        } catch (e) {}
        // 动态路由，404一定要放到最后面
        // preschooler：vue-router@4以后已支持静态404路由，此处可不再追加
        // 注意：不要在这里添加404路由，因为remaining.ts已经有了，否则会导致静态路由（如/bio-ai）无法匹配
        this.addRouters = routerMap
        // 渲染菜单的所有路由
        this.routers = cloneDeep(remainingRouter).concat(routerMap)
        resolve()
      })
    },
    setMenuTabRouters(routers: AppRouteRecordRaw[]): void {
      this.menuTabRouters = routers
    }
  },
  persist: false
})

export const usePermissionStoreWithOut = () => {
  return usePermissionStore(store)
}
