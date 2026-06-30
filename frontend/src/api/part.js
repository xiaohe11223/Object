import request from '@/utils/request'

export function getPartPage(params) {
  return request({
    url: '/parts/page',
    method: 'get',
    params
  })
}

export function getPartById(id) {
  return request({
    url: `/parts/${id}`,
    method: 'get'
  })
}

export function createPart(data) {
  return request({
    url: '/parts',
    method: 'post',
    data
  })
}

export function updatePart(data) {
  return request({
    url: '/parts',
    method: 'put',
    data
  })
}

export function deletePart(id) {
  return request({
    url: `/parts/${id}`,
    method: 'delete'
  })
}

export function inboundPart(data) {
  return request({
    url: '/parts/inbound',
    method: 'post',
    data
  })
}

export function outboundPart(data) {
  return request({
    url: '/parts/outbound',
    method: 'post',
    data
  })
}

export function exportParts(params) {
  return request({
    url: `/parts/export${params ? '?' + params : ''}`,
    method: 'get',
    responseType: 'blob' // 重要：告诉axios这是二进制数据
  })
}
