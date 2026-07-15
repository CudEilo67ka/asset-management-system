<template>
  <section class="content-page business-page">
    <div class="admin-split">
      <!-- ====== Left Panel: Menu Tree ====== -->
      <aside class="tree-panel">
        <div class="tree-panel__head">
          <span class="tree-panel__label">MENU TREE</span>
          <el-button v-if="permission.hasPerm('admin:menu:create')" size="small" type="primary" @click="openCreate()" class="tree-panel__add">
            <span class="btn-icon">+</span>新增
          </el-button>
        </div>

        <div class="tree-panel__search">
          <el-input
            v-model="searchText"
            placeholder="搜索菜单名称…"
            clearable
            class="menu-search"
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
              :key="item.menuId"
              class="tree-item"
              :class="{
                'is-selected': selectedItem?.menuId === item.menuId,
                'is-parent': item._hasChildren,
                [`is-type-${item.menuType}`]: true
              }"
              :style="{ paddingLeft: (16 + item.depth * 20) + 'px' }"
              @click="onTreeItemClick(item)"
            >
              <span class="tree-item__toggle" v-if="item._hasChildren" @click.stop="toggleExpand(item)">
                <span class="tree-item__arrow" :class="{ 'is-open': expandedIds.has(item.menuId) }">▶</span>
              </span>
              <span class="tree-item__toggle tree-item__toggle--spacer" v-else />

              <span class="tree-item__icon">
                <!-- 目录 -->
                <svg v-if="item.menuType === 1" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l1.414 1.414a1 1 0 00.707.293H20a2 2 0 012 2v12z" />
                </svg>
                <!-- 菜单 -->
                <svg v-else-if="item.menuType === 2" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="3" width="18" height="18" rx="2" ry="2" />
                  <line x1="9" y1="9" x2="15" y2="9" />
                  <line x1="9" y1="13" x2="15" y2="13" />
                </svg>
                <!-- 按钮 -->
                <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="12" cy="5" r="1.5" />
                  <circle cx="12" cy="12" r="1.5" />
                  <circle cx="12" cy="19" r="1.5" />
                </svg>
              </span>

              <span class="tree-item__body">
                <span class="tree-item__name">{{ item.menuName }}</span>
                <span class="tree-item__code">{{ item.path || item.perms || '-' }}</span>
              </span>

              <span class="tree-item__meta">
                <span class="tree-item__type-badge" :class="`type-${item.menuType}`">{{ menuTypeLabel(item.menuType) }}</span>
                <span class="tree-item__dot" :class="item.status === 1 ? 'is-on' : 'is-off'" />
                <span
                  class="tree-item__action"
                  title="菜单管理"
                  @click.stop="openDetail(item)"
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
            <p>{{ searchText ? '没有匹配的菜单' : '暂无菜单数据' }}</p>
            <el-button v-if="!searchText && permission.hasPerm('admin:menu:create')" type="primary" size="small" @click="openCreate()">创建首个菜单</el-button>
          </div>
        </div>
      </aside>

      <!-- ====== Right Panel: Detail or Placeholder ====== -->
      <main class="detail-panel">
        <!-- No Selection -->
        <template v-if="!selectedItem && !managedItem">
          <div class="detail-placeholder">
            <div class="detail-placeholder__icon">
              <svg width="72" height="72" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="0.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l1.414 1.414a1 1 0 00.707.293H20a2 2 0 012 2v12z" />
              </svg>
            </div>
            <h2 class="detail-placeholder__title">选择菜单节点</h2>
            <p class="detail-placeholder__desc">从左侧树中点击一个菜单项，右侧将展示该节点的详细信息。</p>
            <div class="detail-placeholder__stats">
              <div class="quick-stat">
                <strong>{{ totalCount }}</strong>
                <span>节点总数</span>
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

        <!-- Detail View -->
        <template v-else>
          <div class="detail-card">
            <div class="detail-card__head">
              <div class="detail-card__breadcrumb">
                <template v-for="(crumb, ci) in breadcrumb" :key="crumb.menuId">
                  <span v-if="ci > 0" class="detail-card__sep">/</span>
                  <span class="detail-card__crumb" :class="{ 'is-current': ci === breadcrumb.length - 1 }">{{ crumb.menuName }}</span>
                </template>
                <span class="detail-card__code">{{ selectedItem?.perms || selectedItem?.path || '-' }}</span>
              </div>
              <div class="detail-card__actions">
                <el-button v-if="permission.hasPerm('admin:menu:create')" size="small" type="primary" @click="openCreate({ parentId: selectedItem?.menuId })">新增下级</el-button>
                <el-button v-if="permission.hasPerm('admin:menu:update')" size="small" @click="openEdit(selectedItem)">编辑</el-button>
                <ConfirmButton
                  v-if="permission.hasPerm('admin:menu:delete')"
                  size="small"
                  title="删除菜单"
                  message="存在子菜单时不可删除，确认继续？"
                  @confirm="remove(selectedItem)"
                >删除</ConfirmButton>
              </div>
            </div>

            <div class="detail-card__grid">
              <div class="detail-field">
                <span class="detail-field__label">菜单 ID</span>
                <span class="detail-field__value">{{ selectedItem?.menuId }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">菜单名称</span>
                <span class="detail-field__value">{{ selectedItem?.menuName }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">菜单类型</span>
                <span class="detail-field__value">
                  <span class="type-badge" :class="`type-${selectedItem?.menuType}`">{{ menuTypeLabel(selectedItem?.menuType) }}</span>
                </span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">上级 ID</span>
                <span class="detail-field__value">{{ selectedItem?.parentId ?? 0 }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">路径</span>
                <span class="detail-field__value mono">{{ selectedItem?.path || '-' }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">组件</span>
                <span class="detail-field__value mono">{{ selectedItem?.component || '-' }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">权限标识</span>
                <span class="detail-field__value mono">{{ selectedItem?.perms || '-' }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">图标</span>
                <span class="detail-field__value mono">{{ selectedItem?.icon || '-' }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">排序</span>
                <span class="detail-field__value">{{ selectedItem?.sortOrder ?? '-' }}</span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">状态</span>
                <span class="detail-field__value">
                  <span class="status-tag" :class="selectedItem?.status === 1 ? 'status-tag--success' : 'status-tag--info'">
                    {{ selectedItem?.status === 1 ? '启用' : '禁用' }}
                  </span>
                </span>
              </div>
              <div class="detail-field">
                <span class="detail-field__label">子节点数</span>
                <span class="detail-field__value">{{ (selectedItem?.children && selectedItem.children.length) || 0 }}</span>
              </div>
            </div>
          </div>
        </template>
      </main>
    </div>

    <!-- ====== CRUD Dialog ====== -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.menuId ? '编辑菜单' : '新增菜单'"
      width="760px"
      class="menu-dialog"
    >
      <div class="dialog-form">
        <el-form :model="form" label-width="108px">
          <p class="meta-label">NODE PROFILE</p>
          <el-row :gutter="16">
            <el-col :span="12"><el-form-item label="上级ID"><el-input-number v-model="form.parentId" :min="0" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="菜单类型"><el-select v-model="form.menuType"><el-option label="目录" :value="1" /><el-option label="菜单" :value="2" /><el-option label="按钮" :value="3" /></el-select></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="菜单名称"><el-input v-model="form.menuName" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="图标"><el-input v-model="form.icon" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="路径"><el-input v-model="form.path" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="组件"><el-input v-model="form.component" /></el-form-item></el-col>
            <el-col :span="24"><el-form-item label="权限标识"><el-input v-model="form.perms" placeholder="admin:user:list" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item></el-col>
          </el-row>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { menuApi } from '../../../api/admin/menu'
import { usePermissionStore } from '../../../stores/permission'
import { enableStatusMap } from '../../../utils/statusMaps'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const rawTree = ref([])
const expandedIds = ref(new Set())
const searchText = ref('')
const selectedItem = ref(null)
const managedItem = ref(null)

/* ---- Dialog State ---- */
const dialogVisible = ref(false)
const form = reactive({ menuId: null, parentId: 0, menuName: '', menuType: 2, path: '', component: '', perms: '', icon: '', sortOrder: 1 })

/* ---- Type helpers ---- */
const menuTypeMap = {
  1: { label: '目录', type: 'primary' },
  2: { label: '菜单', type: 'success' },
  3: { label: '按钮', type: 'warning' }
}

function menuTypeLabel(type) {
  return menuTypeMap[type]?.label || '未知'
}

/* ================================================================
 *  Tree: Search Filter
 * ================================================================ */
function filterTree(nodes, query) {
  const result = []
  for (const n of nodes) {
    const nameMatch = n.menuName.toLowerCase().includes(query)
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
      expandedIds.value.add(n.menuId)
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
    if (hasChildren && expandedIds.value.has(node.menuId)) {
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

/* ---- Stats ---- */
const totalCount = computed(() => countNodes(rawTree.value))
function countNodes(nodes) {
  if (!nodes || !nodes.length) return 0
  return nodes.reduce((s, n) => s + 1 + countNodes(n.children), 0)
}

const maxDepth = computed(() => {
  function walk(nodes, d) { return nodes && nodes.length ? Math.max(...nodes.map(n => walk(n.children, d + 1))) : d }
  return rawTree.value.length ? walk(rawTree.value, 0) : 0
})

const enabledCount = computed(() => {
  function count(nodes) { return nodes ? nodes.reduce((s, n) => s + (n.status === 1 ? 1 : 0) + count(n.children), 0) : 0 }
  return count(rawTree.value)
})

/* ---- Breadcrumb ---- */
const breadcrumb = computed(() => {
  if (!selectedItem.value) return []
  const path = []
  findPath(rawTree.value, selectedItem.value.menuId, path)
  return path
})

function findPath(nodes, targetId, path) {
  for (const n of nodes) {
    if (n.menuId === targetId) {
      path.push({ menuId: n.menuId, menuName: n.menuName })
      return true
    }
    if (n.children && n.children.length) {
      const found = findPath(n.children, targetId, path)
      if (found) {
        path.unshift({ menuId: n.menuId, menuName: n.menuName })
        return true
      }
    }
  }
  return false
}

/* ================================================================
 *  Actions
 * ================================================================ */
async function loadTree() {
  loading.value = true
  try {
    rawTree.value = await menuApi.tree() || []
    rawTree.value.forEach(n => { if (n.children && n.children.length) expandedIds.value.add(n.menuId) })
  } finally { loading.value = false }
}

function findNodeById(nodes, id) {
  for (const n of nodes) {
    if (n.menuId === id) return n
    if (n.children) { const r = findNodeById(n.children, id); if (r) return r }
  }
  return null
}

/* ---- Tree Item Click ---- */
function onTreeItemClick(item) {
  if (item._hasChildren) {
    toggleExpand(item)
  } else {
    selectItem(item)
  }
}

function toggleExpand(item) {
  const next = new Set(expandedIds.value)
  if (next.has(item.menuId)) {
    next.delete(item.menuId)
  } else {
    next.add(item.menuId)
  }
  expandedIds.value = next
}

function selectItem(item) {
  const real = findNodeById(rawTree.value, item.menuId)
  selectedItem.value = real
  managedItem.value = null
}

/* ---- Open detail action (hover ⋮ button) ---- */
function openDetail(item) {
  const real = findNodeById(rawTree.value, item.menuId)
  selectedItem.value = real
  managedItem.value = null
}

/* ---- CRUD ---- */
function openCreate(template = {}) {
  Object.assign(form, { menuId: null, parentId: 0, menuName: '', menuType: 2, path: '', component: '', perms: '', icon: '', sortOrder: 1 }, template)
  dialogVisible.value = true
}

function openEdit(item) {
  Object.assign(form, {
    menuId: item.menuId,
    parentId: item.parentId ?? 0,
    menuName: item.menuName,
    menuType: item.menuType ?? 2,
    path: item.path ?? '',
    component: item.component ?? '',
    perms: item.perms ?? '',
    icon: item.icon ?? '',
    sortOrder: item.sortOrder ?? 1
  })
  dialogVisible.value = true
}

async function submitForm() {
  saving.value = true
  try {
    const data = { ...form }
    if (form.menuId) {
      await menuApi.update(form.menuId, data)
      ElMessage.success('菜单已更新')
    } else {
      await menuApi.create(data)
      ElMessage.success('菜单已创建')
    }
    dialogVisible.value = false
    await loadTree()
    if (selectedItem.value) {
      const refreshed = findNodeById(rawTree.value, selectedItem.value.menuId)
      if (refreshed) {
        selectedItem.value = refreshed
      } else {
        selectedItem.value = null
      }
    }
  } finally { saving.value = false }
}

async function remove(item) {
  await menuApi.remove(item.menuId || item.id)
  ElMessage.success('菜单已删除')
  if (selectedItem.value?.menuId === item.menuId) selectedItem.value = null
  await loadTree()
}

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

.tree-item.is-parent {
  cursor: pointer;
}

/* Type-specific icon colors */
.tree-item.is-type-1 .tree-item__icon { color: var(--accent); }
.tree-item.is-type-2 .tree-item__icon { color: var(--warning); }
.tree-item.is-type-3 .tree-item__icon { color: var(--muted); }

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
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 120px;
}

.tree-item__meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 0 0 auto;
}

/* ---- Type Badge ---- */
.tree-item__type-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 6px;
  font-family: var(--font-mono);
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.06em;
  line-height: 1.3;
}

.tree-item__type-badge.type-1 {
  background: rgba(255, 61, 0, 0.15);
  color: var(--accent);
}

.tree-item__type-badge.type-2 {
  background: rgba(230, 162, 60, 0.15);
  color: var(--warning);
}

.tree-item__type-badge.type-3 {
  background: rgba(255, 255, 255, 0.06);
  color: var(--muted);
}

/* ---- Status Dot ---- */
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

/* ---- Action button ---- */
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

/* ---- Detail Card ---- */
.detail-card {
  border: 1px solid var(--line);
  background: var(--surface);
  position: relative;
}

.detail-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 56px;
  height: 3px;
  background: var(--accent);
}

.detail-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 24px 16px;
  border-bottom: 1px solid var(--line);
  flex-wrap: wrap;
}

.detail-card__breadcrumb {
  display: flex;
  align-items: center;
  gap: 0;
  flex-wrap: wrap;
}

.detail-card__crumb {
  color: var(--muted);
  font-size: 14px;
  font-weight: 600;
  transition: color 150ms;
}

.detail-card__crumb.is-current {
  color: var(--text);
  font-weight: 800;
}

.detail-card__sep {
  margin: 0 8px;
  color: var(--line-strong);
  font-weight: 300;
}

.detail-card__code {
  margin-left: 12px;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.detail-card__actions {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

/* ---- Detail Grid ---- */
.detail-card__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0;
  margin: 24px 24px;
  border: 1px solid var(--line);
}

.detail-field {
  padding: 14px 18px;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.detail-field:nth-child(2n) {
  border-right: 0;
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
  word-break: break-all;
}

.detail-field__value.mono {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--muted);
}

/* ---- Type Badge (detail) ---- */
.type-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.06em;
}

.type-badge.type-1 {
  background: rgba(255, 61, 0, 0.15);
  color: var(--accent);
}

.type-badge.type-2 {
  background: rgba(230, 162, 60, 0.15);
  color: var(--warning);
}

.type-badge.type-3 {
  background: rgba(255, 255, 255, 0.06);
  color: var(--muted);
}

/* ---- Status Tag ---- */
.status-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.06em;
}

.status-tag--success {
  background: rgba(0, 200, 83, 0.12);
  color: var(--success);
}

.status-tag--info {
  background: rgba(255, 255, 255, 0.06);
  color: var(--muted);
}

/* ===== Dialog ===== */
.menu-dialog :deep(.el-dialog) {
  --el-dialog-bg-color: var(--surface);
  --el-dialog-border-color: var(--line);
  border: 1px solid var(--line);
  border-radius: 0;
}

.menu-dialog :deep(.el-dialog__header) {
  padding: 24px 32px 16px;
  border-bottom: 1px solid var(--line);
}

.menu-dialog :deep(.el-dialog__title) {
  color: var(--text);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.menu-dialog :deep(.el-dialog__body) {
  padding: 28px 32px;
}

.menu-dialog :deep(.el-dialog__footer) {
  padding: 16px 32px 24px;
  border-top: 1px solid var(--line);
}

.dialog-form {
  padding: 0;
}

.btn-icon {
  font-family: var(--font-mono);
  font-weight: 800;
  margin-right: 2px;
}

/* ---- Shared: admin-split ---- */
:deep(.admin-split) {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: 0;
  height: 100%;
  min-height: 0;
}

/* ===== Responsive ===== */
@media (max-width: 1200px) {
  :deep(.admin-split) {
    grid-template-columns: 280px minmax(0, 1fr);
  }

  .detail-placeholder__stats {
    gap: 20px;
  }
}

@media (max-width: 900px) {
  :deep(.admin-split) {
    grid-template-columns: 1fr;
    grid-template-rows: auto minmax(0, 1fr);
  }

  .tree-panel {
    max-height: 260px;
  }

  .detail-card__grid {
    grid-template-columns: 1fr;
  }

  .detail-field:nth-child(2n) {
    border-right: 1px solid var(--line);
  }
}

@media (max-width: 760px) {
  .detail-placeholder__stats {
    flex-direction: column;
    gap: 12px;
  }
}
</style>
