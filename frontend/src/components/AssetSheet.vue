<template>
  <div class="mp" v-show="state.page === 'asset'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>资产</h2>
    </div>

    <div class="mp-body as-body">
      <!-- 净资产 / 走势，两页轮播 -->
      <div class="as-hero">
        <div
          class="as-track"
          :style="{ transform: `translateX(${-slide * 100}%)` }"
          @pointerdown="dragStart"
          @pointerup="dragEnd"
          @pointerleave="dragEnd"
        >
          <section class="as-pane">
            <div class="as-lab">
              净资产
            </div>

            <div class="as-net" :class="{ neg: state.netAssets < 0 }">
              <span class="s" v-if="state.netAssets < 0">-</span>
              <span class="c">¥</span>
              <Amt :v="state.netAssets" prefix="" />
            </div>

            <div class="as-split">
              <div class="as-col">
                <span>资产</span>
                <b :class="{ neg: state.assets < 0 }">{{ signed(state.assets) }}</b>
              </div>
              <div class="as-col">
                <span>负债</span>
                <b>{{ signed(state.liabilities) }}</b>
              </div>
            </div>
            <p class="as-note">净资产 = 资产 − 负债；账户余额为负表示欠款（如信用卡待还），会同时计入负债。</p>
          </section>

          <section class="as-pane as-chart-pane" ref="chartEl">
            <div class="as-legend">
              <span><i class="lg-a"></i>资产</span>
              <span><i class="lg-l"></i>负债</span>
              <span><i class="lg-n"></i>净资产</span>
            </div>
            <svg
              class="as-chart"
              :viewBox="`0 0 ${chart.w} ${chart.h}`"
              :width="chart.w"
              :height="chart.h"
              preserveAspectRatio="none"
            >
              <g>
                <line
                  v-for="t in chart.ticks"
                  :key="'g' + t"
                  :x1="chart.left"
                  :x2="chart.right"
                  :y1="chart.y(t)"
                  :y2="chart.y(t)"
                  stroke="#E7EAF2"
                  stroke-width="0.8"
                  stroke-dasharray="2 3"
                />
                <text
                  v-for="t in chart.ticks"
                  :key="'t' + t"
                  :x="chart.left - 4"
                  :y="chart.y(t) + 2.6"
                  text-anchor="end"
                  font-size="7.6"
                  fill="#8B92A3"
                >{{ tickLabel(t) }}</text>
              </g>

              <g>
                <rect
                  v-for="(d, i) in series"
                  :key="'b' + i"
                  :x="chart.x(i) - chart.bw / 2"
                  :y="chart.y(Math.max(d.a, 0))"
                  :width="chart.bw"
                  :height="Math.abs(chart.y(d.a) - chart.y(0))"
                  rx="2.4"
                  fill="#B8CCFB"
                />
                <rect
                  v-for="(d, i) in series"
                  :key="'l' + i"
                  :x="chart.x(i) - chart.bw / 2"
                  :y="chart.y(0)"
                  :width="chart.bw"
                  :height="Math.abs(chart.y(-d.l) - chart.y(0))"
                  rx="2.4"
                  fill="#FBE2AE"
                />
              </g>

              <line
                :x1="chart.left"
                :x2="chart.right"
                :y1="chart.y(0)"
                :y2="chart.y(0)"
                stroke="#D5DAE6"
                stroke-width="0.9"
                stroke-dasharray="3 3"
              />

              <polyline
                :points="chart.line"
                fill="none"
                stroke="#3B6EF5"
                stroke-width="1.9"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
              <circle
                v-for="(p, i) in chart.pts"
                :key="'p' + i"
                :cx="p.x"
                :cy="p.y"
                r="1.7"
                fill="#fff"
                stroke="#3B6EF5"
                stroke-width="1.5"
              />

              <text
                v-for="(d, i) in series"
                :key="'m' + i"
                :x="chart.x(i)"
                :y="chart.bottom + 12"
                text-anchor="middle"
                font-size="7.6"
                :fill="d.m === state.month ? '#3B6EF5' : '#8B92A3'"
              >{{ d.m }}月</text>
            </svg>
          </section>
        </div>

        <div class="as-dots">
          <button
            v-for="n in 2"
            :key="n"
            class="as-dot"
            :class="{ on: slide === n - 1 }"
            :aria-label="n === 1 ? '净资产' : '走势'"
            @click="slide = n - 1"
          ></button>
        </div>
      </div>

      <div class="as-sec">
        <h3>资产账户</h3>
        <button class="as-add" @click="addNew">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
            <path d="M12 6v12M6 12h12" />
          </svg>
          添加账户
        </button>
      </div>

      <template v-for="g in groups" :key="g.key">
        <div class="as-grp">
          <b>{{ g.title }}</b>
          <em v-if="g.count">({{ g.count }})</em>
        </div>

        <div class="as-card">
          <button v-for="a in g.list" :key="a.id" class="as-row" @click="edit(a)">
            <span class="as-ic">
              <AcIcon :icon="a.icon || 'savings'" :size="38" />
              <i class="as-badge" v-if="a.cardType">{{ a.cardType }}</i>
            </span>
            <span class="as-main">
              <b>{{ a.name }}</b>
              <small>{{ sub(a) }}</small>
            </span>
            <span class="as-v" :class="{ neg: amt(a) < 0 }">{{ signed(amt(a)) }}</span>
          </button>
        </div>
      </template>

      <div class="as-empty" v-if="!state.accounts.length">
        还没有账户，点右上角「添加账户」建一个
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, onMounted, onBeforeUnmount } from 'vue'
import AcIcon from './AcIcon.vue'
import Amt from './Amt.vue'
import api from '../api'
import { fmt } from '../utils/format'
import { state, loadAccounts, closePage, openPage, openAccount } from '../store/ledger'
import { pad2, todayStr } from '../utils/format'

const slide = ref(0)
const allRows = ref([])

/* 分组顺序和文案就按原型那五组来 */
const CATS = [
  { key: 'fund', title: '资金账户（资产）' },
  { key: 'credit', title: '信用账户（负债）' },
  { key: 'prepaid', title: '充值账户（资产）' },
  { key: 'invest', title: '理财账户（资产）' }
]

watch(
  () => state.page === 'asset',
  (v) => {
    if (!v) return
    slide.value = 0
    loadAccounts().catch(() => {})
    loadYear()
  }
)

async function loadYear() {
  try {
    allRows.value = (await api.range('2000-01-01', todayStr())) || []
  } catch (e) {
    allRows.value = state.bills
  }
}

function money(v) {
  return fmt(v)
}

function signed(v) {
  const n = Number(v || 0)
  return `${n < 0 ? '- ¥' : '¥'}${fmt(Math.abs(n))}`
}

/* 负债账户欠的钱对外显示成负数，净资产里再减掉 */
function amt(a) {
  const v = Number(a.balance || 0)
  return a.liability === 1 ? -v : v
}

function sub(a) {
  if (a.liability === 1) return a.cardType ? `${a.cardType}待还` : '待还金额'
  return a.cardType ? `${a.cardType}余额` : '账户余额'
}

/* Y 轴刻度超过一万就折成「1.5万」，免得数字把左边挤掉 */
function tickLabel(v) {
  const n = Number(v) || 0
  if (Math.abs(n) >= 10000) {
    const w = (n / 10000).toFixed(1).replace(/\.0$/, '')
    return `${w}万`
  }
  return String(Math.round(n))
}

const groups = computed(() => {
  const list = []
  CATS.forEach((c) => {
    const rows = state.accounts.filter((a) => (a.category || 'fund') === c.key)
    if (rows.length) list.push({ ...c, count: 0, list: rows })
  })
  return list
})

/** 每个月末的资产 / 负债 / 净资产：从当前余额按后续流水回推，最后一个点与净资产完全一致 */
const series = computed(() => {
  const out = []
  const now = new Date()
  const curY = now.getFullYear()
  const curM = now.getMonth() + 1
  const maxM = state.year < curY ? 12 : state.year === curY ? curM : 0
  for (let m = 1; m <= maxM; m++) {
    const end = `${state.year}-${pad2(m)}-31`
    let a = 0
    let l = 0
    state.accounts.forEach((acc) => {
      let bal = Number(acc.balance || 0)
      allRows.value.forEach((b) => {
        if (b.account !== acc.name) return
        if (String(b.billDate || '') > end) bal -= Number(b.amount || 0)
      })
      if (acc.liability === 1) l += bal
      else a += bal
    })
    out.push({ m, a: round(a), l: round(l), n: round(a - l) })
  }
  return out
})

function round(v) {
  return Math.round(v * 100) / 100
}

function niceStep(v) {
  if (!v || !isFinite(v)) return 1
  const base = Math.pow(10, Math.floor(Math.log10(v)))
  const n = v / base
  const step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10
  return step * base
}

const chart = computed(() => {
  /* 画布按容器实际宽度铺满，高度固定；几何全部用像素单位，缩放时字号才不会变形 */
  const W = Math.max(260, boxW.value)
  const H = 186
  const left = 32
  const right = W - 4
  const top = 10
  const bottom = H - 22
  const vals = [0]
  series.value.forEach((d) => vals.push(d.a, d.n, -d.l))
  let max = Math.max(...vals)
  let min = Math.min(...vals)
  const step = niceStep((max - min) / 4)
  max = Math.ceil(max / step) * step
  min = Math.floor(min / step) * step
  if (max === min) max = min + step

  const ticks = []
  for (let v = max; v >= min - step * 0.001; v -= step) ticks.push(round(v))

  const cols = Math.max(1, series.value.length)
  const gap = (right - left) / cols
  const x = (i) => left + gap * (i + 0.5)
  const y = (v) => top + ((max - v) / (max - min)) * (bottom - top)
  const bw = Math.max(4, gap * 0.58)
  const pts = series.value.map((d, i) => ({ x: x(i), y: y(d.n) }))

  return {
    w: W,
    h: H,
    left,
    right,
    top,
    bottom,
    ticks,
    x,
    y,
    bw,
    pts,
    line: pts.map((p) => `${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ')
  }
})

/* 画布宽度跟着容器走：量一次 + ResizeObserver 持续同步 */
const chartEl = ref(null)
const boxW = ref(320)
let ro = null
onMounted(() => {
  const el = chartEl.value
  if (!el) return
  const sync = () => {
    const cs = getComputedStyle(el)
    const pad = parseFloat(cs.paddingLeft) + parseFloat(cs.paddingRight)
    const w = el.clientWidth - pad
    if (w > 0 && Math.abs(w - boxW.value) > 0.5) boxW.value = w
  }
  sync()
  ro = new ResizeObserver(sync)
  ro.observe(el)
})
onBeforeUnmount(() => {
  if (ro) ro.disconnect()
})

/* 左右划一下切两页 */
let startX = 0
function dragStart(e) {
  startX = e.clientX
}
function dragEnd(e) {
  if (!startX) return
  const dx = e.clientX - startX
  startX = 0
  if (Math.abs(dx) < 40) return
  slide.value = dx < 0 ? 1 : 0
}

function addNew() {
  state.acctEdit = null
  state.acctAddOpen = true
}

function edit(a) {
  openAccount(a.id)
}

function close() {
  closePage()
}
</script>



