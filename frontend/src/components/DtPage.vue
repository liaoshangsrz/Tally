<template>
  <div class="dtp" :class="{ on: state.dtOpen }">
    <div class="dtp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>全部记录</h2>
      <button class="dtp-sbtn" :class="{ on: state.dtSearch }" title="搜索" @click="toggleSearch">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="11" cy="11" r="6.6" /><path d="M16 16l4.2 4.2" />
        </svg>
      </button>
    </div>

    <div class="dtp-swrap" :class="{ on: state.dtSearch, jump: jumping }">
      <div class="dtp-s">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="11" cy="11" r="6.6" /><path d="M16 16l4.2 4.2" />
        </svg>
        <input
          ref="searchEl"
          v-model="state.searchText"
          class="dtp-si"
          placeholder="备注、分类、账户或金额"
          @keydown.esc="state.searchText = ''"
        />
        <button v-if="state.searchText" class="dtp-sx" title="清空" @click="state.searchText = ''">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round">
            <path d="M7 7l10 10M17 7L7 17" />
          </svg>
        </button>
      </div>
    </div>

    <div ref="bodyEl" class="dtp-body">
      <div class="dtp-mrow">
        <button class="dtp-month" @click.stop="toggleMonthMenu">
          <span>{{ year }}年{{ month }}月</span>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 6l6 6-6 6" />
          </svg>
        </button>
        <button v-show="showToday" class="dtp-today" @click="toToday">回今天</button>
        <button class="dtp-filter" @click.stop="toggleTypeMenu">
          <svg class="g" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <rect x="3.5" y="3.5" width="7" height="7" rx="2" />
            <rect x="13.5" y="3.5" width="7" height="7" rx="2" />
            <rect x="3.5" y="13.5" width="7" height="7" rx="2" />
            <rect x="13.5" y="13.5" width="7" height="7" rx="2" />
          </svg>
          <span>{{ typeText }}</span>
          <svg class="cv" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M6 9l6 6 6-6" />
          </svg>
        </button>
      </div>

      <div class="dtp-sum">
        <span>月支出</span><b>{{ '¥' + fmt(sumPay) }}</b>
        <span class="sep">｜</span>
        <span>月收入</span><b class="in">{{ '¥' + fmt(sumInc) }}</b>
        <button class="dtp-ana" @click="openPage('stat')">收支分析 ›</button>
      </div>

      <!-- 日历常驻：周一起头，底色按当日净额深浅；搜关键字时让位给结果 -->
      <div v-show="!state.searchText.trim()" class="dtp-cal">
        <div class="dtp-wk">
          <span>一</span><span>二</span><span>三</span><span>四</span><span>五</span><span>六</span><span>日</span>
        </div>
        <div class="dtp-grid">
          <div
            v-for="(c, i) in cells"
            :key="i"
            class="dtp-d"
            :class="{ pad: c.pad, on: c.key && c.key === sel, td: c.key === today }"
            :style="c.bg ? { background: c.bg } : null"
            @click="pickDay(c)"
          >
            <template v-if="!c.pad">
              <i>{{ c.day }}</i>
              <em>{{ c.text }}</em>
            </template>
          </div>
        </div>
        <div class="dtp-legend">
          <span class="lb">收入多</span>
          <i v-for="(c, i) in incTone.slice().reverse()" :key="'i' + i" :style="{ background: c }"></i>
          <i style="background: var(--fill)"></i>
          <i v-for="(c, i) in payTone" :key="'p' + i" :style="{ background: c }"></i>
          <span class="rb">支出多</span>
        </div>
      </div>

      <div class="dtp-list">
        <div v-if="!groups.length" class="dtp-empty">{{ state.searchText.trim() ? '没有匹配的记录' : (sel ? '这一天还没有记录' : '这个月还没有记录') }}</div>

        <div v-for="g in groups" :key="g.key" class="dtp-card">
          <div class="dtp-dh">
            <div class="d">{{ g.label }}<em>{{ g.weekday }}</em></div>
            <div class="s">支 ¥{{ fmt(g.pay) }} ｜ 收 ¥{{ fmt(g.inc) }}</div>
          </div>
          <div class="dtp-bd">
            <button
              v-for="b in g.items"
              :key="b.id"
              class="dtp-it"
              :class="{ tapped: tapped === b.id, 'press-on': pressing === b.id, 'ctx-on': !!ctx && ctx.bill.id === b.id }"
              @pointerdown="onDown($event, b)"
              @pointerup="onUp"
              @pointercancel="onUp"
              @pointerleave="onUp"
              @click="onClick(b)"
              @contextmenu.prevent="openCtx($event, b)"
            >
              <span class="dtp-ic"><CatPic :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" /></span>
              <span class="dtp-mw">
                <span class="dtp-ttl">{{ b.note }}</span>
                <span class="dtp-sub">{{ b.billTime }} ｜ {{ b.subName }}</span>
              </span>
              <span class="dtp-amt" :class="{ in: b.amount > 0 }">{{ money(b.amount) }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <div v-show="typeMenu" class="dtp-menu">
      <button v-for="t in TYPES" :key="t.k" :class="{ on: type === t.k }" @click="setType(t)">{{ t.label }}</button>
    </div>

    <div v-show="monthMenu" class="dtp-menu" style="left: 14px; right: auto">
      <button v-for="m in monthOptions" :key="m.key" :class="{ on: m.y === year && m.m === month }" @click="pickMonth(m)">
        {{ m.y }}年{{ m.m }}月
      </button>
    </div>

    <div v-if="ctx" class="ctx-mask" @click="ctx = null" @contextmenu.prevent></div>
    <div v-if="ctx" class="dtp-ctx" :style="{ left: ctx.x + 'px', top: ctx.y + 'px' }">
      <button @click="ctxEdit">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <path d="M4 20h4L19 9l-4-4L4 16z" /><path d="M14 6l4 4" />
        </svg>
        编辑这笔
      </button>
      <button class="danger" @click="ctxDel">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
          <path d="M4 7h16M9 7V5h6v2M7 7l1 13h8l1-13" />
        </svg>
        删除这笔
      </button>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { state, openDetail, removeBillWithUndo, toast, openPage } from '../store/ledger'
import { fmt, money, pad2, todayStr, WK } from '../utils/format'
import api from '../api'
import { tone as themeTone } from '../store/theme'

const TYPES = [
  { k: 'all', label: '全部' },
  { k: 'pay', label: '支出' },
  { k: 'inc', label: '收入' }
]
/* 热力格的六档底色：浅色下是实色，深色下换成同色相的低透明度，
   黑底上叠出来才不会像一块块白砖 */
const PAY_TONE = ['#dfe8ff', '#c3d5ff', '#a3bdff']
const INC_TONE = ['#fff2e4', '#ffe3c8', '#ffcf9e']
const PAY_TONE_D = ['rgba(76,125,255,.18)', 'rgba(76,125,255,.32)', 'rgba(76,125,255,.48)']
const INC_TONE_D = ['rgba(255,159,67,.18)', 'rgba(255,159,67,.32)', 'rgba(255,159,67,.48)']
const isDark = computed(() => themeTone.value === 'dark')
const payTone = computed(() => (isDark.value ? PAY_TONE_D : PAY_TONE))
const incTone = computed(() => (isDark.value ? INC_TONE_D : INC_TONE))
const today = todayStr()

const year = ref(state.year)
const month = ref(state.month)
const rows = ref([])
const sel = ref('')
const type = ref('all')
const typeMenu = ref(false)
const monthMenu = ref(false)
const bodyEl = ref(null)
const searchEl = ref(null)
const jumping = ref(false)

/* 长按菜单：和首页流水同一套，430ms 呼出，右键同效 */
const ctx = ref(null)
/* 按下的瞬间就高亮 */
const pressing = ref(null)
let pressTimer = 0
let longPressed = false
/* 点完图标弹一下 */
const tapped = ref(null)
let tapTimer = 0

function placeCtx(x, y) {
  return { x: Math.min(x, window.innerWidth - 170), y: Math.min(y, window.innerHeight - 150) }
}

function onDown(e, b) {
  longPressed = false
  clearTimeout(pressTimer)
  /* 右键交给 contextmenu，不进按下态也不起长按计时 */
  if (e.button !== 0) {
    pressing.value = null
    return
  }
  pressing.value = b.id
  const p = placeCtx(e.clientX, e.clientY)
  pressTimer = setTimeout(() => {
    longPressed = true
    ctx.value = { ...p, bill: b }
  }, 430)
}

function onUp(e) {
  clearTimeout(pressTimer)
  pressing.value = null
  if (e && e.button === 2) longPressed = false
}

function openCtx(e, b) {
  clearTimeout(pressTimer)
  longPressed = true
  pressing.value = null
  ctx.value = { ...placeCtx(e.clientX, e.clientY), bill: b }
}

function onClick(b) {
  if (longPressed) {
    longPressed = false
    return
  }
  tapped.value = b.id
  clearTimeout(tapTimer)
  tapTimer = setTimeout(() => (tapped.value = null), 360)
  openDetail(b)
}

function ctxEdit() {
  openDetail(ctx.value.bill)
  ctx.value = null
}

async function ctxDel() {
  const b = ctx.value.bill
  ctx.value = null
  try {
    await removeBillWithUndo(b)
    await reload()
  } catch (e) {
    toast(e.message || '删除失败')
  }
}

const typeText = computed(() => (TYPES.find((t) => t.k === type.value) || TYPES[0]).label)

/** 原型：选中了某天，或不在本月，才露「回今天」 */
const showToday = computed(() => !!sel.value || `${year.value}-${pad2(month.value)}` !== today.slice(0, 7))

const monthOptions = computed(() => {
  const out = []
  const now = new Date()
  const cur = new Date(now.getFullYear(), now.getMonth(), 1).getTime()
  for (let i = -3; i <= 1; i++) {
    const d = new Date(year.value, month.value - 1 + i, 1)
    if (d.getTime() > cur) continue
    const y = d.getFullYear()
    const m = d.getMonth() + 1
    out.push({ y, m, key: `${y}-${m}` })
  }
  return out
})

watch(
  () => state.dtOpen,
  async (v) => {
    if (!v) return
    year.value = state.year
    month.value = state.month
    sel.value = ''
    type.value = 'all'
    typeMenu.value = false
    monthMenu.value = false
    /* 先用首页已经拿到的当月账单垫上，滑入的过程中列表就是满的，
       等接口回来再换成完整数据，避免滑到一半突然填充 */
    const head = `${state.year}-${pad2(state.month)}`
    rows.value = state.bills.filter((b) => String(b.billDate).startsWith(head))
    if (bodyEl.value) bodyEl.value.scrollTop = 0
    /* 进页面时搜索条直接就位，不要跟着页面一起撑开，两个动画叠在一起会显得抖 */
    jumping.value = true
    nextTick(() => {
      jumping.value = false
      if (state.dtSearch) searchEl.value?.focus({ preventScroll: true })
    })
    await reload()
  }
)

watch([year, month], async () => {
  sel.value = ''
  if (state.dtOpen) await reload()
})

/* 撤销删除只动了 state.bills，明细页要跟着重拉一次 */
watch(
  () => state.bills.length,
  async () => {
    if (state.dtOpen) await reload()
  }
)

async function reload() {
  const last = new Date(year.value, month.value, 0).getDate()
  const from = `${year.value}-${pad2(month.value)}-01`
  const to = `${year.value}-${pad2(month.value)}-${pad2(last)}`
  try {
    rows.value = (await api.range(from, to)) || []
  } catch (e) {
    rows.value = state.bills.filter((b) => b.billDate >= from && b.billDate <= to)
  }
}

/** 每日净额：格子上那串金额和底色都由它来 */
const dailyNet = computed(() => {
  const map = {}
  rows.value.forEach((b) => {
    map[b.billDate] = (map[b.billDate] || 0) + Number(b.amount)
  })
  return map
})

/** 原型 moneyAbs：千元以上取整，其余两位小数 */
function moneyAbs(n) {
  const a = Math.abs(n)
  return (n < 0 ? '-' : '+') + fmt(a)
}

const cells = computed(() => {
  const net = dailyNet.value
  let mx = 0
  Object.keys(net).forEach((k) => {
    mx = Math.max(mx, Math.abs(net[k]))
  })

  const first = new Date(year.value, month.value - 1, 1)
  const offset = (first.getDay() + 6) % 7
  const total = new Date(year.value, month.value, 0).getDate()

  const out = []
  for (let i = 0; i < offset; i++) out.push({ pad: true })
  for (let d = 1; d <= total; d++) {
    const key = `${year.value}-${pad2(month.value)}-${pad2(d)}`
    const v = net[key] || 0
    let bg = ''
    if (v) {
      const r = mx ? Math.abs(v) / mx : 0
      const i = r < 0.4 ? 0 : r < 0.75 ? 1 : 2
      bg = (v > 0 ? incTone.value : payTone.value)[i]
    }
    out.push({
      key,
      day: d,
      bg,
      text: Object.prototype.hasOwnProperty.call(net, key) ? moneyAbs(v) : ''
    })
  }
  return out
})

const sumPay = computed(() => rows.value.reduce((s, b) => (Number(b.amount) < 0 ? s - Number(b.amount) : s), 0))
const sumInc = computed(() => rows.value.reduce((s, b) => (Number(b.amount) > 0 ? s + Number(b.amount) : s), 0))

const groups = computed(() => {
  const q = (state.searchText || '').trim().toLowerCase()
  const list = rows.value.filter((b) => {
    if (sel.value && b.billDate !== sel.value) return false
    if (type.value === 'pay' && !(Number(b.amount) < 0)) return false
    if (type.value === 'inc' && !(Number(b.amount) > 0)) return false
    if (!q) return true
    /* 搜备注、一级/二级分类、账户，金额按绝对值比，输入 16 能搜到 -16.04 */
    const hay = [b.note, b.catName, b.subName, b.account, Math.abs(Number(b.amount) || 0)]
      .filter((x) => x !== null && x !== undefined && x !== '')
      .join(' ')
      .toLowerCase()
    return hay.includes(q)
  })

  const map = {}
  const order = []
  list.forEach((b) => {
    if (!map[b.billDate]) {
      map[b.billDate] = []
      order.push(b.billDate)
    }
    map[b.billDate].push(b)
  })
  order.sort((a, b) => (a < b ? 1 : -1))

  return order.map((key) => {
    const items = map[key].slice().sort((a, b) => (a.billTime < b.billTime ? 1 : -1))
    const pay = items.reduce((s, b) => (Number(b.amount) < 0 ? s - Number(b.amount) : s), 0)
    const inc = items.reduce((s, b) => (Number(b.amount) > 0 ? s + Number(b.amount) : s), 0)
    const d = new Date(key.replace(/-/g, '/'))
    return {
      key,
      items,
      pay,
      inc,
      label: (key === today ? '今天 ' : '') + `${month.value}月${d.getDate()}日`,
      weekday: WK[d.getDay()]
    }
  })
})

function pickDay(c) {
  if (c.pad) return
  sel.value = sel.value === c.key ? '' : c.key
  if (sel.value && bodyEl.value) {
    setTimeout(() => {
      bodyEl.value.scrollTo({ top: Math.min(bodyEl.value.scrollTop, 260), behavior: 'smooth' })
    }, 30)
  }
}

function toToday() {
  const now = new Date()
  year.value = now.getFullYear()
  month.value = now.getMonth() + 1
  sel.value = today
}

function setType(t) {
  type.value = t.k
  typeMenu.value = false
}

function pickMonth(m) {
  const now = new Date()
  if (m.y > now.getFullYear() || (m.y === now.getFullYear() && m.m > now.getMonth() + 1)) return
  year.value = m.y
  month.value = m.m
  sel.value = ''
  monthMenu.value = false
}

function toggleTypeMenu() {
  typeMenu.value = !typeMenu.value
  monthMenu.value = false
}

function toggleMonthMenu() {
  monthMenu.value = !monthMenu.value
  typeMenu.value = false
}

function close() {
  /* 只关页面，搜索条保持原样跟着一起滑出去；下次打开时 openDt/openSearch 会重置 */
  state.dtOpen = false
  document.body.classList.remove('dt-open')
}

/** 顶栏放大镜进来时已展开，点这里收起/展开 */
function toggleSearch() {
  if (state.dtSearch) {
    state.dtSearch = false
    state.searchText = ''
    return
  }
  state.dtSearch = true
  nextTick(() => searchEl.value?.focus({ preventScroll: true }))
}

/** 原型：点空白处收起两个菜单 */
function onDocClick() {
  typeMenu.value = false
  monthMenu.value = false
}

onMounted(() => document.addEventListener('click', onDocClick))
onUnmounted(() => {
  document.removeEventListener('click', onDocClick)
  clearTimeout(pressTimer)
  clearTimeout(tapTimer)
})
</script>
