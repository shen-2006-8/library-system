import request from '../utils/request'

export default {
  overview(params) {
    return request.get('/reports/overview', { params })
  },
  topBooks(params) {
    return request.get('/reports/top-books', { params })
  },
  purchaseSuggest() {
    return request.get('/reports/purchase-suggest')
  },
  financeOverview() {
    return request.get('/reports/finance/overview')
  },
  unpaidDetails() {
    return request.get('/reports/finance/unpaid')
  },
  consistency() {
    return request.get('/reports/consistency')
  },
  /** 借阅流水导出，返回 blob */
  exportBorrow(params) {
    return request.get('/reports/export/borrow', { params, responseType: 'blob' })
  },
  /** 热门图书导出，返回 blob */
  exportTopBooks(params) {
    return request.get('/reports/export/top-books', { params, responseType: 'blob' })
  }
}
