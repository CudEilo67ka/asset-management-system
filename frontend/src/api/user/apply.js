import request from '../request'

export const userApplyApi = {
  create(data) { return request.post('/user/applies', data) },
  page(params) { return request.get('/user/applies', { params }) },
  cancel(id) { return request.put(`/user/applies/${id}/cancel`) }
}
