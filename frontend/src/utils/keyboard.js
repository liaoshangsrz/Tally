/* 软键盘定位：
   1) 键盘弹起时把键盘高度写进 --kb，贴底弹层的底边正好抬到键盘上沿，中间不留空；
   2) 键盘在场时弹层高度跟着内容走，内容到哪面板到哪，不会拖一片空白到底；
   3) 内容装不下就在弹层内部滚，并把聚焦的输入框带到键盘上方，保证整框可见；
   4) iOS 有时不补发 resize，这里带着定时看门，键盘落回去就把状态清掉。 */

let installed = false
let current = null
let watch = 0

function kbHeight() {
  const vv = window.visualViewport
  if (!vv || !vv.height) return 0
  const gap = Math.round(window.innerHeight - vv.height - vv.offsetTop)
  return gap > 150 ? gap : 0
}

function setState(kb) {
  const root = document.documentElement
  if (kb > 0) {
    root.style.setProperty('--kb', kb + 'px')
    root.classList.add('kb-up')
  } else {
    root.style.removeProperty('--kb')
    root.classList.remove('kb-up')
  }
}

/* 最近的可滚动祖先；没有就落到 window 上 */
function scrollerOf(el) {
  let p = el.parentElement
  while (p && p !== document.documentElement && p !== document.body) {
    const st = getComputedStyle(p)
    if (/(auto|scroll)/.test(st.overflowY) && p.scrollHeight - p.clientHeight > 4) return p
    p = p.parentElement
  }
  return null
}

/* 把输入框滚到可见区（键盘顶）之上 */
function reveal() {
  const el = current
  if (!el || !el.isConnected) return
  const vv = window.visualViewport
  const visibleBottom = vv ? vv.offsetTop + vv.height : window.innerHeight
  const sc = scrollerOf(el)
  let limit = visibleBottom - 14
  if (sc) limit = Math.min(limit, sc.getBoundingClientRect().bottom - 14)
  const r = el.getBoundingClientRect()
  if (r.bottom <= limit) return
  const dy = Math.ceil(r.bottom - limit)
  if (sc) sc.scrollTop += dy
  else window.scrollBy(0, dy)
}

function sync() {
  const kb = current ? kbHeight() : 0
  setState(kb)
  if (kb > 0) {
    reveal()
    startWatch()
  } else {
    stopWatch()
  }
}

/* 键盘落下后把被我们滚过的容器放回原位 */
function resetScroll(el) {
  const sc = el && scrollerOf(el)
  if (sc && sc.classList.contains('mbs')) sc.scrollTop = 0
}

function startWatch() {
  if (watch) return
  watch = setInterval(() => {
    const el = current
    if (!el || !el.isConnected || document.activeElement !== el) {
      resetScroll(el)
      current = null
      stopWatch()
      setState(0)
      return
    }
    const kb = kbHeight()
    if (kb) {
      reveal()
    } else {
      stopWatch()
      setState(0)
      resetScroll(el)
    }
  }, 220)
}

function stopWatch() {
  if (!watch) return
  clearInterval(watch)
  watch = 0
}

function onFocusIn(e) {
  const t = e.target
  if (!t || (t.tagName !== 'INPUT' && t.tagName !== 'TEXTAREA')) return
  current = t
  /* 键盘起落有动画，量尺寸要等它落位 */
  setTimeout(sync, 240)
  setTimeout(sync, 600)
}

function onFocusOut(e) {
  if (e.target !== current) return
  /* 失焦后键盘还会滑一会儿，隔一小段再按当时的视口定状态 */
  setTimeout(sync, 80)
  setTimeout(() => {
    const a = document.activeElement
    if (!a || (a.tagName !== 'INPUT' && a.tagName !== 'TEXTAREA')) current = null
    sync()
  }, 380)
}

export function installKeyboardAnchor() {
  if (installed || typeof window === 'undefined') return
  installed = true
  const vv = window.visualViewport
  if (vv) {
    vv.addEventListener('resize', sync)
    vv.addEventListener('scroll', sync)
  }
  window.addEventListener('resize', sync)
  document.addEventListener('focusin', onFocusIn, true)
  document.addEventListener('focusout', onFocusOut, true)
  window.addEventListener('orientationchange', () => setTimeout(sync, 260))
}
