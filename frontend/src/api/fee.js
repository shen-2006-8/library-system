import request from '../utils/request'

export default {
  mine() {
    return request.get('/fees/mine')
  },
  listAll() {
    return request.get('/librarian/fees')
  },
  pay(id) {
    return request.post(`/librarian/fees/${id}/pay`)
  }
}
