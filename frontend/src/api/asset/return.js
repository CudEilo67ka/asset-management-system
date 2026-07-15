import request from '../request'

export const returnApi = {
  page(params) { return request.get('/asset/returns', { params }) },
  confirm(id, data) { return request.put(`/asset/returns/${id}/confirm`, data) },
  reject(id, data) { return request.put(`/asset/returns/${id}/reject`, data) }
}
