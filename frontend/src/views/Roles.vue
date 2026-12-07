<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">权限配置</div>
      <el-tag type="info">角色-菜单-按钮三级授权，仅管理员</el-tag>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="8">
        <el-card shadow="never" class="role-card">
          <div class="card-title">角色列表</div>
          <div
            v-for="role in roles" :key="role.roleCode"
            class="role-item" :class="{ active: selectedRole?.roleCode === role.roleCode }"
            @click="selectRole(role)">
            <div class="role-name">{{ role.roleName }}</div>
            <div class="role-code">{{ role.roleCode }} · {{ role.status === 1 ? '启用' : '停用' }}</div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <el-card shadow="never" v-loading="loading">
          <template v-if="selectedRole">
            <div class="perm-header">
              <div>
                <div class="card-title">「{{ selectedRole.roleName }}」授权</div>
                <div class="role-desc">{{ selectedRole.description || '暂无说明' }}</div>
              </div>
              <el-button type="primary" :disabled="selectedRole.roleCode === 'ADMIN'" @click="save">保存授权</el-button>
            </div>
            <el-alert v-if="selectedRole.roleCode === 'ADMIN'" type="warning" :closable="false"
                      title="系统管理员授权不可清空，默认拥有全部权限位" style="margin-bottom: 12px" />
            <el-tree
              ref="treeRef"
              :data="permTree"
              show-checkbox
              node-key="code"
              :default-checked-keys="checkedKeys"
              :props="{ label: 'name' }"
              check-strictly
            >
              <template #default="{ node, data }">
                <span>{{ data.name }}</span>
                <el-tag size="small" :type="data.type === 'MENU' ? '' : 'warning'" style="margin-left: 8px">
                  {{ data.type === 'MENU' ? '菜单' : '按钮' }}
                </el-tag>
              </template>
            </el-tree>
          </template>
          <el-empty v-else description="请选择左侧角色" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import roleApi from '../api/role'

const loading = ref(false)
const roles = ref([])
const selectedRole = ref(null)
const permTree = ref([])
const checkedKeys = ref([])
const treeRef = ref()

async function load() {
  loading.value = true
  try {
    const [roleRes, permRes] = await Promise.all([roleApi.listRoles(), roleApi.listPermissions()])
    roles.value = roleRes.data
    permTree.value = buildTree(permRes.data)
    if (roles.value.length) selectRole(roles.value[0])
  } finally {
    loading.value = false
  }
}

function buildTree(perms) {
  const menus = perms.filter(p => p.permissionType === 'MENU')
  const buttons = perms.filter(p => p.permissionType === 'BUTTON')
  // 按钮按前缀归入菜单：book:* -> book:view
  return menus.map(menu => ({
    code: menu.permissionCode,
    name: menu.permissionName,
    type: 'MENU',
    children: buttons
      .filter(b => belongsToMenu(b.permissionCode, menu.permissionCode))
      .map(b => ({ code: b.permissionCode, name: b.permissionName, type: 'BUTTON' }))
  }))
}

function belongsToMenu(buttonCode, menuCode) {
  const bPrefix = buttonCode.split(':')[0]
  const mPrefix = menuCode.split(':')[0]
  if (bPrefix === mPrefix) return true
  // 借阅按钮归入借阅菜单
  return buttonCode.startsWith('borrow:') && menuCode.startsWith('borrow:')
}

function selectRole(role) {
  selectedRole.value = role
  checkedKeys.value = Array.from(role.permissionCodes || [])
}

async function save() {
  const checked = treeRef.value.getCheckedKeys()
  const half = treeRef.value.getHalfCheckedKeys()
  const codes = Array.from(new Set([...checked, ...half]))
  await roleApi.savePerms(selectedRole.value.roleCode, codes)
  ElMessage.success('授权已保存，重新登录后生效')
  const role = roles.value.find(r => r.roleCode === selectedRole.value.roleCode)
  if (role) role.permissionCodes = new Set(codes)
}

onMounted(load)
</script>

<style scoped>
.role-card { min-height: 320px; }
.card-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; }
.role-item { padding: 12px; border-radius: 10px; cursor: pointer; margin-bottom: 8px; border: 1px solid #ebeef5; }
.role-item.active { background: #ecf5ff; border-color: #409eff; }
.role-name { font-weight: 600; }
.role-code { font-size: 12px; color: #909399; margin-top: 4px; }
.perm-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.role-desc { font-size: 13px; color: #606266; margin-top: 4px; }
</style>
