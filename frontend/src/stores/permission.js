import { defineStore } from 'pinia'

export const usePermissionStore = defineStore('permission', {
  state: () => ({
    menus: [],
    perms: []
  }),
  actions: {
    setFromUser(user) {
      this.menus = user?.menus || user?.menuTree || []
      this.perms = user?.permissions || user?.perms || []
    },
    hasPerm(perm) {
      if (!perm) return true
      return this.perms.includes(perm)
    }
  }
})
