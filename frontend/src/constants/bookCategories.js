// 图书分类字典
// 说明：分类继续使用 bookinfo.category 字符串字段，不建分类表、不加外键；
// 本文件是前端唯一的分类口径来源，搜索下拉、表格标签、录入表单统一引用。

export const BOOK_CATEGORIES = [
  '计算机/IT',
  '文学小说',
  '历史地理',
  '医药卫生',
  '红色经典',
  '经史子集',
  '自然科学',
  '经济管理',
  '其他'
]

// 分类标签配色（对应 el-tag 的 type），未匹配走 info
const CATEGORY_TAG_TYPE = {
  '计算机/IT': 'primary',
  '文学小说': 'danger',
  '历史地理': 'info',
  '医药卫生': 'success',
  '红色经典': 'danger',
  '经史子集': 'warning',
  '自然科学': 'primary',
  '经济管理': 'warning',
  '其他': 'info'
}

export function categoryTagType(category) {
  return CATEGORY_TAG_TYPE[category] || 'info'
}
