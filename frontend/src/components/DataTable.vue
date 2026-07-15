<template>
  <section class="table-panel">
    <div class="table-panel__body">
      <slot />
    </div>
    <div v-if="$slots.pagination" class="table-pagination"><slot name="pagination" /></div>
  </section>
</template>
