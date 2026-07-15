import request from '../request'

export const depreciationApi = {
  list(params) { return request.get('/asset/depreciations', { params }) },
  calculate(data) { return request.post('/asset/depreciations/calculate', data) }
}
