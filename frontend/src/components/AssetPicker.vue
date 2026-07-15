<template>
  <div class="asset-picker">
    <aside class="asset-picker__tree">
      <div class="asset-picker__head">
        <span>资产分类</span>
        <el-button size="small" text @click="clearCategory">全部</el-button>
      </div>
      <el-input
        v-model="categoryKeyword"
        class="asset-picker__search"
        clearable
        placeholder="搜索分类名称"
      />
      <div class="asset-picker__tree-body" v-loading="categoryLoading">
        <el-tree
          :key="treeRenderKey"
          :data="filteredCategories"
          :props="{ label: 'categoryName', children: 'children' }"
          node-key="categoryId"
          highlight-current
          @node-click="selectCategory"
        />
      </div>
    </aside>

    <main class="asset-picker__main">
      <div class="asset-picker__toolbar">
        <el-input
          v-model="assetQuery.keyword"
          class="asset-picker__input"
          clearable
          placeholder="搜索资产编码/名称/品牌/型号"
          @input="debouncedLoad"
        />
        <el-select
          v-model="assetQuery.status"
          class="asset-picker__status"
          clearable
          placeholder="全部状态"
          @change="loadAssets"
        >
          <el-option
            v-for="(item, key) in assetStatusMap"
            :key="key"
            :label="item.label"
            :value="Number(key)"
          />
        </el-select>
      </div>

      <div class="asset-picker__table" v-loading="assetLoading">
        <el-table
          :data="assetPage.records"
          height="100%"
          stripe
          highlight-current-row
          @row-click="chooseAsset"
        >
          <el-table-column width="48">
            <template #default="{ row }">
              <span class="asset-picker__radio" :class="{ 'is-selected': assetIdOf(row) === modelValue }" />
            </template>
          </el-table-column>
          <el-table-column prop="assetCode" label="资产编码" min-width="140" />
          <el-table-column prop="assetName" label="资产名称" min-width="170" />
          <el-table-column prop="deptName" label="部门" min-width="120" />
          <el-table-column prop="userName" label="使用人" min-width="110" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag :value="row.status" :map="assetStatusMap" /></template>
          </el-table-column>
        </el-table>
      </div>

      <div class="asset-picker__foot">
        <span class="asset-picker__selected">{{ selectedText }}</span>
        <el-pagination
          v-model:current-page="assetQuery.page"
          v-model:page-size="assetQuery.pageSize"
          :total="assetPage.total"
          small
          layout="total, prev, pager, next"
          @current-change="loadAssets"
          @size-change="loadAssets"
        />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import StatusTag from './StatusTag.vue'
import { assetApi } from '../api/asset/asset'
import { categoryApi } from '../api/asset/category'
import { normalizePage } from '../api/request'
import { assetStatusMap } from '../utils/statusMaps'

const props = defineProps({
  modelValue: { type: Number, default: undefined },
  categoryId: { type: Number, default: undefined },
  status: { type: Number, default: undefined }
})

const emit = defineEmits(['update:modelValue', 'select'])

const categories = ref([])
const categoryKeyword = ref('')
const categoryLoading = ref(false)
const treeRenderKey = ref(0)
const assetLoading = ref(false)
const selectedAsset = ref(null)
const assetPage = reactive({ records: [], total: 0, page: 1, pageSize: 8 })
const assetQuery = reactive({
  page: 1,
  pageSize: 8,
  keyword: '',
  categoryId: undefined,
  status: undefined
})

let searchTimer = null

const filteredCategories = computed(() => {
  const keyword = categoryKeyword.value.trim().toLowerCase()
  if (!keyword) return categories.value
  return filterTree(categories.value, keyword)
})

const selectedText = computed(() => {
  if (!selectedAsset.value) return '尚未选择具体资产'
  const code = selectedAsset.value.assetCode || '-'
  const name = selectedAsset.value.assetName || '-'
  return `${code} / ${name}`
})

function filterTree(nodes, keyword) {
  return nodes.reduce((list, node) => {
    const children = node.children?.length ? filterTree(node.children, keyword) : []
    if (node.categoryName?.toLowerCase().includes(keyword) || children.length) {
      list.push({ ...node, children })
    }
    return list
  }, [])
}

function assetIdOf(row) {
  return row.assetId || row.id
}

function chooseAsset(row) {
  selectedAsset.value = row
  emit('update:modelValue', assetIdOf(row))
  emit('select', row)
}

function selectCategory(row) {
  assetQuery.categoryId = row.categoryId
  assetQuery.page = 1
  loadAssets()
}

function clearCategory() {
  assetQuery.categoryId = props.categoryId
  assetQuery.page = 1
  loadAssets()
}

async function loadCategories() {
  categoryLoading.value = true
  try {
    categories.value = await categoryApi.tree() || []
    treeRenderKey.value += 1
  } finally {
    categoryLoading.value = false
  }
}

async function loadAssets() {
  assetLoading.value = true
  try {
    const params = Object.fromEntries(
      Object.entries(assetQuery).filter(([, value]) => value !== '' && value !== undefined && value !== null)
    )
    Object.assign(assetPage, normalizePage(await assetApi.page(params)))
  } finally {
    assetLoading.value = false
  }
}

function debouncedLoad() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    assetQuery.page = 1
    loadAssets()
  }, 300)
}

watch(() => props.categoryId, (value) => {
  assetQuery.categoryId = value
  assetQuery.page = 1
  loadAssets()
})

watch(() => props.status, (value) => {
  assetQuery.status = value
  assetQuery.page = 1
  loadAssets()
})

watch(() => props.modelValue, (value) => {
  if (!value) selectedAsset.value = null
})

onMounted(async () => {
  assetQuery.categoryId = props.categoryId
  assetQuery.status = props.status
  await Promise.all([loadCategories(), loadAssets()])
})
</script>

<style scoped>
.asset-picker {
  display: grid;
  grid-template-columns: 250px minmax(0, 1fr);
  height: clamp(300px, 40vh, 380px);
  min-height: 0;
  max-height: min(380px, calc(100vh - 340px));
  width: 100%;
  flex: 0 0 auto;
  border: 1px solid var(--line);
  background: var(--bg);
  overflow: hidden;
}

.asset-picker__tree {
  min-width: 0;
  min-height: 0;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.asset-picker__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid var(--line);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.14em;
}

.asset-picker__search {
  padding: 10px;
}

.asset-picker__tree-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 4px 8px 12px;
}

.asset-picker__main {
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.asset-picker__toolbar {
  display: flex;
  gap: 10px;
  padding: 12px;
  border-bottom: 1px solid var(--line);
}

.asset-picker__input {
  max-width: 320px;
}

.asset-picker__status {
  width: 140px;
}

.asset-picker__table {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.asset-picker__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border-top: 1px solid var(--line);
}

.asset-picker__selected {
  min-width: 0;
  color: var(--muted);
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.asset-picker__radio {
  display: inline-block;
  width: 14px;
  height: 14px;
  border: 1px solid var(--line-strong);
  background: transparent;
}

.asset-picker__radio.is-selected {
  border-color: var(--accent);
  background: var(--accent);
  box-shadow: inset 0 0 0 3px var(--bg);
}

.asset-picker :deep(.el-input__wrapper),
.asset-picker :deep(.el-select__wrapper) {
  border: 1px solid var(--line) !important;
  background: var(--surface);
  box-shadow: none !important;
  border-radius: 0;
}

.asset-picker :deep(.el-input__wrapper:hover),
.asset-picker :deep(.el-select__wrapper:hover),
.asset-picker :deep(.el-input__wrapper.is-focus) {
  border-color: var(--accent) !important;
  box-shadow: none !important;
}

.asset-picker :deep(.el-tree) {
  --el-tree-bg-color: transparent;
  --el-tree-text-color: var(--text);
  --el-tree-node-hover-bg-color: rgba(255, 255, 255, 0.04);
  --el-tree-expand-icon-color: var(--muted);
  background: transparent;
  color: var(--text);
}

.asset-picker :deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: rgba(255, 61, 0, 0.12);
  color: var(--text);
}

@media (max-width: 840px) {
  .asset-picker {
    grid-template-columns: 1fr;
    height: auto;
    max-height: calc(100vh - 160px);
  }

  .asset-picker__tree {
    max-height: 220px;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }
}
</style>
