/**
 * 客户 / 跟进权限：与后端 CustomerInfoController、CustomerFollowRecordController 的 @PreAuthorize 一致。
 * 角色 admin 另见 canAdminAssignCustomer（对应 adminAssign 接口）。
 */
import { checkPermi, checkRole } from '@/utils/permission'

export function canCustomerList() {
  return checkPermi(['system:customer:list'])
}

export function canCustomerQuery() {
  return checkPermi(['system:customer:query'])
}

/** 详情页：有 query 或 list 之一即可尝试进入（无 query 时后端可能拒绝，以接口为准） */
export function canViewCustomerDetail() {
  return checkPermi(['system:customer:query', 'system:customer:list'])
}

export function canCustomerAdd() {
  return checkPermi(['system:customer:add'])
}

export function canCustomerEdit() {
  return checkPermi(['system:customer:edit'])
}

export function canCustomerRemove() {
  return checkPermi(['system:customer:remove'])
}

export function canCustomerExport() {
  return checkPermi(['system:customer:export'])
}

export function canCustomerImport() {
  return checkPermi(['system:customer:import'])
}

export function canFollowList() {
  return checkPermi(['system:follow:list'])
}

export function canFollowAdd() {
  return checkPermi(['system:follow:add'])
}

export function canFollowEdit() {
  return checkPermi(['system:follow:edit'])
}

export function canFollowRemove() {
  return checkPermi(['system:follow:remove'])
}

/** 转移客户时拉取用户列表（SysUserController list） */
export function canListUsersForTransfer() {
  return checkPermi(['system:user:list'])
}

export function canAdminAssignCustomer() {
  return checkRole(['admin'])
}
