<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">用户管理</div>
      <div class="header-actions">
        <el-input v-model="keyword" placeholder="搜索用户名/姓名" clearable style="width: 220px"
                  @keyup.enter="reload" @clear="reload">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="roleFilter" placeholder="角色" clearable style="width: 150px" @change="reload">
          <el-option label="读者" value="READER" />
          <el-option label="图书管理员" value="LIBRARIAN" />
          <el-option label="财务人员" value="FINANCE" />
          <el-option label="系统管理员" value="ADMIN" />
        </el-select>
        <el-button type="primary" @click="openCreate">新增用户</el-button>
      </div>
    </div>

    <el-card shadow="never">
      <el-table :data="users" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="role" label="角色" width="140">
          <template #default="{ row }">
            <el-select v-if="!isAdminRow(row)" :model-value="row.role" size="small" @change="v => changeRole(row, v)">
              <el-option label="读者" value="READER" />
              <el-option label="图书管理员" value="LIBRARIAN" />
              <el-option label="财务人员" value="FINANCE" />
            </el-select>
            <el-tag v-else type="danger" size="small">系统管理员</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="电话" width="140" />
        <el-table-column prop="department" label="部门" width="110" />
        <el-table-column prop="email" label="邮箱" min-width="170" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="黑名单" width="100">
          <template #default="{ row }">
            <el-tag :type="row.blacklist === 1 ? 'danger' : 'info'" size="small">
              {{ row.blacklist === 1 ? '已拉黑' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="170" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="!isAdminRow(row)" link type="warning" size="small" @click="doResetPwd(row)">重置密码</el-button>
            <el-button v-if="!isAdminRow(row)" :type="row.status === 1 ? 'danger' : 'success'" link size="small"
                       @click="toggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button v-if="!isAdminRow(row) && row.blacklist !== 1" link type="warning" size="small" @click="doBlock(row)">拉黑</el-button>
            <el-button v-if="!isAdminRow(row) && row.blacklist === 1" link type="success" size="small" @click="doUnblock(row)">解除</el-button>
            <el-button v-if="!isAdminRow(row)" link type="danger" size="small" @click="doDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination v-model:current-page="current" v-model:page-size="size"
                       :page-sizes="[10, 20, 50]" :total="total"
                       layout="total, sizes, prev, pager, next"
                       @size-change="loadData" @current-change="loadData" />
      </div>
    </el-card>

    <!-- 新增用户弹窗 -->
    <el-dialog v-model="createVisible" title="新增用户" width="520px">
      <el-form :model="createForm" :rules="createRules" ref="createFormRef" label-width="80px">
        <el-form-item label="账号" prop="username">
          <el-input v-model="createForm.username" placeholder="登录账号" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="createForm.password" type="password" placeholder="必填，初始登录密码" show-password />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="createForm.realName" />
        </el-form-item>
        <el-form-item label="部门" prop="department">
          <el-input v-model="createForm.department" placeholder="如：流通部/财务部" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="createForm.role" style="width: 100%">
            <el-option label="读者" value="READER" />
            <el-option label="图书管理员" value="LIBRARIAN" />
            <el-option label="财务人员" value="FINANCE" />
          </el-select>
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="createForm.phone" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCreate">保存</el-button>
      </template>
    </el-dialog>

    <!-- 编辑基本信息弹窗 -->
    <el-dialog v-model="editVisible" title="编辑用户信息" width="520px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="姓名"><el-input v-model="editForm.realName" /></el-form-item>
        <el-form-item label="部门"><el-input v-model="editForm.department" placeholder="如：流通部/财务部" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="editForm.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="editForm.email" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import userApi from '../api/user'

const loading = ref(false)
const saving = ref(false)
const createVisible = ref(false)
const editVisible = ref(false)
const createFormRef = ref()
const users = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')
const roleFilter = ref('')

const createForm = ref({ username: '', password: '', realName: '', department: '', role: 'READER', phone: '' })
const createRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}
const editForm = ref({ id: null, realName: '', department: '', phone: '', email: '' })

function isAdminRow(row) {
  return row.role === 'ADMIN'
}

function openCreate() {
  createForm.value = { username: '', password: '', realName: '', department: '', role: 'READER', phone: '' }
  createVisible.value = true
}

async function saveCreate() {
  await createFormRef.value.validate()
  saving.value = true
  try {
    await userApi.create(createForm.value)
    ElMessage.success('用户已创建')
    createVisible.value = false
    reload()
  } finally {
    saving.value = false
  }
}

function openEdit(row) {
  editForm.value = {
    id: row.id, realName: row.realName || '', department: row.department || '',
    phone: row.phone || '', email: row.email || ''
  }
  editVisible.value = true
}

async function saveProfile() {
  saving.value = true
  try {
    await userApi.updateProfile(editForm.value.id, editForm.value)
    ElMessage.success('已保存')
    editVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function loadData() {
  loading.value = true
  try {
    const res = await userApi.list({ current: current.value, size: size.value, keyword: keyword.value, role: roleFilter.value })
    users.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  current.value = 1
  loadData()
}

async function changeRole(row, role) {
  await userApi.updateRole(row.id, role)
  ElMessage.success('角色已更新')
  loadData()
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await userApi.updateStatus(row.id, newStatus)
  ElMessage.success(newStatus === 1 ? '已启用' : '已禁用')
  loadData()
}

async function doResetPwd(row) {
  try {
    await ElMessageBox.confirm(`确认将「${row.username}」的密码重置为默认值 123456？`, '重置密码', { type: 'warning' })
    await userApi.resetPassword(row.id)
    ElMessage.success('密码已重置为 123456')
    loadData()
  } catch (e) {}
}

async function doBlock(row) {
  try {
    await ElMessageBox.prompt(`拉黑「${row.username}」将限制其借阅，请填写原因：`, '拉黑确认', {
      confirmButtonText: '确认拉黑',
      cancelButtonText: '取消',
      inputPlaceholder: '如：恶意欠费/违规借阅'
    }).then(async ({ value }) => {
      await userApi.block(row.id, value)
      ElMessage.success('已拉黑')
      loadData()
    })
  } catch (e) {}
}

async function doUnblock(row) {
  await userApi.unblock(row.id)
  ElMessage.success('已解除黑名单')
  loadData()
}

async function doDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除用户「${row.username}」？`, '提示', { type: 'warning' })
    await userApi.delete(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {}
}

onMounted(loadData)
</script>

<style scoped>
.header-actions { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.pagination { display: flex; justify-content: flex-end; margin-top: 20px; }
</style>
