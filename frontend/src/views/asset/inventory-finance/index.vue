<template>
  <section class="content-page business-page data-page">
    <div class="asset-tabs" role="tablist" aria-label="盘点折旧模块">
      <button v-for="item in visibleTabs" :key="item.name" class="asset-tabs__item" :class="{ 'is-active': activeTab === item.name }" type="button" role="tab" :aria-selected="activeTab === item.name" @click="switchTab(item.name)">{{ item.label }}</button>
      <span class="asset-tabs__meta">{{ activeMeta }}</span>
    </div>

    <div class="data-card">
      <div class="data-card__body" v-loading="tabLoading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-if="activeTab === 'checkPlans'"
              v-model="checkQuery.keyword"
              :placeholder="activeSearchPlaceholder"
              clearable
              class="data-search"
              @input="onQuickSearch"
            >
              <template #prefix>
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="11" cy="11" r="8" />
                  <path d="M21 21l-4.35-4.35" />
                </svg>
              </template>
            </el-input>
            <el-input
              v-else
              v-model="depQuery.keyword"
              :placeholder="activeSearchPlaceholder"
              clearable
              class="data-search"
              @input="onQuickSearch"
            >
              <template #prefix>
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="11" cy="11" r="8" />
                  <path d="M21 21l-4.35-4.35" />
                </svg>
              </template>
            </el-input>
            <div v-if="activeTab === 'checkPlans'" class="data-filter">
              <span class="data-filter__label">状态</span>
              <el-select v-model="checkStatus" clearable placeholder="全部状态" class="data-filter__control" @change="applyActiveQuery">
                <el-option v-for="s in checkStatusOptions" :key="'check-status-' + s.value" :label="s.label" :value="s.value" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyActiveQuery">查询</el-button>
              <el-button @click="resetActiveQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="activeTab === 'checkPlans' && permission.hasPerm('asset:check:create')" type="primary" @click="openCheckCreate">新增计划</el-button>
            <el-button v-if="activeTab === 'depreciations' && permission.hasPerm('asset:depreciation:calculate')" type="primary" @click="depCalcVisible = true">手动计提</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 900px">
      <el-table v-if="activeTab === 'checkPlans'" :data="checkPage.records" stripe height="100%" @row-dblclick="openCheckResults">
        <el-table-column prop="planName" label="计划名称" min-width="180" />
        <el-table-column prop="planType" label="类型" width="100" />
        <el-table-column prop="deadline" label="截止日期" min-width="130" />
        <el-table-column prop="checkUserNames" label="盘点人员" min-width="170" show-overflow-tooltip />
        <el-table-column label="状态" width="110"><template #default="{ row }"><StatusTag :value="row.status" :map="checkPlanStatusMap" /></template></el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="260" fixed="right" class-name="data-action-column">
          <template #default="{ row }">
            <div class="data-row-actions">
              <el-button v-if="permission.hasPerm('asset:check:query')" class="data-row-action" link type="primary" @click="openCheckResults(row)">结果</el-button>
              <el-button v-if="permission.hasPerm('asset:check:update') && row.status !== 2" class="data-row-action data-row-action--primary" link type="primary" @click="openCheckResultForm(row)">录入</el-button>
              <ConfirmButton v-if="permission.hasPerm('asset:check:complete') && row.status !== 2" class="data-row-action data-row-action--primary" title="完成盘点" message="完成后将锁定该盘点计划，确认继续？" @confirm="completeCheck(row)">完成</ConfirmButton>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-table v-else :data="depPage.records" stripe height="100%">
        <el-table-column prop="assetCode" label="资产编码" min-width="150" />
        <el-table-column prop="assetName" label="资产名称" min-width="170" />
        <el-table-column prop="period" label="期间" width="100" />
        <el-table-column prop="originalValue" label="原值" min-width="120"><template #default="{ row }"><span class="mono-num">{{ row.originalValue != null ? '¥' + Number(row.originalValue).toLocaleString() : '-' }}</span></template></el-table-column>
        <el-table-column prop="depreciationAmount" label="本期折旧" min-width="120"><template #default="{ row }"><span class="mono-num">{{ row.depreciationAmount != null ? '¥' + Number(row.depreciationAmount).toLocaleString() : '-' }}</span></template></el-table-column>
        <el-table-column prop="accumulatedDepreciation" label="累计折旧" min-width="120"><template #default="{ row }"><span class="mono-num">{{ row.accumulatedDepreciation != null ? '¥' + Number(row.accumulatedDepreciation).toLocaleString() : '-' }}</span></template></el-table-column>
        <el-table-column prop="netValue" label="净值" min-width="120"><template #default="{ row }"><span class="mono-num">{{ row.netValue != null ? '¥' + Number(row.netValue).toLocaleString() : '-' }}</span></template></el-table-column>
        <el-table-column prop="createTime" label="计提时间" min-width="170" />
      </el-table>
        </div>
        <div class="data-pagination">
          <el-pagination v-if="activeTab === 'checkPlans'" v-model:current-page="checkQuery.page" v-model:page-size="checkQuery.pageSize" :total="checkPage.total" layout="total, sizes, prev, pager, next" @current-change="loadCheckPlans" @size-change="loadCheckPlans" />
          <el-pagination v-else v-model:current-page="depQuery.page" v-model:page-size="depQuery.pageSize" :total="depPage.total" layout="total, sizes, prev, pager, next" @current-change="loadDepreciations" @size-change="loadDepreciations" />
        </div>
      </div>
    </div>

    <transition name="panel-slide">
      <div v-if="checkResultsVisible" class="panel-overlay" @click.self="checkResultsVisible = false">
        <aside class="detail-sidebar">
          <div class="detail-sidebar__head">
            <span class="detail-sidebar__title">{{ currentCheck?.planName || '盘点结果' }}</span>
            <button class="detail-sidebar__close" @click="checkResultsVisible = false">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
          <div class="detail-sidebar__body">
            <div v-if="currentCheck" class="detail-grid">
              <div class="detail-grid__field"><span class="detail-grid__label">计划名称</span><span class="detail-grid__value">{{ currentCheck.planName }}</span></div>
              <div class="detail-grid__field"><span class="detail-grid__label">状态</span><span class="detail-grid__value"><StatusTag :value="currentCheck.status" :map="checkPlanStatusMap" /></span></div>
              <div class="detail-grid__field"><span class="detail-grid__label">截止日期</span><span class="detail-grid__value mono">{{ currentCheck.deadline || '-' }}</span></div>
              <div class="detail-grid__field"><span class="detail-grid__label">盘点人员</span><span class="detail-grid__value">{{ currentCheck.checkUserNames || '-' }}</span></div>
            </div>
            <div class="results-table-wrap" v-loading="checkResultsLoading">
              <div class="results-table__label">盘点明细</div>
              <el-table v-if="checkResults.length" :data="checkResults" stripe size="small">
                <el-table-column prop="assetCode" label="资产编码" min-width="130" />
                <el-table-column prop="assetName" label="资产名称" min-width="140" />
                <el-table-column label="状态" width="90"><template #default="{ row }"><StatusTag :value="row.checkStatus" :map="checkStatusMap" /></template></el-table-column>
                <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
                <el-table-column prop="createTime" label="时间" min-width="140" />
              </el-table>
              <div v-if="!checkResults.length && !checkResultsLoading" class="results-empty">暂无盘点结果记录</div>
            </div>
          </div>
        </aside>
      </div>
    </transition>

    <el-dialog v-model="checkCreateVisible" title="新增盘点计划" width="560px" class="if-dialog">
      <p class="dialog-note">创建后该计划将进入进行中状态，可开始录入盘点结果。</p>
      <el-form :model="checkForm" label-width="110px">
        <el-form-item label="计划名称"><el-input v-model="checkForm.planName" placeholder="如：2026年半年度盘点" /></el-form-item>
        <el-form-item label="计划类型"><el-input-number v-model="checkForm.planType" :min="1" :max="9" style="width:100%" /></el-form-item>
        <el-form-item label="截止日期"><el-date-picker v-model="checkForm.deadline" value-format="YYYY-MM-DD" type="date" style="width:100%" /></el-form-item>
        <el-form-item label="盘点人员ID"><el-input v-model="checkForm.checkUserIds" placeholder="多个ID以逗号分隔，如 1,2,3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkCreateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCheckCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkResultVisible" title="录入盘点结果" width="520px" class="if-dialog">
      <p class="dialog-note">录入指定资产的实际盘点情况。</p>
      <el-form :model="checkResultForm" label-width="110px">
        <el-form-item label="资产ID"><el-input-number v-model="checkResultForm.assetId" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="盘点状态"><el-select v-model="checkResultForm.checkStatus" style="width:100%"><el-option v-for="(item, key) in checkStatusMap" :key="key" :label="item.label" :value="Number(key)" /></el-select></el-form-item>
        <el-form-item label="备注"><el-input v-model="checkResultForm.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkResultVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCheckResult">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="depCalcVisible" title="手动计提折旧" width="460px" class="if-dialog">
      <p class="dialog-note">对指定期间执行折旧计提，已计提期间不会重复计算。</p>
      <el-form :model="depCalcForm" label-width="80px">
        <el-form-item label="期间"><el-input v-model="depCalcForm.period" placeholder="2026-06" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="depCalcVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="calculateDep">执行计提</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { checkPlanApi } from '../../../api/asset/checkPlan'
import { depreciationApi } from '../../../api/asset/depreciation'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { checkPlanStatusMap, checkStatusMap } from '../../../utils/statusMaps'

const route = useRoute()
const router = useRouter()
const permission = usePermissionStore()
const saving = ref(false)
const tabLoading = ref(false)
let searchTimer = null

const tabs = [
  { name: 'checkPlans', label: '盘点管理', perm: 'asset:check:list', meta: 'CHECK PLAN' },
  { name: 'depreciations', label: '折旧管理', perm: 'asset:depreciation:list', meta: 'DEPRECIATION' }
]
const visibleTabs = computed(() => tabs.filter(t => permission.hasPerm(t.perm)))
const activeTab = ref('checkPlans')
const activeMeta = computed(() => tabs.find(t => t.name === activeTab.value)?.meta || 'INVENTORY')
const activeSearchPlaceholder = computed(() => activeTab.value === 'checkPlans'
  ? '搜索计划名称/盘点人员…'
  : '搜索资产编码/名称/期间…')

function resolveTab(tab) {
  return visibleTabs.value.some(t => t.name === tab) ? tab : visibleTabs.value[0]?.name || 'checkPlans'
}

function switchTab(tab) {
  activeTab.value = resolveTab(tab)
  router.replace({ path: '/asset/inventory-finance', query: { tab: activeTab.value } })
  if (activeTab.value === 'checkPlans') { checkQuery.page = 1; checkQuery.status = undefined }
  loadActiveTab()
}

const checkStages = [
  { label: '全部', value: undefined },
  { label: '进行中', value: 1 },
  { label: '已完成', value: 2 }
]
const checkStatusOptions = computed(() => checkStages.map(item => ({
  ...item,
  value: item.value ?? null
})))
const checkStatus = computed({
  get() {
    return checkQuery.status ?? null
  },
  set(value) {
    checkQuery.status = value ?? undefined
  }
})

const checkQuery = reactive({ page: 1, pageSize: 10, keyword: '', planName: '', status: undefined })
const checkPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const checkCreateVisible = ref(false)
const checkResultVisible = ref(false)
const checkResultsVisible = ref(false)
const checkResultsLoading = ref(false)
const currentCheck = ref(null)
const checkResults = ref([])
const checkForm = reactive({ planName: '', planType: 1, deadline: '', checkUserIds: '' })
const checkResultForm = reactive({ assetId: undefined, checkStatus: 1, remark: '' })

async function loadCheckPlans() {
  tabLoading.value = true
  try {
    Object.assign(checkPage, normalizePage(await checkPlanApi.page(checkQuery)))
  } finally { tabLoading.value = false }
}

function resetCheckQuery() {
  Object.assign(checkQuery, { page: 1, pageSize: 10, keyword: '', planName: '', status: undefined })
  loadCheckPlans()
}

function openCheckCreate() {
  Object.assign(checkForm, { planName: '', planType: 1, deadline: '', checkUserIds: '' })
  checkCreateVisible.value = true
}

async function submitCheckCreate() {
  saving.value = true
  try {
    await checkPlanApi.create(checkForm)
    ElMessage.success('计划已创建')
    checkCreateVisible.value = false
    loadCheckPlans()
  } finally { saving.value = false }
}

function openCheckResultForm(row) {
  currentCheck.value = row
  Object.assign(checkResultForm, { assetId: undefined, checkStatus: 1, remark: '' })
  checkResultVisible.value = true
}

async function submitCheckResult() {
  saving.value = true
  try {
    await checkPlanApi.createResult(currentCheck.value.planId || currentCheck.value.id, checkResultForm)
    ElMessage.success('盘点结果已保存')
    checkResultVisible.value = false
  } finally { saving.value = false }
}

async function openCheckResults(row) {
  currentCheck.value = row
  checkResultsVisible.value = true
  checkResultsLoading.value = true
  checkResults.value = []
  try {
    const data = await checkPlanApi.results(row.planId || row.id)
    checkResults.value = Array.isArray(data) ? data : (data?.records || [])
  } finally { checkResultsLoading.value = false }
}

async function completeCheck(row) {
  saving.value = true
  try {
    await checkPlanApi.complete(row.planId || row.id)
    ElMessage.success('盘点已完成')
    if (checkResultsVisible.value && currentCheck.value?.planId === row.planId) checkResultsVisible.value = false
    loadCheckPlans()
  } finally { saving.value = false }
}

const depPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const depCalcVisible = ref(false)
const depQuery = reactive({ page: 1, pageSize: 10, keyword: '', assetId: undefined, period: '' })
const depCalcForm = reactive({ period: '' })

async function loadDepreciations() {
  tabLoading.value = true
  try {
    Object.assign(depPage, normalizePage(await depreciationApi.list(depQuery)))
  } finally { tabLoading.value = false }
}

function resetDepQuery() {
  Object.assign(depQuery, { page: 1, pageSize: 10, keyword: '', assetId: undefined, period: '' })
  loadDepreciations()
}

async function calculateDep() {
  saving.value = true
  try {
    await depreciationApi.calculate(depCalcForm)
    ElMessage.success('计提完成')
    depCalcVisible.value = false
    loadDepreciations()
  } finally { saving.value = false }
}

function loadActiveTab() {
  if (activeTab.value === 'checkPlans') return loadCheckPlans()
  return loadDepreciations()
}

function applyActiveQuery() {
  clearTimeout(searchTimer)
  if (activeTab.value === 'checkPlans') {
    checkQuery.page = 1
  } else {
    depQuery.page = 1
  }
  loadActiveTab()
}

function resetActiveQuery() {
  clearTimeout(searchTimer)
  if (activeTab.value === 'checkPlans') {
    Object.assign(checkQuery, { page: 1, pageSize: 10, keyword: '', planName: '', status: undefined })
  } else {
    Object.assign(depQuery, { page: 1, pageSize: 10, keyword: '', assetId: undefined, period: '' })
  }
  loadActiveTab()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    if (activeTab.value === 'checkPlans') {
      checkQuery.page = 1
    } else {
      depQuery.page = 1
    }
    loadActiveTab()
  }, 300)
}

watch(() => route.query.tab, (tab) => {
  const next = resolveTab(tab)
  if (activeTab.value !== next) {
    activeTab.value = next
    loadActiveTab()
  }
})

onMounted(() => {
  activeTab.value = resolveTab(route.query.tab)
  loadActiveTab()
})
</script>

<style scoped>
.mono-num { font-family: var(--font-mono); font-size: 12px; letter-spacing: 0.02em; }

.panel-overlay { position: fixed; inset: 0; z-index: 1000; background: rgba(0, 0, 0, 0.6); display: flex; justify-content: flex-end; }
.detail-sidebar { width: 600px; max-width: 90vw; height: 100%; background: var(--surface); border-left: 1px solid var(--line); display: flex; flex-direction: column; overflow: hidden; animation: panel-in 220ms cubic-bezier(0.25, 0, 0, 1); }
@keyframes panel-in { from { transform: translateX(100%); } to { transform: translateX(0); } }
.detail-sidebar__head { display: flex; align-items: center; justify-content: space-between; padding: 20px 24px; border-bottom: 1px solid var(--line); flex-shrink: 0; }
.detail-sidebar__title { color: var(--text); font-family: var(--font-display); font-size: 18px; font-weight: 800; letter-spacing: -0.03em; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.detail-sidebar__close { width: 32px; height: 32px; flex: 0 0 32px; display: grid; place-items: center; border: 1px solid var(--line); background: transparent; color: var(--muted); cursor: pointer; transition: color 150ms, border-color 150ms, background-color 150ms; }
.detail-sidebar__close:hover { color: var(--accent); border-color: var(--accent); background: rgba(255, 61, 0, 0.08); }
.detail-sidebar__body { flex: 1; overflow-y: auto; padding: 24px; display: flex; flex-direction: column; gap: 20px; }
.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0; border: 1px solid var(--line); flex-shrink: 0; }
.detail-grid__field { padding: 12px 16px; border-right: 1px solid var(--line); border-bottom: 1px solid var(--line); }
.detail-grid__field:nth-child(2n) { border-right: 0; }
.detail-grid__label { display: block; margin-bottom: 4px; color: var(--subtle); font-family: var(--font-mono); font-size: 10px; font-weight: 800; letter-spacing: 0.14em; text-transform: uppercase; }
.detail-grid__value { color: var(--text); font-size: 14px; line-height: 1.5; word-break: break-word; }
.detail-grid__value.mono { font-family: var(--font-mono); font-size: 12px; color: var(--muted); }
.results-table-wrap { flex: 1; display: flex; flex-direction: column; min-height: 0; }
.results-table__label { margin-bottom: 12px; color: var(--subtle); font-family: var(--font-mono); font-size: 10px; font-weight: 800; letter-spacing: 0.18em; text-transform: uppercase; }
.results-table-wrap :deep(.el-table) { min-width: 0; }
.results-table-wrap :deep(.el-table th.el-table__cell), .results-table-wrap :deep(.el-table td.el-table__cell) { font-size: 12px; padding: 10px 6px; }
.results-empty { flex: 1; display: grid; place-items: center; color: var(--muted); font-size: 13px; min-height: 120px; border: 1px solid var(--line); }

.if-dialog :deep(.el-dialog) { --el-dialog-bg-color: var(--surface); --el-dialog-border-color: var(--line); border: 1px solid var(--line); border-radius: 0; }
.if-dialog :deep(.el-dialog__header) { padding: 24px 32px 16px; border-bottom: 1px solid var(--line); }
.if-dialog :deep(.el-dialog__title) { color: var(--text); font-family: var(--font-display); font-size: 18px; font-weight: 800; letter-spacing: -0.03em; }
.if-dialog :deep(.el-dialog__body) { padding: 28px 32px; }
.if-dialog :deep(.el-dialog__footer) { padding: 16px 32px 24px; border-top: 1px solid var(--line); }
.dialog-note { margin: 0 0 20px; color: var(--muted); font-size: 13px; line-height: 1.6; }
.if-dialog :deep(.el-form-item__label) { color: var(--subtle); font-family: var(--font-mono); font-size: 10px; font-weight: 800; letter-spacing: 0.14em; text-transform: uppercase; }
.if-dialog :deep(.el-input__wrapper), .if-dialog :deep(.el-input-number__increase), .if-dialog :deep(.el-input-number__decrease) { border: 1px solid var(--line) !important; background: var(--bg); box-shadow: none !important; border-radius: 0; }
.if-dialog :deep(.el-input__wrapper:hover), .if-dialog :deep(.el-input-number:hover .el-input__wrapper) { border-color: var(--accent) !important; box-shadow: none !important; }
.if-dialog :deep(.el-input__wrapper.is-focus) { border-color: var(--accent) !important; box-shadow: none !important; }
.if-dialog :deep(.el-input__inner) { font-size: 13px; height: 36px; }
.if-dialog :deep(.el-textarea__inner) { border: 1px solid var(--line) !important; background: var(--bg); box-shadow: none !important; border-radius: 0; font-size: 13px; }
.if-dialog :deep(.el-textarea__inner:hover) { border-color: var(--accent) !important; box-shadow: none !important; }
.if-dialog :deep(.el-textarea__inner:focus) { border-color: var(--accent) !important; box-shadow: none !important; }
.if-dialog :deep(.el-select__wrapper) { border: 1px solid var(--line) !important; background: var(--bg); box-shadow: none !important; border-radius: 0; min-height: 36px; }
.if-dialog :deep(.el-select__wrapper:hover) { border-color: var(--accent) !important; box-shadow: none !important; }
.if-dialog :deep(.el-date-editor) { --el-date-editor-width: 100%; }
.if-dialog :deep(.el-date-editor .el-input__wrapper) { width: 100%; }

.panel-slide-enter-active .detail-sidebar, .panel-slide-leave-active .detail-sidebar { transition: transform 220ms cubic-bezier(0.25, 0, 0, 1); }
.panel-slide-enter-active .panel-overlay, .panel-slide-leave-active .panel-overlay { transition: background-color 220ms; }
.panel-slide-enter-from .panel-overlay, .panel-slide-leave-to .panel-overlay { background: rgba(0, 0, 0, 0); }
.panel-slide-enter-from .detail-sidebar { transform: translateX(100%); }
.panel-slide-leave-to .detail-sidebar { transform: translateX(100%); }
.panel-slide-leave-active { position: absolute; inset: 0; pointer-events: none; }

@media (max-width: 900px) {
  .detail-sidebar { width: 100vw; max-width: 100vw; }
}
</style>
