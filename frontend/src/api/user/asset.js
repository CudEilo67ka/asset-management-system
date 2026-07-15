import request from '../request'

export const userAssetApi = {
  page(params) { return request.get('/user/assets', { params }) },
  detail(id) { return request.get(`/user/assets/${id}`) },
  createReturn(id, data) { return request.post(`/user/assets/${id}/return`, data) }
}
