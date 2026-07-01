import request from '@/utils/request'
import { getToken } from '@/utils/auth'

// 查询销售跟进 Agent 开关状态
export function getSalesAgentStatus() {
  return request({
    url: '/system/agent/sales/status',
    method: 'get'
  })
}

// 查询销售跟进 Agent 闭环指标
export function getSalesAgentClosureMetrics(query) {
  return request({
    url: '/system/agent/sales/closure-metrics',
    method: 'get',
    params: query
  })
}

// 查询今日优先跟进客户
export function getTodayPriority(query) {
  return request({
    url: '/system/agent/sales/today-priority',
    method: 'get',
    params: query,
    timeout: 45000
  })
}

// 查询沉默客户唤醒建议
export function getSilentCustomers(query) {
  return request({
    url: '/system/agent/sales/silent-customers',
    method: 'get',
    params: query
  })
}

// 查询 LLM 网关状态
export function getSalesAgentLlmStatus() {
  return request({
    url: '/system/agent/sales/llm/status',
    method: 'get'
  })
}

// 销售跟进 Agent 对话
export function chatWithSalesAgent(data) {
  return request({
    url: '/system/agent/sales/chat',
    method: 'post',
    data: data
  })
}

// 销售跟进 Agent 流式对话
export async function chatWithSalesAgentStream(data, onEvent, options = {}) {
  const baseApi = import.meta.env.VITE_APP_BASE_API || ''
  const response = await fetch(baseApi + '/system/agent/sales/chat/stream', {
    method: 'POST',
    signal: options.signal,
    headers: {
      'Accept': 'text/event-stream',
      'Cache-Control': 'no-cache',
      'Content-Type': 'application/json;charset=utf-8',
      'Authorization': 'Bearer ' + getToken()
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

// 生成销售跟进草稿（仅草稿，不写入正式跟进记录）
export function generateSalesFollowDraft(data) {
  return request({
    url: '/system/agent/sales/follow-draft',
    method: 'post',
    data: data
  })
}

// 基于指定通话记录生成销售跟进草稿（仅草稿，不写入正式跟进记录）
export function generateAudioFollowDraft(data) {
  return request({
    url: '/system/agent/sales/audio-follow-draft',
    method: 'post',
    data: data
  })
}

// 标记采纳 Agent 建议，可选创建待办草稿
export function adoptSalesAgentSuggestion(data) {
  return request({
    url: '/system/agent/sales/adopt',
    method: 'post',
    data: data
  })
}

// 创建 Agent 人工确认单，适用于高风险或自动化动作执行前确认
export function requestSalesAgentApproval(data) {
  return request({
    url: '/system/agent/sales/approval-request',
    method: 'post',
    data: data
  })
}

// 查询当前用户的 Agent 人工确认单
export function listSalesAgentApprovals(query) {
  return request({
    url: '/system/agent/sales/approvals',
    method: 'get',
    params: query
  })
}

// 批准并执行 Agent 人工确认单
export function approveSalesAgentApproval(approvalId) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/approve',
    method: 'post'
  })
}

// 驳回 Agent 人工确认单
export function rejectSalesAgentApproval(approvalId, data) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/reject',
    method: 'post',
    data: data
  })
}

// 取消 Agent 人工确认单
export function cancelSalesAgentApproval(approvalId, data) {
  return request({
    url: '/system/agent/sales/approvals/' + approvalId + '/cancel',
    method: 'post',
    data: data
  })
}

// 记录 Agent 推荐反馈，例如暂不跟进
export function recordSalesAgentFeedback(data) {
  return request({
    url: '/system/agent/sales/feedback',
    method: 'post',
    data: data
  })
}

// 查询已暂不跟进的 Agent 推荐
export function listIgnoredSalesAgentFeedback(query) {
  return request({
    url: '/system/agent/sales/feedback/ignored',
    method: 'get',
    params: query
  })
}

// 恢复已暂不跟进的 Agent 推荐
export function restoreSalesAgentFeedback(data) {
  return request({
    url: '/system/agent/sales/feedback/restore',
    method: 'post',
    data: data
  })
}

// 获取 Agent 跟进待办转正式跟进记录的预填内容
export function getSalesAgentFollowPrefill(query) {
  return request({
    url: '/system/agent/sales/follow-prefill',
    method: 'get',
    params: query
  })
}

// 查询当前用户 Agent 会话列表
export function listSalesAgentConversations(query) {
  return request({
    url: '/system/agent/sales/conversations',
    method: 'get',
    params: query
  })
}

// 查询 Agent 会话消息
export function listSalesAgentMessages(conversationId) {
  return request({
    url: '/system/agent/sales/conversations/' + conversationId + '/messages',
    method: 'get'
  })
}

// 查询 Agent 运行步骤，用于审计流式分析过程
export function listSalesAgentRunSteps(runId, query) {
  return request({
    url: '/system/agent/sales/runs/' + runId + '/steps',
    method: 'get',
    params: query
  })
}

// 归档当前用户的 Agent 会话
export function archiveSalesAgentConversation(conversationId) {
  return request({
    url: '/system/agent/sales/conversations/' + conversationId,
    method: 'delete'
  })
}
