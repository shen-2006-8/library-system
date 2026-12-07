<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">知识库</div>
      <el-tag type="info">来自已答复并沉淀的咨询工单</el-tag>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col :xs="24" :md="12" v-for="item in items" :key="item.id">
        <el-card shadow="hover" class="kb-card">
          <div class="kb-title">{{ item.title }}</div>
          <div class="kb-category">
            <el-tag size="small">{{ item.category || '未分类' }}</el-tag>
            <span class="kb-meta">提问人：{{ item.username || '-' }} · 答复馆员：{{ item.handlerName || '-' }}</span>
          </div>
          <div class="kb-question">问：{{ item.content }}</div>
          <div class="kb-answer">答：{{ item.replyContent || '暂无答复' }}</div>
          <div class="kb-time">{{ item.replyTime || item.createTime }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!loading && items.length === 0" description="暂无沉淀的知识库条目" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import inquiryApi from '../api/inquiry'

const loading = ref(false)
const items = ref([])

async function loadData() {
  loading.value = true
  try {
    const res = await inquiryApi.knowledge()
    items.value = res.data || []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.kb-card { margin-bottom: 16px; }
.kb-title { font-size: 16px; font-weight: 600; margin-bottom: 8px; }
.kb-category { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.kb-meta { font-size: 12px; color: #909399; }
.kb-question { font-size: 13px; color: #606266; margin-bottom: 8px; }
.kb-answer { font-size: 14px; color: #303133; background: #f7f8fa; padding: 10px; border-radius: 8px; }
.kb-time { margin-top: 8px; font-size: 12px; color: #c0c4cc; }
</style>
