import request from '../request'

export const checkPlanApi = {
  page(params) { return request.get('/asset/check-plans', { params }) },
  create(data) { return request.post('/asset/check-plans', data) },
  createResult(planId, data) { return request.post(`/asset/check-plans/${planId}/results`, data) },
  results(planId, params) { return request.get(`/asset/check-plans/${planId}/results`, { params }) },
  complete(planId) { return request.put(`/asset/check-plans/${planId}/complete`) }
}
