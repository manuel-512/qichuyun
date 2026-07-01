import request from '@/utils/request'
import config from '@/config'
import { getToken } from '@/utils/auth'

export function getSalesAgentStatus() {
  return request({
    url: '/system/agent/sales/status',
    method: 'get'
  })
}

export function getSalesAgentClosureMetrics(query) {
  return request({
    url: '/system/agent/sales/closure-metrics',
    method: 'get',
    params: query
  })
}

export function getTodayPriority(query) {
  return request({
    url: '/system/agent/sales/today-priority',
    method: 'get',
    params: query,
    timeout: 45000
  })
}

export function getSilentCustomers(query) {
  return request({
    url: '/system/agent/sales/silent-customers',
    method: 'get',
    params: query,
    timeout: 45000
  })
}

export function getSalesAgentLlmStatus() {
  return request({
    url: '/system/agent/sales/llm/status',
    method: 'get'
  })
}

export function chatWithSalesAgent(data) {
  return request({
    url: '/system/agent/sales/chat',
    method: 'post',
    data,
    timeout: 60000
  })
}

export async function chatWithSalesAgentStream(data, onEvent, options = {}) {
  if (canUsePlusStream()) {
    try {
      return await chatWithPlusStream(data, onEvent, options)
    } catch (e) {
      if (!canUseUniChunkStream() && !canUseFetchStream()) throw e
    }
  }
  if (canUseUniChunkStream()) {
    try {
      return await chatWithUniChunkStream(data, onEvent, options)
    } catch (e) {
      if (!canUseFetchStream()) throw e
    }
  }
  if (canUseFetchStream()) {
    return chatWithFetchStream(data, onEvent, options)
  }
  throw new Error('当前端不支持流式响应')
}

function chatWithPlusStream(data, onEvent, options = {}) {
  return new Promise((resolve, reject) => {
    const xhr = new plus.net.XMLHttpRequest()
    let processedLength = 0
    let buffer = ''
    let settled = false
    xhr.onreadystatechange = () => {
      if (xhr.readyState === 2) {
        const status = xhr.status || 200
        if (status < 200 || status >= 300) {
          settled = true
          reject(new Error('流式接口连接失败'))
        }
      }
      if (xhr.readyState === 3 || xhr.readyState === 4) {
        const text = String(xhr.responseText || '')
        if (text.length > processedLength) {
          options.onChunk?.({ transport: 'plus-xhr', size: text.length - processedLength })
          buffer += text.slice(processedLength)
          processedLength = text.length
          buffer = flushSseBuffer(buffer, onEvent)
        }
      }
      if (xhr.readyState === 4 && !settled) {
        if (buffer.trim()) {
          emitSsePart(buffer, onEvent)
        }
        settled = true
        resolve()
      }
    }
    xhr.onerror = error => {
      if (!settled) {
        settled = true
        reject(error || new Error('流式接口连接失败'))
      }
    }
    if (options.signal && typeof options.signal.addEventListener === 'function') {
      options.signal.addEventListener('abort', () => {
        try { xhr.abort() } catch (e) {}
        if (!settled) {
          settled = true
          reject(new Error('流式请求已取消'))
        }
      }, { once: true })
    }
    xhr.open('POST', config.baseUrl + '/system/agent/sales/chat/stream')
    xhr.setRequestHeader('Accept', 'text/event-stream')
    xhr.setRequestHeader('Cache-Control', 'no-cache')
    xhr.setRequestHeader('Content-Type', 'application/json;charset=utf-8')
    xhr.setRequestHeader('Authorization', 'Bearer ' + getToken())
    xhr.send(JSON.stringify(data || {}))
  })
}

async function chatWithFetchStream(data, onEvent, options = {}) {
  const response = await fetch(config.baseUrl + '/system/agent/sales/chat/stream', {
    method: 'POST',
    signal: options.signal,
    headers: {
      Accept: 'text/event-stream',
      'Cache-Control': 'no-cache',
      'Content-Type': 'application/json;charset=utf-8',
      Authorization: 'Bearer ' + getToken()
    },
    body: JSON.stringify(data || {})
  })
  if (!response.ok || !response.body) {
    throw new Error('流式接口连接失败')
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    options.onChunk?.({ transport: 'fetch-stream', size: value?.byteLength || 0 })
    buffer += decoder.decode(value, { stream: true })
    const parts = buffer.split(/\r?\n\r?\n/)
    buffer = parts.pop() || ''
    parts.forEach(part => emitSsePart(part, onEvent))
  }
  buffer += decoder.decode()
  if (buffer.trim()) {
    emitSsePart(buffer, onEvent)
  }
}

function chatWithUniChunkStream(data, onEvent, options = {}) {
  return new Promise((resolve, reject) => {
    let buffer = ''
    let settled = false
    const decoder = createChunkDecoder()
    const requestTask = uni.request({
      url: config.baseUrl + '/system/agent/sales/chat/stream',
      method: 'POST',
      data: data || {},
      timeout: options.timeout || 60000,
      enableChunked: true,
      responseType: 'text',
      header: {
        Accept: 'text/event-stream',
        'Cache-Control': 'no-cache',
        'Content-Type': 'application/json;charset=utf-8',
        Authorization: 'Bearer ' + getToken()
      },
      success: response => {
        const statusCode = response.statusCode || 200
        if (statusCode < 200 || statusCode >= 300) {
          reject(new Error('流式接口连接失败'))
          return
        }
        if (response.data && !buffer.trim()) {
          buffer += normalizeChunkText(response.data, decoder)
          buffer = flushSseBuffer(buffer, onEvent)
        }
        buffer += flushChunkDecoder(decoder)
        if (buffer.trim()) {
          emitSsePart(buffer, onEvent)
          buffer = ''
        }
        settled = true
        resolve()
      },
      fail: error => {
        reject(error)
      }
    })
    if (options.signal && typeof options.signal.addEventListener === 'function') {
      options.signal.addEventListener('abort', () => {
        requestTask?.abort?.()
        reject(new Error('流式请求已取消'))
      }, { once: true })
    }
    if (!requestTask || typeof requestTask.onChunkReceived !== 'function') {
      requestTask?.abort?.()
      reject(new Error('当前端不支持分块流式响应'))
      return
    }
    requestTask.onChunkReceived(response => {
      if (settled) return
      options.onChunk?.({ transport: 'uni-chunk', size: response?.data?.byteLength || String(response?.data || '').length || 0 })
      buffer += normalizeChunkText(response.data, decoder)
      buffer = flushSseBuffer(buffer, onEvent)
    })
  })
}

function canUseFetchStream() {
  return typeof fetch === 'function'
    && typeof ReadableStream !== 'undefined'
    && typeof TextDecoder !== 'undefined'
}

function canUsePlusStream() {
  return typeof plus !== 'undefined'
    && plus.net
    && typeof plus.net.XMLHttpRequest === 'function'
}

function canUseUniChunkStream() {
  return typeof uni !== 'undefined' && typeof uni.request === 'function'
}

function flushSseBuffer(buffer, onEvent) {
  const parts = buffer.split(/\r?\n\r?\n/)
  const rest = parts.pop() || ''
  parts.forEach(part => emitSsePart(part, onEvent))
  return rest
}

function createChunkDecoder() {
  return typeof TextDecoder !== 'undefined' ? new TextDecoder('utf-8') : null
}

function flushChunkDecoder(decoder) {
  if (!decoder) return ''
  try {
    return decoder.decode()
  } catch (e) {
    return ''
  }
}

function normalizeChunkText(value, decoder = null) {
  if (!value) return ''
  if (typeof value === 'string') return value
  if (value instanceof ArrayBuffer) {
    if (decoder) {
      return decoder.decode(value, { stream: true })
    }
    return arrayBufferToUtf8(value)
  }
  return String(value || '')
}

function arrayBufferToUtf8(buffer) {
  const bytes = new Uint8Array(buffer)
  let encoded = ''
  bytes.forEach(byte => {
    encoded += '%' + byte.toString(16).padStart(2, '0')
  })
  try {
    return decodeURIComponent(encoded)
  } catch (e) {
    return ''
  }
}

function emitSsePart(part, onEvent) {
  if (!part || typeof onEvent !== 'function') return
  const lines = part.split(/\r?\n/)
  let eventName = 'message'
  const dataLines = []
  lines.forEach(line => {
    if (line.startsWith('event:')) {
      eventName = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      dataLines.push(normalizeSseDataLine(line.slice(5)))
    }
  })
  if (!dataLines.length) return
  const rawData = dataLines.join('\n')
  let payload = rawData
  try {
    payload = JSON.parse(rawData)
  } catch (e) {}
  onEvent({ event: eventName, data: payload })
}

function normalizeSseDataLine(value) {
  const text = String(value || '')
  return text.startsWith(' ') ? text.slice(1) : text
}

export function generateSalesFollowDraft(data) {
  return request({
    url: '/system/agent/sales/follow-draft',
    method: 'post',
    data,
    timeout: 60000
  })
}

export function generateAudioFollowDraft(data) {
  return request({
    url: '/system/agent/sales/audio-follow-draft',
    method: 'post',
    data,
    timeout: 60000
  })
}

export function adoptSalesAgentSuggestion(data) {
  return request({
    url: '/system/agent/sales/adopt',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function requestSalesAgentApproval(data) {
  return request({
    url: '/system/agent/sales/approval-request',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function listSalesAgentApprovals(query) {
  return request({
    url: '/system/agent/sales/approvals',
    method: 'get',
    params: query
  })
}

export function approveSalesAgentApproval(approvalId) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/approve',
    method: 'post',
    timeout: 30000
  })
}

export function rejectSalesAgentApproval(approvalId, data) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/reject',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function cancelSalesAgentApproval(approvalId, data) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/cancel',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function recordSalesAgentFeedback(data) {
  return request({
    url: '/system/agent/sales/feedback',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function listIgnoredSalesAgentFeedback(query) {
  return request({
    url: '/system/agent/sales/feedback/ignored',
    method: 'get',
    params: query
  })
}

export function restoreSalesAgentFeedback(data) {
  return request({
    url: '/system/agent/sales/feedback/restore',
    method: 'post',
    data,
    timeout: 30000
  })
}

export function getSalesAgentFollowPrefill(query) {
  return request({
    url: '/system/agent/sales/follow-prefill',
    method: 'get',
    params: query
  })
}

export function listSalesAgentConversations(query) {
  return request({
    url: '/system/agent/sales/conversations',
    method: 'get',
    params: query
  })
}

export function listSalesAgentMessages(conversationId) {
  return request({
    url: '/system/agent/sales/conversations/' + conversationId + '/messages',
    method: 'get'
  })
}

export function listSalesAgentRunSteps(runId, query) {
  return request({
    url: '/system/agent/sales/runs/' + runId + '/steps',
    method: 'get',
    params: query
  })
}

export function archiveSalesAgentConversation(conversationId) {
  return request({
    url: '/system/agent/sales/conversations/' + conversationId,
    method: 'delete'
  })
}

export function normalizeRecommendationRows(response) {
  const data = response?.data || {}
  const rows = Array.isArray(data.rows) ? data.rows : []
  return rows.map(normalizeRecommendationRow)
}

export function normalizeRecommendationRow(row) {
  if (!row || typeof row !== 'object') return row
  const silentDays = row.silentDays ?? row.daysSinceLastFollow ?? null
  const ruleScore = row.ruleScore ?? row.priorityScore ?? row.aiScore ?? null
  return {
    ...row,
    silentDays,
    daysSinceLastFollow: row.daysSinceLastFollow ?? silentDays,
    ruleScore,
    priorityScore: row.priorityScore ?? ruleScore,
    reasons: Array.isArray(row.reasons) ? row.reasons.filter(Boolean) : [],
    risks: Array.isArray(row.risks) ? row.risks.filter(Boolean) : [],
    evidenceFields: Array.isArray(row.evidenceFields) ? row.evidenceFields.filter(Boolean) : [],
    missingInfo: Array.isArray(row.missingInfo) ? row.missingInfo.filter(Boolean) : [],
    manualCheckItems: Array.isArray(row.manualCheckItems) ? row.manualCheckItems.filter(Boolean) : [],
    riskWarnings: Array.isArray(row.riskWarnings) ? row.riskWarnings.filter(Boolean) : []
  }
}

export function formatPriorityLevel(level) {
  const levelMap = {
    high: '高优先',
    medium: '中优先',
    low: '低优先'
  }
  return levelMap[level] || '待判断'
}
