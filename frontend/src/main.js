import { createApp } from 'vue'
import Root from './Root.vue'
import '@fontsource/zcool-kuaile/400.css'
import './styles/app.css'
import { installKeyboardAnchor } from './utils/keyboard'
import { applyTheme } from './store/theme'

/* index.html 里已经按 localStorage 定过一次，这里再对齐一遍：
   系统偏好在这一刻可能刚变过，重新算一次最稳 */
applyTheme()

installKeyboardAnchor()
/* 全站图标兜底：分类/账户图标文件缺失时换成中性占位图，避免出现浏览器破图 */
const ICON_FALLBACK = 'data:image/svg+xml;utf8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><circle cx="20" cy="20" r="15" fill="#EEF1F6"/><text x="20" y="20" text-anchor="middle" dominant-baseline="central" font-size="16" font-weight="700" fill="#8E96A6">?</text></svg>'
)
document.addEventListener('error', (e) => {
  const el = e.target
  if (!el || el.tagName !== 'IMG') return
  const src = el.getAttribute('src') || ''
  if (!src.includes('/icons/') || el.dataset.fb) return
  el.dataset.fb = '1'
  el.src = ICON_FALLBACK
}, true)

createApp(Root).mount('#app')

/* 纯图标按钮补齐无障碍名称：有 title 就用 title，动态渲染的按钮也覆盖 */
function fillAria(root) {
  root.querySelectorAll?.('button').forEach((b) => {
    if (b.hasAttribute('aria-label') && b.getAttribute('aria-label')) return
    if ((b.textContent || '').trim()) return
    const t = b.getAttribute('title')
    if (t) b.setAttribute('aria-label', t)
  })
}
fillAria(document)
new MutationObserver((muts) => {
  muts.forEach((m) => m.addedNodes.forEach((n) => n.nodeType === 1 && fillAria(n)))
}).observe(document.body, { childList: true, subtree: true })