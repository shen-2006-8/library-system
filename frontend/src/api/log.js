import request from '../utils/request'

export default {
  operation(params) {
    return request.get('/admin/logs/operation', { params })
  },
  login(params) {
    return request.get('/admin/logs/login', { params })
  }
}
