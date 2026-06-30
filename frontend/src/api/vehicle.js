import request from '@/utils/request'

export function getVehiclePage(params) {
  return request({
    url: '/vehicles/page',
    method: 'get',
    params
  })
}

export function getVehicleById(id) {
  return request({
    url: `/vehicles/${id}`,
    method: 'get'
  })
}

export function createVehicle(data) {
  return request({
    url: '/vehicles',
    method: 'post',
    data
  })
}

export function updateVehicle(data) {
  return request({
    url: '/vehicles',
    method: 'put',
    data
  })
}

export function deleteVehicle(id) {
  return request({
    url: `/vehicles/${id}`,
    method: 'delete'
  })
}
