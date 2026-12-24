<template>
  <div class="card bud-card">
    <div class="bud-head">
      <button class="bud-month" @click="openCal">
        <span>{{ monthText }}</span>
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6" /></svg>
      </button>
      <button class="bud-tag" @click="openPage('stat')">
        统计
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
      </button>
      <button class="bud-switch" @click="flow = !flow">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M4 8.5h13l-3.2-3.2M20 15.5H7l3.2 3.2" />
        </svg>
        <span>{{ flow ? '预算' : '收支' }}</span>
      </button>
    </div>

    <!-- 预算视角 -->
    <div v-if="!flow" class="bud-main">
      <div class="bud-left">
        <div class="bud-label"><i></i><span>{{ b.over ? '本月超支' : '月预算剩余' }}</span></div>
        <div class="bud-amount">
          <b class="money" :class="[sizeCls, { over: b.over }]">
            <Amt :v="b.left" />
          </b>
        </div>
        <div class="bud-pct">{{ Math.round(b.pct * 100) }}%</div>
        <div class="bud-track">
          <i class="bud-fill" :style="{ width: (b.pct * 100).toFixed(1) + '%' }"><em></em></i>
        </div>
        <div class="bud-foot">
          <span>已用 ¥{{ fmt(b.expense) }}</span>
          <span>预算 ¥{{ fmt(b.budget) }}</span>
          <span class="bud-note">{{ dailyLabel }}：{{ dailyNote }}</span>
        </div>
      </div>
      <div class="bud-ring">
        <svg viewBox="0 0 122 122" aria-hidden="true">
          <circle class="ring-bg" cx="61" cy="61" r="52"></circle>
          <circle class="ring-fg" cx="61" cy="61" r="52" stroke-dasharray="326.7" :stroke-dashoffset="(326.7 * (1 - b.pct)).toFixed(1)"></circle>
        </svg>
        <div class="bud-ring-c">
          <div class="l">{{ dailyLabel }}</div>
          <div class="v">¥{{ fmt(dailyLeft) }}</div>
        </div>
      </div>
    </div>

    <!-- 分类预算：和预算管理页同一份数据，默认收起 -->
    <template v-if="!flow">
      <div class="bud-div"></div>
      <button class="bud-cats-head" :aria-expanded="catsOpen" @click="catsOpen = !catsOpen">
        <span class="bc-left"><i class="bc-dot"></i><span>分类预算</span><em>共 {{ catRows.length }} 项</em></span>
        <span class="bc-toggle">
          <em>{{ catsOpen ? '收起' : '展开' }}</em>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6" /></svg>
        </span>
      </button>
      <div v-if="catsOpen" class="bud-cats">
        <div v-for="(c, i) in catRows" :key="c.catKey" class="bc-row">
          <i class="bc-c" :style="{ background: COLORS[i % COLORS.length] }"></i>
          <span class="bc-n">{{ c.catName }}</span>
          <span class="bc-bar"><i :style="{ width: c.pct * 100 + '%', background: COLORS[i % COLORS.length] }"></i></span>
          <span class="bc-v">¥{{ fmt(c.used) }}<em>/{{ fmt(c.budget) }}</em></span>
        </div>
        <div v-if="!catRows.length" class="bc-row bc-empty"><span class="bc-n">还没设分类预算</span></div>
        <button class="bc-go" @click="openPage('bud')">管理预算</button>
      </div>
    </template>

    <!-- 收支视角 -->
    <div v-else class="flow-pane">
      <div class="bud-main">
        <div class="bud-left">
          <div class="bud-label"><i></i><span>月支出</span></div>
          <div class="bud-amount">
            <b class="money"><Amt :v="b.expense" /></b>
          </div>
          <div class="flow-rows">
            <div class="flow-item">
              <div class="l"><i style="background: #f0a03c"></i><span>月收入</span></div>
              <div class="v money"><Amt :v="b.income" /></div>
            </div>
            <div class="flow-item">
              <div class="l"><i style="background: #2fae72"></i><span>月结余</span></div>
              <div class="v money"><Amt :v="b.net" /></div>
            </div>
          </div>
        </div>
      </div>
      <div class="net-card">
        <div>
          <div class="net-l">净资产</div>
          <div class="net-v money"><Amt :v="state.netAssets" /></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { state, budget, monthText, openPage, openCal as openCalSheet, loadAccounts } from '../store/ledger'
import { fmt, splitAmt } from '../utils/format'
import { dailyBudget, dailyBudgetNote } from '../utils/budget'
import Amt from './Amt.vue'

const flow = ref(false)
const catsOpen = ref(false)
const b = budget

/** 日历跟着当前视角走：收支视角进收支日历 */
function openCal() {
  openCalSheet(flow.value)
}
const COLORS = ['#2f5be0', '#f0a13c', '#8f7fe8', '#4bbf9a']
/** 主数字按整数位数分档：档位只在跨数量级时变，不会随每次记账抖动 */
const leftInt = computed(() => splitAmt(b.value.left).i)
const sizeCls = computed(() => {
  const n = leftInt.value.replace(/\D/g, '').length
  return n >= 8 ? 'sz8' : n === 7 ? 'sz7' : n === 6 ? 'sz6' : ''
})
/* 和预算页、预算日历共用同一套口径函数，保证三处永远同源同值 */
const dailyCalc = computed(() =>
  dailyBudget({
    budget: b.value.budget,
    left: b.value.left,
    dynDaily: state.settings.dynDaily !== false,
    year: state.year,
    month: state.month
  })
)
const dailyLeft = computed(() => dailyCalc.value.quota)
const dailyLabel = '今日可用'
const dailyNote = computed(() => dailyBudgetNote(dailyCalc.value))

/** 分类预算：直接读当前账本的预算明细，和预算管理页是同一份数据 */
const catRows = computed(() => {
  const list = (state.budgetInfo?.cats || []).filter((c) => Number(c.budget) > 0)
  return list.map((c) => {
    const used = Number(c.used || 0)
    const budget = Number(c.budget || 0)
    return {
      catKey: c.catKey,
      catName: c.catName,
      used,
      budget,
      pct: budget > 0 ? Math.min(1, used / budget) : 0
    }
  })
})

onMounted(() => {
  if (!state.accountsLoaded) loadAccounts().catch(() => {})
})

/* 净资产按账本算：换账本要重新拉一遍账户流水 */
watch(() => state.currentLedger, () => {
  if (!state.accountsLoaded) loadAccounts().catch(() => {})
})
</script>

