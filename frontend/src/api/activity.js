import request from '../utils/request'

export default {
  list() {
    return request.get('/activities')
  },
  get(id) {
    return request.get(`/activities/${id}`)
  },
  create(data) {
    return request.post('/activities', data)
  },
  update(id, data) {
    return request.put(`/activities/${id}`, data)
  },
  cancel(id) {
    return request.delete(`/activities/${id}`)
  },
  register(id) {
    return request.post(`/activities/${id}/register`)
  },
  cancelRegistration(id) {
    return request.post(`/activities/${id}/cancel`)
  },
  checkIn(registrationId) {
    return request.post(`/activities/registration/${registrationId}/checkin`)
  },
  mine() {
    return request.get('/activities/registrations/mine')
  },
  allRegistrations() {
    return request.get('/activities/registrations/all')
  }
}
