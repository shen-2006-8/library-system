import request from '../utils/request'

export default {
  list(params) {
    return request.get('/admin/users', { params })
  },
  create(data) {
    return request.post('/admin/users', data)
  },
  updateStatus(id, status) {
    return request.put(`/admin/users/${id}/status`, null, { params: { status } })
  },
  updateRole(id, role) {
    return request.put(`/admin/users/${id}/role`, null, { params: { role } })
  },
  updateProfile(id, data) {
    return request.put(`/admin/users/${id}`, data)
  },
  resetPassword(id) {
    return request.put(`/admin/users/${id}/password`)
  },
  delete(id) {
    return request.delete(`/admin/users/${id}`)
  },
  block(id, reason) {
    return request.put(`/admin/users/${id}/block`, null, { params: { reason } })
  },
  unblock(id) {
    return request.put(`/admin/users/${id}/unblock`)
  }
}
