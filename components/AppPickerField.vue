<template>
  <view class="app-picker-host">
    <view class="app-picker-trigger" @click="open">
      <slot :label="displayLabel" :value="innerValue" :placeholder="placeholder">
        <view class="app-picker-default">
          <text class="app-picker-default-label" :class="{ placeholder: !displayLabel }">{{ displayLabel || placeholder }}</text>
          <text class="app-picker-default-arrow">›</text>
        </view>
      </slot>
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { hasOverlayHost, openOverlayPicker } from '@/utils/AppOverlayBus'

const props = defineProps({
  modelValue: { default: '' },
  type: { type: String, default: 'select' },
  title: { type: String, default: '' },
  placeholder: { type: String, default: '请选择' },
  options: { type: Array, default: () => [] },
  rangeKey: { type: String, default: 'label' },
  valueKey: { type: String, default: 'value' },
  fields: { type: String, default: '' },
  end: { type: String, default: '' },
  minuteStep: { type: Number, default: 5 }
})

const emit = defineEmits(['update:modelValue', 'change', 'change-item'])

const innerValue = ref(props.modelValue || '')

const normalizedType = computed(() => props.fields === 'month' ? 'month' : props.type)

const normalizedOptions = computed(() => props.options.map((item, index) => {
  if (typeof item === 'string' || typeof item === 'number') {
    return { label: String(item), value: item, raw: item, index }
  }
  return {
    label: String(item?.[props.rangeKey] ?? item?.label ?? item?.name ?? item?.value ?? ''),
    value: item?.[props.valueKey] ?? item?.value ?? item?.id ?? index,
    raw: item,
    index
  }
}))

const displayLabel = computed(() => {
  const value = props.modelValue
  if (normalizedType.value === 'select') {
    return normalizedOptions.value.find(item => String(item.value) === String(value))?.label || ''
  }
  return value ? String(value) : ''
})

watch(() => props.modelValue, value => {
  innerValue.value = value || ''
})

async function open() {
  if (!hasOverlayHost()) {
    uni.showToast({ title: '当前页面缺少选择器承载层', icon: 'none' })
    return
  }

  const result = await openOverlayPicker({
    modelValue: props.modelValue,
    type: normalizedType.value,
    title: props.title,
    placeholder: props.placeholder,
    options: props.options,
    rangeKey: props.rangeKey,
    valueKey: props.valueKey,
    fields: props.fields,
    end: props.end,
    minuteStep: props.minuteStep
  })

  if (!result.confirmed) return
  innerValue.value = result.value
  emit('update:modelValue', result.value)
  emit('change', result.event)
  if (result.item !== undefined || result.index !== undefined) {
    emit('change-item', { item: result.item, index: result.index, value: result.value })
  }
}
</script>

<style lang="scss" scoped>
.app-picker-host {
  display: block;
}

.app-picker-trigger {
  display: block;
}

.app-picker-default {
  min-height: 84rpx;
  padding: 0 24rpx;
  border: 1rpx solid #e5e7eb;
  border-radius: 16rpx;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.app-picker-default-label {
  min-width: 0;
  color: #111827;
  font-size: 27rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-picker-default-label.placeholder {
  color: #98a2b3;
}

.app-picker-default-arrow {
  color: #98a2b3;
  font-size: 36rpx;
  line-height: 1;
}
</style>
