<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">参考咨询</div>
      <div class="header-actions">
        <el-button type="primary" @click="openAsk">我要咨询</el-button>
      </div>
    </div>

    <el-card shadow="never">
      <el-table :data="inquiries" v-loading="loading" stripe style="width: 100%" @row-click="openDetail">
        <el-table-column prop="id" label="编号" width="80" />
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column prop="category" label="分类" width="110">
          <template #default="{ row }">{{ row.category || '-' }}</template>
        </el-table-column>
        <el-table-column prop="username" label="提问人" width="110" v-if="store.canManageBooks()" />
        <el-table-column prop="handlerName" label="处理馆员" width="110">
          <template #default="{ row }">{{ row.handlerName || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="知识库" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.knowledge === 1" type="success" size="small">已沉淀</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="170" />
      </el-table>
    </el-card>

    <!-- 提问弹窗 -->
    <el-dialog v-model="askVisible" title="我要咨询" width="560px">
      <el-form ref="askRef" :model="askForm" :rules="askRules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="askForm.title" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="askForm.category" style="width:100%">
            <el-option label="借阅" value="借阅" />
            <el-option label="藏书" value="藏书" />
            <el-option label="活动" value="活动" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题内容" prop="content">
          <el-input v-model="askForm.content" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="askVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAsk">提交</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="`咨询工单 #${current?.id || ''}`" width="640px">
      <template v-if="current">
        <el-descriptions :column="2" border size="small" style="margin-bottom:16px">
          <el-descriptions-item label="标题">{{ current.title }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ current.category || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(current.status)" size="small">{{ statusText(current.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="处理馆员">{{ current.handlerName || '待接单' }}</el-descriptions-item>
        </el-descriptions>

        <div class="timeline">
          <div class="msg-item reader">
            <div class="msg-meta">{{ current.username || '我' }} · {{ current.createTime }}</div>
            <div class="msg-content">{{ current.content }}</div>
          </div>
          <div v-for="r in replies" :key="r.id" class="msg-item" :class="r.senderRole === 'LIBRARIAN' ? 'librarian' : 'reader'">
            <div class="msg-meta">{{ r.senderName || r.senderRole }} · {{ r.createTime }}</div>
            <div class="msg-content">{{ r.content }}</div>
          </div>
        </div>

        <!-- 馆员答复区 -->
        <div v-if="store.canManageBooks() && current.status !== 'CLOSED'" class="reply-box">
          <el-input v-model="replyContent" type="textarea" :rows="3" placeholder="输入答复内容" />
          <div class="reply-extra">
            <el-checkbox v-model="replyKnowledge">沉淀到知识库</el-checkbox>
            <div class="reply-btns">
              <el-button v-if="current.status === 'PENDING'" size="small" @click="doAssign">接单</el-button>
              <el-button type="primary" size="small" @click="doReply">提交答复</el-button>
            </div>
          </div>
        </div>

        <!-- 读者追问区 -->
        <div v-if="!store.canManageBooks() && ['ASSIGNED','REPLIED'].includes(current.status)" class="reply-box">
          <el-input v-model="followContent" type="textarea" :rows="2" placeholder="补充追问（可选）" />
          <div class="reply-extra">
            <div class="reply-btns">
              <el-button type="primary" size="small" @click="doFollowUp">提交追问</el-button>
            </div>
          </div>
        </div>

        <div class="detail-footer">
          <el-button v-if="current.status !== 'CLOSED'" link type="info" @click="doClose">关闭工单</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import inquiryApi from '../api/inquiry'
import { useUserStore } from '../store/user'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const inquiries = ref([])

const askVisible = ref(false)
const askRef = ref()
const askForm = reactive({ title: '', category: '其他', content: '' })
const askRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入问题内容', trigger: 'blur' }]
}

const detailVisible = ref(false)
const current = ref(null)
const replies = ref([])
const replyContent = ref('')
const replyKnowledge = ref(false)
const followContent = ref('')

const statusMap = {
  PENDING: { text: '待接单', type: 'warning' },
  ASSIGNED: { text: '处理中', type: 'primary' },
  REPLIED: { text: '已答复', type: 'success' },
  CLOSED: { text: '已关闭', type: 'info' }
}
const statusText = s => statusMap[s]?.text || s
const statusType = s => statusMap[s]?.type || 'info'

async function loadData() {
  loading.value = true
  try {
    const res = store.canManageBooks() ? await inquiryApi.all() : await inquiryApi.mine()
    inquiries.value = res.data || []
  } finally {
    loading.value = false
  }
}

function openAsk() {
  Object.assign(askForm, { title: '', category: '其他', content: '' })
  askVisible.value = true
}

async function submitAsk() {
  await askRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      await inquiryApi.create(askForm)
      ElMessage.success('提交成功，等待馆员答复')
      askVisible.value = false
      loadData()
    } finally {
      saving.value = false
    }
  })
}

async function openDetail(row) {
  current.value = row
  detailVisible.value = true
  replyContent.value = ''
  replyKnowledge.value = false
  followContent.value = ''
  await loadReplies(row.id)
}

async function loadReplies(id) {
  const res = await inquiryApi.replies(id)
  replies.value = res.data || []
}

async function doAssign() {
  await inquiryApi.assign(current.value.id)
  ElMessage.success('已接单')
  await refreshCurrent()
}

async function doReply() {
  if (!replyContent.value.trim()) {
    ElMessage.warning('请输入答复内容')
    return
  }
  await inquiryApi.reply(current.value.id, { content: replyContent.value, knowledge: replyKnowledge.value ? 1 : 0 })
  ElMessage.success('答复成功')
  await refreshCurrent()
}

async function doFollowUp() {
  if (!followContent.value.trim()) {
    ElMessage.warning('请输入追问内容')
    return
  }
  await inquiryApi.followUp(current.value.id, { content: followContent.value })
  ElMessage.success('追问已提交')
  await refreshCurrent()
}

async function doClose() {
  await inquiryApi.close(current.value.id)
  ElMessage.success('工单已关闭')
  await refreshCurrent()
}

async function refreshCurrent() {
  const res = await inquiryApi.detail(current.value.id)
  current.value = res.data
  await loadReplies(current.value.id)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.header-actions { display: flex; gap: 10px; align-items: center; }
.timeline { display: flex; flex-direction: column; gap: 14px; margin-bottom: 16px; }
.msg-item { padding: 10px 12px; border-radius: 8px; background: #f7f8fa; }
.msg-item.librarian { background: #ecf5ff; }
.msg-meta { font-size: 12px; color: #909399; margin-bottom: 6px; }
.msg-content { font-size: 14px; color: #303133; }
.reply-box { border-top: 1px solid #f0f0f0; padding-top: 12px; }
.reply-extra { display: flex; align-items: center; justify-content: space-between; margin-top: 10px; }
.reply-btns { display: flex; gap: 8px; }
.detail-footer { margin-top: 12px; text-align: right; }
</style>
