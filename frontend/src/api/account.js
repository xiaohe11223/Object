import request from '@/utils/request'

export function getAccountPage(params) {
  return request({
    url: '/accounts/page',
    method: 'get',
    params
  })
}

export function getAccountById(id) {
  return request({
    url: `/accounts/${id}`,
    method: 'get'
  })
}

export function createAccount(data) {
  return request({
    url: '/accounts',
    method: 'post',
    data
  })
}

export function updateAccount(data) {
  return request({
    url: '/accounts',
    method: 'put',
    data
  })
}

export function deleteAccount(id) {
  return request({
    url: `/accounts/${id}`,
    method: 'delete'
  })
}

export function resetAccountPassword(id) {
  return request({
    url: `/accounts/${id}/reset-password`,
    method: 'post'
  })
}

export function changePassword(oldPassword, newPassword) {
  return request({
    url: '/accounts/change-password',
    method: 'post',
    params: { oldPassword, newPassword }
  })
}
