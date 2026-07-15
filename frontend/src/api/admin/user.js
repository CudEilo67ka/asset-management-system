import request from '../request'

export const userApi = {
  page(params) { return request.get('/admin/users', { params }) },
  detail(id) { return request.get(`/admin/users/${id}`) },
  create(data) { return request.post('/admin/users', data) },
  update(id, data) { return request.put(`/admin/users/${id}`, data) },
  remove(id) { return request.delete(`/admin/users/${id}`) },
  resetPassword(id) { return request.put(`/admin/users/${id}/reset-password`) },
  updateStatus(id, status) { return request.put(`/admin/users/${id}/status`, { status }) }
}
