import request from '../request'

export const assetApi = {
  page(params) { return request.get('/asset/assets', { params }) },
  detail(id) { return request.get(`/asset/assets/${id}`) },
  create(data) { return request.post('/asset/assets', data) },
  update(id, data) { return request.put(`/asset/assets/${id}`, data) },
  remove(id) { return request.delete(`/asset/assets/${id}`) },
  export(params) { return request.get('/asset/assets/export', { params, responseType: 'blob' }) },
  import(file) {
    const data = new FormData()
    data.append('file', file)
    return request.post('/asset/assets/import', data, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  template() { return request.get('/asset/assets/import/template', { responseType: 'blob' }) },
  assign(id, data) { return request.put(`/asset/assets/${id}/assign`, data) },
  reclaim(id) { return request.put(`/asset/assets/${id}/reclaim`) }
}
