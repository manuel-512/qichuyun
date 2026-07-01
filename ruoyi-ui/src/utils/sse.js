import { getToken } from '@/utils/auth'

export function createSseClient(path, { params = {}, onOpen, onEvent, onError } = {}) {
  let closed = false
  let retryTimer = null
  let controller = null

  const buildUrl = () => {
    const search = new URLSearchParams()
    Object.keys(params).forEach(key => {
      const value = params[key]
      if (value !== undefined && value !== null && value !== '') {
        search.append(key, value)
      }
    })
    const query = search.toString()
    return `${import.meta.env.VITE_APP_BASE_API}${path}${query ? `?${query}` : ''}`
  }

  const dispatch = (block) => {
    if (!block.trim()) return
    let event = 'message'
    const dataLines = []
    block.split(/\r?\n/).forEach(line => {
      if (line.startsWith('event:')) {
        event = line.slice(6).trim()
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).trim())
      }
    })
    if (!dataLines.length) return
    const rawData = dataLines.join('\n')
    let data = rawData
    try {
      data = JSON.parse(rawData)
    } catch (e) {
      // Keep plain text data for non-JSON events.
    }
    onEvent && onEvent({ event, data })
  }

  const scheduleReconnect = () => {
    if (closed) return
    retryTimer = window.setTimeout(connect, 5000)
  }

  const connect = async () => {
    if (closed) return
    controller = new AbortController()
    try {
      const headers = {}
      const token = getToken()
      if (token) {
        headers.Authorization = `Bearer ${token}`
      }
      const response = await fetch(buildUrl(), {
        method: 'GET',
        headers,
        signal: controller.signal
      })
      if (!response.ok || !response.body) {
        throw new Error(`SSE request failed: ${response.status}`)
      }
      onOpen && onOpen()
      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''
      while (!closed) {
        const { done, value } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })
        const blocks = buffer.split(/\r?\n\r?\n/)
        buffer = blocks.pop() || ''
        blocks.forEach(dispatch)
      }
      if (buffer) {
        dispatch(buffer)
      }
    } catch (error) {
      if (!closed) {
        onError && onError(error)
      }
    }
    scheduleReconnect()
  }

  connect()

  return {
    close() {
      closed = true
      if (retryTimer) {
        window.clearTimeout(retryTimer)
      }
      if (controller) {
        controller.abort()
      }
    }
  }
}
