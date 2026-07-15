import request from '../request'

export const applyApi = {
  page(params) { return request.get('/asset/applies', { params }) },
  detail(id) { return request.get(`/asset/applies/${id}`) },
  approve(id, data) { return request.put(`/asset/applies/${id}/approve`, data) }
}
