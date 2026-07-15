<template>
  <section class="content-page business-page">
    <SearchForm><el-form :model="query" inline><el-form-item label="状态"><el-select v-model="query.status" clearable placeholder="全部" style="width:150px"><el-option v-for="(item,key) in applyStatusMap" :key="key" :label="item.label" :value="Number(key)" /></el-select></el-form-item><el-form-item><el-button type="primary" @click="loadList">查询</el-button><el-button @click="resetQuery">重置</el-button></el-form-item></el-form></SearchForm>
    <DataTable v-loading="loading">
      <el-table :data="page.records" stripe>
        <el-table-column prop="applyNo" label="申领单号" min-width="150" />
        <el-table-column prop="categoryName" label="申领分类" min-width="130" />
        <el-table-column prop="applyCount" label="数量" width="80" />
        <el-table-column prop="applyUserName" label="申请人" min-width="120" />
        <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="110"><template #default="{ row }"><StatusTag :value="row.status" :map="applyStatusMap" /></template></el-table-column>
        <el-table-column prop="createTime" label="申请时间" min-width="170" />
        <el-table-column label="操作" width="190" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openDetail(row)">详情</el-button><el-button v-if="permission.hasPerm('asset:apply:approve') && row.status === 1" link type="primary" @click="openApprove(row, 2)">通过</el-button><el-button v-if="permission.hasPerm('asset:apply:approve') && row.status === 1" link type="danger" @click="openApprove(row, 3)">驳回</el-button></template></el-table-column>
      </el-table>
      <template #pagination><el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" :total="page.total" layout="total, sizes, prev, pager, next" @current-change="loadList" @size-change="loadList" /></template>
    </DataTable>
    <el-dialog v-model="approveVisible" :title="approveForm.status === 2 ? '通过申领' : '驳回申领'" width="520px"><el-form :model="approveForm" label-width="100px"><el-form-item v-if="approveForm.status === 2" label="资产ID"><el-input-number v-model="approveForm.assetId" :min="1" /></el-form-item><el-form-item label="审批意见"><el-input v-model="approveForm.approveComment" type="textarea" /></el-form-item></el-form><template #footer><el-button @click="approveVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitApprove">提交</el-button></template></el-dialog>
    <el-dialog v-model="detailVisible" title="申领详情" width="640px"><el-descriptions :column="2" border><el-descriptions-item label="单号">{{ current?.applyNo || '-' }}</el-descriptions-item><el-descriptions-item label="申请人">{{ current?.applyUserName || '-' }}</el-descriptions-item><el-descriptions-item label="分类">{{ current?.categoryName || current?.categoryId || '-' }}</el-descriptions-item><el-descriptions-item label="数量">{{ current?.applyCount || '-' }}</el-descriptions-item><el-descriptions-item label="状态"><StatusTag v-if="current" :value="current.status" :map="applyStatusMap" /></el-descriptions-item><el-descriptions-item label="意见">{{ current?.approveComment || '-' }}</el-descriptions-item><el-descriptions-item label="原因" :span="2">{{ current?.reason || '-' }}</el-descriptions-item></el-descriptions></el-dialog>
  </section>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'; import SearchForm from '../../../components/SearchForm.vue'; import DataTable from '../../../components/DataTable.vue'; import StatusTag from '../../../components/StatusTag.vue'
import { applyApi } from '../../../api/asset/apply'; import { normalizePage } from '../../../api/request'; import { usePermissionStore } from '../../../stores/permission'; import { applyStatusMap } from '../../../utils/statusMaps'
const permission = usePermissionStore(); const loading = ref(false); const saving = ref(false); const approveVisible = ref(false); const detailVisible = ref(false); const current = ref(null)
const query = reactive({ page: 1, pageSize: 10, status: undefined }); const page = reactive({ records: [], total: 0, page: 1, pageSize: 10 }); const approveForm = reactive({ status: 2, approveComment: '', assetId: undefined })
async function loadList(){ loading.value=true; try{ Object.assign(page, normalizePage(await applyApi.page(query))) } finally{ loading.value=false } }
function resetQuery(){ Object.assign(query,{ page:1,pageSize:10,status:undefined }); loadList() }
function openDetail(row){ current.value=row; detailVisible.value=true }
function openApprove(row,status){ current.value=row; Object.assign(approveForm,{ status, approveComment: status===2?'同意分配':'不符合申领条件', assetId: undefined }); approveVisible.value=true }
async function submitApprove(){ saving.value=true; try{ const data={ status: approveForm.status, approveComment: approveForm.approveComment }; if(approveForm.status===2) data.assetId=approveForm.assetId; await applyApi.approve(current.value.applyId || current.value.id, data); ElMessage.success('审批完成'); approveVisible.value=false; loadList() } finally{ saving.value=false } }
onMounted(loadList)
</script>
