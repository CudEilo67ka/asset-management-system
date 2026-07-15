<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.roleName"
              placeholder="搜索角色名称…"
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
            <div class="data-command-group">
              <el-button type="primary" @click="loadList">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="permission.hasPerm('admin:role:create')" type="primary" @click="openForm()">新增角色</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 760px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="roleName" label="角色名称" min-width="150" />
            <el-table-column prop="roleCode" label="角色编码" min-width="170">
              <template #default="{ row }"><span class="mono-text">{{ row.roleCode }}</span></template>
            </el-table-column>
            <el-table-column prop="description" label="描述" min-width="240" show-overflow-tooltip />
            <el-table-column prop="sortOrder" label="排序" width="90" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status ?? 1" :map="enableStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
            <el-table-column label="操作" width="230" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <el-button class="data-row-action" link type="primary" @click="openDetail(row)">详情</el-button>
                  <el-button v-if="permission.hasPerm('admin:role:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
                  <ConfirmButton v-if="permission.hasPerm('admin:role:delete')" class="data-row-action data-row-action--danger" title="删除角色" message="已关联用户的角色不可删除，确认继续？" @confirm="remove(row)">删除</ConfirmButton>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="data-pagination">
          <el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" :total="page.total" layout="total, sizes, prev, pager, next, jumper" @current-change="loadList" @size-change="loadList" />
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.roleId ? '编辑角色' : '新增角色'" width="680px">
      <el-form :model="form" label-width="108px">
        <p class="meta-label">ROLE PROFILE</p>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="角色名称"><el-input v-model="form.roleName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="角色编码"><el-input v-model="form.roleCode" placeholder="ROLE_MANAGER" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item></el-col>
        </el-row>
        <p class="meta-label">PERMISSION IDS</p>
        <el-form-item label="菜单ID">
          <el-input v-model="menuIdsText" type="textarea" :rows="3" placeholder="多个菜单或按钮权限 ID 用英文逗号分隔，如 1,2,3" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="角色详情" width="680px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="角色名称">{{ current?.roleName }}</el-descriptions-item>
        <el-descriptions-item label="角色编码">{{ current?.roleCode }}</el-descriptions-item>
        <el-descriptions-item label="菜单ID">{{ (current?.menuIds || []).join(',') || '-' }}</el-descriptions-item>
        <el-descriptions-item label="排序">{{ current?.sortOrder }}</el-descriptions-item>
        <el-descriptions-item label="描述">{{ current?.description }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { roleApi } from '../../../api/admin/role'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { enableStatusMap } from '../../../utils/statusMaps'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const detailVisible = ref(false)
const current = ref(null)
const menuIdsText = ref('')
const query = reactive({ page: 1, pageSize: 10, roleName: '' })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const form = reactive({ roleId: null, roleName: '', roleCode: '', description: '', sortOrder: 1, menuIds: [] })

let searchTimer = null

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await roleApi.page(query)))
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  clearTimeout(searchTimer)
  Object.assign(query, { page: 1, pageSize: 10, roleName: '' })
  loadList()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    query.page = 1
    loadList()
  }, 300)
}

async function openForm(row) {
  Object.assign(form, { roleId: null, roleName: '', roleCode: '', description: '', sortOrder: 1, menuIds: [] }, row || {})
  if (row) Object.assign(form, await roleApi.detail(row.roleId || row.id))
  menuIdsText.value = (form.menuIds || []).join(',')
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    const data = { ...form, menuIds: menuIdsText.value.split(',').map(item => Number(item.trim())).filter(Boolean) }
    form.roleId ? await roleApi.update(form.roleId, data) : await roleApi.create(data)
    ElMessage.success('保存成功')
    visible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function openDetail(row) {
  current.value = await roleApi.detail(row.roleId || row.id)
  detailVisible.value = true
}

async function remove(row) {
  await roleApi.remove(row.roleId || row.id)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(loadList)
</script>
