import { defineStore } from 'pinia'
import { authApi } from '../api/auth'

const TOKEN_KEY = 'asset_token'
const USER_KEY = 'asset_user'

const getStoredToken = () => localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY) || ''
const getStoredUser = () => JSON.parse(localStorage.getItem(USER_KEY) || sessionStorage.getItem(USER_KEY) || 'null')
const getActiveStorage = () => localStorage.getItem(TOKEN_KEY) ? localStorage : sessionStorage

const saveSession = (token, user, rememberMe = true) => {
  const storage = rememberMe ? localStorage : sessionStorage
  const inactiveStorage = rememberMe ? sessionStorage : localStorage
  inactiveStorage.removeItem(TOKEN_KEY)
  inactiveStorage.removeItem(USER_KEY)
  storage.setItem(TOKEN_KEY, token)
  if (user) storage.setItem(USER_KEY, JSON.stringify(user))
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: getStoredToken(),
    user: getStoredUser()
  }),
  getters: {
    isLogin: (state) => Boolean(state.token),
    roles: (state) => state.user?.roles || state.user?.roleCodes || [],
    defaultPath: (state) => {
      const roles = state.user?.roles || state.user?.roleCodes || []
      if (roles.includes('ROLE_ADMIN') || roles.includes('admin')) return '/admin/dashboard'
      if (roles.includes('ROLE_ASSET_ADMIN') || roles.includes('ROLE_ASSET') || roles.includes('asset')) return '/asset/dashboard'
      return '/user/dashboard'
    }
  },
  actions: {
    async login(form, rememberMe = true) {
      const data = await authApi.login(form)
      this.token = data.token
      saveSession(data.token, null, rememberMe)
      await this.fetchUser()
      return data
    },
    async register(form) {
      const data = await authApi.register(form)
      this.token = data.token
      saveSession(data.token)
      await this.fetchUser()
      return data
    },
    async fetchUser() {
      this.user = await authApi.getInfo()
      getActiveStorage().setItem(USER_KEY, JSON.stringify(this.user))
      return this.user
    },
    clearSession() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      sessionStorage.removeItem(TOKEN_KEY)
      sessionStorage.removeItem(USER_KEY)
    },
    logout() {
      this.clearSession()
    }
  }
})
