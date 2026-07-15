import request from '../request'

export const userReturnApi = {
  page(params) { return request.get('/user/returns', { params }) },
  cancel(id) { return request.put(`/user/returns/${id}/cancel`) }
}
