import request from '../utils/request'

export default {
  /** 手动触发逾期扫描（仅 ADMIN） */
  scanOverdue() {
    return request.post('/admin/overdue/scan')
  }
}
