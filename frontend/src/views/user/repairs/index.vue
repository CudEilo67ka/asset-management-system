<template>
  <section class="content-page business-page data-page user-data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索工单、资产或维修人"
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
                <el-option v-for="(item, key) in repairStatusMap" :key="key" :label="item.label" :value="Number(key)" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button type="primary" :icon="Tools" @click="openCreate">提交报修</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 900px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="repairNo" label="工单号" min-width="160">
              <template #default="{ row }"><span class="mono-text">{{ row.repairNo || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="assetName" label="报修资产" min-width="170" show-overflow-tooltip />
            <el-table-column prop="faultDesc" label="故障描述" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="repairStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="repairDesc" label="维修说明" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ row.repairDesc || '-' }}</template>
            </el-table-column>
            <el-table-column prop="repairUser" label="维修人" min-width="120">
              <template #default="{ row }">{{ row.repairUser || '-' }}</template>
            </el-table-column>
            <el-table-column prop="createTime" label="提交时间" min-width="170" />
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

    <el-dialog v-model="createVisible" title="提交报修" width="620px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="报修资产">
          <el-select
            v-model="form.assetId"
            filterable
            clearable
            placeholder="搜索并选择我的资产"
            style="width: 100%"
          >
            <el-option
              v-for="item in assetOptions"
              :key="item.assetId"
              :label="assetLabel(item)"
              :value="item.assetId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input v-model="form.faultDesc" type="textarea" :rows="4" placeholder="描述故障现象、影响范围或紧急程度" />
        </el-form-item>
        <el-form-item label="故障照片">
          <el-upload v-model:file-list="form.images" :auto-upload="false" multiple>
            <el-button>选择文件</el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">提交报修</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Tools } from '@element-plus/icons-vue'
import StatusTag from '../../../components/StatusTag.vue'
import { userRepairApi } from '../../../api/user/repair'
import { userAssetApi } from '../../../api/user/asset'
import { normalizePage } from '../../../api/request'
import { repairStatusMap } from '../../../utils/statusMaps'

const loading = ref(false)
const saving = ref(false)
const createVisible = ref(false)
const assetOptions = ref([])
const query = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const form = reactive({ assetId: undefined, faultDesc: '', images: [] })

let searchTimer = null

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userRepairApi.page(query)))
  } finally {
    loading.value = false
  }
}

async function loadAssetOptions() {
  const res = await userAssetApi.page({ page: 1, pageSize: 999, status: 2 })
  const rows = res?.records || res || []
  assetOptions.value = rows.map(row => ({ ...row, assetId: row.assetId || row.id }))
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

async function openCreate() {
  Object.assign(form, { assetId: undefined, faultDesc: '', images: [] })
  if (!assetOptions.value.length) {
    await loadAssetOptions()
  }
  createVisible.value = true
}

async function submitCreate() {
  if (!form.assetId) {
    ElMessage.warning('请选择要报修的具体资产')
    return
  }
  if (!form.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }
  saving.value = true
  try {
    await userRepairApi.create({
      assetId: form.assetId,
      faultDesc: form.faultDesc,
      images: form.images.map(file => file.raw).filter(Boolean)
    })
    ElMessage.success('报修已提交')
    createVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

function assetLabel(item) {
  return `${item.assetCode || '-'} / ${item.assetName || '-'}`
}

onMounted(() => {
  loadList()
  loadAssetOptions()
})
</script>
