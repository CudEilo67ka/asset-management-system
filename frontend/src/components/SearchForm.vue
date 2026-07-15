<template>
  <section class="search-panel" :class="{ 'search-panel--dense': dense }">
    <div v-if="!hideHeader" class="search-panel__chrome">
      <div class="search-panel__heading">
        <span class="search-panel__label">{{ meta }}</span>
        <strong class="search-panel__title">{{ title }}</strong>
      </div>
      <div v-if="$slots.actions" class="search-panel__actions">
        <slot name="actions" />
      </div>
    </div>
    <div class="search-panel__body">
      <slot />
    </div>
  </section>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: '检索条件'
  },
  meta: {
    type: String,
    default: 'FILTERS / QUERY'
  },
  dense: {
    type: Boolean,
    default: false
  },
  hideHeader: {
    type: Boolean,
    default: false
  }
})
</script>
