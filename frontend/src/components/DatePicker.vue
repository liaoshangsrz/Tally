<template>
  <div class="dtq" :class="{ on: !!state.dtq }" @click.self="close">
    <div class="dtq-sheet" @click.stop>
      <div class="dtq-head">
        <h3>{{ state.dtq?.title || '发生时间' }}</h3>
        <button class="dtq-close" @click="close">{{ dirty ? '保存' : '关闭' }}</button>
      </div>

      <div class="dtq-card">
        <div class="dtq-month">
          <button class="dtq-ym" @click="toToday">
            <span>{{ viewY }}年{{ viewM }}月</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
          <div class="dtq-arrows">
            <button class="dtq-nav" title="上个月" :disabled="!canPrevMonth" :class="{ dis: !canPrevMonth }" @click="shiftMonth(-1)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M15 6l-6 6 6 6" />
              </svg>
            </button>
            <button class="dtq-nav" title="下个月" :disabled="!canNextMonth" :class="{ dis: !canNextMonth }" @click="shiftMonth(1)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M9 6l6 6-6 6" />
              </svg>
            </button>
          </div>
        </div>

        <div class="dtq-week">
          <span>周日</span><span>周一</span><span>周二</span><span>周三</span><span>周四</span><span>周五</span><span>周六</span>
        </div>

        <div class="dtq-grid">
          <button
            v-for="(c, i) in cells"
            :key="i"
            class="dtq-d"
            :class="{ out: !!c.outKind, td: c.key === todayKey, sel: c.key === keyOf(viewY, viewM, day), dis: c.future || c.past }"
            :disabled="c.future || c.past"
            @click="pickCell(c)"
          >
            <i>{{ c.day }}</i>
          </button>
        </div>
      </div>

      <div class="dtq-card dtq-timecard" v-if="!state.dtq?.dateOnly">
        <div class="dtq-time" :class="{ editing }">
          <span class="dtq-lab">时间</span>
          <button class="dtq-tval" @click="editing = true">{{ pad2(hh) }}:{{ pad2(mm) }}</button>
          <div class="dtq-steps">
            <div class="dtq-step">
              <button @click="stepTime('h', -1)">−</button>
              <b>{{ pad2(hh) }}</b>
              <button @click="stepTime('h', 1)">+</button>
            </div>
            <span class="dtq-colon">:</span>
            <div class="dtq-step">
              <button @click="stepTime('m', -1)">−</button>
              <b>{{ pad2(mm) }}</b>
              <button @click="stepTime('m', 1)">+</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { state, closeDtq } from '../store/ledger'
import { todayStr, pad2 } from '../utils/format'

const todayKey = todayStr()
const now = new Date()

const viewY = ref(now.getFullYear())
const viewM = ref(now.getMonth() + 1)
const day = ref(now.getDate())
const hh = ref(now.getHours())
const mm = ref(0)
const editing = ref(false)
const initDate = ref('')
const initTime = ref('')
const appliedDate = ref('')
const appliedTime = ref('')
const dirty = computed(() => appliedDate.value !== initDate.value || appliedTime.value !== initTime.value)
const dateOnly = computed(() => !!state.dtq?.dateOnly)
const allowFuture = ref(false)
const allowPast = ref(true)

const dim = (y, m) => new Date(y, m, 0).getDate()
const keyOf = (y, m, d) => `${y}-${pad2(m)}-${pad2(d)}`

/** 周日起头：上月末补齐 + 本月 + 下月头补齐 */
const cells = computed(() => {
  const lead = new Date(viewY.value, viewM.value - 1, 1).getDay()
  const total = dim(viewY.value, viewM.value)
  const prevTotal = dim(viewY.value, viewM.value - 1)
  const py = viewM.value === 1 ? viewY.value - 1 : viewY.value
  const pm = viewM.value === 1 ? 12 : viewM.value - 1
  const ny = viewM.value === 12 ? viewY.value + 1 : viewY.value
  const nm = viewM.value === 12 ? 1 : viewM.value + 1
  const list = []
  for (let i = lead - 1; i >= 0; i--) {
    const d = prevTotal - i
    const k = keyOf(py, pm, d)
    list.push({ day: d, key: k, outKind: 'prev', future: !allowFuture.value && k > todayKey, past: !allowPast.value && k < todayKey })
  }
  for (let d = 1; d <= total; d++) {
    const k = keyOf(viewY.value, viewM.value, d)
    list.push({ day: d, key: k, future: !allowFuture.value && k > todayKey, past: !allowPast.value && k < todayKey })
  }
  const tail = (7 - ((lead + total) % 7)) % 7
  for (let t = 1; t <= tail; t++) {
    const k = keyOf(ny, nm, t)
    list.push({ day: t, key: k, outKind: 'next', future: !allowFuture.value, past: !allowPast.value && k < todayKey })
  }
  return list
})

watch(
  () => state.dtq,
  (v) => {
    document.body.classList.toggle('dt-open', !!v)
    if (!v) return
    const d = String(v.date || todayStr()).split('-')
    const t = String(v.time || '00:00').split(':')
    viewY.value = Number(d[0])
    viewM.value = Number(d[1])
    day.value = Number(d[2])
    hh.value = Number(t[0]) || 0
    mm.value = Number(t[1]) || 0
    editing.value = false
    allowFuture.value = !!v.allowFuture
    allowPast.value = v.noPast ? false : true
    initDate.value = appliedDate.value = keyOf(viewY.value, viewM.value, day.value)
    initTime.value = appliedTime.value = `${pad2(hh.value)}:${pad2(mm.value)}`
  }
)

/** 原型：选日期、调时间都即时回写，只有「关闭」负责收起 */
function apply() {
  const date = keyOf(viewY.value, viewM.value, day.value)
  const time = `${pad2(hh.value)}:${pad2(mm.value)}`
  appliedDate.value = date
  appliedTime.value = time
  if (state.dtq && state.dtq.onDone) {
    state.dtq.onDone({ date, time })
  }
}

function pickCell(c) {
  if (c.future || c.past) return
  if (c.outKind === 'prev' || c.outKind === 'next') {
    const step = c.outKind === 'prev' ? -1 : 1
    viewM.value += step
    if (viewM.value < 1) {
      viewM.value = 12
      viewY.value--
    } else if (viewM.value > 12) {
      viewM.value = 1
      viewY.value++
    }
  }
  day.value = c.day
  apply()
}


const canNextMonth = computed(() => {
  if (allowFuture.value) return true
  const n = new Date()
  return viewY.value < n.getFullYear() || (viewY.value === n.getFullYear() && viewM.value < n.getMonth() + 1)
})

const canPrevMonth = computed(() => {
  if (allowPast.value) return true
  const n = new Date()
  return viewY.value > n.getFullYear() || (viewY.value === n.getFullYear() && viewM.value > n.getMonth() + 1)
})

function shiftMonth(n) {
  if (n > 0 && !canNextMonth.value) return
  if (n < 0 && !canPrevMonth.value) return
  viewM.value += n
  if (viewM.value < 1) {
    viewM.value = 12
    viewY.value--
  } else if (viewM.value > 12) {
    viewM.value = 1
    viewY.value++
  }
  day.value = Math.min(day.value, dim(viewY.value, viewM.value))
}

function toToday() {
  const d = new Date()
  viewY.value = d.getFullYear()
  viewM.value = d.getMonth() + 1
  day.value = d.getDate()
  apply()
}

function stepTime(k, step) {
  if (k === 'h') hh.value = (hh.value + step + 24) % 24
  else mm.value = (mm.value + step + 60) % 60
  apply()
}

function close() {
  closeDtq()
}

function onKey(e) {
  if (e.key === 'Escape' && state.dtq) close()
}

onMounted(() => document.addEventListener('keydown', onKey))
onUnmounted(() => document.removeEventListener('keydown', onKey))
</script>

<style>
.dtq-d.dis{opacity:.28;pointer-events:none;}
.dtq-nav.dis{opacity:.28;pointer-events:none;}
</style>
