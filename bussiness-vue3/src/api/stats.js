import request from '../utils/request'

export const dashboard = () => request.get('/api/stats/dashboard')
