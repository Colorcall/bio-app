import type { App } from 'vue'
import { useUserStore } from '@/store/modules/user'

const { t } = useI18n() // 国际化

/** 判断权限的指令 directive */
export function hasPermi(app: App<Element>) {
  app.directive('hasPermi', (el, binding) => {
    const { value } = binding

    if (value && value instanceof Array && value.length > 0) {
      const hasPermissions = hasPermission(value)

      if (!hasPermissions) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    } else {
      throw new Error(t('permission.hasPermission'))
    }
  })
}

/** 判断权限的方法 function */
const userStore = useUserStore()
const all_permission = '*:*:*'
const super_admin_role = 'super_admin'
export const hasPermission = (permission: string[]) => {
  return (
    // 后端返回了全量权限标识
    userStore.permissions.has(all_permission) ||
    // 超级管理员角色直接放行
    (Array.isArray(userStore.roles) && userStore.roles.includes(super_admin_role)) ||
    // 具备任一所需权限标识
    permission.some((p) => userStore.permissions.has(p))
  )
}
