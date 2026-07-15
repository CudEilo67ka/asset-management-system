<template>
  <span class="status-tag" :class="className">{{ label }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  value: { type: [String, Number], required: true },
  map: { type: Object, default: () => ({}) }
})

const current = computed(() => props.map[props.value] || { label: String(props.value), type: 'info' })
const label = computed(() => current.value.label)
const className = computed(() => `status-tag--${current.value.type || 'info'}`)
</script>
