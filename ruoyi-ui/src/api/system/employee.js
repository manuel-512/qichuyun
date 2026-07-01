import request from '@/utils/request'

export function listEmployee(query) {
  return request({
    url: '/system/employee/list',
    method: 'get',
    params: query
  })
}

export function getEmployee(id) {
  return request({
    url: '/system/employee/' + id,
    method: 'get'
  })
}

export function addEmployee(data) {
  return request({
    url: '/system/employee',
    method: 'post',
    data
  })
}

export function updateEmployee(data) {
  return request({
    url: '/system/employee',
    method: 'put',
    data
  })
}

export function delEmployee(ids) {
  return request({
    url: '/system/employee/' + ids,
    method: 'delete'
  })
}

export function listEmployeeContracts(employeeId) {
  return request({
    url: `/system/employee/${employeeId}/contracts`,
    method: 'get'
  })
}

export function addEmployeeContract(data) {
  return request({
    url: '/system/employee/contract',
    method: 'post',
    data
  })
}

export function updateEmployeeContract(data) {
  return request({
    url: '/system/employee/contract',
    method: 'put',
    data
  })
}

export function delEmployeeContract(ids) {
  return request({
    url: '/system/employee/contract/' + ids,
    method: 'delete'
  })
}

export function uploadEmployeeContract(employeeId, file) {
  const data = new FormData()
  data.append('employeeId', employeeId)
  data.append('file', file)
  return request({
    url: '/system/employee/contract/upload',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000,
    data
  })
}

export function extractEmployeeContract(id) {
  return request({
    url: `/system/employee/contract/${id}/extract`,
    method: 'post',
    timeout: 120000
  })
}

export function confirmEmployeeContract(data) {
  return request({
    url: '/system/employee/contract/confirm',
    method: 'post',
    data
  })
}

export function remindEmployeeContracts() {
  return request({
    url: '/system/employee/contract/remind',
    method: 'post'
  })
}
