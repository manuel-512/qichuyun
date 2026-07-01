import { defineStore } from 'pinia'
import { ref } from 'vue'

const THEME_KEY = 'app_theme_mode'


export const useThemeStore = defineStore('theme', () => {
  const mode = ref(uni.getStorageSync(THEME_KEY) || 'light')
  const isDark = ref(mode.value === 'dark')
  const isTransitioning = ref(false)

  /**
   * APP 端无 document 对象，只能通过 uni.* API 设置原生属性。
   * CSS 变量切换靠 Vue 模板中 :class="{'dark-mode': $isDark}" 触发
   * App.vue 中 .dark-mode { --bg-base: ... } 选择器来覆盖变量值。
   */
  function applyTheme() {
    isDark.value = mode.value === 'dark'
    const dark = isDark.value

    // 设置原生页面背景色（下拉回弹 / 安全区域）
    const bgColor = dark ? '#0B0F1A' : '#F5F5F7'
    try {
      uni.setBackgroundColor({ backgroundColor: bgColor, backgroundColorTop: bgColor, backgroundColorBottom: bgColor })
    } catch (e) {}
    // 设置状态栏文字颜色
    try {
      uni.setNavigationBarColor({ frontColor: dark ? '#ffffff' : '#000000', backgroundColor: bgColor, animation: { duration: 150, timingFunc: 'easeInOut' } })
    } catch (e) {}
    // 设置tabBar样式
    try {
      uni.setTabBarStyle({
        color: dark ? '#9B90A6' : '#94A3B8',
        selectedColor: dark ? '#C9B2E6' : '#141414',
        backgroundColor: dark ? '#1A1620' : '#ffffff',
        borderStyle: dark ? 'black' : 'white'
      })
    } catch (e) {}
  }

  function toggleTheme() {
    mode.value = mode.value === 'dark' ? 'light' : 'dark'
    isDark.value = mode.value === 'dark'
    uni.setStorageSync(THEME_KEY, mode.value)
    applyTheme()
  }

  function setTheme(newMode) {
    mode.value = newMode
    isDark.value = mode.value === 'dark'
    uni.setStorageSync(THEME_KEY, mode.value)
    applyTheme()
  }

  function init() {
    applyTheme()
  }

  return { mode, isDark, isTransitioning, toggleTheme, setTheme, init }
})
