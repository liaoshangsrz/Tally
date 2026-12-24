<template>
  <nav class="tabbar">
    <span class="tab-ind" :class="{ 'no-anim': noAnim }" :style="indStyle"></span>

    <button
      :ref="(el) => setEl(el, 'record')"
      class="tab"
      :class="{ active: state.tab === 'record' }"
      @click="go('record')"
    >
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
        <!-- 选中时从中心弹出来的淡蓝实心垫片，压在线条下面 -->
        <g class="tab-fill">
          <rect x="3.6" y="5.2" width="16.8" height="14.6" rx="3.6" />
        </g>
        <rect x="3.6" y="5.2" width="16.8" height="14.6" rx="3.6" />
        <path d="M8.2 3.2v3.6M15.8 3.2v3.6" />
        <path d="M10.1 9.7l1.9 2.5 1.9-2.5M12 12.2v4.1M10 13.2h4M10 15.2h4" />
      </svg>
      <span>账单</span>
    </button>

    <!-- AI：四角星只勾轮廓，与「账单」同一套 1.7 描边圆头 -->
    <button
      v-if="aiOn"
      :ref="(el) => setEl(el, 'chat')"
      class="tab"
      :class="{ active: state.tab === 'chat' }"
      @click="go('chat')"
    >
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
        <g class="tab-fill">
          <path d="M13.4 8.2q1.7 4.2 5.9 5.9-4.2 1.7-5.9 5.9-1.7-4.2-5.9-5.9 4.2-1.7 5.9-5.9z" />
          <path d="M6 3.2q.8 2.2 3 3-2.2.8-3 3-.8-2.2-3-3 2.2-.8 3-3z" />
        </g>
        <path d="M13.4 8.2q1.7 4.2 5.9 5.9-4.2 1.7-5.9 5.9-1.7-4.2-5.9-5.9 4.2-1.7 5.9-5.9z" />
        <path d="M6 3.2q.8 2.2 3 3-2.2.8-3 3-.8-2.2-3-3 2.2-.8 3-3z" />
      </svg>
      <span>助手</span>
    </button>

    <button
      :ref="(el) => setEl(el, 'me')"
      class="tab"
      :class="{ active: state.tab === 'me' || state.tab === 'profile' }"
      @click="go('me')"
    >
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
        <g class="tab-fill">
          <circle cx="12" cy="7.6" r="3.6" />
          <rect x="5.2" y="13.4" width="13.6" height="6.6" rx="3.3" />
        </g>
        <circle cx="12" cy="7.6" r="3.6" />
        <rect x="5.2" y="13.4" width="13.6" height="6.6" rx="3.3" />
      </svg>
      <span>我的</span>
    </button>
  </nav>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { state, setTab } from '../store/ledger'
import { aiOff } from '../store/auth'

/* 演示账号和关掉 AI 的用户看不到「助手」这一格 */
const aiOn = computed(() => !aiOff())

const els = {}
const ind = ref({ x: 0, y: 0, w: 0, h: 0 })
const noAnim = ref(true)

const indStyle = computed(() => ({
  transform: `translate3d(${ind.value.x}px, ${ind.value.y}px, 0)`,
  width: ind.value.w + 'px',
  height: ind.value.h + 'px',
  opacity: ind.value.w ? 1 : 0
}))

function setEl(el, k) {
  if (el) els[k] = el
  else delete els[k]
}

/**
 * 用 tab 名而不是序号找元素：中间那格可能整颗不渲染，
 * 按下标存会出现「明明点的是我的、胶囊却滑到助手」。
 */
function currentKey() {
  if (state.tab === 'profile' || state.tab === 'me') return 'me'
  if (state.tab === 'chat' && aiOn.value) return 'chat'
  return 'record'
}

/** 量当前 tab 的盒子，胶囊靠 transform + width 滑过去 */
function measure() {
  const el = els[currentKey()]
  if (!el || !el.offsetWidth) return
  ind.value = { x: el.offsetLeft, y: el.offsetTop, w: el.offsetWidth, h: el.offsetHeight }
}

/**
 * 图标「自己画一遍」：按下时按路径长度做一次描边收拢，
 * 三段错开 45ms，配合 .tab-fill 的弹入读起来就是一次状态切换。
 */
function playDraw(k) {
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
  const el = els[k]
  const svg = el?.querySelector('svg')
  if (!svg) return
  const shapes = [...svg.querySelectorAll('rect, circle, path')].filter((s) => !s.closest('.tab-fill'))
  shapes.forEach((s, i) => {
    let len = 0
    try {
      len = s.getTotalLength()
    } catch {
      return
    }
    if (!len) return
    const a = s.animate(
      [
        { strokeDasharray: `${len}`, strokeDashoffset: `${len}` },
        { strokeDasharray: `${len}`, strokeDashoffset: '0' }
      ],
      { duration: 250, delay: i * 28, easing: 'cubic-bezier(.33,0,.2,1)', fill: 'both' }
    )
    a.onfinish = () => a.cancel()
  })
}

/** 首次挂载和窗口变化时先无动画落位，再打开过渡 */
function remeasure() {
  noAnim.value = true
  measure()
  nextTick(() => requestAnimationFrame(() => (noAnim.value = false)))
}

function go(k) {
  setTab(k)
}

watch(
  () => state.tab,
  () => {
    nextTick(() => {
      measure()
      playDraw(currentKey())
    })
  }
)

/* AI 被关掉的瞬间如果正停在助手页，先送回账单页，别留一个空壳 */
watch(aiOn, (v) => {
  if (!v && state.tab === 'chat') setTab('record')
  nextTick(remeasure)
})

onMounted(() => {
  remeasure()
  window.addEventListener('resize', remeasure)
})

onBeforeUnmount(() => window.removeEventListener('resize', remeasure))
</script>