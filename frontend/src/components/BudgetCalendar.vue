<template>
  <div class="bcal" :class="{ on: state.calOpen }">
    <div class="bcal-scrim" @click="close"></div>

    <div class="bcal-sheet">
      <header class="bcal-head">
        <h3>{{ isFlow ? '收支日历' : '预算日历' }}</h3>
        <button v-if="needNow" class="bcal-now" @click="toNow">回本月</button>
      </header>

      <div class="bcal-year">
        <button class="bcal-nav" title="上一年" @click="shiftYear(-1)">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 6l-6 6 6 6" />
          </svg>
        </button>
        <b>{{ calYear }}年</b>
        <button class="bcal-nav" title="下一年" :disabled="calYear >= nowYear" @click="shiftYear(1)">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 6l6 6-6 6" />
          </svg>
        </button>
      </div>

      <div class="bcal-grid">
        <button
          v-for="m in months"
          :key="m.month"
          class="bcal-m"
          :class="{ on: m.month === state.month && calYear === state.year, dim: isFlow ? !m.has : !m.hasPay, flow: isFlow, future: m.future }"
          :disabled="m.future"
          :style="{ '--p': m.pct + '%' }"
          @click="choose(m)"
        >
          <span class="m">{{ m.month }}月</span>
          <span class="v">
            <template v-if="isFlow">
              <template v-if="m.has">
                <s>¥{{ fmt(m.pay) }}</s>
                <u class="inc">¥{{ fmt(m.inc) }}</u>
              </template>
            </template>
            <template v-else>
              <s :class="{ over: m.over }">{{ m.pay > 0 ? '-¥' + fmt(m.pay) : '¥0.00' }}</s>
              <u>{{ '¥' + fmt(budgetTotal) }}</u>
            </template>
          </span>
        </button>
      </div>

      <div class="bcal-daily">
        <span>{{ state.year }}年{{ state.month }}月今日可用</span>
        <b>¥{{ fmt(dailyCalc.quota) }}</b>
        <small>{{ dailyNote }}</small>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { state, load, budget as budgetInfo, closeCal } from '../store/ledger'
import { fmt, pad2, todayStr } from '../utils/format'
import { dailyBudget, dailyBudgetNote, isCurrentMonth } from '../utils/budget'
import api from '../api'

/* 预算跟着账本走：汇总接口返回的就是这本账的月预算 */
const budgetTotal = computed(() => Number(budgetInfo.value.budget || 0))
const today = todayStr()
const nowYear = new Date().getFullYear()
const nowMonth = new Date().getMonth() + 1
const dailyCalc = computed(() =>
  dailyBudget({
    budget: budgetInfo.value.budget,
    left: budgetInfo.value.left,
    dynDaily: state.settings.dynDaily !== false,
    year: state.year,
    month: state.month
  })
)
const dailyNote = computed(() => dailyBudgetNote(dailyCalc.value))
const calYear = ref(state.year)
const rows = ref([])
const isFlow = computed(() => state.calFlow)

/* 已经在本月时，回本月按钮压暗，表示没什么可回 */
const needNow = computed(() => {
  const y = Number(today.slice(0, 4))
  const m = Number(today.slice(5, 7))
  return !(calYear.value === y && state.month === m)
})

watch(
  () => state.calOpen,
  async (v) => {
    if (!v) return
    calYear.value = state.year
    await reload()
  }
)

watch(calYear, () => {
  if (state.calOpen) reload()
})

async function reload() {
  try {
    rows.value = (await api.range(`${calYear.value}-01-01`, `${calYear.value}-12-31`)) || []
  } catch (e) {
    rows.value = state.bills.filter((b) => (b.billDate || '').startsWith(String(calYear.value)))
  }
}

const months = computed(() => {
  const list = []
  for (let m = 1; m <= 12; m++) {
    const key = `${calYear.value}-${pad2(m)}`
    const future = calYear.value > nowYear || (calYear.value === nowYear && m > nowMonth)
    let pay = 0
    let inc = 0
    let has = false
    rows.value.forEach((b) => {
      if (!String(b.billDate).startsWith(key)) return
      has = true
      const v = Number(b.amount)
      if (v < 0) pay -= v
      else inc += v
    })
    pay = +pay.toFixed(2)
    inc = +inc.toFixed(2)
    list.push({
      month: m,
      pay,
      inc,
      has,
      hasPay: pay > 0,
      over: pay > budgetTotal.value,
      future,
      pct: budgetTotal.value ? Math.min(100, (pay / budgetTotal.value) * 100).toFixed(1) : 0
    })
  }
  return list
})

function shiftYear(n) {
  if (n > 0 && calYear.value >= nowYear) return
  calYear.value += n
}

/** 回本月：跳到今年并选中当前月 */
function toNow() {
  const now = new Date()
  state.year = now.getFullYear()
  state.month = now.getMonth() + 1
  calYear.value = state.year
  load(state.year, state.month).catch(() => {})
}

/** 点月份直接切过去，日历收起来 */
async function choose(m) {
  if (m.future) return
  close()
  state.year = calYear.value
  state.month = m.month
  await load(calYear.value, m.month)
}

function close() {
  closeCal()
}
</script>

<style>
.bcal-scrim {
  position: absolute;
  inset: 0;
  background: transparent;
}
</style>

<style>
.bcal-nav:disabled{opacity:.28;pointer-events:none;}
.bcal-m.future{opacity:.32;pointer-events:none;}
.bcal-daily{display:flex;align-items:baseline;flex-wrap:wrap;gap:6px 10px;margin-top:14px;padding:12px 14px;border-radius:14px;background:var(--fill);}
.bcal-daily span{font-size:12px;color:var(--muted);}
.bcal-daily b{font-size:17px;font-weight:700;color:var(--ink);font-variant-numeric:tabular-nums;}
.bcal-daily small{width:100%;font-size:11px;color:var(--muted);}
</style>
