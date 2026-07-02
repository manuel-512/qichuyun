import { describe, it, expect } from 'vitest'
import {
  normalizeRecommendationRows,
  findRecommendationByCustomerId,
  formatPriorityLevel,
  formatRecommendationSource,
  firstText
} from '@/utils/salesAgentRecommendation'

describe('salesAgentRecommendation 工具函数', () => {
  it('normalizeRecommendationRows 返回安全数组', () => {
    expect(normalizeRecommendationRows({ data: { rows: [{ customerId: 1 }] } })).toHaveLength(1)
    expect(normalizeRecommendationRows({ data: { rows: null } })).toEqual([])
    expect(normalizeRecommendationRows(null)).toEqual([])
  })

  it('findRecommendationByCustomerId 支持数字和字符串ID匹配', () => {
    const rows = [{ customerId: 1 }, { customerId: '2' }]
    expect(findRecommendationByCustomerId(rows, '1')).toEqual({ customerId: 1 })
    expect(findRecommendationByCustomerId(rows, 2)).toEqual({ customerId: '2' })
    expect(findRecommendationByCustomerId(rows, 3)).toBeNull()
  })

  it('格式化优先级和推荐来源', () => {
    expect(formatPriorityLevel('high')).toBe('高优先级')
    expect(formatPriorityLevel('unknown')).toBe('待判断')
    expect(formatRecommendationSource('llm_rerank')).toBe('AI综合重排')
    expect(formatRecommendationSource('fallback_rule')).toBe('规则兜底')
  })

  it('firstText 合并文案并提供兜底', () => {
    expect(firstText(['原因A', '原因B'])).toBe('原因A；原因B')
    expect(firstText([], '暂无原因')).toBe('暂无原因')
    expect(firstText(null)).toBe('暂无')
  })
})
