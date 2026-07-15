<template>
  <section class="content-page business-page data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索用户名 / 操作…"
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
          <div class="data-toolbar__end"></div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 800px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="username" label="用户" min-width="120">
              <template #default="{ row }"><span class="mono-text">{{ row.username || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="operation" label="操作" min-width="150" show-overflow-tooltip />
            <el-table-column prop="method" label="方法" min-width="220" show-overflow-tooltip>
              <template #default="{ row }"><span class="mono-text">{{ row.method || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="requestUri" label="URI" min-width="240" show-overflow-tooltip>
              <template #default="{ row }"><span class="mono-text">{{ row.requestUri || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="ip" label="IP" min-width="130" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="logStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="costTime" label="耗时ms" width="110" />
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
const query = reactive({ page: 1, pageSize: 10, keyword: '' })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await logApi.operation(query)))
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { page: 1, pageSize: 10, keyword: '' })
  loadList()
}

onMounted(loadList)
</script>
