<template>
  <section class="admin-console content-page" v-loading="loading">
    <main class="console-grid">
      <section class="metric-matrix" aria-label="系统治理指标">
        <button
          v-for="(item, index) in metricCards"
          :key="item.key"
          class="metric-tile"
          :class="{ 'metric-tile--accent': item.accent, 'metric-tile--risk': item.risk }"
          type="button"
          :style="{ animationDelay: `${index * 55}ms` }"
          @click="go(item.path, item.query)"
        >
          <strong aria-hidden="true">{{ item.watermark }}</strong>
          <span class="metric-tile__head">
            <span>
              <em>
                {{ item.labelZh }}
                <small>/ {{ item.labelEn }}</small>
              </em>
              <i></i>
            </span>
            <component :is="item.icon" />
          </span>
          <span class="metric-tile__value">
            {{ item.value }}<small v-if="item.unit">{{ item.unit }}</small>
          </span>
          <span class="metric-tile__hint">{{ item.hint }}</span>
          <b v-if="item.risk">CHECK</b>
        </button>
      </section>

      <aside class="audit-stream" :style="{ animationDelay: '360ms' }">
        <strong class="audit-stream__watermark" aria-hidden="true">LOGS</strong>
        <div class="audit-stream__head">
          <div>
            <h1>操作日志信息流</h1>
            <p>Real-time Operations Ticker</p>
          </div>
          <span class="audit-stream__live"><i></i>LIVE</span>
        </div>

        <div class="audit-stream__body">
          <div v-if="tickerEvents.length" class="audit-stream__fade audit-stream__fade--top"></div>
          <div v-if="tickerEvents.length" class="audit-stream__fade audit-stream__fade--bottom"></div>
          <div v-if="tickerEvents.length" class="ticker-track" :class="{ 'ticker-track--animated': recentEvents.length > 3 }">
            <button
              v-for="(item, index) in tickerEvents"
              :key="`${item.key}-${index}`"
              class="ticker-card"
              :class="{ 'ticker-card--failed': item.failed }"
              type="button"
              @click="go(item.path)"
            >
              <span>
                <strong>{{ item.actor }}</strong>
                <time>{{ timeText(item.time) }}</time>
              </span>
              <p>{{ item.title }} <em>{{ item.meta }}</em></p>
            </button>
          </div>
          <div v-else class="stream-empty">暂无审计记录</div>
        </div>

        <button class="audit-stream__action" type="button" @click="go('/admin/logs/operation')">
          进入全面审计面板 / AUDIT CONSOLE
          <span>→</span>
        </button>
      </aside>
    </main>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Avatar,
  Clock,
  Key,
  OfficeBuilding,
  Setting,
  UserFilled
} from '@element-plus/icons-vue'
import { userApi } from '../../../api/admin/user'
import { roleApi } from '../../../api/admin/role'
import { menuApi } from '../../../api/admin/menu'
import { deptApi } from '../../../api/admin/dept'
import { configApi } from '../../../api/admin/config'
import { logApi } from '../../../api/admin/log'
import { normalizePage } from '../../../api/request'

const router = useRouter()
const loading = ref(false)
const state = reactive({
  usersTotal: 0,
  enabledUsers: 0,
  disabledUsers: 0,
  rolesTotal: 0,
  menuCount: 0,
  deptCount: 0,
  configTotal: 0,
  operationTotal: 0,
  loginTotal: 0,
  loginFailedTotal: 0,
  recentOperations: [],
  recentLogins: [],
  recentUsers: []
})

const loginFailedTotal = computed(() => state.loginFailedTotal)

const loginSuccessRate = computed(() => {
  if (!state.loginTotal) return 100
  return Math.max(0, Math.round((state.loginTotal - state.loginFailedTotal) / state.loginTotal * 100))
})

const roleMenuRatio = computed(() => {
  if (!state.rolesTotal) return '0:0'
  return `${Math.round(state.menuCount / state.rolesTotal)}:1`
})

const metricCards = computed(() => [
  {
    key: 'users',
    labelZh: '用户管理',
    labelEn: 'USERS',
    value: numberText(state.usersTotal),
    hint: `启用 ${numberText(state.enabledUsers)} / 停用 ${numberText(state.disabledUsers)}`,
    watermark: 'USER',
    icon: UserFilled,
    path: '/admin/users',
    accent: true
  },
  {
    key: 'roles',
    labelZh: '角色管理',
    labelEn: 'ROLES',
    value: numberText(state.rolesTotal).padStart(3, '0'),
    hint: `角色权限比 ${roleMenuRatio.value}`,
    watermark: 'ROLE',
    icon: Avatar,
    path: '/admin/roles'
  },
  {
    key: 'menus',
    labelZh: '菜单权限',
    labelEn: 'MENU NODES',
    value: numberText(state.menuCount),
    watermark: 'MENU',
    icon: Key,
    path: '/admin/menus'
  },
  {
    key: 'depts',
    labelZh: '部门管理',
    labelEn: 'DEPTS',
    value: numberText(state.deptCount).padStart(3, '0'),
    watermark: 'DEPT',
    icon: OfficeBuilding,
    path: '/admin/depts'
  },
  {
    key: 'configs',
    labelZh: '系统配置',
    labelEn: 'CONFIG ENV',
    value: numberText(state.configTotal),
    watermark: 'CONF',
    icon: Setting,
    path: '/admin/configs'
  },
  {
    key: 'auth',
    labelZh: '登录日志',
    labelEn: 'AUTH STATUS',
    value: numberText(loginSuccessRate.value),
    unit: '%',
    hint: `登录总量 ${numberText(state.loginTotal)} / 失败 ${numberText(loginFailedTotal.value)}`,
    watermark: 'AUTH',
    icon: Clock,
    path: '/admin/logs/login',
    query: loginFailedTotal.value ? { status: 0 } : {},
    accent: true,
    risk: loginFailedTotal.value > 0
  }
])

const registrationEvents = computed(() => state.recentUsers
  .filter(item => item.createTime || item.username)
  .slice(0, 3)
  .map(item => ({
    key: `user-register-${item.userId || item.id || item.username}`,
    type: '账号',
    actor: item.username || item.realName || 'new_user',
    title: '账号注册',
    meta: item.deptName ? `归属 ${item.deptName}` : item.roleNames ? `角色 ${item.roleNames}` : '账号目录已登记',
    time: item.createTime,
    failed: false,
    path: '/admin/users'
  })))

const recentEvents = computed(() => {
  const operations = state.recentOperations.map(item => ({
    key: `op-${item.logId || item.id || item.createTime || item.operation}`,
    type: item.module || '操作',
    actor: item.username || item.operator || 'system',
    title: operationTitle(item),
    meta: operationMeta(item),
    time: item.createTime,
    failed: Number(item.status) === 0,
    path: '/admin/logs/operation'
  }))
  const logins = state.recentLogins.map(item => ({
    key: `login-${item.logId || item.id || item.createTime || item.username}`,
    type: '登录',
    actor: item.username || 'anonymous',
    title: loginTitle(item),
    meta: loginMeta(item),
    time: item.createTime,
    failed: Number(item.status) === 0,
    path: '/admin/logs/login'
  }))
  return [...operations, ...registrationEvents.value, ...logins]
    .filter(item => item.time)
    .sort((a, b) => new Date(b.time).getTime() - new Date(a.time).getTime())
    .slice(0, 8)
})

const tickerEvents = computed(() => {
  const rows = recentEvents.value.length ? recentEvents.value : []
  return rows.length > 3 ? [...rows, ...rows] : rows
})

function flattenTree(list = []) {
  return list.flatMap(item => [item, ...flattenTree(item.children || [])])
}

function numberText(value) {
  return (Number(value) || 0).toLocaleString('zh-CN')
}

function timeText(value) {
  if (!value) return '--:--'
  const text = String(value)
  const match = text.match(/(\d{2}):(\d{2})/)
  if (match) return `${match[1]}:${match[2]}`
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '--:--'
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function pageOf(result) {
  if (result.status !== 'fulfilled') return { records: [], total: 0 }
  return normalizePage(result.value)
}

function operationTitle(item) {
  const text = [item.module, item.operation, item.description, item.requestMethod, item.requestUrl, item.requestUri].filter(Boolean).join(' ').toLowerCase()
  if (text.includes('register') || text.includes('注册')) return '账号注册'
  if ((text.includes('user') || text.includes('用户')) && (text.includes('post') || text.includes('新增') || text.includes('创建'))) return '新增系统账号'
  if (text.includes('role') || text.includes('角色')) return '调整角色权限'
  if (text.includes('menu') || text.includes('菜单')) return '维护菜单权限'
  if (text.includes('dept') || text.includes('部门')) return '更新组织架构'
  if (text.includes('config') || text.includes('配置')) return '变更系统配置'
  return item.operation || item.description || '系统操作'
}

function operationMeta(item) {
  const method = item.requestMethod || item.method || ''
  const url = item.requestUrl || item.requestUri || ''
  if (!method && !url) return item.module || '管理端操作'
  return `${method || 'ACTION'} ${url}`.trim()
}

function loginTitle(item) {
  const text = [item.message, item.statusMessage, item.remark, item.loginType].filter(Boolean).join(' ').toLowerCase()
  if (text.includes('register') || text.includes('注册')) return '账号注册'
  return Number(item.status) === 0 ? '认证失败' : '账号认证通过'
}

function loginMeta(item) {
  if (Number(item.status) === 0) return item.message || item.statusMessage || '等待安全复核'
  return item.userAgent ? ' ' : ' '
}

async function loadDashboard() {
  loading.value = true
  try {
    const [
      users,
      enabledUsers,
      disabledUsers,
      roles,
      recentUsers,
      menus,
      depts,
      configs,
      operations,
      logins,
      failedLogins
    ] = await Promise.allSettled([
      userApi.page({ page: 1, pageSize: 1 }),
      userApi.page({ page: 1, pageSize: 1, status: 1 }),
      userApi.page({ page: 1, pageSize: 1, status: 0 }),
      roleApi.page({ page: 1, pageSize: 1 }),
      userApi.page({ page: 1, pageSize: 4 }),
      menuApi.tree(),
      deptApi.tree(),
      configApi.page({ page: 1, pageSize: 1 }),
      logApi.operation({ page: 1, pageSize: 8 }),
      logApi.login({ page: 1, pageSize: 8 }),
      logApi.login({ page: 1, pageSize: 1, status: 0 })
    ])

    state.usersTotal = pageOf(users).total
    state.enabledUsers = pageOf(enabledUsers).total
    state.disabledUsers = pageOf(disabledUsers).total
    state.rolesTotal = pageOf(roles).total
    state.recentUsers = pageOf(recentUsers).records
    state.menuCount = menus.status === 'fulfilled' ? flattenTree(menus.value || []).length : 0
    state.deptCount = depts.status === 'fulfilled' ? flattenTree(depts.value || []).length : 0
    state.configTotal = pageOf(configs).total
    state.operationTotal = pageOf(operations).total
    state.loginTotal = pageOf(logins).total
    state.loginFailedTotal = pageOf(failedLogins).total
    state.recentOperations = pageOf(operations).records
    state.recentLogins = pageOf(logins).records
  } finally {
    loading.value = false
  }
}

function go(path, query = {}) {
  router.push({ path, query })
}

onMounted(loadDashboard)
</script>

<style scoped>
.admin-console.content-page {
  height: 100%;
  min-height: 0;
  display: grid;
  gap: 0;
  padding: 0;
  overflow: hidden;
  background: var(--bg);
  color: var(--text);
}

.console-grid {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(360px, 0.92fr);
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.metric-matrix {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  border-right: 1px solid var(--line);
}

.metric-tile {
  position: relative;
  min-height: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: clamp(8px, 1.4vh, 16px);
  padding: clamp(18px, 2.4vw, 34px);
  overflow: hidden;
  border: 0;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  background: var(--bg);
  color: inherit;
  cursor: pointer;
  text-align: left;
  opacity: 0;
  animation: fade-in-up 550ms cubic-bezier(0.25, 0, 0, 1) forwards;
  transition: background-color 180ms;
}

.metric-tile:nth-child(2n) {
  border-right: 0;
}

.metric-tile:nth-last-child(-n + 2) {
  border-bottom: 0;
}

.metric-tile:hover {
  background: var(--surface-3);
}

.metric-tile > strong {
  position: absolute;
  right: -8px;
  bottom: -18px;
  color: rgba(255, 61, 0, 0.08);
  font-family: var(--font-mono);
  font-size: clamp(58px, 7vw, 104px);
  font-weight: 900;
  letter-spacing: 0;
  line-height: 0.85;
  pointer-events: none;
  transition: color 180ms;
}

.metric-tile:hover > strong {
  color: rgba(255, 61, 0, 0.14);
}

.metric-tile__head,
.metric-tile__value,
.metric-tile__hint {
  position: relative;
  z-index: 1;
}

.metric-tile__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.metric-tile__head em,
.metric-tile__hint,
.metric-tile__value small {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-style: normal;
  font-weight: 900;
  letter-spacing: 0.13em;
  line-height: 1.45;
  text-transform: uppercase;
}

.metric-tile__head em small {
  color: var(--accent);
  font: inherit;
}

.metric-tile__head i {
  display: block;
  width: 48px;
  height: 3px;
  margin-top: 8px;
  background: var(--line);
  transition: background-color 180ms;
}

.metric-tile--accent .metric-tile__head i,
.metric-tile:hover .metric-tile__head i {
  background: var(--accent);
}

.metric-tile__head svg {
  width: 20px;
  height: 20px;
  color: var(--muted);
  transition: color 180ms;
}

.metric-tile:hover .metric-tile__head svg {
  color: var(--text);
}

.metric-tile__value {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(34px, 4.5vw, 64px);
  font-weight: 900;
  letter-spacing: 0;
  line-height: 0.88;
}

.metric-tile__value small {
  margin-bottom: 8px;
  color: var(--accent);
  font-size: 18px;
}

.metric-tile--risk .metric-tile__value {
  color: var(--accent);
}

.metric-tile b {
  position: absolute;
  top: 0;
  right: 0;
  z-index: 2;
  padding: 4px 9px;
  background: var(--accent);
  color: var(--bg);
  font-family: var(--font-mono);
  font-size: 9px;
  font-weight: 900;
  letter-spacing: 0.12em;
}

.audit-stream {
  position: relative;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: clamp(18px, 2.6vw, 34px);
  overflow: hidden;
  background: var(--surface);
  opacity: 0;
  animation: fade-in-up 550ms cubic-bezier(0.25, 0, 0, 1) forwards;
}

.audit-stream__watermark {
  position: absolute;
  right: -94px;
  top: 36%;
  color: #151515;
  font-family: var(--font-mono);
  font-size: clamp(112px, 14vw, 188px);
  font-weight: 900;
  letter-spacing: 0.08em;
  line-height: 0.8;
  opacity: 0.62;
  pointer-events: none;
  transform: rotate(90deg);
}

.audit-stream__head,
.audit-stream__body,
.audit-stream__action {
  position: relative;
  z-index: 1;
}

.audit-stream__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: clamp(14px, 2vh, 22px);
  border-bottom: 1px solid var(--line);
}

.audit-stream__head h1 {
  margin: 0;
  color: var(--text);
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 900;
  line-height: 1;
  letter-spacing: 0;
}

.audit-stream__head p {
  margin: 7px 0 0;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 900;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.audit-stream__live {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 900;
  letter-spacing: 0.16em;
}

.audit-stream__live i {
  width: 7px;
  height: 7px;
  background: var(--accent);
  animation: pulse-dot 1.5s ease-in-out infinite;
}

.audit-stream__body {
  flex: 1;
  min-height: 0;
  margin-top: clamp(14px, 2.2vh, 24px);
  overflow: hidden;
}

.audit-stream__fade {
  position: absolute;
  right: 0;
  left: 0;
  z-index: 2;
  height: 52px;
  pointer-events: none;
}

.audit-stream__fade--top {
  top: 0;
  background: linear-gradient(180deg, var(--surface), rgba(15, 15, 15, 0));
}

.audit-stream__fade--bottom {
  bottom: 0;
  background: linear-gradient(0deg, var(--surface), rgba(15, 15, 15, 0));
}

.ticker-track {
  display: grid;
  gap: clamp(8px, 1.2vh, 12px);
}

.ticker-track--animated {
  animation: ticker 22s linear infinite;
}

.ticker-track--animated:hover {
  animation-play-state: paused;
}

.ticker-card {
  display: grid;
  gap: 8px;
  padding: clamp(11px, 1.8vh, 15px);
  border: 1px solid var(--line);
  background: var(--bg);
  color: inherit;
  cursor: pointer;
  text-align: left;
  transition: border-color 150ms, background-color 150ms;
}

.ticker-card:hover,
.ticker-card--failed {
  border-color: var(--accent);
}

.ticker-card:hover {
  background: rgba(255, 61, 0, 0.06);
}

.ticker-card span {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 900;
  letter-spacing: 0.08em;
}

.ticker-card strong {
  min-width: 0;
  overflow: hidden;
  color: var(--text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ticker-card p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  font-weight: 700;
  line-height: 1.45;
}

.ticker-card em {
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 11px;
  font-style: normal;
  word-break: break-word;
}

.audit-stream__action {
  min-height: 44px;
  margin-top: clamp(14px, 2.2vh, 22px);
  border: 2px solid var(--text);
  background: transparent;
  color: var(--text);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.12em;
  cursor: pointer;
  transition: background-color 150ms, color 150ms;
}

.audit-stream__action:hover {
  background: var(--text);
  color: var(--bg);
}

.audit-stream__action span {
  display: inline-block;
  margin-left: 10px;
  transition: transform 150ms;
}

.audit-stream__action:hover span {
  transform: translateX(4px);
}

.stream-empty {
  min-height: 220px;
  display: grid;
  place-items: center;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.12em;
}

@keyframes fade-in-up {
  from {
    opacity: 0;
    transform: translateY(24px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes ticker {
  from { transform: translateY(0); }
  to { transform: translateY(-50%); }
}

@media (prefers-reduced-motion: reduce) {
  .metric-tile,
  .audit-stream,
  .ticker-track,
  .audit-stream__live i {
    animation: none;
    opacity: 1;
  }
}

@media (max-width: 1280px) {
  .console-grid {
    grid-template-columns: minmax(0, 1.55fr) minmax(330px, 1fr);
  }
}

@media (max-width: 1080px) {
  .console-grid {
    grid-template-columns: 1fr;
    grid-template-rows: minmax(0, 1.18fr) minmax(240px, 0.82fr);
  }

  .metric-matrix {
    border-bottom: 1px solid var(--line);
    border-right: 0;
  }

  .audit-stream {
    border-top: 0;
  }
}

@media (max-width: 760px) {
  .console-grid {
    grid-template-rows: minmax(0, 1.08fr) minmax(210px, 0.92fr);
  }

  .metric-matrix {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .metric-tile,
  .metric-tile:nth-child(2n),
  .metric-tile:nth-last-child(-n + 2) {
    min-height: 0;
    padding: 12px;
    border-right: 1px solid var(--line);
    border-bottom: 1px solid var(--line);
  }

  .metric-tile:nth-child(2n) {
    border-right: 0;
  }

  .metric-tile:nth-last-child(-n + 2) {
    border-bottom: 0;
  }

  .metric-tile:last-child {
    border-bottom: 0;
  }

  .metric-tile > strong {
    right: -6px;
    bottom: -10px;
    font-size: clamp(42px, 16vw, 68px);
  }

  .metric-tile__head em,
  .metric-tile__hint,
  .metric-tile__value small {
    font-size: 8px;
    letter-spacing: 0.08em;
  }

  .metric-tile__head svg {
    display: none;
  }

  .metric-tile__head i {
    width: 30px;
    margin-top: 5px;
  }

  .metric-tile__value {
    font-size: clamp(26px, 9vw, 42px);
  }

  .audit-stream {
    min-height: 0;
    padding: 14px;
  }

  .audit-stream__head {
    align-items: center;
    flex-direction: row;
    padding-bottom: 12px;
  }

  .audit-stream__head h1 {
    font-size: 18px;
  }

  .audit-stream__head p {
    display: none;
  }

  .audit-stream__body {
    margin-top: 10px;
  }

  .ticker-card {
    padding: 10px;
  }

  .ticker-card p {
    font-size: 12px;
  }

  .audit-stream__action {
    min-height: 38px;
    margin-top: 10px;
    font-size: 9px;
  }
}
</style>
