<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索用户名 / 姓名…"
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
            <div class="data-filter">
              <span class="data-filter__label">状态</span>
              <el-select v-model="query.status" clearable placeholder="全部状态" class="data-filter__control">
                <el-option label="启用" :value="1" />
                <el-option label="禁用" :value="0" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="loadList">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button v-if="permission.hasPerm('admin:user:create')" type="primary" @click="openForm()">新增用户</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 920px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="username" label="用户名" min-width="130">
              <template #default="{ row }"><span class="mono-text">{{ row.username }}</span></template>
            </el-table-column>
            <el-table-column prop="realName" label="姓名" min-width="120" />
            <el-table-column prop="deptName" label="部门" min-width="130" show-overflow-tooltip />
            <el-table-column prop="roleNames" label="角色" min-width="180" show-overflow-tooltip />
            <el-table-column prop="phone" label="手机号" min-width="130" />
            <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="enableStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="loginTime" label="最后登录" min-width="170" />
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
            <el-table-column label="操作" width="330" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <el-button class="data-row-action" link type="primary" @click="openDetail(row)">详情</el-button>
                  <el-button v-if="permission.hasPerm('admin:user:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
                  <ConfirmButton v-if="permission.hasPerm('admin:user:update')" class="data-row-action" title="切换状态" message="确认修改该用户状态？" @confirm="toggleStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</ConfirmButton>
                  <ConfirmButton v-if="permission.hasPerm('admin:user:reset-password')" class="data-row-action" title="重置密码" message="确认重置该用户密码为系统默认密码？" @confirm="resetPassword(row)">重置密码</ConfirmButton>
                  <ConfirmButton v-if="permission.hasPerm('admin:user:delete')" class="data-row-action data-row-action--danger" title="删除用户" message="删除会将用户禁用，确认继续？" @confirm="remove(row)">删除</ConfirmButton>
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

    <el-dialog v-model="formVisible" :title="form.userId ? '编辑用户' : '新增用户'" width="720px">
      <el-form :model="form" label-width="108px">
        <p class="meta-label">ACCOUNT</p>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="用户名"><el-input v-model="form.username" :disabled="!!form.userId" /></el-form-item></el-col>
          <el-col v-if="!form.userId" :span="12"><el-form-item label="密码"><el-input v-model="form.password" type="password" show-password /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="部门ID"><el-input-number v-model="form.deptId" :min="1" /></el-form-item></el-col>
        </el-row>
        <p class="meta-label">CONTACT / ROLE</p>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="角色ID"><el-input v-model="roleIdsText" placeholder="多个用英文逗号分隔，如 1,2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="用户详情" width="720px">
      <el-descriptions :column="2" border>
        <el-descriptions-item v-for="item in detailItems" :key="item.label" :label="item.label">{{ item.value || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { userApi } from '../../../api/admin/user'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'
import { enableStatusMap } from '../../../utils/statusMaps'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const detailVisible = ref(false)
const current = ref(null)
const roleIdsText = ref('')
const query = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const form = reactive({ userId: null, username: '', password: '', realName: '', phone: '', email: '', deptId: undefined, roleIds: [] })

const detailItems = computed(() => current.value ? Object.entries({
  用户名: current.value.username,
  姓名: current.value.realName,
  部门: current.value.deptName,
  角色: current.value.roleNames,
  手机号: current.value.phone,
  邮箱: current.value.email,
  状态: enableStatusMap[current.value.status]?.label,
  最后登录: current.value.loginTime,
  创建时间: current.value.createTime
}).map(([label, value]) => ({ label, value })) : [])

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userApi.page(query)))
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, pageSize: 10, keyword: '', status: undefined })
  loadList()
}

async function openForm(row) {
  Object.assign(form, { userId: null, username: '', password: '', realName: '', phone: '', email: '', deptId: undefined, roleIds: [] }, row || {})
  if (row) Object.assign(form, await userApi.detail(row.userId || row.id))
  roleIdsText.value = (form.roleIds || []).join(',')
  formVisible.value = true
}

async function submit() {
  saving.value = true
  try {
    const data = { ...form, roleIds: roleIdsText.value.split(',').map(item => Number(item.trim())).filter(Boolean) }
    form.userId ? await userApi.update(form.userId, data) : await userApi.create(data)
    ElMessage.success('保存成功')
    formVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function openDetail(row) {
  current.value = await userApi.detail(row.userId || row.id)
  detailVisible.value = true
}

async function toggleStatus(row) {
  await userApi.updateStatus(row.userId || row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('状态已更新')
  loadList()
}

async function resetPassword(row) {
  await userApi.resetPassword(row.userId || row.id)
  ElMessage.success('密码已重置')
}

async function remove(row) {
  await userApi.remove(row.userId || row.id)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(loadList)
</script>
