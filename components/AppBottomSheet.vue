<template>
  <view v-if="modelValue" class="app-sheet-mask" @click="handleMask">
    <view class="app-sheet-panel" :style="{ maxHeight }" @click.stop>
      <view class="app-sheet-handle"></view>
      <slot></slot>
    </view>
  </view>
</template>

<script setup>
const props = defineProps({
  modelValue: { type: Boolean, default: false },
  closeOnMask: { type: Boolean, default: true },
  maxHeight: { type: String, default: '88vh' }
})

const emit = defineEmits(['update:modelValue', 'change', 'close'])

function handleMask() {
  if (!props.closeOnMask) return
  emit('update:modelValue', false)
  emit('change', { show: false })
  emit('close')
}
</script>

<style lang="scss" scoped>
.app-sheet-mask {
  position: fixed;
  inset: 0;
  z-index: 900;
  display: flex;
  align-items: flex-end;
  background: rgba(15, 23, 42, 0.42);
}

.app-sheet-panel {
  width: 100%;
  padding: 16rpx 0 calc(18rpx + env(safe-area-inset-bottom));
  border-radius: 30rpx 30rpx 0 0;
  background: #f5f7fb;
  box-sizing: border-box;
  box-shadow: 0 -16rpx 44rpx rgba(15, 23, 42, 0.14);
  overflow: hidden;
}

.app-sheet-handle {
  width: 72rpx;
  height: 8rpx;
  margin: 0 auto 16rpx;
  border-radius: 999rpx;
  background: #d0d5dd;
}
</style>
