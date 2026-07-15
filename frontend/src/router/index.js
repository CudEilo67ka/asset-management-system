import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '../layouts/AdminLayout.vue'
import AssetLayout from '../layouts/AssetLayout.vue'
import UserLayout from '../layouts/UserLayout.vue'
import { useAuthStore } from '../stores/auth'
import { usePermissionStore } from '../stores/permission'

const Placeholder = () => import('../views/common/Placeholder.vue')

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: () => import('../views/login/index.vue') },
  { path: '/403', component: () => import('../views/common/Forbidden.vue') },
  {
    path: '/admin', component: AdminLayout, redirect: '/admin/dashboard', children: [
      { path: 'dashboard', component: () => import('../views/admin/dashboard/index.vue') },
      { path: 'users', component: () => import('../views/admin/users/index.vue'), meta: { title: '用户管理', perm: 'admin:user:list' } },
      { path: 'roles', component: () => import('../views/admin/roles/index.vue'), meta: { title: '角色管理', perm: 'admin:role:list' } },
      { path: 'menus', component: () => import('../views/admin/menus/index.vue'), meta: { title: '菜单权限', perm: 'admin:menu:list' } },
      { path: 'depts', component: () => import('../views/admin/depts/index.vue'), meta: { title: '部门管理', perm: 'admin:dept:list' } },
      { path: 'dicts', component: () => import('../views/admin/dicts/index.vue'), meta: { title: '字典管理', perm: 'admin:dict:list' } },
      { path: 'configs', component: () => import('../views/admin/configs/index.vue'), meta: { title: '系统配置', perm: 'admin:config:list' } },
      { path: 'logs/operation', component: () => import('../views/admin/logs/operation/index.vue'), meta: { title: '操作日志', perm: 'admin:log:list' } },
      { path: 'logs/login', component: () => import('../views/admin/logs/login/index.vue'), meta: { title: '登录日志', perm: 'admin:log:list' } }
    ]
  },
  {
    path: '/asset', component: AssetLayout, redirect: '/asset/dashboard', children: [
      { path: 'dashboard', component: () => import('../views/asset/dashboard/index.vue') },
      { path: 'categories', component: () => import('../views/asset/categories/index.vue'), meta: { title: '资产分类', perm: 'asset:category:list' } },
      { path: 'assets', component: () => import('../views/asset/assets/index.vue'), meta: { title: '资产台账', perm: 'asset:asset:list' } },
      { path: 'flows', component: () => import('../views/asset/flows/index.vue'), meta: { title: '资产流转' } },
      { path: 'applies', redirect: '/asset/flows?tab=applies', meta: { title: '申领审批', perm: 'asset:apply:list' } },
      { path: 'returns', redirect: '/asset/flows?tab=returns', meta: { title: '归还确认', perm: 'asset:return:list' } },
      { path: 'transfers', redirect: '/asset/flows?tab=transfers', meta: { title: '资产调拨', perm: 'asset:transfer:list' } },
      { path: 'maintenance', component: () => import('../views/asset/maintenance/index.vue'), meta: { title: '资产维护' } },
      { path: 'repairs', redirect: '/asset/maintenance?tab=repairs', meta: { title: '维修管理', perm: 'asset:repair:list' } },
      { path: 'scraps', redirect: '/asset/maintenance?tab=scraps', meta: { title: '资产报废', perm: 'asset:scrap:list' } },
      { path: 'inventory-finance', component: () => import('../views/asset/inventory-finance/index.vue'), meta: { title: '盘点折旧' } },
      { path: 'check-plans', redirect: '/asset/inventory-finance?tab=checkPlans', meta: { title: '盘点管理', perm: 'asset:check:list' } },
      { path: 'depreciations', redirect: '/asset/inventory-finance?tab=depreciations', meta: { title: '折旧管理', perm: 'asset:depreciation:list' } }
    ]
  },
  {
    path: '/user', component: UserLayout, redirect: '/user/dashboard', children: [
      { path: 'dashboard', component: () => import('../views/user/dashboard/index.vue') },
      { path: 'assets', component: () => import('../views/user/assets/index.vue'), meta: { title: '我的资产', perm: 'user:asset:view' } },
      { path: 'applies', component: () => import('../views/user/applies/index.vue'), meta: { title: '资产申领', perm: 'user:apply:view' } },
      { path: 'returns', component: () => import('../views/user/returns/index.vue'), meta: { title: '归还记录', perm: 'user:asset:return' } },
      { path: 'repairs', component: () => import('../views/user/repairs/index.vue'), meta: { title: '报修申请', perm: 'user:repair:view' } },
      { path: 'history', component: () => import('../views/user/history/index.vue'), meta: { title: '申请历史', perm: 'user:history:view' } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  const permissionStore = usePermissionStore()

  if (to.path === '/login') return authStore.isLogin ? authStore.defaultPath : true
  if (!authStore.isLogin) return { path: '/login', query: { redirect: to.fullPath } }

  if (!authStore.user) {
    const user = await authStore.fetchUser()
    permissionStore.setFromUser(user)
  } else if (!permissionStore.perms.length) {
    permissionStore.setFromUser(authStore.user)
  }

  const requiredPerm = to.meta?.perm
  if (requiredPerm && !permissionStore.hasPerm(requiredPerm)) return '/403'
  return true
})

export default router
