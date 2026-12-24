import { reactive, computed } from 'vue'

/**
 * 外观三档：system 跟随系统 / light / dark。
 * 存的是"用户选了哪一档"，真正落到 DOM 上的只有 light 和 dark 两个值，
 * 跟随系统时按 prefers-color-scheme 现算。样式侧因此只写两套变量。
 */
const KEY = 'tally.theme'
const MODES = ['system', 'light', 'dark']

function read() {
  try {
    const v = localStorage.getItem(KEY)
    return MODES.includes(v) ? v : 'system'
  } catch (e) {
    return 'system'
  }
}

export const theme = reactive({ mode: read(), tick: 0 })

const mq = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null

function resolved() {
  if (theme.mode === 'system') return mq && mq.matches ? 'dark' : 'light'
  return theme.mode
}

/** 把结果写到 <html>：data-theme 给 CSS 用，color-scheme 给原生控件用 */
export function applyTheme() {
  const tone = resolved()
  const html = document.documentElement
  html.setAttribute('data-theme', tone)
  html.style.colorScheme = tone
  const meta = document.querySelector('meta[name="theme-color"]')
  if (meta) meta.setAttribute('content', tone === 'dark' ? '#000000' : '#f2f2f7')
  /* 计数一变，挂在它上面的 computed（图表配色等）就知道该换一套颜色 */
  theme.tick++
}

export function setTheme(mode) {
  if (!MODES.includes(mode)) return
  theme.mode = mode
  try {
    localStorage.setItem(KEY, mode)
  } catch (e) {}
  applyTheme()
}

/** 系统偏好变了，只在"跟随系统"这一档跟着动 */
if (mq) {
  const onChange = () => {
    if (theme.mode === 'system') applyTheme()
  }
  if (mq.addEventListener) mq.addEventListener('change', onChange)
  else if (mq.addListener) mq.addListener(onChange)
}

/** 当前实际生效的那一档，深色模式页要显示勾选对不对外加判断 */
export function activeTone() {
  return resolved()
}

/**
 * 响应式的当前档位：读 theme.mode（切换会触发）和 theme.tick（系统偏好变化会触发）。
 * 图表要按深浅换一套配色时读这个，不要在 JS 里直接查 DOM。
 */
export const tone = computed(() => {
  theme.tick
  return resolved()
})