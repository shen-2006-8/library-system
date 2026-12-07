import request from '../utils/request'

export default {
  /** 角色列表 + 各角色已授权权限码 */
  listRoles() {
    return request.get('/admin/roles')
  },
  /** 全部权限位（菜单/按钮） */
  listPermissions() {
    return request.get('/admin/roles/permissions')
  },
  /** 保存角色授权（覆盖式重建） */
  savePerms(roleCode, permissionCodes) {
    return request.put(`/admin/roles/${roleCode}/permissions`, { permissionCodes })
  }
}
