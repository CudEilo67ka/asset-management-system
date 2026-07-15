<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="searchText"
              placeholder="搜索部门名称…"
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
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="permission.hasPerm('admin:dept:create')" type="primary" @click="openForm()">新增顶级部门</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 640px">
          <el-table :data="filteredRows" row-key="deptId" stripe :default-expand-all="!!searchText" height="100%">
            <el-table-column prop="deptName" label="部门名称" min-width="190" />
            <el-table-column prop="deptCode" label="部门编码" min-width="160">
              <template #default="{ row }"><span class="mono-text">{{ row.deptCode }}</span></template>
            </el-table-column>
            <el-table-column prop="parentId" label="上级ID" width="110" />
            <el-table-column prop="sortOrder" label="排序" width="90" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status ?? 1" :map="enableStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
            <el-table-column label="操作" width="260" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <el-button v-if="permission.hasPerm('admin:dept:create')" class="data-row-action" link type="primary" @click="openForm({ parentId: row.deptId })">新增下级</el-button>
                  <el-button v-if="permission.hasPerm('admin:dept:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
                  <ConfirmButton v-if="permission.hasPerm('admin:dept:delete')" class="data-row-action data-row-action--danger" title="删除部门" message="存在子部门或关联用户时不可删除，确认继续？" @confirm="remove(row)">删除</ConfirmButton>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.deptId ? '编辑部门' : '新增部门'" width="600px">
      <el-form :model="form" label-width="108px">
        <p class="meta-label">ORGANIZATION NODE</p>
        <el-form-item label="上级ID"><el-input-number v-model="form.parentId" :min="0" /></el-form-item>
        <el-form-item label="部门名称"><el-input v-model="form.deptName" /></el-form-item>
        <el-form-item label="部门编码"><el-input v-model="form.deptCode" placeholder="OPS" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { deptApi } from '../../../api/admin/dept'
import { usePermissionStore } from '../../../stores/permission'
import { enableStatusMap } from '../../../utils/statusMaps'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const rows = ref([])
const searchText = ref('')
const form = reactive({ deptId: null, parentId: 0, deptName: '', deptCode: '', sortOrder: 1 })

/* ---- Tree filtering ---- */
const filteredRows = computed(() => {
  if (!searchText.value.trim()) return rows.value
  const kw = searchText.value.trim().toLowerCase()
  return filterTree(rows.value, kw)
})

function filterTree(nodes, kw) {
  const result = []
  for (const n of nodes) {
    const nameMatch = n.deptName.toLowerCase().includes(kw)
    const filteredChildren = n.children && n.children.length ? filterTree(n.children, kw) : []
    if (nameMatch || filteredChildren.length) {
      result.push({ ...n, children: filteredChildren.length ? filteredChildren : n.children })
    }
  }
  return result
}

async function loadList() {
  loading.value = true
  try {
    rows.value = await deptApi.tree() || []
  } finally {
    loading.value = false
  }
}

function openForm(row = {}) {
  Object.assign(form, { deptId: null, parentId: 0, deptName: '', deptCode: '', sortOrder: 1 }, row)
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    const data = { parentId: form.parentId, deptName: form.deptName, deptCode: form.deptCode, sortOrder: form.sortOrder }
    form.deptId ? await deptApi.update(form.deptId, data) : await deptApi.create(data)
    ElMessage.success('保存成功')
    visible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await deptApi.remove(row.deptId || row.id)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(loadList)
</script>
