/**
 * 身份证号验证工具
 */

// 省份代码
const provinceCode = {
  11: "北京", 12: "天津", 13: "河北", 14: "山西", 15: "内蒙古",
  21: "辽宁", 22: "吉林", 23: "黑龙江",
  31: "上海", 32: "江苏", 33: "浙江", 34: "安徽", 35: "福建", 36: "江西", 37: "山东",
  41: "河南", 42: "湖北", 43: "湖南", 44: "广东", 45: "广西", 46: "海南",
  50: "重庆", 51: "四川", 52: "贵州", 53: "云南", 54: "西藏",
  61: "陕西", 62: "甘肃", 63: "青海", 64: "宁夏", 65: "新疆",
  71: "台湾", 81: "香港", 82: "澳门", 91: "国外"
}

// 加权因子
const weightFactor = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]

// 校验码
const checkCode = ['1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2']

/**
 * 验证身份证号
 * @param {string} idCard 身份证号
 * @returns {object} { valid: boolean, message: string }
 */
export function validateIdCard(idCard) {
  if (!idCard) {
    return { valid: false, message: '请输入身份证号' }
  }

  // 长度验证
  if (idCard.length !== 18) {
    return { valid: false, message: '身份证号必须为18位' }
  }

  // 格式验证
  const pattern = /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/
  if (!pattern.test(idCard)) {
    return { valid: false, message: '身份证号格式不正确' }
  }

  // 省份验证
  const province = idCard.substring(0, 2)
  if (!provinceCode[province]) {
    return { valid: false, message: '身份证号地区码不正确' }
  }

  // 出生日期验证
  const year = parseInt(idCard.substring(6, 10))
  const month = parseInt(idCard.substring(10, 12))
  const day = parseInt(idCard.substring(12, 14))
  const birthday = new Date(year, month - 1, day)

  if (birthday.getFullYear() !== year ||
      birthday.getMonth() !== month - 1 ||
      birthday.getDate() !== day) {
    return { valid: false, message: '身份证号出生日期不正确' }
  }

  // 年龄合理性验证
  const now = new Date()
  const age = now.getFullYear() - year
  if (age < 0 || age > 150) {
    return { valid: false, message: '身份证号年龄不合理' }
  }

  // 校验码验证
  let sum = 0
  for (let i = 0; i < 17; i++) {
    sum += parseInt(idCard.charAt(i)) * weightFactor[i]
  }
  const mod = sum % 11
  const lastChar = idCard.charAt(17).toUpperCase()

  if (lastChar !== checkCode[mod]) {
    return { valid: false, message: '身份证号校验码不正确' }
  }

  return { valid: true, message: '验证通过' }
}

/**
 * 从身份证号提取信息
 * @param {string} idCard 身份证号
 * @returns {object} { province, birthday, age, gender }
 */
export function parseIdCard(idCard) {
  if (!idCard || idCard.length !== 18) {
    return null
  }

  const province = provinceCode[idCard.substring(0, 2)]
  const year = parseInt(idCard.substring(6, 10))
  const month = parseInt(idCard.substring(10, 12))
  const day = parseInt(idCard.substring(12, 14))
  const birthday = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`

  const now = new Date()
  const age = now.getFullYear() - year

  const genderCode = parseInt(idCard.charAt(16))
  const gender = genderCode % 2 === 0 ? '女' : '男'

  return { province, birthday, age, gender }
}
