<template>
  <div class="block-head">
    <button class="bh-open" @click="openDt()">
      记录明细
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
    </button>
  </div>

  <div id="homeRec">
    <div v-if="!shown.length" class="dtp-empty">这个月还没有记录</div>

    <template v-for="(g, idx) in shown" :key="g.key">
      <div v-if="idx === 0 || g.key.slice(0, 7) !== shown[idx - 1].key.slice(0, 7)" class="month-sep">
        <span>{{ g.key.slice(0, 4) }}年{{ Number(g.key.slice(5, 7)) }}月</span>
      </div>
      <div class="day-group">
      <div class="day-head">
        <div class="d">{{ g.title }} <em>{{ g.weekday }}</em></div>
        <div class="s">支 ¥{{ fmt(g.pay) }} ｜ 收 ¥{{ fmt(g.inc) }}</div>
      </div>
      <div class="day-body">
        <button
          v-for="b in g.list"
          :key="b.id"
          class="rec"
          :class="{ tapped: tapped === b.id, 'press-on': pressing === b.id, 'ctx-on': !!ctx && ctx.bill.id === b.id }"
          @pointerdown="onDown($event, b)"
          @pointerup="onUp"
          @pointercancel="onUp"
          @pointerleave="onUp"
          @pointermove="onMove"
          @click="onClick(b)"
          @contextmenu.prevent="openCtx($event, b)"
        >
          <span class="rec-ico pic">
            <CatIcon :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" />
          </span>
          <div class="rec-main">
            <div class="rec-title">{{ b.note || b.subName }}</div>
            <div class="rec-sub">
              <span class="rec-sub-txt">{{ b.billTime }} ｜ {{ b.subName }}</span>
              <span v-for="t in billTags(b)" :key="t" class="rec-tag">
                <i :style="{ background: tagColor(t) }"></i>{{ t }}
              </span>
            </div>
          </div>
          <div class="rec-amt" :class="{ in: b.amount > 0 }">{{ money(b.amount) }}</div>
        </button>
      </div>
      </div>
    </template>

    <div v-if="hasMore" ref="moreEl" class="home-more">
      {{ state.older.loading ? '加载中…' : '继续下滑加载更早的记录' }}
    </div>
  </div>

  <!-- 回到顶部 -->
  <button class="to-top" :class="{ on: showTop }" title="回到顶部" @click="toTop">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
      <path d="M12 19V6M6 12l6-6 6 6" />
    </svg>
  </button>

  <!-- 长按菜单 -->
  <div v-if="ctx" class="ctx-mask" @click="ctx = null" @contextmenu.prevent></div>
  <div v-if="ctx" class="dtp-ctx" :style="{ left: ctx.x + 'px', top: ctx.y + 'px' }">
    <button @click="edit">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
        <path d="M4 20h4L19 9l-4-4L4 16z" /><path d="M14 6l4 4" />
      </svg>
      编辑
    </button>
    <button class="danger" @click="del">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
        <path d="M4 7h16M9 7V5h6v2M7 7l1 13h8l1-13" />
      </svg>
      删除
    </button>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import CatIcon from './CatIcon.vue'
import { state, groups, homeGroups, loadOlder, loadTags, removeBillWithUndo, openDetail, openDt, toast } from '../store/ledger'
import { fmt, money } from '../utils/format'
import { tagList } from '../utils/tags'

const ctx = ref(null)
const tagColorMap = computed(() => {
  const m = {}
  for (const t of state.tags || []) if (t && t.name) m[t.name] = t.color || '#8E9AAB'
  return m
})
function billTags(b) {
  return tagList(b && b.tag)
}
function tagColor(name) {
  return tagColorMap.value[name] || '#8E9AAB'
}
/* 手指按下的那一瞬间就高亮，不等 430ms 判定 */
const pressing = ref(null)
let timer = 0
/* 只有明显划动才取消长按，否则按住时的抖动会误清高亮和计时 */
let downX = 0
let downY = 0
let longPressed = false
/* 点完图标弹一下：给一次 340ms 的确认动画 */
const tapped = ref(null)
let tapTimer = 0

/* 增量加载：先出 3 天，滑到底再补 3 天；本月滑完就往上补一个月，补到哪算哪 */
const PAGE = 3
const page = ref(PAGE)
const shown = computed(() => homeGroups.value.slice(0, page.value))
const showTop = ref(false)
const moreEl = ref(null)
let busy = false
let pumpTimer = 0

/* 还有没渲染的天，或者还有没拉过的更早月份；加载中也要留着这一条，否则底部的钩子会自己消失 */
const hasMore = computed(() => shown.value.length < homeGroups.value.length || !state.older.done)

watch(groups, () => {
  page.value = PAGE
})

let lastY = null
let topTimer = 0

function nearBottom() {
  return window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 180
}

function onScroll() {
  const y = window.scrollY
  if (y <= 480 || document.body.classList.contains('dt-open') || nearBottom()) {
    showTop.value = false
    clearTimeout(topTimer)
  } else {
    /* 往下滚先收起来，别挡着正在看的账单；往回滚或停下再露出来 */
    if (lastY === null || y < lastY - 1) showTop.value = true
    else if (y > lastY + 1) showTop.value = false
    clearTimeout(topTimer)
    topTimer = setTimeout(() => {
      if (window.scrollY > 480 && !document.body.classList.contains('dt-open') && !nearBottom()) showTop.value = true
    }, 400)
  }
  lastY = y
  pump()
}

/**
 * 只往前挪一屏：先多渲染 3 天，天用完了才去拉上一个月。
 * 一次不推进太多，几千条不会一口气塞进 DOM。
 */
async function pump() {
  if (busy) return
  const el = moreEl.value
  if (!el) return
  if (el.getBoundingClientRect().top > window.innerHeight + 240) return
  busy = true
  try {
    if (page.value < homeGroups.value.length) {
      page.value += PAGE
    } else if (!state.older.loading && !state.older.done) {
      await loadOlder()
    }
  } finally {
    busy = false
    /* 新补的月份也没填满一屏时接着补，直到真的到底 */
    clearTimeout(pumpTimer)
    if (hasMore.value) pumpTimer = setTimeout(pump, 120)
  }
}

function toTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  if (!state.tagsLoaded) loadTags().catch(() => {})
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
  pump()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  clearTimeout(tapTimer)
  clearTimeout(pumpTimer)
  clearTimeout(topTimer)
})

function onDown(e, b) {
  longPressed = false
  clearTimeout(timer)
  downX = e.clientX
  downY = e.clientY
  /* 右键交给 contextmenu，不进按下态也不起长按计时 */
  if (e.button !== 0) {
    pressing.value = null
    return
  }
  pressing.value = b.id
  const x = Math.min(e.clientX, window.innerWidth - 150)
  const y = Math.min(e.clientY, window.innerHeight - 140)
  timer = setTimeout(() => {
    longPressed = true
    ctx.value = { x, y, bill: b }
  }, 430)
}

/** 桌面端右键：直接等价于长按，位置贴着指针 */
function openCtx(e, b) {
  clearTimeout(timer)
  longPressed = true
  pressing.value = null
  const x = Math.min(e.clientX, window.innerWidth - 150)
  const y = Math.min(e.clientY, window.innerHeight - 140)
  ctx.value = { x, y, bill: b }
}

function onUp(e) {
  clearTimeout(timer)
  pressing.value = null
  /* 右键不产生 click，这里把标记清掉，免得吞掉下一次左键点击 */
  if (e && e.button === 2) longPressed = false
}

/** 手指移动超过 8px 才算划动，取消按住态 */
function onMove(e) {
  if (Math.abs(e.clientX - downX) > 8 || Math.abs(e.clientY - downY) > 8) onUp()
}

function onClick(b) {
  if (longPressed) {
    longPressed = false
    return
  }
  tapped.value = b.id
  clearTimeout(tapTimer)
  tapTimer = setTimeout(() => (tapped.value = null), 360)
  openDetail(b)
}

function edit() {
  openDetail(ctx.value.bill)
  ctx.value = null
}


async function del() {
  const b = ctx.value.bill
  ctx.value = null
  // 删除直接生效，靠 4.2 秒的撤销条兜底，不再弹二次确认
  try {
    await removeBillWithUndo(b)
  } catch (e) {
    toast(e.message || '删除失败')
  }
}
</script>

<style>
.ctx-mask {
  position: fixed;
  inset: 0;
  z-index: 149;
  background: transparent;
}
</style>
