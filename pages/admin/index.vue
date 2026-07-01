<template>
  <view class="admin-container" :class="{'dark-mode': $isDark}" :style="{ paddingTop: statusBarHeight + 'px' }">
    <!-- 背景光斑 (Ambient Blob) -->
    <view class="bg-blob blob-1"></view>

    <!-- 毛玻璃顶部导航 -->
    <view class="nav-bar">
      <view class="nav-back" @click="goBack">
        <image src="/static/icons/back.svg" class="back-icon" mode="aspectFit" v-if="false" />
        <view class="back-arrow"></view>
      </view>
      <text class="nav-title">考勤板块</text>
      <view class="nav-placeholder"></view>
    </view>

    <!-- Tab内容区 -->
    <view class="tab-content">
      <ClockTab v-show="activeTab === 0" :visible="activeTab === 0" />
      <GmStatsTab v-if="activeTab === 1 && showGmStatsTab" />
      <StatsTab v-else-if="activeTab === 1" />
      <ApplyTab v-if="activeTab === 2" />
      <ApprovalTab v-if="activeTab === 3" />
      <SettingsTab v-if="activeTab === 4" />
    </view>

    <!-- 底部TabBar -->
    <view class="tab-bar">
      <view class="tab-item" :class="{ active: activeTab === 0 }" @click="activeTab = 0">
        <view class="tab-icon-wrap" :class="{ active: activeTab === 0 }">
          <view class="icon-clock" :class="{ active: activeTab === 0 }"></view>
        </view>
        <text class="tab-label">打卡</text>
      </view>
      <view class="tab-item" :class="{ active: activeTab === 1 }" @click="activeTab = 1">
        <view class="tab-icon-wrap" :class="{ active: activeTab === 1 }">
          <view class="icon-chart" :class="{ active: activeTab === 1 }"></view>
        </view>
        <text class="tab-label">统计</text>
      </view>
      <view v-if="showGpsEntry" class="tab-item" @click="navigateTo('/pages/gps/index')">
        <view class="tab-icon-wrap">
          <view class="icon-location"></view>
        </view>
        <text class="tab-label">GPS</text>
      </view>
      <view class="tab-item" :class="{ active: activeTab === 2 }" @click="activeTab = 2">
        <view class="tab-icon-wrap" :class="{ active: activeTab === 2 }">
          <view class="icon-edit" :class="{ active: activeTab === 2 }"></view>
        </view>
        <text class="tab-label">申请</text>
      </view>
      <view class="tab-item" :class="{ active: activeTab === 3 }" @click="activeTab = 3">
        <view class="tab-icon-wrap" :class="{ active: activeTab === 3 }">
          <view class="icon-check" :class="{ active: activeTab === 3 }"></view>
        </view>
        <text class="tab-label">审批</text>
      </view>
      <view class="tab-item" :class="{ active: activeTab === 4 }" @click="activeTab = 4">
        <view class="tab-icon-wrap" :class="{ active: activeTab === 4 }">
          <view class="icon-settings" :class="{ active: activeTab === 4 }"></view>
        </view>
        <text class="tab-label">设置</text>
      </view>
      <view class="safe-bottom"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { hasGMRole } from '@/constants/roles'
import ClockTab from './tabs/ClockTab.vue'
import StatsTab from './tabs/StatsTab.vue'
import GmStatsTab from './tabs/GmStatsTab.vue'
import ApplyTab from './tabs/ApplyTab.vue'
import ApprovalTab from './tabs/ApprovalTab.vue'
import SettingsTab from './tabs/SettingsTab.vue'

const activeTab = ref(0)
const userStore = useUserStore()
const showGmStatsTab = computed(() => hasGMRole(userStore.roles || []))
const showGpsEntry = computed(() => !!userStore.id)
const statusBarHeight = ref(20)
try {
  const sys = uni.getSystemInfoSync()
  statusBarHeight.value = sys.statusBarHeight || 20
} catch (e) {}

function goBack() { uni.navigateBack() }

function navigateTo(path) {
  if (!path) return
  uni.navigateTo({ url: path })
}

onLoad((options) => {
  const tab = Number(options?.tab)
  if (!Number.isNaN(tab)) {
    activeTab.value = tab
  }
})
</script>

<style scoped>
.admin-container { display: flex; flex-direction: column; height: 100vh; background: var(--bg-base); position: relative; overflow: hidden; }

/* 弥散光晕 */
.bg-blob {
  position: absolute; border-radius: 50%; filter: blur(80px);
  z-index: 0; opacity: 0.5; pointer-events: none;
}
.blob-1 {
  width: 300px; height: 300px; background: rgba(224, 203, 235, 0.4);
  top: -50px; left: -50px;
}

.nav-bar {
  display: flex; align-items: center; padding: 12px 16px;
  background: transparent; border-bottom: 1rpx solid rgba(240, 232, 245, 0.5);
  flex-shrink: 0; z-index: 10; position: relative;
}
.nav-back {
  width: 40px; height: 40px; display: flex; align-items: center; justify-content: center;
  border-radius: 12px; background: rgba(255, 255, 255, 0.5); backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px);
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 4px 12px rgba(191,162,219,0.1); border: 1px solid rgba(255,255,255,0.6);
}
.nav-back:active { background: rgba(255, 255, 255, 0.8); transform: scale(0.9); box-shadow: 0 2px 6px rgba(191,162,219,0.15); }
.back-arrow {
  width: 10px; height: 10px; border-left: 2px solid var(--text-title); border-bottom: 2px solid var(--text-title);
  transform: rotate(45deg); margin-left: 3px; border-radius: 1px;
}
.nav-title { flex: 1; text-align: center; font-size: 17px; font-weight: 800; color: var(--text-title); z-index: 10; }
.nav-placeholder { width: 40px; }

.tab-content { flex: 1; min-height: 0; overflow: hidden; position: relative; z-index: 2; }

.tab-bar {
  flex-shrink: 0; display: flex; flex-wrap: wrap; background: rgba(255,255,255,0.85); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-top: 1rpx solid rgba(240, 232, 245, 0.8); padding: 4px 0 0;
  box-shadow: 0 -4rpx 16rpx rgba(191,162,219,0.06); position: relative; z-index: 10;
}
.tab-item {
  flex: 1; display: flex; flex-direction: column; align-items: center;
  padding: 4px 0 6px; transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1); position: relative;
}
.tab-item:active { transform: scale(0.85); }
.tab-icon-wrap {
  width: 44px; height: 44px; border-radius: 16px;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1); background: transparent;
}
.tab-icon-wrap.active {
  background: var(--brand-bg); box-shadow: 0 4px 12px rgba(191,162,219,0.2);
  transform: translateY(-2px); border: 1px solid rgba(255,255,255,0.6);
}

/* 图标样式 */
.icon-clock, .icon-chart, .icon-location, .icon-edit, .icon-check, .icon-settings {
  width: 22px; height: 22px; position: relative;
}

.icon-clock::before {
  content: ''; position: absolute; width: 22px; height: 22px;
  border: 2px solid var(--text-muted); border-radius: 50%;
  transition: border-color 0.3s ease;
}
.icon-clock::after {
  content: ''; position: absolute; width: 2px; height: 8px;
  background: var(--text-muted); left: 10px; top: 5px;
  transition: background 0.3s ease;
}
.icon-clock.active::before { border-color: var(--brand); }
.icon-clock.active::after { background: var(--brand); }

.icon-chart::before {
  content: ''; position: absolute; width: 4px; height: 12px;
  background: var(--text-muted); left: 2px; bottom: 0;
  transition: background 0.3s ease;
}
.icon-chart::after {
  content: ''; position: absolute; width: 4px; height: 18px;
  background: var(--text-muted); left: 9px; bottom: 0;
  box-shadow: 7px 4px 0 0 var(--text-muted);
  transition: background 0.3s ease, box-shadow 0.3s ease;
}
.icon-chart.active::before { background: var(--brand); }
.icon-chart.active::after { background: var(--brand); box-shadow: 7px 4px 0 0 var(--brand); }

.icon-location::before {
  content: ''; position: absolute; width: 15px; height: 15px;
  border: 2px solid var(--text-muted); border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg); left: 3px; top: 1px;
  transition: border-color 0.3s ease;
}
.icon-location::after {
  content: ''; position: absolute; width: 6px; height: 6px;
  border-radius: 50%; background: var(--text-muted);
  left: 8px; top: 6px; transition: background 0.3s ease;
}
.tab-item:active .icon-location::before { border-color: var(--brand); }
.tab-item:active .icon-location::after { background: var(--brand); }

.icon-edit::before {
  content: ''; position: absolute; width: 16px; height: 16px;
  border: 2px solid var(--text-muted); border-radius: 3px;
  left: 3px; top: 3px; transition: border-color 0.3s ease;
}
.icon-edit::after {
  content: ''; position: absolute; width: 8px; height: 2px;
  background: var(--text-muted); left: 7px; top: 10px;
  box-shadow: 0 4px 0 0 var(--text-muted);
  transition: background 0.3s ease, box-shadow 0.3s ease;
}
.icon-edit.active::before { border-color: var(--brand); }
.icon-edit.active::after { background: var(--brand); box-shadow: 0 4px 0 0 var(--brand); }

.icon-check::before {
  content: ''; position: absolute; width: 10px; height: 5px;
  border-left: 2px solid var(--text-muted); border-bottom: 2px solid var(--text-muted);
  transform: rotate(-45deg); left: 6px; top: 7px;
  transition: border-color 0.3s ease;
}
.icon-check.active::before { border-color: var(--brand); }

.icon-settings::before {
  content: ''; position: absolute; width: 16px; height: 16px;
  border: 2px solid var(--text-muted); border-radius: 50%;
  left: 3px; top: 3px; transition: border-color 0.3s ease;
}
.icon-settings::after {
  content: ''; position: absolute; width: 8px; height: 2px;
  background: var(--text-muted); left: 7px; top: 10px;
  box-shadow: 0 -4px 0 0 var(--text-muted), 0 4px 0 0 var(--text-muted);
  transition: background 0.3s ease, box-shadow 0.3s ease;
}
.icon-settings.active::before { border-color: var(--brand); }
.icon-settings.active::after { background: var(--brand); box-shadow: 0 -4px 0 0 var(--brand), 0 4px 0 0 var(--brand); }

.tab-label {
  font-size: 10px; font-weight: 600; color: var(--text-muted);
  margin-top: 2px; transition: all 0.3s ease;
}
.tab-item.active .tab-label { color: var(--text-title); font-weight: 800; }

.safe-bottom { width: 100%; height: env(safe-area-inset-bottom); }

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .nav-bar {
    border-bottom-color: rgba(30,41,59,0.5);
  }

  .nav-back {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 4px 12px rgba(0,0,0,0.3);

    &:active {
      background: rgba(30,41,59,0.8);
    }
  }

  .tab-bar {
    background: rgba(11,15,26,0.9);
    backdrop-filter: blur(24px);
    border-top-color: rgba(30,41,59,0.8);
    box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.3);
  }

  .tab-icon-wrap.active {
    background: rgba(191,162,219,0.2);
    border-color: rgba(255,255,255,0.1);
  }
}
</style>
