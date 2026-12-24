<template>
  <div class="mp acd" v-show="state.page === 'acct'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="back">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>账户详情</h2>
    </div>

    <div class="mp-body acd-body" v-if="acc">
      <!-- 账户卡 -->
      <section class="acd-card">
        <div class="acd-head">
          <span class="acd-ic">
            <AcIcon :icon="acc.icon || 'savings'" :size="40" />
            <i class="as-badge" v-if="acc.cardType">{{ acc.cardType }}</i>
          </span>
          <span class="acd-tit">
            <span class="acd-name">
              <b>{{ acc.name }}</b>
            </span>
            <small>{{ subText }}</small>
          </span>
          <div class="acd-morewrap">
            <button class="acd-more" title="更多" aria-label="账户操作" @click.stop="menu = !menu">
              <svg viewBox="0 0 24 24" fill="currentColor">
                <circle cx="5.5" cy="12" r="1.7" /><circle cx="12" cy="12" r="1.7" /><circle cx="18.5" cy="12" r="1.7" />
              </svg>
            </button>
            <div v-if="menu" class="acd-pop" @click.stop>
              <button @click="edit">编辑账户</button>
              <button class="danger" @click="askDel">删除账户</button>
            </div>
          </div>
        </div>

        <div class="acd-bal">
          <span class="acd-bal-l">余额</span>
          <div class="acd-bal-n" :class="{ neg: amt < 0 }">
            <span><Amt :v="balInfo.v" :prefix="balInfo.sign" /></span>
            <button class="acd-pen" title="修改余额" @click="edit">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 20h4l10-10a2.5 2.5 0 10-3.5-3.5L4.5 16.5 4 20z" />
                <path d="M13.5 6.5l4 4" />
              </svg>
            </button>
          </div>
        </div>

        <div class="acd-acts">
          <button @click="goCompose">记账</button>
          <button @click="openTransfer">转账</button>
        </div>
      </section>

      <!-- 账户明细 -->
      <div class="acd-sec">
        <h3>账户明细</h3>
      </div>

      <div class="acd-mwrap">
        <div class="acd-mrow">
          <button class="acd-mbtn" @click.stop="monthMenu = !monthMenu">
            <span>{{ selY }}年{{ selM }}月</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6 9.5l6 6 6-6" />
            </svg>
          </button>
          <div class="acd-flow">
            <span>流出</span><b class="out">{{ '¥' + fmt(monthOut) }}</b>
            <span class="sep">｜</span>
            <span>流入</span><b class="in">{{ '¥' + fmt(monthIn) }}</b>
          </div>
        </div>

        <div v-if="monthMenu" class="acd-menu" @click.stop>
          <button
            v-for="m in monthOptions"
            :key="m.key"
            :class="{ on: m.y === selY && m.m === selM }"
            @click="pickMonth(m)"
          >{{ m.y }}年{{ m.m }}月</button>
        </div>
      </div>

      <!-- 账单：按天分卡片 -->
      <div v-if="!days.length" class="acd-empty">这个月没有这一账户的记录</div>
      <div v-for="d in days" :key="'b' + d.key" class="acd-dcard">
        <div class="acd-dh">{{ d.label }}（{{ d.wd }}）</div>
        <button v-for="b in d.list" :key="b.id" class="acd-brow" @click="openDetail(b)">
          <span class="acd-bic">
            <CatPic :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" />
          </span>
          <span class="acd-bmain">
            <span class="acd-b1">
              <b>{{ b.subName || b.catName }}</b>
              <em :class="{ in: b.amount > 0 }">{{ money(b.amount) }}</em>
            </span>
            <span class="acd-b2">{{ b.billTime }} ｜ {{ b.note || b.catName }}</span>
            <span class="acd-chip">{{ b.account }}</span>
          </span>
        </button>
      </div>
    </div>

    <!-- 右上角更多 -->
    <div v-if="menu" class="acd-mask" @click="menu = false"></div>

    <!-- 转账 -->
    <div v-if="trOpen" class="acd-trmask" @click="trOpen = false"></div>
    <div v-if="trOpen" class="acd-tr" @click.stop>
      <h4>转账</h4>
      <p class="acd-tr-from">从「{{ acc && acc.name }}」转出</p>
      <span class="acd-tr-lab">转入账户</span>
      <div class="acd-tr-list">
        <button
          v-for="t in others"
          :key="t.id"
          :class="{ on: trTo === t.id }"
          @click="trTo = t.id"
        >{{ t.name }}</button>
      </div>
      <label class="acd-tr-amt">
        <span>金额</span>
        <input v-model="trAmt" type="number" inputmode="decimal" placeholder="0.00" />
      </label>
      <button class="acd-tr-go" :disabled="trBusy" @click="doTransfer">{{ trBusy ? '转账中…' : '确认转账' }}</button>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, ref, watch } from 'vue'
import AcIcon from './AcIcon.vue'
import Amt from './Amt.vue'
import api from '../api'
import { state, loadAccounts, toast, openDetail, closePage } from '../store/ledger'
import { fmt, money, pad2, todayStr, weekdayOf } from '../utils/format'

const rows = ref([])
const selY = ref(state.year)
const selM = ref(state.month)
const monthMenu = ref(false)
const menu = ref(false)
const trOpen = ref(false)
const trTo = ref(null)
const trAmt = ref('')
const trBusy = ref(false)

const acc = computed(() => state.accounts.find((a) => a.id === state.acctId) || null)

const amt = computed(() => {
  const a = acc.value
  if (!a) return 0
  return Number(a.balance || 0)
})

/* 负债账户欠的钱对外显示成负数，和资产页一致 */
const balInfo = computed(() => {
  if (!acc.value) return { sign: '¥', v: 0 }
  const n = acc.value.liability === 1 ? -Number(acc.value.balance || 0) : Number(acc.value.balance || 0)
  return { sign: n < 0 ? '- ¥' : '¥', v: n }
})

/* 副标题：工商银行(6893) 储蓄卡 → 工商银行储蓄卡余额 */
const subText = computed(() => {
  const a = acc.value
  if (!a) return ''
  const base = String(a.name || '').replace(/\s*[（(].*?[)）]\s*$/, '').trim()
  const tail = a.liability === 1 ? '待还' : '余额'
  return `${base}${a.cardType || ''}${tail}`
})

function signed(v) {
  const n = Number(v || 0)
  return `${n < 0 ? '- ¥' : '¥'}${fmt(Math.abs(n))}`
}

const months = computed(() => {
  const set = new Set()
  rows.value.forEach((b) => set.add(String(b.billDate || '').slice(0, 7)))
  set.add(`${state.year}-${pad2(state.month)}`)
  return [...set].filter(Boolean).sort((a, b) => (a < b ? 1 : -1))
})

const monthOptions = computed(() =>
  months.value.map((k) => ({ key: k, y: Number(k.slice(0, 4)), m: Number(k.slice(5, 7)) }))
)

const monthRows = computed(() => {
  const pre = `${selY.value}-${pad2(selM.value)}`
  return rows.value.filter((b) => String(b.billDate || '').startsWith(pre))
})

const monthOut = computed(() =>
  Math.round(monthRows.value.filter((b) => b.amount < 0).reduce((s, b) => s + Number(b.amount), 0) * -100) / 100
)
const monthIn = computed(() =>
  Math.round(monthRows.value.filter((b) => b.amount > 0).reduce((s, b) => s + Number(b.amount), 0) * 100) / 100
)

const days = computed(() => {
  const map = new Map()
  monthRows.value.forEach((b) => {
    const k = b.billDate
    if (!map.has(k)) map.set(k, [])
    map.get(k).push(b)
  })
  return [...map.entries()]
    .sort((a, b) => (a[0] < b[0] ? 1 : -1))
    .map(([k, list]) => ({
      key: k,
      label: `${Number(k.slice(5, 7))}月${Number(k.slice(8, 10))}日`,
      wd: weekdayOf(k),
      list: list.sort((x, y) => String(y.billTime || '').localeCompare(String(x.billTime || '')))
    }))
})

const others = computed(() => state.accounts.filter((a) => acc.value && a.id !== acc.value.id))

async function reload() {
  const a = acc.value
  if (!a) return
  const res = await api.range('2019-01-01', todayStr())
  const mine = (res || [])
    .filter((b) => b.account === a.name)
    .sort((x, y) => String(x.billDate + (x.billTime || '')).localeCompare(String(y.billDate + (y.billTime || ''))))
  /* 逐笔往后滚，记下这一笔之后账户还剩多少 */
  let bal = Number(a.openBalance || 0)
  mine.forEach((b) => {
    bal = Math.round((bal + Number(b.amount || 0)) * 100) / 100
    b._bal = bal
  })
  rows.value = mine
}

watch(
  () => state.page === 'acct',
  async (v) => {
    if (!v) return
    menu.value = false
    trOpen.value = false
    monthMenu.value = false
    if (!state.acctId) {
      closePage()
      return
    }
    try {
      await loadAccounts()
    } catch (e) {}
    if (!acc.value) {
      closePage()
      return
    }
    selY.value = state.year
    selM.value = state.month
    try {
      await reload()
      /* 当月没流水就自动落到最近有记录的月份 */
      if (!monthRows.value.length && months.value.length) {
        const first = months.value[0].split('-')
        selY.value = Number(first[0])
        selM.value = Number(first[1])
      }
    } catch (e) {
      rows.value = []
    }
  }
)

function pickMonth(m) {
  selY.value = m.y
  selM.value = m.m
  monthMenu.value = false
}

function back() {
  closePage()
}

function edit() {
  menu.value = false
  state.acctEdit = acc.value
  state.acctAddOpen = true
}

function askDel() {
  menu.value = false
  state.acctEdit = acc.value
  state.acctAddOpen = true
}

function goCompose() {
  state.composePreset = { account: acc.value.name }
  state.composeType = 'pay'
  state.composeOpen = true
}

function openTransfer() {
  trTo.value = others.value.length ? others.value[0].id : null
  trAmt.value = ''
  trOpen.value = true
}

async function doTransfer() {
  const a = acc.value
  const to = state.accounts.find((x) => x.id === trTo.value)
  const n = Math.round(Number(trAmt.value || 0) * 100) / 100
  if (!a || !to) return toast('选一个转入账户')
  if (!(n > 0)) return toast('金额要大于 0')
  trBusy.value = true
  try {
    const body = (x, openBalance) => ({
      name: x.name,
      type: x.type || 'other',
      category: x.category || 'fund',
      icon: x.icon || 'savings',
      cardType: x.cardType || null,
      liability: x.liability === 1 ? 1 : 0,
      starred: x.starred === 1 ? 1 : 0,
      openBalance
    })
    await api.updateAccount(a.id, body(a, Math.round((Number(a.openBalance || 0) - n) * 100) / 100))
    await api.updateAccount(to.id, body(to, Math.round((Number(to.openBalance || 0) + n) * 100) / 100))
    await loadAccounts()
    await reload()
    trOpen.value = false
    toast('已转账')
  } catch (e) {
    toast(e.message || '转账失败')
  } finally {
    trBusy.value = false
  }
}
</script>
