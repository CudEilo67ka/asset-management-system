import request from '../request'

export const userRepairApi = {
  create(form) {
    const data = new FormData()
    data.append('assetId', form.assetId)
    data.append('faultDesc', form.faultDesc)
    ;(form.images || []).forEach((file) => data.append('images', file))
    return request.post('/user/repairs', data, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  page(params) { return request.get('/user/repairs', { params }) }
}
