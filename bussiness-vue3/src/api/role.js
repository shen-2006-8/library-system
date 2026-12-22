import request from '../utils/request'

export const listRoles = () => request.get('/api/admin/roles')

export const listPermissions = () => request.get('/api/admin/roles/permissions')

export const assignRolePermissions = (roleCode, permissionCodes) =>
  request.put(`/api/admin/roles/${roleCode}/permissions`, { permissionCodes })

export const permissionsOfRole = (roleCode) =>
  request.get(`/api/admin/roles/${roleCode}/permissions`)
