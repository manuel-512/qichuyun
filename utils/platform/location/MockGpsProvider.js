import { featureSupported } from '../result.js'

const DEFAULT_TRACK = [
  { latitude: 30.274084, longitude: 120.15507, accuracy: 18 },
  { latitude: 30.274384, longitude: 120.15537, accuracy: 20 },
  { latitude: 30.274684, longitude: 120.15567, accuracy: 22 }
]

class MockGpsProvider {
  constructor() {
    this._running = false
    this._timer = null
    this._index = 0
    this._lastLocation = null
  }

  _nextLocation(track = DEFAULT_TRACK) {
    const source = Array.isArray(track) && track.length ? track : DEFAULT_TRACK
    const point = source[this._index % source.length]
    this._index += 1
    this._lastLocation = {
      ...point,
      altitude: Number(point.altitude || 0),
      speed: Number(point.speed || 0),
      timestamp: Date.now(),
      coordinateSystem: point.coordinateSystem || 'gcj02',
      provider: 'mock-gps',
      platform: 'harmony'
    }
    return this._lastLocation
  }

  startTracking(options = {}) {
    const interval = Number(options.interval || 15000)
    const safeInterval = Number.isFinite(interval) && interval > 0 ? interval : 15000
    const track = options.track

    this.stopTracking()
    this._running = true
    const emit = () => {
      const location = this._nextLocation(track)
      if (typeof options.callback === 'function') {
        options.callback(location)
      }
    }
    emit()
    this._timer = setInterval(emit, safeInterval)

    return featureSupported({
      started: true,
      provider: 'mock-gps',
      interval: safeInterval
    })
  }

  stopTracking() {
    if (this._timer) {
      clearInterval(this._timer)
      this._timer = null
    }
    this._running = false
    return featureSupported({ stopped: true, provider: 'mock-gps' })
  }

  getCurrentLocation() {
    return Promise.resolve(this._lastLocation || this._nextLocation())
  }

  getState() {
    return {
      running: this._running,
      lastLocation: this._lastLocation,
      provider: 'mock-gps'
    }
  }
}

export default new MockGpsProvider()
