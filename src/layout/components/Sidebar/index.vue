<template>
  <div :class="{ 'has-logo': showLogo }" class="sidebar-container">
    <logo v-if="showLogo" :collapse="isCollapse" />
    <el-scrollbar wrap-class="scrollbar-wrapper">
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :background-color="getMenuBackground"
        :text-color="getMenuTextColor"
        :unique-opened="true"
        :active-text-color="theme"
        :collapse-transition="false"
        mode="vertical"
        :class="sideTheme"
      >
        <sidebar-item
          v-for="(route, index) in sidebarRouters"
          :key="route.path + index"
          :item="route"
          :base-path="route.path"
        />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup>
import Logo from './Logo'
import SidebarItem from './SidebarItem'
import variables from '@/assets/styles/variables.module.scss'
import useAppStore from '@/store/modules/app'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

const route = useRoute()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

const sidebarRouters = computed(() => permissionStore.sidebarRouters)
const showLogo = computed(() => settingsStore.sidebarLogo)
const sideTheme = computed(() => settingsStore.sideTheme)
const theme = computed(() => settingsStore.theme)
const isCollapse = computed(() => !appStore.sidebar.opened)

// 获取菜单背景色
const getMenuBackground = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-bg)'
  }
  return sideTheme.value === 'theme-dark' ? variables.menuBg : variables.menuLightBg
})

// 获取菜单文字颜色
const getMenuTextColor = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-text)'
  }
  return sideTheme.value === 'theme-dark' ? variables.menuText : variables.menuLightText
})

const activeMenu = computed(() => {
  const { meta, path } = route
  if (meta.activeMenu) {
    return meta.activeMenu
  }
  return path
})
</script>

<style lang="scss" scoped>
.sidebar-container {
  position: fixed;
  left: 24px;
  top: 24px;
  bottom: 24px;
  width: 220px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 32px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.04);
  z-index: 20;
  overflow: hidden;

  html.dark & {
    background: rgba(15, 23, 42, 0.8);
    border: 1px solid rgba(51, 65, 85, 0.6);
    box-shadow: 0 8px 30px rgba(0, 0, 0, 0.3);
  }

  .scrollbar-wrapper {
    background: transparent;
  }

  .el-menu {
    border: none;
    height: 100%;
    width: 100% !important;
    background: transparent;

    :deep(.el-menu-item), :deep(.el-sub-menu__title) {
      border-radius: 20px;
      margin: 6px 20px;
      transition: all 0.3s ease;

      &:hover {
        background-color: #ffffff !important;
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1), 0 2px 6px rgba(0, 0, 0, 0.06);
        transform: translateY(-2px);
      }

      html.dark & {
        &:hover {
          background-color: rgba(30, 41, 59, 0.8) !important;
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3), 0 2px 6px rgba(0, 0, 0, 0.2);
        }
      }
    }

    :deep(.el-menu-item) {
      color: v-bind(getMenuTextColor);

      &.is-active {
        color: #8B5CF6;
        background-color: rgba(139, 92, 246, 0.1) !important;
        font-weight: 600;
      }
    }

    :deep(.el-sub-menu__title) {
      color: v-bind(getMenuTextColor);
    }

    // 移除子菜单容器的padding和缩进
    :deep(.el-sub-menu .el-menu) {
      padding: 0 !important;
      margin: 0 !important;
      width: 100% !important;
      overflow: hidden !important;
    }

    // 子菜单项与父菜单项样式完全一致
    :deep(.el-sub-menu .el-menu-item) {
      box-sizing: border-box !important;
      border-radius: 20px !important;
      margin: 6px 20px !important;
      padding: 0 44px !important;
      transition: all 0.3s ease !important;
      color: v-bind(getMenuTextColor) !important;
      background-color: transparent !important;
      min-width: 0 !important;
      max-width: none !important;

      &:hover {
        background-color: #ffffff !important;
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1), 0 2px 6px rgba(0, 0, 0, 0.06) !important;
        transform: translateY(-2px) !important;
      }

      &.is-active {
        color: #8B5CF6 !important;
        background-color: rgba(139, 92, 246, 0.1) !important;
        font-weight: 600 !important;
      }

      html.dark & {
        &:hover {
          background-color: rgba(30, 41, 59, 0.8) !important;
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3), 0 2px 6px rgba(0, 0, 0, 0.2) !important;
        }

        &.is-active {
          background-color: rgba(30, 41, 59, 0.8) !important;
          box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3), 0 2px 6px rgba(0, 0, 0, 0.2) !important;
        }
      }
    }

    // 侧边栏收起状态样式
    &:deep(.el-menu--collapse) {
      .el-menu-item, .el-sub-menu__title {
        border-radius: 0 !important;
        margin: 0 !important;
        padding: 0 20px !important;
        background-color: transparent !important;
        box-shadow: none !important;
        transform: none !important;

        &:hover {
          background-color: rgba(139, 92, 246, 0.1) !important;
          box-shadow: none !important;
          transform: none !important;
        }

        &.is-active {
          background-color: rgba(139, 92, 246, 0.15) !important;
          box-shadow: none !important;
          transform: none !important;
        }
      }
    }
  }
}
</style>
