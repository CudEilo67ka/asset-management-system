<template>
  <el-button :type="type" :disabled="disabled" @click="confirm"><slot /></el-button>
</template>

<script setup>
import { ElMessageBox } from 'element-plus'

const props = defineProps({
  title: { type: String, default: '确认操作' },
  message: { type: String, default: '确认执行该操作？' },
  type: { type: String, default: 'danger' },
  disabled: { type: Boolean, default: false }
})
const emit = defineEmits(['confirm'])

async function confirm() {
  await ElMessageBox.confirm(props.message, props.title, { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消', closeOnClickModal: false })
  emit('confirm')
}
</script>
