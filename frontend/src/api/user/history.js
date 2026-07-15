import request from '../request'

export const userHistoryApi = {
  page(params) { return request.get('/user/apply-history', { params }) }
}
