import request from '../request'

export const reportApi = {
  overview() { return request.get('/asset/reports/overview') }
}
