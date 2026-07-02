const SIGNS = [
  [120, 218, '水瓶座'],
  [219, 320, '双鱼座'],
  [321, 419, '白羊座'],
  [420, 520, '金牛座'],
  [521, 621, '双子座'],
  [622, 722, '巨蟹座'],
  [723, 822, '狮子座'],
  [823, 922, '处女座'],
  [923, 1023, '天秤座'],
  [1024, 1122, '天蝎座'],
  [1123, 1221, '射手座']
]

export function getConstellation(birthDate) {
  const monthDay = parseMonthDay(birthDate)
  if (!monthDay) return ''

  const value = monthDay.month * 100 + monthDay.day
  const sign = SIGNS.find(([start, end]) => value >= start && value <= end)
  return sign ? sign[2] : '摩羯座'
}

function parseMonthDay(value) {
  if (!value) return null
  const text = String(value).trim()
  const match = text.match(/^(\d{4})\s*(?:[-/.年])\s*(\d{1,2})\s*(?:[-/.月])\s*(\d{1,2})\s*(?:日)?(?:\s+.*)?$/)
  if (!match) return null

  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  const date = new Date(year, month - 1, day)
  if (
    date.getFullYear() !== year ||
    date.getMonth() !== month - 1 ||
    date.getDate() !== day
  ) {
    return null
  }

  return { month, day }
}
