import request from '../utils/request'

export default {
  list() {
    return request.get('/borrows')
  },
  borrow(bookId, borrowDays) {
    const params = borrowDays ? { borrowDays } : {}
    return request.post(`/borrows/borrow/${bookId}`, null, { params })
  },
  options() {
    return request.get('/borrows/options')
  },
  returnBook(recordId) {
    return request.post(`/borrows/return/${recordId}`)
  },
  renew(recordId) {
    return request.post(`/borrows/renew/${recordId}`)
  },
  statistics() {
    return request.get('/borrows/statistics')
  }
}
