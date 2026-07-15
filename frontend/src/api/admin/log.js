import request from '../request'

export const logApi = {
  operation(params) { return request.get('/admin/logs/operation', { params }) },
  login(params) { return request.get('/admin/logs/login', { params }) }
}

export const dataApi = {
  backup() { return request.post('/admin/data/backup') },
  export() { return request.get('/admin/data/export', { responseType: 'blob' }) }
}
