import request from '@/utils/request'

export function getOrderPage(params) {
  return request({
    url: '/orders/page',
    method: 'get',
    params
  })
}

export function getOrderById(id) {
  return request({
    url: `/orders/${id}`,
    method: 'get'
  })
}

export function createOrder(data) {
  return request({
    url: '/orders',
    method: 'post',
    data
  })
}

export function updateOrderStatus(id, updateData) {
  return request({
    url: `/orders/${id}/status`,
    method: 'put',
    data: updateData
  })
}

export function updateOrderRemark(id, remark) {
  return request({
    url: `/orders/${id}/remark`,
    method: 'put',
    data: { remark }
  })
}

export function deleteOrder(id) {
  return request({
    url: `/orders/${id}`,
    method: 'delete'
  })
}
