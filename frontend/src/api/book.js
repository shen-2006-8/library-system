import request from '../utils/request'

export default {
  list(params) {
    return request.get('/books', { params })
  },
  get(id) {
    return request.get(`/books/${id}`)
  },
  /** 馆员录入基础信息（待定价） */
  add(data) {
    return request.post('/books', data)
  },
  /** 馆员修改基础信息（不可改价格） */
  updateBasic(id, data) {
    return request.put(`/books/${id}/basic`, data)
  },
  /** 财务修改价格 */
  updatePrice(id, price) {
    return request.put(`/books/${id}/price`, { price })
  },
  delete(id) {
    return request.delete(`/books/${id}`)
  },
  /** CSV 批量导入，传 FormData(file) */
  importCsv(formData) {
    return request.post('/books/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
