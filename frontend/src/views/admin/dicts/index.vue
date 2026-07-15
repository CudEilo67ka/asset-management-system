<template>
  <section class="content-page business-page">
    <div class="admin-type-layout">
      <!-- ====== Left Panel: Dict Types ====== -->
      <aside class="type-sidebar">
        <div class="type-sidebar__head">
          <span class="type-sidebar__label">DICT TYPES</span>
        </div>
        <div class="type-sidebar__body">
          <button
            v-for="item in dictTypes"
            :key="item.type"
            class="type-item"
            :class="{ 'is-active': query.type === item.type }"
            type="button"
            @click="selectType(item.type)"
          >
            <strong>{{ item.label }}</strong>
            <span class="type-item__code">{{ item.type }}</span>
          </button>
        </div>
      </aside>

      <!-- ====== Right Panel: Dict Items ====== -->
      <main class="type-detail">
        <div class="data-card">
          <div class="data-card__body" v-loading="loading">
            <div class="data-toolbar">
              <div class="data-toolbar__start">
                <el-input
                  v-model="query.type"
                  placeholder="搜索字典类型…"
                  clearable
                  class="data-search"
                >
                  <template #prefix>
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                      <circle cx="11" cy="11" r="8" />
                      <path d="M21 21l-4.35-4.35" />
                    </svg>
                  </template>
                </el-input>
                <div class="data-command-group">
                  <el-button type="primary" @click="loadList">查询</el-button>
                  <el-button @click="resetQuery">重置</el-button>
                </div>
              </div>
              <div class="data-toolbar__end">
                <el-button v-if="permission.hasPerm('admin:dict:create')" type="primary" @click="openForm()">新增字典项</el-button>
              </div>
            </div>

            <div class="data-table-scroll" style="--data-table-min-width: 600px">
              <el-table :data="rows" stripe height="100%">
                <el-table-column prop="dictType" label="类型" min-width="170">
                  <template #default="{ row }"><span class="mono-text">{{ row.dictType }}</span></template>
                </el-table-column>
                <el-table-column prop="dictLabel" label="标签" min-width="150" />
                <el-table-column prop="dictValue" label="值" min-width="130">
                  <template #default="{ row }"><span class="mono-text">{{ row.dictValue }}</span></template>
                </el-table-column>
                <el-table-column prop="sortOrder" label="排序" width="90" />
                <el-table-column label="状态" width="110">
                  <template #default="{ row }"><StatusTag :value="row.status" :map="enableStatusMap" /></template>
                </el-table-column>
                <el-table-column label="操作" width="180" fixed="right" class-name="data-action-column">
                  <template #default="{ row }">
                    <div class="data-row-actions">
                      <el-button v-if="permission.hasPerm('admin:dict:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
                      <ConfirmButton v-if="permission.hasPerm('admin:dict:delete')" class="data-row-action data-row-action--danger" title="删除字典" message="确认删除该字典项？" @confirm="remove(row)">删除</ConfirmButton>
                    </div>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </div>
      </main>
    </div>

    <el-dialog v-model="visible" :title="form.dictId ? '编辑字典项' : '新增字典项'" width="540px">
      <el-form :model="form" label-width="100px">
        <p class="meta-label">DICT ITEM</p>
        <el-form-item label="类型"><el-input v-model="form.dictType" /></el-form-item>
        <el-form-item label="标签"><el-input v-model="form.dictLabel" /></el-form-item>
        <el-form-item label="值"><el-input v-model="form.dictValue" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio :value="1">启用</el-radio><el-radio :value="0">禁用</el-radio></el-radio-group></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { dictApi } from '../../../api/admin/dict'
import { usePermissionStore } from '../../../stores/permission'
import { enableStatusMap } from '../../../utils/statusMaps'

const dictTypes = [
  { label: '资产状态', type: 'asset_status' },
  { label: '领用状态', type: 'apply_status' },
  { label: '归还状态', type: 'return_status' },
  { label: '维修状态', type: 'repair_status' },
  { label: '盘点状态', type: 'check_status' },
  { label: '折旧方式', type: 'depreciation_method' }
]

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const rows = ref([])
const query = reactive({ type: 'asset_status' })
const form = reactive({ dictId: null, dictType: 'asset_status', dictLabel: '', dictValue: '', sortOrder: 1, status: 1 })

async function loadList() {
  loading.value = true
  try {
    rows.value = await dictApi.byType(query.type) || []
  } finally {
    loading.value = false
  }
}

function selectType(type) {
  query.type = type
  loadList()
}

function resetQuery() {
  query.type = 'asset_status'
  loadList()
}

function openForm(row = {}) {
  Object.assign(form, { dictId: null, dictType: query.type, dictLabel: '', dictValue: '', sortOrder: 1, status: 1 }, row)
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    form.dictId ? await dictApi.update(form.dictId, form) : await dictApi.create(form)
    ElMessage.success('保存成功')
    visible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await dictApi.remove(row.dictId || row.id)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(loadList)
</script>

<style scoped>
/* ===== Left Panel: Type Sidebar ===== */
.type-sidebar {
  border: 1px solid var(--line);
  background: var(--surface);
  display: flex;
  flex-direction: column;
  min-height: 0;
  max-height: calc(100vh - var(--topbar-height) - 100px);
}

.type-sidebar__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.012);
}

.type-sidebar__label {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.type-sidebar__body {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}

/* ---- Type Item ---- */
.type-item {
  display: grid;
  gap: 4px;
  width: 100%;
  min-height: 48px;
  padding: 10px 16px;
  border: 0;
  border-left: 3px solid transparent;
  background: transparent;
  color: var(--text);
  text-align: left;
  cursor: pointer;
  transition: background-color 150ms, border-color 150ms;
}

.type-item:hover {
  background: rgba(255, 255, 255, 0.025);
}

.type-item.is-active {
  border-left-color: var(--accent);
  background: linear-gradient(90deg, rgba(255, 61, 0, 0.12), rgba(255, 61, 0, 0.02));
}

.type-item strong {
  font-size: 14px;
  font-weight: 700;
}

.type-item__code {
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: 0.08em;
}

.type-detail {
  min-width: 0;
  min-height: 0;
}

/* ===== Responsive ===== */
@media (max-width: 900px) {
  .type-sidebar {
    max-height: 220px;
  }
}
</style>
