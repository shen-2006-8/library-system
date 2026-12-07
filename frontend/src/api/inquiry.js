import request from '../utils/request'

export default {
  create(data) {
    return request.post('/inquiries', data)
  },
  mine() {
    return request.get('/inquiries/mine')
  },
  all() {
    return request.get('/inquiries/all')
  },
  knowledge() {
    return request.get('/inquiries/knowledge')
  },
  detail(id) {
    return request.get(`/inquiries/${id}`)
  },
  replies(id) {
    return request.get(`/inquiries/${id}/replies`)
  },
  assign(id) {
    return request.post(`/inquiries/${id}/assign`)
  },
  reply(id, data) {
    return request.post(`/inquiries/${id}/reply`, data)
  },
  followUp(id, data) {
    return request.post(`/inquiries/${id}/followup`, data)
  },
  close(id) {
    return request.post(`/inquiries/${id}/close`)
  }
}
