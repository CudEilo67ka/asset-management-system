<template>
  <section class="content-page business-page data-page">
    <!-- ====== Tab Bar ====== -->
    <div class="asset-tabs" role="tablist" aria-label="资产流转模块">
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
              v-model="activeKeyword"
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
                <el-option v-for="s in statusOptions" :key="'flow-status-' + s.value" :label="s.label" :value="s.value" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyActiveQuery">查询</el-button>
              <el-button @click="resetActiveQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="activeTab === 'transfers' && permission.hasPerm('asset:transfer:create')" type="primary" @click="openCreateTransfer">新增调拨</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 900px">
        <el-table v-if="activeTab === 'applies'" :data="applyPage.records" stripe height="100%" @row-dblclick="openSidePanel('apply', $event)">
          <el-table-column prop="applyNo" label="申领单号" min-width="150" />
          <el-table-column prop="categoryName" label="申领分类" min-width="130" />
          <el-table-column label="分配资产" min-width="160">
            <template #default="{ row }">{{ row.assetName || (row.status === 1 ? '待审批未分配' : '-') }}</template>
          </el-table-column>
          <el-table-column prop="applyCount" label="数量" width="72" />
          <el-table-column label="申请人" min-width="120">
            <template #default="{ row }">{{ row.applyUserName || row.userName || '-' }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="原因" min-width="240" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :value="row.status" :map="applyStatusMap" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="申请时间" min-width="170" />
          <el-table-column label="操作" width="200" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openSidePanel('apply', row)">详情</el-button>
                <el-button v-if="permission.hasPerm('asset:apply:approve') && row.status === 1" class="data-row-action data-row-action--primary" link type="primary" @click="openApproveApply(row, 2)">通过</el-button>
                <el-button v-if="permission.hasPerm('asset:apply:approve') && row.status === 1" class="data-row-action data-row-action--danger" link type="danger" @click="openApproveApply(row, 3)">驳回</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-table v-else-if="activeTab === 'returns'" :data="returnPage.records" stripe height="100%" @row-dblclick="openSidePanel('return', $event)">
          <el-table-column prop="returnNo" label="归还单号" min-width="150" />
          <el-table-column prop="assetName" label="资产" min-width="160" />
          <el-table-column prop="userName" label="归还人" min-width="120" />
          <el-table-column prop="reason" label="原因" min-width="240" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :value="row.status" :map="returnStatusMap" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="申请时间" min-width="170" />
          <el-table-column label="操作" width="230" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openSidePanel('return', row)">详情</el-button>
                <el-button v-if="permission.hasPerm('asset:return:confirm') && row.status === 1" class="data-row-action data-row-action--primary" link type="primary" @click="openActionReturn(row, 'confirm')">确认</el-button>
                <el-button v-if="permission.hasPerm('asset:return:confirm') && row.status === 1" class="data-row-action data-row-action--danger" link type="danger" @click="openActionReturn(row, 'reject')">驳回</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-table v-else :data="transferPage.records" stripe height="100%" @row-dblclick="openSidePanel('transfer', $event)">
          <el-table-column prop="transferNo" label="调拨单号" min-width="150" />
          <el-table-column prop="assetName" label="资产" min-width="160" />
          <el-table-column prop="fromDeptName" label="原部门" min-width="130" />
          <el-table-column prop="toDeptName" label="目标部门" min-width="130" />
          <el-table-column prop="fromUserName" label="原使用人" min-width="120" />
          <el-table-column prop="toUserName" label="目标使用人" min-width="120" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :value="row.status" :map="transferStatusMap" /></template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openSidePanel('transfer', row)">详情</el-button>
                <el-button v-if="permission.hasPerm('asset:transfer:approve') && row.status === 1" class="data-row-action data-row-action--primary" link type="primary" @click="openApproveTransfer(row)">审批</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        </div>
        <div class="data-pagination">
        <el-pagination v-if="activeTab === 'applies'" v-model:current-page="applyQuery.page" v-model:page-size="applyQuery.pageSize" :total="applyPage.total" layout="total, sizes, prev, pager, next" @current-change="loadApplies" @size-change="loadApplies" />
        <el-pagination v-else-if="activeTab === 'returns'" v-model:current-page="returnQuery.page" v-model:page-size="returnQuery.pageSize" :total="returnPage.total" layout="total, sizes, prev, pager, next" @current-change="loadReturns" @size-change="loadReturns" />
        <el-pagination v-else v-model:current-page="transferQuery.page" v-model:page-size="transferQuery.pageSize" :total="transferPage.total" layout="total, sizes, prev, pager, next" @current-change="loadTransfers" @size-change="loadTransfers" />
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
            <!-- Apply Detail -->
            <template v-if="sidePanelType === 'apply' && panelItem">
              <div class="detail-grid">
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申领单号</span>
                  <span class="detail-grid__value mono">{{ panelItem.applyNo }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申请人</span>
                  <span class="detail-grid__value">{{ panelItem.applyUserName || panelItem.userName || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申领分类</span>
                  <span class="detail-grid__value">{{ panelItem.categoryName || panelItem.categoryId }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">分配资产</span>
                  <span class="detail-grid__value">{{ panelItem.assetName || (panelItem.status === 1 ? '待审批未分配' : '-') }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">数量</span>
                  <span class="detail-grid__value">{{ panelItem.applyCount }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">状态</span>
                  <span class="detail-grid__value"><StatusTag :value="panelItem.status" :map="applyStatusMap" /></span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">审批意见</span>
                  <span class="detail-grid__value">{{ panelItem.approveComment || '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">原因</span>
                  <span class="detail-grid__value">{{ panelItem.reason || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申请时间</span>
                  <span class="detail-grid__value mono">{{ panelItem.createTime || '-' }}</span>
                </div>
              </div>
              <div class="detail-sidebar__actions" v-if="permission.hasPerm('asset:apply:approve') && panelItem.status === 1">
                <el-button type="primary" @click="openApproveApply(panelItem, 2)">通过</el-button>
                <el-button type="danger" @click="openApproveApply(panelItem, 3)">驳回</el-button>
              </div>
            </template>

            <!-- Return Detail -->
            <template v-else-if="sidePanelType === 'return' && panelItem">
              <div class="detail-grid">
                <div class="detail-grid__field">
                  <span class="detail-grid__label">归还单号</span>
                  <span class="detail-grid__value mono">{{ panelItem.returnNo }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">归还人</span>
                  <span class="detail-grid__value">{{ panelItem.userName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">资产</span>
                  <span class="detail-grid__value">{{ panelItem.assetName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">状态</span>
                  <span class="detail-grid__value"><StatusTag :value="panelItem.status" :map="returnStatusMap" /></span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">原因</span>
                  <span class="detail-grid__value">{{ panelItem.reason || '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">确认意见</span>
                  <span class="detail-grid__value">{{ panelItem.confirmComment || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">申请时间</span>
                  <span class="detail-grid__value mono">{{ panelItem.createTime || '-' }}</span>
                </div>
              </div>
              <div class="detail-sidebar__actions" v-if="permission.hasPerm('asset:return:confirm') && panelItem.status === 1">
                <el-button type="primary" @click="openActionReturn(panelItem, 'confirm')">确认归还</el-button>
                <el-button type="danger" @click="openActionReturn(panelItem, 'reject')">驳回</el-button>
              </div>
            </template>

            <!-- Transfer Detail -->
            <template v-else-if="sidePanelType === 'transfer' && panelItem">
              <div class="detail-grid">
                <div class="detail-grid__field">
                  <span class="detail-grid__label">调拨单号</span>
                  <span class="detail-grid__value mono">{{ panelItem.transferNo }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">资产</span>
                  <span class="detail-grid__value">{{ panelItem.assetName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">原部门</span>
                  <span class="detail-grid__value">{{ panelItem.fromDeptName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">目标部门</span>
                  <span class="detail-grid__value">{{ panelItem.toDeptName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">原使用人</span>
                  <span class="detail-grid__value">{{ panelItem.fromUserName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">目标使用人</span>
                  <span class="detail-grid__value">{{ panelItem.toUserName }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">状态</span>
                  <span class="detail-grid__value"><StatusTag :value="panelItem.status" :map="transferStatusMap" /></span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">审批意见</span>
                  <span class="detail-grid__value">{{ panelItem.approveComment || '-' }}</span>
                </div>
                <div class="detail-grid__field detail-grid__field--full">
                  <span class="detail-grid__label">原因</span>
                  <span class="detail-grid__value">{{ panelItem.reason || '-' }}</span>
                </div>
                <div class="detail-grid__field">
                  <span class="detail-grid__label">创建时间</span>
                  <span class="detail-grid__value mono">{{ panelItem.createTime || '-' }}</span>
                </div>
              </div>
              <div class="detail-sidebar__actions" v-if="permission.hasPerm('asset:transfer:approve') && panelItem.status === 1">
                <el-button type="primary" @click="openApproveTransfer(panelItem)">审批</el-button>
              </div>
            </template>
          </div>
        </aside>
      </div>
    </transition>

    <!-- ====== Apply Approve Dialog ====== -->
    <el-dialog v-model="applyApproveVisible" :title="applyApproveForm.status === 2 ? '通过申领' : '驳回申领'" :width="applyApproveForm.status === 2 ? '920px' : '520px'" class="flow-dialog">
      <el-form :model="applyApproveForm" label-width="100px">
        <div v-if="applyApproveForm.status === 2" class="asset-picker-field">
          <AssetPicker
            v-model="applyApproveForm.assetId"
            :category-id="currentApply?.categoryId"
            :status="1"
            @select="applySelectedAsset = $event"
          />
        </div>
        <el-form-item label="审批意见">
          <el-input v-model="applyApproveForm.approveComment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyApproveVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitApplyApprove">提交</el-button>
      </template>
    </el-dialog>

    <!-- ====== Return Action Dialog ====== -->
    <el-dialog v-model="returnDialogVisible" :title="returnDialogTitle" width="520px" class="flow-dialog">
      <el-form :model="returnForm" label-width="100px">
        <el-form-item label="处理意见">
          <el-input v-model="returnForm.confirmComment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReturnAction">{{ returnMode === 'confirm' ? '确认归还' : '驳回' }}</el-button>
      </template>
    </el-dialog>

    <!-- ====== Transfer Approve Dialog ====== -->
    <el-dialog v-model="transferApproveVisible" title="审批调拨" width="520px" class="flow-dialog">
      <el-form :model="transferApproveForm" label-width="100px">
        <el-form-item label="审批结果">
          <el-radio-group v-model="transferApproveForm.status">
            <el-radio :value="2">通过</el-radio>
            <el-radio :value="3">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="transferApproveForm.approveComment" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferApproveVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTransferApprove">确认</el-button>
      </template>
    </el-dialog>

    <!-- ====== Transfer Create Dialog ====== -->
    <el-dialog v-model="transferCreateVisible" title="新增调拨" width="920px" class="flow-dialog">
      <el-form :model="transferForm" label-width="100px">
        <div class="asset-picker-field">
          <AssetPicker
            v-model="transferForm.assetId"
            @select="transferSelectedAsset = $event"
          />
        </div>
        <el-form-item label="目标部门">
          <el-select v-model="transferForm.toDeptId" filterable clearable placeholder="搜索并选择目标部门" style="width:100%">
            <el-option
              v-for="item in deptOptions"
              :key="item.deptId"
              :label="item.deptName"
              :value="item.deptId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="目标使用人">
          <el-select v-model="transferForm.toUserId" filterable clearable placeholder="搜索并选择目标使用人" style="width:100%">
            <el-option
              v-for="item in userOptions"
              :key="item.userId"
              :label="item.realName"
              :value="item.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="调拨原因">
          <el-input v-model="transferForm.reason" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferCreateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitTransferCreate">提交</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import AssetPicker from '../../../components/AssetPicker.vue'
import { applyApi } from '../../../api/asset/apply'
import { returnApi } from '../../../api/asset/return'
import { transferApi } from '../../../api/asset/transfer'
import { deptApi } from '../../../api/admin/dept'
import { userApi } from '../../../api/admin/user'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { applyStatusMap, returnStatusMap, transferStatusMap } from '../../../utils/statusMaps'
import { toAssignableUserOptions } from '../../../utils/userOptions'

const route = useRoute()
const router = useRouter()
const permission = usePermissionStore()
const saving = ref(false)
const deptOptions = ref([])
const userOptions = ref([])
let searchTimer = null

/* ---- Tabs ---- */
const tabs = [
  { name: 'applies', label: '申领审批', perm: 'asset:apply:list', meta: 'APPLY APPROVAL' },
  { name: 'returns', label: '归还确认', perm: 'asset:return:list', meta: 'RETURN CONFIRM' },
  { name: 'transfers', label: '资产调拨', perm: 'asset:transfer:list', meta: 'TRANSFER' }
]
const visibleTabs = computed(() => tabs.filter(t => permission.hasPerm(t.perm)))
const activeTab = ref('applies')
const activeMeta = computed(() => tabs.find(t => t.name === activeTab.value)?.meta || 'FLOW')

const stageMap = {
  applies: [
    { label: '全部', value: undefined },
    { label: '待审批', value: 1 },
    { label: '已分配', value: 2 },
    { label: '已驳回', value: 3 },
    { label: '已撤销', value: 4 }
  ],
  returns: [
    { label: '全部', value: undefined },
    { label: '待确认', value: 1 },
    { label: '已确认', value: 2 },
    { label: '已驳回', value: 3 },
    { label: '已撤销', value: 4 }
  ],
  transfers: [
    { label: '全部', value: undefined },
    { label: '待审批', value: 1 },
    { label: '已通过', value: 2 },
    { label: '已驳回', value: 3 },
    { label: '已执行', value: 4 }
  ]
}
const currentStages = computed(() => stageMap[activeTab.value] || stageMap.applies)
const statusOptions = computed(() => currentStages.value.map(item => ({
  ...item,
  value: item.value ?? null
})))

/* ---- Helpers ---- */
const tabLoading = ref(false)
const applyKeyword = ref('')
const returnKeyword = ref('')
const transferKeyword = ref('')
const activeSearchPlaceholder = computed(() => {
  if (activeTab.value === 'applies') return '搜索申领单号/分类/申请人/资产...'
  if (activeTab.value === 'returns') return '搜索归还单号/资产名称...'
  return '搜索调拨单号/资产/部门/使用人...'
})

const activeStatus = computed({
  get() {
    return activeQuery()?.status ?? null
  },
  set(value) {
    const q = activeQuery()
    if (q) q.status = value ?? undefined
  }
})

const activeKeyword = computed({
  get() {
    if (activeTab.value === 'applies') return applyKeyword.value
    if (activeTab.value === 'returns') return returnKeyword.value
    return transferKeyword.value
  },
  set(value) {
    if (activeTab.value === 'applies') applyKeyword.value = value
    else if (activeTab.value === 'returns') returnKeyword.value = value
    else transferKeyword.value = value
  }
})

function activeQuery() {
  if (activeTab.value === 'applies') return applyQuery
  if (activeTab.value === 'returns') return returnQuery
  if (activeTab.value === 'transfers') return transferQuery
  return null
}

function loadActiveTab() {
  if (activeTab.value === 'applies') return loadApplies()
  if (activeTab.value === 'returns') return loadReturns()
  return loadTransfers()
}

function switchTab(tab) {
  activeTab.value = tab
  router.replace({ path: '/asset/flows', query: { tab: activeTab.value } })
  const q = activeQuery()
  if (q) { q.page = 1; q.status = undefined }
  loadActiveTab()
}

/* ================================================================
 *  Applies
 * ================================================================ */
const applyQuery = reactive({ page: 1, pageSize: 10, applyNo: '', status: undefined })
const applyPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const applyApproveVisible = ref(false)
const currentApply = ref(null)
const applyApproveForm = reactive({ status: 2, approveComment: '', assetId: undefined })
const applySelectedAsset = ref(null)

async function loadApplies() {
  tabLoading.value = true
  try {
    const keyword = applyKeyword.value.trim()
    const params = { ...applyQuery, keyword, applyNo: '' }
    Object.assign(applyPage, normalizePage(await applyApi.page(params)))
  } finally { tabLoading.value = false }
}

function resetApplyQuery() {
  applyKeyword.value = ''
  Object.assign(applyQuery, { page: 1, pageSize: 10, applyNo: '', status: undefined })
  loadApplies()
}

function openApproveApply(row, status) {
  currentApply.value = row
  Object.assign(applyApproveForm, {
    status,
    approveComment: status === 2 ? '同意分配' : '不符合申领条件',
    assetId: undefined
  })
  applySelectedAsset.value = null
  applyApproveVisible.value = true
}

async function submitApplyApprove() {
  if (applyApproveForm.status === 2 && !applyApproveForm.assetId) {
    ElMessage.warning('请选择要分配的具体资产')
    return
  }
  saving.value = true
  try {
    const data = { status: applyApproveForm.status, approveComment: applyApproveForm.approveComment }
    if (applyApproveForm.status === 2) data.assetId = applyApproveForm.assetId
    await applyApi.approve(currentApply.value.applyId || currentApply.value.id, data)
    ElMessage.success('审批完成')
    applyApproveVisible.value = false
    closeSidePanel()
    loadApplies()
  } finally { saving.value = false }
}

/* ================================================================
 *  Returns
 * ================================================================ */
const returnQuery = reactive({ page: 1, pageSize: 10, returnNo: '', assetName: '', status: undefined })
const returnPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const returnDialogVisible = ref(false)
const returnMode = ref('detail')
const currentReturn = ref(null)
const returnForm = reactive({ confirmComment: '' })
const returnDialogTitle = computed(() =>
  returnMode.value === 'confirm' ? '确认归还'
    : returnMode.value === 'reject' ? '驳回归还' : '归还详情'
)

async function loadReturns() {
  tabLoading.value = true
  try {
    const keyword = returnKeyword.value.trim()
    const params = { ...returnQuery, keyword, returnNo: '', assetName: '' }
    Object.assign(returnPage, normalizePage(await returnApi.page(params)))
  } finally { tabLoading.value = false }
}

function resetReturnQuery() {
  returnKeyword.value = ''
  Object.assign(returnQuery, { page: 1, pageSize: 10, returnNo: '', assetName: '', status: undefined })
  loadReturns()
}

function openActionReturn(row, mode) {
  currentReturn.value = row
  returnMode.value = mode
  returnForm.confirmComment = mode === 'reject' ? '设备仍需继续使用' : '设备已验收，状态正常'
  returnDialogVisible.value = true
}

async function submitReturnAction() {
  saving.value = true
  try {
    const id = currentReturn.value.returnId || currentReturn.value.id
    returnMode.value === 'confirm'
      ? await returnApi.confirm(id, returnForm)
      : await returnApi.reject(id, returnForm)
    ElMessage.success('处理完成')
    returnDialogVisible.value = false
    closeSidePanel()
    loadReturns()
  } finally { saving.value = false }
}

/* ================================================================
 *  Transfers
 * ================================================================ */
const transferQuery = reactive({ page: 1, pageSize: 10, transferNo: '', status: undefined })
const transferPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const transferCreateVisible = ref(false)
const transferApproveVisible = ref(false)
const currentTransfer = ref(null)
const transferForm = reactive({ assetId: undefined, toDeptId: undefined, toUserId: undefined, reason: '' })
const transferSelectedAsset = ref(null)
const transferApproveForm = reactive({ status: 2, approveComment: '' })

async function loadTransfers() {
  tabLoading.value = true
  try {
    const keyword = transferKeyword.value.trim()
    const params = { ...transferQuery, keyword, transferNo: '' }
    Object.assign(transferPage, normalizePage(await transferApi.page(params)))
  } finally { tabLoading.value = false }
}

function resetTransferQuery() {
  transferKeyword.value = ''
  Object.assign(transferQuery, { page: 1, pageSize: 10, transferNo: '', status: undefined })
  loadTransfers()
}

function openCreateTransfer() {
  Object.assign(transferForm, { assetId: undefined, toDeptId: undefined, toUserId: undefined, reason: '' })
  transferSelectedAsset.value = null
  transferCreateVisible.value = true
  loadReferenceOptions()
}

async function submitTransferCreate() {
  if (!transferForm.assetId) {
    ElMessage.warning('请选择要调拨的具体资产')
    return
  }
  if (!transferForm.toDeptId) {
    ElMessage.warning('请选择目标部门')
    return
  }
  saving.value = true
  try {
    await transferApi.create(transferForm)
    ElMessage.success('调拨已提交')
    transferCreateVisible.value = false
    loadTransfers()
  } finally { saving.value = false }
}

function openApproveTransfer(row) {
  currentTransfer.value = row
  Object.assign(transferApproveForm, { status: 2, approveComment: '' })
  transferApproveVisible.value = true
}

async function submitTransferApprove() {
  saving.value = true
  try {
    await transferApi.approve(currentTransfer.value.transferId || currentTransfer.value.id, transferApproveForm)
    ElMessage.success('审批完成')
    transferApproveVisible.value = false
    closeSidePanel()
    loadTransfers()
  } finally { saving.value = false }
}

/* ================================================================
 *  Side Panel (replaces detail dialogs)
 * ================================================================ */
const sidePanelVisible = ref(false)
const sidePanelType = ref('apply')
const panelItem = ref(null)
const panelTitle = computed(() => {
  const labels = { apply: '申领详情', return: '归还详情', transfer: '调拨详情' }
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

async function loadReferenceOptions() {
  if (!deptOptions.value.length) {
    try {
      const deptTree = await deptApi.tree() || []
      deptOptions.value = flattenDept(deptTree)
    } catch (_) { /* non-critical */ }
  }

  if (!userOptions.value.length) {
    try {
      const userRes = await userApi.page({ page: 1, pageSize: 999 })
      const users = userRes?.records || userRes || []
      userOptions.value = toAssignableUserOptions(users)
    } catch (_) { /* non-critical */ }
  }
}

function flattenDept(nodes, result = []) {
  for (const node of nodes) {
    result.push({ deptId: node.deptId || node.id, deptName: node.deptName })
    if (node.children?.length) flattenDept(node.children, result)
  }
  return result
}

/* ---- URL tab sync ---- */
watch(() => route.query.tab, (tab) => {
  const next = visibleTabs.value.some(t => t.name === tab) ? tab : visibleTabs.value[0]?.name || 'applies'
  if (activeTab.value !== next) {
    activeTab.value = next
    loadActiveTab()
  }
})

function applyActiveQuery() {
  clearTimeout(searchTimer)
  const q = activeQuery()
  if (q) q.page = 1
  loadActiveTab()
}

function resetActiveQuery() {
  clearTimeout(searchTimer)
  if (activeTab.value === 'applies') resetApplyQuery()
  else if (activeTab.value === 'returns') resetReturnQuery()
  else resetTransferQuery()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    const q = activeQuery()
    if (q) q.page = 1
    loadActiveTab()
  }, 300)
}

onMounted(() => {
  activeTab.value = visibleTabs.value.some(t => t.name === route.query.tab)
    ? route.query.tab
    : visibleTabs.value[0]?.name || 'applies'
  loadReferenceOptions()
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

/* ---- Detail Grid (side panel & dialog) ---- */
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
.detail-grid__field--full {
  grid-column: 1 / -1;
  border-right: 0;
}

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
 *  Dialog styling — matches categories.vue standard
 * ================================================================ */
.flow-dialog :deep(.el-dialog) {
  --el-dialog-bg-color: var(--surface);
  --el-dialog-border-color: var(--line);
  border: 1px solid var(--line);
  border-radius: 0;
}

.flow-dialog :deep(.el-dialog__header) {
  padding: 24px 32px 16px;
  border-bottom: 1px solid var(--line);
}

.flow-dialog :deep(.el-dialog__title) {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.flow-dialog :deep(.el-dialog__body) {
  padding: 28px 32px;
  max-height: calc(100vh - 190px);
  overflow: auto;
}

.flow-dialog :deep(.el-dialog__footer) {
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

/* Dialog form field overrides */
.flow-dialog :deep(.el-form-item__label) {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.flow-dialog :deep(.el-radio-group) {
  display: flex;
  gap: 16px;
}

.flow-dialog :deep(.el-radio) {
  --el-radio-input-width: 16px;
  --el-radio-input-height: 16px;
  color: var(--muted);
  font-weight: 700;
  font-size: 13px;
}

.flow-dialog :deep(.el-radio__input .el-radio__inner) {
  border-color: var(--line-strong);
  background: transparent;
  width: 16px;
  height: 16px;
}

.flow-dialog :deep(.el-radio__input.is-checked .el-radio__inner) {
  border-color: var(--accent);
  background: var(--accent);
}

.flow-dialog :deep(.el-radio__input.is-checked .el-radio__inner::after) {
  background: #fff;
  width: 6px;
  height: 6px;
}

.flow-dialog :deep(.el-radio__input:hover .el-radio__inner) {
  border-color: var(--accent);
}

.flow-dialog :deep(.el-radio.is-checked .el-radio__label) {
  color: var(--text);
}

/* ---- Input & Select overrides for dialogs ---- */
.flow-dialog :deep(.el-input__wrapper),
.flow-dialog :deep(.el-input-number__increase),
.flow-dialog :deep(.el-input-number__decrease) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
}

.flow-dialog :deep(.el-input__wrapper:hover),
.flow-dialog :deep(.el-input-number:hover .el-input__wrapper) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.flow-dialog :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.flow-dialog :deep(.el-select__wrapper) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
}

.flow-dialog :deep(.el-select__wrapper:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.flow-dialog :deep(.el-select__wrapper.is-focused) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.flow-dialog :deep(.el-input__inner) {
  font-size: 13px;
  height: 36px;
}

.flow-dialog :deep(.el-textarea__inner) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
  font-size: 13px;
}

.flow-dialog :deep(.el-textarea__inner:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.flow-dialog :deep(.el-textarea__inner:focus) {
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
.panel-slide-leave-to .panel-overlay {
  background: rgba(0, 0, 0, 0);
}

.panel-slide-enter-from .detail-sidebar {
  transform: translateX(100%);
}

.panel-slide-leave-to .detail-sidebar {
  transform: translateX(100%);
}

.panel-slide-leave-active {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

/* ================================================================
 *  Responsive
 * ================================================================ */
@media (max-width: 900px) {
  .detail-sidebar {
    width: 100vw;
    max-width: 100vw;
  }
}
</style>
