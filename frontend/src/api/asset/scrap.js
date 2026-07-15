import request from '../request'

export const scrapApi = {
  page(params) { return request.get('/asset/scraps', { params }) },
  create(data) { return request.post('/asset/scraps', data) },
  approve(id, data) { return request.put(`/asset/scraps/${id}/approve`, data) },
  dispose(id, data) { return request.put(`/asset/scraps/${id}/dispose`, data) }
}
