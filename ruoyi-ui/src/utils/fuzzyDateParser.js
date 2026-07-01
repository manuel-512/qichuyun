/**
 * 模糊日期解析工具
 * 将"下周三"、"后天"等相对日期转换为具体日期
 */

/**
 * 解析模糊日期并转换为具体日期字符串
 * @param {string} text - 包含模糊日期的文本
 * @param {Date|string} referenceDate - 参考日期（默认为当前日期）
 * @returns {string} - 替换后的文本
 */
export function parseFuzzyDate(text, referenceDate) {
  if (!text) return text

  const today = referenceDate ? new Date(referenceDate) : new Date()
  today.setHours(0, 0, 0, 0)

  // 定义替换规则
  const rules = [
    // 今天、明天、后天
    { pattern: /今天/g, getDays: 0 },
    { pattern: /明天/g, getDays: 1 },
    { pattern: /后天/g, getDays: 2 },
    { pattern: /大后天/g, getDays: 3 },

    // 本周X
    { pattern: /本周([一二三四五六日天])/g, handler: (match, day) => getThisWeekDay(today, day) },

    // 下周X
    { pattern: /下周([一二三四五六日天])/g, handler: (match, day) => getNextWeekDay(today, day) },

    // X天后
    { pattern: /(\d+)天后/g, handler: (match, days) => addDays(today, parseInt(days)) }
  ]

  let result = text
  rules.forEach(rule => {
    if (rule.getDays !== undefined) {
      const date = addDays(today, rule.getDays)
      result = result.replace(rule.pattern, `$&(${formatDate(date)})`)
    } else if (rule.handler) {
      result = result.replace(rule.pattern, (match, ...args) => {
        const date = rule.handler(match, ...args)
        return `${match}(${formatDate(date)})`
      })
    }
  })

  return result
}

/**
 * 获取本周某天的日期
 */
function getThisWeekDay(baseDate, dayStr) {
  const dayMap = { '一': 1, '二': 2, '三': 3, '四': 4, '五': 5, '六': 6, '日': 0, '天': 0 }
  const targetDay = dayMap[dayStr]
  const currentDay = baseDate.getDay()
  const diff = targetDay - currentDay
  return addDays(baseDate, diff)
}

/**
 * 获取下周某天的日期
 */
function getNextWeekDay(baseDate, dayStr) {
  const thisWeekDate = getThisWeekDay(baseDate, dayStr)
  return addDays(thisWeekDate, 7)
}

/**
 * 增加天数
 */
function addDays(date, days) {
  const result = new Date(date)
  result.setDate(result.getDate() + days)
  return result
}

/**
 * 格式化日期为 YYYY-MM-DD
 */
function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/**
 * 从文本中提取第一个模糊日期并转换为具体日期
 * @param {string} text - 包含模糊日期的文本
 * @returns {string|null} - 返回 YYYY-MM-DD 格式的日期,如果没有找到则返回 null
 */
export function extractFirstDate(text) {
  if (!text) return null

  const today = new Date()
  today.setHours(0, 0, 0, 0)

  // 按优先级匹配
  const patterns = [
    { regex: /今天/, getDays: 0 },
    { regex: /明天/, getDays: 1 },
    { regex: /后天/, getDays: 2 },
    { regex: /大后天/, getDays: 3 },
    { regex: /本周([一二三四五六日天])/, handler: (match) => getThisWeekDay(today, match[1]) },
    { regex: /下周([一二三四五六日天])/, handler: (match) => getNextWeekDay(today, match[1]) },
    { regex: /(\d+)天后/, handler: (match) => addDays(today, parseInt(match[1])) }
  ]

  for (const pattern of patterns) {
    const match = text.match(pattern.regex)
    if (match) {
      if (pattern.getDays !== undefined) {
        return formatDate(addDays(today, pattern.getDays))
      } else if (pattern.handler) {
        return formatDate(pattern.handler(match))
      }
    }
  }

  return null
}
