<template>
  <div class="mp" v-show="state.page === 'bud'">
    <div class="mp-top bgtop">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>预算管理</h2>

      <!-- 账本切换：跟首页右上角同一个按钮、同一个弹层 -->
      <button class="ledger-switch bg-switch" :class="{ open: state.bookSwitch }" @click="openBookSwitch()">
        {{ currentLedgerName }}
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
          <path d="M6 9l6 6 6-6" />
        </svg>
      </button>
    </div>

    <div class="mp-body">
      <div class="bg-wrap" :class="{ swapping }">
        <!-- 本月预算 -->
        <section class="bg-card">
          <header class="bg-head">
            <div class="bg-month">
              <button class="bg-arrow" aria-label="上个月" @click="shiftMonth(-1)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M15 6l-6 6 6 6" /></svg>
              </button>
              <b>{{ state.year }}年{{ state.month }}月</b>
              <button class="bg-arrow" aria-label="下个月" :disabled="!canNextMonth" @click="shiftMonth(1)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
              </button>
            </div>
            <button class="bg-dm-btn bg-month-edit" @click="openMonthEdit">修改月预算</button>
          </header>

          <div class="bg-label">{{ data.left < 0 ? '本月已超支' : '月预算剩余' }}</div>
          <div class="bg-amount">
            <b :class="{ over: data.left < 0 }"><Amt :v="data.left" /></b>
          </div>

          <div class="bg-track"><i :style="{ width: Math.min(100, data.pct || 0) + '%' }"></i></div>

          <div class="bg-figures">
            <span>已用 <b>¥{{ fmt(data.spent || 0) }}</b></span>
            <span class="bg-budget">
              <i>/</i>
              <button class="bg-budline" @click="openMonthEdit">¥{{ fmt(data.budget || 0) }}</button>
            </span>
          </div>

          <div class="bg-div"></div>

          <div class="bg-sub">
            <span>已分类预算 <b>¥{{ fmt(data.classified || 0) }}</b></span>
            <button class="bg-add" @click="addCat">+ 分类预算</button>
          </div>

          <div class="bg-cats" ref="catsEl">
            <div v-for="c in paidCats" :key="c.catKey" class="bg-row">
              <span class="bg-ic">
                <CatPic :src="`/icons/lv1_${c.catKey}.webp`" :name="c.catName" />
              </span>
              <span class="bg-main">
                <b class="bg-name">{{ c.catName }}</b>
                <span class="bg-used">已用 ¥{{ fmt(c.used) }}</span>
              </span>

              <span class="bg-right">
                <button
                  class="bg-bud"
                  :class="{ zero: !c.budget, over: c.budget > 0 && c.used > c.budget }"
                  @click="openCatEdit(c)"
                >
                  {{ c.budget ? '¥' + fmt(c.budget) : '未设' }}
                </button>
              </span>
            </div>

            <!-- 未分类预算：兜底额度，没单独设预算的分类都花这里，明细也收在同一张卡里 -->
            <div class="bg-unset">
              <div class="bg-unset-head">
                <span class="bg-ic unset"><i>···</i></span>
                <span class="bg-main">
                  <b class="bg-name">未分类预算</b>
                  <span class="bg-used">已用 ¥{{ fmt(data.unclassifiedUsed || 0) }}</span>
                </span>
                <span class="bg-right">
                  <b class="bg-bud soft">¥{{ fmt(data.unclassifiedBudget || 0) }}</b>
                </span>
              </div>

              <template v-if="restCats.length">
                <button class="bg-more" @click="showRest = !showRest">
                  {{ showRest ? '收起未设预算的分类' : `还有 ${restCats.length} 个分类未设预算` }}
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" :class="{ up: showRest }">
                    <path d="M7 10l5 5 5-5" />
                  </svg>
                </button>

                <div v-if="showRest" class="bg-rest">
                  <div v-for="c in restCats" :key="c.catKey" class="bg-row sub">
                    <span class="bg-ic">
                      <CatPic :src="`/icons/lv1_${c.catKey}.webp`" :name="c.catName" />
                    </span>
                    <span class="bg-main">
                      <b class="bg-name">{{ c.catName }}</b>
                      <span class="bg-used">已用 ¥{{ fmt(c.used) }}</span>
                    </span>
                    <span class="bg-right">
                      <button class="bg-bud zero" @click="openCatEdit(c)">未设</button>
                    </span>
                  </div>
                </div>
              </template>
            </div>
          </div>
        </section>

        <!-- 年度预算总览：上方当月每日预算，下方全年 12 个月预算 -->
        <section class="bg-card bg-yearcard">
          <div class="bg-title-row">
            <h3 class="bg-title">预算日历</h3>
            <button class="bg-dm-btn" @click="openDailyMgr">日预算管理</button>
          </div>
          <div class="bg-subtitle">{{ state.month }}月</div>
          <div class="bg-days">
            <div
              v-for="d in dayCards"
              :key="d.n"
              class="bg-daycard"
              :class="{ over: d.over, empty: !d.spent }"
            >
              <i class="bg-mfill" :style="{ width: fillOf(d.spent, d.quota) + '%' }"></i>
              <b class="bg-mname">{{ d.n }}日</b>
              <span class="bg-mnums">
                <b class="bg-mspent" :class="{ over: d.over }">{{ d.spent > 0 ? '-¥' + fmt(d.spent) : '¥0.00' }}</b>
                <small>{{ d.quota > 0 ? '¥' + fmt(d.quota) : '未设预算' }}</small>
              </span>
            </div>
          </div>

          <div class="bg-months-wrap">
            <div class="bg-subtitle">{{ state.year }}年</div>
            <div class="bg-months">
              <div
                v-for="m in yearMonths"
              :key="m.month"
              class="bg-monthcard"
              :class="{ over: m.over, empty: !m.spent }"
            >
                <i class="bg-mfill" :style="{ width: fillOf(m.spent, m.budget) + '%' }"></i>
                <b class="bg-mname">{{ m.month }}月</b>
                <span class="bg-mnums">
                  <b class="bg-mspent" :class="{ over: m.over }">{{ m.spent > 0 ? '-¥' + fmt(m.spent) : '¥0.00' }}</b>
                  <small>{{ m.budget > 0 ? '¥' + fmt(m.budget) : '未设预算' }}</small>
                </span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </div>

    <!-- 日预算管理浮层 -->
    <div class="bg-modal bdm" :class="{ on: dailyOpen }">
      <div class="bg-modal-mask" @click="dailyOpen = false" @wheel.prevent @touchmove.prevent></div>
      <div class="bg-modal-sheet bdm-sheet">
        <div class="bdm-head">
          <b>日预算管理</b>
          <button class="bg-modal-x" title="关闭" @click="dailyOpen = false">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>
        <div class="bdm-row">
          <div class="bdm-row-t">
            <b>动态日预算</b>
            <span>{{ dynOn ? '已开启' : '已关闭' }}</span>
          </div>
          <button
            class="sw"
            :class="{ on: dynOn }"
            :disabled="dynBusy"
            :aria-label="dynOn ? '关闭动态日预算' : '开启动态日预算'"
            @click="toggleDyn"
          >
            <i></i>
          </button>
        </div>
        <p class="bdm-desc">
          开启后，每天可用的预算按「月预算剩余 ÷ 剩余天数」逐日重算：今天超支了，明天起每天额度会自动收紧；关掉后按「月预算 ÷ 当月天数」固定平均，每天额度不变。
        </p>
        <div class="bdm-prev">
          <div class="bdm-prev-l">
            <span>{{ previewLabel }}</span>
            <small>{{ dailyBudgetNote(dynPreview) }}</small>
          </div>
          <b>¥{{ fmt(dynPreview.quota) }}</b>
        </div>
      </div>
    </div>

    <!-- 添加分类预算浮层 -->
    <div class="bg-modal badd" :class="{ on: addOpen }">
      <div class="bg-modal-mask" @click="closeAdd" @wheel.prevent @touchmove.prevent></div>
      <div class="bg-modal-sheet badd-sheet">
        <h3 class="badd-title">添加分类预算</h3>
        <button class="badd-pick" :class="{ chosen: !!addCatKey }" @click="openBudgetCatPick">
          <span class="badd-ic" :class="{ empty: !addCatKey }">
            <CatPic v-if="addCatKey" :src="`/icons/lv1_${addCatKey}.webp`" :name="addCatName" />
          </span>
          <span class="badd-pick-t">
            {{ addCatKey ? addCatName : '请选择分类' }}
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9l6 6 6-6" /></svg>
          </span>
        </button>
        <div class="badd-amt">
          <span>¥</span>
          <input
            ref="addAmtEl"
            v-model="addAmount"
            type="number"
            inputmode="decimal"
            min="0"
            placeholder="请输入预算金额"
            @keydown.enter="submitAddCat"
          />
        </div>
        <div class="badd-left">未分配预算 <b>¥{{ fmt(data.unclassifiedBudget || 0) }}</b></div>
        <button class="badd-ok" :disabled="!canAdd" @click="submitAddCat">{{ addSaving ? '保存中…' : '确认' }}</button>
      </div>
    </div>

    <!-- 添加分类预算：选择分类浮层 -->
    <div class="bg-modal bcat" :class="{ on: catPickOpen }">
      <div class="bg-modal-mask" @click="catPickOpen = false" @wheel.prevent @touchmove.prevent></div>
      <div class="bg-modal-sheet bcat-sheet">
        <h3 class="bcat-title">选择分类</h3>
        <div class="bcat-grid">
          <button
            v-for="c in payCatsAll"
            :key="c.key"
            class="bcat-cell"
            :class="{ on: pickCatKey === c.key, disabled: isCatUsed(c.key) }"
            :disabled="isCatUsed(c.key)"
            @click="pickCatKey = c.key"
          >
            <span class="bcat-ic"><CatPic :src="`/icons/lv1_${c.key}.webp`" :name="c.name" /></span>
            <span>{{ c.name }}</span>
          </button>
        </div>
        <button class="bcat-ok" :disabled="!pickCatKey || isCatUsed(pickCatKey)" @click="confirmBudgetCat">确认</button>
      </div>
    </div>

    <!-- 月预算修改 / 修改分类预算 浮层 -->
    <div class="bg-modal badd bedit" :class="{ on: editOpen }">
      <div class="bg-modal-mask" @click="closeEdit" @wheel.prevent @touchmove.prevent></div>
      <div class="bg-modal-sheet badd-sheet">
        <h3 class="badd-title">{{ editTitle }}</h3>
        <div class="badd-pick chosen badd-static">
          <span class="badd-ic">
            <CatPic v-if="editKind === 'cat'" :src="`/icons/lv1_${editCatKey}.webp`" :name="editCatName" />
            <BookIcon v-else :name="ledgerBookIcon" :size="44" :alt="currentLedgerName" />
          </span>
          <span class="badd-pick-t">{{ editKind === 'cat' ? editCatName : currentLedgerName }}</span>
        </div>
        <div class="badd-amt">
          <span>¥</span>
          <input
            ref="editAmtEl"
            v-model="editAmount"
            type="number"
            inputmode="decimal"
            min="0"
            placeholder="请输入预算金额"
            @keydown.enter="submitEditBudget"
          />
        </div>
        <div class="badd-left">
          <template v-if="editKind === 'month'">已分类预算 <b>¥{{ fmt(data.classified || 0) }}</b></template>
          <template v-else>未分配预算 <b>¥{{ fmt(data.unclassifiedBudget || 0) }}</b></template>
        </div>
        <button class="badd-ok" :disabled="!canEditBudget" @click="submitEditBudget">{{ editSaving ? '保存中…' : '确认' }}</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import BookIcon from './BookIcon.vue'
import { computed, nextTick, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import {
  state,
  load,
  openPage,
  openBookSwitch,
  currentLedgerName,
  closePage,
  toast,
  emptyBudget,
  setDynDaily
} from '../store/ledger'
import api from '../api'
import { fmt } from '../utils/format'
import { daysInMonth, dailyBudget, dailyBudgetNote, isCurrentMonth } from '../utils/budget'
import { CATS } from '../data/categories'
import Amt from './Amt.vue'

const data = ref(emptyBudget())
const showRest = ref(false)
const swapping = ref(false)
const yearLoading = ref(false)
const yearMonths = ref(Array.from({ length: 12 }, (_, i) => ({ month: i + 1, budget: 0, spent: 0, over: false })))
/* 日预算管理浮层 */
const dailyOpen = ref(false)
const dynBusy = ref(false)
const dynOn = computed(() => state.settings.dynDaily !== false)
const dynPreview = computed(() =>
  dailyBudget({
    budget: Number(data.value.budget || 0),
    left: Number(data.value.left || 0),
    dynDaily: dynOn.value,
    year: state.year,
    month: state.month
  })
)
const previewLabel = computed(() => (isCurrentMonth(state.year, state.month) ? '今日可用' : '日均预算'))
/* 添加分类预算浮层 */
const addOpen = ref(false)
const addCatKey = ref('')
const addCatName = ref('')
const addAmount = ref('')
const addSaving = ref(false)
const addAmtEl = ref(null)
const catPickOpen = ref(false)
const pickCatKey = ref('')
/* 月预算 / 分类预算修改浮层 */
const editOpen = ref(false)
const editKind = ref('month')
const editCatKey = ref('')
const editCatName = ref('')
const editAmount = ref('')
const editSaving = ref(false)
const editAmtEl = ref(null)
const editTitle = computed(() => (editKind.value === 'month' ? '月预算修改' : '修改分类预算'))
const ledgerBookIcon = computed(() => {
  const one = state.ledgers.find((l) => Number(l.id) === Number(state.currentLedger))
  return (one && one.icon) || 'bk_main'
})
const canEditBudget = computed(() => editAmount.value !== '' && Number(editAmount.value) >= 0 && !editSaving.value)
const payCatsAll = computed(() => CATS.pay || [])
const usedCatKeys = computed(() => new Set(paidCats.value.map((c) => c.catKey)))
const canAdd = computed(() => !!addCatKey.value && Number(addAmount.value) > 0 && !addSaving.value)
function isCatUsed(key) {
  return usedCatKeys.value.has(key)
}
const localModalOpen = computed(() => dailyOpen.value || addOpen.value || catPickOpen.value || editOpen.value)
watch(
  localModalOpen,
  (v) => {
    document.body.classList.toggle('local-modal-open', v)
    document.documentElement.classList.toggle('local-modal-open', v)
  },
  { immediate: true }
)
onBeforeUnmount(() => {
  document.body.classList.remove('local-modal-open')
  document.documentElement.classList.remove('local-modal-open')
})
let yearReq = 0
const catsEl = ref(null)

const cats = computed(() => data.value.cats || [])

/** 有预算的先上，其次是有花销的，全空的分到折叠区 */
const sortedCats = computed(() =>
  [...cats.value].sort((a, b) => {
    const ba = a.budget > 0 ? 1 : 0
    const bb = b.budget > 0 ? 1 : 0
    if (ba !== bb) return bb - ba
    const ua = a.used > 0 ? 1 : 0
    const ub = b.used > 0 ? 1 : 0
    return ub - ua
  })
)
/* 这里只列「已经单独设了预算」的分类。
   没设预算的分类，花出去的钱本来就记在下面的「未分类预算」里，
   所以明细也放在那张卡里，点开才显示。 */
const paidCats = computed(() => sortedCats.value.filter((c) => c.budget > 0))
const restCats = computed(() => sortedCats.value.filter((c) => !(c.budget > 0)))

function shortName(name) {
  return (name || '？').slice(0, 1)
}

function fillOf(spent, budget) {
  if (!budget) return spent > 0 ? 100 : 0
  return Math.min(100, Math.max(0, (spent / budget) * 100))
}

async function loadYear() {
  const y = state.year
  const lid = state.currentLedger
  const req = ++yearReq
  yearLoading.value = true
  try {
    const rows = await Promise.all(
      Array.from({ length: 12 }, (_, i) =>
        api.budgets(y, i + 1, lid).catch(() => null)
      )
    )
    if (req !== yearReq || state.year !== y || state.currentLedger !== lid) return
    yearMonths.value = rows.map((d, i) => {
      const budget = Number(d?.budget || 0)
      const spent = Number(d?.spent || 0)
      return { month: i + 1, budget, spent, over: budget > 0 && spent > budget }
    })
  } finally {
    if (req === yearReq) yearLoading.value = false
  }
}

function patchYearMonth() {
  const one = yearMonths.value.find((m) => m.month === state.month)
  if (!one) return
  const budget = Number(data.value.budget || 0)
  const spent = Number(data.value.spent || 0)
  one.budget = budget
  one.spent = spent
  one.over = budget > 0 && spent > budget
}

async function reload() {
  try {
    data.value = await api.budgets(state.year, state.month)
    /* 首页那张分类预算卡读同一份，这里刷完顺手写回 */
    state.budgetInfo = data.value
  } catch (e) {
    data.value = emptyBudget()
  }
}

watch(
  () => state.page === 'bud',
  (v) => {
    if (!v) {
      dailyOpen.value = false
      addOpen.value = false
      catPickOpen.value = false
      editOpen.value = false
      return
    }
    showRest.value = false
    reload()
    loadYear()
  }
)

watch([() => state.year, () => state.month], () => {
  if (state.page === 'bud') reload()
})

watch(() => state.year, () => {
  if (state.page === 'bud') loadYear()
})

/* 本页内切账本：页面不卸载，就地换数据，给一点淡出来做软着陆 */
watch(() => state.currentLedger, async () => {
  if (state.page !== 'bud') return
  swapping.value = true
  const t0 = performance.now()
  await Promise.all([reload(), loadYear()])
  const rest = 240 - (performance.now() - t0)
  if (rest > 0) await new Promise((r) => setTimeout(r, rest))
  swapping.value = false
})

onMounted(() => {
  if (state.page === 'bud') {
    reload()
    loadYear()
  }
})

const now = new Date()
const canNextMonth = computed(() => {
  const y = state.year
  const m = state.month
  return y < now.getFullYear() || (y === now.getFullYear() && m < now.getMonth() + 1)
})

function shiftMonth(n) {
  if (n > 0 && !canNextMonth.value) return
  let y = state.year
  let m = state.month + n
  if (m < 1) {
    m = 12
    y--
  } else if (m > 12) {
    m = 1
    y++
  }
  state.year = y
  state.month = m
  load(y, m).catch(() => {})
}

/** 「+ 分类预算」：打开添加分类预算浮层，不改变下面列表的展开状态 */
function addCat() {
  addCatKey.value = ''
  addCatName.value = ''
  addAmount.value = ''
  pickCatKey.value = ''
  catPickOpen.value = false
  addOpen.value = true
}

function closeAdd() {
  if (addSaving.value) return
  catPickOpen.value = false
  addOpen.value = false
}

/** 添加分类预算里点图标或「请选择分类」：再弹一层分类选择，已设预算的分类置灰禁用 */
function openBudgetCatPick() {
  pickCatKey.value = addCatKey.value || ''
  catPickOpen.value = true
}

function confirmBudgetCat() {
  if (!pickCatKey.value || isCatUsed(pickCatKey.value)) return
  const c = payCatsAll.value.find((x) => x.key === pickCatKey.value)
  if (!c) return
  addCatKey.value = c.key
  addCatName.value = c.name
  catPickOpen.value = false
  nextTick(() => addAmtEl.value && addAmtEl.value.focus && addAmtEl.value.focus())
}

async function submitAddCat() {
  if (!canAdd.value) return
  const v = Number(addAmount.value)
  if (!isFinite(v) || v <= 0) return
  addSaving.value = true
  try {
    data.value = await api.saveCatBudget(state.year, state.month, addCatKey.value, v)
    state.budgetInfo = data.value
    patchYearMonth()
    state.summary = await api.summary(state.year, state.month).catch(() => state.summary)
    addOpen.value = false
    catPickOpen.value = false
  } catch (err) {
    toast(err.message || '保存失败')
  } finally {
    addSaving.value = false
  }
}

function openDailyMgr() {
  dailyOpen.value = true
}

async function toggleDyn() {
  if (dynBusy.value) return
  dynBusy.value = true
  try {
    const next = await setDynDaily(!dynOn.value)
    toast(next ? '已开启动态日预算' : '已关闭动态日预算')
  } catch (err) {
    toast(err.message || '设置失败')
  } finally {
    dynBusy.value = false
  }
}

function catBudgetOf(key) {
  const one = cats.value.find((c) => c.catKey === key)
  return one ? one.budget : 0
}

function openMonthEdit() {
  editKind.value = 'month'
  editCatKey.value = ''
  editCatName.value = ''
  editAmount.value = Number(data.value.budget || 0) ? String(Number(data.value.budget)) : ''
  editOpen.value = true
  nextTick(() => {
    editAmtEl.value?.focus?.()
    editAmtEl.value?.select?.()
  })
}

function openCatEdit(c) {
  editKind.value = 'cat'
  editCatKey.value = c.catKey
  editCatName.value = c.catName
  editAmount.value = Number(c.budget || 0) ? String(Number(c.budget)) : ''
  editOpen.value = true
  nextTick(() => {
    editAmtEl.value?.focus?.()
    editAmtEl.value?.select?.()
  })
}

function closeEdit() {
  if (editSaving.value) return
  editOpen.value = false
}

async function submitEditBudget() {
  if (!canEditBudget.value) return
  const v = Number(editAmount.value)
  if (!isFinite(v) || v < 0) return
  editSaving.value = true
  try {
    if (editKind.value === 'month') {
      data.value = await api.saveLedgerBudget(state.year, state.month, v)
      const one = state.ledgers.find((l) => l.id === state.currentLedger)
      if (one) one.budget = v
    } else {
      data.value = await api.saveCatBudget(state.year, state.month, editCatKey.value, v)
    }
    state.budgetInfo = data.value
    patchYearMonth()
    state.summary = await api.summary(state.year, state.month).catch(() => state.summary)
    editOpen.value = false
  } catch (err) {
    toast(err.message || '保存失败')
  } finally {
    editSaving.value = false
  }
}

/* 当月每日预算：月预算平均摊到当月 28/29/30/31 天，背景按当日已花占比填充 */
const dayCards = computed(() => {
  const total = daysInMonth(state.year, state.month)
  const monthBudget = Number(data.value.budget || 0)
  const quota = total > 0 ? monthBudget / total : 0
  const monthKey = `${state.year}-${String(state.month).padStart(2, '0')}`
  const spentByDay = {}
  state.bills.forEach((b) => {
    const d = String(b.billDate || '')
    if (!d.startsWith(monthKey)) return
    const amt = Number(b.amount)
    if (!(amt < 0)) return
    const n = Number(d.slice(8, 10))
    spentByDay[n] = (spentByDay[n] || 0) + Math.abs(amt)
  })
  return Array.from({ length: total }, (_, i) => {
    const n = i + 1
    const spent = spentByDay[n] || 0
    return { n, spent, quota, over: quota > 0 && spent > quota }
  })
})

function close() {
  closePage()
}
</script>

<style>
.bg-wrap{display:flex;flex-direction:column;gap:14px;transition:opacity .26s cubic-bezier(.32,.72,0,1);}
  .bg-wrap.swapping{opacity:.4;}

/* 页头右侧的账本切换：外观直接用全局 .ledger-switch，只补定位。
   用 top 算居中，不靠 translateY(-50%)，免得 hover 的位移把它带偏。 */
.mp-top .bg-switch{position:absolute;right:var(--pad);top:calc(50% - 19px);
  max-width:44vw;overflow:hidden;white-space:nowrap;}
.mp-top .bg-switch:hover{transform:none;}

.bg-card{background:var(--card);border-radius:var(--r-card);padding:20px 22px;box-shadow:var(--sh);}
.bg-head{display:flex;align-items:center;justify-content:space-between;margin-bottom:18px;}
.bg-month{display:flex;align-items:center;gap:2px;}
.bg-month b{font-size:16px;font-weight:700;letter-spacing:-.01em;color:var(--ink);min-width:104px;text-align:center;}
.bg-arrow{width:32px;height:32px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:var(--g1);}
.bg-arrow svg{width:15px;height:15px;}
.bg-arrow:active{background: var(--fill);}
.bg-month-edit{margin-left:auto;}
.bg-pen{width:32px;height:32px;border-radius:50%;display:flex;align-items:center;justify-content:center;
  background: var(--fill);color:var(--g3);}
.bg-pen svg{width:16px;height:16px;}
.bg-pen:active{background: var(--blue-soft);}

.bg-label{font-size:13px;color:var(--g1);margin-bottom:6px;}
.bg-amount{display:flex;align-items:center;gap:8px;}
.bg-amount b{font-size:34px;font-weight:700;letter-spacing:-.02em;color:var(--ink);font-variant-numeric:tabular-nums;}
.bg-amount b.over{color:var(--red);}

.bg-track{height:8px;border-radius:999px;background: var(--blue-soft);margin:16px 0 10px;overflow:hidden;}
.bg-track i{display:block;height:100%;border-radius:999px;background:linear-gradient(90deg,#4E7BF7,var(--blue));}
.bg-figures{display:flex;align-items:center;gap:6px;font-size:13px;color:var(--g1);}
.bg-figures b{color:var(--ink);font-weight:600;font-variant-numeric:tabular-nums;}
.bg-budget{display:inline-flex;align-items:center;gap:4px;}
.bg-budget i{font-style:normal;color:#C2C8D6;}
.bg-budline{font-size:13px;font-weight:600;color:var(--g3);font-variant-numeric:tabular-nums;}

.bg-div{height:1px;background: var(--fill);margin:18px 0 14px;}
.bg-sub{display:flex;align-items:center;justify-content:space-between;margin-bottom:4px;}
.bg-sub span{font-size:13px;color:var(--g1);}
.bg-sub b{color:var(--ink);font-weight:600;font-variant-numeric:tabular-nums;}
.bg-add{font-size:13px;font-weight:600;color:var(--blue);padding:4px 0;}

.bg-cats{display:flex;flex-direction:column;}
.bg-row{display:flex;align-items:center;gap:12px;padding:10px 0;text-align:left;width:100%;}
.bg-ic{position:relative;width:38px;height:38px;flex:0 0 38px;border-radius:12px;background:transparent;
  display:flex;align-items:center;justify-content:center;overflow:hidden;}
.bg-ic .cat-fb{font-size:18px;}
.bg-row.sub .bg-ic .cat-fb{font-size:15px;}
.bg-ic img{position:absolute;inset:0;width:100%;height:100%;object-fit:contain;}
.bg-ic i{font-style:normal;font-size:13px;font-weight:600;color:var(--g2);}
.bg-ic.unset{background: var(--blue-soft);box-shadow:none;}
.bg-ic.unset i{color:#8FA6CE;letter-spacing:.5px;}

.bg-main{flex:1 1 auto;min-width:0;display:flex;flex-direction:column;gap:3px;}
.bg-name{font-size:14.5px;font-weight:600;color:var(--ink);}
.bg-used{font-size:12px;color:var(--g1);font-variant-numeric:tabular-nums;}

.bg-right{display:flex;flex-direction:column;align-items:flex-end;gap:5px;flex:0 0 auto;}
.bg-bud{font-size:14.5px;font-weight:700;color:var(--ink);font-variant-numeric:tabular-nums;}
.bg-bud.zero{color:#BFC5D2;font-weight:500;font-size:13px;}
.bg-bud.soft{color:#6B7FA8;}
.bg-bud.over{color:var(--red);}

.bg-in{width:92px;height:32px;border-radius:10px;background: var(--fill);text-align:right;padding:0 10px;
  font-size:14px;color:var(--ink);font-variant-numeric:tabular-nums;
  box-shadow:inset 0 0 0 1.4px rgba(59,110,245,.55);}

.bg-more{display:flex;align-items:center;justify-content:flex-start;gap:4px;padding:11px 14px 12px;
  font-size:12.5px;color:var(--g1);font-weight:500;width:100%;text-align:left;
  border-top:1px solid var(--sep);}
.bg-more svg{width:13px;height:13px;transition:transform .2s;margin-left:auto;}
.bg-more svg.up{transform:rotate(180deg);}

/* 未分类预算 = 兜底额度 + 没设预算的分类明细，收在同一张浅色卡里 */
.bg-unset{background: var(--blue-soft);border-radius:16px;margin-top:10px;overflow:hidden;}
.bg-unset-head{display:flex;align-items:center;gap:12px;padding:11px 12px;}
.bg-rest{padding:0 0 6px;border-top:1px solid var(--sep);}
.bg-unset .bg-more + .bg-rest{border-top:0;}
.bg-row.sub{padding:9px 12px;}
.bg-row.sub + .bg-row.sub{box-shadow:inset 0 1px 0 rgba(120,140,180,.10);}
.bg-row.sub .bg-ic{width:34px;height:34px;flex:0 0 34px;border-radius:10px;}
.bg-row.sub .bg-name{font-size:13.5px;}

.bg-yearcard{padding:16px 14px 14px;}
.bg-title{font-size:16px;font-weight:700;color:var(--ink);line-height:1.3;margin-bottom:12px;}
.bg-subtitle{font-size:13px;font-weight:600;color:var(--g1);line-height:1.3;margin-bottom:8px;}
.bg-days{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:7px;transition:opacity .2s ease;}
.bg-months-wrap{margin-top:14px;padding-top:14px;border-top:1px solid var(--sep);}
.bg-months{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px;transition:opacity .2s ease;}
.bg-days.swapping,.bg-months.swapping{opacity:.55;}
.bg-monthcard,.bg-daycard{position:relative;border-radius:16px;background:var(--fill);overflow:hidden;
  display:flex;flex-direction:column;justify-content:space-between;align-items:stretch;text-align:left;}
.bg-monthcard{min-height:96px;padding:10px 10px 11px;}
.bg-daycard{min-height:68px;padding:7px 7px 8px;border-radius:14px;}
.bg-mfill{position:absolute;left:0;top:0;bottom:0;display:block;background:var(--blue-soft);transition:width .28s ease;pointer-events:none;}
.bg-mname{position:relative;z-index:1;font-size:14px;font-weight:700;color:var(--ink);line-height:1.2;}
.bg-daycard .bg-mname{font-size:12px;}
.bg-mnums{position:relative;z-index:1;display:flex;flex-direction:column;align-items:flex-end;gap:2px;min-width:0;}
.bg-mspent{font-size:12px;font-weight:700;color:var(--blue);font-variant-numeric:tabular-nums;white-space:nowrap;letter-spacing:-.02em;}
.bg-daycard .bg-mspent{font-size:10px;letter-spacing:-.04em;}
.bg-mspent.over{color:var(--red);}
/* 没有花销的空卡片：按参考图静音成浅灰，不抢已经有钱的卡片的视觉 */
.bg-daycard.empty .bg-mname,.bg-monthcard.empty .bg-mname{color:#A8B0C0;font-weight:600;}
.bg-daycard.empty .bg-mspent,.bg-monthcard.empty .bg-mspent{color:#A8B0C0;font-weight:600;}
.bg-daycard.empty .bg-mnums small,.bg-monthcard.empty .bg-mnums small{color:#B6BDCC;}
.bg-mnums small{font-size:10px;color:var(--g1);font-variant-numeric:tabular-nums;white-space:nowrap;}
.bg-daycard .bg-mnums small{font-size:9px;letter-spacing:-.02em;}

/* ===== 预算日历标题行 + 日预算管理入口 ===== */
.bg-title-row{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:12px;}
.bg-title-row .bg-title{margin-bottom:0;}
.bg-dm-btn{font-size:12.5px;font-weight:600;color:var(--blue);padding:5px 11px;border-radius:999px;background:var(--blue-soft);white-space:nowrap;}

/* ===== 预算页内浮层（与全站底部弹层同规范：手机贴底全宽顶 26px 圆角，桌面 468 居中卡片） ===== */
.bg-modal{position:fixed;inset:0;z-index:96;visibility:hidden;pointer-events:none;transition:visibility 0s linear .28s;}
.bg-modal.on{visibility:visible;pointer-events:auto;transition-delay:0s;}
.bg-modal.bcat{z-index:97;}
.bg-modal-mask{position:absolute;inset:0;background:rgba(12,16,28,.32);opacity:0;transition:opacity .22s;}
.bg-modal.on .bg-modal-mask{opacity:1;}
.bg-modal-sheet{position:absolute;left:50%;bottom:0;width:min(468px,100%);max-height:calc(100% - 48px);overflow-y:auto;overscroll-behavior:contain;
  background:var(--card);border-radius:26px 26px 0 0;padding:22px 20px calc(20px + env(safe-area-inset-bottom,0px));
  box-shadow:0 -14px 44px rgba(12,16,28,.22);transform:translate(-50%,110%);
  transition:transform .3s cubic-bezier(.32,.72,0,1);will-change:transform;}
.bg-modal.on .bg-modal-sheet{transform:translate(-50%,0);}
.bg-modal-sheet::-webkit-scrollbar{display:none;}
.bg-modal-x{width:32px;height:32px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:var(--g2);}
.bg-modal-x svg{width:17px;height:17px;}
.bg-modal-x:active{background:var(--fill);}

/* 日预算管理 */
.bdm-head{position:relative;display:flex;align-items:center;justify-content:center;margin-bottom:18px;}
.bdm-head b{font-size:16.5px;font-weight:700;color:var(--ink);}
.bdm-head .bg-modal-x{position:absolute;right:-4px;top:50%;transform:translateY(-50%);}
.bdm-row{display:flex;align-items:center;justify-content:space-between;gap:14px;padding:14px 16px;border-radius:16px;background:var(--fill);}
.bdm-row-t{display:flex;flex-direction:column;gap:4px;min-width:0;}
.bdm-row-t b{font-size:15px;font-weight:600;color:var(--ink);}
.bdm-row-t span{font-size:12px;color:var(--g1);}
.bdm-desc{margin:14px 2px 0;font-size:12.5px;line-height:1.7;color:var(--g1);}
.bdm-prev{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:14px;padding:13px 16px;border-radius:16px;background:var(--blue-soft);}
.bdm-prev-l{display:flex;flex-direction:column;gap:3px;min-width:0;}
.bdm-prev-l span{font-size:12.5px;font-weight:600;color:var(--ink2);}
.bdm-prev-l small{font-size:11px;color:var(--g1);}
.bdm-prev b{font-size:18px;font-weight:700;color:var(--blue);font-variant-numeric:tabular-nums;white-space:nowrap;}

/* 添加分类预算 */
.badd-title{font-size:20px;font-weight:700;letter-spacing:-.02em;color:var(--ink);margin-bottom:18px;}
.badd-pick{display:flex;align-items:center;gap:16px;width:100%;text-align:left;padding:4px 0;}
.badd-ic{width:64px;height:64px;border-radius:50%;border:1px solid var(--sep);display:flex;align-items:center;justify-content:center;flex:0 0 64px;overflow:hidden;background:var(--card);}
.badd-ic.empty{border-color:rgba(140,150,170,.22);}
.badd-ic img{width:46px;height:46px;object-fit:contain;}
.badd-pick-t{display:flex;align-items:center;gap:4px;font-size:18px;font-weight:500;color:var(--g2);min-width:0;}
.badd-pick-t svg{width:17px;height:17px;color:var(--g2);flex:0 0 auto;}
.badd-pick.chosen .badd-pick-t{color:var(--ink);font-weight:600;}
.badd-amt{display:flex;align-items:center;gap:8px;height:56px;padding:0 16px;border-radius:16px;background:var(--fill);margin-top:18px;}
.badd-amt span{font-size:17px;font-weight:600;color:var(--ink);}
.badd-amt input{flex:1;min-width:0;background:transparent;border:0;outline:none;font-size:17px;font-weight:500;color:var(--ink);}
.badd-amt input::placeholder{color:var(--g1);font-weight:400;}
.badd-amt input[type=number]{-moz-appearance:textfield;appearance:textfield;}
.badd-amt input[type=number]::-webkit-outer-spin-button,.badd-amt input[type=number]::-webkit-inner-spin-button{-webkit-appearance:none;margin:0;}
.badd-left{margin-top:12px;text-align:right;font-size:12.5px;color:var(--g1);}
.badd-left b{font-weight:500;color:var(--g2);margin-left:4px;font-variant-numeric:tabular-nums;}
.badd-ok,.bcat-ok{width:100%;height:52px;border-radius:999px;margin-top:20px;background:var(--blue);color:#fff;font-size:16px;font-weight:600;transition:opacity .18s;}
.badd-ok:disabled,.bcat-ok:disabled{opacity:.42;}

/* 添加分类预算：选分类浮层 */
.bcat-title{text-align:center;font-size:19px;font-weight:700;color:var(--ink);margin-bottom:18px;}
.bcat-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px 8px;padding:2px 0 4px;}
.bcat-cell{display:flex;flex-direction:column;align-items:center;gap:8px;padding:4px 0;border-radius:16px;min-width:0;}
.bcat-ic{width:58px;height:58px;border-radius:50%;border:1px solid rgba(140,150,170,.18);background:var(--card);display:flex;align-items:center;justify-content:center;overflow:hidden;transition:.16s;}
.bcat-ic img{width:42px;height:42px;object-fit:contain;}
.bcat-cell > span:last-child{font-size:13px;color:var(--ink2);line-height:1.2;white-space:nowrap;}
.bcat-cell.on .bcat-ic{border-color:var(--blue);background:var(--blue-soft);box-shadow:0 0 0 2px rgba(59,110,245,.16);}
.bcat-cell.on > span:last-child{color:var(--blue);font-weight:600;}
.bcat-cell.disabled,.bcat-cell:disabled{opacity:.32;pointer-events:none;filter:grayscale(.25);}
.bcat-ok{margin-top:22px;}

@media (min-width:620px){
  .bg-amount b{font-size:38px;}
  .bg-yearcard{padding:20px 22px 18px;}
  .bg-days,.bg-months{grid-template-columns:repeat(6,minmax(0,1fr));gap:12px;}
  .bg-daycard{min-height:82px;padding:9px 10px 10px;border-radius:16px;}
  .bg-daycard .bg-mname{font-size:14px;}
  .bg-daycard .bg-mspent{font-size:13px;letter-spacing:-.02em;}
  .bg-daycard .bg-mnums small{font-size:11px;letter-spacing:0;}
  .bg-monthcard{min-height:104px;padding:12px 12px 13px;}
  .bg-mname{font-size:15px;}
  .bg-mspent{font-size:14px;}
  .bg-mnums small{font-size:11px;}
  .bg-modal-sheet{top:50%;bottom:auto;width:468px;max-height:calc(100% - 64px);border-radius:26px;padding:22px 22px 20px;
    box-shadow:0 26px 70px rgba(12,16,28,.26);transform:translate(-50%,-46%);}
  .bg-modal.on .bg-modal-sheet{transform:translate(-50%,-50%);}
}
</style>

<style>
.bg-arrow:disabled{opacity:.28;pointer-events:none;}
</style>
