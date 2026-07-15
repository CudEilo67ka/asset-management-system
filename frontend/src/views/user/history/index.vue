<template>
  <section class="content-page business-page data-page user-data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索单号、资产或分类"
              clearable
              class="data-search"
              @input="onQuickSearch"
              @clear="applyQuery"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <div class="data-filter">
              <span class="data-filter__label">类型</span>
              <el-select v-model="query.applyType" clearable placeholder="全部类型" class="data-filter__control">
                <el-option label="申领" value="apply" />
                <el-option label="归还" value="return" />
                <el-option label="报修" value="repair" />
              </el-select>
            </div>
            <div class="data-filter">
              <span class="data-filter__label">状态</span>
              <el-select v-model="query.status" clearable placeholder="全部状态" class="data-filter__control">
                <el-option v-for="item in activeStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button type="primary" :icon="RefreshRight" @click="loadList">刷新</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 940px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="type" label="类型" width="110">
              <template #default="{ row }">
                <span class="type-chip">{{ typeLabel(recordType(row)) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="单号" min-width="160">
              <template #default="{ row }">
                <span class="mono-text">{{ recordNo(row) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="资产/分类" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ row.assetName || row.categoryName || row.title || '-' }}</template>
            </el-table-column>
            <el-table-column label="原因/说明" min-width="280" show-overflow-tooltip>
              <template #default="{ row }">{{ row.reason || row.faultDesc || row.remark || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <StatusTag :value="Number(row.status)" :map="statusMapByType(recordType(row))" />
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="170" />
            <el-table-column prop="updateTime" label="更新时间" min-width="170">
              <template #default="{ row }">{{ row.updateTime || '-' }}</template>
            </el-table-column>
          </el-table>
        </div>

        <div class="data-pagination">
          <el-pagination
            v-model:current-page="query.page"
            v-model:page-size="query.pageSize"
            :total="page.total"
            layout="total, sizes, prev, pager, next, jumper"
            @current-change="loadList"
            @size-change="loadList"
          />
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import StatusTag from '../../../components/StatusTag.vue'
import { userHistoryApi } from '../../../api/user/history'
import { normalizePage } from '../../../api/request'
import { applyStatusMap, repairStatusMap, returnStatusMap } from '../../../utils/statusMaps'

const loading = ref(false)
const query = reactive({ page: 1, pageSize: 10, keyword: '', applyType: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })

let searchTimer = null

const statusOptionsByType = {
  apply: mapToOptions(applyStatusMap),
  return: mapToOptions(returnStatusMap),
  repair: mapToOptions(repairStatusMap)
}

const activeStatusOptions = computed(() => {
  if (query.applyType) return statusOptionsByType[query.applyType] || []
  return [
    { label: '待审批/待确认/待受理', value: 1 },
    { label: '已分配/已确认/维修中', value: 2 },
    { label: '已驳回/已完成', value: 3 },
    { label: '已撤销/已关闭', value: 4 }
  ]
})

watch(() => query.applyType, () => {
  query.status = undefined
})

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userHistoryApi.page(query)))
  } finally {
    loading.value = false
  }
}

function applyQuery() {
  clearTimeout(searchTimer)
  query.page = 1
  loadList()
}

function resetQuery() {
  clearTimeout(searchTimer)
  Object.assign(query, { page: 1, pageSize: 10, keyword: '', applyType: '', status: undefined })
  loadList()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(applyQuery, 300)
}

function recordType(row) {
  return row.type || row.applyType || ''
}

function recordNo(row) {
  return row.no || row.applyNo || row.returnNo || row.repairNo || '-'
}

function typeLabel(type) {
  return { apply: '申领', return: '归还', repair: '报修' }[type] || type || '-'
}

function statusMapByType(type) {
  return { apply: applyStatusMap, return: returnStatusMap, repair: repairStatusMap }[type] || applyStatusMap
}

function mapToOptions(map) {
  return Object.entries(map).map(([value, item]) => ({ value: Number(value), label: item.label }))
}

onMounted(loadList)
</script>

<style scoped>
.type-chip {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 8px;
  border: 1px solid var(--line);
  color: var(--muted);
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 800;
}
</style>
