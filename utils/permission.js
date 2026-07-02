import { useUserStore } from '@/store/modules/user'

const ADMIN_DEPT_ID = 101
const EMPLOYEE_ARCHIVE_VIEW_ROLES = ['admin', 'general_manager', 'admin_manager']

/**
 * 字符权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkPermi(value) {
  if (value && value instanceof Array && value.length > 0) {
    const userStore = useUserStore()
    const permissions = userStore.permissions || []
    const all_permission = "*:*:*"

    return permissions.some(permission => {
      return all_permission === permission || value.includes(permission)
    })
  } else {
    console.error(`need roles! Like checkPermi="['system:user:add','system:user:edit']"`)
    return false
  }
}

/**
 * 角色权限校验
 * @param {Array} value 校验值
 * @returns {Boolean}
 */
export function checkRole(value) {
  if (value && value instanceof Array && value.length > 0) {
    const userStore = useUserStore()
    const roles = userStore.roles || []
    const super_admin = "admin"

    return roles.some(role => {
      return super_admin === role || value.includes(role)
    })
  } else {
    console.error(`need roles! Like checkRole="['admin','editor']"`)
    return false
  }
}

/**
 * 判断当前用户是否拥有审批权限（admin/总经理/行政部）
 * @returns {Boolean}
 */
export function isApprover() {
  const userStore = useUserStore()
  const roles = userStore.roles || []
  const approverRoles = ['admin', 'general_manager', 'admin_manager']
  return roles.some(r => approverRoles.includes(r))
}

/**
 * 判断当前用户是否为总经理级别
 * @returns {Boolean}
 */
export function isGM() {
  const userStore = useUserStore()
  const roles = userStore.roles || []
  return roles.some(r => ['admin', 'general_manager'].includes(r))
}

/**
 * 判断当前用户是否为行政部审批角色
 * @returns {Boolean}
 */
export function isAdminDeptApprover() {
  const userStore = useUserStore()
  const roles = userStore.roles || []
  return roles.some(r => ['admin', 'admin_manager'].includes(r))
}

export function canViewEmployeeArchive() {
  const userStore = useUserStore()
  const roles = userStore.roles || []
  if (roles.some(role => EMPLOYEE_ARCHIVE_VIEW_ROLES.includes(role))) {
    return true
  }
  return Number(userStore.deptId) === ADMIN_DEPT_ID
}
