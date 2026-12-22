import request from '../utils/request'

export const login = (data) => request.post('/api/auth/login', data)

export const register = (data) => request.post('/api/auth/register', data)

export const logout = () => request.post('/api/auth/logout')

export const me = () => request.get('/api/auth/me')

export const updateProfile = (data) => request.put('/api/auth/profile', data)
