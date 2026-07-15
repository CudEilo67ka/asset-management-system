import request from '../request'

export const repairApi = {
  page(params) { return request.get('/asset/repairs', { params }) },
  detail(id) { return request.get(`/asset/repairs/${id}`) },
  accept(id) { return request.put(`/asset/repairs/${id}/accept`) },
  complete(id, data) { return request.put(`/asset/repairs/${id}/complete`, data) }
}
