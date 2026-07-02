/**
 * 角色常量定义 - 与后端 sys_role 表对齐
 * roleId → roleKey 映射
 */

// 审批角色（可审批请假/补卡/调休）
export const APPROVER_ROLE_KEYS = ['admin', 'general_manager', 'admin_manager']

// 总经理级别（请假/调休>=3天审批）
export const GM_ROLE_KEYS = ['admin', 'general_manager']

export const GPS_VIEW_ALL_KEYS = ['admin', 'general_manager', 'admin_manager']

// 可查看全员考勤的角色
export const ATTENDANCE_VIEW_ALL_KEYS = ['admin', 'general_manager', 'admin_manager', 'finance_manager']

// 可查看全员薪资的角色
export const SALARY_VIEW_ALL_KEYS = ['admin', 'general_manager', 'finance_manager', 'finance_staff']

// 可查看全员考勤设备的角色
export const TRUSTED_DEVICE_VIEW_ALL_KEYS = ['admin', 'general_manager', 'admin_manager']

// 免打卡角色
export const CLOCK_EXEMPT_KEYS = ['general_manager']

// 状态码 → 中文映射
export const STATUS_MAP = {
  0: { label: '待审批', color: '#F59E0B', bgColor: 'rgba(245,158,11,0.1)' },
  1: { label: '已通过', color: '#10B981', bgColor: 'rgba(16,185,129,0.1)' },
  2: { label: '已拒绝', color: '#EF4444', bgColor: 'rgba(239,68,68,0.1)' },
  3: { label: '已撤销', color: '#6B7280', bgColor: 'rgba(107,114,128,0.1)' }
}

// 请假类型映射
export const LEAVE_TYPE_MAP = {
  1: '事假',
  2: '病假',
  3: '年假',
  4: '婚假',
  5: '产假',
  6: '丧假',
  7: '其他'
}

/**
 * 判断角色数组是否包含审批权限
 * @param {Array} roles - 用户角色key数组
 * @returns {Boolean}
 */
export function hasApproveRole(roles) {
  return roles && roles.some(r => APPROVER_ROLE_KEYS.includes(r))
}

/**
 * 判断角色数组是否包含总经理级别
 * @param {Array} roles - 用户角色key数组
 * @returns {Boolean}
 */
export function hasGMRole(roles) {
  return roles && roles.some(r => GM_ROLE_KEYS.includes(r))
}

export function hasGpsViewAllRole(roles, deptId) {
  return Number(deptId) === 101 || (roles && roles.some(r => GPS_VIEW_ALL_KEYS.includes(r)))
}

/**
 * 判断角色数组是否可查看全员薪资
 * @param {Array} roles - 用户角色key数组
 * @returns {Boolean}
 */
export function hasSalaryViewAllRole(roles) {
  return roles && roles.some(r => SALARY_VIEW_ALL_KEYS.includes(r))
}

/**
 * 判断角色数组是否可查看全员考勤设备
 * @param {Array} roles - 用户角色key数组
 * @returns {Boolean}
 */
export function hasTrustedDeviceViewAllRole(roles) {
  return roles && roles.some(r => TRUSTED_DEVICE_VIEW_ALL_KEYS.includes(r))
}

/**
 * 判断角色数组是否免打卡
 * @param {Array} roles - 用户角色key数组
 * @returns {Boolean}
 */
export function isClockExempt(roles) {
  return roles && roles.some(r => CLOCK_EXEMPT_KEYS.includes(r))
}
