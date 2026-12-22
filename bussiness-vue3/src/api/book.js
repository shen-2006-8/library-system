import request from '../utils/request'

export const listBooks = (params) => request.get('/api/books', { params })

export const getBook = (id) => request.get(`/api/books/${id}`)

export const createBook = (data) => request.post('/api/books', data)

export const updateBook = (id, data) => request.put(`/api/books/${id}`, data)

export const updateBookPrice = (id, price) => request.put(`/api/books/${id}/price`, { price })

export const removeBook = (id) => request.delete(`/api/books/${id}`)
