import request from '../utils/request'

export const myFees = () => request.get('/api/fees/mine')

export const allFees = () => request.get('/api/fees')

export const payFee = (id) => request.post(`/api/fees/${id}/pay`)
