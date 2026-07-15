<template>
  <div class="import-export">
    <el-button v-if="canImport" @click="handleUnavailable('导入')">导入数据</el-button>
    <el-button v-if="canExport" type="primary" @click="handleUnavailable('导出')">导出数据</el-button>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'

defineProps({ canImport: { type: Boolean, default: false }, canExport: { type: Boolean, default: false } })
const emit = defineEmits(['import', 'export'])

function handleUnavailable(type) {
  ElMessage.warning(`${type}接口当前 V1.0 返回 501，后端暂未实现`)
  emit(type === '导入' ? 'import' : 'export')
}
</script>
