<template>
  <div class="mp" v-show="state.page === 'goal'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>攒钱计划</h2>
    </div>

    <div class="mp-body">
      <div class="mg-skel" v-if="!ready"><i></i><i></i></div>
      <div class="mg-list" :class="{ empty: ready && !state.goals.length }" v-else>
          <div class="mg-row gl-row" v-for="g in state.goals" :key="g.id">
            <span class="mg-ic">
              <img src="/icons/drawer/goal.webp?v=2" alt="" />
            </span>
            <span class="mg-main">
              <b class="mg-n">{{ g.name }}</b>
              <small class="mg-m">已存 ¥{{ money(g.saved) }} / 目标 ¥{{ money(g.target) }}</small>
              <small class="mg-m gl-prog">已攒 {{ donePct(g) }}% · {{ remain(g) > 0 ? '还差 ¥' + money(remain(g)) : '已达成目标' }}</small>
              <small class="mg-m" v-if="g.deadline">截止 {{ g.deadline }}</small>
              <span class="mg-bar"><i :style="{ width: pct(g) + '%' }"></i></span>
            </span>
            <button class="mg-btn" @click="startDeposit(g)">存入</button>
            <button class="mg-x" aria-label="删除" @click="del(g)">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            </button>
          </div>
          <button class="mg-add" @click="startNew">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 6v12M6 12h12" />
            </svg>
            新建攒钱计划
          </button>
          <div class="mg-empty" v-if="ready && !state.goals.length">还没有攒钱计划，先立一个目标</div>
        </div>
    </div>

    <!-- 存入 / 取出弹层 -->
    <div class="es-layer" :class="{ on: !!deposit }">
      <div class="es-mask" @click="deposit = null" @wheel.prevent @touchmove.prevent></div>
      <div class="es-sheet" v-if="deposit">
        <div class="es-head">
          <b class="es-title">{{ deposit.name }}</b>
          <button class="es-x" title="关闭" @click="deposit = null">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>
        <div class="es-sub">已存 ¥{{ money(deposit.saved) }}</div>
        <div class="es-amtbox">
          <span>¥</span>
          <input ref="amountEl" v-model="amount" type="number" inputmode="decimal" placeholder="请输入金额" @keydown.enter="doDeposit(1)" />
        </div>
        <div class="es-acts">
          <button class="es-btn" @click="deposit = null">取消</button>
          <button class="es-btn" @click="doDeposit(-1)">取出</button>
          <button class="es-btn primary" @click="doDeposit(1)">存入</button>
        </div>
      </div>
    </div>

    <!-- 新建 / 编辑计划弹层 -->
    <div class="es-layer" :class="{ on: !!form }">
      <div class="es-mask" @click="form = null" @wheel.prevent @touchmove.prevent></div>
      <div class="es-sheet goal-sheet" v-if="form">
        <div class="es-head">
          <b class="es-title">{{ form.id ? '编辑计划' : '新建攒钱计划' }}</b>
          <button class="es-x" title="关闭" @click="form = null">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>
        <div class="goal-cols">
          <div class="goal-left">
            <div class="es-form">
              <label class="goal-field">
                <span class="goal-lab">计划名称</span>
                <input ref="nameEl" v-model="form.name" class="es-input" maxlength="12" placeholder="比如 寒假回家机票" />
              </label>
              <label class="goal-field">
                <span class="goal-lab">目标金额</span>
                <input v-model="form.target" class="es-input" type="number" inputmode="decimal" placeholder="输入金额" />
              </label>
              <button type="button" class="es-input es-date" :class="{ empty: !form.deadline }" aria-label="截止日期" @click="pickDeadline">
                <span>{{ form.deadline || '选择截止日期' }}</span>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3.5" y="5" width="17" height="15.5" rx="3.5" />
                  <path d="M8 3v4M16 3v4M3.5 10h17" />
                </svg>
              </button>
            </div>
            <div class="es-acts">
              <button class="es-btn" @click="form = null">取消</button>
              <button class="es-btn primary" @click="save">保存</button>
            </div>
          </div>

          <div class="goal-cal">
            <div class="goal-cal-head">
              <span class="goal-cal-lab">截止日期</span>
              <span class="goal-cal-val" :class="{ empty: !form.deadline }">{{ form.deadline || '未选择' }}</span>
            </div>
            <div class="dtq-card goal-cal-card">
              <div class="dtq-month">
                <span class="dtq-ym goal-cal-ym">{{ gcY }}年{{ gcM }}月</span>
                <div class="dtq-arrows">
                  <button class="dtq-nav" title="上个月" :disabled="!gcCanPrev" :class="{ dis: !gcCanPrev }" @click="gcShift(-1)">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M15 6l-6 6 6 6" />
                    </svg>
                  </button>
                  <button class="dtq-nav" title="下个月" @click="gcShift(1)">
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
                  v-for="(c, i) in gcCells"
                  :key="i"
                  class="dtq-d"
                  :class="{ out: !!c.outKind, td: c.key === todayKey, sel: c.key === form.deadline, dis: c.past }"
                  :disabled="c.past"
                  @click="gcPick(c)"
                >
                  <i>{{ c.day }}</i>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import api from '../api'
import { state, loadGoals, toast, closePage, openDtq } from '../store/ledger'
import { fmt, todayStr, pad2 } from '../utils/format'

const todayKey = todayStr()
const gcY = ref(new Date().getFullYear())
const gcM = ref(new Date().getMonth() + 1)
const gcDim = (y, m) => new Date(y, m, 0).getDate()
const gcKey = (y, m, d) => `${y}-${pad2(m)}-${pad2(d)}`
const gcCanPrev = computed(() => {
  const n = new Date()
  return gcY.value > n.getFullYear() || (gcY.value === n.getFullYear() && gcM.value > n.getMonth() + 1)
})
const gcCells = computed(() => {
  const lead = new Date(gcY.value, gcM.value - 1, 1).getDay()
  const total = gcDim(gcY.value, gcM.value)
  const prevTotal = gcDim(gcY.value, gcM.value - 1)
  const py = gcM.value === 1 ? gcY.value - 1 : gcY.value
  const pm = gcM.value === 1 ? 12 : gcM.value - 1
  const ny = gcM.value === 12 ? gcY.value + 1 : gcY.value
  const nm = gcM.value === 12 ? 1 : gcM.value + 1
  const list = []
  for (let i = lead - 1; i >= 0; i--) {
    const d = prevTotal - i
    const k = gcKey(py, pm, d)
    list.push({ day: d, key: k, outKind: 'prev', past: k < todayKey })
  }
  for (let d = 1; d <= total; d++) {
    const k = gcKey(gcY.value, gcM.value, d)
    list.push({ day: d, key: k, past: k < todayKey })
  }
  const tail = (7 - ((lead + total) % 7)) % 7
  for (let t = 1; t <= tail; t++) {
    const k = gcKey(ny, nm, t)
    list.push({ day: t, key: k, outKind: 'next', past: k < todayKey })
  }
  return list
})

const deposit = ref(null)
const form = ref(null)
const ready = ref(false)
const amount = ref('')
const amountEl = ref(null)
const nameEl = ref(null)
const draft = reactive({ id: null, name: '', target: '', deadline: '' })

watch(
  () => state.page === 'goal',
  (v) => {
    if (!v) return
    deposit.value = null
    form.value = null
    ready.value = false
    loadGoals().catch(() => {}).finally(() => { ready.value = true })
  }
)

function money(v) {
  return fmt(v)
}

function remain(g) {
  return Math.max(0, (Number(g.target) || 0) - (Number(g.saved) || 0))
}

function donePct(g) {
  return Math.min(100, Math.round((Number(g.saved) || 0) / Math.max(1, Number(g.target) || 1) * 100))
}

function pct(g) {
  const t = Number(g.target) || 0
  if (!t) return 0
  return Math.min(100, Math.round((Number(g.saved) / t) * 100))
}

function syncGc() {
  const p = String(form.value?.deadline || todayKey).split('-')
  gcY.value = Number(p[0]) || new Date().getFullYear()
  gcM.value = Number(p[1]) || new Date().getMonth() + 1
}

function gcShift(n) {
  if (n < 0 && !gcCanPrev.value) return
  gcM.value += n
  if (gcM.value < 1) {
    gcM.value = 12
    gcY.value--
  } else if (gcM.value > 12) {
    gcM.value = 1
    gcY.value++
  }
}

function gcPick(c) {
  if (c.past) return
  if (c.outKind === 'prev') gcShift(-1)
  else if (c.outKind === 'next') gcShift(1)
  form.value.deadline = c.key
}

function startNew() {
  draft.id = null
  draft.name = ''
  draft.target = ''
  draft.deadline = ''
  form.value = { ...draft }
  syncGc()
  nextTick(() => nameEl.value?.focus())
}

function pickDeadline() {
  openDtq(form.value.deadline || '', '00:00', ({ date }) => {
    form.value.deadline = date
    syncGc()
  }, { title: '截止日期', dateOnly: true, allowFuture: true, noPast: true })
}

function startDeposit(g) {
  form.value = null
  deposit.value = { id: g.id, name: g.name, saved: g.saved }
  amount.value = ''
  nextTick(() => amountEl.value?.focus())
}

async function doDeposit(sign) {
  const val = Math.abs(Number(amount.value || 0))
  if (!val) return toast('先填个金额')
  try {
    await api.depositGoal(deposit.value.id, sign * val)
    await loadGoals()
    deposit.value = null
    amount.value = ''
    toast(sign > 0 ? `已存入 ¥${val}` : `已取出 ¥${val}`)
  } catch (e) {
    toast(e.message || '操作失败')
  }
}

async function save() {
  const name = form.value.name.trim()
  if (!name) return toast('计划名不能为空')
  const target = Number(form.value.target || 0)
  if (target <= 0) return toast('目标金额要大于 0')
  const body = { name, target, deadline: form.value.deadline || null }
  try {
    if (form.value.id) await api.updateGoal(form.value.id, body)
    else await api.createGoal(body)
    await loadGoals()
    form.value = null
    toast('已保存')
  } catch (e) {
    toast(e.message || '保存失败')
  }
}

async function del(g) {
  try {
    await api.removeGoal(g.id)
    await loadGoals()
    toast(`已删除「${g.name}」`)
  } catch (e) {
    toast(e.message || '删除失败')
  }
}

function close() {
  closePage()
}
</script>

<style>
.gl-row {
  align-items: flex-start;
  padding-top: 12px;
  padding-bottom: 12px;
}
.gl-row .mg-ic {
  margin-top: 1px;
}
.gl-row .mg-bar {
  display: block;
  max-width: 170px;
}
.gl-row .mg-m {
  white-space: normal;
  line-height: 1.45;
}
.mg-list .mg-add{margin-top:1px;}
.mg-list.empty .mg-add{order:-1;margin-top:0;}
.mg-list.empty .mg-empty{padding:16px 0 0;}
.goal-cal{display:none;}
.goal-field{display:flex;flex-direction:column;gap:7px;}
.goal-lab{font-size:12.5px;color:var(--g1);font-weight:500;padding-left:2px;}
.goal-sheet .es-input{
  background:var(--fill);
  box-shadow:inset 0 0 0 1px var(--line),0 1px 2px rgba(12,16,28,.03);
  transition:background .18s,box-shadow .18s;
}
.goal-sheet .es-input:focus,
.goal-sheet .es-input:focus-visible{
  background:var(--card2);
  box-shadow:inset 0 0 0 1.5px var(--blue),0 0 0 3px var(--blue-soft);
}
.goal-sheet .es-date{background:var(--fill);box-shadow:inset 0 0 0 1px var(--line),0 1px 2px rgba(12,16,28,.03);}
.goal-sheet .es-btn{
  background:transparent;color:var(--ink2);
  box-shadow:inset 0 0 0 1px var(--line);
  transition:background .18s,box-shadow .18s,transform .16s,filter .18s;
}
.goal-sheet .es-btn:hover{background:var(--fill);}
.goal-sheet .es-btn:active{transform:scale(.985);}
.goal-sheet .es-btn.primary{
  background:linear-gradient(135deg,var(--blue),var(--violet));
  color:#fff;box-shadow:0 8px 20px -8px rgba(59,110,245,.65);
}
.goal-sheet .es-btn.primary:hover{background:linear-gradient(135deg,var(--blue),var(--violet));filter:brightness(1.06);}
@media (min-width:760px){
  .es-sheet.goal-sheet{width:min(820px, calc(100vw - 64px));}
  .goal-cols{display:flex;gap:24px;align-items:stretch;}
  .goal-left{flex:1;min-width:0;display:flex;flex-direction:column;padding-right:24px;border-right:1px solid var(--line);}
  .goal-left .es-date{display:none;}
  .goal-left .es-acts{margin-top:auto;padding-top:22px;}
  .goal-cal{display:block;flex:0 0 326px;width:326px;align-self:flex-start;}
  .goal-cal-head{display:flex;align-items:center;justify-content:space-between;padding:0 2px;margin-bottom:8px;}
  .goal-cal-lab{font-size:13px;color:var(--g1);font-weight:500;}
  .goal-cal-val{font-size:13px;font-weight:600;color:var(--muted);font-variant-numeric:tabular-nums;}
  .goal-cal-val:not(.empty){color:var(--blue-ink);}
  .goal-cal .goal-cal-card{
    background:var(--fill);padding:16px 14px 12px;border-radius:18px;
    box-shadow:inset 0 0 0 1px var(--line);
  }
  .goal-cal-ym svg{display:none;}
  .goal-cal .dtq-nav{transition:background .16s,color .16s;}
  .goal-cal .dtq-nav:hover{background:var(--card);color:var(--ink);}
  .goal-cal .dtq-nav:active{background:var(--blue-soft);color:var(--blue-ink);}
}
</style>

<style>
.gl-prog{color:var(--blue);font-weight:550;}
</style>
