<template>
  <section class="stat-card" :class="{ 'stat-card--accent': accent }">
    <span class="stat-card__label">{{ label }}</span>
    <strong class="stat-card__value">{{ value }}</strong>
    <small v-if="hint" class="stat-card__hint">{{ hint }}</small>
    <small v-if="trend" class="stat-card__trend">{{ trend }}</small>
  </section>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], default: '-' },
  hint: { type: String, default: '' },
  trend: { type: String, default: '' },
  accent: { type: Boolean, default: false }
})
</script>
