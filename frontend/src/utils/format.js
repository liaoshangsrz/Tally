export const WK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

export const pad2 = (n) => (n < 10 ? '0' : '') + n

/** 千分位金额 */
export function rawFmt(n) {
  const v = Number(n || 0)
  return v.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 1234.5 -> 1,234.50 */
export function fmt(n) {
  return rawFmt(n)
}

/** 带正负号，支出显示 -¥300.00 */
export function money(v) {
  const n = Number(v || 0)
  return (n > 0 ? '+¥' : n < 0 ? '-¥' : '¥') + rawFmt(Math.abs(n))
}

/**
 * 拆成整数段和小数段，供大号金额排版用（小数小一号）
 * 1234.5 -> { i: '1,234', d: '50' }
 */
export function splitAmt(v) {
  const s = rawFmt(Math.abs(Number(v) || 0))
  const dot = s.lastIndexOf('.')
  return { i: s.slice(0, dot), d: s.slice(dot + 1) }
}

export function dayOf(dateStr) {
  return Number(String(dateStr).slice(8, 10))
}

export function weekdayOf(dateStr) {
  const d = new Date(String(dateStr).replace(/-/g, '/'))
  return WK[d.getDay()]
}

export function todayStr() {
  const d = new Date()
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`
}

/** 日期字符串加减天数，返回 YYYY-MM-DD */
export function addDays(dateStr, n) {
  const d = new Date(String(dateStr).replace(/-/g, '/'))
  d.setDate(d.getDate() + n)
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`
}
