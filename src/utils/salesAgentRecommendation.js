export function normalizeRecommendationRows(response) {
  const data = response?.data || {}
  const rows = Array.isArray(data.rows) ? data.rows : []
  return rows.map(normalizeRecommendationRow)
}

export function normalizeRecommendationRow(row) {
  if (!row || typeof row !== 'object') {
    return row
  }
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
    manualCheckItems: Array.isArray(row.manualCheckItems) ? row.manualCheckItems.filter(Boolean) : []
  }
}

export function findRecommendationByCustomerId(rows, customerId) {
  if (!Array.isArray(rows) || customerId == null) {
    return null
  }
  const targetId = String(customerId)
  return rows.find(item => String(item.customerId) === targetId) || null
}

export function formatPriorityLevel(level) {
  const levelMap = {
    high: '高优先级',
    medium: '中优先级',
    low: '低优先级'
  }
  return levelMap[level] || '待判断'
}

export function formatRecommendationSource(source) {
  const sourceMap = {
    llm_rerank: 'AI综合重排',
    llm_enriched: 'AI补充建议',
    fallback_rule: '规则兜底',
    rule_fallback: '规则兜底',
    rule_only: '规则推荐',
    rule: '规则推荐'
  }
  return sourceMap[source] || '系统推荐'
}

export function firstText(values, fallback = '暂无') {
  if (Array.isArray(values) && values.length > 0) {
    return values.filter(Boolean).join('；')
  }
  return fallback
}
