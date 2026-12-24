import { reactive } from 'vue'

/** 页面 key → 路径与标题 */
const PAGE_PATH = {
  stat: '/stats',
  bud: '/budget',
  ledger: '/ledger',
  cat: '/categories',
  tag: '/tags',
  asset: '/assets',
  goal: '/goals',
  sched: '/schedules',
  set: '/settings',
  io: '/import-export',
  acctmgr: '/account',
  theme: '/theme',
  about: '/about',
  deldata: '/delete-data',
  addacct: '/accounts/new'
}

const TAB_PATH = { record: '/', chat: '/chat', me: '/me', profile: '/profile' }

const PAGE_TITLE = {
  stat: '图表统计',
  bud: '预算管理',
  ledger: '账本管理',
  cat: '分类管理',
  tag: '标签管理',
  asset: '资产管理',
  goal: '攒钱计划',
  sched: '定时记账',
  set: '设置',
  io: '导入导出',
  acctmgr: '账号管理',
  theme: '外观主题',
  about: '关于 Tally',
  deldata: '注销与数据删除',
  addacct: '添加账户',
  acct: '账户详情',
  tagd: '标签详情',
  catd: '分类详情',
  doc: '帮助与协议'
}

const TAB_TITLE = { record: '账单', chat: 'AI 助手', me: '我的', profile: '用户信息' }

const DOC_TITLE = {
  privacy: '隐私政策',
  agree: '用户协议',
  privacyBrief: '隐私政策摘要',
  aiNotice: 'AI 功能说明',
  infoList: '信息收集清单',
  help: '帮助中心'
}

/** 供 Root 使用的公开路由状态（404 / 协议页在未登录时也能访问） */
export const routeState = reactive({ notFound: false, legal: '' })

function cleanQuery(search) {
  const p = new URLSearchParams(search || '')
  return p
}

/**
 * 解析 URL 为 SPA 路由
 * 返回 { notFound, legal, title, route: { tab, page, stack, docKey, acctId, tagName, catDetail } }
 */
export function parseLocation(pathname, search = '') {
  let path = pathname || '/'
  try {
    path = decodeURIComponent(path)
  } catch (e) {}
  if (path.length > 1) path = path.replace(/\/+$/, '')
  const q = cleanQuery(search)

  const legalMatch = path.match(/^\/legal\/(privacy|terms)$/)
  if (legalMatch) {
    const key = legalMatch[1] === 'privacy' ? 'privacy' : 'agree'
    return {
      notFound: false,
      legal: key,
      title: `${DOC_TITLE[key]} · Tally`,
      route: null
    }
  }

  const route = { tab: 'record', page: '', stack: [], docKey: '', acctId: null, tagName: '', catDetail: null }
  let title = ''

  if (path === '/') {
    title = '账单 · Tally'
  } else if (TAB_PATH.chat === path) {
    route.tab = 'chat'
    title = 'AI 助手 · Tally'
  } else if (TAB_PATH.me === path) {
    route.tab = 'me'
    title = '我的 · Tally'
  } else if (TAB_PATH.profile === path) {
    route.tab = 'profile'
    title = '用户信息 · Tally'
  } else if (path === '/categories/detail') {
    route.page = 'catd'
    route.stack = ['cat', 'catd']
    route.catDetail = {
      kind: q.get('kind') === 'inc' ? 'inc' : 'pay',
      catKey: q.get('catKey') || '',
      catName: q.get('catName') || '',
      subKey: q.get('subKey') || '',
      subName: q.get('subName') || ''
    }
    title = '分类详情 · Tally'
  } else if (path === '/tags/detail') {
    route.page = 'tagd'
    route.stack = ['tag', 'tagd']
    route.tagName = q.get('name') || ''
    title = '标签详情 · Tally'
  } else if (path === '/accounts/new') {
    route.page = 'addacct'
    route.stack = ['asset', 'addacct']
    title = '添加账户 · Tally'
  } else if (/^\/assets\/accounts\/\d+$/.test(path)) {
    route.page = 'acct'
    route.stack = ['asset', 'acct']
    route.acctId = Number(path.split('/').pop())
    title = '账户详情 · Tally'
  } else if (/^\/docs\/[a-zA-Z0-9_-]+$/.test(path)) {
    route.page = 'doc'
    route.docKey = path.split('/').pop()
    route.stack = ['about', 'doc']
    title = `${DOC_TITLE[route.docKey] || '帮助与协议'} · Tally`
  } else {
    /* 普通整页静态路径反查 */
    let hit = ''
    for (const k of Object.keys(PAGE_PATH)) {
      if (PAGE_PATH[k] === path) {
        hit = k
        break
      }
    }
    if (!hit && path === '/budget') hit = 'bud'
    if (!hit && path === '/stats') hit = 'stat'
    if (!hit && path === '/categories') hit = 'cat'
    if (!hit && path === '/tags') hit = 'tag'
    if (!hit && path === '/assets') hit = 'asset'
    if (!hit && path === '/goals') hit = 'goal'
    if (!hit && path === '/schedules') hit = 'sched'
    if (!hit && path === '/settings') hit = 'set'
    if (!hit && path === '/account') hit = 'acctmgr'
    if (!hit && path === '/theme') hit = 'theme'
    if (!hit && path === '/about') hit = 'about'
    if (!hit && path === '/delete-data') hit = 'deldata'
    if (!hit && path === '/import-export') hit = 'io'
    if (hit) {
      route.page = hit
      route.stack = [hit]
      title = `${PAGE_TITLE[hit] || 'Tally'} · Tally`
    } else {
      return { notFound: true, legal: '', title: '页面不存在 · Tally', route: null }
    }
  }

  return { notFound: false, legal: '', title, route }
}

/** 从当前页面状态生成路径 */
export function pathFromRoute(r) {
  const tab = r.tab || 'record'
  const page = r.page || ''
  if (!page) return TAB_PATH[tab] || '/'
  if (page === 'acct') return `/assets/accounts/${encodeURIComponent(r.acctId || '')}`
  if (page === 'tagd') return `/tags/detail?name=${encodeURIComponent(r.tagName || '')}`
  if (page === 'catd') {
    const d = r.catDetail || {}
    const q = new URLSearchParams()
    q.set('kind', d.kind || 'pay')
    q.set('catKey', d.catKey || '')
    q.set('catName', d.catName || '')
    if (d.subKey) q.set('subKey', d.subKey)
    if (d.subName) q.set('subName', d.subName)
    return `/categories/detail?${q.toString()}`
  }
  if (page === 'doc') return `/docs/${encodeURIComponent(r.docKey || 'help')}`
  return PAGE_PATH[page] || TAB_PATH[tab] || '/'
}

export function titleForRoute(r) {
  if (!r) return 'Tally'
  if (r.page === 'doc') return `${DOC_TITLE[r.docKey] || '帮助与协议'} · Tally`
  if (r.page) return `${PAGE_TITLE[r.page] || 'Tally'} · Tally`
  return `${TAB_TITLE[r.tab || 'record'] || '账单'} · Tally`
}

export function applyDocumentTitle(title) {
  if (typeof document !== 'undefined' && title) document.title = title
}

/** 把当前 URL 的公开状态同步到 routeState 与标题（popstate 时调用） */
export function syncPublicRoute() {
  const p = parseLocation(location.pathname, location.search)
  routeState.notFound = p.notFound
  routeState.legal = p.legal
  applyDocumentTitle(p.title)
  return p
}

/** 写入浏览器历史；snapshot 存整份路由状态，后退时能完整还原页面栈 */
export function pushHistory(path, snapshot, replace = false) {
  const prev = window.history.state || {}
  const depth = replace ? Number(prev.tallyDepth || 0) : Number(prev.tallyDepth || 0) + 1
  const data = { tallyDepth: depth, tallyRoute: snapshot, tallyPath: path }
  if (replace) window.history.replaceState(data, '', path)
  else window.history.pushState(data, '', path)
  routeState.notFound = false
  routeState.legal = ''
  applyDocumentTitle(titleForRoute(snapshot))
}

/** 回退一层：栈里有历史就退历史，深链直接进来则替换成上一层 */
export function canGoBackInApp() {
  return Number((window.history.state || {}).tallyDepth || 0) > 0
}
