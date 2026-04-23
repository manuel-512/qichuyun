import request from '@/utils/request'

export function listIntelligentLead(query) {
  return request({
    url: '/publicity/douyin/lead/list',
    method: 'get',
    params: query
  })
}

export function getIntelligentLead(id) {
  return request({
    url: '/publicity/douyin/lead/' + id,
    method: 'get'
  })
}

export function assignLead(data) {
  return request({
    url: '/publicity/douyin/lead/assign',
    method: 'put',
    data: data
  })
}

export function updateLead(data) {
  return request({
    url: '/publicity/douyin/lead',
    method: 'put',
    data: data
  })
}

export function delLead(ids) {
  return request({
    url: '/publicity/douyin/lead/' + ids,
    method: 'delete'
  })
}

export function getLeadStatistics() {
  return request({
    url: '/publicity/douyin/lead/statistics',
    method: 'get'
  })
}

export function addFollowRecord(data) {
  return request({
    url: '/publicity/douyin/lead/follow',
    method: 'post',
    data: data
  })
}

export function getFollowRecords(leadId) {
  return request({
    url: '/publicity/douyin/lead/follow/' + leadId,
    method: 'get'
  })
}

export function analyzeLeads() {
  return request({
    url: '/publicity/douyin/lead/analyze',
    method: 'post'
  })
}
