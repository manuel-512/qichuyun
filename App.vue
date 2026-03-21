<script>
  // 普通 script 块 — 声明 globalData（uni-app 要求）
  export default {
    globalData: {
      _splashShown: false  // 启动页是否已展示过（APP生命周期内只显示一次）
    }
  }
</script>

<script setup>
  import config from './config'
  import { getToken } from '@/utils/auth'
  import { useConfigStore } from '@/store'
  import { useThemeStore } from '@/store/modules/theme'
  import { useUserStore } from '@/store/modules/user'
  import { getCurrentInstance } from "vue"
  import { onLaunch, onShow, onHide } from '@dcloudio/uni-app'
  import LocationService from '@/utils/LocationServiceV2.js'
  import { getMyTodayRecord, getConfigForClock } from '@/api/attendance'

  const { proxy } = getCurrentInstance()

  let gpsCheckInProgress = false

  onLaunch(() => {
    initApp()
  })

  onShow(() => {
    // APP从后台/息屏恢复
    if (LocationService.isTracking) {
      // 主动恢复定位引擎（即时定位+重启监听+立即上传）
      LocationService.resumeAfterWake()
      // 5秒后再补一次上传（确保网络完全恢复）
      setTimeout(() => LocationService.uploadCachedLocations(), 5000)
    }
    waitForUserThenCheck(3)
  })

  onHide(() => {
    // APP进入后台，GPS追踪+保活机制继续运行
    console.log('APP进入后台, GPS追踪状态:', LocationService.isTracking)
  })

  function initApp() {
    useConfigStore().setConfig(config)
    useThemeStore().init()
    //#ifdef H5
    checkLogin()
    //#endif

    waitForUserThenCheck(5)
  }

  function checkLogin() {
    if (!getToken()) {
      proxy.$tab.reLaunch('/pages/login')
    }
  }

  /**
   * 等待用户登录数据就绪后执行GPS检查
   * @param {number} maxRetries 最大重试次数
   */
  function waitForUserThenCheck(maxRetries) {
    if (gpsCheckInProgress) return
    let retryCount = 0
    const tryCheck = () => {
      const userStore = useUserStore()
      if (userStore.id && getToken()) {
        console.log('[GPS启动] 用户已登录 id=' + userStore.id + '，开始检查打卡状态')
        checkAndStartGpsTracking()
      } else if (retryCount < maxRetries) {
        retryCount++
        console.log('[GPS启动] 等待用户登录... 重试' + retryCount + '/' + maxRetries)
        setTimeout(tryCheck, 1000)
      } else {
        console.warn('[GPS启动] 用户未登录，放弃GPS检查')
      }
    }
    setTimeout(tryCheck, 800)
  }

  /**
   * 核心：检查打卡状态并决定是否启动GPS追踪
   * 逻辑：已打上班卡且未打下班卡 → 启动追踪
   */
  async function checkAndStartGpsTracking() {
    const userStore = useUserStore()
    if (!userStore.id || !getToken()) return
    if (gpsCheckInProgress) return
    gpsCheckInProgress = true

    try {
      const configRes = await getConfigForClock()
      const configs = configRes.data || configRes.rows || []
      console.log('[GPS启动] 考勤配置数量:', configs.length)

      const month = new Date().getMonth() + 1
      const isSummer = month >= 5 && month <= 9
      let workStartTime = '09:00'
      let workEndTime = '17:30'

      if (configs.length > 0) {
        configs.forEach(item => {
          const val = item.configValue ? item.configValue.replace(/"/g, '') : ''
          if (item.configKey === 'summer_work_start_time' && isSummer) workStartTime = val
          if (item.configKey === 'winter_work_start_time' && !isSummer) workStartTime = val
          if (item.configKey === 'work_end_time') workEndTime = val
        })
      }
      LocationService.setWorkingHours(workStartTime, workEndTime)

      const recordRes = await getMyTodayRecord()
      const records = recordRes.data || recordRes.rows || []
      const hasClockIn = records.some(r => r.clockType === 1 || r.clockType === '1')
      const hasClockOut = records.some(r => r.clockType === 2 || r.clockType === '2')
      console.log('[GPS启动] 今日打卡记录数:', records.length, '上班卡:', hasClockIn, '下班卡:', hasClockOut)

      if (hasClockIn && !hasClockOut) {
        if (!LocationService.isTracking) {
          const trackMode = records.some(r => r.isFieldWork === 1) ? 2 : 1
          LocationService.startTracking(15000, null, trackMode)
          if (LocationService.isTracking) {
            console.log('[GPS启动] ✓ GPS追踪已启动')
          } else {
            console.warn('[GPS启动] ✗ GPS追踪启动失败（请检查门禁日志）')
          }
        } else {
          console.log('[GPS启动] GPS追踪已在运行中，跳过')
        }
      } else if (hasClockOut) {
        if (LocationService.isTracking) {
          LocationService.stopTracking()
        }
        console.log('[GPS启动] 已下班，不启动GPS')
      } else {
        console.log('[GPS启动] 未找到上班打卡记录，不启动GPS')
      }
    } catch (e) {
      console.error('[GPS启动] ✗ 检查失败:', e.errMsg || e.message || e)
    } finally {
      gpsCheckInProgress = false
    }
  }

  // 监听打卡成功事件（由 clock.vue 触发）
  uni.$on('clockSuccess', (data) => {
    console.log('收到打卡成功事件, clockType:', data.clockType)

    // 先同步工作时间配置
    getConfigForClock().then(configRes => {
      const configs = configRes.data || configRes.rows || []
      if (configs.length > 0) {
        const month = new Date().getMonth() + 1
        const isSummer = month >= 5 && month <= 9
        let workStartTime = '09:00'
        let workEndTime = '17:30'
        configs.forEach(item => {
          const val = item.configValue ? item.configValue.replace(/"/g, '') : ''
          if (item.configKey === 'summer_work_start_time' && isSummer) workStartTime = val
          if (item.configKey === 'winter_work_start_time' && !isSummer) workStartTime = val
          if (item.configKey === 'work_end_time') workEndTime = val
        })
        LocationService.setWorkingHours(workStartTime, workEndTime)
      }
    }).catch(() => {})

    if (data.clockType === 1 || data.clockType === '1') {
      // 上班打卡 → 启动GPS追踪
      if (!LocationService.isTracking) {
        const trackMode = data.isFieldWork ? 2 : 1
        LocationService.startTracking(15000, null, trackMode)
        if (LocationService.isTracking) {
          console.log('GPS追踪已启动(打卡触发)')
        } else {
          console.warn('GPS追踪启动失败(打卡触发)')
        }
      }
    } else if (data.clockType === 2 || data.clockType === '2') {
      // 下班打卡 → 停止GPS追踪
      if (LocationService.isTracking) {
        LocationService.stopTracking()
        console.log('GPS追踪已停止(打卡触发)')
      }
    }
  })
</script>

<style lang="scss">
  @import '@/static/scss/index.scss';

  page, :root {
    --brand: #BFA2DB;
    --brand-light: #E0CBEB;
    --brand-bg: rgba(191,162,219,0.08);
    --brand-border: rgba(191,162,219,0.2);

    --success: #10B981;
    --success-bg: rgba(16,185,129,0.08);
    --warning: #F59E0B;
    --warning-bg: rgba(245,158,11,0.08);
    --error: #EF4444;
    --error-bg: rgba(239,68,68,0.08);
    --info: #BFA2DB;
    --info-bg: rgba(191,162,219,0.08);

    --indigo: #BFA2DB;
    --indigo-bg: rgba(191,162,219,0.08);
    --emerald: #10B981;
    --emerald-bg: rgba(16,185,129,0.08);
    --amber: #F59E0B;
    --amber-bg: rgba(245,158,11,0.08);
    --purple: #BFA2DB;
    --purple-bg: rgba(191,162,219,0.08);
    --cyan: #9AD1E0;
    --cyan-bg: rgba(154,209,224,0.08);
    --rose: #EFA6AD;
    --rose-bg: rgba(239,166,173,0.08);

    --status-pending-bg: #FFF3E0;
    --status-pending: #EF6C00;
    --status-approved-bg: #E8F5E9;
    --status-approved: #43A047;
    --status-rejected-bg: #FCE4EC;
    --status-rejected: #E53935;

    --bg-base: #FCFAFB;
    --bg-card: #FFFFFF;
    --bg-elevated: #FFFFFF;
    --bg-inset: #F8F6F8;
    --bg-overlay: rgba(191,162,219,0.15);
    --bg-input: #FDFBFC;

    --text-title: #2D2438;
    --text-body: #4A3E54;
    --text-secondary: #70637A;
    --text-muted: #A197A8;
    --text-label: #70637A;
    --text-disabled: #D4CEDA;
    --text-inverse: #FFFFFF;

    --border: #F0E8F5;
    --border-light: #F8F4FA;
    --border-subtle: rgba(191,162,219,0.08);

    --shadow-sm: 0 4px 16px rgba(191, 162, 219, 0.08);
    --shadow-md: 0 8px 24px rgba(191, 162, 219, 0.12);
    --shadow-lg: 0 16px 48px rgba(191, 162, 219, 0.15);
    --shadow-btn: 0 6px 20px rgba(191, 162, 219, 0.2);

    --r-sm: 12px;
    --r-md: 16px;
    --r-lg: 24px;
    --r-xl: 32px;
    --r-full: 999px;

    --font: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
    --font-mono: 'JetBrains Mono', 'SF Mono', 'Roboto Mono', Consolas, Menlo, monospace;
  }

  page {
    background-color: var(--bg-base, #F5F5F7);
  }

  /* ====== 暗色模式变量 ====== */
  page[data-theme="dark"], :root[data-theme="dark"], .dark-mode {
    --bg-base: #141118;
    --bg-card: #1A1620;
    --bg-elevated: #221C29;
    --bg-inset: #16121B;
    --bg-overlay: rgba(201,178,230,0.2);
    --bg-input: #16121B;

    --text-title: #EBE5F0;
    --text-body: #CDC4D6;
    --text-secondary: #9B90A6;
    --text-muted: #6C6278;
    --text-label: #9B90A6;
    --text-disabled: #4D4457;
    --text-inverse: #141118;

    --brand: #C9B2E6;
    --brand-light: #E0CBEB;
    --brand-bg: rgba(201,178,230,0.12);
    --brand-border: rgba(201,178,230,0.25);

    --border: #2E2538;
    --border-light: #251D2E;
    --border-subtle: rgba(201,178,230,0.1);

    --shadow-sm: 0 4px 16px rgba(0,0,0,0.25);
    --shadow-md: 0 8px 24px rgba(0,0,0,0.35);
    --shadow-lg: 0 16px 48px rgba(0,0,0,0.45);
    --shadow-btn: 0 6px 20px rgba(201,178,230,0.15);

    --indigo: #C9B2E6;
    --indigo-bg: rgba(201,178,230,0.15);
    --emerald: #34D399;
    --emerald-bg: rgba(52,211,153,0.15);
    --amber: #FBBF24;
    --amber-bg: rgba(251,191,36,0.15);
    --purple: #C9B2E6;
    --purple-bg: rgba(201,178,230,0.15);
    --cyan: #8FD4E6;
    --cyan-bg: rgba(143,212,230,0.15);
    --rose: #F0A3AB;
    --rose-bg: rgba(240,163,171,0.15);

    --status-pending-bg: rgba(251,191,36,0.15);
    --status-pending: #FBBF24;
    --status-approved-bg: rgba(52,211,153,0.15);
    --status-approved: #34D399;
    --status-rejected-bg: rgba(251,113,133,0.15);
    --status-rejected: #FB7185;

    --success: #34D399;
    --success-bg: rgba(52,211,153,0.12);
    --warning: #FBBF24;
    --warning-bg: rgba(251,191,36,0.12);
    --error: #FB7185;
    --error-bg: rgba(251,113,133,0.12);
    --info: #C9B2E6;
    --info-bg: rgba(201,178,230,0.12);
  }

  /* ====== uni-组件暗色模式全局覆盖 ====== */
  .dark-mode {
    /* uni-list / uni-list-item */
    .uni-list,
    .uni-list-item {
      background-color: var(--bg-card) !important;
    }
    .uni-list-item__container {
      border-color: var(--border) !important;
    }
    .uni-list-item__content-title {
      color: var(--text-body) !important;
    }
    .uni-list-item__extra-text {
      color: var(--text-secondary) !important;
    }
    .uni-list-item__icon {
      color: var(--text-secondary) !important;
    }
    .uni-list--border::after,
    .uni-list--border::before,
    .uni-list-item--border::after {
      border-color: var(--border) !important;
    }

    /* uni-forms / uni-forms-item */
    .uni-forms-item__label {
      color: var(--text-body) !important;
    }
    .uni-forms-item__error {
      color: var(--error) !important;
    }

    /* uni-easyinput */
    .uni-easyinput__content {
      background-color: var(--bg-input) !important;
      border-color: var(--border) !important;
    }
    .uni-easyinput__content-input {
      color: var(--text-title) !important;
    }
    .uni-easyinput__placeholder-class {
      color: var(--text-muted) !important;
    }
    .uni-easyinput__content-textarea {
      color: var(--text-title) !important;
    }
    .is-input-border {
      border-color: var(--border) !important;
    }
    .is-focused {
      border-color: var(--info) !important;
    }

    /* uni-data-checkbox */
    .uni-data-checklist .checklist-group .checklist-box {
      color: var(--text-body) !important;
    }
    .uni-data-checklist .checklist-group .checklist-box.is--checked .radio__inner,
    .uni-data-checklist .checklist-group .checklist-box.is--checked .checkbox__inner {
      background-color: var(--info) !important;
      border-color: var(--info) !important;
    }
    .checklist-text {
      color: var(--text-body) !important;
    }

    /* uni-card */
    .uni-card {
      background-color: var(--bg-card) !important;
      border-color: var(--border) !important;
      box-shadow: var(--shadow-sm) !important;
    }
    .uni-card__title-text {
      color: var(--text-title) !important;
    }
    .uni-card__content {
      color: var(--text-body) !important;
    }

    /* uni-title */
    .uni-title__box .uni-title--h2 {
      color: var(--text-title) !important;
    }

    /* uni-link */
    .uni-link {
      color: var(--info) !important;
    }

    /* uni-popup / uni-modal */
    .uni-popup__wrapper {
      background-color: var(--bg-card) !important;
    }
    .uni-popup__wrapper-title {
      color: var(--text-title) !important;
    }
    .uni-popup__wrapper-msg {
      color: var(--text-body) !important;
    }

    /* uni-section */
    .uni-section {
      background-color: var(--bg-card) !important;
    }
    .uni-section__content-title {
      color: var(--text-title) !important;
    }

    /* button 覆盖 */
    button[type="default"],
    .uni-button-default {
      background-color: var(--bg-elevated) !important;
      color: var(--text-body) !important;
    }

    /* picker 覆盖 */
    .uni-picker-container {
      background-color: var(--bg-card) !important;
    }
    .uni-picker-header {
      background-color: var(--bg-elevated) !important;
      border-color: var(--border) !important;
    }
    .uni-picker-action {
      color: var(--info) !important;
    }

    /* colorui 工具类暗色覆盖 */
    .text-black,
    .line-black,
    .lines-black {
      color: var(--text-body) !important;
    }
    .cu-list .cu-item {
      background-color: var(--bg-card) !important;
      color: var(--text-body) !important;
    }
    .cu-list::after {
      border-color: var(--border) !important;
    }
    .cu-list .cu-item::after {
      border-color: var(--border) !important;
    }
    .cu-card {
      background-color: var(--bg-card) !important;
    }

    /* 通用浅色背景覆盖 - 强制所有浅灰色卡片使用深色背景 */
    view[style*="background:#f"],
    view[style*="background: #f"],
    view[style*="background-color:#f"],
    view[style*="background-color: #f"],
    view[style*="background:#e"],
    view[style*="background: #e"],
    view[style*="background-color:#e"],
    view[style*="background-color: #e"],
    view[style*="background:#d"],
    view[style*="background: #d"],
    view[style*="background-color:#d"],
    view[style*="background-color: #d"] {
      background-color: var(--bg-card) !important;
    }

    /* 所有白色和浅灰色背景的view */
    view[style*="background:#fff"],
    view[style*="background:#FFF"],
    view[style*="background:#ffffff"],
    view[style*="background:#FFFFFF"] {
      background-color: var(--bg-card) !important;
    }
  }

  /* ====== 主题过渡：仅在切换瞬间临时启用，日常零开销 ====== */
  .theme-transitioning view,
  .theme-transitioning text,
  .theme-transitioning button,
  .theme-transitioning image {
    transition: background-color 0.3s ease,
                color 0.3s ease,
                border-color 0.3s ease,
                box-shadow 0.3s ease !important;
  }
  
  view, text, input, textarea, button, navigator {
    font-family: var(--font);
  }
</style>
