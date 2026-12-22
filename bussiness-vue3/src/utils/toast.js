// 轻量提示条：项目未引入 Element Plus，这里用等价的内联 toast 提供 ElMessage.warning 的效果
let box = null
let timer = null

export function toast(message, type = 'warning', duration = 3600) {
  if (!message) return
  if (!box) {
    box = document.createElement('div')
    box.id = 'app-toast'
    box.style.cssText = [
      'position:fixed',
      'top:18px',
      'left:50%',
      'transform:translateX(-50%)',
      'z-index:9999',
      'display:none',
      'max-width:min(680px, 92vw)',
      'padding:10px 16px',
      'border-radius:8px',
      'font-size:13px',
      'line-height:1.6',
      'box-shadow:0 6px 24px rgba(0,0,0,.16)',
      'transition:opacity .18s ease'
    ].join(';')
    document.body.appendChild(box)
  }
  const palette = {
    warning: { bg: '#fff8e6', border: '#f0c36d', color: '#8a5b00' },
    success: { bg: '#eefaf1', border: '#7bc79a', color: '#1f6b3d' },
    error: { bg: '#fdeeee', border: '#e08c8c', color: '#8c2b2b' }
  }[type] || { bg: '#f4f5f7', border: '#c9ccd1', color: '#333' }

  box.style.background = palette.bg
  box.style.border = '1px solid ' + palette.border
  box.style.color = palette.color
  box.textContent = message
  box.style.display = 'block'
  box.style.opacity = '1'

  if (timer) clearTimeout(timer)
  timer = setTimeout(() => {
    box.style.opacity = '0'
    setTimeout(() => { box.style.display = 'none' }, 200)
  }, duration)
}

export const warn = (message) => toast(message, 'warning')
export const ok = (message) => toast(message, 'success')
