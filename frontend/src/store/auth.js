import { reactive } from 'vue'
import api from '../api'

/**
 * 登录态。
 * 真正的凭证是后端放在 HttpOnly Cookie 里的令牌，这里只留一份用户信息给界面用；
 * 刷新页面后先问一次 /auth/me，问到了才算已登录。
 */
export const auth = reactive({
  user: null,
  ready: false,
  busy: false,
  error: ''
})

/* 换账号时这些必须清干净，不然上一本的账本号、上一个人的 AI 对话会串过来 */
const LOCAL_KEYS = ['ledger.aiMsgs', 'ledger.route', 'ledger.current']

function wipeLocal() {
  LOCAL_KEYS.forEach((k) => {
    try {
      localStorage.removeItem(k)
    } catch (e) {}
  })
  /* 账单缓存按账本与月份分键存放，换账号时一并清掉，避免串数据 */
  try {
    Object.keys(localStorage)
      .filter((k) => k.startsWith('ledger.bills.'))
      .forEach((k) => localStorage.removeItem(k))
  } catch (e) {}
}

export async function fetchMe() {
  /* 从博客授权页跳回来的：地址栏带一张一次性票，先拿它换登录态 */
  const ticket = new URLSearchParams(location.search).get('ticket')
  if (ticket) {
    stripTicket()
    try {
      accept(await api.auth.ticket(ticket))
      auth.ready = true
      return auth.user
    } catch (e) {
      auth.error = e.message || '登录已过期，请重新登录'
    }
  }

  try {
    auth.user = (await api.auth.me()) || null
  } catch (e) {
    auth.user = null
  }
  auth.ready = true
  return auth.user
}

/** 票用完就从地址栏抹掉，留着会被转发或被后人看见 */
function stripTicket() {
  try {
    const url = new URL(location.href)
    url.searchParams.delete('ticket')
    history.replaceState(null, '', url.pathname + url.search + url.hash)
  } catch (e) {}
}

function accept(session) {
  wipeLocal()
  auth.user = session.user
  auth.ready = true
  return session.user
}

export async function login(username, password) {
  return accept(await api.auth.login(username, password))
}

/** 直接用博客账号进：第一次会自动开一个 Tally 账号 */
export async function enterHalo(username, password) {
  return accept(await api.auth.halo(username, password))
}

export async function register(username, password, nickname) {
  return accept(await api.auth.register(username, password, nickname))
}

/** 一键体验：后端现起一个临时账号，数据是独立的，一天后自动回收 */
export async function enterDemo() {
  return accept(await api.auth.demo())
}

export async function logout() {
  try {
    await api.auth.logout()
  } catch (e) {}
  wipeLocal()
  auth.user = null
}

export async function changePassword(oldPassword, newPassword) {
  return api.auth.password(oldPassword, newPassword)
}

export async function rename(nickname) {
  auth.user = await api.auth.profile(nickname)
  return auth.user
}

/** 绑上博客账号：验过博客密码才写库，之后用博客用户名密码也能进这个账号 */
export async function bindHalo(haloUser, haloPassword) {
  auth.user = await api.auth.bind(haloUser, haloPassword)
  return auth.user
}

export async function unbindHalo() {
  auth.user = await api.auth.unbind()
  return auth.user
}

/** 新手引导收尾：账本名、图标、月预算、动态日预算一次说完，返回的用户 onboarded 已经是 1 */
export async function onboard(bookName, bookIcon, budget, dynDaily) {
  auth.user = await api.auth.onboard(bookName, bookIcon, budget, dynDaily)
  return auth.user
}

export function isDemo() {
  return !!(auth.user && auth.user.isDemo === 1)
}

/** AI 总开关：演示账号一律算关闭，后端也会再拦一道 */
export async function setAiEnabled(enabled) {
  auth.user = await api.auth.setAi(!!enabled)
  return auth.user
}

export function aiOff() {
  if (isDemo()) return true
  return (auth.user?.aiEnabled ?? 1) === 0
}

/** 令牌过期由拦截器广播，这里统一退回登录页 */
export function watchUnauthorized() {
  window.addEventListener('tally:unauthorized', () => {
    auth.user = null
  })
}