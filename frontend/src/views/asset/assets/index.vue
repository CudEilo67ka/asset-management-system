<template>
  <section class="content-page business-page data-page">

    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
      <div class="data-toolbar">
        <div class="data-toolbar__start">
          <el-input
            v-model="quickSearch"
            placeholder="搜索资产编码/名称/品牌/型号…"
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
            <el-select v-model="query.status" clearable placeholder="全部状态" class="data-filter__control">
              <el-option v-for="(item, key) in assetStatusMap" :key="key" :label="item.label" :value="Number(key)" />
            </el-select>
          </div>
          <div class="data-command-group">
            <el-button type="primary" @click="applyQuery">查询</el-button>
            <el-button @click="resetQuery">重置</el-button>
          </div>
        </div>
        <div class="data-toolbar__end">
          <el-button v-if="permission.hasPerm('asset:asset:create')" type="primary" @click="openForm()">新增资产</el-button>
          <ImportExport :can-import="permission.hasPerm('asset:asset:import')" :can-export="permission.hasPerm('asset:asset:export')" @import="notReady" @export="notReady" />
        </div>
      </div>

      <div class="data-table-scroll" style="--data-table-min-width: 920px">
        <el-table :data="page.records" stripe height="100%" @row-dblclick="openDetail">
          <el-table-column prop="assetCode" label="资产编码" min-width="140" sortable />
          <el-table-column prop="assetName" label="资产名称" min-width="160" />
          <el-table-column prop="categoryName" label="分类" min-width="100" />
          <el-table-column prop="brand" label="品牌" min-width="80">
            <template #default="{ row }"><span class="mono-text">{{ row.brand || '-' }}</span></template>
          </el-table-column>
          <el-table-column prop="model" label="型号" min-width="100">
            <template #default="{ row }"><span class="mono-text">{{ row.model || '-' }}</span></template>
          </el-table-column>
          <el-table-column prop="deptName" label="使用部门" min-width="110" />
          <el-table-column prop="userName" label="使用人" min-width="80" />
          <el-table-column prop="location" label="位置" min-width="100" />
          <el-table-column label="状态" width="96">
            <template #default="{ row }"><StatusTag :value="row.status" :map="assetStatusMap" /></template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right" class-name="data-action-column">
            <template #default="{ row }">
              <div class="data-row-actions">
                <el-button class="data-row-action" link type="primary" @click="openDetail(row)">详情</el-button>
                <el-button v-if="permission.hasPerm('asset:asset:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
                <el-button v-if="permission.hasPerm('asset:asset:assign') && row.status === 1" class="data-row-action data-row-action--primary" link type="primary" @click="openAssign(row)">分配</el-button>
                <ConfirmButton v-if="permission.hasPerm('asset:asset:reclaim') && row.status === 2" class="data-row-action data-row-action--primary" type="primary" title="回收资产" message="确认回收该资产并恢复在库？" @confirm="reclaim(row)">回收</ConfirmButton>
                <ConfirmButton v-if="permission.hasPerm('asset:asset:delete') && row.status === 1" class="data-row-action data-row-action--danger" title="删除资产" message="仅在库资产可删除，确认删除？" @confirm="remove(row)">删除</ConfirmButton>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="data-pagination">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" :total="page.total" layout="total, sizes, prev, pager, next, jumper" @current-change="loadList" @size-change="loadList" />
      </div>
    </div><!-- /.data-card__body -->
    </div><!-- /.data-card -->

    <!-- ====== Create / Edit Dialog ====== -->
    <el-dialog v-model="formVisible" :title="form.assetId ? '编辑资产' : '新增资产'" width="780px" class="asset-dialog">
      <div class="dialog-body">
        <el-form :model="form" label-width="0">
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">资产编码</label>
              <el-input v-model="form.assetCode" placeholder="可留空自动生成" />
            </div>
            <div class="form-field">
              <label class="field-label">资产名称 <span class="required">*</span></label>
              <el-input v-model="form.assetName" placeholder="输入资产名称" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">分类</label>
              <el-select v-model="form.categoryId" placeholder="选择资产分类" style="width: 100%">
                <el-option
                  v-for="item in categoryOptions"
                  :key="item.categoryId"
                  :label="item.categoryName"
                  :value="item.categoryId"
                />
              </el-select>
            </div>
            <div class="form-field">
              <label class="field-label">资产状态</label>
              <div class="status-selector">
                <button
                  v-for="(s, k) in assetStatusMap"
                  :key="k"
                  type="button"
                  class="status-opt"
                  :class="{ 'is-active': form.status === Number(k) }"
                  @click="form.status = Number(k)"
                >{{ s.label }}</button>
              </div>
            </div>
          </div>
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">品牌</label>
              <el-input v-model="form.brand" placeholder="如：联想" />
            </div>
            <div class="form-field">
              <label class="field-label">型号</label>
              <el-input v-model="form.model" placeholder="如：ThinkCentre M930" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">数量</label>
              <el-input-number v-model="form.quantity" :min="1" style="width: 100%" />
            </div>
            <div class="form-field">
              <label class="field-label">单价（元）</label>
              <el-input-number v-model="form.unitPrice" :min="0" :precision="2" style="width: 100%" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">采购日期</label>
              <el-date-picker v-model="form.purchaseDate" value-format="YYYY-MM-DD" type="date" placeholder="选择日期" style="width: 100%" />
            </div>
            <div class="form-field">
              <label class="field-label">存放位置</label>
              <el-input v-model="form.location" placeholder="如：3F-办公区" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">使用部门</label>
              <el-select v-model="form.deptId" placeholder="选择部门" clearable style="width: 100%">
                <el-option
                  v-for="item in deptOptions"
                  :key="item.deptId"
                  :label="item.deptName"
                  :value="item.deptId"
                />
              </el-select>
            </div>
            <div class="form-field">
              <label class="field-label">使用人</label>
              <el-select v-model="form.userId" placeholder="选择使用人" clearable filterable style="width: 100%">
                <el-option
                  v-for="item in userOptions"
                  :key="item.userId"
                  :label="item.realName"
                  :value="item.userId"
                />
              </el-select>
            </div>
          </div>
          <div class="form-row form-row--full">
            <div class="form-field">
              <label class="field-label">备注</label>
              <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="可选备注信息" />
            </div>
          </div>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- ====== Assign Dialog ====== -->
    <el-dialog v-model="assignVisible" title="分配资产" width="520px" class="asset-dialog">
      <div class="dialog-body">
        <el-form :model="assignForm" label-width="0">
          <div class="form-row">
            <div class="form-field">
              <label class="field-label">使用部门</label>
              <el-select v-model="assignForm.deptId" placeholder="选择部门" style="width: 100%">
                <el-option
                  v-for="item in deptOptions"
                  :key="item.deptId"
                  :label="item.deptName"
                  :value="item.deptId"
                />
              </el-select>
            </div>
            <div class="form-field">
              <label class="field-label">使用人</label>
              <el-select v-model="assignForm.userId" placeholder="选择使用人" filterable style="width: 100%">
                <el-option
                  v-for="item in userOptions"
                  :key="item.userId"
                  :label="item.realName"
                  :value="item.userId"
                />
              </el-select>
            </div>
          </div>
          <div class="form-row form-row--full">
            <div class="form-field">
              <label class="field-label">使用位置</label>
              <el-input v-model="assignForm.location" placeholder="存放/使用位置" />
            </div>
          </div>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAssign">确认分配</el-button>
      </template>
    </el-dialog>

    <!-- ====== Detail Dialog ====== -->
    <el-dialog v-model="detailVisible" title="资产详情" width="720px" class="asset-dialog">
      <div class="detail-grid">
        <div v-for="item in detailItems" :key="item.label" class="detail-cell">
          <span class="detail-cell__label">{{ item.label }}</span>
          <span class="detail-cell__value">{{ item.value || '-' }}</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import ImportExport from '../../../components/ImportExport.vue'
import { assetApi } from '../../../api/asset/asset'
import { categoryApi } from '../../../api/asset/category'
import { deptApi } from '../../../api/admin/dept'
import { userApi } from '../../../api/admin/user'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { assetStatusMap } from '../../../utils/statusMaps'
import { toAssignableUserOptions } from '../../../utils/userOptions'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const assignVisible = ref(false)
const detailVisible = ref(false)
const current = ref(null)
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const query = reactive({ page: 1, pageSize: 10, assetCode: '', assetName: '', status: undefined })
const form = reactive({ assetId: null, assetCode: '', assetName: '', categoryId: undefined, brand: '', model: '', quantity: 1, unit: '台', unitPrice: 0, purchaseDate: '', deptId: undefined, userId: undefined, location: '', remark: '', status: 1 })
const assignForm = reactive({ userId: undefined, deptId: undefined, location: '' })

const quickSearch = ref('')
let searchTimer = null

/* ---- Options for selects ---- */
const categoryOptions = ref([])
const deptOptions = ref([])
const userOptions = ref([])

const canLoadAssetReferenceOptions = computed(() => [
  'admin:user:list',
  'admin:dept:list',
  'asset:asset:list',
  'asset:asset:create',
  'asset:asset:update',
  'asset:asset:assign'
].some((perm) => permission.hasPerm(perm)))

async function loadOptions() {
  try {
    const catTree = (await categoryApi.tree()) || []
    // Flatten tree to flat options
    function flatten(nodes, out = []) {
      for (const n of nodes) {
        out.push({ categoryId: n.categoryId, categoryName: n.categoryName })
        if (n.children && n.children.length) flatten(n.children, out)
      }
      return out
    }
    categoryOptions.value = flatten(catTree)
  } catch (_) { /* non-critical */ }

  if (!canLoadAssetReferenceOptions.value) return

  try {
    const deptTree = (await deptApi.tree()) || []
    function flattenDept(nodes, out = []) {
      for (const n of nodes) {
        out.push({ deptId: n.deptId, deptName: n.deptName })
        if (n.children && n.children.length) flattenDept(n.children, out)
      }
      return out
    }
    deptOptions.value = flattenDept(deptTree)
  } catch (_) { /* non-critical */ }

  try {
    const userRes = await userApi.page({ page: 1, pageSize: 999 })
    const users = userRes?.records || userRes || []
    userOptions.value = toAssignableUserOptions(users)
  } catch (_) { /* non-critical */ }
}

async function loadList() {
  loading.value = true
  try {
    const params = { ...query }
    if (quickSearch.value.trim()) {
      params.keyword = quickSearch.value.trim()
    }
    Object.assign(page, normalizePage(await assetApi.page(params)))
  } finally { loading.value = false }
}

function resetQuery() {
  clearTimeout(searchTimer)
  Object.assign(query, { page: 1, pageSize: 10, assetCode: '', assetName: '', status: undefined })
  quickSearch.value = ''
  loadList()
}

function applyQuery() {
  clearTimeout(searchTimer)
  query.page = 1
  loadList()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    query.page = 1
    loadList()
  }, 300)
}

function openForm(row) {
  Object.assign(form, {
    assetId: null, assetCode: '', assetName: '', categoryId: undefined,
    brand: '', model: '', quantity: 1, unit: '台', unitPrice: 0,
    purchaseDate: '', deptId: undefined, userId: undefined,
    location: '', remark: '', status: 1
  }, row || {})
  formVisible.value = true
}

async function submitForm() {
  saving.value = true
  try {
    if (form.assetId) {
      await assetApi.update(form.assetId, form)
    } else {
      await assetApi.create(form)
    }
    ElMessage.success('保存成功')
    formVisible.value = false
    loadList()
  } finally { saving.value = false }
}

function openAssign(row) {
  current.value = row
  Object.assign(assignForm, { userId: row.userId, deptId: row.deptId, location: row.location || '' })
  assignVisible.value = true
}

async function submitAssign() {
  saving.value = true
  try {
    await assetApi.assign(current.value.assetId || current.value.id, assignForm)
    ElMessage.success('分配成功')
    assignVisible.value = false
    loadList()
  } finally { saving.value = false }
}

async function reclaim(row) {
  await assetApi.reclaim(row.assetId || row.id)
  ElMessage.success('回收成功')
  loadList()
}

async function remove(row) {
  await assetApi.remove(row.assetId || row.id)
  ElMessage.success('删除成功')
  loadList()
}

function openDetail(row) {
  current.value = row
  detailVisible.value = true
}

function notReady() {
  ElMessage.warning('导入导出接口当前 V1.0 返回 501，前端暂不启用真实操作')
}

const detailItems = computed(() => {
  if (!current.value) return []
  const fields = {
    '资产编码': current.value.assetCode,
    '资产名称': current.value.assetName,
    '分类': current.value.categoryName,
    '品牌': current.value.brand,
    '型号': current.value.model,
    '数量': current.value.quantity,
    '单价': current.value.unitPrice ? `¥${current.value.unitPrice}` : '-',
    '采购日期': current.value.purchaseDate,
    '部门': current.value.deptName,
    '使用人': current.value.userName,
    '位置': current.value.location,
    '原值': current.value.originalValue ? `¥${current.value.originalValue}` : '-',
    '累计折旧': current.value.accumulatedDepreciation ? `¥${current.value.accumulatedDepreciation}` : '-',
    '备注': current.value.remark
  }
  return Object.entries(fields).map(([label, value]) => ({ label, value }))
})

onMounted(() => {
  loadList()
  loadOptions()
})
</script>

<style scoped>
/* Keep page scrolling inside the ledger card instead of moving shell-content. */
.content-page.business-page {
  height: 100%;
  min-height: 0;
  overflow: hidden;
  grid-template-rows: minmax(0, 1fr);
  padding-bottom: 28px;
}

/* ===== Unified Card ===== */
.ledger-card {
  --toolbar-control-height: 44px;
  display: flex;
  flex-direction: column;
  height: 100%;
  max-width: 100%;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  border: 1px solid var(--line);
  background: var(--bg);
}

/* ---- Table area ---- */
.ledger-card__body {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.ledger-card__body :deep(.el-table) {
  width: 100%;
  min-width: 0;
}

.ledger-table-scroll {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 260px;
  overflow: hidden;
}

.ledger-table-scroll :deep(.el-table) {
  height: 100%;
}

.ledger-table-scroll :deep(.el-table__inner-wrapper) {
  min-width: 920px;
}

.ledger-table-scroll :deep(.el-scrollbar__wrap) {
  overscroll-behavior: contain;
}

/* Fix fixed-right column: solid background so other rows don't bleed through */
.ledger-card__body :deep(.el-table__fixed-right),
.ledger-card__body :deep(.el-table__fixed) {
  background-color: var(--bg) !important;
}

.ledger-card__body :deep(.el-table__fixed-right .el-table__fixed-header-wrapper),
.ledger-card__body :deep(.el-table__fixed .el-table__fixed-header-wrapper) {
  background-color: var(--surface-2) !important;
}

.ledger-card__body :deep(.el-table__fixed-right .el-table__fixed-body-wrapper),
.ledger-card__body :deep(.el-table__fixed .el-table__fixed-body-wrapper) {
  background-color: var(--bg) !important;
}

.ledger-card__body :deep(.el-table__fixed-right .el-table__fixed-body-wrapper .el-table__row),
.ledger-card__body :deep(.el-table__fixed .el-table__fixed-body-wrapper .el-table__row) {
  background-color: var(--bg) !important;
}

.ledger-card__body :deep(.el-table__fixed-right .el-table__fixed-body-wrapper .el-table__row--striped),
.ledger-card__body :deep(.el-table__fixed .el-table__fixed-body-wrapper .el-table__row--striped) {
  background-color: rgba(255, 255, 255, .012) !important;
}

.ledger-card__body :deep(.el-table__fixed-right th.el-table__cell),
.ledger-card__body :deep(.el-table__fixed-right td.el-table__cell),
.ledger-card__body :deep(.el-table__fixed-right .cell),
.ledger-card__body :deep(.ledger-action-column),
.ledger-card__body :deep(.ledger-action-column .cell) {
  background-color: var(--bg) !important;
}

.ledger-card__body :deep(.el-table__fixed-right th.el-table__cell) {
  background-color: var(--surface-2) !important;
}

.ledger-card__body :deep(.el-table__row--striped td.ledger-action-column),
.ledger-card__body :deep(.el-table__row--striped td.ledger-action-column .cell) {
  background-color: rgba(255, 255, 255, .012) !important;
}

.ledger-card__body :deep(.el-table__row:hover > td.ledger-action-column),
.ledger-card__body :deep(.el-table__row:hover > td.ledger-action-column .cell) {
  background-color: #141414 !important;
}

.ledger-card__body :deep(.el-table__fixed-right) {
  box-shadow: -10px 0 18px rgba(0, 0, 0, .6);
  right: 0 !important;
}

.ledger-card__body :deep(.el-button + .el-button) {
  margin-left: 0;
}

.ledger-card__body :deep(.cell .el-button) {
  white-space: nowrap;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  min-width: 0;
  max-width: 218px;
}

.row-actions :deep(.row-action.el-button),
.row-actions :deep(.row-action.el-button + .el-button) {
  min-width: 42px;
  min-height: 28px;
  margin: 0;
  padding: 0 9px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.018);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.02em;
  line-height: 26px;
  transition: border-color 150ms, color 150ms, background-color 150ms;
}

.row-actions :deep(.row-action.el-button:hover),
.row-actions :deep(.row-action.el-button:focus) {
  border-color: var(--line-strong);
  background: rgba(255, 255, 255, 0.04);
  color: var(--accent);
  transform: none;
}

.row-actions :deep(.row-action--primary.el-button) {
  border-color: rgba(255, 73, 32, 0.42);
  color: var(--text);
}

.row-actions :deep(.row-action--primary.el-button:hover),
.row-actions :deep(.row-action--primary.el-button:focus) {
  border-color: var(--accent);
  background: rgba(255, 73, 32, 0.12);
  color: #fff;
}

.row-actions :deep(.row-action--danger.el-button) {
  border-color: rgba(244, 63, 94, 0.36);
  color: #fda4af;
}

.row-actions :deep(.row-action--danger.el-button:hover),
.row-actions :deep(.row-action--danger.el-button:focus) {
  border-color: #f43f5e;
  background: rgba(244, 63, 94, 0.12);
  color: #ffe4e6;
}

/* ---- Table Pagination ---- */
.ledger-card__body .ledger-pagination {
  display: flex;
  flex: 0 0 auto;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 10px;
  min-width: 0;
  padding: 14px 18px;
  border-top: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.012);
}

.ledger-card__body .ledger-pagination :deep(.el-pagination) {
  max-width: 100%;
  flex-wrap: wrap;
  justify-content: flex-end;
  row-gap: 8px;
}

/* ===== Table Actions ===== */
.table-actions {
  display: grid;
  flex: 0 0 auto;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: start;
  gap: 14px 24px;
  padding: 18px 22px;
  border-bottom: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.012);
}

.table-actions__start {
  display: flex;
  align-items: flex-start;
  align-content: flex-start;
  flex-wrap: wrap;
  gap: 12px 16px;
  min-height: var(--toolbar-control-height);
  min-width: 280px;
}

.table-actions__end {
  display: flex;
  align-items: flex-start;
  align-content: flex-start;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 10px 12px;
  min-height: var(--toolbar-control-height);
}

.table-actions__end :deep(.el-button) {
  height: var(--toolbar-control-height);
  min-height: var(--toolbar-control-height);
  padding: 0 20px;
}

.toolbar-status-filter {
  display: flex;
  align-items: center;
  flex: 0 0 auto;
  gap: 10px;
  height: var(--toolbar-control-height);
}

.toolbar-status-label {
  display: inline-flex;
  align-items: center;
  height: var(--toolbar-control-height);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  line-height: 1;
  white-space: nowrap;
}

.toolbar-command-group {
  display: flex;
  align-items: flex-start;
  flex: 0 0 auto;
  gap: 10px;
  height: var(--toolbar-control-height);
}

.toolbar-command-group :deep(.el-button) {
  height: var(--toolbar-control-height);
  min-width: 74px;
  min-height: var(--toolbar-control-height);
  margin-left: 0;
  padding: 0 18px;
}

.status-filter {
  width: 154px;
}

.status-filter :deep(.el-select__wrapper) {
  height: var(--toolbar-control-height);
  min-height: var(--toolbar-control-height);
  border: 1px solid var(--line) !important;
  border-radius: 0;
  background: var(--bg);
  box-shadow: none !important;
}

.status-filter :deep(.el-select__wrapper:hover) {
  border-color: var(--line-strong) !important;
  box-shadow: none !important;
}

.status-filter :deep(.el-select__wrapper.is-focused) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

/* ---- Quick Search ---- */
.quick-search {
  width: 398px;
  max-width: 100%;
  flex: 0 1 398px;
}

.quick-search :deep(.el-input) {
  --el-input-height: var(--toolbar-control-height);
}

.quick-search :deep(.el-input__wrapper) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
  padding: 0 10px;
}

.quick-search :deep(.el-input__wrapper:hover) {
  border-color: var(--line-strong) !important;
  box-shadow: none !important;
}

.quick-search :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.quick-search :deep(.el-input__inner) {
  font-size: 13px;
  height: var(--toolbar-control-height);
  color: var(--text);
}

.quick-search :deep(.el-input__prefix) {
  margin-right: 6px;
  color: var(--muted);
}

/* ===== Dialog: Common ===== */
.asset-dialog :deep(.el-dialog) {
  --el-dialog-bg-color: var(--surface);
  --el-dialog-border-color: var(--line);
  border: 1px solid var(--line);
  border-radius: 0;
}

.asset-dialog :deep(.el-dialog__header) {
  padding: 20px 28px 14px;
  border-bottom: 1px solid var(--line);
}

.asset-dialog :deep(.el-dialog__title) {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.asset-dialog :deep(.el-dialog__body) {
  padding: 0;
}

.asset-dialog :deep(.el-dialog__footer) {
  padding: 14px 28px 22px;
  border-top: 1px solid var(--line);
}

.dialog-body {
  padding: 24px 28px;
}

/* ===== Form Layout ===== */
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px 28px;
  margin-bottom: 20px;
}

.form-row--full {
  grid-template-columns: 1fr;
}

.form-row:last-child {
  margin-bottom: 0;
}

.form-field {
  min-width: 0;
}

.field-label {
  display: block;
  margin-bottom: 7px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.required {
  color: var(--danger);
}

/* ---- Custom Status Selector ---- */
.status-selector {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.status-opt {
  padding: 0 12px;
  min-height: 32px;
  border: 1px solid var(--line);
  background: transparent;
  color: var(--muted);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  cursor: pointer;
  transition: border-color 150ms, color 150ms, background-color 150ms;
}

.status-opt:hover {
  border-color: var(--line-strong);
  color: var(--text);
}

.status-opt.is-active {
  border-color: var(--accent);
  color: #fff;
  background: var(--accent);
}

/* ===== Detail Grid ===== */
.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0;
  margin: 24px 28px;
  border: 1px solid var(--line);
}

.detail-cell {
  padding: 14px 18px;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.detail-cell:nth-child(2n) {
  border-right: 0;
}

.detail-cell__label {
  display: block;
  margin-bottom: 6px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.detail-cell__value {
  color: var(--text);
  font-size: 14px;
  word-break: break-all;
}

/* ===== Responsive ===== */
@media (max-width: 900px) {
  .form-row {
    grid-template-columns: 1fr;
  }

  .table-actions {
    grid-template-columns: 1fr;
    align-items: stretch;
  }

  .table-actions__start {
    max-width: none;
    min-width: 0;
  }

  .quick-search {
    width: 100%;
    max-width: none;
  }

  .toolbar-status-filter {
    flex: 1 1 220px;
  }

  .status-filter {
    flex: 1;
    min-width: 160px;
  }

  .table-actions__end {
    width: 100%;
    justify-content: flex-start;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }

  .detail-cell:nth-child(2n) {
    border-right: 1px solid var(--line);
  }
}
</style>
