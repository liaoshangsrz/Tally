<template>
  <div class="mp sched-page" v-show="state.page === 'sched'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>定时记账</h2>
    </div>

    <div class="mp-body">
      <p class="mp-tip">每月到点自动生成一笔账，房租、话费这种不用天天记</p>

      <div class="mg-skel" v-if="!ready"><i></i><i></i></div>

      <div class="sf-list" v-else-if="state.scheds.length">
        <div class="sc-row" v-for="s in state.scheds" :key="s.id" role="button" tabindex="0"
          :aria-label="`编辑${s.name}`" @click="startEdit(s)" @keydown.enter="startEdit(s)">
          <div class="sc-top">
            <CatIcon :sub-key="s.subKey" :name="s.subName || s.name" />
            <span class="mg-main">
              <b class="mg-n">{{ s.name }}</b>
              <small class="mg-m">每月 {{ s.dayOfMonth }} 号 · {{ s.subName || s.catName }}</small>
              <small class="mg-m sc-next" v-if="nextRun(s)">{{ s.enabled ? '下次执行' : '启用后下次执行' }}：{{ nextRun(s) }}</small>
            </span>
            <span class="mg-v">{{ s.expense ? '-¥' : '+¥' }}{{ money(s.amount) }}</span>
            <span class="sc-go"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></span>
          </div>
          <div class="sc-bot">
            <span class="sc-acc">{{ accLabel(s) }}{{ s.lastRun ? ` · 上次 ${lastText(s.lastRun)}` : '' }}</span>
            <button class="sw" :class="{ on: s.enabled }" :aria-label="s.enabled ? '停用' : '启用'" @click.stop="toggle(s)"><i></i></button>
            <button class="mg-btn" @click.stop="runNow(s)">立即执行一次</button>
            <button class="mg-x" aria-label="删除" @click.stop="del(s)">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div class="sf-empty" v-else-if="ready && !form">
        <span class="sf-empty-ic">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <rect x="3.5" y="5" width="17" height="15.5" rx="4" />
            <path d="M8 3v4M16 3v4M3.5 10h17" />
            <path d="M12 13v3l2 1.3" />
          </svg>
        </span>
        <b>还没有定时任务</b>
      </div>


      <button class="mg-add sf-add" v-if="!form" @click="startNew">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M12 6v12M6 12h12" />
        </svg>
        新建定时记账
      </button>
    </div>
    <!-- 新建 / 编辑定时记账弹层 -->
    <div class="es-layer" :class="{ on: !!form }">
      <div class="es-mask" @click="cancelForm" @wheel.prevent @touchmove.prevent></div>
      <div class="es-sheet sf-es" v-if="form">
        <div class="es-head">
          <b class="es-title">{{ editingId ? '编辑定时记账' : '新建定时记账' }}</b>
          <button class="es-x" title="关闭" @click="cancelForm">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>

        <div class="sf-seg">
          <button :class="{ on: form.expense }" @click="setKind(true)">支出</button>
          <button :class="{ on: !form.expense }" @click="setKind(false)">收入</button>
        </div>

        <div class="sf-field">
          <label class="sf-lab">名称</label>
          <div class="sf-box">
            <input v-model="form.name" maxlength="12" placeholder="比如 房租 / 话费网费" />
          </div>
        </div>

        <div class="sf-field">
          <label class="sf-lab">分类</label>
          <div class="sf-cats">
            <button
              v-for="g in groups"
              :key="g.key"
              class="sf-cat"
              :class="{ on: form.catKey === g.key }"
              @click="pickGroup(g)"
            >
              <CatIcon class="sf-cicon" :src="`/icons/lv1_${g.key}.webp`" :name="g.name" />
              <em>{{ g.name }}</em>
            </button>
          </div>
        </div>

        <div class="sf-field" v-if="subs.length">
          <label class="sf-lab">二级分类</label>
          <div class="sf-subs">
            <button
              v-for="s in subs"
              :key="s.key"
              class="sf-sub"
              :class="{ on: form.subKey === s.key }"
              @click="pickSub(s)"
            >
              <CatIcon class="sf-cicon" :sub-key="s.key" :name="s.name" />
              <em>{{ s.name }}</em>
            </button>
          </div>
        </div>

        <div class="sf-pair">
          <div class="sf-field">
            <label class="sf-lab">金额</label>
            <div class="sf-box">
              <span class="sf-pre">¥</span>
              <input v-model="form.amount" class="sf-num" type="number" inputmode="decimal" placeholder="0.00" />
            </div>
          </div>
          <div class="sf-field">
            <label class="sf-lab">每月几号</label>
            <div class="sf-box">
              <span class="sf-pre">每月</span>
              <input v-model="form.dayOfMonth" class="sf-num" type="number" inputmode="numeric" min="1" max="28" placeholder="1-28" />
              <span class="sf-suf">号</span>
            </div>
          </div>
        </div>

        <div class="sf-field">
          <label class="sf-lab">账户</label>
          <div class="sf-box sf-sel">
            <select v-model="form.account" aria-label="账户">
              <option v-if="!form.account" value="" disabled>选择账户</option>
              <option v-if="!state.accounts.length" value="">未指定账户</option>
              <option v-if="form.account && !state.accounts.some((a) => a.name === form.account)" :value="form.account">{{ form.account }}</option>
              <option v-for="a in state.accounts" :key="a.id" :value="a.name">{{ a.name }}</option>
            </select>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6 9l6 6 6-6" />
            </svg>
          </div>
        </div>

        <button class="sf-save" @click="save">保存</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import CatIcon from './CatIcon.vue'
import api from '../api'
import { fmt } from '../utils/format'
import { state, load, loadScheds, loadAccounts, toast, closePage } from '../store/ledger'

const form = ref(null)
const ready = ref(false)
const editingId = ref(null)
const draft = reactive({
  name: '',
  expense: true,
  catKey: '',
  catName: '',
  subKey: '',
  subName: '',
  amount: '',
  dayOfMonth: 1,
  account: ''
})

const groups = computed(() => (form.value && !form.value.expense ? state.cats.inc : state.cats.pay) || [])
const subs = computed(() => {
  const g = groups.value.find((x) => x.key === form.value?.catKey)
  return (g && g.subs) || []
})

watch(
  () => state.page === 'sched',
  (v) => {
    if (!v) return
    form.value = null
    editingId.value = null
    ready.value = false
    Promise.all([
      loadScheds().catch(() => {}),
      state.accounts.length ? Promise.resolve() : loadAccounts().catch(() => {})
    ]).finally(() => { ready.value = true })
  }
)

function money(v) {
  return fmt(v)
}

/** 账户必须在资产页真实存在，否则显示为未指定 */
function accLabel(s) {
  if (!s || !s.account) return '未指定账户'
  return state.accounts.some((a) => a.name === s.account) ? s.account : '未指定账户'
}

/** 下次执行日期：按每月 dayOfMonth，今天已过或本月已执行就落到下个月 */
function nextRun(s) {
  if (!s) return ''
  const now = new Date()
  const day = Math.max(1, Math.min(31, Number(s.dayOfMonth) || 1))
  let y = now.getFullYear()
  let m = now.getMonth()
  const maxD = new Date(y, m + 1, 0).getDate()
  let d = Math.min(day, maxD)
  const thisMark = `${y}-${String(m + 1).padStart(2, '0')}`
  if (d < now.getDate() || (d === now.getDate() && s.lastRun === thisMark)) {
    m += 1
    if (m > 11) {
      m = 0
      y += 1
    }
    d = Math.min(day, new Date(y, m + 1, 0).getDate())
  }
  return `${y}年${m + 1}月${d}日`
}

/** lastRun 后端存的是 2026-12 这种月标记，展示成「2026 年 12 月」 */
function lastText(v) {
  const s = String(v || '')
  const m = s.match(/^(\d{4})-(\d{2})$/)
  return m ? `${m[1]} 年 ${Number(m[2])} 月` : s.slice(0, 10)
}

function startEdit(s) {
  editingId.value = s.id
  draft.name = s.name || ''
  draft.expense = !!(Number(s.expense) || s.expense === true)
  draft.catKey = s.catKey || ''
  draft.catName = s.catName || ''
  draft.subKey = s.subKey || ''
  draft.subName = s.subName || ''
  draft.amount = s.amount != null ? String(s.amount) : ''
  draft.dayOfMonth = Number(s.dayOfMonth) || 1
  draft.account = s.account || ''
  form.value = { ...draft }
}

function cancelForm() {
  form.value = null
  editingId.value = null
}

function startNew() {
  editingId.value = null
  draft.name = ''
  draft.expense = true
  draft.catKey = ''
  draft.catName = ''
  draft.subKey = ''
  draft.subName = ''
  draft.amount = ''
  draft.dayOfMonth = 1
  draft.account = state.accounts[0] ? state.accounts[0].name : ''
  form.value = { ...draft }
  const g = (state.cats.pay || [])[0]
  if (g) pickGroup(g)
}

function setKind(expense) {
  form.value.expense = expense
  form.value.catKey = ''
  form.value.catName = ''
  form.value.subKey = ''
  form.value.subName = ''
  const g = (expense ? state.cats.pay : state.cats.inc) || []
  if (g[0]) pickGroup(g[0])
}

function pickGroup(g) {
  form.value.catKey = g.key
  form.value.catName = g.name
  const first = (g.subs && g.subs[0]) || null
  form.value.subKey = first ? first.key : g.key
  form.value.subName = first ? first.name : g.name
}

function pickSub(s) {
  form.value.subKey = s.key
  form.value.subName = s.name
}

async function save() {
  const f = form.value
  if (!f.name.trim()) return toast('给它起个名字')
  const amount = Math.abs(Number(f.amount || 0))
  if (!amount) return toast('金额要大于 0')
  const day = Math.min(28, Math.max(1, Number(f.dayOfMonth || 1)))
  const body = {
    name: f.name.trim(),
    catKey: f.catKey,
    catName: f.catName,
    subKey: f.subKey,
    subName: f.subName,
    amount,
    expense: f.expense ? 1 : 0,
    account: f.account,
    dayOfMonth: day,
    enabled: editingId.value ? (state.scheds.find((x) => x.id === editingId.value)?.enabled ?? 1) : 1,
    ledgerId: state.currentLedger
  }
  try {
    if (editingId.value) {
      await api.updateSched(editingId.value, { ...body, id: editingId.value })
      toast('定时任务已更新')
    } else {
      await api.createSched(body)
      toast('定时任务已创建')
    }
    await loadScheds()
    form.value = null
    editingId.value = null
  } catch (e) {
    toast(e.message || '保存失败')
  }
}

async function toggle(s) {
  const body = { ...s, enabled: s.enabled ? 0 : 1 }
  try {
    await api.updateSched(s.id, body)
    await loadScheds()
  } catch (e) {
    toast(e.message || '开关失败')
  }
}

async function runNow(s) {
  try {
    await api.runSched(s.id)
    await loadScheds()
    await load(state.year, state.month)
    toast(`已按「${s.name}」记了一笔`)
  } catch (e) {
    toast(e.message || '执行失败')
  }
}

async function del(s) {
  try {
    await api.removeSched(s.id)
    await loadScheds()
    toast(`已删除「${s.name}」`)
  } catch (e) {
    toast(e.message || '删除失败')
  }
}

function close() {
  closePage()
}
</script>

<style>
.sf-list{display:flex;flex-direction:column;gap:12px;}
.sc-row{border-radius:22px;padding:15px 16px;box-shadow:0 1px 2px rgba(16,20,32,.04),0 8px 22px rgba(172,148,106,.07);cursor:pointer;}
.sc-row .mg-ic{width:44px;height:44px;border-radius:50%;background:transparent;}
.sc-row .mg-ic img{width:28px;height:28px;}
.sc-row .mg-ic .fb{font-style:normal;font-size:15px;font-weight:700;color:var(--blue);}
.sc-top{gap:13px;}
.sc-go{flex:0 0 auto;width:15px;height:15px;color:#ccd2dd;}
.sc-go svg{width:15px;height:15px;}
.sf-list+.mg-skel{margin-top:4px;}
.sc-bot{gap:9px;margin-top:11px;padding-left:57px;}
.sc-next{color:var(--blue);}
.sc-acc{font-size:12.5px;}
.sf-empty{display:flex;flex-direction:column;align-items:center;gap:12px;background:var(--card);border-radius:24px;padding:34px 20px;
  box-shadow:0 1px 2px rgba(16,20,32,.04),0 8px 22px rgba(172,148,106,.07);}
.sf-empty-ic{width:58px;height:58px;border-radius:50%;background:var(--blue-soft);display:flex;align-items:center;justify-content:center;color:var(--blue);}
.sf-empty-ic svg{width:28px;height:28px;}
.sf-empty b{font-size:15px;font-weight:600;color:var(--ink);}
.sf-sheet{margin-top:12px;background:var(--card);border-radius:24px;padding:18px 16px 16px;
  display:flex;flex-direction:column;gap:14px;
  box-shadow:0 1px 2px rgba(16,20,32,.04),0 8px 22px rgba(172,148,106,.07);}
.sf-list + .sf-sheet{margin-top:12px;}
.sf-es{display:flex;flex-direction:column;gap:14px;}
.sf-es .es-head{margin-bottom:2px;}
.sf-add{margin-top:12px;}
.sf-head{display:flex;align-items:center;justify-content:space-between;padding:0 2px;}
.sf-head b{font-size:16px;font-weight:700;color:var(--ink);letter-spacing:-.01em;}
.sf-cancel{font-size:13.5px;font-weight:600;color:var(--g1);padding:4px 2px;}
.sf-cancel:active{color:var(--ink);}
.sf-seg{display:inline-flex;align-self:flex-start;background:var(--fill);border-radius:12px;padding:3px;}
.sf-seg button{height:32px;padding:0 18px;border-radius:9px;font-size:14px;font-weight:600;color:var(--muted);transition:.16s;}
.sf-seg button.on{background:var(--card);color:var(--blue-ink);box-shadow:0 2px 6px rgba(12,16,28,.08);}
.sf-field{display:flex;flex-direction:column;gap:7px;min-width:0;}
.sf-lab{font-size:12.5px;font-weight:600;color:var(--g1);padding-left:2px;}
.sf-box{display:flex;align-items:center;gap:7px;height:46px;padding:0 14px;border-radius:14px;background:var(--fill);border:1.5px solid transparent;transition:.16s;}
.sf-box:focus-within{background:var(--card);border-color:rgba(59,110,245,.45);box-shadow:0 4px 14px rgba(59,110,245,.10);}
.sf-box input{flex:1;min-width:0;height:100%;font-size:15px;color:var(--ink);background:none;font-variant-numeric:tabular-nums;}
.sf-box input::placeholder{color:#aeb3bd;}
.sf-pre,.sf-suf{flex:0 0 auto;font-size:13.5px;font-weight:600;color:var(--g1);}
.sf-pre{font-size:15px;color:var(--blue-ink);}
.sf-num{text-align:left;}
.sf-cats,.sf-subs{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px 2px;}
.sf-cat,.sf-sub{display:flex;flex-direction:column;align-items:center;gap:5px;min-width:0;}
.sf-cicon{width:46px;height:46px;border-radius:50%;background:transparent;transition:.16s;}
.sf-cicon img{width:30px;height:30px;}
.sf-cicon .fb{font-style:normal;font-size:14px;font-weight:700;color:var(--blue);}
.sf-cat em,.sf-sub em{font-style:normal;font-size:11.5px;line-height:16px;font-weight:500;color:var(--ink2);max-width:100%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;transition:.16s;}
.sf-cat.on .sf-cicon,.sf-sub.on .sf-cicon{background:var(--blue-soft);box-shadow:inset 0 0 0 2px var(--blue);}
.sf-cat.on em,.sf-sub.on em{color:var(--blue-ink);font-weight:700;}
.sf-pair{display:grid;grid-template-columns:1fr 1fr;gap:10px;}
.sf-sel{position:relative;padding-right:38px;}
.sf-sel select{flex:1;min-width:0;width:100%;height:100%;font-size:15px;color:var(--ink);background:none;
  appearance:none;-webkit-appearance:none;font-weight:500;}
.sf-sel svg{position:absolute;right:13px;top:50%;transform:translateY(-50%);width:16px;height:16px;color:var(--g2);pointer-events:none;}
.sf-save{height:50px;width:100%;margin-top:2px;border-radius:999px;
  background:var(--blue);color:#fff;font-size:16px;font-weight:700;
  box-shadow:0 8px 20px rgba(47,91,224,.26);transition:.16s;}
.sf-save:active{transform:scale(.995);}
</style>

<style>
.sw{width:42px;height:26px;border-radius:999px;background:var(--blue-soft);padding:3px;flex-shrink:0;transition:background .22s ease;}
.sw i{display:block;width:20px;height:20px;border-radius:50%;background:var(--card);
  box-shadow:0 1px 3px rgba(12,16,28,.18);transition:transform .22s cubic-bezier(.34,1.4,.5,1);}
.sw.on{background:var(--blue);}
.sw.on i{transform:translateX(16px);}
</style>
