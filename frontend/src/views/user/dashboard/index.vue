<template>
  <section class="content-page business-page user-dashboard" v-loading="loading">
    <section class="user-hero">
      <div class="user-hero__main">
        <div class="user-hero__identity">
          <span>{{ userName }}</span>
          <small>USER WORKBENCH</small>
        </div>
        <h1>个人总览</h1>
        <div class="user-hero__signals" aria-label="个人事务概览">
          <span><b>{{ pendingApplyCount }}</b> 待审批申领</span>
          <span><b>{{ pendingReturnCount }}</b> 待确认归还</span>
          <span><b>{{ activeRepairCount }}</b> 处理中报修</span>
        </div>
        <div class="user-hero__actions">
          <el-button :icon="Refresh" @click="loadDashboard">刷新</el-button>
          <el-button type="primary" :icon="DocumentAdd" @click="go('/user/applies')">发起申领</el-button>
        </div>
      </div>

      <div class="user-hero__rail" aria-label="用户端功能统计">
        <button v-for="item in metricCards" :key="item.key" class="rail-metric" type="button" @click="go(item.path)">
          <span class="rail-metric__code">{{ item.code }}</span>
          <strong>{{ item.value }}</strong>
          <small>{{ item.label }}</small>
          <em>{{ item.hint }}</em>
        </button>
      </div>
    </section>

    <section class="module-card recent-panel">
      <div class="panel-headline panel-headline--split">
        <div class="panel-title-group">
          <strong class="panel-title">最近申请</strong>
          <span class="section-kicker">RECENT APPLICATIONS</span>
        </div>
        <el-button link type="primary" @click="go('/user/history')">查看全部</el-button>
      </div>
      <el-table :data="recentRecords" stripe>
        <el-table-column prop="type" label="类型" width="96">
          <template #default="{ row }">
            <span class="type-chip">{{ typeLabel(recordType(row)) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="no" label="单号" min-width="150">
          <template #default="{ row }">
            <span class="mono-text">{{ recordNo(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="assetName" label="资产" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.assetName || row.categoryName || row.title || '-' }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因/说明" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.reason || row.faultDesc || row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <span class="status-chip" :class="statusClass(row.status)">{{ statusText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="168" />
      </el-table>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import {
  DocumentAdd,
  Refresh
} from '@element-plus/icons-vue'
import { userAssetApi } from '../../../api/user/asset'
import { userApplyApi } from '../../../api/user/apply'
import { userReturnApi } from '../../../api/user/return'
import { userRepairApi } from '../../../api/user/repair'
import { userHistoryApi } from '../../../api/user/history'
import { normalizePage } from '../../../api/request'
import { useAuthStore } from '../../../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const state = reactive({
  loading: false,
  assetsTotal: 0,
  appliesTotal: 0,
  returnsTotal: 0,
  repairsTotal: 0,
  historyTotal: 0,
  pendingApplies: 0,
  pendingReturns: 0,
  activeRepairs: 0,
  recentRecords: []
})

const loading = computed(() => state.loading)
const userName = computed(() => authStore.user?.nickname || authStore.user?.realName || authStore.user?.username || 'USER')
const pendingApplyCount = computed(() => state.pendingApplies)
const pendingReturnCount = computed(() => state.pendingReturns)
const activeRepairCount = computed(() => state.activeRepairs)
const recentRecords = computed(() => state.recentRecords)

const metricCards = computed(() => [
  { key: 'asset', code: 'AST', label: '我的资产', value: state.assetsTotal, hint: '查看名下资产', path: '/user/assets' },
  { key: 'apply', code: 'APL', label: '资产申领', value: state.appliesTotal, hint: `${state.pendingApplies} 条待审批`, path: '/user/applies' },
  { key: 'service', code: 'SRV', label: '报修归还', value: state.returnsTotal + state.repairsTotal, hint: `${state.activeRepairs} 条处理中`, path: '/user/repairs' },
  { key: 'history', code: 'LOG', label: '最近申请', value: state.historyTotal, hint: '查看申请记录', path: '/user/history' }
])

function pageTotal(result) {
  return normalizePage(result).total
}

function pageRecords(result) {
  return normalizePage(result).records
}

function statusText(row) {
  if (row.statusName) return row.statusName
  if (typeof row.status === 'string') return row.status || '-'
  const status = Number(row.status)
  const type = recordType(row)
  const maps = {
    apply: { 1: '待审批', 2: '已分配', 3: '已驳回', 4: '已撤销' },
    return: { 1: '待确认', 2: '已确认', 3: '已驳回', 4: '已撤销' },
    repair: { 1: '待受理', 2: '维修中', 3: '已完成', 4: '已关闭' }
  }
  return maps[type]?.[status] || row.status || '-'
}

function statusClass(status) {
  const value = Number(status)
  if ([2, 3].includes(value)) return 'is-success'
  if (value === 1) return 'is-warning'
  if (value === 4) return 'is-muted'
  return 'is-neutral'
}

function typeLabel(type) {
  return { apply: '申领', return: '归还', repair: '报修' }[type] || type || '-'
}

function recordType(row) {
  return row.type || row.applyType || ''
}

function recordNo(row) {
  return row.no || row.applyNo || row.returnNo || row.repairNo || '-'
}

function go(path) {
  router.push(path)
}

async function loadDashboard() {
  state.loading = true
  try {
    const [
      assets,
      applies,
      pendingApplies,
      returns,
      pendingReturns,
      repairs,
      pendingRepairs,
      workingRepairs,
      history
    ] = await Promise.allSettled([
      userAssetApi.page({ page: 1, pageSize: 6 }),
      userApplyApi.page({ page: 1, pageSize: 6 }),
      userApplyApi.page({ page: 1, pageSize: 1, status: 1 }),
      userReturnApi.page({ page: 1, pageSize: 6 }),
      userReturnApi.page({ page: 1, pageSize: 1, status: 1 }),
      userRepairApi.page({ page: 1, pageSize: 6 }),
      userRepairApi.page({ page: 1, pageSize: 1, status: 1 }),
      userRepairApi.page({ page: 1, pageSize: 1, status: 2 }),
      userHistoryApi.page({ page: 1, pageSize: 6 })
    ])

    if (assets.status === 'fulfilled') state.assetsTotal = pageTotal(assets.value)
    if (applies.status === 'fulfilled') state.appliesTotal = pageTotal(applies.value)
    if (pendingApplies.status === 'fulfilled') state.pendingApplies = pageTotal(pendingApplies.value)
    if (returns.status === 'fulfilled') state.returnsTotal = pageTotal(returns.value)
    if (pendingReturns.status === 'fulfilled') state.pendingReturns = pageTotal(pendingReturns.value)
    if (repairs.status === 'fulfilled') state.repairsTotal = pageTotal(repairs.value)
    state.activeRepairs =
      (pendingRepairs.status === 'fulfilled' ? pageTotal(pendingRepairs.value) : 0) +
      (workingRepairs.status === 'fulfilled' ? pageTotal(workingRepairs.value) : 0)
    if (history.status === 'fulfilled') {
      state.historyTotal = pageTotal(history.value)
      state.recentRecords = pageRecords(history.value)
    }
  } finally {
    state.loading = false
  }
}

onMounted(loadDashboard)
</script>

<style scoped>
.user-dashboard {
  gap: 18px;
}

.section-kicker {
  display: block;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 900;
  letter-spacing: .2em;
  text-transform: uppercase;
}

.user-hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(280px, .68fr) minmax(440px, 1fr);
  gap: 22px;
  min-height: 224px;
  padding: 24px;
  border: 1px solid var(--line);
  overflow: hidden;
  background:
    linear-gradient(90deg, rgba(255, 61, 0, .12), transparent 38%),
    repeating-linear-gradient(90deg, rgba(255,255,255,.03) 0 1px, transparent 1px 58px),
    var(--surface);
}

.user-hero::after {
  content: 'USER';
  position: absolute;
  right: 18px;
  bottom: -26px;
  color: rgba(255, 255, 255, .03);
  font-family: var(--font-display);
  font-size: clamp(82px, 12vw, 154px);
  font-weight: 900;
  line-height: .8;
}

.user-hero__main,
.user-hero__rail {
  position: relative;
  z-index: 1;
}

.user-hero__main {
  display: grid;
  align-content: center;
  gap: 16px;
  min-width: 0;
}

.user-hero__identity {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.user-hero__identity span,
.user-hero__identity small {
  min-height: 28px;
  max-width: 100%;
  display: inline-flex;
  align-items: center;
  padding: 0 10px;
  border: 1px solid rgba(255, 255, 255, .08);
  background: rgba(10, 10, 10, .58);
  color: var(--muted);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: .1em;
  line-height: 1.2;
  overflow-wrap: anywhere;
}

.user-hero__identity span {
  color: var(--text);
}

.user-hero__main h1 {
  margin: 0;
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(30px, 3.2vw, 46px);
  font-weight: 900;
  line-height: 1;
  letter-spacing: -0.04em;
}

.user-hero__signals,
.user-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.user-hero__signals span {
  display: inline-flex;
  align-items: center;
  min-height: 34px;
  padding: 0 12px;
  border: 1px solid rgba(255, 255, 255, .08);
  background: rgba(10, 10, 10, .55);
  color: var(--muted);
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: .08em;
}

.user-hero__signals b {
  margin-right: 6px;
  color: var(--text);
}

.user-hero__rail {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  align-content: center;
}

.rail-metric {
  min-height: 132px;
  display: grid;
  align-content: start;
  grid-template-rows: auto auto auto 1fr;
  gap: 7px;
  padding: 16px;
  border: 1px solid var(--line-strong);
  background: rgba(10, 10, 10, .72);
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 150ms, background-color 150ms;
}

.rail-metric:hover {
  border-color: rgba(255, 61, 0, .52);
  background: rgba(255, 61, 0, .07);
}

.rail-metric__code {
  display: block;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: .16em;
  line-height: 1.2;
}

.rail-metric strong {
  margin-top: 4px;
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(30px, 3vw, 42px);
  line-height: .95;
  letter-spacing: -0.055em;
}

.rail-metric small {
  display: block;
  color: var(--text);
  font-size: 14px;
  font-weight: 900;
  line-height: 1.25;
}

.rail-metric em {
  display: block;
  align-self: end;
  color: var(--muted);
  font-size: 12px;
  font-style: normal;
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.module-card {
  min-width: 0;
  padding: 20px;
}

.panel-headline {
  display: flex;
  flex-direction: column;
  gap: 0;
  margin-bottom: 16px;
}

.panel-headline strong {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 900;
  letter-spacing: -0.04em;
}

.panel-headline--split {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.panel-title-group {
  display: grid;
  gap: 9px;
  min-width: 0;
}

.panel-title-group .section-kicker {
  margin-top: 0;
}

.panel-title {
  display: block;
  line-height: 1;
}

.recent-panel {
  padding-bottom: 0;
  overflow: hidden;
}

.recent-panel :deep(.el-table) {
  min-width: 760px;
  margin: 0 -20px;
  width: calc(100% + 40px);
}

.mono-text {
  font-family: var(--font-mono);
  font-size: 12px;
}

.type-chip,
.status-chip {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 8px;
  border: 1px solid var(--line);
  color: var(--muted);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 800;
}

.status-chip.is-warning {
  border-color: rgba(255, 214, 0, .42);
  color: #ffe66d;
}

.status-chip.is-success {
  border-color: rgba(0, 200, 83, .4);
  color: #7dffaa;
}

.status-chip.is-muted {
  color: var(--subtle);
}

@media (max-width: 1180px) {
  .user-hero {
    grid-template-columns: 1fr;
  }

  .user-hero__rail {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 680px) {
  .user-hero,
  .module-card {
    padding: 18px;
  }

  .user-hero__rail {
    grid-template-columns: 1fr;
  }

  .panel-headline--split {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
