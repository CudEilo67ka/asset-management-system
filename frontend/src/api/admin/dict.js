import request from '../request'

export const dictApi = {
  byType(type) { return request.get(`/admin/dicts/${type}`) },
  create(data) { return request.post('/admin/dicts', data) },
  update(id, data) { return request.put(`/admin/dicts/${id}`, data) },
  remove(id) { return request.delete(`/admin/dicts/${id}`) }
}
