<template>
  <section class="content-page business-page data-page user-data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索单号或资产"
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
              <span class="data-filter__label">状态</span>
              <el-select v-model="query.status" clearable placeholder="全部状态" class="data-filter__control">
                <el-option v-for="(item, key) in returnStatusMap" :key="key" :label="item.label" :value="Number(key)" />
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

        <div class="data-table-scroll" style="--data-table-min-width: 880px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="returnNo" label="归还单号" min-width="160">
              <template #default="{ row }"><span class="mono-text">{{ row.returnNo || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="assetName" label="归还资产" min-width="170" show-overflow-tooltip />
            <el-table-column prop="reason" label="归还原因" min-width="240" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="returnStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="confirmComment" label="确认意见" min-width="190" show-overflow-tooltip>
              <template #default="{ row }">{{ row.confirmComment || '-' }}</template>
            </el-table-column>
            <el-table-column prop="createTime" label="申请时间" min-width="170" />
            <el-table-column prop="confirmTime" label="确认时间" min-width="170">
              <template #default="{ row }">{{ row.confirmTime || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <ConfirmButton
                    v-if="row.status === 1"
                    class="data-row-action data-row-action--danger"
                    title="撤销归还"
                    message="确认撤销该归还申请？"
                    @confirm="cancel(row)"
                  >撤销</ConfirmButton>
                </div>
              </template>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { userReturnApi } from '../../../api/user/return'
import { normalizePage } from '../../../api/request'
import { returnStatusMap } from '../../../utils/statusMaps'

const loading = ref(false)
const query = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })

let searchTimer = null

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userReturnApi.page(query)))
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
  Object.assign(query, { page: 1, pageSize: 10, keyword: '', status: undefined })
  loadList()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(applyQuery, 300)
}

async function cancel(row) {
  await userReturnApi.cancel(row.returnId || row.id)
  ElMessage.success('已撤销')
  loadList()
}

onMounted(loadList)
</script>
