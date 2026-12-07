import request from '../utils/request'

export default {
  list() {
    return request.get('/admin/backups')
  },
  trigger() {
    return request.post('/admin/backups')
  }
}
