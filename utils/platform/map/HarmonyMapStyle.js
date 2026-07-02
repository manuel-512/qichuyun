import { isHarmonyRuntime } from '../runtime.js'

const DEFAULT_MARKER_SIZE = Object.freeze({
  company: { width: 36, height: 36 },
  user: { width: 28, height: 28 },
  endpoint: { width: 1, height: 1 }
})

const HARMONY_MARKER_SIZE = Object.freeze({
  company: { width: 22, height: 22 },
  user: { width: 18, height: 18 },
  endpoint: { width: 1, height: 1 }
})

export function shouldShowNativeMapLocation() {
  return !isHarmonyRuntime()
}

export function getMapMarkerSize(type) {
  const sizes = isHarmonyRuntime() ? HARMONY_MARKER_SIZE : DEFAULT_MARKER_SIZE
  return sizes[type] || DEFAULT_MARKER_SIZE[type] || { width: 24, height: 24 }
}

export function normalizeMapCallout(callout = {}) {
  if (!isHarmonyRuntime()) return callout
  return {
    ...callout,
    fontSize: Math.max(11, Number(callout.fontSize || 13) - 1),
    borderRadius: Math.max(8, Number(callout.borderRadius || 10) - 2),
    padding: Math.max(5, Number(callout.padding || 8) - 3)
  }
}

export function normalizeMapCircle(circle = {}, type = 'main') {
  if (!isHarmonyRuntime()) return circle
  const styles = {
    outer: {
      strokeWidth: 0
    },
    main: {
      strokeWidth: 1
    },
    inner: {
      strokeWidth: 0
    },
    user: {
      radius: Math.min(Number(circle.radius || 30), 18),
      strokeWidth: 1
    }
  }
  return {
    ...circle,
    ...(styles[type] || styles.main)
  }
}

export function getMapPolylineWidth(width) {
  if (!isHarmonyRuntime()) return width
  return Math.max(2, Math.round(Number(width || 4) * 0.8))
}

export function getTrackEndpointCallout(type) {
  const isStart = type === 'start'
  const content = isHarmonyRuntime()
    ? (isStart ? '起点' : '终点')
    : (isStart ? '🟢 起点' : '🔴 终点')
  return normalizeMapCallout({
    content,
    fontSize: 13,
    borderRadius: 8,
    padding: 6,
    display: 'ALWAYS',
    bgColor: '#ffffff',
    color: isStart ? '#10b981' : '#ef4444',
    borderWidth: 1,
    borderColor: isStart ? '#d1fae5' : '#fecdd3'
  })
}
