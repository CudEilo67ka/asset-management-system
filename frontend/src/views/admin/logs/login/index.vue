<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.username"
              placeholder="搜索用户名…"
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
                <el-option label="成功" :value="1" />
                <el-option label="失败" :value="0" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="loadList">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end"></div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 800px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="username" label="用户名" min-width="130">
              <template #default="{ row }"><span class="mono-text">{{ row.username || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="ip" label="IP" min-width="140" />
            <el-table-column prop="location" label="地点" min-width="150" show-overflow-tooltip />
            <el-table-column prop="browser" label="浏览器" min-width="170" show-overflow-tooltip />
            <el-table-column prop="os" label="系统" min-width="160" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="logStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="message" label="消息" min-width="240" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" min-width="170" />
          </el-table>
        </div>
        <div class="data-pagination">
          <el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" :total="page.total" layout="total, sizes, prev, pager, next, jumper" @current-change="loadList" @size-change="loadList" />
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import StatusTag from '../../../../components/StatusTag.vue'
import { logApi } from '../../../../api/admin/log'
import { normalizePage } from '../../../../api/request'

const logStatusMap = {
  0: { label: '失败', type: 'danger' },
  1: { label: '成功', type: 'success' }
}

const loading = ref(false)
const query = reactive({ page: 1, pageSize: 10, username: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await logApi.login(query)))
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, pageSize: 10, username: '', status: undefined })
  loadList()
}

onMounted(loadList)
</script>
