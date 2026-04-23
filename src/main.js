import { createApp, defineAsyncComponent } from 'vue'

import 'element-plus/theme-chalk/dark/css-vars.css'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import 'element-plus/theme-chalk/el-notification.css'
import 'element-plus/theme-chalk/el-loading.css'

import '@/assets/styles/index.scss' // global css

import App from './App'
import store from './store'
import router from './router'
import directive from './directive' // directive

// 注册指令
import plugins from './plugins' // plugins
import { download } from '@/utils/request'

// svg图标
import 'virtual:svg-icons-register'
import SvgIcon from '@/components/SvgIcon'
import elementIcons from '@/components/SvgIcon/svgicon'

import './permission' // permission control

import { useDict } from '@/utils/dict'
import { getConfigKey } from "@/api/system/config"
import { parseTime, resetForm, addDateRange, handleTree, selectDictLabel, selectDictLabels } from '@/utils/ruoyi'

const app = createApp(App)

// 全局方法挂载
app.config.globalProperties.useDict = useDict
app.config.globalProperties.download = download
app.config.globalProperties.parseTime = parseTime
app.config.globalProperties.resetForm = resetForm
app.config.globalProperties.handleTree = handleTree
app.config.globalProperties.addDateRange = addDateRange
app.config.globalProperties.getConfigKey = getConfigKey
app.config.globalProperties.selectDictLabel = selectDictLabel
app.config.globalProperties.selectDictLabels = selectDictLabels

// 全局组件挂载
app.component('DictTag', defineAsyncComponent(() => import('@/components/DictTag')))
app.component('Pagination', defineAsyncComponent(() => import('@/components/Pagination')))
app.component('FileUpload', defineAsyncComponent(() => import('@/components/FileUpload')))
app.component('ImageUpload', defineAsyncComponent(() => import('@/components/ImageUpload')))
app.component('ImagePreview', defineAsyncComponent(() => import('@/components/ImagePreview')))
app.component('RightToolbar', defineAsyncComponent(() => import('@/components/RightToolbar')))
app.component('Editor', defineAsyncComponent(() => import('@/components/Editor')))

app.use(router)
app.use(store)
app.use(plugins)
app.use(elementIcons)
app.component('svg-icon', SvgIcon)

directive(app)

app.mount('#app')


// 移除加载动画，避免固定延时拖慢首屏感知速度
const LOADER_MIN_VISIBLE_MS = 350
const LOADER_MAX_VISIBLE_MS = 1800
const LOADER_REMOVE_TIMEOUT = 900
const loaderStart = (typeof performance !== 'undefined' && performance.now)
  ? performance.now()
  : Date.now()
let hideScheduled = false
const hideLoader = () => {
  const loader = document.getElementById('loader-wrapper')
  if (!loader || loader.classList.contains('loaded')) {
    return
  }
  loader.classList.add('loaded')
  const remove = () => {
    if (loader && loader.parentNode) {
      loader.remove()
    }
  }
  loader.addEventListener('transitionend', remove, { once: true })
  setTimeout(remove, LOADER_REMOVE_TIMEOUT)
}

const scheduleHide = () => {
  if (hideScheduled) {
    return
  }
  hideScheduled = true
  const now = (typeof performance !== 'undefined' && performance.now)
    ? performance.now()
    : Date.now()
  const delay = Math.max(0, LOADER_MIN_VISIBLE_MS - (now - loaderStart))
  setTimeout(() => {
    requestAnimationFrame(hideLoader)
  }, delay)
}

if (document.readyState === 'complete') {
  scheduleHide()
} else {
  window.addEventListener('load', scheduleHide, { once: true })
}

setTimeout(scheduleHide, LOADER_MAX_VISIBLE_MS)
