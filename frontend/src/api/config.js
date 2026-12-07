import request from '../utils/request'

export default {
  list() {
    return request.get('/admin/config')
  },
  update(key, value) {
    return request.put(`/admin/config/${key}`, null, { params: { value } })
  }
}
