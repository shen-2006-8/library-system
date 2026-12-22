import request from '../utils/request'

export const listUsers = (params) => request.get('/api/admin/users', { params })

export const createUser = (data) => request.post('/api/admin/users', data)

export const updateUser = (data) => request.put('/api/admin/users', data)

export const updateUserRole = (id, role) => request.put(`/api/admin/users/${id}/role`, { role })

export const resetUserPassword = (id, password) => request.put(`/api/admin/users/${id}/password`, { password })

export const removeUser = (id) => request.delete(`/api/admin/users/${id}`)

export const blockUser = (id, reason) => request.put(`/api/admin/users/${id}/block`, { reason })

export const unblockUser = (id) => request.put(`/api/admin/users/${id}/unblock`)

export const userDistribution = () => request.get('/api/admin/users/distribution')
