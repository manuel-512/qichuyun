<template>
  <el-config-provider :locale="elementLocale" :size="elementSize">
    <router-view />
  </el-config-provider>
</template>

<script setup>
import Cookies from 'js-cookie'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import useSettingsStore from '@/store/modules/settings'
import { handleThemeStyle } from '@/utils/theme'

const elementLocale = zhCn
const elementSize = Cookies.get('size') || 'default'

onMounted(() => {
  nextTick(() => {
    // 初始化主题样式
    handleThemeStyle(useSettingsStore().theme)
  })
})
</script>
