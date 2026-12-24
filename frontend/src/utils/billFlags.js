/**
 * 「计入收支 / 计入预算」两个开关的归一化与回填。
 * 后端可能返回 0/1、true/false 或字符串，这里统一归一为布尔值，
 * 打开已有账单时始终反映真实状态。
 */
export function normalizeFlag(v, fallback = true) {
  if (v === undefined || v === null || v === '') return fallback
  if (typeof v === 'boolean') return v
  if (typeof v === 'number') return v !== 0
  const s = String(v).trim().toLowerCase()
  if (s === 'false' || s === '0' || s === 'no' || s === 'off' || s === 'n') return false
  if (s === 'true' || s === '1' || s === 'yes' || s === 'on' || s === 'y') return true
  const num = Number(s)
  return Number.isFinite(num) ? num !== 0 : fallback
}

export function billFlagState(bill) {
  return {
    inBudget: normalizeFlag(bill && bill.inBudget, true),
    countFlow: normalizeFlag(bill && bill.countFlow, true)
  }
}

export function billFlagPayload(state) {
  return {
    inBudget: normalizeFlag(state.inBudget, true),
    countFlow: normalizeFlag(state.countFlow, true)
  }
}
