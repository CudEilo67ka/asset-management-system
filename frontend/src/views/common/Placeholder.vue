<template>
  <section class="content-page">
    <div class="module-card">
      <p>当前页面：{{ title }}</p>
      <p>权限标识：{{ route.meta.perm || '登录可访问' }}</p>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => route.meta.title || '功能模块')
</script>
