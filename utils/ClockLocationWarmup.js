import { getToken } from '@/utils/auth'
import { useUserStore } from '@/store/modules/user'
import LocationService from '@/utils/LocationServiceV2.js'

const STORAGE_KEY = 'clock_location_warmup_v1'
const DEFAULT_MAX_AGE_MS = 30000
const WARMUP_MIN_INTERVAL_MS = 45000

let memoryLocation = null
let warmupInFlight = null
let lastWarmupAttemptAt = 0

function nowMs() {
  return Date.now()
}

function toNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

function normalizeLocation(location = {}, source = '') {
  const latitude = toNumber(location.latitude)
  const longitude = toNumber(location.longitude)
  if (!latitude || !longitude) return null

  return {
    latitude,
    longitude,
    accuracy: toNumber(location.accuracy || location.horizontalAccuracy),
    horizontalAccuracy: toNumber(location.horizontalAccuracy || location.accuracy),
    speed: toNumber(location.speed),
    altitude: toNumber(location.altitude),
    address: typeof location.address === 'string' ? location.address : '',
    provider: location.provider || '',
    isFromMockProvider: location.isFromMockProvider === true,
    isMocked: location.isMocked === true,
    timestamp: toNumber(location.timestamp) || nowMs(),
    warmedAt: nowMs(),
    source
  }
}

function readStoredLocation() {
  try {
    return uni.getStorageSync(STORAGE_KEY) || null
  } catch (e) {
    return null
  }
}

function writeStoredLocation(location) {
  try {
    uni.setStorageSync(STORAGE_KEY, location)
  } catch (e) {}
}

function hasSession() {
  try {
    const userStore = useUserStore()
    return !!(userStore.id && getToken())
  } catch (e) {
    return false
  }
}

export function rememberClockLocation(location = {}, source = 'manual') {
  const normalized = normalizeLocation(location, source)
  if (!normalized) return null
  memoryLocation = normalized
  writeStoredLocation(normalized)
  return normalized
}

export function getWarmClockLocation(options = {}) {
  const maxAgeMs = Number(options.maxAgeMs || DEFAULT_MAX_AGE_MS)
  const candidate = memoryLocation || readStoredLocation()
  if (!candidate) return null

  const warmedAt = Number(candidate.warmedAt || candidate.timestamp || 0)
  if (!warmedAt || nowMs() - warmedAt > maxAgeMs) return null

  const normalized = normalizeLocation(candidate, candidate.source || 'cache')
  if (!normalized) return null
  normalized.warmedAt = warmedAt
  memoryLocation = normalized
  return normalized
}

export function warmClockLocation(options = {}) {
  const force = options.force === true
  const reason = options.reason || 'foreground'
  const requireSession = options.requireSession !== false
  const now = nowMs()

  if (requireSession && !hasSession()) {
    return Promise.resolve(null)
  }
  if (!force && now - lastWarmupAttemptAt < WARMUP_MIN_INTERVAL_MS) {
    return Promise.resolve(getWarmClockLocation())
  }
  if (warmupInFlight) {
    return warmupInFlight
  }

  lastWarmupAttemptAt = now
  warmupInFlight = LocationService.getCurrentLocation()
    .then(location => rememberClockLocation(location, reason))
    .catch(error => {
      console.warn('[clock-location-warmup] skipped:', error?.errMsg || error?.message || error)
      return null
    })
    .finally(() => {
      warmupInFlight = null
    })

  return warmupInFlight
}

export function clearClockLocationWarmup() {
  memoryLocation = null
  try {
    uni.removeStorageSync(STORAGE_KEY)
  } catch (e) {}
}
