<template>
  <section class="content-page business-page data-page user-data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.assetName"
              placeholder="搜索资产名称"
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
                <el-option v-for="(item, key) in assetStatusMap" :key="key" :label="item.label" :value="Number(key)" />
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

        <div class="data-table-scroll" style="--data-table-min-width: 920px">
          <el-table :data="page.records" stripe height="100%" @row-dblclick="openDetail">
            <el-table-column prop="assetCode" label="资产编码" min-width="150">
              <template #default="{ row }"><span class="mono-text">{{ row.assetCode || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="assetName" label="资产名称" min-width="180" show-overflow-tooltip />
            <el-table-column prop="categoryName" label="分类" min-width="120" show-overflow-tooltip />
            <el-table-column prop="brand" label="品牌" min-width="100">
              <template #default="{ row }">{{ row.brand || '-' }}</template>
            </el-table-column>
            <el-table-column prop="model" label="型号" min-width="120">
              <template #default="{ row }">{{ row.model || row.spec || '-' }}</template>
            </el-table-column>
            <el-table-column prop="location" label="位置" min-width="150" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="assetStatusMap" /></template>
            </el-table-column>
            <el-table-column label="操作" width="220" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <el-button class="data-row-action" link type="primary" @click="openDetail(row)">详情</el-button>
                  <el-button v-if="row.status === 2" class="data-row-action data-row-action--primary" link type="primary" @click="openReturn(row)">归还</el-button>
                  <el-button v-if="row.status === 2" class="data-row-action data-row-action--primary" link type="primary" @click="openRepair(row)">报修</el-button>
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

    <el-dialog v-model="detailVisible" title="资产详情" width="680px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="资产编码">{{ current?.assetCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="资产名称">{{ current?.assetName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ current?.categoryName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <StatusTag v-if="current" :value="current.status" :map="assetStatusMap" />
        </el-descriptions-item>
        <el-descriptions-item label="品牌">{{ current?.brand || '-' }}</el-descriptions-item>
        <el-descriptions-item label="型号">{{ current?.model || current?.spec || '-' }}</el-descriptions-item>
        <el-descriptions-item label="使用位置" :span="2">{{ current?.location || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ current?.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="returnVisible" title="发起归还" width="520px">
      <el-form :model="returnForm" label-width="96px">
        <el-form-item label="归还资产">
          <span class="dialog-asset-name">{{ current?.assetName || '-' }}</span>
        </el-form-item>
        <el-form-item label="归还原因">
          <el-input v-model="returnForm.reason" type="textarea" :rows="4" placeholder="说明归还原因，便于资产管理员确认" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReturn">提交归还</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="repairVisible" title="提交报修" width="560px">
      <el-form :model="repairForm" label-width="96px">
        <el-form-item label="报修资产">
          <span class="dialog-asset-name">{{ current?.assetName || '-' }}</span>
        </el-form-item>
        <el-form-item label="故障描述">
          <el-input v-model="repairForm.faultDesc" type="textarea" :rows="4" placeholder="描述故障现象、影响范围或紧急程度" />
        </el-form-item>
        <el-form-item label="故障照片">
          <el-upload v-model:file-list="repairForm.images" :auto-upload="false" multiple>
            <el-button>选择文件</el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="repairVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRepair">提交报修</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import StatusTag from '../../../components/StatusTag.vue'
import { userAssetApi } from '../../../api/user/asset'
import { userRepairApi } from '../../../api/user/repair'
import { normalizePage } from '../../../api/request'
import { assetStatusMap } from '../../../utils/statusMaps'

const loading = ref(false)
const saving = ref(false)
const detailVisible = ref(false)
const returnVisible = ref(false)
const repairVisible = ref(false)
const current = ref(null)
const query = reactive({ page: 1, pageSize: 10, assetName: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const returnForm = reactive({ reason: '' })
const repairForm = reactive({ faultDesc: '', images: [] })

let searchTimer = null

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userAssetApi.page(query)))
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
  Object.assign(query, { page: 1, pageSize: 10, assetName: '', status: undefined })
  loadList()
}

function onQuickSearch() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(applyQuery, 300)
}

async function openDetail(row) {
  current.value = await userAssetApi.detail(row.assetId || row.id).catch(() => row)
  detailVisible.value = true
}

function openReturn(row) {
  current.value = row
  returnForm.reason = ''
  returnVisible.value = true
}

async function submitReturn() {
  if (!returnForm.reason.trim()) {
    ElMessage.warning('请填写归还原因')
    return
  }
  saving.value = true
  try {
    await userAssetApi.createReturn(current.value.assetId || current.value.id, returnForm)
    ElMessage.success('归还申请已提交')
    returnVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

function openRepair(row) {
  current.value = row
  Object.assign(repairForm, { faultDesc: '', images: [] })
  repairVisible.value = true
}

async function submitRepair() {
  if (!repairForm.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }
  saving.value = true
  try {
    await userRepairApi.create({
      assetId: current.value.assetId || current.value.id,
      faultDesc: repairForm.faultDesc,
      images: repairForm.images.map(file => file.raw).filter(Boolean)
    })
    ElMessage.success('报修已提交')
    repairVisible.value = false
  } finally {
    saving.value = false
  }
}

onMounted(loadList)
</script>

<style scoped>
.dialog-asset-name {
  color: var(--text);
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 800;
}
</style>
