import request from '../utils/request'

export default {
  mine() {
    return request.get('/messages/mine')
  },
  listAll() {
    return request.get('/librarian/messages')
  },
  read(id) {
    return request.post(`/messages/${id}/read`)
  }
}
