<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">读者活动</div>
      <div class="header-actions">
        <el-button v-if="store.canManageBooks()" type="success" @click="openAdd">
          <el-icon><Plus /></el-icon> 发布活动
        </el-button>
      </div>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col :xs="24" :sm="12" :md="8" v-for="act in activities" :key="act.id">
        <el-card shadow="hover" class="act-card">
          <div class="act-head">
            <el-tag :type="act.type === 'EXHIBITION' ? 'warning' : 'primary'" size="small">
              {{ typeText(act.type) }}
            </el-tag>
            <el-tag :type="statusType(act.status)" size="small">{{ statusText(act.status) }}</el-tag>
          </div>
          <div class="act-title">{{ act.title }}</div>
          <div class="act-desc">{{ act.description || '暂无简介' }}</div>
          <div class="act-meta">
            <div><el-icon><Location /></el-icon> {{ act.location || '待定' }}</div>
            <div><el-icon><Clock /></el-icon> {{ act.startTime || '-' }} ~ {{ act.endTime || '-' }}</div>
            <div>
              <el-icon><User /></el-icon>
              名额 {{ act.registeredCount }}/{{ act.capacity }}
              <el-tag v-if="act.registeredCount >= act.capacity" type="danger" size="small" style="margin-left:6px">已满</el-tag>
            </div>
          </div>
          <div class="act-actions">
            <template v-if="myRegMap[act.id]">
              <el-button link type="warning" size="small" @click="openRegistrations(act)">报名记录</el-button>
              <el-button link type="danger" size="small" @click="doCancelReg(act)">取消报名</el-button>
            </template>
            <template v-else>
              <el-button link type="primary" size="small" :disabled="!canRegister(act)" @click="doRegister(act)">
                {{ act.registeredCount >= act.capacity ? '名额已满' : '报名' }}
              </el-button>
            </template>
            <el-button link type="info" size="small" @click="openRegistrations(act)">
              {{ store.canManageBooks() ? '报名名单' : '我的报名' }}
            </el-button>
            <template v-if="store.canManageBooks()">
              <el-button link type="warning" size="small" @click="openEdit(act)">编辑</el-button>
              <el-button link type="danger" size="small" @click="doCancelActivity(act)">取消活动</el-button>
            </template>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 报名记录弹窗 -->
    <el-dialog v-model="regDialog" :title="`报名名单：${current?.title || ''}`" width="640px">
      <el-table :data="registrations" v-loading="regLoading" stripe size="small">
        <el-table-column prop="username" label="报名人" min-width="120" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="regStatusType(row.status)" size="small">{{ regStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="signInTime" label="签到时间" width="170">
          <template #default="{ row }">{{ row.signInTime || '-' }}</template>
        </el-table-column>
        <el-table-column v-if="store.canManageBooks()" label="操作" width="100">
          <template #default="{ row }">
            <el-button v-if="row.status === 'REGISTERED'" link type="success" size="small" @click="doCheckIn(row)">签到</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 发布/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="editId ? '编辑活动' : '发布活动'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" style="width:100%">
            <el-option label="讲座" value="LECTURE" />
            <el-option label="展览" value="EXHIBITION" />
          </el-select>
        </el-form-item>
        <el-form-item label="地点">
          <el-input v-model="form.location" />
        </el-form-item>
        <el-form-item label="起止时间">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:48%" />
          <span style="margin:0 4px">~</span>
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:48%" />
        </el-form-item>
        <el-form-item label="名额上限" prop="capacity">
          <el-input-number v-model="form.capacity" :min="0" :max="999" style="width:100%" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import activityApi from '../api/activity'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const activities = ref([])
const registrations = ref([])
const regMap = ref({})

const dialogVisible = ref(false)
const editId = ref(null)
const formRef = ref()
const form = reactive({ title: '', type: 'LECTURE', location: '', startTime: '', endTime: '', capacity: 30, description: '' })
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入名额', trigger: 'blur' }]
}

const regDialog = ref(false)
const regLoading = ref(false)
const current = ref(null)

const typeMap = { LECTURE: '讲座', EXHIBITION: '展览' }
const typeText = t => typeMap[t] || t
const statusMap = { PUBLISHED: { text: '已发布', type: 'success' }, CANCELLED: { text: '已取消', type: 'info' }, FINISHED: { text: '已结束', type: 'warning' } }
const statusText = s => statusMap[s]?.text || s
const statusType = s => statusMap[s]?.type || 'info'
const regStatusMap = { REGISTERED: { text: '已报名', type: 'warning' }, CANCELLED: { text: '已取消', type: 'info' }, CHECKED_IN: { text: '已签到', type: 'success' } }
const regStatusText = s => regStatusMap[s]?.text || s
const regStatusType = s => regStatusMap[s]?.type || 'info'

function canRegister(act) {
  return act.status === 'PUBLISHED' && act.registeredCount < act.capacity && !regMap.value[act.id]
}

async function loadData() {
  loading.value = true
  try {
    const [actRes, mineRes] = await Promise.all([activityApi.list(), activityApi.mine()])
    activities.value = actRes.data || []
    const mine = mineRes.data || []
    const map = {}
    mine.forEach(r => { map[r.activityId] = r })
    regMap.value = map
  } finally {
    loading.value = false
  }
}

async function openRegistrations(act) {
  current.value = act
  regDialog.value = true
  regLoading.value = true
  try {
    const res = store.canManageBooks() ? await activityApi.allRegistrations() : await activityApi.mine()
    registrations.value = (res.data || []).filter(r => r.activityId === act.id)
  } finally {
    regLoading.value = false
  }
}

async function doRegister(act) {
  try {
    await ElMessageBox.confirm(`确认报名《${act.title}》？`, '报名确认', { type: 'info' })
    await activityApi.register(act.id)
    ElMessage.success('报名成功')
    loadData()
  } catch (e) {}
}

async function doCancelReg(act) {
  try {
    await ElMessageBox.confirm(`确认取消《${act.title}》的报名？`, '提示', { type: 'warning' })
    await activityApi.cancelRegistration(act.id)
    ElMessage.success('已取消报名')
    loadData()
  } catch (e) {}
}

async function doCheckIn(row) {
  try {
    await activityApi.checkIn(row.id)
    ElMessage.success('签到成功')
    openRegistrations(current.value)
  } catch (e) {}
}

function openAdd() {
  editId.value = null
  Object.assign(form, { title: '', type: 'LECTURE', location: '', startTime: '', endTime: '', capacity: 30, description: '' })
  dialogVisible.value = true
}

function openEdit(act) {
  editId.value = act.id
  Object.assign(form, act)
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      if (editId.value) await activityApi.update(editId.value, form)
      else await activityApi.create(form)
      ElMessage.success(editId.value ? '更新成功' : '发布成功')
      dialogVisible.value = false
      loadData()
    } finally {
      saving.value = false
    }
  })
}

async function doCancelActivity(act) {
  try {
    await ElMessageBox.confirm(`确认取消活动《${act.title}》？`, '提示', { type: 'warning' })
    await activityApi.cancel(act.id)
    ElMessage.success('活动已取消')
    loadData()
  } catch (e) {}
}

onMounted(loadData)
</script>

<style scoped>
.header-actions { display: flex; gap: 10px; align-items: center; }
.act-card { margin-bottom: 16px; }
.act-head { display: flex; gap: 8px; margin-bottom: 10px; }
.act-title { font-size: 16px; font-weight: 600; margin-bottom: 8px; }
.act-desc { font-size: 13px; color: #606266; min-height: 38px; margin-bottom: 10px; }
.act-meta { display: flex; flex-direction: column; gap: 6px; font-size: 13px; color: #303133; margin-bottom: 12px; }
.act-meta div { display: flex; align-items: center; gap: 6px; }
.act-actions { display: flex; flex-wrap: wrap; gap: 4px; border-top: 1px solid #f0f0f0; padding-top: 10px; }
</style>
