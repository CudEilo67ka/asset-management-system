import request from '../request'

export const transferApi = {
  page(params) { return request.get('/asset/transfers', { params }) },
  create(data) { return request.post('/asset/transfers', data) },
  approve(id, data) { return request.put(`/asset/transfers/${id}/approve`, data) }
}
