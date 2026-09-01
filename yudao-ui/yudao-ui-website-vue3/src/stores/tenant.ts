import { defineStore } from 'pinia'

interface TenantState {
  subdomain: string | null
  tenantId: number | null
  theme: string
  name: string | null
  logo: string | null
}

export const useTenantStore = defineStore('tenant', {
  state: (): TenantState => ({
    subdomain: null,
    tenantId: null,
    theme: 'light',
    name: null,
    logo: null
  }),
  actions: {
    setTenant(sub: string | null, id: number | null) {
      this.subdomain = sub
      this.tenantId = id
    },
    setTenantInfo(info: { name?: string | null; logo?: string | null }) {
      if (info.name !== undefined) this.name = info.name
      if (info.logo !== undefined) this.logo = info.logo
    },
    setTheme(theme: string) {
      this.theme = theme
    }
  }
})
