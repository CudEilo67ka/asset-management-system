const SYSTEM_ADMIN_ROLE_ID = 1
const SYSTEM_ADMIN_ROLE_CODE = 'ROLE_ADMIN'
const SYSTEM_ADMIN_ROLE_NAME = '\u7cfb\u7edf\u7ba1\u7406\u5458'
const USER_ROLE_ID = 3
const USER_ROLE_CODE = 'ROLE_USER'
const USER_ROLE_NAME = '\u666e\u901a\u7528\u6237'

function normalizeList(value) {
  if (Array.isArray(value)) return value
  if (typeof value === 'string') return value.replace(/\uff0c/g, ',').split(',')
  return []
}

export function isAssignableUser(user) {
  if (!user || user.status === 0) return false

  const roleIds = normalizeList(user.roleIds).map(Number)
  const roleCodes = normalizeList(user.roleCodes || user.roles)
    .map((item) => String(item).trim().toUpperCase())
  const roleNames = normalizeList(user.roleNames)
    .map((item) => String(item).trim())
  const username = String(user.username || '').trim().toLowerCase()
  const hasRoleInfo = roleIds.length > 0 || roleCodes.length > 0 || roleNames.length > 0

  if (
    roleIds.includes(SYSTEM_ADMIN_ROLE_ID) ||
    roleCodes.includes(SYSTEM_ADMIN_ROLE_CODE) ||
    roleNames.includes(SYSTEM_ADMIN_ROLE_NAME) ||
    username === 'admin'
  ) {
    return false
  }

  if (!hasRoleInfo) return true

  return (
    roleIds.includes(USER_ROLE_ID) ||
    roleCodes.includes(USER_ROLE_CODE) ||
    roleNames.includes(USER_ROLE_NAME)
  )
}

export function toAssignableUserOptions(users) {
  return normalizeList(users)
    .filter(isAssignableUser)
    .map((user) => ({
      userId: user.userId || user.id,
      realName: user.realName || user.username
    }))
}
