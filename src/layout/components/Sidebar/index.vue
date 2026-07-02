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

<style lang="scss" scoped>
.sidebar-container {
  left: 0;
  top: 0;
  bottom: 0;
  width: 240px;
  border: 0;
  border-right: 1px solid #e9edf5;
  border-radius: 0;
  background: rgba(255, 255, 255, 0.97);
  box-shadow: none;
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);

  html.dark & {
    border-right-color: #2c3548;
    background: rgba(19, 26, 40, 0.97);
    box-shadow: none;
  }

  .el-menu {
    padding: 6px 0 18px;

    :deep(.el-menu-item),
    :deep(.el-sub-menu__title) {
      height: 44px;
      margin: 3px 16px;
      border-radius: 11px;
      font-size: 13px;
      transition: color 0.16s ease, background-color 0.16s ease;

      &:hover {
        color: #7146f5 !important;
        background: #f6f3ff !important;
        box-shadow: none;
        transform: none;
      }
    }

    :deep(.el-menu-item.is-active) {
      color: #7146f5 !important;
      background: #f0ebff !important;
      box-shadow: none;
    }

    :deep(.el-sub-menu .el-menu-item) {
      height: 40px !important;
      margin: 2px 16px !important;
      padding-left: 48px !important;
      border-radius: 10px !important;

      &:hover,
      &.is-active {
        color: #7146f5 !important;
        background: #f6f3ff !important;
        box-shadow: none !important;
        transform: none !important;
      }
    }
  }
}
</style>
