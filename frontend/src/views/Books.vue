<template>
  <div class="page-container">
    <div class="page-header">
      <div class="page-title">图书管理</div>
      <div class="header-actions">
        <el-radio-group v-model="searchMode" size="small" @change="resetSearch">
          <el-radio-button label="simple">简单检索</el-radio-button>
          <el-radio-button label="advanced">高级检索</el-radio-button>
        </el-radio-group>
        <el-input v-if="searchMode === 'simple'" v-model="keyword" placeholder="搜索书名/作者/ISBN" clearable style="width: 240px"
                  @keyup.enter="loadData" @clear="loadData">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-if="searchMode === 'simple'" v-model="searchCategory" placeholder="分类" clearable style="width: 140px"
                   @change="loadData">
          <el-option v-for="c in BOOK_CATEGORIES" :key="c" :label="c" :value="c" />
        </el-select>
        <template v-else>
          <el-input v-model="advKeyword" placeholder="书名/作者关键词" clearable style="width: 180px"
                    @keyup.enter="loadData" />
          <el-input v-model="advIsbn" placeholder="ISBN" clearable style="width: 180px"
                    @keyup.enter="loadData" />
          <el-select v-model="searchCategory" placeholder="分类" clearable style="width: 140px" @change="loadData">
            <el-option v-for="c in BOOK_CATEGORIES" :key="c" :label="c" :value="c" />
          </el-select>
        </template>
        <el-button type="primary" @click="loadData"><el-icon><Search /></el-icon> 搜索</el-button>
        <el-button v-if="store.canEditBookBasic()" type="success" @click="openAdd">
          <el-icon><Plus /></el-icon> 新增图书
        </el-button>
        <el-upload v-if="store.canEditBookBasic()" ref="uploadRef" :auto-upload="false" :show-file-list="false"
                   accept=".csv" :on-change="onFileChange" action="#">
          <el-button type="warning"><el-icon><Upload /></el-icon> 批量导入CSV</el-button>
        </el-upload>
      </div>
    </div>

    <el-card shadow="never">
      <el-table :data="books" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="bookname" label="书名" min-width="150" />
        <el-table-column prop="author" label="作者" width="120" />
        <el-table-column label="分类" width="110">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)" size="small" effect="plain">{{ row.category || '其他' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="isbn" label="ISBN" width="150" />
        <el-table-column prop="publish" label="出版社" width="150" />
        <el-table-column prop="price" label="价格" width="90">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="90">
          <template #default="{ row }">
            <el-tag :type="row.stock > 0 ? 'success' : 'danger'" size="small">{{ row.stock }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="plain">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="date" label="出版日期" width="120" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button v-if="store.hasRole('READER') && row.stock > 0" link type="primary" size="small" @click="doBorrow(row)">借阅</el-button>
            <template v-if="store.canEditBookBasic()">
              <el-button link type="warning" size="small" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="doDelete(row)">删除</el-button>
            </template>
            <el-button v-if="store.canEditBookPrice()" link type="primary" size="small" @click="openPrice(row)">改价</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="current" v-model:page-size="size"
          :page-sizes="[10, 20, 50]" :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData" @current-change="loadData"
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="editId ? '编辑图书' : '新增图书'" width="600px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="书名" prop="bookname">
              <el-input v-model="form.bookname" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="作者" prop="author">
              <el-input v-model="form.author" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="ISBN" prop="isbn">
              <el-input v-model="form.isbn" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出版社" prop="publish">
              <el-input v-model="form.publish" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择分类" style="width:100%">
                <el-option v-for="c in BOOK_CATEGORIES" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="价格" prop="price">
              <el-input-number v-model="form.price" :min="0" :precision="2" :disabled="true" style="width:100%" />
              <div class="field-tip">价格由财务核定，馆员不可修改</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库存" prop="stock">
              <el-input-number v-model="form.stock" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="出版日期">
              <el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="封面路径">
              <el-input v-model="form.pic" placeholder="如 1.jpg" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>

    <!-- 财务改价弹窗 -->
    <el-dialog v-model="priceVisible" title="修改图书价格" width="420px">
      <el-form label-width="80px">
        <el-form-item label="书名">
          <span>{{ priceForm.bookname }}</span>
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="priceForm.price" :min="0" :precision="2" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="priceVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePrice">保存</el-button>
      </template>
    </el-dialog>

    <!-- CSV 导入结果弹窗 -->
    <el-dialog v-model="importVisible" title="CSV 导入结果" width="560px">
      <el-alert :type="importResult.failCount === 0 ? 'success' : 'warning'" :closable="false"
                :title="`成功 ${importResult.success ?? 0} 条，失败 ${importResult.failCount ?? 0} 条`" />
      <el-table v-if="importResult.failList && importResult.failList.length" :data="importResult.failList"
                size="small" stripe style="margin-top: 12px">
        <el-table-column prop="row" label="行号" width="70" />
        <el-table-column prop="bookname" label="书名" min-width="120" show-overflow-tooltip />
        <el-table-column prop="reason" label="原因" min-width="180" show-overflow-tooltip />
      </el-table>
      <template #footer>
        <el-button type="primary" @click="importVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 借阅确认弹窗（自选借期） -->
    <el-dialog v-model="borrowVisible" title="确认借阅" width="420px">
      <el-form label-width="90px">
        <el-form-item label="图书">
          <span>{{ borrowForm.bookname }}</span>
        </el-form-item>
        <el-form-item label="借阅天数">
          <el-input-number v-model="borrowForm.days" :min="1" :max="maxDays" style="width:100%" />
        </el-form-item>
        <div class="field-tip">最长可借 {{ maxDays }} 天，超过上限将无法借阅。</div>
      </el-form>
      <template #footer>
        <el-button @click="borrowVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="confirmBorrow">确认借阅</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import bookApi from '../api/book'
import borrowApi from '../api/borrow'
import { useUserStore } from '../store/user'
import { BOOK_CATEGORIES, categoryTagType } from '../constants/bookCategories'

const store = useUserStore()
const loading = ref(false)
const saving = ref(false)
const importVisible = ref(false)
const importing = ref(false)
const importResult = ref({ success: 0, failCount: 0, failList: [] })
const books = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')
const searchMode = ref('simple')
const advKeyword = ref('')
const advIsbn = ref('')
const searchCategory = ref('')
const dialogVisible = ref(false)
const editId = ref(null)
const priceVisible = ref(false)
const priceForm = reactive({ id: null, bookname: '', price: 0 })
const borrowVisible = ref(false)
const borrowForm = reactive({ id: null, bookname: '', days: 30 })
const maxDays = ref(30)
const defaultDays = ref(30)
let optionsLoaded = false
const formRef = ref()
const form = reactive({ bookname: '', author: '', isbn: '', publish: '', category: '', price: 0, stock: 0, date: '', pic: '' })
const rules = {
  bookname: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  isbn: [{ required: true, message: '请输入ISBN', trigger: 'blur' }]
}

function resetSearch() {
  keyword.value = ''
  advKeyword.value = ''
  advIsbn.value = ''
  searchCategory.value = ''
  loadData()
}

async function loadData() {
  loading.value = true
  try {
    const params = { current: current.value, size: size.value }
    if (searchMode.value === 'simple') {
      params.keyword = keyword.value
    } else {
      params.keyword = advKeyword.value
      params.isbn = advIsbn.value
    }
    if (searchCategory.value) params.category = searchCategory.value
    const res = await bookApi.list(params)
    books.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openAdd() {
  editId.value = null
  Object.assign(form, { bookname: '', author: '', isbn: '', publish: '', category: '', price: 0, stock: 0, date: '', pic: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  editId.value = row.id
  Object.assign(form, row)
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      if (editId.value) await bookApi.updateBasic(editId.value, form)
      else await bookApi.add(form)
      ElMessage.success(editId.value ? '更新成功' : '添加成功，待财务核价入库')
      dialogVisible.value = false
      loadData()
    } finally {
      saving.value = false
    }
  })
}

function openPrice(row) {
  priceForm.id = row.id
  priceForm.bookname = row.bookname
  priceForm.price = row.price ?? 0
  priceVisible.value = true
}

async function savePrice() {
  saving.value = true
  try {
    await bookApi.updatePrice(priceForm.id, priceForm.price)
    ElMessage.success('价格已更新')
    priceVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

function statusLabel(status) {
  const map = { PENDING_PRICE: '待定价', AVAILABLE: '在馆', BORROWED_OUT: '已借出', MAINTENANCE: '维修中', OFF_SHELF: '已下架' }
  return map[status] || status || '未知'
}

function statusTagType(status) {
  const map = { PENDING_PRICE: 'warning', AVAILABLE: 'success', BORROWED_OUT: 'info', MAINTENANCE: 'danger', OFF_SHELF: 'danger' }
  return map[status] || 'info'
}

async function onFileChange(file) {
  const raw = file.raw
  if (!raw) return
  if (!/\.csv$/i.test(raw.name)) {
    ElMessage.error('仅支持 CSV 文件')
    return
  }
  importing.value = true
  try {
    const formData = new FormData()
    formData.append('file', raw)
    const res = await bookApi.importCsv(formData)
    importResult.value = res.data || { success: 0, failCount: 0, failList: [] }
    importVisible.value = true
    loadData()
  } finally {
    importing.value = false
  }
}

async function doDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除《${row.bookname}》？`, '提示', { type: 'warning' })
    await bookApi.delete(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    // 用户取消
  }
}

async function loadBorrowOptions() {
  if (optionsLoaded) return
  try {
    const res = await borrowApi.options()
    maxDays.value = res.data.maxDays ?? 30
    defaultDays.value = res.data.defaultDays ?? 30
  } catch (e) {
    // 配置拉取失败时保留默认 30 天，拦截器已提示
  } finally {
    optionsLoaded = true
  }
}

function doBorrow(row) {
  loadBorrowOptions()
  borrowForm.id = row.id
  borrowForm.bookname = row.bookname
  borrowForm.days = defaultDays.value
  borrowVisible.value = true
}

async function confirmBorrow() {
  const days = Number(borrowForm.days)
  if (!days || days <= 0) {
    ElMessage.warning('请选择有效的借阅天数')
    return
  }
  if (days > maxDays.value) {
    ElMessage.warning(`借阅天数不能超过最大可借天数（${maxDays.value} 天）`)
    return
  }
  saving.value = true
  try {
    await borrowApi.borrow(borrowForm.id, days)
    ElMessage.success('借阅成功')
    borrowVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-actions { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.field-tip { font-size: 12px; color: #909399; line-height: 1.4; }
.pagination { display: flex; justify-content: flex-end; margin-top: 20px; }
@media (max-width: 768px) {
  .header-actions { width: 100%; }
  .header-actions .el-input { width: 100% !important; }
}
</style>
