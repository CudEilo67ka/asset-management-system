<template>
  <aside class="sidebar" :class="{ collapsed }">
    <div class="sidebar__brand">
      <span class="sidebar__brand-full">AMS<span>.</span>{{ portal }}</span>
      <span class="sidebar__brand-short">A<span>.</span></span>
    </div>

    <nav class="sidebar__nav">
      <p class="sidebar__label">{{ sectionLabel }}</p>
      <router-link v-for="item in visibleMenus" :key="item.path" :to="item.path" class="sidebar__link" :title="item.title">
        <div class="sidebar__icon" aria-hidden="true">
          <component :is="resolveIcon(item.icon)" />
        </div>
        <span class="sidebar__text">{{ item.title }}</span>
      </router-link>
    </nav>

    <footer class="sidebar__footer">
      <div class="sidebar__user">
        <div class="sidebar__avatar">{{ userInitial }}</div>
        <div class="sidebar__status">
          <div>{{ userLabel }}</div>
          <div><span class="status-dot"></span>Online</div>
        </div>
        <button class="sidebar__logout" type="button" title="退出登录" aria-label="退出登录" @click="$emit('logout')">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
            <path d="M16 17l5-5-5-5" />
            <path d="M21 12H9" />
          </svg>
        </button>
      </div>
    </footer>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import {
  Avatar,
  Box,
  Clock,
  Collection,
  DataAnalysis,
  DocumentChecked,
  Folder,
  Key,
  Management,
  Memo,
  OfficeBuilding,
  Operation,
  PieChart,
  Platform,
  RefreshLeft,
  Setting,
  Suitcase,
  Tools,
  UserFilled
} from '@element-plus/icons-vue'
import { usePermissionStore } from '../stores/permission'

const props = defineProps({
  menus: { type: Array, default: () => [] },
  collapsed: { type: Boolean, default: false },
  portal: { type: String, default: 'ADMIN' },
  sectionLabel: { type: String, default: 'Management' },
  userLabel: { type: String, default: 'ADMINISTRATOR' },
  userInitial: { type: String, default: 'AD' }
})
defineEmits(['logout'])

const permissionStore = usePermissionStore()
const visibleMenus = computed(() => props.menus.filter((item) => !item.perm || permissionStore.hasPerm(item.perm)))

const menuIcons = {
  dashboard: DataAnalysis,
  users: UserFilled,
  roles: Avatar,
  menus: Key,
  depts: OfficeBuilding,
  dicts: Collection,
  configs: Setting,
  operationLogs: Operation,
  loginLogs: Clock,
  assetDashboard: Platform,
  assetLedger: Suitcase,
  assetFlows: RefreshLeft,
  assetMaintenance: Tools,
  inventoryFinance: PieChart,
  assetCategories: Folder,
  userDashboard: DataAnalysis,
  myAssets: Box,
  applies: DocumentChecked,
  returns: RefreshLeft,
  repairs: Tools,
  history: Memo
}

function resolveIcon(icon) {
  return menuIcons[icon] || Management
}
</script>
