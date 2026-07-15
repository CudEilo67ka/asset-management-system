<template>
  <section class="content-page business-page data-page user-data-page">
    <div class="data-card">
      <div class="data-card__body" v-loading="loading">
        <div class="data-toolbar">
          <div class="data-toolbar__start">
            <el-input
              v-model="query.keyword"
              placeholder="搜索单号、分类或资产"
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
                <el-option v-for="(item, key) in applyStatusMap" :key="key" :label="item.label" :value="Number(key)" />
              </el-select>
            </div>
            <div class="data-command-group">
              <el-button type="primary" @click="applyQuery">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </div>
          </div>
          <div class="data-toolbar__end">
            <el-button type="primary" :icon="DocumentAdd" @click="openCreate">发起申领</el-button>
          </div>
        </div>

        <div class="data-table-scroll" style="--data-table-min-width: 860px">
          <el-table :data="page.records" stripe height="100%">
            <el-table-column prop="applyNo" label="申领单号" min-width="160">
              <template #default="{ row }"><span class="mono-text">{{ row.applyNo || '-' }}</span></template>
            </el-table-column>
            <el-table-column prop="categoryName" label="申领分类" min-width="140" show-overflow-tooltip />
            <el-table-column prop="applyCount" label="数量" width="90" />
            <el-table-column prop="reason" label="申领原因" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><StatusTag :value="row.status" :map="applyStatusMap" /></template>
            </el-table-column>
            <el-table-column prop="createTime" label="申请时间" min-width="170" />
            <el-table-column label="操作" width="120" fixed="right" class-name="data-action-column">
              <template #default="{ row }">
                <div class="data-row-actions">
                  <ConfirmButton
                    v-if="row.status === 1"
                    class="data-row-action data-row-action--danger"
                    title="撤销申领"
                    message="确认撤销该申领？"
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

    <el-dialog v-model="createVisible" title="发起申领" width="560px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="资产分类">
          <el-select v-model="form.categoryId" filterable placeholder="选择需要申领的资产分类" style="width: 100%">
            <el-option
              v-for="item in categoryOptions"
              :key="item.categoryId"
              :label="item.categoryName"
              :value="item.categoryId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="申领数量">
          <el-input-number v-model="form.applyCount" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="申领原因">
          <el-input v-model="form.reason" type="textarea" :rows="4" placeholder="说明用途、使用场景或紧急程度" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">提交申领</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { DocumentAdd, Search } from '@element-plus/icons-vue'
import StatusTag from '../../../components/StatusTag.vue'
import ConfirmButton from '../../../components/ConfirmButton.vue'
import { userApplyApi } from '../../../api/user/apply'
import { categoryApi } from '../../../api/asset/category'
import { normalizePage } from '../../../api/request'
import { applyStatusMap } from '../../../utils/statusMaps'

const loading = ref(false)
const saving = ref(false)
const createVisible = ref(false)
const categoryOptions = ref([])
const query = reactive({ page: 1, pageSize: 10, keyword: '', status: undefined })
const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 })
const form = reactive({ categoryId: undefined, applyCount: 1, reason: '' })

let searchTimer = null

async function loadList() {
  loading.value = true
  try {
    Object.assign(page, normalizePage(await userApplyApi.page(query)))
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    const tree = (await categoryApi.tree()) || []
    categoryOptions.value = flattenCategories(tree)
  } catch (_) {
    categoryOptions.value = []
  }
}

function flattenCategories(nodes, out = []) {
  for (const node of nodes) {
    out.push({ categoryId: node.categoryId, categoryName: node.categoryName })
    if (node.children?.length) flattenCategories(node.children, out)
  }
  return out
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

function openCreate() {
  Object.assign(form, { categoryId: categoryOptions.value[0]?.categoryId, applyCount: 1, reason: '' })
  createVisible.value = true
}

async function submitCreate() {
  if (!form.categoryId) {
    ElMessage.warning('请选择资产分类')
    return
  }
  if (!form.reason.trim()) {
    ElMessage.warning('请填写申领原因')
    return
  }
  saving.value = true
  try {
    await userApplyApi.create(form)
    ElMessage.success('申领已提交')
    createVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function cancel(row) {
  await userApplyApi.cancel(row.applyId || row.id)
  ElMessage.success('已撤销')
  loadList()
}

onMounted(() => {
  loadList()
  loadCategories()
})
</script>
