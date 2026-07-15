export const adminMenus = [
  { path: '/admin/dashboard', title: '系统总览', perm: '', icon: 'dashboard' },
  { path: '/admin/users', title: '用户管理', perm: 'admin:user:list', icon: 'users' },
  { path: '/admin/roles', title: '角色管理', perm: 'admin:role:list', icon: 'roles' },
  { path: '/admin/menus', title: '菜单权限', perm: 'admin:menu:list', icon: 'menus' },
  { path: '/admin/depts', title: '部门管理', perm: 'admin:dept:list', icon: 'depts' },
  { path: '/admin/dicts', title: '字典管理', perm: 'admin:dict:list', icon: 'dicts' },
  { path: '/admin/configs', title: '系统配置', perm: 'admin:config:list', icon: 'configs' },
  { path: '/admin/logs/operation', title: '操作日志', perm: 'admin:log:list', icon: 'operationLogs' },
  { path: '/admin/logs/login', title: '登录日志', perm: 'admin:log:list', icon: 'loginLogs' }
]

export const assetMenus = [
  { path: '/asset/dashboard', title: '资产总览', perm: 'asset:report:view', icon: 'assetDashboard' },
  { path: '/asset/assets', title: '资产台账', perm: 'asset:asset:list', icon: 'assetLedger' },
  { path: '/asset/flows', title: '资产流转', perm: '', icon: 'assetFlows' },
  { path: '/asset/maintenance', title: '资产维护', perm: '', icon: 'assetMaintenance' },
  { path: '/asset/inventory-finance', title: '盘点折旧', perm: '', icon: 'inventoryFinance' },
  { path: '/asset/categories', title: '资产分类', perm: 'asset:category:list', icon: 'assetCategories' }
]

export const userMenus = [
  { path: '/user/dashboard', title: '个人总览', perm: '', icon: 'userDashboard' },
  { path: '/user/assets', title: '我的资产', perm: 'user:asset:view', icon: 'myAssets' },
  { path: '/user/applies', title: '资产申领', perm: 'user:apply:view', icon: 'applies' },
  { path: '/user/returns', title: '归还记录', perm: 'user:asset:return', icon: 'returns' },
  { path: '/user/repairs', title: '报修申请', perm: 'user:repair:view', icon: 'repairs' },
  { path: '/user/history', title: '申请历史', perm: 'user:history:view', icon: 'history' }
]
