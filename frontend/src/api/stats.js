import request from '../utils/request'

export default {
  dashboard() {
    return request.get('/stats/dashboard')
  }
}
