import request from '@/utils/request'

export function getCustomerPage(params) {
  return request({
    url: '/customers/page',
    method: 'get',
    params
  })
}

export function getCustomerById(id) {
  return request({
    url: `/customers/${id}`,
    method: 'get'
  })
}

export function createCustomer(data) {
  return request({
    url: '/customers',
    method: 'post',
    data
  })
}

export function updateCustomer(data) {
  return request({
    url: '/customers',
    method: 'put',
    data
  })
}

export function deleteCustomer(id) {
  return request({
    url: `/customers/${id}`,
    method: 'delete'
  })
}
