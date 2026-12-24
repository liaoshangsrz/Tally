<template>
  <div class="mp stp-page" v-show="state.page === 'stat'">
    <div class="mp-top stp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>统计</h2>
      <button class="ledger-switch stp-switch" :class="{ open: state.bookSwitch }" @click="openBookSwitch()">
        {{ currentLedgerName }}
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
          <path d="M6 9l6 6 6-6" />
        </svg>
      </button>
    </div>

    <div class="mp-body stp-body" :class="{ swapping }">
      <div class="stp-seg">
        <button v-for="s in SEGS" :key="s.k" :class="{ on: seg === s.k }" @click="setSeg(s.k)">{{ s.label }}</button>
      </div>

      <div class="stp-mrow">
        <div class="stp-range">
          <button class="stp-nav" title="上一个周期" aria-label="上一个周期" @click="shift(-1)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15 6l-6 6 6 6" />
            </svg>
          </button>
          <div class="stp-mtxt">{{ periodText }}</div>
          <button class="stp-nav" title="下一个周期" aria-label="下一个周期" :disabled="!canNext" :class="{ dis: !canNext }" @click="shift(1)">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
        </div>

        <div class="stp-tabs">
          <button :class="{ on: tab === 'overview' }" @click="tab = 'overview'">总览</button>
          <button :class="{ on: tab === 'tag' }" @click="tab = 'tag'">标签</button>
        </div>
      </div>

      <div class="stp-skel" v-if="!ready" aria-label="统计加载中">
        <div class="stp-sk-kpi"><i></i><i></i><i></i></div>
        <div class="stp-sk-card"><b></b><span></span><span></span><span></span></div>
        <div class="stp-sk-card sm"><b></b><span></span><span></span></div>
      </div>

      <template v-else>
      <div class="stp-kpi">
        <div><span>支出</span><b class="pay" :class="sizeCls('¥' + sfmt(agg.pay))">{{ '¥' + sfmt(agg.pay) }}</b></div>
        <div><span>收入</span><b class="inc" :class="sizeCls('¥' + sfmt(agg.inc))">{{ '¥' + sfmt(agg.inc) }}</b></div>
        <div>
          <span>结余</span>
          <b class="bal" :class="sizeCls(balText)">{{ balText }}</b>
        </div>
      </div>

      <template v-if="tab === 'overview'">
      <!-- 分类构成 -->
      <section class="stp-card">
        <div class="stp-ch">
          <h3>{{ cat === 'pay' ? '支出分类构成' : '收入分类构成' }}</h3>
          <div class="mini" :class="'t-' + cat">
            <button :class="{ on: cat === 'pay' }" @click="cat = 'pay'">支出</button>
            <button :class="{ on: cat === 'inc' }" @click="cat = 'inc'">收入</button>
          </div>
        </div>

        <div class="stp-donut">
          <svg viewBox="0 0 200 200">
            <circle
              v-for="(s, i) in ringSegs"
              :key="i"
              cx="100"
              cy="100"
              r="70"
              fill="none"
              :stroke="s.color"
              stroke-width="30"
              :stroke-dasharray="`${s.dl} ${s.rest}`"
              :stroke-dashoffset="s.offset"
            />
            <circle v-if="!ringSegs.length" cx="100" cy="100" r="70" fill="none" style="stroke:var(--ring-track)" stroke-width="30" />
          </svg>
          <div class="lab">
            <span>{{ periodLab }}{{ cat === 'pay' ? '支出' : '收入' }}</span>
            <b :class="sizeCls('¥' + sfmt(catTotal))">{{ '¥' + sfmt(catTotal) }}</b>
          </div>
        </div>

        <div class="stp-cats">
          <button v-for="(c, i) in catRows" :key="c.name" type="button" class="stp-cat tap" @click="openCatSheet(c)">
            <span class="ic"><CatPic :src="`/icons/lv1_${c.icon}.webp`" :name="c.name" /></span>
            <span class="nm">{{ c.name }}<em>{{ c.pct.toFixed(2) }}%</em><i v-if="c.budget" class="stp-cbz" :class="{ over: c.v > c.budget }">预算 ¥{{ sfmt(c.budget) }}</i></span>
            <span class="amt">{{ '¥' + sfmt(c.v) }}</span>
            <span class="bar"><i :style="{ width: Math.max(3, c.pct).toFixed(1) + '%', background: PAL[i % PAL.length] }"></i></span>
            <span class="cnt">{{ c.cnt >= 99 ? '99+ 笔' : c.cnt + ' 笔' }}</span>
          </button>
          <div v-if="!catRows.length" class="stp-none">这个期间还没有记录</div>
        </div>
      </section>

      <!-- 趋势 -->
      <section class="stp-card stp-tcard" :class="'t-' + trend">
        <div class="stp-ch">
          <h3>{{ trendTitle }}</h3>
          <div class="mini3">
            <button :class="{ on: trend === 'pay' }" @click="trend = 'pay'">支出</button>
            <button :class="{ on: trend === 'inc' }" @click="trend = 'inc'">收入</button>
            <button :class="{ on: trend === 'bal' }" @click="trend = 'bal'">结余</button>
          </div>
        </div>

        <div class="stp-read">{{ readText }}</div>

        <div
          class="stp-chart"
          ref="chartEl"
          @pointerdown="onPress"
          @pointermove="onMove"
          @pointerup="onUp"
          @pointercancel="onUp"
          @pointerleave="onUp"
        >
          <svg :viewBox="`0 0 ${CW} ${CH}`" preserveAspectRatio="none">
            <template v-for="(s, i) in strips" :key="'s' + i">
              <rect
                v-if="!s.future"
                :x="s.x"
                :y="CPAD_T"
                :width="s.w"
                :height="CH - CPAD_T - CPAD_B"
                :rx="s.r"
                style="fill:var(--grid-fill)"
              />
              <line
                v-else
                :x1="s.x + s.w / 2"
                :x2="s.x + s.w / 2"
                :y1="CPAD_T"
                :y2="CH - CPAD_B"
                style="stroke:var(--grid-fill)"
                stroke-width="2"
                stroke-linecap="round"
                stroke-dasharray="3 5"
                vector-effect="non-scaling-stroke"
              />
            </template>
            <line v-for="(g, i) in yticks" :key="'g' + i" :x1="CPAD_L" :x2="CW" :y1="g.y" :y2="g.y"
              style="stroke:var(--grid)" stroke-width="1" vector-effect="non-scaling-stroke" />
            <line :x1="0" :x2="CW" :y1="zeroY" :y2="zeroY" style="stroke:var(--zero)" stroke-width="1"
              stroke-dasharray="4 5" vector-effect="non-scaling-stroke" />
            <line v-if="sel" :x1="sel.x" :x2="sel.x" :y1="CPAD_T" :y2="CH - CPAD_B"
              style="stroke:var(--sel-line)" stroke-width="1" stroke-dasharray="3 4" vector-effect="non-scaling-stroke" />
            <polyline :points="linePts" fill="none" :stroke="tone" stroke-width="2.4"
              stroke-linejoin="round" stroke-linecap="round" vector-effect="non-scaling-stroke" />
            <polyline v-if="futureLinePts" :points="futureLinePts" fill="none" :stroke="tone" stroke-width="2.2"
              stroke-linejoin="round" stroke-linecap="round" stroke-dasharray="5 5" opacity=".55"
              vector-effect="non-scaling-stroke" />
          </svg>
          <span v-if="sel" class="stp-dot" :style="{ left: sel.x + 'px', top: sel.y + 'px', borderColor: tone }"></span>
          <div v-for="(g, i) in yticks" :key="'t' + i" class="stp-ytick" :style="{ top: g.y + 'px' }">{{ g.t }}</div>
        </div>

        <div class="stp-xlab">
          <span v-for="a in axisMarks" :key="a.k" :style="{ left: a.p + '%' }">{{ a.t }}</span>
        </div>
      </section>

      <!-- 单笔排行 -->
      <section class="stp-card stp-trank" :class="'t-' + rankMode">
        <div class="stp-ch">
          <h3>{{ rankMode === 'pay' ? '单笔支出排行' : '单笔收入排行' }}</h3>
          <div class="mini" :class="'t-' + rankMode">
            <button :class="{ on: rankMode === 'pay' }" @click="rankMode = 'pay'">支出</button>
            <button :class="{ on: rankMode === 'inc' }" @click="rankMode = 'inc'">收入</button>
          </div>
        </div>
        <div class="stp-rank">
          <button v-for="(b, i) in rank" :key="b.id" type="button" class="stp-rk" @click="openDetail(b)">
            <span class="no" :class="{ top: i === 0, long: i >= 999 }">{{ i + 1 }}</span>
            <span class="ic"><CatPic :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" /></span>
            <span class="nm">
              <b>{{ b.catName }}</b>
              <em>{{ b.note }}</em>
            </span>
            <span class="amt">{{ '¥' + sfmt(Math.abs(Number(b.amount))) }}</span>
            <svg class="cv" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
          <div v-if="!rank.length" class="stp-none">{{ rankMode === 'pay' ? '暂无支出' : '暂无收入' }}</div>
        </div>
        <button v-if="rankAll.length > 3" class="stp-more" :class="{ up: rankOpen }" @click="rankOpen = !rankOpen">
          <span>{{ rankOpen ? '收起' : '全部 ' + rankAll.length + ' 笔' }}</span>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
            <path d="M6 9.5l6 6 6-6" />
          </svg>
        </button>
      </section>

      <!-- 账单汇总 -->
      <section class="stp-card">
        <div class="stp-ch"><h3>账单汇总</h3></div>
        <div class="stp-tb">
          <div class="stp-tr hd"><span>{{ useMonth ? '月份' : '日期' }}</span><span>支出</span><span>收入</span><span>结余</span></div>
          <div class="stp-tr sum">
            <span>总计</span>
            <span class="p">{{ '¥' + sfmt(agg.pay) }}</span>
            <span class="i">{{ '¥' + sfmt(agg.inc) }}</span>
            <span class="b">{{ balText }}</span>
          </div>
          <div class="stp-tr sum alt">
            <span>日均<small class="stp-avg-tt">按自然日</small></span>
            <span class="p">{{ '¥' + sfmt(avgPay) }}</span>
            <span class="i">{{ '¥' + sfmt(avgInc) }}</span>
            <span class="b">{{ avgInc - avgPay < 0 ? '-' : '' }}{{ '¥' + sfmt(Math.abs(avgInc - avgPay)) }}</span>
          </div>
          <div v-for="(r, i) in tableRows" :key="r.key" class="stp-tr" :class="{ alt: i % 2 === 1 }">
            <span>{{ r.label }}</span>
            <span class="p">{{ '¥' + sfmt(r.p) }}</span>
            <span class="i">{{ '¥' + sfmt(r.i) }}</span>
            <span class="b">{{ r.net < 0 ? '-' : '' }}{{ '¥' + sfmt(Math.abs(r.net)) }}</span>
          </div>
        </div>
      </section>
      </template>

      <template v-else>
        <!-- 标签构成 -->
        <section class="stp-card">
          <div class="stp-ch">
            <h3>标签构成</h3>
            <div class="mini" :class="'t-' + tagCat">
              <button :class="{ on: tagCat === 'pay' }" @click="tagCat = 'pay'">支出</button>
              <button :class="{ on: tagCat === 'inc' }" @click="tagCat = 'inc'">收入</button>
            </div>
          </div>

          <div class="stp-donut">
            <svg viewBox="0 0 200 200">
              <circle
                v-for="(s, i) in tagRing"
                :key="i"
                cx="100"
                cy="100"
                r="70"
                fill="none"
                :stroke="s.color"
                stroke-width="30"
                :stroke-dasharray="`${s.dl} ${s.rest}`"
                :stroke-dashoffset="s.offset"
              />
              <circle v-if="!tagRing.length" cx="100" cy="100" r="70" fill="none" style="stroke:var(--ring-track)" stroke-width="30" />
            </svg>
            <div class="lab">
              <span>{{ periodLab }}{{ tagCat === 'pay' ? '支出' : '收入' }}</span>
              <b :class="sizeCls('¥' + sfmt(tagTotal))">{{ '¥' + sfmt(tagTotal) }}</b>
            </div>
          </div>

          <div class="stp-cats">
            <div v-for="c in tagRows" :key="c.name" class="stp-cat stp-tcat">
              <div class="ic"><i class="tdot" :style="{ background: c.color }"></i></div>
              <div class="nm" :class="{ none: c.none }">{{ c.name }}<em>{{ c.pct.toFixed(2) }}%</em></div>
              <div class="amt">{{ '¥' + sfmt(c.v) }}</div>
              <div class="bar"><i :style="{ width: Math.max(3, c.pct).toFixed(1) + '%', background: c.color }"></i></div>
              <div class="cnt">{{ c.cnt >= 99 ? '99+ 笔' : c.cnt + ' 笔' }}</div>
            </div>
            <div v-if="!tagRows.length" class="stp-none">这个期间还没有记录</div>
          </div>
        </section>

        <!-- 标签明细 -->
        <section class="stp-card">
          <div class="stp-ch"><h3>标签明细</h3></div>
          <div class="stp-tb stp-tgtb">
            <div class="stp-tr hd"><span>标签</span><span>笔数</span><span>支出</span><span>收入</span></div>
            <div v-for="(r, i) in tagTable" :key="r.name" class="stp-tr" :class="{ alt: i % 2 === 1 }">
              <span><i class="tdot" :style="{ background: r.color }"></i><b>{{ r.name }}</b></span>
              <span class="n">{{ r.cnt }}</span>
              <span class="p">{{ '¥' + sfmt(r.p) }}</span>
              <span class="i">{{ '¥' + sfmt(r.i) }}</span>
            </div>
            <div v-if="!tagTable.length" class="stp-none">这个期间还没有记录</div>
          </div>
        </section>
      </template>
      </template>
    </div>

    <!-- 分类明细弹层：移动端贴底，桌面端居中浮起小卡片 -->
    <div v-if="catSheet" class="stp-cwrap" @click.self="closeCatSheet">
      <section class="stp-csheet" role="dialog" aria-modal="true" :aria-label="catSheet.name + '明细'">
        <div class="stp-ctop">
          <span class="stp-cico"><CatPic :src="`/icons/lv1_${catSheet.icon}.webp`" :name="catSheet.name" /></span>
          <div class="stp-ctit">
            <b>{{ catSheet.name }}</b>
            <span>{{ periodText }} · {{ catSheet.cnt }} 笔</span>
          </div>
          <button type="button" class="stp-cx" title="关闭" aria-label="关闭" @click="closeCatSheet">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round">
              <path d="M6 6l12 12M18 6L6 18" />
            </svg>
          </button>
        </div>

        <div class="stp-csum">
          <div>
            <span>{{ catSheet.type === 'pay' ? '支出合计' : '收入合计' }}</span>
            <b :class="catSheet.type === 'pay' ? 'pay' : 'inc'">{{ '¥' + sfmt(catSheet.v) }}</b>
          </div>
          <div v-if="catSheet.budget">
            <span>预算</span>
            <b>{{ '¥' + sfmt(catSheet.budget) }}</b>
          </div>
        </div>

        <div class="stp-clist">
          <button v-for="b in catSheetRows" :key="b.id" type="button" class="stp-crow" @click="openDetail(b)">
            <span class="stp-crow-ic"><CatPic :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" /></span>
            <span class="stp-crow-main">
              <span class="stp-crow-t">
                <b>{{ b.subName || b.catName || '未分类' }}</b>
                <em :class="{ in: b.amount > 0 }">{{ '¥' + sfmt(Math.abs(Number(b.amount))) }}</em>
              </span>
              <span class="stp-crow-s">{{ rowMeta(b) }}</span>
            </span>
            <svg class="stp-crow-cv" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
          <div v-if="!catSheetRows.length" class="stp-none">这个分类下没有条目</div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { state, currentLedgerName, openBookSwitch, closePage, loadTags, openDetail } from '../store/ledger'
import { pad2, todayStr } from '../utils/format'
import { tagList } from '../utils/tags'
import api from '../api'
import { tone as themeTone } from '../store/theme'

const dark = computed(() => themeTone.value === 'dark')

const SEGS = [
  { k: 'week', label: '周' },
  { k: 'month', label: '月' },
  { k: 'year', label: '年' }
]
const PAL_PAY = ['#2f5be0', '#4a7df6', '#7ba1f9', '#a6c0fb', '#c8d8fd', '#dcdfe7']
const PAL_INC = ['#ff8a1f', '#ffa751', '#ffbf7d', '#ffd6a8', '#ffe8cd', '#efe4d8']
/* 深色下同一套色阶要重排：亮端压暗一档、尾档换成中性灰，黑色底上才不刺眼 */
const PAL_PAY_D = ['#4c7dff', '#6a90f0', '#86a8f5', '#a2bcf7', '#b9cdf2', '#4a4a4e']
const PAL_INC_D = ['#ff9f43', '#f0a45c', '#d99a6a', '#c09a86', '#a89690', '#4a4a4e']
const PLAB = { week: '本周', month: '本月', year: '本年' }
const C = 2 * Math.PI * 70

const seg = ref('month')
const anchor = ref(todayStr())
const cat = ref('pay')
const trend = ref('pay')
const rankMode = ref('pay')
const rankOpen = ref(false)
const tab = ref('overview')
const tagCat = ref('pay')
const list = ref([])
const swapping = ref(false)
const ready = ref(false)
const catSheet = ref(null)

const pd = (s) => new Date(String(s).replace(/-/g, '/'))
const dstr = (d) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`
const dimOf = (y, m) => new Date(y, m + 1, 0).getDate()

/** 原型 sfmt：千分位两位小数，不带正负号 */
function sfmt(n) {
  return (Math.round(Math.abs(Number(n || 0)) * 100) / 100)
    .toFixed(2)
    .replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

/** KPI 数字过长时降字号，原型靠 md/sm 两个类 */
function sizeCls(txt) {
  const n = String(txt).length
  return { md: n > 8 && n <= 10, sm: n > 10 }
}

const range = computed(() => {
  const d = pd(anchor.value)
  if (seg.value === 'week') {
    const wd = (d.getDay() + 6) % 7
    const st = new Date(d.getFullYear(), d.getMonth(), d.getDate() - wd)
    const en = new Date(st.getFullYear(), st.getMonth(), st.getDate() + 6)
    return { s: dstr(st), e: dstr(en), kind: 'week' }
  }
  if (seg.value === 'month') {
    const st = new Date(d.getFullYear(), d.getMonth(), 1)
    const en = new Date(d.getFullYear(), d.getMonth(), dimOf(d.getFullYear(), d.getMonth()))
    return { s: dstr(st), e: dstr(en), kind: 'month' }
  }
  return { s: `${d.getFullYear()}-01-01`, e: `${d.getFullYear()}-12-31`, kind: 'year' }
})

const periodText = computed(() => {
  const a = pd(range.value.s)
  const b = pd(range.value.e)
  if (range.value.kind === 'month') return `${a.getFullYear()}年${a.getMonth() + 1}月`
  if (range.value.kind === 'year') return `${a.getFullYear()}年`
  const head = `${a.getFullYear()}.${a.getMonth() + 1}.${a.getDate()} – `
  const yearPart = a.getFullYear() !== b.getFullYear() ? `${b.getFullYear()}.` : ''
  return `${head}${yearPart}${b.getMonth() + 1}.${b.getDate()}`
})

const isNowPeriod = computed(() => todayStr() >= range.value.s && todayStr() <= range.value.e)
const periodLab = computed(() => (isNowPeriod.value ? PLAB[range.value.kind] : ({ week: '该周', month: '该月', year: '该年' })[range.value.kind]))

/** 自然日数：当前周期只算到今天，历史周期算完整周期 */
const naturalDays = computed(() => {
  const s = pd(range.value.s)
  const e = pd(range.value.e)
  const t = pd(todayStr())
  const end = t < e ? t : e
  if (end < s) return 0
  return Math.round((end - s) / 86400000) + 1
})

const canNext = computed(() => {
  const d = pd(anchor.value)
  let nextStart
  if (seg.value === 'week') {
    const wd = (d.getDay() + 6) % 7
    nextStart = new Date(d.getFullYear(), d.getMonth(), d.getDate() - wd + 7)
  } else if (seg.value === 'month') {
    nextStart = new Date(d.getFullYear(), d.getMonth() + 1, 1)
  } else {
    nextStart = new Date(d.getFullYear() + 1, 0, 1)
  }
  return dstr(nextStart) <= todayStr()
})

watch(
  () => state.page === 'stat',
  (v) => {
    if (!v) return
    seg.value = 'month'
    anchor.value = `${state.year}-${pad2(state.month)}-01`
    cat.value = 'pay'
    trend.value = 'pay'
    tab.value = 'overview'
    tagCat.value = 'pay'
    catSheet.value = null
    loadTags().catch(() => {})
    load()
  }
)

/* 本页内切账本：页面不卸载，就地换这一段数据，给一点淡出来做软着陆 */
watch(() => state.currentLedger, async () => {
  if (state.page !== 'stat') return
  catSheet.value = null
  swapping.value = true
  const t0 = performance.now()
  await load()
  const rest = 240 - (performance.now() - t0)
  if (rest > 0) await new Promise((r) => setTimeout(r, rest))
  swapping.value = false
})

watch(rankMode, () => {
  rankOpen.value = false
})

watch([seg, anchor], () => {
  rankOpen.value = false
  catSheet.value = null
  if (state.page === 'stat') load()
})
watch([tab, cat], () => {
  catSheet.value = null
})

async function load() {
  const { s, e } = range.value
  ready.value = false
  try {
    list.value = (await api.range(s, e)) || []
  } catch (err) {
    list.value = state.bills.filter((b) => b.billDate >= s && b.billDate <= e)
  } finally {
    ready.value = true
  }
}

const agg = computed(() => {
  let pay = 0
  let inc = 0
  const cp = {}
  const cpc = {}
  const icon = {}
  const ci = {}
  const cic = {}
  const days = {}
  const months = {}
  const dcnt = {}

  list.value.forEach((b) => {
    const v = Number(b.amount) || 0
    const mk = b.billDate.slice(0, 7)
    if (!days[b.billDate]) days[b.billDate] = { p: 0, i: 0 }
    if (!months[mk]) months[mk] = { p: 0, i: 0 }
    const nm = b.catName || '其他'
    if (v < 0) {
      const a = -v
      pay += a
      cp[nm] = (cp[nm] || 0) + a
      cpc[nm] = (cpc[nm] || 0) + 1
      icon[nm] = b.catKey || 'qita_zhichu'
      days[b.billDate].p += a
      months[mk].p += a
    } else if (v > 0) {
      inc += v
      ci[nm] = (ci[nm] || 0) + v
      cic[nm] = (cic[nm] || 0) + 1
      icon[nm] = b.catKey || 'qita_shouru'
      days[b.billDate].i += v
      months[mk].i += v
    }
    dcnt[b.billDate] = 1
  })

  return { pay, inc, net: inc - pay, cp, cpc, icon, ci, cic, days, months, dcnt: Object.keys(dcnt).length }
})

const balText = computed(() => (agg.value.net < 0 ? '-' : '') + '¥' + sfmt(agg.value.net))

const catTotal = computed(() => (cat.value === 'pay' ? agg.value.pay : agg.value.inc))
const PAL = computed(() => {
  const d = dark.value
  if (cat.value === 'pay') return d ? PAL_PAY_D : PAL_PAY
  return d ? PAL_INC_D : PAL_INC
})

/** 分类预算对照：只有「看本月支出」时口径才和预算页一致，其它区间不给对照 */
const budgetMap = computed(() => {
  const map = {}
  if (cat.value !== 'pay' || range.value.kind !== 'month') return map
  const d = pd(range.value.s)
  if (d.getFullYear() !== state.year || d.getMonth() + 1 !== state.month) return map
  ;(state.budgetInfo?.cats || []).forEach((c) => {
    if (Number(c.budget) > 0) map[c.catKey] = Number(c.budget)
  })
  return map
})

/** 一级分类最多 5 项，剩下合并成「其他」 */
const catRows = computed(() => {
  const src = cat.value === 'pay' ? agg.value.cp : agg.value.ci
  const cnt = cat.value === 'pay' ? agg.value.cpc : agg.value.cic
  const total = catTotal.value
  let arr = Object.keys(src)
    .map((k) => ({ name: k, v: src[k] }))
    .sort((a, b) => b.v - a.v)

  if (arr.length > 5) {
    const rest = arr.slice(5)
    const rs = rest.reduce((s, x) => s + x.v, 0)
    const rc = rest.reduce((s, x) => s + (cnt[x.name] || 0), 0)
    arr = arr.slice(0, 5).concat([{ name: '其他', v: rs, cnt: rc, icon: 'qita_zhichu', names: rest.map((x) => x.name) }])
  }

  return arr.map((x) => {
    const key = x.icon || agg.value.icon[x.name] || 'qita_zhichu'
    return {
      name: x.name,
      names: x.names || [x.name],
      key,
      v: x.v,
      cnt: x.cnt !== undefined ? x.cnt : cnt[x.name] || 0,
      icon: key,
      budget: budgetMap.value[key] || 0,
      pct: total ? (x.v / total) * 100 : 0
    }
  })
})

const ringSegs = computed(() => {
  const total = catTotal.value
  const gap = catRows.value.length > 1 ? 2.4 : 0
  const pal = PAL.value
  let off = 0
  return catRows.value.map((c, i) => {
    const len = total ? (C * c.v) / total : 0
    const dl = Math.max(0.4, len - gap)
    const seg2 = { color: pal[i % pal.length], dl: dl.toFixed(2), rest: (C - dl).toFixed(2), offset: (-off).toFixed(2) }
    off += len
    return seg2
  })
})

/* ===== 标签视图：按账单上的 tag 聚合，无标签统一归到空 key ===== */
const TAG_NONE = '未设标签'
const TAG_FALLBACK = ['#3B6EF5', '#F0A93B', '#7B6CF6', '#E5687A', '#34B37E', '#8E9AAB']

const noneColor = computed(() => (dark.value ? '#5c6068' : '#d8dce4'))

const tagColorMap = computed(() => {
  const m = {}
  ;(state.tags || []).forEach((t) => {
    m[t.name] = t.color
  })
  return m
})

function tagColor(key, i) {
  if (!key) return noneColor.value
  return tagColorMap.value[key] || TAG_FALLBACK[i % TAG_FALLBACK.length]
}

const tagAgg = computed(() => {
  const pay = {}
  const inc = {}
  const pc = {}
  const ic = {}
  const total = {}
  list.value.forEach((b) => {
    const v = Number(b.amount) || 0
    const tags = tagList(b.tag)
    const keys = tags.length ? tags : ['']
    keys.forEach((k) => {
      total[k] = (total[k] || 0) + 1
      if (v < 0) {
        pay[k] = (pay[k] || 0) - v
        pc[k] = (pc[k] || 0) + 1
      } else if (v > 0) {
        inc[k] = (inc[k] || 0) + v
        ic[k] = (ic[k] || 0) + 1
      }
    })
  })
  return { pay, inc, pc, ic, total }
})

const tagTotal = computed(() => (tagCat.value === 'pay' ? agg.value.pay : agg.value.inc))

/** 金额降序；未设标签固定垫底 */
const tagRows = computed(() => {
  const d = tagAgg.value
  const src = tagCat.value === 'pay' ? d.pay : d.inc
  const cnt = tagCat.value === 'pay' ? d.pc : d.ic
  const total = tagTotal.value
  const keys = Object.keys(src)
  const named = keys.filter((k) => k).sort((a, b) => src[b] - src[a])
  const rest = keys.filter((k) => !k)
  return named.concat(rest).map((k, i) => ({
    name: k || TAG_NONE,
    none: !k,
    v: src[k],
    cnt: cnt[k] || 0,
    color: tagColor(k, i),
    pct: total ? (src[k] / total) * 100 : 0
  }))
})

const tagRing = computed(() => {
  const total = tagTotal.value
  const rows = tagRows.value
  const gap = rows.length > 1 ? 2.4 : 0
  let off = 0
  return rows.map((r) => {
    const len = total ? (C * r.v) / total : 0
    const dl = Math.max(0.4, len - gap)
    const seg2 = { color: r.color, dl: dl.toFixed(2), rest: (C - dl).toFixed(2), offset: (-off).toFixed(2) }
    off += len
    return seg2
  })
})

const tagTable = computed(() => {
  const d = tagAgg.value
  const keys = [...new Set([...Object.keys(d.pay), ...Object.keys(d.inc)])]
  const named = keys.filter((k) => k).sort((a, b) => (d.pay[b] || 0) + (d.inc[b] || 0) - ((d.pay[a] || 0) + (d.inc[a] || 0)))
  const rest = keys.filter((k) => !k)
  return named.concat(rest).map((k, i) => ({
    name: k || TAG_NONE,
    cnt: d.total[k] || 0,
    p: d.pay[k] || 0,
    i: d.inc[k] || 0,
    color: tagColor(k, i)
  }))
})

/** 跨度超过一季度就按月聚合，否则按天 */
const useMonth = computed(() => range.value.kind === 'year')

const buckets = computed(() => {
  const d = agg.value
  const pick = (o) => (trend.value === 'pay' ? o.p : trend.value === 'inc' ? o.i : o.i - o.p)
  const out = []
  const today = todayStr()
  const thisMonth = today.slice(0, 7)
  if (useMonth.value) {
    const a = pd(range.value.s)
    const b = pd(range.value.e)
    const spanYear = a.getFullYear() !== b.getFullYear()
    let cur = new Date(a.getFullYear(), a.getMonth(), 1)
    while (cur <= b) {
      const mk = `${cur.getFullYear()}-${pad2(cur.getMonth() + 1)}`
      const lb = (spanYear ? String(cur.getFullYear()).slice(2) + '/' : '') + (cur.getMonth() + 1) + '月'
      out.push({ key: mk, l: lb, v: pick(d.months[mk] || { p: 0, i: 0 }), has: !!d.months[mk], future: mk > thisMonth })
      cur = new Date(cur.getFullYear(), cur.getMonth() + 1, 1)
    }
    return out
  }
  let dd = pd(range.value.s)
  const ee = pd(range.value.e)
  while (dd <= ee) {
    const k = dstr(dd)
    out.push({ key: k, l: `${dd.getMonth() + 1}/${dd.getDate()}`, v: pick(d.days[k] || { p: 0, i: 0 }), has: !!d.days[k], future: k > today })
    dd = new Date(dd.getFullYear(), dd.getMonth(), dd.getDate() + 1)
  }
  return out
})

/* ===== 折线趋势图：竖条底纹 + 零基准线 + 纵轴刻度 + 可拖动的读数胶囊 ===== */
const CW = ref(300)
const CH = ref(132)
const CPAD_T = 26
const CPAD_B = 12
const CPAD_L = 36
const PX = 3

const chartEl = ref(null)
const selIdx = ref(0)
let dragging = false
let ro = null

function bindChart() {
  ro?.disconnect()
  ro = null
  const el = chartEl.value
  if (!el) return
  const sync = () => {
    CW.value = el.clientWidth || 300
    CH.value = el.clientHeight || 132
  }
  sync()
  ro = new ResizeObserver(sync)
  ro.observe(el)
}

onMounted(bindChart)

/* 趋势图在总览里用 v-if 切换，切回来是新的节点，要重新挂观察器 */
watch([tab, ready], ([v, r]) => {
  if (v === 'overview' && r) nextTick(bindChart)
})

onBeforeUnmount(() => {
  ro?.disconnect()
  ro = null
})

const tone = computed(() => {
  const d = dark.value
  if (trend.value === 'pay') return d ? '#4c7dff' : '#3b6ef5'
  if (trend.value === 'inc') return d ? '#ff9f43' : '#ff8a1f'
  return d ? '#30d158' : '#1f9d63'
})

const sc = computed(() => {
  const bs = buckets.value
  const n = Math.max(1, bs.length)
  const vals = bs.map((b) => Number(b.v) || 0)
  let mx = Math.max(0, ...vals)
  let mn = Math.min(0, ...vals)
  if (mx === mn) {
    mx = 1
    mn = -1
  }
  const span = mx - mn
  const y = (v) => CPAD_T + ((mx - v) / span) * (CH.value - CPAD_T - CPAD_B)
  /* 每个点压在自己那根竖条的轴心：留出左边刻度位，剩下的宽度按 n 等分 */
  const inner = Math.max(1, CW.value - CPAD_L - PX)
  const band = inner / n
  const x = (i) => CPAD_L + (i + 0.5) * band
  return { n, y, x, band, top: mx, bot: mn }
})

const zeroY = computed(() => sc.value.y(0))

const strips = computed(() => {
  const s = sc.value
  const w = Math.max(3, s.band * 0.5)
  return buckets.value.map((b, i) => ({ x: s.x(i) - w / 2, w, r: Math.min(3, w / 2), future: !!b.future }))
})

/** 纵轴刻度：底、中、顶三条，数值太长就压成 k / 万 */
function tickText(v) {
  const a = Math.abs(v)
  const sign = v < 0 ? '-' : ''
  if (a < 0.005) return '0'
  if (a >= 10000) return sign + (a / 10000).toFixed(1).replace(/\.0$/, '') + '万'
  return sign + String(Math.round(a))
}

/** 刻度步长取 1 / 2 / 2.5 / 5 这类整数倍，避免出现 109 这种读数 */
function niceStep(v) {
  if (!(v > 0)) return 1
  const p = Math.pow(10, Math.floor(Math.log10(v)))
  const n = v / p
  const m = n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10
  return m * p
}

const yticks = computed(() => {
  const s = sc.value
  const step = niceStep((s.top - s.bot) / 4)
  const first = Math.ceil(s.bot / step - 1e-9) * step
  const out = []
  for (let i = 0; i < 8; i++) {
    const v = first + i * step
    if (v > s.top + step * 1e-6) break
    out.push({ y: s.y(v), t: tickText(v) })
  }
  return out
})

const axisMarks = computed(() => {
  const bs = buckets.value
  if (!bs.length) return []
  const idxs = [0, Math.round(bs.length * 0.25), Math.round(bs.length * 0.5), Math.round(bs.length * 0.75), bs.length - 1]
  const seen = {}
  const out = []
  idxs.forEach((i) => {
    if (seen[i] || !bs[i]) return
    seen[i] = 1
    out.push({ k: i, t: bs[i].l, p: (sc.value.x(i) / CW.value) * 100 })
  })
  return out
})

const splitIdx = computed(() => {
  let last = -1
  buckets.value.forEach((b, i) => { if (!b.future) last = i })
  return last
})

function ptStr(from, to) {
  const s = sc.value
  return buckets.value
    .slice(from, to)
    .map((b, j) => `${s.x(from + j).toFixed(1)},${s.y(b.v).toFixed(1)}`)
    .join(' ')
}

const linePts = computed(() => ptStr(0, splitIdx.value + 1))

const futureLinePts = computed(() => {
  const last = splitIdx.value
  const n = buckets.value.length
  if (last < 0 || last >= n - 1) return ''
  return ptStr(last, n)
})

const cum = computed(() => {
  let s = 0
  return buckets.value.map((b) => (s += Number(b.v) || 0))
})

const sel = computed(() => {
  const b = buckets.value[selIdx.value]
  if (!b) return null
  return { x: sc.value.x(selIdx.value), y: sc.value.y(b.v), b }
})

/** 默认选中今天；今天没这个数值就选最近一个有数值的那天 */
function defaultIdx() {
  const bs = buckets.value
  if (!bs.length) return 0
  const nz = (b) => Math.abs(Number(b.v) || 0) > 0.005
  const i = bs.findIndex((b) => b.key === todayStr() && nz(b))
  if (i >= 0) return i
  for (let k = bs.length - 1; k >= 0; k--) if (nz(bs[k])) return k
  for (let k = bs.length - 1; k >= 0; k--) if (bs[k].has) return k
  return bs.length - 1
}

watch(buckets, () => {
  selIdx.value = defaultIdx()
}, { immediate: true })

function pick(e) {
  const el = chartEl.value
  const n = buckets.value.length
  if (!el || !n) return
  const r = el.getBoundingClientRect()
  if (!r.width) return
  /* clientX 先换算到 viewBox 坐标，再扣掉左侧刻度留白，和 sc.x 共用同一套轴心 */
  const sx = ((e.clientX - r.left) / r.width) * CW.value
  const idx = Math.floor((sx - CPAD_L) / Math.max(0.001, sc.value.band))
  selIdx.value = Math.min(n - 1, Math.max(0, idx))
}

function onPress(e) {
  dragging = true
  pick(e)
  chartEl.value?.setPointerCapture?.(e.pointerId)
}
function onMove(e) {
  if (dragging) pick(e)
}
function onUp() {
  dragging = false
}

function money2(n) {
  const v = Number(n) || 0
  return (v < 0 ? '-' : '') + '¥' + sfmt(v)
}

const readText = computed(() => {
  const b = buckets.value[selIdx.value]
  if (!b) return '这个期间还没有记录'
  const w = trend.value === 'pay' ? '支出' : trend.value === 'inc' ? '收入' : '结余'
  return `${b.l} ${w} ${money2(b.v)}，累计${w} ${money2(cum.value[selIdx.value] || 0)}`
})

/** 趋势卡标题跟着支出/收入/结余走，年视图是按月聚合 */
const trendTitle = computed(() => {
  const span = useMonth.value ? '每月' : '每日'
  const what = trend.value === 'pay' ? '支出' : trend.value === 'inc' ? '收入' : '结余'
  return `${span}${what}趋势`
})

const rankAll = computed(() =>
  list.value
    .filter((b) => (rankMode.value === 'pay' ? Number(b.amount) < 0 : Number(b.amount) > 0))
    .slice()
    .sort((a, b) => Math.abs(b.amount) - Math.abs(a.amount))
)

/** 默认只看前三，点卡片底部的箭头展开全部 */
const rank = computed(() => (rankOpen.value ? rankAll.value : rankAll.value.slice(0, 3)))

const avgPay = computed(() => (naturalDays.value ? Math.round((agg.value.pay * 100) / naturalDays.value) / 100 : 0))
const avgInc = computed(() => (naturalDays.value ? Math.round((agg.value.inc * 100) / naturalDays.value) / 100 : 0))

const tableRows = computed(() => {
  const d = agg.value
  const um = useMonth.value
  let keys = um ? Object.keys(d.months) : Object.keys(d.days)
  keys.sort().reverse()
  keys = keys.slice(0, um ? 12 : 8)
  return keys.map((k) => {
    const o = um ? d.months[k] : d.days[k]
    return {
      key: k,
      label: um ? `${Number(k.slice(5, 7))}月` : `${Number(k.slice(5, 7))}.${Number(k.slice(8, 10))}`,
      p: o.p,
      i: o.i,
      net: o.i - o.p
    }
  })
})

function openCatSheet(c) {
  catSheet.value = { ...c, type: cat.value }
}

function closeCatSheet() {
  catSheet.value = null
}

const catSheetRows = computed(() => {
  const c = catSheet.value
  if (!c) return []
  const isPay = c.type === 'pay'
  return list.value
    .filter((b) => {
      const v = Number(b.amount) || 0
      if (isPay ? v >= 0 : v <= 0) return false
      return c.names.includes(b.catName || '其他')
    })
    .slice()
    .sort((a, b) =>
      String(b.billDate || '').localeCompare(String(a.billDate || '')) ||
      String(b.billTime || '').localeCompare(String(a.billTime || '')) ||
      Number(b.id || 0) - Number(a.id || 0)
    )
})

function rowMeta(b) {
  const parts = []
  if (b.note) parts.push(b.note)
  if (b.account) parts.push(b.account)
  const d = String(b.billDate || '').slice(5).replace('-', '.')
  const t = String(b.billTime || '').slice(0, 5)
  parts.push((d + ' ' + t).trim())
  return parts.join(' · ')
}

function setSeg(k) {
  seg.value = k
  anchor.value = todayStr()
}

function shift(n) {
  if (n > 0 && !canNext.value) return
  const d = pd(anchor.value)
  if (seg.value === 'week') {
    d.setDate(d.getDate() + 7 * n)
  } else if (seg.value === 'month') {
    const day = d.getDate()
    d.setDate(1)
    d.setMonth(d.getMonth() + n)
    d.setDate(Math.min(day, dimOf(d.getFullYear(), d.getMonth())))
  } else {
    d.setFullYear(d.getFullYear() + n)
  }
  anchor.value = dstr(d)
}

function close() {
  closePage()
}
</script>


<style>
.stp-nav.dis{opacity:.3;pointer-events:none;}
.stp-avg-tt{display:block;margin-top:2px;font-size:9.5px;font-weight:400;color:var(--g3);white-space:nowrap;}
</style>
