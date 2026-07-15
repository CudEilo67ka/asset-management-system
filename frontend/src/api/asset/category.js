import request from '../request'

export const categoryApi = {
  tree() { return request.get('/asset/categories/tree') },
  create(data) { return request.post('/asset/categories', data) },
  update(id, data) { return request.put(`/asset/categories/${id}`, data) },
  remove(id) { return request.delete(`/asset/categories/${id}`) }
}
