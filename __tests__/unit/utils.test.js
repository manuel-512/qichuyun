const { describe, it, expect } = require('@jest/globals')

describe('uni-app 工具函数测试', () => {
  it('应该正确格式化时间', () => {
    const formatTime = (date) => {
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }

    const date = new Date('2026-03-10')
    expect(formatTime(date)).toBe('2026-03-10')
  })
})
