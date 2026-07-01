import { describe, it, expect } from 'vitest'
import { parseTime, resetForm, addDateRange } from '@/utils/ruoyi'

describe('RuoYi 工具函数测试', () => {
  describe('parseTime', () => {
    it('应该正确格式化时间', () => {
      const date = new Date('2026-03-10 12:30:45')
      expect(parseTime(date)).toBe('2026-03-10 12:30:45')
    })

    it('应该支持自定义格式', () => {
      const date = new Date('2026-03-10')
      expect(parseTime(date, '{y}-{m}-{d}')).toBe('2026-03-10')
    })
  })

  describe('addDateRange', () => {
    it('应该正确添加日期范围参数', () => {
      const params = { name: 'test' }
      const dateRange = ['2026-03-01', '2026-03-10']
      const result = addDateRange(params, dateRange)
      expect(result.params.beginTime).toBe('2026-03-01')
      expect(result.params.endTime).toBe('2026-03-10')
    })
  })
})
