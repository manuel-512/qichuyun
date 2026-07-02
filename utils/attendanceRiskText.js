const DEVICE_RISK_LABELS = {
  OTHER_USER_DEVICE: '当前手机已登记在其他账号下',
  OTHER_USER_PRIMARY_DEVICE: '使用他人主考勤手机',
  NON_PRIMARY_DEVICE: '使用非主设备打卡',
  UNKNOWN_TRUSTED_DEVICE: '当前手机没有考勤记录',
  CURRENT_DEVICE_NOT_ACTIVE: '当前手机待确认'
}

const PROCESS_STATUS_LABELS = {
  none: '无异常',
  pending: '待确认',
  confirmed: '已确认正常',
  rejected: '已确认异常',
  ignored: '已忽略'
}

const LOCATION_RISK_LABELS = {
  LOCATION_RISK: '定位环境异常',
  LOW_ACCURACY: '定位精度不足',
  MEDIUM_ACCURACY: '定位精度偏低',
  LOCATION_JUMP: '短时间位置跳动',
  LOCATION_JUMP_WARN: '位置跳动预警',
  IMPOSSIBLE_SPEED: '移动速度异常',
  HIGH_SPEED: '移动速度偏高',
  FAR_FROM_COMPANY: '超出考勤范围',
  DISTANCE_WARN: '距离考勤点偏远',
  MOCK_PROVIDER: '疑似虚拟定位',
  MOCK_LOCATION_ENABLED: '已开启模拟位置',
  IOS_SOFTWARE_SIMULATED_LOCATION: 'iOS 软件模拟定位',
  IOS_IMPOSSIBLE_LOCATION_JUMP: 'iOS 位置瞬移异常',
  IOS_LOCATION_ATTRIBUTE_ANOMALY: 'iOS 定位属性异常',
  SERVER_IMPOSSIBLE_LOCATION_JUMP: '位置瞬移异常',
  DEVELOPER_MODE: '开发者模式异常',
  OFFICE_WIFI_MISMATCH: '办公 Wi-Fi 不匹配',
  OFFICE_IP_MISMATCH: '办公网络不匹配',
  DEVICE_TIME_SKEW: '手机时间异常',
  DEVICE_TIME_WARN: '手机时间偏差'
}

const TECHNICAL_MESSAGE_RULES = [
  [/already\s+(bound|used)|has\s+already\s+been\s+used|another\s+account|foreign_bound/i, '当前手机已登记在其他账号下'],
  [/not\s+trusted|not\s+active|CURRENT_DEVICE_NOT_ACTIVE/i, '当前手机待确认'],
  [/verification\s+is\s+required|missing\s+trusted\s+device\s+signature|signature\s+payload|signature\s+parameters/i, '手机校验未完成，请重新打开APP后再打卡'],
  [/challenge\s+.*invalid|public\s+key\s+.*invalid|signature\s+verification\s+failed/i, '手机校验失败，请重新打开APP后再试'],
  [/challenge\s+.*expired/i, '手机校验已过期，请重新打卡'],
  [/challenge\s+.*used/i, '本次手机校验已失效，请重新打卡'],
  [/device\s+.*not\s+bound|trusted\s+device\s+.*does\s+not\s+exist|trusted\s+device\s+id\s+is\s+required/i, '当前手机没有考勤记录，请联系管理员'],
  [/unsupported\s+trusted|crypto\s+unsupported/i, '当前手机暂不支持考勤手机校验'],
  [/user\s+is\s+not\s+logged|NO_REFRESH_TOKEN/i, '登录状态已过期，请重新登录']
]

export const deviceRiskOptions = [
  { label: '当前手机已登记在其他账号下', value: 'OTHER_USER_DEVICE' },
  { label: '使用他人主考勤手机', value: 'OTHER_USER_PRIMARY_DEVICE' },
  { label: '使用非主设备打卡', value: 'NON_PRIMARY_DEVICE' },
  { label: '当前手机没有考勤记录', value: 'UNKNOWN_TRUSTED_DEVICE' },
  { label: '当前手机待确认', value: 'CURRENT_DEVICE_NOT_ACTIVE' }
]

export function formatDeviceRisk(input, fallback = '') {
  const row = typeof input === 'string' ? { deviceRiskType: input } : (input || {})
  const type = row.deviceRiskType || row.riskType || ''
  const ownerName = String(row.deviceOwnerName || row.ownerName || '').trim()
  if (type === 'OTHER_USER_PRIMARY_DEVICE' && ownerName) {
    return `使用${ownerName}的主考勤手机`
  }
  if (type === 'OTHER_USER_DEVICE' && ownerName) {
    return `当前手机已登记在${ownerName}账号下`
  }
  return DEVICE_RISK_LABELS[type] || fallback || sanitizeBackendMessage(type, '疑似异常设备打卡')
}

export function buildClockDeviceRiskMessage(check = {}) {
  const reason = formatDeviceRisk(check, '当前手机不是你的主考勤手机')
  const requirements = []
  if (check.requirePhoto) requirements.push('拍摄现场照片')
  if (check.requireRemark) requirements.push('填写原因')
  const proofText = requirements.length ? `，请${requirements.join('并')}` : ''
  return `${reason}。继续打卡会留下异常记录${proofText}。`
}

export function formatAbnormalProcessStatus(value) {
  return PROCESS_STATUS_LABELS[value] || sanitizeBackendMessage(value, '待确认')
}

export function formatRiskLevel(level) {
  return ({ low: '低风险', medium: '中风险', high: '高风险' })[level] || '待确认'
}

export function formatLocationRiskSummary(record = {}) {
  const rawItems = `${record.riskTypes || ''},${record.riskFlags || ''}`
    .split(',')
    .map(item => item.trim())
    .filter(Boolean)
  const labels = rawItems.map(item => LOCATION_RISK_LABELS[item] || sanitizeBackendMessage(item, item))
  return Array.from(new Set(labels)).join('、') || '定位环境异常'
}

export function formatLocationRiskConclusion(record = {}) {
  const text = formatLocationRiskSummary(record)
  const highRisk = record.riskLevel === 'high' || /虚拟定位|模拟位置|超出考勤范围/.test(text)
  return `${highRisk ? '高风险' : '疑似异常'}：${text}`
}

export function sanitizeBackendMessage(value, fallback = '操作失败，请稍后重试') {
  const text = value === undefined || value === null ? '' : String(value).trim()
  if (!text) return fallback
  if (DEVICE_RISK_LABELS[text]) return DEVICE_RISK_LABELS[text]
  for (const [pattern, replacement] of TECHNICAL_MESSAGE_RULES) {
    if (pattern.test(text)) return replacement
  }
  if (/^TRUSTED_DEVICE_|^CURRENT_DEVICE_|^UNKNOWN_TRUSTED_|^OTHER_USER_|^NON_PRIMARY_/i.test(text)) {
    return formatDeviceRisk(text, fallback)
  }
  if (/^[A-Z0-9_]+$/.test(text) && /(DEVICE|TRUSTED|SIGNATURE|CHALLENGE|FINGERPRINT)/i.test(text)) {
    return '手机校验失败，请重新打开APP后再试'
  }
  if (!/[\u4e00-\u9fa5]/.test(text) && /(device|trusted|signature|challenge|fingerprint|public key)/i.test(text)) {
    return '手机校验失败，请重新打开APP后再试'
  }
  return text
}
