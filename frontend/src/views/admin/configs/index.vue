<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.configKey"
              placeholder="搜索配置键…"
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
            <el-button v-if="permission.hasPerm('admin:data:backup')" @click="notReady">数据备份</el-button>
            <el-button v-if="permission.hasPerm('admin:data:export')" @click="notReady">数据导出</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 760px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="configKey" label="配置键" min-width="210">
              <template #default="{ row }"><span class="mono-text">{{ row.configKey }}</span></template>
            </el-table-column>
            <el-table-column prop="configValue" label="配置值" min-width="240" show-overflow-tooltip />
            <el-table-column prop="description" label="说明" min-width="260" show-overflow-tooltip />
            <el-table-column prop="updateTime" label="更新时间" min-width="170" />
            <el-table-column label="操作" width="120" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <el-button v-if="permission.hasPerm('admin:config:update')" class="data-row-action" link type="primary" @click="openForm(row)">编辑</el-button>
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

    <el-dialog v-model="visible" title="编辑配置" width="580px">
      <el-form :model="form" label-width="100px">
        <p class="meta-label">SYSTEM CONFIG</p>
        <el-form-item label="配置键"><el-input v-model="form.configKey" disabled /></el-form-item>
        <el-form-item label="配置值"><el-input v-model="form.configValue" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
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
import { configApi } from '../../../api/admin/config'
import { normalizePage } from '../../../api/request'
import { usePermissionStore } from '../../../stores/permission'

const permission = usePermissionStore()
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const query = reactive({ page: 1, pageSize: 10, configKey: '' })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const form = reactive({ configId: null, configKey: '', configValue: '', description: '' })

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await configApi.page(query)))
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, pageSize: 10, configKey: '' })
  loadList()
}

function openForm(row) {
  Object.assign(form, row)
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    await configApi.update(form.configId || form.id, form)
    ElMessage.success('保存成功')
    visible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

function notReady() {
  ElMessage.warning('数据备份/导出接口当前 V1.0 返回 501，前端暂不启用真实操作')
}

onMounted(loadList)
</script>
