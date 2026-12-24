import { reactive, computed } from 'vue'
import api from '../api'
import { setCats } from '../data/categories'
import { dayOf, weekdayOf, todayStr } from '../utils/format'
import { tagList, joinTags } from '../utils/tags'
import { billFlagPayload } from '../utils/billFlags'
import { parseLocation, pathFromRoute, pushHistory, canGoBackInApp, syncPublicRoute, applyDocumentTitle } from '../router'

const BUDGET = 3000

const AI_MSG_KEY = 'ledger.aiMsgs'
const AI_MSG_MAX = 60

/* 账单本地缓存：在线时以后端数据库为准，同时镜像到 localStorage；断线时用本地缓存兜底 */
const BILLS_KEY_PREFIX = 'ledger.bills.'
const billsCacheKey = (ledgerId, year, month) => `${BILLS_KEY_PREFIX}${ledgerId || 1}.${year}-${String(month).padStart(2, '0')}`

function saveLocalBills(ledgerId, year, month, bills) {
  try {
    localStorage.setItem(billsCacheKey(ledgerId, year, month), JSON.stringify(bills || []))
  } catch (e) {}
}

function readLocalBills(ledgerId, year, month) {
  try {
    const raw = JSON.parse(localStorage.getItem(billsCacheKey(ledgerId, year, month)) || '[]')
    return Array.isArray(raw) ? raw : []
  } catch (e) {
    return []
  }
}

function cacheCurrentBills() {
  saveLocalBills(state.currentLedger, state.year, state.month, state.bills)
}

function readAiMsgs() {
  try {
    const raw = JSON.parse(localStorage.getItem(AI_MSG_KEY) || '[]')
    return Array.isArray(raw) ? raw.slice(-AI_MSG_MAX) : []
  } catch (e) {
    return []
  }
}

/** AI 对话写一条并落盘：下次打开面板还能接着看*/
export function pushAiMsg(msg) {
  state.aiMsgs.push(msg)
  if (state.aiMsgs.length > AI_MSG_MAX) state.aiMsgs.splice(0, state.aiMsgs.length - AI_MSG_MAX)
  saveAiMsgs()
  return state.aiMsgs.length - 1
}

/** 改一条已有对话（比如确认记账后把「要记」改成「记好了」） */
export function updateAiMsg(i, patch) {
  const m = state.aiMsgs[i]
  if (!m) return
  Object.assign(m, patch)
  saveAiMsgs()
}

function saveAiMsgs() {
  try {
    localStorage.setItem(AI_MSG_KEY, JSON.stringify(state.aiMsgs))
  } catch (e) {}
}

/** 清空 AI 对话：返回旧记录，供撤销条还原 */
export function clearAiMsgs() {
  const old = state.aiMsgs.slice()
  state.aiMsgs.splice(0)
  try {
    localStorage.removeItem(AI_MSG_KEY)
  } catch (e) {}
  return old
}

export function restoreAiMsgs(list) {
  state.aiMsgs.splice(0, state.aiMsgs.length, ...(list || []))
  try {
    localStorage.setItem(AI_MSG_KEY, JSON.stringify(state.aiMsgs))
  } catch (e) {}
}

/* 刷新后还停在原地：当前 tab 和整页 key 记进 localStorage，回来再照原样摆 */
const ROUTE_KEY = 'ledger.route'
const TABS = ['record', 'chat', 'me', 'profile']
const PAGES = [
  'stat', 'ledger', 'bud', 'cat', 'tag', 'asset', 'acct', 'addacct',
  'goal', 'sched', 'set', 'io',
  /* 设置里的四个二级页，以及它们共用的文档页 */
  'acctmgr', 'theme', 'about', 'doc', 'deldata',
  /* 标签 / 分类的详情页 */
  'tagd', 'catd'
]

function readRoute() {
  try {
    return JSON.parse(localStorage.getItem(ROUTE_KEY) || '{}') || {}
  } catch (e) {
    return {}
  }
}

const initialParsed = typeof location !== 'undefined' ? parseLocation(location.pathname, location.search) : null
const pendingRoute = initialParsed && initialParsed.route ? initialParsed.route : null
const route = readRoute()

/*
 * 整页是叠起来的：设置 → 深色模式，返回要退回设置而不是一路弹回首页。
 * 栈不进 reactive，界面只读 state.page，栈本身只给这几个函数用。
 */
let pageStack = []

/* 从抽屉点进二级页后，10 秒内退回主页面时把抽屉原样恢复 */
let drawerReturnUntil = 0
let drawerReturnTab = ''

function armDrawerReturn() {
  if (state.drawerOpen) {
    drawerReturnUntil = Date.now() + 10000
    drawerReturnTab = state.tab
  }
}

function maybeRestoreDrawer() {
  if (state.page) return
  const ok = drawerReturnUntil && Date.now() <= drawerReturnUntil && state.tab === drawerReturnTab
  drawerReturnUntil = 0
  drawerReturnTab = ''
  if (ok) state.drawerOpen = true
}

function saveRoute() {
  localStorage.setItem(
    ROUTE_KEY,
    JSON.stringify({ tab: state.tab, page: state.page, stack: pageStack, doc: state.docKey })
  )
}

/** 刷新后该恢复哪个整页；没存过或存的不是合法 key 就返回空串 */
export function savedPage() {
  const r = readRoute()
  const list = Array.isArray(r.stack) ? r.stack : r.page ? [r.page] : []
  const clean = list.filter((p) => PAGES.includes(p))
  if (!clean.length) return ''
  /* 文档页刷新回来还要知道看的是哪一篇 */
  state.docKey = r.doc || ''
  /* 记下整条路径，下一步 openPage 会连栈一起还原 */
  pageStack = clean.slice()
  return clean[clean.length - 1]
}

export const state = reactive({
  year: 2026,
  month: 12,
  bills: [],
  /*
   * 首页记录只先给当前月。用户往下滑到底，才按月份补上一个月的账单，
   * 滑到哪补哪；months 是「当前月之前还有哪些月份」，只存 key，不拉数据。
   */
  older: { bills: [], months: [], cursor: 0, loading: false, done: false, token: 0 },
  summary: null,
  /* 当前账本的预算明细（月预算 / 分类预算 / 各分类已用），首页与预算页共用一份 */
  budgetInfo: emptyBudget(),
  loading: false,
  offline: false,
  error: '',
  // 页面：record 记账 / chat 助手 / me 我的 / profile 用户信息
  tab: pendingRoute ? pendingRoute.tab : TABS.includes(route.tab) ? route.tab : 'record',
  // 助手页的消息流放 store，顶栏「新对话」要能清空它
  chatMsgs: [{ role: 'bot', text: '下午好，今天想记点什么？直接说就行，比如「午饭 25 微信」。' }],
  // 记账面板
  composeOpen: false,
  composeType: 'pay',
  /* 快捷分类 chip：打开面板时预置分类，用一次就清掉 */
  composePreset: null,
  editing: null,
  // 账单详情（bdp）
  detail: null,
  // 统计页（stp）/ 预算日历 / 日期时间（dtq）/ 明细页（dtp）
  statOpen: false,
  calOpen: false,
  calFlow: false,
  dtOpen: false,
  dtSearch: false,
  searchText: '',
  dtq: null,
  pick: null,
  // 底部 AI 记账面板
  aiOpen: false,
  // AI 面板的壳子：'float' 从首页记账条长出来的浮起卡片，'sheet' 从记账面板进来的底部弹层
  aiStyle: 'sheet',
  // AI 对话记录：{ role: 'me' | 'ai', text, bill? }，落 localStorage，重开还在
  aiMsgs: readAiMsgs(),
  // 首页记账条交给聊天框待处理的一句（发完即清空）
  aiPending: null,
  // 抽屉
  drawerOpen: false,
  // 账本：列表 + 当前
  ledgers: [],
  currentLedger: Number(localStorage.getItem('ledger.current') || 1),
  /* 首页右上角「总账本 ▾」的下拉：切换账本用，不是管理页 */
  bookSwitch: false,
  /* 新建账本的四步引导 */
  newBook: false,
  /*
   * 抽屉里的功能一律走整页，不再弹底部浮层。
   * 取值：'' | ledger 账本 | cal 预算 | cat 分类 | tag 标签 | asset 资产
   *      | addacct 添加账户 | goal 攒钱 | sched 定时记账 | set 设置 | io 导入导出
   */
  page: '',
  /* 文档页在看哪一篇：agree / privacy / privacyBrief / aiNotice / infoList / help */
  docKey: '',
  /* 添加账户页带过来的编辑对象：null = 新建 */
  acctEdit: null,
  acctAddOpen: false,
  /* 账户详情页看的是哪个账户 */
  acctId: null,
  /* 标签详情页看的是哪个标签 */
  tagName: '',
  /* 分类详情页看的是哪个分类：{ kind, catKey, catName, subKey, subName } */
  catDetail: null,
  // 管理数据：分类树走 CATS（见 data/categories.js），其余落在这
  cats: { pay: [], inc: [] },
  tags: [],
  tagsLoaded: false,
  accounts: [],
  accountsLoaded: false,
  assetTotal: 0,
  /* 资产页：资产合计 / 负债合计 / 净资产 */
  assets: 0,
  liabilities: 0,
  netAssets: 0,
  goals: [],
  scheds: [],
  settings: { budget: 3000, dynDaily: true },
  toast: '',
  toastUndo: null
})

/** 整页之间切换时，把浮层全收掉，免得返回后还压着一层 */
function closeOverlays() {
  state.drawerOpen = false
  state.composeOpen = false
  state.aiOpen = false
  state.statOpen = false
  state.calOpen = false
  state.detail = null
  state.pick = null
  state.dtq = null
  state.bookSwitch = false
  state.newBook = false
}

/** 首页右上角的账本下拉：这里只管切换，管理去抽屉里的「账本管理」 */
export function openBookSwitch() {
  state.bookSwitch = true
}

export function closeBookSwitch() {
  state.bookSwitch = false
}

/** 新建账本：四步引导，从账本管理页或抽屉进都走它 */
export function openNewBook() {
  state.bookSwitch = false
  state.newBook = true
}

export function closeNewBook() {
  state.newBook = false
}

/** 预算日历是浮层：首页预算卡点月份开它 */
export function openCal(flow) {
  state.calFlow = !!flow
  state.calOpen = true
}

export function closeCal() {
  state.calOpen = false
}

/** 当前路由快照：写进 history.state，浏览器后退时原样还原页面栈 */
function routeSnapshot() {
  return {
    tab: state.tab,
    page: state.page,
    stack: pageStack.slice(),
    docKey: state.docKey,
    acctId: state.acctId,
    tagName: state.tagName,
    catDetail: state.catDetail ? { ...state.catDetail } : null
  }
}

function syncUrl(replace = false) {
  const r = routeSnapshot()
  saveRoute()
  pushHistory(pathFromRoute(r), r, replace)
}

function applySnapshot(r) {
  if (!r) return
  state.tab = TABS.includes(r.tab) ? r.tab : 'record'
  state.page = PAGES.includes(r.page) ? r.page : ''
  pageStack = Array.isArray(r.stack) ? r.stack.filter((k) => PAGES.includes(k)) : state.page ? [state.page] : []
  state.docKey = r.docKey || ''
  state.acctId = r.acctId ?? null
  state.tagName = r.tagName || ''
  state.catDetail = r.catDetail ? { ...r.catDetail } : null
}

/** 启动时把地址栏里的深链应用到 store（由 App 在数据加载完成后调用） */
export function initRoute() {
  if (!pendingRoute) {
    if (initialParsed) {
      syncPublicRoute()
    }
    return
  }
  applySnapshot(pendingRoute)
  saveRoute()
  /* 地址栏保留原 URL，只补一份 history state，不再新增历史记录 */
  pushHistory(location.pathname + location.search, routeSnapshot(), true)
  routeStateSync()
}

function routeStateSync() {
  if (typeof location === 'undefined') return
  /* 通知 router 清掉 404/协议页标记，并同步标题 */
  const parsed = parseLocation(location.pathname, location.search)
  import('../router').then((m) => {
    m.routeState.notFound = parsed.notFound
    m.routeState.legal = parsed.legal
    applyDocumentTitle(parsed.title)
  })
}

/** 切页：顺手收起所有浮层，回到顶部 */
export function setTab(name) {
  const same = state.tab === name && !state.page
  drawerReturnUntil = 0
  drawerReturnTab = ''
  state.tab = name
  closeOverlays()
  state.page = ''
  pageStack = []
  if (!same) syncUrl(false)
  else saveRoute()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

/** 打开整页（抽屉里的每个功能都是独立页面，只有同时存在一个） */
export function openPage(key) {
  armDrawerReturn()
  closeOverlays()
  /* 刷新还原时整条路径已经放进栈里，末位对得上就整条保留 */
  if (!pageStack.length || pageStack[pageStack.length - 1] !== key) pageStack = [key]
  state.page = key
  syncUrl(false)
}

/** 从整页里再往下钻一层（设置 → 深色模式），返回时逐层退回 */
export function openSubPage(key) {
  closeOverlays()
  if (!pageStack.length) pageStack = state.page ? [state.page] : []
  pageStack.push(key)
  state.page = key
  syncUrl(false)
}

/** 打开一篇文档（用户协议 / 隐私政策 / 公告…），返回上一层而不是首页 */
export function openDoc(key) {
  state.docKey = key
  openSubPage('doc')
}

/** 从资产页点进某个账户的详情 */
export function openAccount(id) {
  state.acctId = id
  if (!pageStack.length || pageStack[pageStack.length - 1] !== 'asset') pageStack = ['asset']
  openSubPage('acct')
}

/** 从标签管理页点进某个标签的详情，返回时退回标签管理 */
export function openTagDetail(name) {
  state.tagName = name
  if (!pageStack.length || pageStack[pageStack.length - 1] !== 'tag') pageStack = ['tag']
  openSubPage('tagd')
}

/** 从分类管理页点进某个分类的详情，返回时退回分类管理 */
export function openCatDetail(detail) {
  state.catDetail = detail
  if (!pageStack.length || pageStack[pageStack.length - 1] !== 'cat') pageStack = ['cat']
  openSubPage('catd')
}

/** 按页面栈直接退回上一层，不依赖浏览器历史，避免返回落到别的 tab */
export function closePageDirect() {
  pageStack.pop()
  state.page = pageStack.length ? pageStack[pageStack.length - 1] : ''
  syncUrl(true)
  document.body.style.overflow = ''
  document.documentElement.style.overflow = ''
  maybeRestoreDrawer()
}

export function closePage() {
  /* 页内导航产生过历史，优先走浏览器后退，后退键与页内返回行为一致 */
  if (canGoBackInApp()) {
    history.back()
    return
  }
  pageStack.pop()
  state.page = pageStack.length ? pageStack[pageStack.length - 1] : ''
  syncUrl(true)
  /* 浮层/整页来回切时 body 的滚动锁可能残留，回到首页一律解开 */
  document.body.style.overflow = ''
  document.documentElement.style.overflow = ''
  maybeRestoreDrawer()
}

/** 浏览器前进/后退：按 history.state 与地址栏还原整页，而不是退出网站 */
export function handlePopState(ev) {
  const parsed = syncPublicRoute()
  if (parsed.notFound || parsed.legal) return
  closeOverlays()
  if (ev && ev.state && ev.state.tallyRoute) applySnapshot(ev.state.tallyRoute)
  else if (parsed.route) applySnapshot(parsed.route)
  maybeRestoreDrawer()
  saveRoute()
  applyDocumentTitle(parsed.title)
}

if (typeof window !== 'undefined') {
  window.addEventListener('popstate', handlePopState)
}

export const monthText = computed(() => `${state.year}年${state.month}月`)

/** 按日分组，日内按时间倒序 */
function groupByDay(list) {
  const map = new Map()
  list.forEach((b) => {
    const key = b.billDate
    if (!map.has(key)) map.set(key, [])
    map.get(key).push(b)
  })
  return [...map.entries()]
    .sort((a, b) => (a[0] < b[0] ? 1 : -1))
    .map(([key, items]) => {
      const rows = items.slice().sort((a, b) => (a.billTime < b.billTime ? 1 : -1))
      const pay = rows.reduce((s, b) => (b.amount < 0 ? s - b.amount : s), 0)
      const inc = rows.reduce((s, b) => (b.amount > 0 ? s + b.amount : s), 0)
      const isToday = key === todayStr()
      /* 往下滑能看到去年，年份不能省，不然「7月8日」分不清是哪一年 */
      const yy = Number(key.slice(0, 4)) === state.year ? '' : `${key.slice(0, 4)}年`
      return {
        key,
        list: rows,
        pay,
        inc,
        title: (isToday ? '今天 ' : '') + `${yy}${Number(key.slice(5, 7))}月${dayOf(key)}日`,
        weekday: weekdayOf(key)
      }
    })
}

/** 当前月的日分组：预算、分类统计这些「本月口径」的东西只看它 */
export const groups = computed(() => groupByDay(state.bills))

/** 首页流水：当前月 + 已经滑到的更早月份，滚动加载只往这里追加 */
export const homeGroups = computed(() => groupByDay(state.bills.concat(state.older.bills)))

/** 预算页的初始形状：接口还没回来时先摆个空的，模板不至于报错 */
export function emptyBudget() {
  return {
    ledgerId: null,
    year: 0,
    month: 0,
    budget: 0,
    spent: 0,
    left: 0,
    pct: 0,
    classified: 0,
    cats: [],
    unclassifiedBudget: 0,
    unclassifiedUsed: 0
  }
}

export const budget = computed(() => {
  const s = state.summary || {}
  const expense = Number(s.expense || 0)
  const income = Number(s.income || 0)
  const info = state.budgetInfo || {}
  /* 首页预算卡与预算页、预算日历统一读 /budgets 的同一份数据（计入预算的口径） */
  const same = info.ledgerId === state.currentLedger && Number(info.year) === Number(state.year) && Number(info.month) === Number(state.month)
  const total = Number((same ? info.budget : s.budget) ?? BUDGET)
  const left = same && info.left != null ? Number(info.left) : s.budgetLeft != null ? Number(s.budgetLeft) : total - expense
  const used = same && info.spent != null ? Number(info.spent) : Math.max(0, total - left)
  return {
    budget: total,
    expense: used,
    income,
    net: income - expense,
    left,
    over: left < 0,
    pct: total > 0 ? Math.min(1, Math.max(0, used / total)) : 0,
    count: s.count || 0
  }
})

/** 本月各一级分类的支出，从高到低 */
export const catStat = computed(() => {
  const map = new Map()
  state.bills
    .filter((b) => Number(b.amount) < 0)
    .forEach((b) => {
      const key = b.catName || '其他'
      map.set(key, (map.get(key) || 0) + Math.abs(Number(b.amount)))
    })
  return [...map.entries()]
    .sort((a, b) => b[1] - a[1])
    .map(([name, value]) => ({ name, value: +value.toFixed(2) }))
})

let toastTimer = 0
/** 带 undo 时是撤销条：停 4.2 秒，普通提示 1.8 秒 */
export function toast(msg, undo) {
  state.toast = msg
  state.toastUndo = undo || null
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    state.toast = ''
    state.toastUndo = null
  }, undo ? 4200 : 1800)
}

/** 首屏聚合加载：一次请求拿到首页需要的全部数据，避免多层串行请求 */
export async function bootstrap() {
  state.loading = true
  state.error = ''
  try {
    const res = await api.bootstrap(state.year, state.month, state.currentLedger)
    state.ledgers = res.ledgers || []
    const lid = Number(res.ledgerId || 0)
    if (lid && lid !== state.currentLedger) {
      state.currentLedger = lid
      localStorage.setItem('ledger.current', String(lid))
    }
    state.bills = res.bills || []
    state.summary = res.summary || null
    if (res.budgetInfo) state.budgetInfo = res.budgetInfo
    state.offline = false
    saveLocalBills(state.currentLedger, state.year, state.month, state.bills)

    const cur = `${state.year}-${String(state.month).padStart(2, '0')}`
    const months = (res.months || []).filter((k) => k < cur)
    state.older = { bills: [], months, cursor: 0, loading: false, done: !months.length, token: state.older.token + 1 }

    if (res.categories) {
      setCats(res.categories)
      state.cats = res.categories
    }
    const s = res.settings || {}
    state.settings = {
      budget: Number(s.budget || 3000),
      dynDaily: s.dynDaily !== false
    }
    const ac = res.accounts || {}
    state.accounts = ac.accounts || []
    state.assets = Number(ac.assets || 0)
    state.liabilities = Number(ac.liabilities || 0)
    state.netAssets = Number(ac.net || 0)
    state.assetTotal = state.netAssets
    state.accountsLoaded = true
    state.tags = res.tags || []
    state.tagsLoaded = true
  } catch (e) {
    state.offline = true
    state.ledgers = [{ id: 1, name: '总账本' }]
    state.bills = readLocalBills(state.currentLedger, state.year, state.month)
    state.summary = localSummary(state.bills, state.year, state.month)
    state.budgetInfo = emptyBudget()
    state.error = e.message
    state.older = { bills: [], months: [], cursor: 0, loading: false, done: true, token: state.older.token + 1 }
  } finally {
    state.loading = false
  }
}

/** 账本：拉列表、切换、新建、删除 */
export async function loadLedgers() {  try {
    const list = await api.ledgers()
    state.ledgers = list || []
    if (state.ledgers.length && !state.ledgers.some((l) => l.id === state.currentLedger)) {
      state.currentLedger = state.ledgers[0].id
      localStorage.setItem('ledger.current', String(state.currentLedger))
    }
  } catch (e) {
    state.ledgers = [{ id: 1, name: '总账本' }]
  }
}

export const currentLedgerName = computed(() => {
  const one = state.ledgers.find((l) => l.id === state.currentLedger)
  return one ? one.name : '总账本'
})

/** 切账本。keepPage=true 时留在当前页，页面不卸载重建，由页面自己监听 currentLedger 换数据。 */
export async function switchLedger(id, keepPage = false) {
  if (id === state.currentLedger) return
  state.currentLedger = id
  state.accountsLoaded = false
  localStorage.setItem('ledger.current', String(id))
  if (!keepPage) {
    state.page = ''
    saveRoute()
  }
  await load(state.year, state.month)
}

export async function createLedger(form) {
  const one = await api.createLedger(typeof form === 'string' ? { name: form } : form)
  state.ledgers.push(one)
  return one
}

export async function renameLedger(id, patch) {
  const body = typeof patch === 'string' ? { name: patch } : patch
  const one = await api.renameLedger(id, body)
  const i = state.ledgers.findIndex((l) => l.id === id)
  if (i >= 0) state.ledgers[i] = one
  return one
}

export async function removeLedger(id) {
  await api.removeLedger(id)
  state.ledgers = state.ledgers.filter((l) => l.id !== id)
  if (state.currentLedger === id) await switchLedger(state.ledgers[0]?.id || 1)
}

const mm = (n) => String(n).padStart(2, '0')
const monthKey = (y, m) => `${y}-${mm(m)}`

/**
 * 切月／切账本时先清掉已补的旧月份，再问一次「之前还有哪些月份有账单」。
 * 只拿月份 key，账单一笔都不拉——滑到哪才拉哪。
 */
export function resetOlder() {
  const o = state.older
  o.token++
  const my = o.token
  o.bills = []
  o.months = []
  o.cursor = 0
  o.loading = false
  o.done = false
  const cur = monthKey(state.year, state.month)
  api
    .months()
    .then((list) => {
      if (o.token !== my) return
      o.months = (list || []).filter((k) => k < cur)
      o.done = !o.months.length
    })
    .catch(() => {
      if (o.token === my) o.done = true
    })
}

/** 补一个月，滑到底调一次；并发、切月、切账本都在这里挡掉 */
export async function loadOlder() {
  const o = state.older
  if (o.loading || o.done) return
  const key = o.months[o.cursor]
  if (!key) {
    o.done = true
    return
  }
  const my = o.token
  o.loading = true
  const [y, m] = key.split('-').map(Number)
  try {
    const list = await api.bills(y, m)
    if (o.token !== my) return
    o.bills.push(...(list || []))
    saveLocalBills(state.currentLedger, y, m, list || [])
    o.cursor++
    if (o.cursor >= o.months.length) o.done = true
  } catch (e) {
    if (o.token === my) o.done = true
  } finally {
    if (o.token === my) o.loading = false
  }
}

/** 拉取某个月的账单与汇总；接口不可用时只保留空列表，界面上给一条断线提示 */
export async function load(year = state.year, month = state.month) {
  state.loading = true
  state.error = ''
  try {
    const [bills, summary, info] = await Promise.all([
      api.bills(year, month),
      api.summary(year, month),
      api.budgets(year, month).catch(() => null)
    ])
    state.bills = bills || []
    state.summary = summary
    if (info) state.budgetInfo = info
    state.offline = false
    saveLocalBills(state.currentLedger, year, month, state.bills)
    resetOlder()
    // 分类改成 DB 驱动：拉到就覆盖 CATS，各选择层自动跟着变
    loadCats()
  } catch (e) {
    state.offline = true
    /* 断线时从 localStorage 恢复该账本本月账单，新增/删除也继续落到本地缓存 */
    state.bills = readLocalBills(state.currentLedger, year, month)
    state.summary = localSummary(state.bills, year, month)
    state.budgetInfo = emptyBudget()
    state.error = e.message
    resetOlder()
  } finally {
    state.loading = false
  }
}

/** 近 24 小时里翻一遍，看有没有同分类、同金额、同收支方向的一笔 */
export async function findRecentDuplicate(form) {
  const now = new Date()
  const back = new Date(now)
  back.setDate(back.getDate() - 1)
  const dstr = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  let rows = []
  try {
    rows = await api.rangeOf(form.ledgerId ?? state.currentLedger, dstr(back), dstr(now))
  } catch (e) {
    return null
  }
  const amt = Math.abs(Number(form.amount) || 0)
  const isPay = form.expense !== false
  for (const r of rows || []) {
    if (Math.abs(Math.abs(Number(r.amount)) - amt) > 0.005) continue
    if ((Number(r.amount) < 0) !== isPay) continue
    if ((r.catKey || '') !== (form.catKey || '')) continue
    const t = new Date(`${r.billDate} ${r.billTime || '00:00'}`.replace(/-/g, '/'))
    if (!(t instanceof Date) || isNaN(t)) continue
    if (now - t <= 24 * 3600 * 1000 && now >= t) return r
  }
  return null
}

export async function createBill(form) {
  try {
    const bill = await api.createBill(form)
    const target = Number(bill.ledgerId || form.ledgerId || state.currentLedger)
    /* 记到别的账本时不混进当前账本列表和汇总 */
    if (target === state.currentLedger) {
      /* 补记到更早月份的那笔不该混进本月列表，放已加载的更早月份里 */
      if ((bill.billDate || '').slice(0, 7) === monthKey(state.year, state.month) || !bill.billDate) {
        state.bills.unshift(bill)
        cacheCurrentBills()
      } else {
        state.older.bills.push(bill)
      }
      await refreshSummary()
    }
    return bill
  } catch (e) {
    // 离线时本地插入一条，保证交互闭环
    if (!state.offline) throw e
    const local = { ...form, id: Date.now(), amount: form.expense ? -Math.abs(form.amount) : Math.abs(form.amount) }
    state.bills.unshift(local)
    cacheCurrentBills()
    state.summary = localSummary(state.bills, state.year, state.month)
    return local
  }
}

export async function removeBill(id) {
  try {
    await api.removeBill(id)
  } catch (e) {
    if (!state.offline) throw e
  }
  state.bills = state.bills.filter((b) => b.id !== id)
  /* 滑出来的更早月份也删掉，不然首页还挂着这一条 */
  state.older.bills = state.older.bills.filter((b) => b.id !== id)
  cacheCurrentBills()
  state.summary = localSummary(state.bills, state.year, state.month)
}

/** 删一笔并挂 4.2 秒撤销：首页流水和明细页共用这一条 */
export async function removeBillWithUndo(bill) {
  const back = {
    billDate: bill.billDate,
    billTime: bill.billTime,
    catKey: bill.catKey,
    catName: bill.catName,
    subKey: bill.subKey || bill.catKey,
    subName: bill.subName || bill.catName,
    note: bill.note || '',
    amount: Math.abs(Number(bill.amount)),
    expense: Number(bill.amount) < 0,
    account: bill.account,
    inBudget: bill.inBudget !== 0 && bill.inBudget !== false,
    countFlow: bill.countFlow !== 0 && bill.countFlow !== false,
    tag: bill.tag || '',
    ledgerId: bill.ledgerId || state.currentLedger
  }
  await removeBill(bill.id)
  toast(`已删除「${bill.note || bill.subName}」`, async () => {
    try {
      await createBill(back)
      toast('已恢复这笔记录')
    } catch (e) {
      toast(e.message || '恢复失败')
    }
  })
}

/** 详情弹层保存：改完立刻回写列表并重算汇总 */
export async function saveBill(form) {
  const id = form.id
  const payload = {
    billDate: form.billDate,
    billTime: form.billTime,
    catKey: form.catKey,
    catName: form.catName,
    subKey: form.subKey,
    subName: form.subName,
    note: form.note,
    amount: Math.abs(Number(form.amount) || 0),
    expense: Number(form.expenseSigned) < 0,
    account: form.account,
    ...billFlagPayload(form),
    picture: form.picture || '',
    tag: form.tag || '',
    ledgerId: form.ledgerId || state.currentLedger
  }
  let saved = null
  try {
    saved = await api.updateBill(id, payload)
  } catch (e) {
    if (!state.offline) throw e
    saved = {
      ...form,
      amount: payload.expense ? -Math.abs(payload.amount) : Math.abs(payload.amount),
      inBudget: payload.inBudget ? 1 : 0
    }
  }
  const i = state.bills.findIndex((b) => b.id === id)
  /* 改成挂在别的账本上，就从当前列表里拿掉，免得两边都看见这笔 */
  const moved = Number(saved.ledgerId || state.currentLedger) !== state.currentLedger
  if (i >= 0 && moved) {
    state.bills.splice(i, 1)
  } else if (i >= 0) {
    state.bills[i] = saved
  } else {
    /* 改的是滑出来的更早月份那笔 */
    const oi = state.older.bills.findIndex((b) => b.id === id)
    if (oi >= 0 && moved) state.older.bills.splice(oi, 1)
    else if (oi >= 0) state.older.bills[oi] = saved
  }
  cacheCurrentBills()
  await refreshSummary()
  return saved
}

/** 打开明细全屏页（dtp） */
export function openDt() {
  state.searchText = ''
  state.dtSearch = false
  state.dtOpen = true
  document.body.classList.add('dt-open')
}

/** 从顶栏搜索进明细页，直接给个输入框 */
export function openSearch() {
  state.searchText = ''
  state.dtSearch = true
  state.dtOpen = true
  document.body.classList.add('dt-open')
}

export function closeDt() {
  state.dtOpen = false
  document.body.classList.remove('dt-open')
}

/** 打开某笔账单的详情 */
export function openDetail(bill) {
  state.detail = { ...bill }
}

export function closeDetail() {
  state.detail = null
}

/** 分类选择层：先进一级，当前分类高亮，点进去看二级 */
export function openCatPick({ type = 'pay', cat = null, sub = null, onDone, l1Only = false }) {
  state.pick = {
    mode: 'cat',
    type,
    title: '选择分类',
    level: 'l1',
    l1Only,
    catKey: cat ? cat.key : null,
    subKey: sub ? sub.key : null,
    current: '',
    onDone
  }
}

/** 标签：原型里就这四个 */
export const TAGS = ['可报销', '家庭', '差旅', '长期开销']

/**
 * 账户选择：列表从账户表实时生成（source=account），
 * 删掉/新增账户后立刻跟着变，不再写死在常量里
 */
export function openAccountPick(current, onDone) {
  if (!state.accounts.length) loadAccounts().catch(() => {})
  state.pick = {
    mode: 'list',
    source: 'account',
    title: '选择账户',
    items: [],
    current: current || '',
    onDone
  }
}

export function openBookPick(current, onDone) {
  state.pick = {
    mode: 'list',
    title: '选择账本',
    items: state.ledgers.map((l) => ({ label: l.name, value: String(l.id), kind: 'book', icon: l.icon || 'bk_main' })),
    current: String(current || state.currentLedger),
    onDone
  }
}

export function openTagPick(current, onDone) {
  /* 标签管理页新增的标签要能立刻在这里选到；一条都没有时才退回原型那四个 */
  if (!state.tags.length) loadTags().catch(() => {})
  const FALLBACK_COLORS = ['#F0A93B', '#7B6CF6', '#E5687A', '#34B37E']
  const rows = state.tags.length
    ? state.tags.map((t) => ({ label: t.name, value: t.name, color: t.color || '#7B6CF6' }))
    : TAGS.map((n, i) => ({ label: n, value: n, color: FALLBACK_COLORS[i % FALLBACK_COLORS.length] }))
  const selected = tagList(current)
  state.pick = {
    mode: 'list',
    multi: true,
    title: '选择标签',
    items: [{ label: '不添加', value: '' }, ...rows],
    current: current || '',
    selected: [...selected],
    initial: [...selected],
    dirty: false,
    onDone
  }
}

export function closePick() {
  state.pick = null
  // 从账单详情里打开的选择层，关掉后详情还在，滚动锁要留着
  if (!state.detail) document.body.classList.remove('bdp-open')
}

/** 日期时间选择（dtq）：打开时带上当前日期和时间，点完成回调 */
export function openDtq(date, time, onDone, opts = {}) {
  state.dtq = { date, time, onDone, ...opts }
}

export function closeDtq() {
  state.dtq = null
  document.body.classList.remove('dt-open')
}

/** 导入 JSON：走后端逐条校验，单条失败不影响整批，回 { ok, fail, errors } */
export async function importBills(list) {
  const res = await api.importBills(list)
  if (res && res.ok) {
    await load(state.year, state.month)
    if (res.tagsCreated) await loadTags().catch(() => {})
  }
  return res || { ok: 0, fail: 0, errors: [] }
}

/* ============ 管理类：分类 / 标签 / 账户 / 攒钱 / 定时 / 设置 ============ */

/** 分类树：写回 CATS 供换算层复用，同时留一份在 state.cats */
export async function loadCats() {
  try {
    const tree = await api.categories(state.currentLedger)
    setCats(tree)
    state.cats = tree || { pay: [], inc: [] }
  } catch (e) {
    // 接口挂了就用静态常量兜底，不阻断记账
  }
}

/** 标签带使用笔数，删除/改名时后端会同步历史账单 */
export async function loadTags() {
  state.tags = (await api.tags()) || []
  state.tagsLoaded = true
}

export async function loadAccounts() {
  const res = await api.accounts()
  state.accounts = (res && res.accounts) || []
  state.assets = Number((res && res.assets) || 0)
  state.liabilities = Number((res && res.liabilities) || 0)
  state.netAssets = Number((res && res.net) || 0)
  state.assetTotal = state.netAssets
  state.accountsLoaded = true
  return res
}

export async function loadGoals() {
  state.goals = (await api.goals()) || []
}

/** 定时记账跑完会真写一笔账，所以顺带刷当月流水 */
export async function loadScheds() {
  state.scheds = (await api.schedules()) || []
}

export async function loadSettings() {
  const res = await api.settings()
  state.settings = {
    budget: Number((res && res.budget) || 3000),
    dynDaily: !(res && res.dynDaily === false)
  }
  return state.settings
}

/** 改月预算：写 setting 表后重算汇总，首页预算卡立刻跟着变 */
export async function saveBudget(val) {
  const res = await api.saveSettings({ budget: Number(val) })
  state.settings = {
    ...state.settings,
    budget: Number((res && res.budget) || val),
    dynDaily: !(res && res.dynDaily === false)
  }
  await refreshSummary()
  return state.settings.budget
}

/** 动态日预算开关：开着按「剩余 ÷ 剩余天数」逐日重算，关掉整月按「预算 ÷ 当月天数」平铺 */
export async function setDynDaily(on) {
  const before = state.settings.dynDaily
  state.settings = { ...state.settings, dynDaily: !!on }
  try {
    const res = await api.saveSettings({ dynDaily: !!on })
    state.settings = {
      ...state.settings,
      dynDaily: !(res && res.dynDaily === false)
    }
  } catch (e) {
    state.settings = { ...state.settings, dynDaily: before }
    throw e
  }
  return state.settings.dynDaily
}


/** 改当前账本的月预算：写 ledger.budget，首页、预算页、账本管��页同步 */
export async function setLedgerBudget(amount) {
  const info = await api.saveLedgerBudget(state.year, state.month, Number(amount))
  if (info) state.budgetInfo = info
  const one = state.ledgers.find((l) => l.id === state.currentLedger)
  if (one) one.budget = Number(amount)
  await refreshSummary()
  return Number(amount)
}

/** 账变一笔记一笔之后都走这里：汇总和分类预算一起刷，首页两个数字才不会对不上 */
async function refreshSummary() {
  try {
    const [s, info] = await Promise.all([
      api.summary(state.year, state.month),
      api.budgets(state.year, state.month).catch(() => null)
    ])
    state.summary = s
    if (info) state.budgetInfo = info
  } catch (e) {
    state.summary = localSummary(state.bills, state.year, state.month)
  }
}

function localSummary(bills, year, month) {
  const income = bills.reduce((s, b) => (b.amount > 0 ? s + Number(b.amount) : s), 0)
  const expense = bills.reduce((s, b) => (b.amount < 0 ? s - Number(b.amount) : s), 0)
  const budgetExpense = bills.reduce((s, b) => (
    b.amount < 0 && b.inBudget !== 0 && b.inBudget !== false ? s - Number(b.amount) : s
  ), 0)
  const days = new Date().getDate()
  return {
    year,
    month,
    income: +income.toFixed(2),
    expense: +expense.toFixed(2),
    net: +(income - expense).toFixed(2),
    count: bills.length,
    budget: BUDGET,
    budgetLeft: +(BUDGET - budgetExpense).toFixed(2),
    daysPassed: days,
    dailyAvg: +(expense / days).toFixed(2)
  }
}
