<template>
  <div class="loadbar" :class="{ on: state.loading }"><i></i></div>

  <div class="shell" :class="{ 'chat-on': state.tab === 'chat' }">
    <TopBar v-if="state.tab === 'record' || state.tab === 'chat'" />

    <div v-show="state.tab === 'record'" class="tabpage" :class="{ active: state.tab === 'record' }" id="page-record">
      <div v-if="booting || state.loading && !state.bills.length" class="sk">
        <div class="sk-card sk-tall">
          <span class="sk-line w40"></span>
          <span class="sk-line w70 big"></span>
          <span class="sk-line w55"></span>
        </div>
        <div class="sk-card">
          <span class="sk-line w30"></span>
          <span class="sk-line w80"></span>
          <span class="sk-line w60"></span>
        </div>
        <div class="sk-card">
          <span class="sk-line w30"></span>
          <span class="sk-line w75"></span>
        </div>
      </div>

      <template v-else>
        <BudgetCard />

        <div v-if="state.offline" class="offline-tip">
          后端未连接
        </div>

        <RecordList />
      </template>
    </div>

    <ChatPage v-if="state.tab === 'chat' && aiOn" />
    <MePage v-if="state.tab === 'me'" />
    <ProfilePage v-if="state.tab === 'profile'" />
  </div>

  <TabBar v-if="state.tab !== 'profile'" />
  <ComposeBar v-if="state.tab === 'record' && !state.aiOpen" />
  <ComposeSheet />
  <AiSheet />
  <SideDrawer />
  <BillDetailSheet />
  <PickSheet />
  <DatePicker />
  <StatPage />
  <BudgetPage />
  <BudgetCalendar />
  <DtPage />
  <BookSwitch />
  <NewBook />
  <LedgerSheet />
  <CatManageSheet />
  <TagManageSheet />
  <TagCatDetail />
  <AssetSheet />
  <AccountDetail />
  <AddAccountSheet />
  <GoalSheet />
  <SchedSheet />
  <SettingSheet />
  <AccountMgr />
  <ThemePage />
  <AboutPage />
  <DocPage />
  <DeleteData />
  <IoSheet />

  <transition name="fade">
    <div v-if="state.toast" class="dtp-toast on">
      <span>{{ state.toast }}</span>
      <button v-if="state.toastUndo" @click="runUndo">撤销</button>
    </div>
  </transition>
</template>

<script setup>
import { onBeforeUnmount, onMounted, nextTick, watch, computed, ref } from 'vue'
import TopBar from './components/TopBar.vue'
import BudgetCard from './components/BudgetCard.vue'
import RecordList from './components/RecordList.vue'
import TabBar from './components/TabBar.vue'
import ComposeBar from './components/ComposeBar.vue'
import ComposeSheet from './components/ComposeSheet.vue'
import AiSheet from './components/AiSheet.vue'
import SideDrawer from './components/SideDrawer.vue'
import BillDetailSheet from './components/BillDetailSheet.vue'
import PickSheet from './components/PickSheet.vue'
import DatePicker from './components/DatePicker.vue'
import StatPage from './components/StatPage.vue'
import BudgetPage from './components/BudgetPage.vue'
import BudgetCalendar from './components/BudgetCalendar.vue'
import DtPage from './components/DtPage.vue'
import BookSwitch from './components/BookSwitch.vue'
import NewBook from './components/NewBook.vue'
import LedgerSheet from './components/LedgerSheet.vue'
import CatManageSheet from './components/CatManageSheet.vue'
import TagManageSheet from './components/TagManageSheet.vue'
import TagCatDetail from './components/TagCatDetail.vue'
import AssetSheet from './components/AssetSheet.vue'
import AccountDetail from './components/AccountDetail.vue'
import AddAccountSheet from './components/AddAccountSheet.vue'
import GoalSheet from './components/GoalSheet.vue'
import SchedSheet from './components/SchedSheet.vue'
import SettingSheet from './components/SettingSheet.vue'
import AccountMgr from './components/AccountMgr.vue'
import ThemePage from './components/ThemePage.vue'
import AboutPage from './components/AboutPage.vue'
import DocPage from './components/DocPage.vue'
import DeleteData from './components/DeleteData.vue'
import IoSheet from './components/IoSheet.vue'
import ChatPage from './components/ChatPage.vue'
import MePage from './components/MePage.vue'
import ProfilePage from './components/ProfilePage.vue'
import { state, bootstrap, initRoute, setTab } from './store/ledger'
import { aiOff } from './store/auth'

/* 演示账号与主动关闭 AI 的用户，助手页不渲染 */
const aiOn = computed(() => !aiOff())

/** 撤销条上的「撤销」：跑一次回调再收条 */
function runUndo() {
  const fn = state.toastUndo
  state.toast = ''
  state.toastUndo = null
  if (fn) fn()
}

/** 首屏骨架只等接口返回，不再人为拖时间 */
const booting = ref(true)

onMounted(async () => {
  await bootstrap()
  booting.value = false
  /* 深链（/budget、/categories/detail…）在数据到位后再落进 store，页面自己的 watch 才会去拉数据 */
  initRoute()
  if (state.tab === 'chat' && aiOff()) setTab('record')
  nextTick(syncTopH)
  /* 骨架屏撤掉后标题行才真正存在，再过几帧补一次，避免日期条按默认 154px 吸顶 */
  requestAnimationFrame(syncTopH)
  setTimeout(syncTopH, 80)
  window.addEventListener('resize', syncTopH)
  window.addEventListener('keydown', onTrapKeydown, true)
  watchHead()

  /* 页面级确认弹层（改名/删除/退出确认）不走 modalOpen，统一用 DOM 观察器接管初始焦点 */
  const dlgObs = new MutationObserver((muts) => {
    const added = muts.some((m) => [...m.addedNodes].some((n) => n.nodeType === 1 && (n.matches?.('.acd-tr, .ac-dialog') || n.querySelector?.('.acd-tr, .ac-dialog'))))
    if (!added) return
    nextTick(() => {
      const root = activeModal()
      if (!root || root.contains(document.activeElement)) return
      const list = focusables(root)
      const first = list.find((el) => /^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName)) || list[0]
      if (first) first.focus({ preventScroll: true })
    })
  })
  dlgObs.observe(document.body, { childList: true, subtree: true })
  window.addEventListener('beforeunload', () => dlgObs.disconnect())
})

/* ===== 弹窗焦点锁定：打开时聚焦第一个可操作元素，Tab 在弹窗内循环，关闭后归还焦点 ===== */
const modalOpen = computed(() =>
  Boolean(
    state.composeOpen ||
      state.aiOpen ||
      state.detail ||
      state.pick ||
      state.dtq ||
      state.calOpen ||
      state.newBook ||
      state.bookSwitch ||
      state.drawerOpen
  )
)
let lastFocused = null
const MODAL_SEL = '.cpanel.on, .bdp.on, .bdp-pick.on, .dtq.on, .bcal.on, .nb.on, .bs-wrap, .drawer-stage .drawer.on, .ac-dialog, .acd-dlg, .acd-tr'

function activeModal() {
  const nodes = document.querySelectorAll(MODAL_SEL)
  for (let i = nodes.length - 1; i >= 0; i--) {
    const el = nodes[i]
    const cs = getComputedStyle(el)
    if (cs.display !== 'none' && cs.visibility !== 'hidden' && el.getClientRects().length) return el
  }
  return null
}

function focusables(root) {
  if (!root) return []
  return Array.from(
    root.querySelectorAll(
      'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'
    )
  ).filter((el) => el.getClientRects().length && getComputedStyle(el).visibility !== 'hidden')
}

watch(modalOpen, async (open) => {
  if (open) {
    if (!lastFocused) lastFocused = document.activeElement
    await nextTick()
    const root = activeModal()
    /* 记账面板不自动聚焦备注框：打开后直接敲键盘就能输入金额 */
    if (root && root.classList.contains('cpanel')) {
      if (document.activeElement && root.contains(document.activeElement)) document.activeElement.blur()
      root.setAttribute('tabindex', '-1')
      root.focus({ preventScroll: true })
      return
    }
    const list = focusables(root)
    /* 其余弹窗优先聚焦表单控件，避免一打开就落在关闭按钮上 */
    const first = list.find((el) => /^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName)) || list[0]
    if (first && root && !root.contains(document.activeElement)) first.focus({ preventScroll: true })
  } else {
    const el = lastFocused
    lastFocused = null
    if (el && document.contains(el)) {
      try {
        el.focus({ preventScroll: true })
      } catch (e) {}
    }
  }
})

function onTrapKeydown(e) {
  if (e.key !== 'Tab') return
  const root = activeModal()
  if (!root) return
  const list = focusables(root)
  if (!list.length) {
    e.preventDefault()
    return
  }
  const first = list[0]
  const last = list[list.length - 1]
  const active = document.activeElement
  if (!root.contains(active)) {
    e.preventDefault()
    first.focus()
    return
  }
  if (e.shiftKey && active === first) {
    e.preventDefault()
    last.focus()
  } else if (!e.shiftKey && active === last) {
    e.preventDefault()
    first.focus()
  }
}

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncTopH)
  window.removeEventListener('keydown', onTrapKeydown, true)
  if (headRO) headRO.disconnect()
  if (headMO) headMO.disconnect()
})

/* 顶栏 / 区块标题的高度会随字体、切月、切 tab 变，用 ResizeObserver 跟着改 */
let headRO = null
let headMO = null
function watchHead() {
  const tb = document.querySelector('.topbar')
  const bh = document.querySelector('.block-head')
  if (window.ResizeObserver) {
    headRO = new ResizeObserver(() => syncTopH())
    if (tb) headRO.observe(tb)
    if (bh) headRO.observe(bh)
  }
  /* 标题行是骨架屏之后才挂上来的，等它出现再观察一次 */
  if (bh) return
  if (!window.MutationObserver) return
  headMO = new MutationObserver(() => {
    const el = document.querySelector('.block-head')
    if (el) {
      syncTopH()
      if (headRO) headRO.observe(el)
      headMO.disconnect()
      headMO = null
    }
  })
  headMO.observe(document.body, { childList: true, subtree: true })
}

watch(
  () => state.tab,
  () => nextTick(syncTopH)
)

/* 整页开合后标题行高度可能变了，回来量一次，日期条才不会错位 */
watch(
  () => state.page,
  () => nextTick(syncTopH)
)

/**
 * 只要有弹层（面板 / 选择器 / 抽屉 / 详情）打开，
 * 就给 body 挂 modal-open，锁住底层页面的滚动。
 */
/**
 * 只有真正的浮层才锁底层滚动；整页（资产/统计/分类…）自己就是 fixed 全屏，
 * 再锁 body 会出现返回后整页偏上、看起来一片空白的问题。
 *
 * 抽屉和明细页（搜索也从它进）也不进这张表：它们本身就是铺满屏幕的一层，
 * 锁 body 只会把下面那页的顶栏顶出屏幕，背景先塌一下、浮层再滑进来。
 */
const sheetOpen = computed(() =>
  !!(state.composeOpen || state.aiOpen ||
     state.dtq || state.pick || state.detail || state.calOpen ||
     state.newBook || state.bookSwitch)
)

/**
 * 弹层打开期间锁住整页滚动：
 * 光给 body 加 overflow:hidden 挡不住根滚动，所以把 body 钉成 fixed 并记住原位置，
 * 关闭时原样还原，滚到哪儿还是哪儿。
 */
let lockY = 0
watch(
  sheetOpen,
  (v) => {
    const html = document.documentElement
    const body = document.body
    if (v) {
      lockY = window.scrollY || html.scrollTop || 0
      /* 记下「记录明细」当前在视口里的位置：已吸顶就保持吸顶高度，没吸顶就留在原位 */
      const bh = document.querySelector('.block-head')
      if (bh) {
        const r = bh.getBoundingClientRect()
        html.style.setProperty('--head-lock-top', Math.max(0, r.top) + 'px')
      } else {
        html.style.removeProperty('--head-lock-top')
      }
      body.style.position = 'fixed'
      body.style.top = `-${lockY}px`
      body.style.left = '0'
      body.style.right = '0'
      body.style.width = '100%'
    } else {
      body.style.position = ''
      body.style.top = ''
      body.style.left = ''
      body.style.right = ''
      body.style.width = ''
      /* 内容可能在这期间变短了，回滚位置要夹在可滚动范围内，不然会停在一片空白上 */
      const max = Math.max(0, document.documentElement.scrollHeight - window.innerHeight)
      window.scrollTo(0, Math.min(lockY, max))
      nextTick(syncTopH)
    }
    body.classList.toggle('modal-open', v)
    html.classList.toggle('modal-open', v)
  },
  { immediate: true }
)

/* 抽屉、整页、浮层打开时锁住根页面滚动，避免弹层滚到底后带着底部页面一起动 */
const docLock = computed(() =>
  !!(state.drawerOpen || state.page || state.composeOpen || state.aiOpen ||
     state.dtq || state.pick || state.detail || state.calOpen || state.newBook || state.bookSwitch)
)
watch(
  docLock,
  (v) => document.documentElement.classList.toggle('doc-lock', v),
  { immediate: true }
)

/* 抽屉打开时把顶栏那颗汉堡淡出，位置交给抽屉左上角的 ×，避免两颗按钮叠在一起 */
watch(
  () => state.drawerOpen,
  (v) => document.body.classList.toggle('drawer-open', v),
  { immediate: true }
)

/**
 * 顶栏高度写进 --top-h，「记录明细」标题与日期条各吸在上面一层的下面。
 * 原型：--top-h = topbar 高度，--head-top = topbar - 1 + 区块标题高度。
 */
function syncTopH() {
  const tb = document.querySelector('.topbar')
  const bh = document.querySelector('.block-head')
  if (!tb) return
  const root = document.documentElement.style
  /* 宽屏顶栏下面还压着一条固定灰带（--page-top），日期行要接在这条线下面才不会被切 */
  const pt = parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--page-top')) || 0
  root.setProperty('--top-h', tb.offsetHeight + 'px')
  if (bh && bh.offsetHeight) {
    root.setProperty('--head-top', pt + tb.offsetHeight - 1 + bh.offsetHeight + 'px')
    /* 浮层打开时标题改 fixed，这个值用来补回它原来在流里占的高度 */
    root.setProperty('--head-h', bh.offsetHeight + 'px')
  }
}
</script>

<style>
/* 顶部加载进度条：切月份、重新拉数据时一直有可见反馈 */
.loadbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  z-index: 300;
  overflow: hidden;
  opacity: 0;
  transition: opacity 0.18s ease;
  pointer-events: none;
}
.loadbar.on {
  opacity: 1;
}
.loadbar i {
  display: block;
  height: 100%;
  width: 40%;
  border-radius: 2px;
  background: linear-gradient(90deg, rgba(59, 110, 245, 0) 0%, var(--blue) 40%, var(--blue) 60%, rgba(59, 110, 245, 0) 100%);
  animation: barSlide 1.05s cubic-bezier(.45, .05, .55, .95) infinite;
}
@keyframes barSlide {
  from { transform: translateX(-100%); }
  to { transform: translateX(350%); }
}

/* 首屏骨架：只在一条记录都还没有的时候出现，避免闪 */
.sk {
  padding-top: 4px;
}
.sk-card {
  background: var(--card);
  border-radius: 20px;
  padding: 16px;
  margin-bottom: 12px;
  min-height: 132px;
  box-shadow: 0 1px 3px rgba(12, 16, 28, .05);
}
.sk-card.sk-tall {
  min-height: 196px;
}
.sk-line {
  display: block;
  height: 13px;
  border-radius: 7px;
  margin-bottom: 12px;
  background: linear-gradient(90deg, var(--grid) 25%, var(--grid-fill) 37%, var(--grid) 63%);
  background-size: 400% 100%;
  animation: skShine 1.4s ease-in-out infinite;
}
.sk-line.big {
  height: 26px;
  border-radius: 9px;
  margin: 16px 0;
}
.sk-line.w30 { width: 30%; }
.sk-line.w40 { width: 40%; }
.sk-line.w55 { width: 55%; }
.sk-line.w60 { width: 60%; }
.sk-line.w70 { width: 70%; }
.sk-line.w75 { width: 75%; }
.sk-line.w80 { width: 80%; }
@keyframes skShine {
  from { background-position: 100% 0; }
  to { background-position: 0 0; }
}

.offline-tip {
  margin: 10px 2px 2px;
  padding: 10px 14px;
  border-radius: 12px;
  background: var(--soft-warm);
  color: #a05a00;
  font-size: 12.5px;
  line-height: 1.5;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>


