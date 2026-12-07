import request from '../utils/request'

export default {
  list() {
    return request.get('/reservations')
  },
  reserve(bookId) {
    return request.post(`/reservations/${bookId}`)
  },
  cancel(id) {
    return request.post(`/reservations/cancel/${id}`)
  },
  pickup(id) {
    return request.post(`/reservations/pickup/${id}`)
  }
}
