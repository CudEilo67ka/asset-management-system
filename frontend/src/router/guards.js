import router from './index'
import { useAuthStore } from '../stores/auth'
import { usePermissionStore } from '../stores/permission'

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  const permissionStore = usePermissionStore()

  if (to.path === '/login') {
    return authStore.isLogin ? authStore.defaultPath : true
  }

  if (!authStore.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!authStore.user) {
    const user = await authStore.fetchUser()
    permissionStore.setFromUser(user)
  }

  const requiredPerm = to.meta?.perm
  if (requiredPerm && !permissionStore.hasPerm(requiredPerm)) {
    return '/403'
  }

  return true
})
