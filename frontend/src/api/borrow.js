import request from '../utils/request'

export default {
  list() {
    return request.get('/borrows')
  },
  borrow(bookId) {
    return request.post(`/borrows/borrow/${bookId}`)
  },
  returnBook(recordId) {
    return request.post(`/borrows/return/${recordId}`)
  },
  statistics() {
    return request.get('/borrows/statistics')
  }
}
