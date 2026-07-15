<template>
  <section class="content-page business-page">
    <div class="admin-split">
      <!-- ====== Left Panel: Category Tree ====== -->
      <aside class="tree-panel">
        <div class="tree-panel__head">
          <span class="tree-panel__label">CATEGORY TREE</span>
          <el-button v-if="permission.hasPerm('asset:category:create')" size="small" type="primary" @click="openCreate()" class="tree-panel__add">
            <span class="btn-icon">+</span>新增
          </el-button>
        </div>

        <!-- Search -->
        <div class="tree-panel__search">
          <el-input
            v-model="searchText"
            placeholder="搜索分类名称…"
            clearable
            class="category-search"
          >
            <template #prefix>
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="11" cy="11" r="8" />
                <path d="M21 21l-4.35-4.35" />
              </svg>
            </template>
          </el-input>
        </div>

        <div class="tree-panel__body" v-loading="loading">
          <template v-if="flatRows.length">
            <button
              v-for="item in flatRows"
              :key="item.categoryId"
              class="tree-item"
              :class="{
                'is-selected': selectedLeaf?.categoryId === item.categoryId && !item._hasChildren,
                'is-disabled': item.status === 0,
                'is-parent': item._hasChildren
              }"
              :style="{ paddingLeft: (16 + item.depth * 20) + 'px' }"
              @click="onTreeItemClick(item)"
            >
              <span class="tree-item__toggle" v-if="item._hasChildren" @click.stop="toggleExpand(item)">
                <span class="tree-item__arrow" :class="{ 'is-open': expandedIds.has(item.categoryId) }">▶</span>
              </span>
              <span class="tree-item__toggle tree-item__toggle--spacer" v-else />

              <span class="tree-item__icon">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <template v-if="item._hasChildren && expandedIds.has(item.categoryId)">
                    <path d="M5 19a2 2 0 01-2-2V7a2 2 0 012-2h4.586a1 1 0 01.707.293l1.414 1.414a1 1 0 00.707.293H19a2 2 0 012 2v8a2 2 0 01-2 2H5z" />
                  </template>
                  <template v-else-if="item._hasChildren">
                    <path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l1.414 1.414a1 1 0 00.707.293H20a2 2 0 012 2v12z" />
                  </template>
                  <template v-else>
                    <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z" />
                    <polyline points="14 2 14 8 20 8" />
                  </template>
                </svg>
              </span>

              <span class="tree-item__body">
                <span class="tree-item__name">{{ item.categoryName }}</span>
                <span class="tree-item__code">{{ item.categoryCode }}</span>
              </span>

              <span class="tree-item__meta">
                <span v-if="item._hasChildren" class="tree-item__badge">{{ item._childCount }}</span>
                <span class="tree-item__dot" :class="item.status === 1 ? 'is-on' : 'is-off'" />
                <span
                  class="tree-item__action"
                  title="分类管理"
                  @click.stop="openManage(item)"
                >
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <circle cx="12" cy="5" r="1.5" />
                    <circle cx="12" cy="12" r="1.5" />
                    <circle cx="12" cy="19" r="1.5" />
                  </svg>
                </span>
              </span>
            </button>
          </template>
          <div v-else class="tree-panel__empty">
            <p>{{ searchText ? '没有匹配的分类' : '暂无分类数据' }}</p>
            <el-button v-if="!searchText && permission.hasPerm('asset:category:create')" type="primary" size="small" @click="openCreate()">创建首个分类</el-button>
          </div>
        </div>
      </aside>

      <!-- ====== Right Panel: Asset Table or Placeholder ====== -->
      <main class="detail-panel">
        <!-- No Selection -->
        <template v-if="!selectedLeaf && !managedItem">
          <div class="detail-placeholder">
            <div class="detail-placeholder__icon">
              <svg width="72" height="72" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="0.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l1.414 1.414a1 1 0 00.707.293H20a2 2 0 012 2v12z" />
              </svg>
            </div>
            <h2 class="detail-placeholder__title">选择资产分类</h2>
            <p class="detail-placeholder__desc">从左侧树中点击一个资产子类，右侧将展示该分类下的全部资产。</p>
            <div class="detail-placeholder__stats">
              <div class="quick-stat">
                <strong>{{ totalCount }}</strong>
                <span>分类总数</span>
              </div>
              <div class="quick-stat">
                <strong>{{ maxDepth }}</strong>
                <span>最大层级</span>
              </div>
              <div class="quick-stat">
                <strong>{{ enabledCount }}</strong>
                <span>已启用</span>
              </div>
            </div>
          </div>
        </template>

        <!-- Asset Table for Selected Leaf -->
        <template v-else-if="selectedLeaf && !managedItem">
          <div class="asset-panel">
            <div class="asset-panel__head">
              <div class="asset-panel__breadcrumb">
                <span
                  v-for="(crumb, ci) in breadcrumb"
                  :key="crumb.categoryId"
                  class="asset-panel__crumb"
                  :class="{ 'is-current': ci === breadcrumb.length - 1 }"
                >
                  <span v-if="ci > 0" class="asset-panel__sep">/</span>
                  {{ crumb.categoryName }}
                </span>
                <span class="asset-panel__code">{{ selectedLeaf.categoryCode }}</span>
              </div>
              <div class="asset-panel__actions">
                <el-button size="small" @click="openManage(selectedLeaf)">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="margin-right: 4px; vertical-align: -2px">
                    <path d="M11 4H4a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2v-7" />
                    <path d="M18.5 2.5a2.121 2.121 0 013 3L12 15l-4 1 1-4 9.5-9.5z" />
                  </svg>
                  分类管理
                </el-button>
              </div>
            </div>

            <!-- Filters -->
            <div class="asset-panel__filters">
              <el-input
                v-model="assetQuery.keyword"
                placeholder="搜索资产编码/名称…"
                clearable
                class="filter-search"
                @input="onAssetFilterDebounced"
              >
                <template #prefix>
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <circle cx="11" cy="11" r="8" />
                    <path d="M21 21l-4.35-4.35" />
                  </svg>
                </template>
              </el-input>
              <el-select
                v-model="assetQuery.status"
                placeholder="全部状态"
                clearable
                class="filter-select"
                @change="loadAssets"
              >
                <el-option v-for="(item, key) in assetStatusMap" :key="key" :label="item.label" :value="Number(key)" />
              </el-select>
            </div>

            <div class="asset-panel__table">
              <DataTable v-loading="assetLoading">
                <el-table :data="assetPage.records" stripe>
                  <el-table-column prop="assetCode" label="资产编码" min-width="150" />
                  <el-table-column prop="assetName" label="资产名称" min-width="180" />
                  <el-table-column prop="deptName" label="使用部门" min-width="130" />
                  <el-table-column prop="userName" label="使用人" min-width="110" />
                  <el-table-column prop="location" label="位置" min-width="140" />
                  <el-table-column label="状态" width="110">
                    <template #default="{ row }"><StatusTag :value="row.status" :map="assetStatusMap" /></template>
                  </el-table-column>
                </el-table>
                <template #pagination>
                  <el-pagination
                    v-model:current-page="assetQuery.page"
                    v-model:page-size="assetQuery.pageSize"
                    :total="assetPage.total"
                    layout="total, sizes, prev, pager, next"
                    @current-change="loadAssets"
                    @size-change="loadAssets"
                  />
                </template>
              </DataTable>
            </div>
          </div>
        </template>
      </main>
    </div>

    <!-- ====== Category Manage Dialog (Create / Edit) ====== -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.categoryId ? '编辑分类' : '新增分类'"
      width="640px"
      class="category-dialog"
    >
      <div class="dialog-form">
        <div class="form-field">
          <label class="form-field__label">分类名称 <span class="required">*</span></label>
          <el-input v-model="form.categoryName" placeholder="输入分类名称" maxlength="50" />
        </div>
        <div class="form-field">
          <label class="form-field__label">分类编码 <span class="required">*</span></label>
          <el-input v-model="form.categoryCode" placeholder="如：IT-EQUIP" maxlength="20" />
        </div>
        <div class="form-field">
          <label class="form-field__label">父级分类</label>
          <el-select v-model="form.parentId" placeholder="选择父级分类" style="width: 100%">
            <el-option :value="0" label="顶级分类（无上级）" />
            <el-option
              v-for="item in parentOptions"
              :key="item.categoryId"
              :label="item.categoryName + ' (' + item.categoryCode + ')'"
              :value="item.categoryId"
              :disabled="item.categoryId === form.categoryId"
            />
          </el-select>
        </div>
        <div class="form-row">
          <div class="form-field">
            <label class="form-field__label">排序</label>
            <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%" />
          </div>
          <div class="form-field">
            <label class="form-field__label">状态</label>
            <el-radio-group v-model="form.status" class="status-radio">
              <el-radio :value="1">启用</el-radio>
              <el-radio :value="0">禁用</el-radio>
            </el-radio-group>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">
          {{ form.categoryId ? '保存修改' : '创建分类' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- ====== Category Detail Dialog (view-only with actions) ====== -->
    <el-dialog
      v-model="detailVisible"
      :title="detailItem?.categoryName || '分类详情'"
      width="560px"
      class="category-dialog"
    >
      <template v-if="detailItem">
        <div class="detail-card__grid dialog-grid">
          <div class="detail-field">
            <span class="detail-field__label">分类ID</span>
            <span class="detail-field__value">{{ detailItem.categoryId }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">分类编码</span>
            <span class="detail-field__value">{{ detailItem.categoryCode }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">上级分类</span>
            <span class="detail-field__value">{{ parentName(detailItem) }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">排序</span>
            <span class="detail-field__value">{{ detailItem.sortOrder ?? '-' }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">状态</span>
            <span class="detail-field__value">
              <span class="status-tag" :class="detailItem.status === 1 ? 'status-tag--success' : 'status-tag--info'">
                {{ detailItem.status === 1 ? '启用' : '禁用' }}
              </span>
            </span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">子分类数</span>
            <span class="detail-field__value">{{ (detailItem.children && detailItem.children.length) || 0 }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">创建时间</span>
            <span class="detail-field__value mono">{{ detailItem.createTime || '-' }}</span>
          </div>
          <div class="detail-field">
            <span class="detail-field__label">更新时间</span>
            <span class="detail-field__value mono">{{ detailItem.updateTime || '-' }}</span>
          </div>
        </div>
      </template>
      <template #footer>
        <el-button v-if="permission.hasPerm('asset:category:create')" type="primary" @click="openCreate({ parentId: detailItem?.categoryId })">
          新增下级
        </el-button>
        <el-button v-if="permission.hasPerm('asset:category:update')" @click="openEdit(detailItem)">
          编辑
        </el-button>
        <ConfirmButton
          v-if="permission.hasPerm('asset:category:delete')"
          title="删除分类"
          message="存在子分类或已关联资产时无法删除，确认继续？"
          @confirm="remove(detailItem)"
        >删除</ConfirmButton>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import DataTable from '../../../components/DataTable.vue'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { categoryApi } from '../../../api/asset/category'
import { assetApi } from '../../../api/asset/asset'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { assetStatusMap } from '../../../utils/statusMaps'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const rawTree = ref([])
const expandedIds = ref(new Set())
const selectedLeaf = ref(null)
const searchText = ref('')

/* ---- Asset Table State ---- */
const assetLoading = ref(false)
const assetPage = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const assetQuery = reactive({ page: 1, pageSize: 10, categoryId: undefined, keyword: undefined, status: undefined })
let assetFilterTimer = null

/* ---- Dialog State ---- */
const dialogVisible = ref(false)
const detailVisible = ref(false)
const detailItem = ref(null)
const managedItem = ref(null)
const form = reactive({ categoryId: null, parentId: 0, categoryName: '', categoryCode: '', sortOrder: 1, status: 1 })

/* ================================================================
 *  Tree: Search Filter
 * ================================================================ */
function filterTree(nodes, query) {
  const result = []
  for (const n of nodes) {
    const nameMatch = n.categoryName.toLowerCase().includes(query)
    const filteredChildren = n.children && n.children.length ? filterTree(n.children, query) : []
    if (nameMatch || filteredChildren.length) {
      result.push({ ...n, children: filteredChildren.length ? filteredChildren : n.children })
    }
  }
  return result
}

function autoExpand(nodes) {
  for (const n of nodes) {
    if (n.children && n.children.length) {
      expandedIds.value.add(n.categoryId)
      autoExpand(n.children)
    }
  }
}

/* ================================================================
 *  Tree: Flatten for Display
 * ================================================================ */
function flattenTree(nodes, depth = 0, result = []) {
  for (const node of nodes) {
    const hasChildren = !!(node.children && node.children.length)
    result.push({
      ...node,
      depth,
      _hasChildren: hasChildren,
      _childCount: hasChildren ? node.children.length : 0
    })
    if (hasChildren && expandedIds.value.has(node.categoryId)) {
      flattenTree(node.children, depth + 1, result)
    }
  }
  return result
}

const filteredTree = computed(() => {
  if (!searchText.value.trim()) return rawTree.value
  const filtered = filterTree(rawTree.value, searchText.value.trim().toLowerCase())
  autoExpand(filtered)
  return filtered
})

const flatRows = computed(() => flattenTree(filteredTree.value))

const totalCount = computed(() => countNodes(rawTree.value))
function countNodes(nodes) {
  if (!nodes || !nodes.length) return 0
  return nodes.reduce((s, n) => s + 1 + countNodes(n.children), 0)
}

/* ---- Quick stats ---- */
const maxDepth = computed(() => {
  function walk(nodes, d) { return nodes && nodes.length ? Math.max(...nodes.map(n => walk(n.children, d + 1))) : d }
  return rawTree.value.length ? walk(rawTree.value, 0) : 0
})

const enabledCount = computed(() => {
  function count(nodes) { return nodes ? nodes.reduce((s, n) => s + (n.status === 1 ? 1 : 0) + count(n.children), 0) : 0 }
  return count(rawTree.value)
})

/* ---- Breadcrumb path for selected leaf ---- */
const breadcrumb = computed(() => {
  if (!selectedLeaf.value) return []
  const path = []
  findPath(rawTree.value, selectedLeaf.value.categoryId, path)
  return path
})

function findPath(nodes, targetId, path) {
  for (const n of nodes) {
    if (n.categoryId === targetId) {
      path.push({ categoryId: n.categoryId, categoryName: n.categoryName })
      return true
    }
    if (n.children && n.children.length) {
      const found = findPath(n.children, targetId, path)
      if (found) {
        path.unshift({ categoryId: n.categoryId, categoryName: n.categoryName })
        return true
      }
    }
  }
  return false
}

/* ---- Parent options (for form select) ---- */
const parentOptions = computed(() => {
  function collect(nodes) {
    return nodes.reduce((arr, n) => { arr.push(n); if (n.children) arr.push(...collect(n.children)); return arr }, [])
  }
  return collect(rawTree.value)
})

function parentName(node) {
  if (!node || !node.parentId) return '顶级分类'
  const found = findNodeById(rawTree.value, node.parentId)
  return found ? `${found.categoryName} (${found.categoryCode})` : `ID: ${node.parentId}`
}

function findNodeById(nodes, id) {
  for (const n of nodes) {
    if (n.categoryId === id) return n
    if (n.children) { const r = findNodeById(n.children, id); if (r) return r }
  }
  return null
}

/* ================================================================
 *  Actions
 * ================================================================ */
async function loadTree() {
  loading.value = true
  try {
    rawTree.value = (await categoryApi.tree()) || []
    rawTree.value.forEach(n => { if (n.children && n.children.length) expandedIds.value.add(n.categoryId) })
  } finally { loading.value = false }
}

async function loadAssets() {
  assetLoading.value = true
  try {
    if (!assetQuery.categoryId) { assetPage.records = []; assetPage.total = 0; return }
    Object.assign(assetPage, normalizePage(await assetApi.page(assetQuery)))
  } finally { assetLoading.value = false }
}

function onAssetFilterDebounced() {
  if (assetFilterTimer) clearTimeout(assetFilterTimer)
  assetFilterTimer = setTimeout(() => {
    assetQuery.page = 1
    loadAssets()
  }, 300)
}

/* ---- Tree Item Click: parent → toggle; leaf → select + load assets ---- */
function onTreeItemClick(item) {
  if (item._hasChildren) {
    toggleExpand(item)
  } else {
    selectLeaf(item)
  }
}

function toggleExpand(item) {
  if (expandedIds.value.has(item.categoryId)) {
    expandedIds.value.delete(item.categoryId)
  } else {
    expandedIds.value.add(item.categoryId)
  }
  expandedIds.value = new Set(expandedIds.value)
}

function selectLeaf(item) {
  const real = findNodeById(rawTree.value, item.categoryId)
  selectedLeaf.value = real
  managedItem.value = null
  if (detailVisible.value) detailVisible.value = false

  assetQuery.page = 1
  assetQuery.categoryId = item.categoryId
  assetQuery.keyword = undefined
  assetQuery.status = undefined
  loadAssets()
}

/** Hover action: open small detail dialog */
function openManage(item) {
  const real = findNodeById(rawTree.value, item.categoryId)
  detailItem.value = real
  detailVisible.value = true
}

/* ---- CRUD via Dialog ---- */
function openCreate(template = {}) {
  Object.assign(form, { categoryId: null, parentId: 0, categoryName: '', categoryCode: '', sortOrder: 1, status: 1 }, template)
  dialogVisible.value = true
  if (detailVisible.value) detailVisible.value = false
}

function openEdit(item) {
  Object.assign(form, {
    categoryId: item.categoryId,
    parentId: item.parentId ?? 0,
    categoryName: item.categoryName,
    categoryCode: item.categoryCode,
    sortOrder: item.sortOrder ?? 1,
    status: item.status ?? 1
  })
  dialogVisible.value = true
  if (detailVisible.value) detailVisible.value = false
}

async function submitForm() {
  saving.value = true
  try {
    const data = {
      parentId: form.parentId,
      categoryName: form.categoryName,
      categoryCode: form.categoryCode,
      sortOrder: form.sortOrder,
      status: form.status
    }
    if (form.categoryId) {
      await categoryApi.update(form.categoryId, data)
      ElMessage.success('分类已更新')
    } else {
      await categoryApi.create(data)
      ElMessage.success('分类已创建')
    }
    dialogVisible.value = false
    await loadTree()
    // Re-select current leaf if still applicable
    if (selectedLeaf.value) {
      const refreshed = findNodeById(rawTree.value, selectedLeaf.value.categoryId)
      if (refreshed) {
        selectedLeaf.value = refreshed
        // Reload assets (category name may have changed, but assets still same)
      } else {
        selectedLeaf.value = null
      }
    }
  } finally { saving.value = false }
}

async function remove(item) {
  await categoryApi.remove(item.categoryId)
  ElMessage.success('分类已删除')
  detailVisible.value = false
  if (selectedLeaf.value?.categoryId === item.categoryId) selectedLeaf.value = null
  await loadTree()
}

/* ---- Watch search: clear selection when filtering ---- */
watch(searchText, () => {
  if (searchText.value.trim()) {
    // Don't auto-clear selection, let user still see assets
  }
})

onMounted(loadTree)
</script>

<style scoped>
/* ===== Left Panel: Tree ===== */
.tree-panel {
  border: 1px solid var(--line);
  background: var(--surface);
  display: flex;
  flex-direction: column;
  min-height: 0;
  max-height: calc(100vh - var(--topbar-height) - 100px);
}

.tree-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.012);
}

.tree-panel__label {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.tree-panel__add {
  flex: 0 0 auto;
  min-height: 28px;
  font-size: 11px;
}

/* ---- Search ---- */
.tree-panel__search {
  padding: 10px 12px;
  border-bottom: 1px solid var(--line);
}

.tree-panel__search :deep(.el-input) {
  --el-input-bg-color: var(--bg);
  --el-input-border-color: var(--line);
  --el-input-hover-border-color: var(--accent);
  --el-input-focus-border-color: var(--accent);
  --el-input-text-color: var(--text);
  --el-input-placeholder-color: var(--muted);
  --el-input-height: 34px;
}

.tree-panel__search :deep(.el-input__wrapper) {
  border: 1px solid var(--line) !important;
  background: var(--bg);
  box-shadow: none !important;
  border-radius: 0;
  padding: 0 10px;
}

.tree-panel__search :deep(.el-input__wrapper:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.tree-panel__search :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.tree-panel__search :deep(.el-input__inner) {
  font-size: 13px;
  font-family: var(--font-sans);
  height: 34px;
}

.tree-panel__search :deep(.el-input__prefix) {
  margin-right: 6px;
  color: var(--muted);
}

.tree-panel__body {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}

.tree-panel__empty {
  display: grid;
  place-items: center;
  gap: 12px;
  padding: 48px 16px;
  color: var(--muted);
  text-align: center;
}

/* ---- Tree Item ---- */
.tree-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-height: 42px;
  padding: 0 12px;
  border: 0;
  border-left: 3px solid transparent;
  background: transparent;
  color: var(--text);
  text-align: left;
  cursor: pointer;
  transition: background-color 150ms, border-color 150ms, color 150ms;
}

.tree-item:hover {
  background: rgba(255, 255, 255, 0.025);
}

.tree-item.is-selected {
  border-left-color: var(--accent);
  background: linear-gradient(90deg, rgba(255, 61, 0, 0.12), rgba(255, 61, 0, 0.02));
}

.tree-item.is-disabled {
  opacity: 0.5;
}

.tree-item.is-disabled .tree-item__name {
  color: var(--muted);
}

.tree-item.is-parent {
  cursor: pointer;
}

/* ---- Tree Toggle Arrow ---- */
.tree-item__toggle {
  width: 18px;
  height: 18px;
  flex: 0 0 18px;
  display: grid;
  place-items: center;
}

.tree-item__toggle--spacer {
  visibility: hidden;
}

.tree-item__arrow {
  display: inline-block;
  font-size: 8px;
  color: var(--subtle);
  transition: transform 180ms cubic-bezier(0.25, 0, 0, 1);
}

.tree-item__arrow.is-open {
  transform: rotate(90deg);
}

.tree-item__icon {
  width: 16px;
  height: 16px;
  flex: 0 0 16px;
  color: var(--muted);
  transition: color 150ms;
}

.tree-item.is-selected .tree-item__icon {
  color: var(--accent);
}

.tree-item__body {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.tree-item__name {
  color: var(--text);
  font-weight: 700;
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.tree-item.is-selected .tree-item__name {
  color: var(--text);
}

.tree-item__code {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.08em;
  white-space: nowrap;
}

.tree-item__meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 0 0 auto;
}

.tree-item__badge {
  display: grid;
  place-items: center;
  min-width: 22px;
  height: 18px;
  padding: 0 6px;
  background: rgba(255, 61, 0, 0.18);
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.tree-item.is-selected .tree-item__badge {
  background: rgba(255, 61, 0, 0.28);
}

.tree-item__dot {
  width: 6px;
  height: 6px;
  border-radius: 0;
}

.tree-item__dot.is-on {
  background: var(--success);
  box-shadow: 0 0 6px rgba(0, 200, 83, 0.5);
}

.tree-item__dot.is-off {
  background: var(--subtle);
}

/* ---- Action button on tree item (hover) ---- */
.tree-item__action {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  color: var(--subtle);
  background: transparent;
  border-radius: 0;
  cursor: pointer;
  opacity: 0;
  transition: opacity 150ms, color 150ms, background-color 150ms;
}

.tree-item:hover .tree-item__action {
  opacity: 1;
}

.tree-item__action:hover {
  color: var(--accent);
  background: rgba(255, 61, 0, 0.1);
}

/* ===== Right Panel ===== */
.detail-panel {
  min-width: 0;
  min-height: 0;
}

/* ---- Placeholder ---- */
.detail-placeholder {
  display: grid;
  place-items: center;
  align-content: center;
  gap: 16px;
  min-height: 420px;
  padding: 60px 28px;
  border: 1px solid var(--line);
  background: var(--surface);
  text-align: center;
}

.detail-placeholder__icon {
  color: var(--line-strong);
  margin-bottom: 8px;
}

.detail-placeholder__title {
  margin: 0;
  color: var(--text);
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.04em;
}

.detail-placeholder__desc {
  max-width: 480px;
  margin: 0;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.65;
}

.detail-placeholder__stats {
  display: flex;
  gap: 32px;
  margin: 16px 0 8px;
}

.quick-stat {
  display: grid;
  gap: 4px;
}

.quick-stat strong {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.05em;
}

.quick-stat span {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

/* ---- Asset Panel (right side when leaf selected) ---- */
.asset-panel {
  border: 1px solid var(--line);
  background: var(--surface);
  position: relative;
}

.asset-panel::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 56px;
  height: 3px;
  background: var(--accent);
}

.asset-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 24px 16px;
  border-bottom: 1px solid var(--line);
  flex-wrap: wrap;
}

.asset-panel__breadcrumb {
  display: flex;
  align-items: center;
  gap: 0;
  flex-wrap: wrap;
}

.asset-panel__crumb {
  color: var(--muted);
  font-size: 14px;
  font-weight: 600;
  transition: color 150ms;
}

.asset-panel__crumb.is-current {
  color: var(--text);
  font-weight: 800;
}

.asset-panel__sep {
  margin: 0 8px;
  color: var(--line-strong);
  font-weight: 300;
}

.asset-panel__code {
  margin-left: 12px;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.asset-panel__actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.asset-panel__table {
  padding: 0;
}

/* ---- Asset Filters ---- */
.asset-panel__filters {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 24px 14px;
}

.asset-panel__filters .filter-search {
  width: 240px;
}

.asset-panel__filters :deep(.filter-search .el-input__wrapper) {
  min-height: 36px;
  border: 1px solid var(--line) !important;
  background: var(--bg) !important;
  box-shadow: none !important;
  border-radius: 0;
  padding: 0 10px;
}

.asset-panel__filters :deep(.filter-search .el-input__wrapper:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.asset-panel__filters :deep(.filter-search .el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.asset-panel__filters :deep(.filter-search .el-input__inner) {
  font-size: 13px;
  font-family: var(--font-sans);
  height: 36px;
}

.asset-panel__filters :deep(.filter-search .el-input__prefix) {
  margin-right: 6px;
  color: var(--muted);
}

.asset-panel__filters .filter-select {
  width: 150px;
}

.asset-panel__filters :deep(.filter-select .el-select__wrapper) {
  min-height: 36px;
  border: 1px solid var(--line) !important;
  background: var(--bg) !important;
  box-shadow: none !important;
  border-radius: 0;
  padding: 0 10px;
}

.asset-panel__filters :deep(.filter-select .el-select__wrapper:hover) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

/* ---- Larger Table Font & Row Spacing ---- */
.asset-panel__table :deep(.el-table th.el-table__cell),
.asset-panel__table :deep(.el-table td.el-table__cell) {
  font-size: 13px;
  letter-spacing: 0.04em;
}

.asset-panel__table :deep(.el-table th.el-table__cell) {
  font-size: 12px;
  letter-spacing: 0.1em;
}

.asset-panel__table :deep(.el-table .el-table__cell) {
  padding: 14px 8px;
}

.asset-panel__table :deep(.el-table td.el-table__cell) {
  color: var(--text);
  font-weight: 600;
}

.asset-panel__table :deep(.el-table .cell) {
  line-height: 1.7;
}

/* ===== Dialog: Category Form ===== */
.category-dialog :deep(.el-dialog) {
  --el-dialog-bg-color: var(--surface);
  --el-dialog-border-color: var(--line);
  border: 1px solid var(--line);
  border-radius: 0;
}

.category-dialog :deep(.el-dialog__header) {
  padding: 24px 32px 16px;
  border-bottom: 1px solid var(--line);
}

.category-dialog :deep(.el-dialog__title) {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.category-dialog :deep(.el-dialog__body) {
  padding: 36px 32px 28px;
}

.category-dialog :deep(.el-dialog__footer) {
  padding: 16px 32px 24px;
  border-top: 1px solid var(--line);
}

/* ---- Dialog: Detail Grid ---- */
.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0;
  border: 1px solid var(--line);
}

.dialog-grid .detail-field {
  padding: 14px 18px;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.dialog-grid .detail-field:nth-child(2n) {
  border-right: 0;
}

.dialog-form {
  padding: 0;
}

.form-field {
  margin-bottom: 22px;
}

.form-field:last-child {
  margin-bottom: 0;
}

.form-field__label {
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

.form-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(200px, 320px);
  gap: 32px;
}

.detail-field__label {
  display: block;
  margin-bottom: 6px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.detail-field__value {
  color: var(--text);
  font-size: 14px;
}

/* ---- Status Radio Group ---- */
.status-radio {
  display: flex;
  gap: 16px;
  padding-top: 2px;
}

.status-radio :deep(.el-radio) {
  --el-radio-input-width: 16px;
  --el-radio-input-height: 16px;
  --el-radio-input-border-color-hover: var(--accent);
  --el-radio-checked-text-color: var(--text);
  --el-radio-text-color: var(--muted);
  color: var(--muted);
  font-weight: 700;
  font-size: 13px;
  letter-spacing: 0.04em;
}

.status-radio :deep(.el-radio__input.is-checked .el-radio__inner) {
  border-color: var(--accent);
  background: var(--accent);
}

.status-radio :deep(.el-radio__input .el-radio__inner) {
  border-color: var(--line-strong);
  background: transparent;
  width: 16px;
  height: 16px;
}

.status-radio :deep(.el-radio__input.is-checked .el-radio__inner::after) {
  background: #fff;
  width: 6px;
  height: 6px;
}

.status-radio :deep(.el-radio__input:hover .el-radio__inner) {
  border-color: var(--accent);
}

.status-radio :deep(.el-radio__label) {
  color: inherit;
  padding-left: 6px;
  font-family: var(--font-sans);
  font-weight: 700;
}

.status-radio :deep(.el-radio.is-checked .el-radio__label) {
  color: var(--text);
}

.detail-field__value.mono {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--muted);
}

/* ---- Shared ---- */
.btn-icon {
  font-family: var(--font-mono);
  font-weight: 800;
  margin-right: 2px;
}

/* ---- Responsive ---- */
@media (max-width: 1200px) {
  .form-row {
    grid-template-columns: 1fr;
    gap: 22px;
  }

  .detail-placeholder__stats {
    gap: 20px;
  }
}

@media (max-width: 760px) {
  .detail-placeholder__stats {
    flex-direction: column;
    gap: 12px;
  }
}
</style>
