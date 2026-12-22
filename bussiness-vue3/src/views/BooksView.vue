<template>
  <div>
    <div class="toolbar">
      <input v-model="filters.keyword" class="input" placeholder="搜索书名 / 作者 / ISBN" @keyup.enter="onSearch" />
      <select v-model="filters.category" class="select">
        <option value="">全部分类</option>
        <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
      </select>
      <button class="btn btn-primary" @click="onSearch">查询</button>
      <div class="spacer"></div>
      <button v-if="canAdd" class="btn btn-primary" @click="openModal()">＋ 新增图书</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>书名</th>
            <th>ISBN</th>
            <th>作者</th>
            <th>分类</th>
            <th>定价</th>
            <th>馆藏位置</th>
            <th>库存</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="book in list" :key="book.id">
            <td>{{ book.bookname }}</td>
            <td class="muted">{{ book.isbn }}</td>
            <td>{{ book.author }}</td>
            <td>{{ book.category }}</td>
            <td>¥{{ formatPrice(book.price) }}</td>
            <td class="muted">{{ location(book) }}</td>
            <td>{{ book.stock }}</td>
            <td><span class="badge" :class="statusBadge(book.status)">{{ statusText(book.status) }}</span></td>
            <td class="actions">
              <button v-if="canBorrow" class="btn btn-primary btn-sm" :disabled="!borrowable(book)" @click="onBorrow(book)">借阅</button>
              <button v-if="canEdit" class="btn btn-ghost btn-sm" @click="openModal(book)">编辑</button>
              <button v-if="canDelete" class="btn btn-danger btn-sm" @click="onDelete(book)">删除</button>
              <span v-if="!canBorrow && !canEdit && !canDelete" class="muted">只读</span>
            </td>
          </tr>
          <tr v-if="!list.length">
            <td colspan="9" class="empty">暂无符合条件的图书</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pagination">
      <button :disabled="page <= 1" @click="changePage(page - 1)">上一页</button>
      <span>第 {{ page }} / {{ totalPages }} 页</span>
      <button :disabled="page >= totalPages" @click="changePage(page + 1)">下一页</button>
    </div>

    <div v-if="modal.visible" class="modal-mask" @click.self="closeModal">
      <div class="modal">
        <div class="modal-header">
          <h3>{{ modal.editing ? '编辑图书' : '新增图书' }}</h3>
          <button class="btn btn-ghost btn-sm" @click="closeModal">✕</button>
        </div>
        <form @submit.prevent="onSave">
          <div class="form-row">
            <div class="form-group">
              <label>书名 *</label>
              <input v-model="form.bookname" class="input" />
            </div>
            <div class="form-group">
              <label>ISBN *</label>
              <input v-model="form.isbn" class="input" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>作者 *</label>
              <input v-model="form.author" class="input" />
            </div>
            <div class="form-group">
              <label>分类 *</label>
              <select v-model="form.category" class="select">
                <option value="">请选择分类</option>
                <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
              </select>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>定价（元）</label>
              <input v-model="form.price" type="number" min="0" step="0.01" class="input" />
            </div>
            <div class="form-group">
              <label>出版社</label>
              <input v-model="form.publish" class="input" />
            </div>
            <div class="form-group">
              <label>库存</label>
              <input v-model.number="form.stock" type="number" min="0" class="input" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>楼层</label>
              <input v-model="form.locationFloor" class="input" />
            </div>
            <div class="form-group">
              <label>书架</label>
              <input v-model="form.locationShelf" class="input" />
            </div>
            <div class="form-group">
              <label>层位</label>
              <input v-model="form.locationPosition" class="input" />
            </div>
          </div>
          <div v-if="modal.error" class="error">{{ modal.error }}</div>
          <div class="modal-footer">
            <button type="button" class="btn btn-ghost" @click="closeModal">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="modal.saving">保存</button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { listBooks, createBook, updateBook, removeBook } from '../api/book'
import { borrowBook as borrowApi } from '../api/borrow'
import { userStore } from '../store/user'
import { BOOK_CATEGORIES, BOOK_STATUS } from '../constants/bookCategories'

const categories = BOOK_CATEGORIES
// 按 RBAC 权限码门控：系统管理员只有 book:view，看不到增删改按钮
const canAdd = computed(() => userStore.hasPerm('book:add'))
const canEdit = computed(() => userStore.hasPerm('book:edit'))
const canDelete = computed(() => userStore.hasPerm('book:delete'))
const canBorrow = computed(() => userStore.hasRole('READER'))

const filters = reactive({ keyword: '', category: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size)))

const modal = reactive({ visible: false, editing: null, saving: false, error: '' })
const form = reactive(blankForm())

function blankForm() {
  return {
    bookname: '',
    isbn: '',
    author: '',
    category: '',
    price: '',
    publish: '',
    stock: 1,
    locationFloor: '',
    locationShelf: '',
    locationPosition: ''
  }
}

async function load() {
  try {
    const res = await listBooks({ page: page.value, size, keyword: filters.keyword, category: filters.category })
    if (res.code === 200) {
      list.value = res.data.list || []
      total.value = res.data.total || 0
    }
  } catch (e) {
    console.error(e)
  }
}

function onSearch() {
  page.value = 1
  load()
}

function changePage(p) {
  page.value = p
  load()
}

function borrowable(book) {
  return book.stock > 0 && book.status === 'AVAILABLE'
}

function location(book) {
  return [book.locationFloor, book.locationShelf, book.locationPosition].filter(Boolean).join(' / ') || '—'
}

function formatPrice(price) {
  return price == null ? '0.00' : Number(price).toFixed(2)
}

function statusText(status) {
  return BOOK_STATUS[status] || status
}

function statusBadge(status) {
  const map = {
    AVAILABLE: 'badge-success',
    BORROWED_OUT: 'badge-danger',
    PENDING_PRICE: 'badge-warning',
    MAINTENANCE: 'badge-info',
    OFF_SHELF: 'badge-info'
  }
  return map[status] || 'badge-info'
}

async function onBorrow(book) {
  if (!window.confirm(`确认借阅《${book.bookname}》？`)) return
  try {
    const res = await borrowApi({ bookId: book.id })
    if (res.code === 200) {
      window.alert('借阅成功')
      load()
    } else {
      window.alert(res.message || '借阅失败')
    }
  } catch (e) {
    window.alert(e.message)
  }
}

function openModal(book) {
  modal.error = ''
  if (book) {
    modal.editing = book
    Object.assign(form, {
      bookname: book.bookname,
      isbn: book.isbn,
      author: book.author,
      category: book.category,
      price: book.price ?? '',
      publish: book.publish || '',
      stock: book.stock ?? 1,
      locationFloor: book.locationFloor || '',
      locationShelf: book.locationShelf || '',
      locationPosition: book.locationPosition || ''
    })
  } else {
    modal.editing = null
    Object.assign(form, blankForm())
  }
  modal.visible = true
}

function closeModal() {
  modal.visible = false
  modal.editing = null
}

async function onSave() {
  if (!form.bookname.trim() || !form.isbn.trim() || !form.author.trim() || !form.category) {
    modal.error = '书名、ISBN、作者、分类为必填项'
    return
  }
  modal.saving = true
  modal.error = ''
  try {
    const payload = { ...form }
    if (modal.editing) {
      const res = await updateBook(modal.editing.id, payload)
      if (res.code !== 200) throw new Error(res.message)
    } else {
      const res = await createBook(payload)
      if (res.code !== 200) throw new Error(res.message)
    }
    closeModal()
    load()
  } catch (e) {
    modal.error = e.message
  } finally {
    modal.saving = false
  }
}

async function onDelete(book) {
  if (!window.confirm(`确认删除《${book.bookname}》？该操作不可恢复。`)) return
  try {
    const res = await removeBook(book.id)
    if (res.code === 200) load()
    else window.alert(res.message || '删除失败')
  } catch (e) {
    window.alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.actions {
  display: flex;
  gap: 8px;
}

.error {
  background: var(--danger-soft);
  color: var(--danger);
  border-radius: var(--radius-control);
  padding: 10px 12px;
  font-size: 13px;
  margin-top: 16px;
}
</style>
