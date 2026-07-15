import request from '../request'

export const roleApi = {
  page(params) { return request.get('/admin/roles', { params }) },
  detail(id) { return request.get(`/admin/roles/${id}`) },
  create(data) { return request.post('/admin/roles', data) },
  update(id, data) { return request.put(`/admin/roles/${id}`, data) },
  remove(id) { return request.delete(`/admin/roles/${id}`) }
}
