import request from '@/utils/request'

export function getStorePage(params) {
  return request({
    url: '/stores/page',
    method: 'get',
    params
  })
}

export function getStoreById(id) {
  return request({
    url: `/stores/${id}`,
    method: 'get'
  })
}

export function createStore(data) {
  return request({
    url: '/stores',
    method: 'post',
    data
  })
}

export function updateStore(data) {
  return request({
    url: '/stores',
    method: 'put',
    data
  })
}

export function deleteStore(id) {
  return request({
    url: `/stores/${id}`,
    method: 'delete'
  })
}
