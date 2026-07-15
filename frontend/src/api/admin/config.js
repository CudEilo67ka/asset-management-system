import request from '../request'

export const configApi = {
  page(params) { return request.get('/admin/configs', { params }) },
  update(id, data) { return request.put(`/admin/configs/${id}`, data) }
}
