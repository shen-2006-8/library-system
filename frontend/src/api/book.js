import request from '../utils/request'

export default {
  list(params) {
    return request.get('/books', { params })
  },
  get(id) {
    return request.get(`/books/${id}`)
  },
  add(data) {
    return request.post('/books', data)
  },
  update(id, data) {
    return request.put(`/books/${id}`, data)
  },
  delete(id) {
    return request.delete(`/books/${id}`)
  },
  /** CSV 批量导入，传 FormData(file) */
  importCsv(formData) {
    return request.post('/admin/books/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
