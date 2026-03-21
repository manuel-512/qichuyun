<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <view class="ambient-blob"></view>

    <view v-for="(item, findex) in list" :key="findex" class="list-group">
      <view class="group-title">
        <view :class="item.icon" class="title-icon"></view>
        <text>{{ item.title }}</text>
      </view>
      
      <view class="group-card">
        <view v-for="(child, zindex) in item.childList" :key="zindex" class="question-item" hover-class="question-hover" @click="handleText(child)">
          <text class="question-text">{{ child.title }}</text>
          <text class="question-arrow">›</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
  import { ref, getCurrentInstance } from "vue"
  
  const { proxy } = getCurrentInstance()

  const list = ref([{
    icon: 'iconfont icon-help',
    title: '系统问题',
    childList: [{
      title: '如何退出登录？',
      content: '请点击[我的] - [应用设置] - [退出登录]即可退出登录'
    }, {
      title: '如何修改用户头像？',
      content: '请点击[我的] - [选择头像] - [点击提交]即可更换用户头像'
    }, {
      title: '如何修改登录密码？',
      content: '请点击[我的] - [应用设置] - [修改密码]即可修改登录密码'
    }]
  }, {
    icon: 'iconfont icon-github',
    title: '关于起初云',
    childList: [{
      title: '起初云开源吗？',
      content: '是的，这是一款开源的高性能移动端框架系统。'
    }, {
      title: '如何获取技术支持？',
      content: '可以通过公司官网或服务热线联系获取技术支持。'
    }]
  }])

  function handleText(item) {
    proxy.$tab.navigateTo(`/pages/common/textview/index?title=${item.title}&content=${item.content}`)
  }
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base, #F5F5F7);
  padding: 40rpx 32rpx;
  position: relative;
  overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: fixed; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.list-group {
  position: relative; z-index: 1; margin-bottom: 48rpx;
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;
  
  &:nth-child(even) { animation-delay: 0.1s; }
}

.group-title {
  display: flex; align-items: center; margin-bottom: 24rpx; padding-left: 12rpx;
  
  .title-icon {
    font-size: 32rpx; color: var(--brand); margin-right: 16rpx;
    background: rgba(191,162,219,0.2); width: 56rpx; height: 56rpx;
    display: flex; justify-content: center; align-items: center; border-radius: 12rpx;
  }
  text { font-size: 32rpx; font-weight: 800; color: var(--text-title); letter-spacing: 0.02em; }
}

.group-card {
  background: linear-gradient(145deg, rgba(255,255,255,0.9) 0%, rgba(255,255,255,0.4) 100%);
  backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx; padding: 10rpx 16rpx;
  box-shadow: 0 16rpx 32rpx rgba(191,162,219,0.15), inset 0 4rpx 8rpx rgba(255,255,255,0.9);
  border: 1px solid rgba(255,255,255,0.8);
}

.question-item {
  display: flex; justify-content: space-between; align-items: center;
  padding: 32rpx 24rpx; border-bottom: 1px dashed rgba(191,162,219,0.3);
  transition: background 0.2s; border-radius: 24rpx;
  
  &:last-child { border-bottom: none; }
  &.question-hover { background: rgba(255,255,255,0.9); }

  .question-text { font-size: 30rpx; color: var(--text-body); font-weight: 600; }
  .question-arrow { font-size: 40rpx; color: var(--text-muted); font-weight: 300; margin-left: auto; }
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.dark-mode {
  .group-card { background: rgba(30,41,59,0.6); border-color: rgba(255,255,255,0.1); }
  .question-item.question-hover { background: rgba(15,23,42,0.8); }
}
</style>
