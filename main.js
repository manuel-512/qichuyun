import { createSSRApp } from 'vue'
import App from './App'
import store from './store' // store
import { install } from './plugins' // plugins
import './permission' // permission
import { useDict } from '@/utils/dict'
import { useThemeStore } from '@/store/modules/theme'

export function createApp() {
  const app = createSSRApp(App)
  app.use(store)
  app.config.globalProperties.useDict = useDict
  install(app)

  // 全局 mixin：为所有组件/页面注入 $isDark 计算属性
  // 页面模板中用 :class="{'dark-mode': $isDark}" 绑定到根 view 即可激活暗色变量
  app.mixin({
    computed: {
      $isDark() {
        try { return useThemeStore().isDark } catch (e) { return false }
      }
    },
    onShow() {
      try { useThemeStore().applyTheme() } catch (e) {}
    }
  })

  return {
    app
  }
}
