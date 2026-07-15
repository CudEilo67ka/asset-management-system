<template>
  <div class="shell shell--asset">
    <SidebarNav
      :menus="assetMenus"
      :collapsed="appStore.sidebarCollapsed"
      portal="ASSET"
      section-label="SYSTEM"
      :user-label="userLabel"
      :user-initial="userInitial"
      @logout="logout"
    />
    <main class="shell-main">
      <header class="topbar">
        <div class="topbar__left">
          <el-button text @click="appStore.toggleSidebar">菜单</el-button>
          <span class="topbar__crumb">ASSET MANAGEMENT / {{ routeContext }}</span>
        </div>
        <div class="topbar__right">
          <div class="topbar__actions">
            <button class="topbar__icon-btn" type="button" title="通知" aria-label="通知">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 7h18s-3 0-3-7" />
                <path d="M13.73 21a2 2 0 0 1-3.46 0" />
              </svg>
              <span class="topbar__badge"></span>
            </button>
          </div>
        </div>
      </header>
      <div class="shell-content"><router-view /></div>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SidebarNav from '../components/SidebarNav.vue'
import { assetMenus } from '../router/routes'
import { useAppStore } from '../stores/app'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()
const userLabel = computed(() => authStore.user?.username || 'ASSET')
const userInitial = computed(() => userLabel.value.slice(0, 2).toUpperCase())
const routeContext = computed(() => {
  const matched = assetMenus.find((item) => route.path.startsWith(item.path))
  return matched?.title || route.meta?.title || '资产管理'
})
function logout() { authStore.logout(); router.replace('/login') }
</script>
