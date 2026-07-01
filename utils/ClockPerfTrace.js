const STORAGE_LAST_CLOCK_PERF_TRACE = 'clock_perf_last_trace'

function nowMs() {
  try {
    if (typeof performance !== 'undefined' && typeof performance.now === 'function') {
      return performance.now()
    }
  } catch (e) {}
  return Date.now()
}

function wallTime() {
  return new Date().toISOString()
}

function roundMs(value) {
  return Math.round(Number(value || 0))
}

function normalizeError(error) {
  if (!error) return ''
  return String(error.errMsg || error.msg || error.message || error).replace(/\s+/g, ' ').slice(0, 160)
}

function outputClockPerfSummary(summary) {
  try {
    console.warn('[clock-perf-summary]', summary)
    if (console.table && Array.isArray(summary.steps)) {
      console.table(summary.steps.map(step => ({
        step: step.name,
        status: step.status,
        durationMs: step.durationMs,
        startedAt: step.startedAt,
        detail: step.detail || ''
      })))
    }
  } catch (e) {}

  try {
    uni.setStorageSync(STORAGE_LAST_CLOCK_PERF_TRACE, summary)
    uni.$emit('clockPerfTrace', summary)
  } catch (e) {}
}

export function createClockPerfTrace(flow = 'clock', meta = {}) {
  const traceId = `clock-perf-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
  const startedAtMs = nowMs()
  const startedAt = wallTime()
  const steps = []
  let finished = false

  function addStep(name, started, status, extra = {}) {
    const step = {
      name,
      status,
      durationMs: roundMs(nowMs() - started),
      startedAt: extra.startedAt || '',
      detail: extra.detail || ''
    }
    if (extra.error) {
      step.error = normalizeError(extra.error)
    }
    steps.push(step)
    return step
  }

  async function measure(name, fn, extra = {}) {
    const started = nowMs()
    const startedAtText = wallTime()
    try {
      const result = await fn()
      addStep(name, started, 'ok', {
        ...extra,
        startedAt: startedAtText
      })
      return result
    } catch (error) {
      addStep(name, started, 'error', {
        ...extra,
        startedAt: startedAtText,
        error
      })
      throw error
    }
  }

  function mark(name, extra = {}) {
    steps.push({
      name,
      status: extra.status || 'mark',
      durationMs: 0,
      startedAt: wallTime(),
      detail: extra.detail || ''
    })
  }

  function finish(status = 'done', extra = {}) {
    if (finished) return null
    finished = true
    const summary = {
      traceId,
      flow,
      status,
      startedAt,
      finishedAt: wallTime(),
      totalMs: roundMs(nowMs() - startedAtMs),
      platform: meta.platform || '',
      clockType: meta.clockType || '',
      steps,
      extra
    }
    outputClockPerfSummary(summary)
    return summary
  }

  return {
    traceId,
    measure,
    mark,
    finish
  }
}

export function getLastClockPerfTrace() {
  try {
    return uni.getStorageSync(STORAGE_LAST_CLOCK_PERF_TRACE) || null
  } catch (e) {
    return null
  }
}
