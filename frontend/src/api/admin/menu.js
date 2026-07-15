import request from '../request'

export const menuApi = {
  tree() { return request.get('/admin/menus/tree') },
  create(data) { return request.post('/admin/menus', data) },
  update(id, data) { return request.put(`/admin/menus/${id}`, data) },
  remove(id) { return request.delete(`/admin/menus/${id}`) }
}
