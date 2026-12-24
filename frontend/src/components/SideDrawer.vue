<template>
  <div class="drawer-stage">
    <!-- 遮罩：不开抽屉时不可见也不吃事件；开着时顺便把滚动拦在它这一层，页面不跟着动 -->
    <div
      class="scrim"
      :class="{ on: state.drawerOpen }"
      @click="close"
      @wheel.prevent
      @touchmove.prevent
    ></div>

    <!-- 关闭键：浮在抽屉左外侧，正好压住顶栏那颗菜单按钮，菜单打开时它就地变成 × -->
    <button class="drx" :class="{ on: state.drawerOpen }" title="关闭菜单" @click="close">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
        <path d="M6 6l12 12M18 6L6 18" />
      </svg>
    </button>

    <aside class="drawer" :class="{ on: state.drawerOpen }">
      <div class="dr-body">
        <!-- 头部：头像直接铺在抽屉底色上，三个数字单独一条灰底 -->
        <section class="dr-hero">
          <button class="dr-user" title="账号管理" @click="openAcct">
            <div class="dr-avatar">{{ initial }}</div>
            <div class="dr-name">{{ nick }}</div>
            <svg class="dr-chev" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
          <div class="dr-stats">
            <div class="dr-stat"><b>{{ dayCount }}</b><span>本月记录天数</span></div>
            <div class="dr-stat"><b>{{ state.bills.length }}</b><span>本月笔数</span></div>
            <div class="dr-stat"><b>{{ streak }}</b><span>连续天数</span></div>
          </div>
        </section>

        <section class="dr-card">
          <div class="dr-card-h">更多功能</div>
          <div class="dr-grid">
            <button class="dr-fn" @click="goStat">
              <i><img :src="ICON.stat" alt="" /></i>
              <span>图表统计</span>
            </button>
            <button class="dr-fn" @click="openCal">
              <i><img :src="ICON.budget" alt="" /></i>
              <span>预算管理</span>
            </button>
            <button class="dr-fn" @click="openPage('asset')">
              <i><img :src="ICON.asset" alt="" /></i>
              <span>资产管理</span>
            </button>
            <button class="dr-fn" @click="openBook">
              <i><img :src="ICON.book" alt="" /></i>
              <span>账本管理</span>
            </button>
            <button class="dr-fn" @click="openPage('cat')">
              <i><img :src="ICON.cat" alt="" /></i>
              <span>分类管理</span>
            </button>
            <button class="dr-fn" @click="openPage('tag')">
              <i><img :src="ICON.tag" alt="" /></i>
              <span>标签管理</span>
            </button>
            <button class="dr-fn" @click="openPage('goal')">
              <i><img :src="ICON.goal" alt="" /></i>
              <span>攒钱计划</span>
            </button>
          </div>
        </section>

        <section class="dr-card">
          <div class="dr-card-h">快捷记账</div>
          <div class="dr-grid">
            <button class="dr-fn" @click="openPage('sched')">
              <i><img :src="ICON.sched" alt="" /></i>
              <span>定时记账</span>
            </button>
            <button class="dr-fn" @click="openPage('io')">
              <i><img :src="ICON.io" alt="" /></i>
              <span>导入导出</span>
            </button>
          </div>
        </section>

        <section class="dr-card dr-rows">
          <button class="dr-row" @click="openPage('set')">
            <i><img :src="ICON.set" alt="" /></i>
            <span>设置</span>
            <b class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M9 6l6 6-6 6" /></svg></b>
          </button>
        </section>
      </div>
    </aside>
  </div>
</template>

<script setup>
import { auth } from '../store/auth'

/* 头像和名字跟当前登录用户走 */
const nick = computed(() => (auth.user && auth.user.nickname) || '我')
const initial = computed(() => nick.value.slice(0, 1).toUpperCase())

import { computed } from 'vue'
import { fmt } from '../utils/format'
import { state, setTab, pushAiMsg, toast, openPage } from '../store/ledger'

const ICON = {
  stat: '/icons/drawer/stat.webp?v=2',
  budget: '/icons/drawer/budget.webp?v=2',
  asset: '/icons/drawer/asset.webp?v=2',
  book: '/icons/drawer/book.webp?v=2',
  cat: '/icons/drawer/cat.webp?v=2',
  tag: '/icons/drawer/tag.webp?v=2',
  goal: '/icons/drawer/goal.webp?v=2',
  sched: '/icons/drawer/sched.webp?v=2',
  io: '/icons/drawer/io.webp?v=2',
  set: '/icons/drawer/set.webp?v=2'
}

const dayCount = computed(() => new Set(state.bills.map((x) => x.billDate)).size)

const streak = computed(() => {
  const set = new Set(state.bills.map((x) => x.billDate))
  let n = 0
  const d = new Date()
  for (;;) {
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    if (!set.has(key)) break
    n++
    d.setDate(d.getDate() - 1)
  }
  return n
})

function close() {
  state.drawerOpen = false
}

/** 跳页前先收抽屉 */
function go(tab) {
  close()
  setTab(tab)
}

function soon(msg) {
  toast(msg)
}

function openAcct() {
  openPage('acctmgr')
}

function goStat() {
  openPage('stat')
}

function openBook() {
  openPage('ledger')
}

function openCal() {
  openPage('bud')
}

/** 更多功能里剩下的入口：账本 / 预算 / 攒钱 / 分类 / 标签 / 导入导出 / 定时 / 设置都走整页 */

function exportJson() {
  const data = { year: state.year, month: state.month, summary: state.summary, bills: state.bills }
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `ledger-${state.year}-${String(state.month).padStart(2, '0')}.json`
  a.click()
  URL.revokeObjectURL(a.href)
  toast('已导出本月账单')
}

/** AI 小结：沿用助手页那一条对话流，切过去就能看见 */
function aiSummary() {
  const out = state.bills.filter((x) => x.amount < 0)
  const total = out.reduce((s, x) => s + Math.abs(x.amount), 0)
  const big = out.slice().sort((a, b2) => Math.abs(b2.amount) - Math.abs(a.amount))[0]
  const d = new Date()
  const at = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  pushAiMsg({
    role: 'ai',
    at,
    text: `本月支出 ¥${fmt(total)}，共 ${out.length} 笔${big ? `，最大一笔是「${big.note || big.subName}」¥${fmt(Math.abs(big.amount))}` : ''}。节流建议：先盯住花得最多的前两个分类。`
  })
  close()
  setTab('chat')
}
</script>

<style>
/* 抽屉要压在遮罩之上，否则会被遮罩的毛玻璃糊掉 */
.drawer-stage .drawer {
  z-index: 71;
}
/* drawer-stage 整体 pointer-events:none，遮罩要单独收回点击，点空白才能收起抽屉 */
.drawer-stage .scrim {
  pointer-events: auto;
}
</style>

