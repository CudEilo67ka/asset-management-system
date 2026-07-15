<template>
  <section class="content-page business-page data-page">
    <!-- ====== Tab Bar ====== -->
    <div class="asset-tabs" role="tablist" aria-label="资产维护模块">
      <button
        v-for="item in visibleTabs"
        :key="item.name"
        class="asset-tabs__item"
        :class="{ 'is-active': activeTab === item.name }"
        type="button"
        role="tab"
        :aria-selected="activeTab === item.name"
        @click="switchTab(item.name)"
      >{{ item.label }}</button>
      <span class="asset-tabs__meta">{{ activeMeta }}</span>
    </div>

    <div class="data-card">
      <div class="data-card__body" v-loading="tabLoading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-if="activeTab === 'repairs'"
              v-model="repairQuery.keyword"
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
              v-model="scrapQuery.keyword"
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
            <div class="data-filter">
              <span class="data-filter__label">状态</span>
              <el-select v-model="activeStatus" clearable placeholder="全部状态" class="data-filter__control" @change="applyActiveQuery">
                <el-option v-for="s in statusOptions" :key="'maintenance-status-' + s.value" :label="s.label" :value="s.value" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyActiveQuery">查询</el-button>
              <el-button @click="resetActiveQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="activeTab === 'scraps' && permission.hasPerm('asset:scrap:create')" type="primary" @click="openScrapCreate">新增报废</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 900px">
        <el-table v-if="activeTab === 'repairs'" :data="repairPage.records" stripe height="100%" @row-dblclick="openSidePanel('repair', $event)">
          <el-table-column prop="repairNo" label="工单号" min-width="150" />
          <el-table-column prop="assetName" label="资产" min-width="160" />
          <el-table-column prop="reportUserName" label="报修人" min-width="110" />
          <el-table-column prop="faultDesc" label="故障描述" min-width="240" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :value="row.status" :map="repairStatusMap" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="提交时间" min-width="170" />
          <el-table-column label="操作" width="230" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openSidePanel('repair', row)">详情</el-button>
                <ConfirmButton v-if="permission.hasPerm('asset:repair:update') && row.status === 1" class="data-row-action data-row-action--primary" type="primary" title="受理维修" message="确认受理该维修工单？" @confirm="acceptRepair(row)">受理</ConfirmButton>
                <el-button v-if="permission.hasPerm('asset:repair:update') && row.status === 2" class="data-row-action data-row-action--primary" link type="primary" @click="openRepairComplete(row)">完成</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-table v-else :data="scrapPage.records" stripe height="100%" @row-dblclick="openSidePanel('scrap', $event)">
          <el-table-column prop="scrapNo" label="报废单号" min-width="150" />
          <el-table-column prop="assetName" label="资产" min-width="160" />
          <el-table-column prop="reason" label="原因" min-width="240" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :value="row.status" :map="scrapStatusMap" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="申请时间" min-width="170" />
          <el-table-column label="操作" width="270" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openSidePanel('scrap', row)">详情</el-button>
                <el-button v-if="permission.hasPerm('asset:scrap:approve') && row.status === 1" class="data-row-action data-row-action--primary" link type="primary" @click="openScrapApprove(row, 2)">通过</el-button>
                <el-button v-if="permission.hasPerm('asset:scrap:approve') && row.status === 1" class="data-row-action data-row-action--danger" link type="danger" @click="openScrapApprove(row, 3)">驳回</el-button>
                <el-button v-if="permission.hasPerm('asset:scrap:dispose') && row.status === 2" class="data-row-action data-row-action--primary" link type="primary" @click="openScrapDispose(row)">处置</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        </div>
        <div class="data-pagination">
        <el-pagination v-if="activeTab === 'repairs'" v-model:current-page="repairQuery.page" v-model:page-size="repairQuery.pageSize" :total="repairPage.total" layout="total, sizes, prev, pager, next" @current-change="loadRepairs" @size-change="loadRepairs" />
        <el-pagination v-else v-model:current-page="scrapQuery.page" v-model:page-size="scrapQuery.pageSize" :total="scrapPage.total" layout="total, sizes, prev, pager, next" @current-change="loadScraps" @size-change="loadScraps" />
        </div>
      </div>
    </div>

    <!-- ====== Detail Side Panel ====== -->
    <transition name="panel-slide">
      <div v-if="sidePanelVisible" class="panel-overlay" @click.self="closeSidePanel">
        <aside class="detail-sidebar">
          <div class="detail-sidebar__head">
            <span class="detail-sidebar__title">{{ panelTitle }}</span>
            <button class="detail-sidebar__close" @click="closeSidePanel">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
          <div class="detail-sidebar__body">
            <!-- Repair Detail -->
            <template v-if="sidePanelType === 'repair' && panelItem">
              <div class="detail-grid">
                <div class="detail-grid__field">
                  <span class="detail-grid__label">工单号</span>
                  <span class="detail-grid__value mono">{{ panelItem.repairNo }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">资产</span>
                  <span class="detail-grid__value">{{ panelItem.assetName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">报修人</span>
                  <span class="detail-grid__value">{{ panelItem.reportUserName || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">状态</span>
                  <span class="detail-grid__value"><StatusTag :value="panelItem.status" :map="repairStatusMap" /></span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">维修人/单位</span>
                  <span class="detail-grid__value">{{ panelItem.repairUser || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">维修费用</span>
                  <span class="detail-grid__value mono">{{ panelItem.repairCost != null ? '¥' + panelItem.repairCost.toFixed(2) : '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">故障描述</span>
                  <span class="detail-grid__value">{{ panelItem.faultDesc || '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">维修说明</span>
                  <span class="detail-grid__value">{{ panelItem.repairDesc || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">提交时间</span>
                  <span class="detail-grid__value mono">{{ panelItem.createTime || '-' }}</span>
                </div>
              </div>
              <div class="detail-sidebar__actions" v-if="permission.hasPerm('asset:repair:update')">
                <ConfirmButton
                  v-if="panelItem.status === 1"
                  type="primary" title="受理维修" message="确认受理该维修工单？"
                  @confirm="acceptRepair(panelItem)"
                >受理</ConfirmButton>
                <el-button
                  v-if="panelItem.status === 2"
                  type="primary" @click="openRepairComplete(panelItem)"
                >完成维修</el-button>
              </div>
            </template>

            <!-- Scrap Detail -->
            <template v-else-if="sidePanelType === 'scrap' && panelItem">
              <div class="detail-grid">
                <div class="detail-grid__field">
                  <span class="detail-grid__label">报废单号</span>
                  <span class="detail-grid__value mono">{{ panelItem.scrapNo }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">资产</span>
                  <span class="detail-grid__value">{{ panelItem.assetName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">状态</span>
                  <span class="detail-grid__value"><StatusTag :value="panelItem.status" :map="scrapStatusMap" /></span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">处置方式</span>
                  <span class="detail-grid__value">{{ disposalLabel(panelItem.disposalMethod) }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">报废原因</span>
                  <span class="detail-grid__value">{{ panelItem.reason || '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">处置说明</span>
                  <span class="detail-grid__value">{{ panelItem.disposalDesc || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申请时间</span>
                  <span class="detail-grid__value mono">{{ panelItem.createTime || '-' }}</span>
                </div>
              </div>
              <div class="detail-sidebar__actions" v-if="permission.hasPerm('asset:scrap:approve') || permission.hasPerm('asset:scrap:dispose')">
                <template v-if="panelItem.status === 1">
                  <el-button type="primary" @click="openScrapApprove(panelItem, 2)">通过</el-button>
                  <el-button type="danger" @click="openScrapApprove(panelItem, 3)">驳回</el-button>
                </template>
                <el-button v-if="panelItem.status === 2 && permission.hasPerm('asset:scrap:dispose')" type="primary" @click="openScrapDispose(panelItem)">登记处置</el-button>
              </div>
            </template>
          </div>
        </aside>
      </div>
    </transition>

    <!-- ====== Repair Complete Dialog ====== -->
    <el-dialog v-model="repairCompleteVisible" title="完成维修" width="560px" class="mt-dialog">
      <el-form :model="repairCompleteForm" label-width="100px">
        <el-form-item label="维修单位">
          <el-input v-model="repairCompleteForm.repairUser" placeholder="维修方名称" />
        </el-form-item>
        <el-form-item label="维修费用">
          <el-input-number v-model="repairCompleteForm.repairCost" :min="0" :precision="2" style="width:100%" />
        </el-form-item>
        <el-form-item label="维修说明">
          <el-input v-model="repairCompleteForm.repairDesc" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="repairCompleteVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRepairComplete">提交完成</el-button>
      </template>
    </el-dialog>

    <!-- ====== Scrap Create Dialog ====== -->
    <el-dialog v-model="scrapCreateVisible" title="新增报废" width="920px" class="mt-dialog">
      <el-form :model="scrapCreateForm" label-width="100px">
        <div class="asset-picker-field">
          <AssetPicker
            v-model="scrapCreateForm.assetId"
            @select="scrapSelectedAsset = $event"
          />
        </div>
        <el-form-item label="报废原因">
          <el-input v-model="scrapCreateForm.reason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scrapCreateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitScrapCreate">提交</el-button>
      </template>
    </el-dialog>

    <!-- ====== Scrap Approve Dialog ====== -->
    <el-dialog v-model="scrapApproveVisible" title="审批报废" width="520px" class="mt-dialog">
      <p class="dialog-note"> </p>
      <el-form :model="scrapApproveForm" label-width="100px">
        <el-form-item label="审批意见">
          <el-input v-model="scrapApproveForm.approveComment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scrapApproveVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitScrapApprove">提交</el-button>
      </template>
    </el-dialog>

    <!-- ====== Scrap Dispose Dialog ====== -->
    <el-dialog v-model="scrapDisposeVisible" title="登记处置" width="520px" class="mt-dialog">
      <p class="dialog-note"> </p>
      <el-form :model="scrapDisposeForm" label-width="100px">
        <el-form-item label="处置方式">
          <el-select v-model="scrapDisposeForm.disposalMethod" style="width:100%">
            <el-option label="变卖" :value="1" />
            <el-option label="回收" :value="2" />
            <el-option label="销毁" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="处置说明">
          <el-input v-model="scrapDisposeForm.disposalDesc" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scrapDisposeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitScrapDispose">登记</el-button>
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
import AssetPicker from '../../../components/AssetPicker.vue'
import { repairApi } from '../../../api/asset/repair'
import { scrapApi } from '../../../api/asset/scrap'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { repairStatusMap, scrapStatusMap } from '../../../utils/statusMaps'

const route = useRoute()
const router = useRouter()
const permission = usePermissionStore()
const saving = ref(false)
const tabLoading = ref(false)
let searchTimer = null

/* ================================================================
 *  Tabs
 * ================================================================ */
const tabs = [
  { name: 'repairs', label: '维修管理', perm: 'asset:repair:list', meta: 'REPAIR MGMT' },
  { name: 'scraps', label: '资产报废', perm: 'asset:scrap:list', meta: 'SCRAP MGMT' }
]
const visibleTabs = computed(() => tabs.filter(t => permission.hasPerm(t.perm)))
const activeTab = ref('repairs')
const activeMeta = computed(() => tabs.find(t => t.name === activeTab.value)?.meta || 'MAINTENANCE')
const activeSearchPlaceholder = computed(() => activeTab.value === 'repairs'
  ? '搜索工单号/资产编码/名称/维修单位…'
  : '搜索报废单号/资产编码/名称/处置说明…')

function resolveTab(tab) {
  return visibleTabs.value.some(t => t.name === tab) ? tab : visibleTabs.value[0]?.name || 'repairs'
}

function switchTab(tab) {
  activeTab.value = resolveTab(tab)
  router.replace({ path: '/asset/maintenance', query: { tab: activeTab.value } })
  const q = getQuery()
  if (q) { q.page = 1; q.status = undefined }
  loadActiveTab()
}

/* ================================================================
 *  Stage Bar (status filter)
 * ================================================================ */
const stageMap = {
  repairs: [
    { label: '全部', value: undefined },
    { label: '待受理', value: 1 },
    { label: '维修中', value: 2 },
    { label: '已完成', value: 3 },
    { label: '已关闭', value: 4 }
  ],
  scraps: [
    { label: '全部', value: undefined },
    { label: '待审批', value: 1 },
    { label: '已通过', value: 2 },
    { label: '已处置', value: 4 },
    { label: '已驳回', value: 3 }
  ]
}
const currentStages = computed(() => stageMap[activeTab.value] || stageMap.repairs)
const statusOptions = computed(() => currentStages.value.map(item => ({
  ...item,
  value: item.value ?? null
})))
const activeStatus = computed({
  get() {
    return getQuery()?.status ?? null
  },
  set(value) {
    const q = getQuery()
    if (q) q.status = value ?? undefined
  }
})

function getQuery() {
  if (activeTab.value === 'repairs') return repairQuery
  if (activeTab.value === 'scraps') return scrapQuery
  return null
}

function loadActiveTab() {
  if (activeTab.value === 'repairs') return loadRepairs()
  return loadScraps()
}

/* ================================================================
 *  Repairs
 * ================================================================ */
const repairQuery = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const repairPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const repairCompleteVisible = ref(false)
const currentRepair = ref(null)
const repairCompleteForm = reactive({ repairUser: '', repairDesc: '', repairCost: 0 })

async function loadRepairs() {
  tabLoading.value = true
  try {
    Object.assign(repairPage, normalizePage(await repairApi.page(repairQuery)))
  } finally { tabLoading.value = false }
}

async function acceptRepair(row) {
  saving.value = true
  try {
    await repairApi.accept(row.repairId || row.id)
    ElMessage.success('已受理')
    closeSidePanel()
    loadRepairs()
  } finally { saving.value = false }
}

function openRepairComplete(row) {
  currentRepair.value = row
  Object.assign(repairCompleteForm, { repairUser: '', repairDesc: '', repairCost: 0 })
  repairCompleteVisible.value = true
}

async function submitRepairComplete() {
  saving.value = true
  try {
    await repairApi.complete(currentRepair.value.repairId || currentRepair.value.id, repairCompleteForm)
    ElMessage.success('维修已完成')
    repairCompleteVisible.value = false
    closeSidePanel()
    loadRepairs()
  } finally { saving.value = false }
}

/* ================================================================
 *  Scraps
 * ================================================================ */
const scrapQuery = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const scrapPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const scrapCreateVisible = ref(false)
const scrapApproveVisible = ref(false)
const scrapDisposeVisible = ref(false)
const currentScrap = ref(null)
const scrapCreateForm = reactive({ assetId: undefined, reason: '' })
const scrapSelectedAsset = ref(null)
const scrapApproveForm = reactive({ status: 2, approveComment: '' })
const scrapDisposeForm = reactive({ disposalMethod: 1, disposalDesc: '' })

async function loadScraps() {
  tabLoading.value = true
  try {
    Object.assign(scrapPage, normalizePage(await scrapApi.page(scrapQuery)))
  } finally { tabLoading.value = false }
}

function resetScrapQuery() {
  Object.assign(scrapQuery, { page: 1, pageSize: 10, keyword: '', status: undefined })
  loadScraps()
}

function openScrapCreate() {
  Object.assign(scrapCreateForm, { assetId: undefined, reason: '' })
  scrapSelectedAsset.value = null
  scrapCreateVisible.value = true
}

async function submitScrapCreate() {
  if (!scrapCreateForm.assetId) {
    ElMessage.warning('请选择要报废的具体资产')
    return
  }
  saving.value = true
  try {
    await scrapApi.create(scrapCreateForm)
    ElMessage.success('报废申请已提交')
    scrapCreateVisible.value = false
    loadScraps()
  } finally { saving.value = false }
}

function openScrapApprove(row, status) {
  currentScrap.value = row
  Object.assign(scrapApproveForm, { status, approveComment: status === 2 ? '同意报废' : '暂不符合报废条件' })
  scrapApproveVisible.value = true
}

async function submitScrapApprove() {
  saving.value = true
  try {
    await scrapApi.approve(currentScrap.value.scrapId || currentScrap.value.id, scrapApproveForm)
    ElMessage.success('审批完成')
    scrapApproveVisible.value = false
    closeSidePanel()
    loadScraps()
  } finally { saving.value = false }
}

function openScrapDispose(row) {
  currentScrap.value = row
  Object.assign(scrapDisposeForm, { disposalMethod: 1, disposalDesc: '' })
  scrapDisposeVisible.value = true
}

async function submitScrapDispose() {
  saving.value = true
  try {
    await scrapApi.dispose(currentScrap.value.scrapId || currentScrap.value.id, scrapDisposeForm)
    ElMessage.success('处置已登记')
    scrapDisposeVisible.value = false
    closeSidePanel()
    loadScraps()
  } finally { saving.value = false }
}

function disposalLabel(method) {
  const map = { 1: '变卖', 2: '回收', 3: '销毁' }
  return method ? (map[method] || method) : '-'
}

/* ================================================================
 *  Side Panel
 * ================================================================ */
const sidePanelVisible = ref(false)
const sidePanelType = ref('repair')
const panelItem = ref(null)
const panelTitle = computed(() => {
  const labels = { repair: '维修详情', scrap: '报废详情' }
  return labels[sidePanelType.value] || '详情'
})

function openSidePanel(type, item) {
  sidePanelType.value = type
  panelItem.value = item
  sidePanelVisible.value = true
}

function closeSidePanel() {
  sidePanelVisible.value = false
  panelItem.value = null
}

function applyActiveQuery() {
  clearTimeout(searchTimer)
  const q = getQuery()
  if (q) q.page = 1
  loadActiveTab()
}

function resetActiveQuery() {
  clearTimeout(searchTimer)
  if (activeTab.value === 'repairs') {
    Object.assign(repairQuery, { page: 1, pageSize: 10, keyword: '', status: undefined })
  } else {
    Object.assign(scrapQuery, { page: 1, pageSize: 10, keyword: '', status: undefined })
  }
  loadActiveTab()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    const q = getQuery()
    if (q) q.page = 1
    loadActiveTab()
  }, 300)
}

/* ---- URL tab sync ---- */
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
/* ================================================================
 *  Detail Side Panel
 * ================================================================ */
.panel-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: flex-end;
}

.detail-sidebar {
  width: 520px;
  max-width: 90vw;
  height: 100%;
  background: var(--surface);
  border-left: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  animation: panel-in 220ms cubic-bezier(0.25, 0, 0, 1);
}

@keyframes panel-in {
  from { transform: translateX(100%); }
  to { transform: translateX(0); }
}

.detail-sidebar__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px;
  border-bottom: 1px solid var(--line);
  flex-shrink: 0;
}

.detail-sidebar__title {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.detail-sidebar__close {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: 1px solid var(--line);
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  transition: color 150ms, border-color 150ms, background-color 150ms;
}

.detail-sidebar__close:hover {
  color: var(--accent);
  border-color: var(--accent);
  background: rgba(255, 61, 0, 0.08);
}

.detail-sidebar__body {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.detail-sidebar__actions {
  display: flex;
  gap: 10px;
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px solid var(--line);
}

/* ---- Detail Grid ---- */
.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0;
  border: 1px solid var(--line);
}

.detail-grid__field {
  padding: 14px 18px;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.detail-grid__field:nth-child(2n) { border-right: 0; }
.detail-grid__field--full { grid-column: 1 / -1; border-right: 0; }

.detail-grid__label {
  display: block;
  margin-bottom: 6px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.detail-grid__value {
  color: var(--text);
  font-size: 14px;
  line-height: 1.5;
  word-break: break-word;
}

.detail-grid__value.mono {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--muted);
}

/* ================================================================
 *  Dialog — categories.vue standard
 * ================================================================ */
.mt-dialog :deep(.el-dialog) {
  --el-dialog-bg-color: var(--surface);
  --el-dialog-border-color: var(--line);
  border: 1px solid var(--line);
  border-radius: 0;
}

.mt-dialog :deep(.el-dialog__header) {
  padding: 24px 32px 16px;
  border-bottom: 1px solid var(--line);
}

.mt-dialog :deep(.el-dialog__title) {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.mt-dialog :deep(.el-dialog__body) {
  padding: 28px 32px;
  max-height: calc(100vh - 190px);
  overflow: auto;
}

.mt-dialog :deep(.el-dialog__footer) {
  padding: 16px 32px 24px;
  border-top: 1px solid var(--line);
}

.dialog-note {
  margin: 0 0 20px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.6;
}

.asset-picker-field {
  display: block;
  width: 100%;
  margin: 0 0 18px;
}

.asset-picker-field + :deep(.el-form-item) {
  margin-top: 0;
}

.mt-dialog :deep(.el-form-item__label) {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.mt-dialog :deep(.el-input__wrapper),
.mt-dialog :deep(.el-input-number__increase),
.mt-dialog :deep(.el-input-number__decrease) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
}

.mt-dialog :deep(.el-input__wrapper:hover),
.mt-dialog :deep(.el-input-number:hover .el-input__wrapper) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.mt-dialog :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.mt-dialog :deep(.el-input__inner) {
  font-size: 13px;
  height: 36px;
}

.mt-dialog :deep(.el-textarea__inner) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
  font-size: 13px;
}

.mt-dialog :deep(.el-textarea__inner:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.mt-dialog :deep(.el-textarea__inner:focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.mt-dialog :deep(.el-select__wrapper) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
  min-height: 36px;
}

.mt-dialog :deep(.el-select__wrapper:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

/* ================================================================
 *  Transition: panel-slide
 * ================================================================ */
.panel-slide-enter-active .detail-sidebar,
.panel-slide-leave-active .detail-sidebar {
  transition: transform 220ms cubic-bezier(0.25, 0, 0, 1);
}

.panel-slide-enter-active .panel-overlay,
.panel-slide-leave-active .panel-overlay {
  transition: background-color 220ms;
}

.panel-slide-enter-from .panel-overlay,
.panel-slide-leave-to .panel-overlay { background: rgba(0, 0, 0, 0); }
.panel-slide-enter-from .detail-sidebar { transform: translateX(100%); }
.panel-slide-leave-to .detail-sidebar { transform: translateX(100%); }
.panel-slide-leave-active { position: absolute; inset: 0; pointer-events: none; }

/* ================================================================
 *  Responsive
 * ================================================================ */
@media (max-width: 900px) {
  .detail-sidebar { width: 100vw; max-width: 100vw; }
}
</style>
