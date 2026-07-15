<template>
  <div class="empty-state">
    <div class="empty-state__mark">∅</div>
    <p>{{ description }}</p>
  </div>
</template>

<script setup>
defineProps({ description: { type: String, default: '暂无数据' } })
</script>

<style scoped>
.empty-state {
  display: grid;
  place-items: center;
  gap: 12px;
  padding: 48px 16px;
  color: var(--subtle);
  text-align: center;
}
.empty-state__mark {
  color: var(--accent);
  font-family: var(--font-display);
  font-size: 54px;
  line-height: 1;
  letter-spacing: -0.08em;
}
.empty-state p { margin: 0; }
</style>
