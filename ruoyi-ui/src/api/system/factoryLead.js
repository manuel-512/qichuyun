import request from '@/utils/request'

// Start a map-radius lead scan task.
export function scanFactoryLeads(data) {
  return request({
    url: '/system/factory-leads/scan',
    method: 'post',
    data,
    timeout: 10000
  })
}

// Get one scan task.
export function getFactoryLeadTask(id) {
  return request({
    url: `/system/factory-leads/task/${id}`,
    method: 'get'
  })
}

// List scanned leads.
export function listFactoryLeads(query) {
  return request({
    url: '/system/factory-leads/list',
    method: 'get',
    params: query
  })
}

// List scan tasks.
export function listFactoryLeadTasks(query) {
  return request({
    url: '/system/factory-leads/tasks',
    method: 'get',
    params: query
  })
}

// Search address suggestions for the map-radius center.
export function searchFactoryLeadAddressTips(query) {
  return request({
    url: '/system/factory-leads/address-tips',
    method: 'get',
    params: query
  })
}

// Analyze one lead manually.
export function analyzeFactoryLead(id) {
  return request({
    url: `/system/factory-leads/analyze/${id}`,
    method: 'post',
    timeout: 120000
  })
}

// Update follow status, contact fields, or remark.
export function updateFactoryLead(data) {
  return request({
    url: '/system/factory-leads',
    method: 'put',
    data
  })
}

// Get saved enterprise profile for one lead.
export function getFactoryLeadProfile(leadId) {
  return request({
    url: `/system/factory-leads/profile/${leadId}`,
    method: 'get'
  })
}

// Parse enterprise profile fields from pasted or browser-helper page text.
export function parseFactoryLeadProfile(data) {
  return request({
    url: '/system/factory-leads/profile/parse',
    method: 'post',
    data,
    timeout: 120000
  })
}

// Save manually confirmed enterprise profile.
export function saveFactoryLeadProfile(data) {
  return request({
    url: '/system/factory-leads/profile',
    method: 'put',
    data
  })
}
