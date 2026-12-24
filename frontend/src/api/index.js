import axios from 'axios'

// withCredentials：登录态放在 HttpOnly Cookie 里，跨端口开发时也要带上
const http = axios.create({ baseURL: '/api', timeout: 8000, withCredentials: true })

// 后端统一返回 { code, msg, data }，这里只把 data 交给上层
http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body.code === 'number') {
      if (body.code !== 0) return Promise.reject(new Error(body.msg || '请求失败'))
      return body.data
    }
    return body
  },
  (err) => {
    /* 401 说明令牌没了或过期了，交给外层把界面切回登录页，业务代码不用各自处理 */
    if (err.response && err.response.status === 401) {
      window.dispatchEvent(new CustomEvent('tally:unauthorized'))
      return Promise.reject(new Error('请先登录'))
    }
    return Promise.reject(new Error(err.message || '网络异常'))
  }
)

// 当前账本由 store 维护，这里读一次缓存，避免每个调用都传参
const ledger = () => Number(localStorage.getItem('ledger.current') || 1)

export default {
  /* 登录、注册、演示账号 */
  auth: {
    me: () => http.get('/auth/me'),
    login: (username, password) => http.post('/auth/login', { username, password }),
    halo: (username, password) => http.post('/auth/halo', { username, password }),
    ticket: (ticket) => http.post('/auth/ticket', { ticket }),
    register: (username, password, nickname) => http.post('/auth/register', { username, password, nickname }),
    demo: () => http.post('/auth/demo'),
    logout: () => http.post('/auth/logout'),
    password: (oldPassword, newPassword) => http.post('/auth/password', { oldPassword, newPassword }),
    profile: (nickname) => http.put('/auth/profile', { nickname }),
    bind: (haloUser, haloPassword) => http.post('/auth/bind', { haloUser, haloPassword }),
    unbind: () => http.post('/auth/unbind'),
    /** 新手引导：账本名字 / 图标 / 月预算 / 动态日预算口径，一次提交 */
    onboard: (bookName, bookIcon, budget, dynDaily) =>
      http.post('/auth/onboard', { bookName, bookIcon, budget, dynDaily }),
    /** AI 功能总开关：关掉之后 AI 记账与 AI 问答都不再发请求 */
    setAi: (enabled) => http.put('/auth/ai', { enabled })
  },

  /* 删除数据：只清账单，或者连配置一起重置 */
  clearBills: () => http.post('/data/clear-bills'),
  resetData: () => http.post('/data/reset'),

  /* 首页首屏聚合：账本、账单、预算、分类、设置、账户、标签一次拿齐 */
  bootstrap: (year, month, lid) => http.get('/bootstrap', { params: { year, month, ledger: lid ?? ledger() } }),
  bills: (year, month) => http.get('/bills', { params: { year, month, ledger: ledger() } }),
  /** 指定账本的当月账单，「我的」页要把它所有账本合起来统计 */
  billsOf: (lid, year, month) => http.get('/bills', { params: { year, month, ledger: lid } }),
  range: (from, to) => http.get('/bills/range', { params: { from, to, ledger: ledger() } }),
  rangeOf: (lid, from, to) => http.get('/bills/range', { params: { from, to, ledger: lid } }),
  summary: (year, month, lid) => http.get('/bills/summary', { params: { year, month, ledger: lid ?? ledger() } }),
  /** 有账单的月份，倒序；首页往下滑时按它逐月补，不空转 */
  months: () => http.get('/bills/months', { params: { ledger: ledger() } }),
  createBill: (form) => http.post('/bills', { ...form, ledgerId: form.ledgerId ?? ledger() }),
  updateBill: (id, form) => http.put(`/bills/${id}`, form),
  removeBill: (id) => http.delete(`/bills/${id}`),
  categories: (ledgerId) => http.get('/categories', { params: { ledger: ledgerId ?? ledger() } }),
  aiParse: (text) => http.post('/ai/parse', { text }),
  aiAsk: (text, ctx) => http.post('/ai/ask', { text, ctx }, { timeout: 15000 }),
  ledgers: () => http.get('/ledgers'),
  createLedger: (form) => http.post('/ledgers', form),
  renameLedger: (id, form) => http.put(`/ledgers/${id}`, form),
  removeLedger: (id) => http.delete(`/ledgers/${id}`),

  /* 管理类：分类 / 标签 / 账户 / 攒钱 / 定时 / 设置 */
  addCat: (form) => http.post('/categories', form),
  renameCat: (subKey, subName) => http.put(`/categories/${subKey}`, { subName }),
  removeCat: (subKey) => http.delete(`/categories/${subKey}`),

  tags: () => http.get('/tags'),
  createTag: (form) => http.post('/tags', form),
  updateTag: (id, form) => http.put(`/tags/${id}`, form),
  removeTag: (id) => http.delete(`/tags/${id}`),

  accounts: () => http.get('/accounts', { params: { ledger: ledger() } }),
  createAccount: (form) => http.post('/accounts', form),
  updateAccount: (id, form) => http.put(`/accounts/${id}`, form),
  removeAccount: (id) => http.delete(`/accounts/${id}`),

  goals: () => http.get('/goals'),
  createGoal: (form) => http.post('/goals', form),
  updateGoal: (id, form) => http.put(`/goals/${id}`, form),
  depositGoal: (id, amount) => http.post(`/goals/${id}/deposit`, { amount }),
  removeGoal: (id) => http.delete(`/goals/${id}`),

  schedules: () => http.get('/schedules'),
  createSched: (form) => http.post('/schedules', form),
  updateSched: (id, form) => http.put(`/schedules/${id}`, form),
  runSched: (id) => http.post(`/schedules/${id}/run`),
  removeSched: (id) => http.delete(`/schedules/${id}`),

  settings: () => http.get('/settings'),
  saveSettings: (form) => http.put('/settings', form),

  /* 预算：账本月预算 + 一级分类预算 */
  budgets: (year, month, lid) => http.get('/budgets', { params: { ledger: lid ?? ledger(), year, month } }),
  saveLedgerBudget: (year, month, amount) => http.put('/budgets/ledger', { ledger: ledger(), year, month, amount }),
  saveCatBudget: (year, month, catKey, amount) =>
    http.put('/budgets/cat', { ledger: ledger(), year, month, catKey, amount }),

  /* 导入导出：CSV 直接拿文本，导入回 { ok, fail, errors } */
  exportCsv: (year, month) =>
    http.get('/bills/export', { params: { year, month, ledger: ledger() }, responseType: 'text' }),
  importBills: (rows) => http.post('/bills/import', { bills: rows }, { params: { ledger: ledger() } })
}
