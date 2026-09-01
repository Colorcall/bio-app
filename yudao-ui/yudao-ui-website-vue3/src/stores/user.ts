import { defineStore } from 'pinia'

interface UserState {
  token: string | null
  profile: any | null
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: localStorage.getItem('WEBSITE_TOKEN'),
    profile: null
  }),
  actions: {
    setToken(token: string | null) {
      this.token = token
      if (token) localStorage.setItem('WEBSITE_TOKEN', token)
      else localStorage.removeItem('WEBSITE_TOKEN')
    },
    setProfile(p: any) {
      this.profile = p
    }
  }
})
