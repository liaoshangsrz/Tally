/** 当月天数 */
export function daysInMonth(year, month) {
  return new Date(year, month, 0).getDate()
}

export function isCurrentMonth(year, month, now = new Date()) {
  return now.getFullYear() === Number(year) && now.getMonth() + 1 === Number(month)
}

/**
 * 全站唯一的「今日可用 / 日均预算」口径。
 * - 当前月 + 动态日预算：剩余预算 ÷ 剩余天数（含今天）
 * - 当前月 + 固定日预算：月预算 ÷ 当月天数
 * - 非当前月：月预算 ÷ 当月天数
 * 首页预算卡、预算管理页、预算日历全部调用这里，保证同源同值。
 */
export function dailyBudget({ budget, left, dynDaily, year, month, now = new Date() }) {
  const total = daysInMonth(year, month)
  const cur = isCurrentMonth(year, month, now)
  const fixed = !!dynDaily === false || !cur
  if (fixed) {
    return {
      quota: Math.max(0, Number(budget) || 0) / total,
      daysLeft: total,
      totalDays: total,
      mode: 'fixed',
      isCurrent: cur
    }
  }
  const passed = Math.min(total, Math.max(1, now.getDate()))
  const daysLeft = Math.max(1, total - passed + 1)
  return {
    quota: Math.max(0, Number(left) || 0) / daysLeft,
    daysLeft,
    totalDays: total,
    mode: 'dynamic',
    isCurrent: cur
  }
}

/** 口径说明小字 */
export function dailyBudgetNote(res) {
  if (res.mode === 'dynamic') return `剩余预算 ÷ 剩余 ${res.daysLeft} 天`
  return `月预算 ÷ 当月 ${res.totalDays} 天`
}
