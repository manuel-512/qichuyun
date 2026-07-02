<template>
  <view class="tabbar-placeholder" :style="{ height: (tabbarHeight + safeBottom) + 'px' }"></view>
  <view class="custom-tabbar-wrap" :class="{ 'is-dark': themeStore.isDark }">
    <view class="custom-tabbar">
      <view
        v-for="(tab, idx) in tabs"
        :key="idx"
        class="tab-item"
        :class="{ active: current === idx, center: tab.center }"
        @click="onTabClick(idx)"
      >
        <view class="tab-icon-wrap">
          <image :src="getIcon(tab, current === idx)" class="tab-icon" mode="aspectFit" />
          <view v-if="idx === 3 && notificationStore.unreadCount > 0" class="tab-badge">
            {{ notificationStore.unreadCount > 99 ? '99+' : notificationStore.unreadCount }}
          </view>
        </view>
        <text class="tab-text">{{ tab.text }}</text>
      </view>
    </view>
    <view class="safe-bottom" :style="{ height: safeBottom + 'px' }"></view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useThemeStore } from '@/store/modules/theme'
import { useNotificationStore } from '@/store/modules/notification'

const themeStore = useThemeStore()
const notificationStore = useNotificationStore()

const props = defineProps({
  current: { type: Number, default: 0 }
})

const switching = ref(false)
const sysInfo = uni.getSystemInfoSync()
const safeBottom = ref(sysInfo.safeAreaInsets ? sysInfo.safeAreaInsets.bottom : 0)
const tabbarHeight = 78

const tabs = [
  {
    text: '首页',
    icon: '/static/icons/tabbar/home.svg',
    activeIcon: '/static/icons/tabbar/home-active.svg',
    activeIconDark: '/static/icons/tabbar/home-active-light.svg',
    path: '/pages/index'
  },
  {
    text: '工作台',
    icon: '/static/icons/tabbar/work.svg',
    activeIcon: '/static/icons/tabbar/work-active.svg',
    activeIconDark: '/static/icons/tabbar/work-active-light.svg',
    path: '/pages/work/index'
  },
  {
    text: '起初小云',
    icon: '/static/icons/sparkles.svg',
    activeIcon: '/static/icons/sparkles.svg',
    activeIconDark: '/static/icons/sparkles.svg',
    path: '/pages/agent/sales/index',
    center: true
  },
  {
    text: '消息',
    icon: '/static/icons/tabbar/message.svg',
    activeIcon: '/static/icons/tabbar/message-active.svg',
    activeIconDark: '/static/icons/tabbar/message-active-light.svg',
    path: '/pages/messages/index'
  },
  {
    text: '我的',
    icon: '/static/icons/tabbar/profile.svg',
    activeIcon: '/static/icons/tabbar/profile-active.svg',
    activeIconDark: '/static/icons/tabbar/profile-active-light.svg',
    path: '/pages/mine/index'
  }
]

function getIcon(tab, isActive) {
  if (isActive) {
    return themeStore.isDark ? tab.activeIconDark : tab.activeIcon
  }
  return tab.icon
}

function onTabClick(idx) {
  if (idx === props.current) return
  if (switching.value) return
  const targetPath = tabs[idx].path
  const pages = getCurrentPages()
  const currentRoute = pages.length ? '/' + pages[pages.length - 1].route : ''
  if (currentRoute === targetPath) return
  switching.value = true
  uni.switchTab({
    url: targetPath,
    complete: () => {
      setTimeout(() => {
        switching.value = false
      }, 350)
    }
  })
}
</script>

<style lang="scss" scoped>
/* 占位元素，撑开页面底部空间，防止内容被遮挡 */
.tabbar-placeholder {
  width: 100%;
  flex-shrink: 0;
}

/* 固定底部的毛玻璃 TabBar */
.custom-tabbar-wrap {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 999;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  border-top: 1px solid rgba(240, 232, 245, 0.8);

  &.is-dark {
    background: rgba(20, 17, 24, 0.85);
    border-top-color: rgba(46, 37, 56, 0.8);
    .tab-text { color: #9B90A6; }
    .tab-item.active .tab-text { color: #EBE5F0; }
    .safe-bottom { background: transparent; }
    .tab-badge { border-color: rgba(20, 17, 24, 0.9); }
    .tab-item.center {
      .tab-icon-wrap {
        border-color: rgba(20, 17, 24, 0.92);
        box-shadow: 0 12px 28px rgba(154, 209, 224, 0.2), 0 8px 18px rgba(0, 0, 0, 0.36);
      }
      .tab-text {
        color: #EBE5F0;
        text-shadow: none;
      }
    }
  }
}

.custom-tabbar {
  display: flex;
  justify-content: space-around;
  align-items: center;
  height: 62px;
}

.tab-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex: 1;
  height: 100%;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);

  &:active {
    transform: scale(0.85);
  }

  .tab-icon-wrap {
    position: relative;
    margin-bottom: 2px;
  }

  .tab-icon {
    width: 26px;
    height: 26px;
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  }

  &.active .tab-icon {
    transform: translateY(-2px);
  }

  .tab-badge {
    position: absolute;
    top: -4px;
    right: -10px;
    min-width: 18px;
    height: 18px;
    padding: 0 4px;
    background: #EFA6AD;
    color: #FFFFFF;
    font-size: 10px;
    font-weight: 800;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    line-height: 1;
    border: 2px solid rgba(255, 255, 255, 0.9);
    box-shadow: 0 4px 8px rgba(239, 166, 173, 0.4);
  }

  .tab-text {
    font-size: 11px;
    color: #A197A8;
    font-weight: 500;
    line-height: 1.2;
    transition: all 0.3s ease;
  }

  &.active .tab-text {
    color: #2D2438;
    font-weight: 800;
  }

  &.center {
    transform: translateY(-15px);

    &:active {
      transform: translateY(-15px) scale(0.9);
    }

    .tab-icon-wrap {
      width: 66px;
      height: 66px;
      margin-bottom: 4px;
      border-radius: 50%;
      background: radial-gradient(circle at 30% 20%, #E8FFFF 0%, #9AD1E0 48%, #BFA2DB 100%);
      border: 5px solid rgba(255, 255, 255, 0.96);
      box-shadow: 0 12px 28px rgba(154, 209, 224, 0.35), 0 6px 16px rgba(191, 162, 219, 0.22);
      display: flex;
      align-items: center;
      justify-content: center;
      overflow: hidden;
    }

    .tab-icon {
      width: 30px;
      height: 30px;
      filter: brightness(0) invert(1);
      opacity: 0.95;
    }

    &.active .tab-icon {
      transform: none;
    }

    .tab-text {
      font-size: 12px;
      font-weight: 900;
      color: #2D2438;
      text-shadow: 0 1px 0 rgba(255,255,255,0.8);
    }
  }
}

.safe-bottom {
  background: transparent;
}
</style>
