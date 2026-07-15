import request from '../request'

export const deptApi = {
  tree() { return request.get('/admin/depts/tree') },
  create(data) { return request.post('/admin/depts', data) },
  update(id, data) { return request.put(`/admin/depts/${id}`, data) },
  remove(id) { return request.delete(`/admin/depts/${id}`) }
}
