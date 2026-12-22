import request from '../utils/request'

export const listOperationLogs = (params) => request.get('/api/admin/logs/operation', { params })

export const listLoginLogs = (params) => request.get('/api/admin/logs/login', { params })
