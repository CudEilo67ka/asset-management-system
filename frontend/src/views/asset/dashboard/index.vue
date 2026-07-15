<template>
  <section class="content-page business-page asset-dashboard" v-loading="loading">
    <div class="dashboard-shell">
      <div class="dashboard-body">
        <section class="hero-grid">
          <div class="hero-main">
            <div class="hero-live">
              <span>asset management system</span>
              <i :class="{ 'is-alert': pendingTotal > 0 }"></i>
            </div>

            <div class="hero-title">
              <h1>资产总览<br><span>控制台</span></h1>
              <p>asset management system</p>
            </div>

            <div class="heartbeat-panel">
              <div class="heartbeat-grid" aria-hidden="true">
                <span
                  v-for="cell in heartbeatCells"
                  :key="cell.key"
                  :class="cell.active ? 'node-pulse-active' : 'node-pulse-normal'"
                  :style="{ animationDelay: cell.delay }"
                ></span>
              </div>
            </div>
          </div>

          <div class="hero-side">
            <button
              v-for="stat in heroStats"
              :key="stat.key"
              class="hero-stat"
              :class="{ 'hero-stat--primary': stat.primary, 'hero-stat--risk': stat.risk }"
              type="button"
              @click="go(stat.path, stat.query)"
            >
              <span>{{ stat.label }}</span>
              <div>
                <strong>{{ stat.value }}</strong>
                <em v-if="stat.unit">{{ stat.unit }}</em>
              </div>
              <small>{{ stat.hint }}</small>
              <b v-if="stat.risk">RISK</b>
            </button>
          </div>
        </section>

        <main class="dashboard-main">
          <section class="primary-grid">
            <article class="panel panel--trend">
              <div class="panel-head">
                <div>
                  <h2>资产变动趋势</h2>
                  <p>Asset Change & Status Allocation Trends</p>
                </div>
                <div class="switch-tabs">
                  <span>变动 LOAD</span>
                </div>
              </div>

              <div class="bar-canvas">
                <div class="chart-axis">
                  <span>峰值 MAX: {{ capacityMax }}</span>
                  <span>中位 MID: {{ Math.round(capacityMax / 2) }}</span>
                  <span>基线 BASE: 0</span>
                </div>
                <div class="capacity-bars">
                  <button
                    v-for="item in capacityRows"
                    :key="item.key"
                    class="capacity-bar"
                    :class="{ 'is-peak': item.peak }"
                    type="button"
                    :style="{ '--bar-height': item.height }"
                    @click="go(item.path, item.query)"
                  >
                    <b v-if="item.peak">峰值 {{ item.count }}</b>
                    <span>{{ item.label }}</span>
                  </button>
                </div>
              </div>

              <div class="chart-summary">
                <div class="chart-summary__meta">
                  <strong>合计 {{ numberText(capacityTotal) }}</strong>
                  <strong>峰值 {{ capacityPeak.label }} / {{ numberText(capacityPeak.count) }}</strong>
                </div>
                <div class="chart-summary__legend">
                  <span
                    v-for="item in capacityRows"
                    :key="'legend-' + item.key"
                    :class="{ 'is-peak': item.peak }"
                  >
                    <i></i>{{ item.label }} {{ numberText(item.count) }}
                  </span>
                </div>
              </div>
            </article>

            <article class="panel panel--logs">
              <div class="panel-head">
                <div>
                  <h2>最近资产变动记录</h2>
                  <p>Asset Registry Change Records / Live Logs</p>
                </div>
              </div>

              <div v-if="recentRows.length" class="log-list">
                <button
                  v-for="item in recentRows"
                  :key="item.key"
                  type="button"
                  class="log-row"
                  @click="go('/asset/flows')"
                >
                  <div>
                    <span>[ {{ item.action }} ]</span>
                    <time>{{ timeText(item.time) }}</time>
                  </div>
                  <strong>{{ item.target }}</strong>
                </button>
              </div>
              <div v-else class="soft-empty">暂无近期资产流转记录</div>

              <button class="panel-link" type="button" @click="go('/asset/flows')">
                查看完整资产流转
              </button>
            </article>
          </section>

          <section class="secondary-grid">
            <article class="panel panel--tasks">
              <div class="panel-head">
                <div>
                  <h2>待处理资产事务</h2>
                  <p>Pending Asset Tasks & Approvals</p>
                </div>
                <span class="panel-badge">{{ pendingTotal }} 个事项</span>
              </div>

              <div class="task-list">
                <button
                  v-for="item in taskChecklistRows"
                  :key="item.key"
                  type="button"
                  class="task-check"
                  :class="{ 'is-clear': item.count === 0, 'is-hot': item.count > 0 }"
                  @click="go(item.path, item.query)"
                >
                  <input type="checkbox" :checked="item.count === 0" disabled>
                  <div>
                    <strong>{{ item.title }}</strong>
                    <span>级别: {{ item.level }} / {{ item.detail }}</span>
                  </div>
                  <em>{{ item.count }}</em>
                </button>
              </div>
            </article>

            <article class="panel panel--heatmap">
              <div class="panel-head">
                <div>
                  <h2>资产分类活跃热力图</h2>
                  <p>Category Activity Heatmap Matrix</p>
                </div>
              </div>

              <div class="heatmap-grid" aria-label="资产分类活跃热力图">
                <button
                  v-for="cell in heatmapCells"
                  :key="cell.key"
                  type="button"
                  class="heat-cell"
                  :class="'level-' + cell.level"
                  :title="`${cell.label}: ${cell.count}`"
                  @click="go('/asset/categories')"
                ></button>
              </div>

              <div class="heatmap-legend">
                <span>分类样本: {{ categoryRows.length || statusRows.length }}</span>
                <div>
                  <span>低</span>
                  <i class="level-0"></i>
                  <i class="level-1"></i>
                  <i class="level-3"></i>
                  <i class="level-4"></i>
                  <span>高</span>
                </div>
              </div>

              <div class="heatmap-notes">
                <div>
                  <em v-for="item in heatmapSummaryRows" :key="item.key">
                    {{ item.label }} {{ numberText(item.count) }}
                  </em>
                </div>
              </div>
            </article>

            <article class="panel panel--progress">
              <div class="panel-head">
                <div>
                  <h2>资产状态分布</h2>
                  <p>Asset Status Inventory Ratio</p>
                </div>
              </div>

              <div class="progress-list">
                <button
                  v-for="item in progressRows"
                  :key="item.status"
                  type="button"
                  class="progress-row"
                  @click="go('/asset/assets', { status: item.status })"
                >
                  <div>
                    <strong :class="'text-' + item.tone">{{ item.label }}</strong>
                    <span>{{ item.percent }}%</span>
                  </div>
                  <i><em :class="'tone-' + item.tone" :style="{ width: item.width }"></em></i>
                </button>
              </div>
            </article>
          </section>
        </main>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { assetApi } from '../../../api/asset/asset'
import { applyApi } from '../../../api/asset/apply'
import { returnApi } from '../../../api/asset/return'
import { repairApi } from '../../../api/asset/repair'
import { scrapApi } from '../../../api/asset/scrap'
import { checkPlanApi } from '../../../api/asset/checkPlan'
import { reportApi } from '../../../api/asset/report'
import { normalizePage } from '../../../api/request'

const router = useRouter()
const loading = ref(false)
const overview = ref({})
const assets = ref([])
const recentSource = reactive({
  applies: [],
  returns: [],
  repairs: [],
  scraps: [],
  checks: []
})
const pending = reactive({
  applies: 0,
  returns: 0,
  repairs: 0,
  scraps: 0,
  disposals: 0,
  checks: 0
})

const statusBase = [
  { status: 1, label: '在库', tone: 'green' },
  { status: 2, label: '使用中', tone: 'light' },
  { status: 3, label: '维修中', tone: 'amber' },
  { status: 5, label: '归还中', tone: 'muted' },
  { status: 4, label: '已报废', tone: 'red' }
]

const heartbeatCells = Array.from({ length: 40 }, (_, index) => ({
  key: index + 1,
  active: [3, 8, 13, 19, 24, 31, 36].includes(index + 1),
  delay: `${((index * 0.34) % 3.6).toFixed(2)}s`
}))

const taskDetails = {
  apply: '待确认领用需求',
  return: '核验归还资产状态',
  repair: '确认维修受理或完工',
  scrap: '核查报废审批依据',
  dispose: '登记报废资产处置结果',
  check: '推进盘点计划执行'
}

const statusRows = computed(() => {
  const rows = overview.value.statusDistribution || []
  const counts = new Map(rows.map(item => [Number(item.status), Number(item.count) || 0]))
  const total = statusBase.reduce((sum, item) => sum + (counts.get(item.status) || 0), 0) || Number(overview.value.totalCount) || 0
  return statusBase.map(item => {
    const count = counts.get(item.status) || 0
    const ratio = total ? count / total : 0
    return {
      ...item,
      count,
      ratio,
      width: `${Math.max(ratio * 100, count ? 5 : 0)}%`
    }
  })
})

const inStockRate = computed(() => {
  const total = Number(overview.value.totalCount) || statusRows.value.reduce((sum, item) => sum + item.count, 0)
  if (!total) return 0
  return Math.round(statusCount(1) / total * 100)
})

const pendingTotal = computed(() => taskRows.value.reduce((sum, item) => sum + item.count, 0))

const taskRows = computed(() => {
  const rows = [
    { key: 'apply', label: '申领审批', count: pending.applies, path: '/asset/flows', query: { tab: 'applies', status: 1 } },
    { key: 'return', label: '归还确认', count: pending.returns, path: '/asset/flows', query: { tab: 'returns', status: 1 } },
    { key: 'repair', label: '维修受理', count: pending.repairs, path: '/asset/maintenance', query: { tab: 'repairs', status: 1 } },
    { key: 'scrap', label: '报废审批', count: pending.scraps, path: '/asset/maintenance', query: { tab: 'scraps', status: 1 } },
    { key: 'dispose', label: '处置登记', count: pending.disposals, path: '/asset/maintenance', query: { tab: 'scraps', status: 2 } },
    { key: 'check', label: '盘点计划', count: pending.checks, path: '/asset/inventory-finance', query: { tab: 'checkPlans', status: 1 } }
  ]
  const max = Math.max(...rows.map(item => item.count), 1)
  return rows.map(item => ({
    ...item,
    hot: item.count > 0,
    width: `${Math.max(item.count / max * 100, item.count ? 10 : 2)}%`
  }))
})

const taskChecklistRows = computed(() => {
  const sorted = [...taskRows.value].sort((a, b) => Number(b.hot) - Number(a.hot) || b.count - a.count)
  return sorted.slice(0, 3).map(item => ({
    ...item,
    title: item.count > 0 ? `${item.label}待处理` : `${item.label}已清空`,
    level: item.count >= 5 ? 'CRITICAL' : item.count > 0 ? 'HIGH' : 'CLEAR',
    detail: taskDetails[item.key] || '资产流程同步'
  }))
})

const capacityRows = computed(() => {
  const rows = [
    { key: 'stock', label: '在库', count: statusCount(1), path: '/asset/assets', query: { status: 1 } },
    { key: 'using', label: '领用', count: statusCount(2), path: '/asset/assets', query: { status: 2 } },
    { key: 'apply', label: '申领', count: pending.applies, path: '/asset/flows', query: { tab: 'applies', status: 1 } },
    { key: 'return', label: '归还', count: pending.returns + statusCount(5), path: '/asset/flows', query: { tab: 'returns' } },
    { key: 'repair', label: '维修', count: pending.repairs + statusCount(3), path: '/asset/maintenance', query: { tab: 'repairs' } },
    { key: 'check', label: '盘点', count: pending.checks, path: '/asset/inventory-finance', query: { tab: 'checkPlans' } },
    { key: 'scrap', label: '报废', count: pending.scraps + pending.disposals + statusCount(4), path: '/asset/maintenance', query: { tab: 'scraps' } }
  ]
  const max = Math.max(...rows.map(item => item.count), 1)
  const peak = Math.max(...rows.map(item => item.count), 0)
  const scale = Math.sqrt(max + 1)
  return rows.map((item, index) => ({
    ...item,
    key: `${item.key}-${index}`,
    peak: item.count === peak && peak > 0,
    height: `${Math.max(Math.sqrt(item.count + 1) / scale * 100, item.count ? 18 : 8)}%`
  }))
})

const capacityMax = computed(() => Math.max(...capacityRows.value.map(item => item.count), 0))
const capacityTotal = computed(() => capacityRows.value.reduce((sum, item) => sum + item.count, 0))
const capacityPeak = computed(() => capacityRows.value.reduce((peak, item) => {
  if (!peak || item.count > peak.count) return item
  return peak
}, null) || { label: '暂无', count: 0 })

const categoryRows = computed(() => {
  const source = rowsOf(overview.value.categoryDistribution)
  const fallback = categoryCountsFromAssets()
  const rows = source.length ? source : fallback
  const max = Math.max(...rows.map(item => Number(item.count) || 0), 1)
  return rows.slice(0, 7).map((item, index) => {
    const count = Number(item.count) || 0
    return {
      key: item.categoryId || item.categoryName || index,
      label: item.categoryName || item.category || '未分类',
      count,
      value: Number(item.value) || 0,
      width: `${Math.max(count / max * 100, count ? 8 : 2)}%`
    }
  })
})

const heatmapCells = computed(() => {
  const source = categoryRows.value.length ? categoryRows.value : statusRows.value
  const max = Math.max(...source.map(item => item.count), 1)
  return Array.from({ length: 30 }, (_, index) => {
    const item = source[index % Math.max(source.length, 1)] || { label: '暂无数据', count: 0 }
    const count = Number(item.count) || 0
    const level = count ? Math.min(4, Math.max(1, Math.ceil(count / max * 4))) : 0
    return {
      key: index + 1,
      label: item.label,
      count,
      level
    }
  })
})

const heatmapSummaryRows = computed(() => {
  const source = categoryRows.value.length
    ? categoryRows.value
    : statusRows.value.map(item => ({ key: item.status, label: item.label, count: item.count }))
  return [...source]
    .sort((a, b) => Number(b.count) - Number(a.count))
    .slice(0, 3)
})

const progressRows = computed(() => {
  const total = statusRows.value.reduce((sum, item) => sum + item.count, 0) || Number(overview.value.totalCount) || 0
  return statusRows.value.map(item => {
    const percent = total ? Math.round(item.count / total * 100) : 0
    return {
      ...item,
      percent,
      width: `${percent}%`
    }
  })
})

const heroStats = computed(() => [
  {
    key: 'total',
    label: '纳管资产总基数 / ASSETS',
    value: numberText(overview.value.totalCount),
    hint: `在库资产占比 ${inStockRate.value}%`,
    path: '/asset/assets',
    primary: true
  },
  {
    key: 'value',
    label: '资产原值合计 / VALUE',
    value: moneyText(overview.value.totalValue),
    hint: `${categoryRows.value.length} 个分类纳入总览`,
    path: '/asset/assets'
  },
  {
    key: 'category',
    label: '资产分类台账 / GROUPS',
    value: numberText(categoryRows.value.length),
    unit: 'GROUPS',
    hint: '按分类聚合资产规模',
    path: '/asset/categories'
  },
  {
    key: 'risk',
    label: '待办审批风险 / ALERTS',
    value: numberText(pendingTotal.value),
    hint: pendingTotal.value > 0 ? '需要资产管理员跟进' : '当前流程队列清空',
    path: '/asset/flows',
    risk: true
  }
])

const recentRows = computed(() => {
  const rows = [
    ...recentSource.applies.map(item => recordRow('申领', item.categoryName || item.assetName || item.applyNo, item.createTime, item.applyId || item.applyNo)),
    ...recentSource.returns.map(item => recordRow('归还', item.assetName || item.returnNo, item.createTime, item.returnId || item.returnNo)),
    ...recentSource.repairs.map(item => recordRow('报修', item.assetName || item.repairNo, item.createTime, item.repairId || item.repairNo)),
    ...recentSource.scraps.map(item => recordRow('报废', item.assetName || item.scrapNo, item.createTime, item.scrapId || item.scrapNo)),
    ...recentSource.checks.map(item => recordRow('盘点', item.planName || '盘点计划', item.createTime, item.planId || item.planName))
  ]
  return rows
    .filter(item => item.time)
    .sort((a, b) => new Date(b.time).getTime() - new Date(a.time).getTime())
    .slice(0, 5)
})

function categoryCountsFromAssets() {
  const groups = new Map()
  assets.value.forEach(item => {
    const key = item.categoryName || '未分类'
    const current = groups.get(key) || { categoryName: key, count: 0, value: 0 }
    current.count += 1
    current.value += Number(item.totalPrice ?? item.originalValue ?? 0) || 0
    groups.set(key, current)
  })
  return Array.from(groups.values())
}

function rowsOf(data) {
  return Array.isArray(data) ? data : data?.records || []
}

function statusCount(status) {
  return statusRows.value.find(item => item.status === status)?.count || 0
}

function numberText(value) {
  const n = Number(value) || 0
  return n.toLocaleString('zh-CN')
}

function moneyText(value) {
  const n = Number(value) || 0
  if (n >= 100000000) return `${(n / 100000000).toFixed(2)}亿`
  if (n >= 10000) return `${(n / 10000).toFixed(1)}万`
  return n.toLocaleString('zh-CN')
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

function recordRow(action, target, time, id) {
  return {
    key: `${action}-${id || target}-${time}`,
    action,
    target: target || '-',
    time
  }
}

function assignPage(result, target, key = 'records') {
  if (result.status !== 'fulfilled') return null
  const page = normalizePage(result.value)
  if (target && key) target[key] = page.records
  return page
}

async function loadDashboard() {
  loading.value = true
  try {
    const [
      overviewRes,
      assetsRes,
      applyPendingRes,
      returnPendingRes,
      repairPendingRes,
      scrapPendingRes,
      disposePendingRes,
      checkPendingRes,
      applyRecentRes,
      returnRecentRes,
      repairRecentRes,
      scrapRecentRes,
      checkRecentRes
    ] = await Promise.allSettled([
      reportApi.overview(),
      assetApi.page({ page: 1, pageSize: 500 }),
      applyApi.page({ page: 1, pageSize: 1, status: 1 }),
      returnApi.page({ page: 1, pageSize: 1, status: 1 }),
      repairApi.page({ page: 1, pageSize: 1, status: 1 }),
      scrapApi.page({ page: 1, pageSize: 1, status: 1 }),
      scrapApi.page({ page: 1, pageSize: 1, status: 2 }),
      checkPlanApi.page({ page: 1, pageSize: 1, status: 1 }),
      applyApi.page({ page: 1, pageSize: 4 }),
      returnApi.page({ page: 1, pageSize: 4 }),
      repairApi.page({ page: 1, pageSize: 4 }),
      scrapApi.page({ page: 1, pageSize: 4 }),
      checkPlanApi.page({ page: 1, pageSize: 4 })
    ])

    if (overviewRes.status === 'fulfilled') overview.value = overviewRes.value || {}
    if (assetsRes.status === 'fulfilled') assets.value = normalizePage(assetsRes.value).records

    pending.applies = normalizeTotal(applyPendingRes)
    pending.returns = normalizeTotal(returnPendingRes)
    pending.repairs = normalizeTotal(repairPendingRes)
    pending.scraps = normalizeTotal(scrapPendingRes)
    pending.disposals = normalizeTotal(disposePendingRes)
    pending.checks = normalizeTotal(checkPendingRes)

    assignPage(applyRecentRes, recentSource, 'applies')
    assignPage(returnRecentRes, recentSource, 'returns')
    assignPage(repairRecentRes, recentSource, 'repairs')
    assignPage(scrapRecentRes, recentSource, 'scraps')
    assignPage(checkRecentRes, recentSource, 'checks')
  } finally {
    loading.value = false
  }
}

function normalizeTotal(result) {
  if (result.status !== 'fulfilled') return 0
  return normalizePage(result.value).total
}

function go(path, query = {}) {
  router.push({ path, query })
}

onMounted(loadDashboard)
</script>

<style scoped>
.asset-dashboard.content-page {
  display: block;
  padding: 0;
  background:
    radial-gradient(circle at 12% 0, rgba(255, 61, 0, 0.08), transparent 28%),
    var(--bg);
}

.dashboard-shell {
  display: block;
  min-height: auto;
  color: var(--text);
  background: var(--bg);
}

.dashboard-body {
  width: 100%;
  min-width: 0;
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(360px, 1fr) minmax(360px, 0.92fr);
  border-bottom: 1px solid var(--line);
  background: var(--bg);
}

.hero-main {
  position: relative;
  min-height: 390px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 18px;
  padding: clamp(24px, 3.2vw, 42px);
  border-right: 1px solid var(--line);
  overflow: hidden;
  background-image:
    linear-gradient(to right, #161616 1px, transparent 1px),
    linear-gradient(to bottom, #161616 1px, transparent 1px);
  background-size: 32px 32px;
}

.hero-main::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: linear-gradient(90deg, rgba(255, 61, 0, 0.08), transparent 42%);
}

.hero-live,
.hero-title,
.heartbeat-panel {
  position: relative;
  z-index: 1;
}

.hero-live,
.hero-stat span,
.hero-stat small,
.hero-stat em,
.panel-head p,
.switch-tabs,
.chart-axis,
.chart-summary,
.capacity-bar span,
.capacity-bar b,
.log-row div,
.log-row small,
.panel-link,
.panel-badge,
.task-check span,
.task-check em,
.heatmap-legend,
.heatmap-notes,
.progress-row {
  font-family: var(--font-mono);
}

.hero-live {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 18px;
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: none;
}

.hero-live span:first-child {
  padding: 3px 7px;
  background: var(--accent);
  color: var(--bg);
}

.hero-live i {
  width: 7px;
  height: 7px;
  background: var(--success);
}

.hero-live i.is-alert {
  background: var(--accent);
  animation: quiet-pulse 2.4s ease-in-out infinite;
}

.hero-title {
  display: grid;
  gap: 12px;
}

.hero-title h1 {
  margin: 0;
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(34px, 4.2vw, 60px);
  font-weight: 900;
  line-height: 0.95;
  letter-spacing: 0;
  text-transform: uppercase;
}

.hero-title h1 span {
  color: var(--accent);
}

.hero-title p {
  max-width: 420px;
  margin: 0;
  padding-top: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
  line-height: 1.7;
  text-transform: none;
}

.heartbeat-panel {
  width: min(360px, 100%);
  display: grid;
  padding: 14px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(10, 10, 10, 0.58);
}

.heartbeat-grid {
  display: grid;
  grid-template-columns: repeat(10, 1fr);
  gap: 8px;
}

.heartbeat-grid span {
  height: 9px;
  background: var(--line);
}

.hero-side {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.hero-stat {
  position: relative;
  min-height: 156px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 14px;
  padding: clamp(20px, 2.4vw, 28px);
  border: 0;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  background: rgba(18, 18, 18, 0.3);
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background-color 150ms ease;
}

.hero-stat:nth-child(2n) {
  border-right: 0;
}

.hero-stat:nth-last-child(-n + 2) {
  border-bottom: 0;
}

.hero-stat:hover {
  background: rgba(255, 61, 0, 0.06);
}

.hero-stat--primary {
  background: rgba(255, 61, 0, 0.035);
}

.hero-stat--risk {
  border-top: 1px solid var(--accent);
}

.hero-stat span,
.hero-stat small {
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.hero-stat div {
  display: flex;
  align-items: end;
  gap: 8px;
}

.hero-stat strong {
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(28px, 3vw, 42px);
  font-weight: 900;
  line-height: 0.95;
  letter-spacing: 0;
}

.hero-stat em {
  color: var(--subtle);
  font-size: 10px;
  font-style: normal;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.hero-stat b {
  position: absolute;
  top: 0;
  right: 0;
  padding: 3px 8px;
  background: var(--accent);
  color: var(--bg);
  font-family: var(--font-mono);
  font-size: 9px;
  font-weight: 900;
}

.hero-stat--risk strong {
  color: var(--accent);
}

.dashboard-main {
  width: 100%;
  max-width: 1800px;
  display: grid;
  gap: 40px;
  margin: 0 auto;
  padding: clamp(22px, 3vw, 40px);
}

.primary-grid,
.secondary-grid {
  display: grid;
  gap: 40px;
}

.primary-grid {
  grid-template-columns: minmax(0, 2fr) minmax(320px, 1fr);
}

.secondary-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.panel {
  position: relative;
  min-width: 0;
  border: 1px solid var(--line);
  background: var(--bg);
  overflow: hidden;
}

.panel-head {
  min-height: 86px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 24px;
  border-bottom: 1px solid var(--line);
  background: rgba(18, 18, 18, 0.72);
}

.panel-head h2 {
  margin: 0;
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 900;
  letter-spacing: 0;
}

.panel-head p {
  margin: 5px 0 0;
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.switch-tabs {
  flex: 0 0 auto;
  display: flex;
  border: 1px solid var(--line);
  color: var(--subtle);
  font-size: 11px;
  font-weight: 800;
}

.switch-tabs span,
.switch-tabs button {
  min-height: 28px;
  padding: 0 11px;
}

.switch-tabs span {
  display: inline-flex;
  align-items: center;
  background: var(--accent);
  color: var(--bg);
}

.switch-tabs button {
  border: 0;
  border-left: 1px solid var(--line);
  background: transparent;
  color: var(--subtle);
  cursor: pointer;
}

.switch-tabs button:hover {
  color: var(--text);
}

.bar-canvas {
  position: relative;
  height: 320px;
  padding: 32px;
  background-image:
    linear-gradient(to right, #161616 1px, transparent 1px),
    linear-gradient(to bottom, #161616 1px, transparent 1px);
  background-size: 32px 32px;
}

.chart-axis {
  position: absolute;
  inset: 32px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  pointer-events: none;
}

.chart-axis span {
  display: block;
  width: 100%;
  padding-top: 4px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  color: var(--subtle);
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.1em;
}

.capacity-bars {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: clamp(10px, 2vw, 28px);
  height: 100%;
  padding: 28px 24px 0;
}

.capacity-bar {
  position: relative;
  width: 54px;
  max-width: 15%;
  height: var(--bar-height);
  min-height: 28px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding-top: 9px;
  border: 1px solid var(--line);
  background: var(--surface-2);
  color: var(--subtle);
  cursor: pointer;
  transition: border-color 150ms ease, background-color 150ms ease;
}

.capacity-bar:hover {
  border-color: var(--line-strong);
}

.capacity-bar.is-peak {
  border-color: var(--accent);
  background: rgba(255, 61, 0, 0.12);
}

.capacity-bar span {
  color: currentColor;
  font-size: 9px;
  font-weight: 800;
  writing-mode: vertical-lr;
}

.capacity-bar.is-peak span {
  color: var(--accent);
}

.capacity-bar b {
  position: absolute;
  top: -28px;
  left: 50%;
  transform: translateX(-50%);
  padding: 4px 8px;
  background: var(--accent);
  color: var(--bg);
  font-size: 9px;
  font-weight: 900;
  white-space: nowrap;
}

.chart-summary {
  display: grid;
  gap: 12px;
  padding: 16px 24px 18px;
  border-top: 1px solid var(--line);
  background: rgba(18, 18, 18, 0.46);
}

.chart-summary__meta,
.chart-summary__legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 16px;
}

.chart-summary__meta {
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.1em;
}

.chart-summary__meta strong {
  color: var(--text);
  font-weight: 900;
}

.chart-summary__legend span {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 22px;
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.08em;
  white-space: nowrap;
}

.chart-summary__legend i {
  width: 7px;
  height: 7px;
  border: 1px solid var(--line);
  background: rgba(250, 250, 250, 0.52);
}

.chart-summary__legend span.is-peak {
  color: var(--accent);
}

.chart-summary__legend span.is-peak i {
  border-color: var(--accent);
  background: var(--accent);
}

.log-list {
  max-height: 352px;
  overflow: auto;
}

.log-row {
  width: 100%;
  display: grid;
  gap: 6px;
  padding: 18px 20px;
  border: 0;
  border-bottom: 1px solid var(--line);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background-color 150ms ease;
}

.log-row:hover {
  background: rgba(255, 255, 255, 0.035);
}

.log-row div {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  color: var(--subtle);
  font-size: 11px;
  font-weight: 800;
}

.log-row:first-child div span {
  color: var(--accent);
}

.log-row strong {
  min-width: 0;
  overflow: hidden;
  color: var(--text);
  font-size: 14px;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.log-row small {
  color: var(--subtle);
  font-size: 11px;
}

.panel-link {
  width: 100%;
  min-height: 48px;
  border: 0;
  border-top: 1px solid var(--line);
  background: var(--surface-2);
  color: var(--subtle);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: 0.14em;
  cursor: pointer;
  transition: color 150ms ease, background-color 150ms ease;
}

.panel-link:hover {
  background: var(--bg);
  color: var(--accent);
}

.panel-badge {
  flex: 0 0 auto;
  padding: 3px 8px;
  background: var(--accent);
  color: var(--bg);
  font-size: 11px;
  font-weight: 900;
}

.task-list {
  display: grid;
  gap: 8px;
  padding: 8px;
}

.task-check {
  width: 100%;
  min-height: 74px;
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr) 32px;
  align-items: start;
  gap: 14px;
  padding: 16px;
  border: 1px solid var(--line);
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 150ms ease, background-color 150ms ease;
}

.task-check:hover {
  border-color: var(--accent);
  background: rgba(255, 61, 0, 0.055);
}

.task-check input {
  width: 16px;
  height: 16px;
  margin: 2px 0 0;
  border: 1px solid var(--line-strong);
  appearance: none;
  background: var(--bg);
}

.task-check input:checked {
  background: var(--accent);
}

.task-check strong {
  display: block;
  color: var(--text);
  font-size: 14px;
  font-weight: 900;
}

.task-check span {
  display: block;
  margin-top: 7px;
  color: var(--subtle);
  font-size: 11px;
  line-height: 1.45;
}

.task-check em {
  color: var(--accent);
  font-size: 15px;
  font-style: normal;
  font-weight: 900;
  text-align: right;
}

.task-check.is-clear em {
  color: var(--subtle);
}

.heatmap-grid {
  display: grid;
  grid-template-columns: repeat(10, minmax(16px, 1fr));
  gap: 6px;
  padding: 24px;
}

.heat-cell {
  aspect-ratio: 1;
  border: 1px solid var(--line);
  background: var(--surface-2);
  cursor: pointer;
  transition: border-color 150ms ease, transform 150ms ease;
}

.heat-cell:hover {
  border-color: var(--accent);
  transform: translateY(-1px);
}

.heat-cell.level-0,
.heatmap-legend i.level-0 {
  background: var(--surface-2);
}

.heat-cell.level-1,
.heatmap-legend i.level-1 {
  background: rgba(255, 61, 0, 0.2);
}

.heat-cell.level-2 {
  background: rgba(255, 61, 0, 0.4);
}

.heat-cell.level-3,
.heatmap-legend i.level-3 {
  background: rgba(255, 61, 0, 0.72);
}

.heat-cell.level-4,
.heatmap-legend i.level-4 {
  background: var(--accent);
}

.heatmap-legend {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 0 24px 24px;
  color: var(--subtle);
  font-size: 11px;
  font-weight: 800;
}

.heatmap-legend div {
  display: flex;
  align-items: center;
  gap: 5px;
}

.heatmap-legend i {
  width: 11px;
  height: 11px;
  display: block;
  border: 1px solid var(--line);
}

.heatmap-notes {
  display: grid;
  gap: 10px;
  padding: 0 24px 24px;
  color: var(--subtle);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.08em;
  line-height: 1.6;
}

.heatmap-notes div {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.heatmap-notes em {
  min-height: 24px;
  display: inline-flex;
  align-items: center;
  padding: 0 8px;
  border: 1px solid var(--line);
  color: var(--text);
  font-style: normal;
  white-space: nowrap;
}

.progress-list {
  display: grid;
  gap: 18px;
  padding: 26px 24px;
}

.progress-row {
  display: grid;
  gap: 8px;
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
  text-align: left;
}

.progress-row div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--subtle);
  font-size: 11px;
  font-weight: 900;
}

.progress-row strong {
  color: var(--text);
}

.progress-row i {
  height: 7px;
  border: 1px solid var(--line);
  background: var(--surface-2);
}

.progress-row em {
  display: block;
  height: 100%;
  min-width: 1px;
  animation: bar-reveal 720ms cubic-bezier(0.25, 0, 0, 1) both;
}

.soft-empty {
  min-height: 180px;
  display: grid;
  place-items: center;
  color: var(--subtle);
  font-size: 13px;
}

.tone-green { background: var(--success); }
.tone-light { background: rgba(250, 250, 250, 0.82); }
.tone-amber { background: var(--warning); }
.tone-muted { background: var(--muted); }
.tone-red { background: var(--danger); }

.text-green { color: var(--success) !important; }
.text-light { color: var(--text) !important; }
.text-amber { color: var(--warning) !important; }
.text-muted { color: var(--muted) !important; }
.text-red { color: var(--danger) !important; }

@keyframes matrix-pulse {
  0%, 100% { opacity: 0.2; background-color: var(--line); }
  50% { opacity: 1; background-color: var(--accent); }
}

@keyframes matrix-pulse-normal {
  0%, 100% { opacity: 0.3; background-color: var(--line); }
  50% { opacity: 1; background-color: var(--text); }
}

.node-pulse-active {
  animation: matrix-pulse 4s infinite ease-in-out;
}

.node-pulse-normal {
  animation: matrix-pulse-normal 3s infinite ease-in-out;
}

@keyframes quiet-pulse {
  0%, 100% { opacity: 0.42; }
  50% { opacity: 1; }
}

@keyframes bar-reveal {
  from { transform: scaleX(0.12); transform-origin: left; opacity: 0.45; }
  to { transform: scaleX(1); transform-origin: left; opacity: 1; }
}

@media (prefers-reduced-motion: reduce) {
  .hero-live i.is-alert,
  .node-pulse-active,
  .node-pulse-normal,
  .progress-row em {
    animation: none;
  }
}

@media (max-width: 1120px) {
  .hero-grid,
  .primary-grid,
  .secondary-grid {
    grid-template-columns: 1fr;
  }

  .hero-main {
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }
}

@media (max-width: 760px) {
  .hero-main {
    min-height: auto;
    padding: 24px 18px;
  }

  .hero-side {
    grid-template-columns: 1fr;
  }

  .hero-stat {
    min-height: 142px;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .hero-stat:nth-last-child(-n + 2) {
    border-bottom: 1px solid var(--line);
  }

  .hero-stat:last-child {
    border-bottom: 0;
  }

  .dashboard-main {
    gap: 28px;
    padding: 18px;
  }

  .primary-grid,
  .secondary-grid {
    gap: 28px;
  }

  .panel-head {
    align-items: stretch;
    flex-direction: column;
    padding: 18px;
  }

  .bar-canvas {
    height: 280px;
    padding: 22px;
  }

  .chart-axis {
    inset: 22px;
  }

  .capacity-bars {
    gap: 8px;
    padding-inline: 4px;
  }

  .capacity-bar {
    width: 36px;
  }

  .heartbeat-grid,
  .heatmap-grid {
    grid-template-columns: repeat(5, minmax(16px, 1fr));
  }

  .heatmap-legend {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
