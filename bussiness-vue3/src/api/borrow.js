import request from '../utils/request'

export const listBorrows = () => request.get('/api/borrows')

export const borrowBook = (data) => request.post('/api/borrows', data)

export const renewBorrow = (id) => request.post(`/api/borrows/${id}/renew`)

export const returnBorrow = (id) => request.post(`/api/borrows/${id}/return`)

export const borrowStatistics = () => request.get('/api/borrows/statistics')

export const bookOptions = () => request.get('/api/borrows/options')
