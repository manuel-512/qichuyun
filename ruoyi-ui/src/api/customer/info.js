import request from '@/utils/request'

export function listCustomer(query) {
  return request({
    url: '/system/customer/list',
    method: 'get',
    params: query
  })
}

export function getCustomer(id) {
  return request({
    url: '/system/customer/' + id,
    method: 'get'
  })
}

export function addCustomer(data) {
  return request({
    url: '/system/customer',
    method: 'post',
    data: data
  })
}

export function updateCustomer(data) {
  return request({
    url: '/system/customer',
    method: 'put',
    data: data
  })
}

export function delCustomer(ids) {
  return request({
    url: '/system/customer/' + ids,
    method: 'delete'
  })
}

export function exportCustomer(query) {
  return request({
    url: '/system/customer/export',
    method: 'post',
    params: query
  })
}
