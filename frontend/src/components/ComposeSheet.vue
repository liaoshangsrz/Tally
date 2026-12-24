<template>
  <div class="cpanel" :class="{ on: state.composeOpen }">
    <div class="cpanel-scrim" @click="close"></div>

    <div class="mbs" :class="{ focusing: !!cat && cat.subs.length > 0 && !subClosed }">
      <div class="mbs-top">
        <div class="mbs-head">
          <div class="mbs-seg">
            <button :class="{ on: type === 'pay' }" @click="switchType('pay')">支出</button>
            <button :class="{ on: type === 'inc' }" @click="switchType('inc')">收入</button>
          </div>
          <div class="mbs-acts">
            <button v-if="aiOn" class="mbs-ai" @click="openAi">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 8.5h13l-3.2-3.2M20 15.5H7l3.2 3.2" />
              </svg>
              AI 助手
            </button>
            <button class="cp-x" title="关闭" @click="close">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div class="mbs-scroll" @scroll.passive="placeSub">
        <div class="mbs-lv1">
          <button
            v-for="c in cats"
            :key="c.key"
            class="mbs-l1"
            :class="{ on: cat && cat.key === c.key }"
            @click="pickCat(c)"
          >
            <span class="mbs-ico">
              <CatPic :key="iconOf(c)" :src="iconOf(c)" :name="labelOf(c)" :class="{ sub: !!pickedSub(c) }" />
            </span>
            <em>{{ labelOf(c) }}</em>
          </button>
        </div>
      </div>

      <!-- 二级分类：浮层气泡，贴在选中项正下方（放在滚动区外，才不会被裁掉） -->
      <div
        v-if="cat && cat.subs.length && !subClosed"
        class="mbs-sub"
        :style="{ top: subTop + 'px', '--tip': tipX + 'px' }"
      >
        <div class="mbs-sgrid">
          <button
            v-for="s in cat.subs"
            :key="s.key"
            class="mbs-s"
            :class="{ on: sub && sub.key === s.key }"
            @click="pickSub(s)"
          >
            <span class="mbs-ico mbs-sico">
              <CatPic :sub-key="s.key" :name="s.name" />
            </span>
            <em>{{ s.name }}</em>
          </button>
        </div>
      </div>

      <div class="mbs-fields">
        <button class="mbs-f" @click="pickDate">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <rect x="3.5" y="5" width="17" height="15" rx="3" /><path d="M8 3v4M16 3v4M3.5 10h17" />
          </svg>
          <span>{{ dateLabel }}</span>
        </button>
        <button class="mbs-f" @click="pickBook">
          <BookIcon v-if="bookIcon" class="mbs-bico" :name="bookIcon" :size="15" :alt="bookLabel" />
          <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 4h11l3 3v13H5z" /><path d="M9 8h6M9 12h6M9 16h4" />
          </svg>
          <span>{{ bookLabel }}</span>
        </button>
        <button class="mbs-f" @click="pickAccount">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 8a2 2 0 012-2h12a2 2 0 012 2v9a2 2 0 01-2 2H6a2 2 0 01-2-2z" /><path d="M4 11h16" /><circle cx="16.5" cy="14.5" r="1.2" />
          </svg>
          <span>{{ account }}</span>
        </button>
        <button class="mbs-f mbs-tagf" @click="pickTag">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 5.5h7.6l8 8-6.1 6.1-8-8z" /><circle cx="8.4" cy="9" r="1.1" />
          </svg>
          <span v-if="!tagNames.length">标签</span>
          <span v-else class="mbs-tagwrap">
            <span v-for="t in tagNames" :key="t" class="mbs-tagitem">
              <i :style="{ background: tagColor(t) }"></i>{{ t }}
            </span>
          </span>
        </button>
        <button class="mbs-f" :class="{ on: countFlow }" @click="countFlow = !countFlow">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <rect x="3.5" y="4.5" width="17" height="15" rx="3" /><path class="tk" d="M8 12.2l2.6 2.6 5.2-5.4" />
          </svg>
          <span>计入收支</span>
        </button>
        <button v-if="type === 'pay'" class="mbs-f" :class="{ on: inBudget }" @click="inBudget = !inBudget">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="8.6" /><path class="tk" d="M8.4 12.2l2.5 2.5 4.7-4.9" />
          </svg>
          <span>计入预算</span>
        </button>
      </div>

      <div class="mbs-amt">
        <div class="mbs-num">
          <span class="cur">¥</span><b>{{ amount || '0.00' }}</b><span class="cny">CNY</span>
        </div>
        <input
          v-model="note"
          class="mbs-note"
          placeholder="点击填写备注信息"
          @focus="onNoteFocus"
          @blur="onNoteBlur"
        />
      </div>

      <div class="mbs-pad">
        <button
          v-for="k in keys"
          :key="k.k"
          class="mbs-key"
          :class="{ fn: k.fn, ok: k.k === 'done' }"
          :disabled="k.k === 'done' && !canDone"
          :aria-disabled="k.k === 'done' && !canDone"
          @click="press(k.k)"
        >
          <svg v-if="k.k === 'back'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9.5 5H20v14H9.5L3 12z" /><path d="M12 9.5l4 5M16 9.5l-4 5" />
          </svg>
          <template v-else>{{ k.label }}</template>
        </button>
      </div>
    </div>

    <!-- 重复记账：同一分类同一金额刚记过，落库前问一句 -->
    <div v-if="dupOpen" class="dup-mask" @click.self="cancelDup">
      <div class="dup-card">
        <h4>已经添加该笔账单了</h4>
        <p>{{ dupText }}</p>
        <div class="dup-acts">
          <button class="dup-c" @click="cancelDup">取消</button>
          <button class="dup-ok" @click="forceDup">仍要添加</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { CATS } from '../data/categories'
import { state, createBill, findRecentDuplicate, toast, openDtq, openAccountPick, openBookPick, openTagPick, currentLedgerName } from '../store/ledger'
import { tagList } from '../utils/tags'
import BookIcon from './BookIcon.vue'
import { todayStr, pad2, fmt } from '../utils/format'
import { aiOff } from '../store/auth'

/* AI 关掉时，手动面板右上角那颗「AI 助手」也收起来 */
const aiOn = computed(() => !aiOff())

const type = computed({
  get: () => state.composeType,
  set: (v) => (state.composeType = v)
})
const cat = ref(null)
const sub = ref(null)
/* 二级选完先亮 170ms 再收起气泡，回到输金额的状态 */
const subClosed = ref(false)
const amount = ref('')
const note = ref('')
const account = ref('微信')
const inBudget = ref(true)
const countFlow = ref(true)
const tag = ref('')
const bookId = ref(state.currentLedger)
const bookLabel = computed(() => {
  const one = state.ledgers.find((l) => Number(l.id) === Number(bookId.value))
  return one ? one.name : currentLedgerName.value
})
const bookIcon = computed(() => {
  const one = state.ledgers.find((l) => Number(l.id) === Number(bookId.value))
  return one ? one.icon || 'bk_main' : ''
})
const tagNames = computed(() => tagList(tag.value))
const tagColorMap = computed(() => {
  const m = {}
  for (const t of state.tags || []) if (t && t.name) m[t.name] = t.color || '#8E9AAB'
  return m
})
function tagColor(name) {
  return tagColorMap.value[name] || '#8E9AAB'
}
const date = ref(todayStr())
const time = ref(`${pad2(new Date().getHours())}:${pad2(new Date().getMinutes())}`)
/* 重复记账的二次确认：命中那一笔、以及等确认的表单 */
const dupHit = ref(null)
const pending = ref(null)
const dupOpen = ref(false)
const dupText = computed(() => {
  const h = dupHit.value
  if (!h) return ''
  const t = (h.billTime || '').slice(0, 5)
  const nm = h.subName || h.catName || ''
  return [`¥${fmt(Math.abs(Number(h.amount)) || 0)}`, nm, t].filter(Boolean).join(' · ')
})

const cats = computed(() => CATS[type.value])
/* 二级气泡的落点：贴着选中一级的下沿，尾巴对准它的中心 */
const subTop = ref(0)
const tipX = ref(120)

/* 选中的那一格直接顶掉一级的样子：名字和图标都换成二级的 */
function pickedSub(c) {
  return cat.value && cat.value.key === c.key && sub.value ? sub.value : null
}
function labelOf(c) {
  const s = pickedSub(c)
  return s ? s.name : c.name
}
function iconOf(c) {
  const s = pickedSub(c)
  return s ? `/icons/${s.key}.webp` : `/icons/lv1_${c.key}.webp`
}

function placeSub() {
  const panel = document.querySelector('.mbs')
  const on = document.querySelector('.mbs-l1.on')
  if (!panel || !on) return
  const b = panel.getBoundingClientRect()
  const r = on.getBoundingClientRect()
  /* 气泡贴在被点的那一项下面 9px */
  subTop.value = Math.round(r.bottom - b.top) + 9
  /* 尾巴位置按面板几何算，不量气泡自身：气泡有 scale 进场动画，
     量出来的矩形会偏，导致展开瞬间尾巴往右跳一下 */
  const pad = parseFloat(getComputedStyle(panel).getPropertyValue('--pad')) || 20
  const innerW = b.width - pad * 2
  const x = r.left + r.width / 2 - (b.left + pad)
  tipX.value = Math.round(Math.min(Math.max(x, 20), innerW - 20))
}

/* 当前正在输入的那一段数字（加减运算最后一段） */
function curPart(s = amount.value) {
  const m = String(s || '').match(/[^+\-]*$/)
  return m ? m[0] : ''
}

/* 把输入框里的加减算式算成结果，支持 11+20-5 这类连续运算 */
function evalAmount(s = amount.value) {
  const clean = String(s || '').replace(/[+\-]+$/, '')
  if (!clean) return 0
  const tokens = clean.split(/([+\-])/)
  let total = Number(tokens[0]) || 0
  for (let i = 1; i < tokens.length; i += 2) {
    const v = Number(tokens[i + 1] || 0) || 0
    total = tokens[i] === '+' ? total + v : total - v
  }
  return Math.round(total * 100) / 100
}

/* 金额没输或没选分类时「完成」置灰，避免点下去才发现没填 */
const canDone = computed(() => evalAmount(amount.value) > 0 && !!cat.value)

const dateLabel = computed(() => {
  const d = date.value
  return `${Number(d.slice(5, 7))}月${Number(d.slice(8, 10))}日`
})

const keys = [
  { k: '1', label: '1' }, { k: '2', label: '2' }, { k: '3', label: '3' }, { k: 'back', fn: true },
  { k: '4', label: '4' }, { k: '5', label: '5' }, { k: '6', label: '6' }, { k: 'plus', label: '+', fn: true },
  { k: '7', label: '7' }, { k: '8', label: '8' }, { k: '9', label: '9' }, { k: 'minus', label: '−', fn: true },
  { k: 'clear', label: '清空', fn: true }, { k: '0', label: '0' }, { k: 'dot', label: '.' }, { k: 'done', label: '完成' }
]

/* 清空表单设置：保留当前选中的收支方向（支出/收入），其余全部复原 */
function resetForm() {
  cat.value = null
  sub.value = null
  subClosed.value = false
  amount.value = ''
  note.value = ''
  account.value = '微信'
  inBudget.value = true
  countFlow.value = true
  tag.value = ''
  bookId.value = state.currentLedger
  date.value = todayStr()
  time.value = `${pad2(new Date().getHours())}:${pad2(new Date().getMinutes())}`
  cancelDup()
}

watch(
  () => state.composeOpen,
  (v) => {
    if (!v) return
    resetForm()
    /* 从底部快捷分类或 AI 记账进来：能确定的项直接替用户填好 */
    const preset = state.composePreset
    state.composePreset = null
    if (!preset) return
    if (preset.amount) amount.value = String(preset.amount)
    if (preset.note) note.value = preset.note
    if (preset.account) account.value = preset.account
    const c = cats.value.find((x) => x.key === preset.catKey)
    if (!c) return
    cat.value = c
    /* 只有带确定的二级才预选，其余等用户自己点 */
    const hit = (preset.subKey && c.subs.find((s) => s.key === preset.subKey)) || null
    sub.value = hit
    /* 二级已经由胶囊指明了，就别再把二级菜单弹出来让人重选一遍 */
    subClosed.value = !!hit
    nextTick(() => {
      const el = document.querySelector('.mbs-l1.on')
      if (el) el.scrollIntoView({ block: 'nearest' })
      if (hit) return
      requestAnimationFrame(() => placeSub())
      setTimeout(placeSub, 300)
    })
  }
)

/** 日期 chip：打开日历时间选择器 */
function pickDate() {
  openDtq(date.value, time.value, ({ date: d, time: t }) => {
    date.value = d
    time.value = t
  })
}

/** 账户 chip：打开账户列表 */
function pickAccount() {
  openAccountPick(account.value, (a) => {
    account.value = a
  })
}

/** 账本 chip：只在记账面板里选定这笔记到哪个账本，不切走当前页面 */
function pickBook() {
  if (!state.ledgers.length) return
  openBookPick(bookId.value, (id) => {
    bookId.value = Number(id) || state.currentLedger
  })
}

/** 标签 chip：支持多选，列表第一项「不添加」用于清空 */
function pickTag() {
  openTagPick(tag.value, (t) => {
    tag.value = t
  })
}

function switchType(t) {
  if (type.value === t) return
  type.value = t
  cat.value = null
  sub.value = null
  subClosed.value = false
  /* 收入没有计入预算，切过去就复位，免得带进保存 */
  inBudget.value = true
}

function pickCat(c) {
  if (cat.value && cat.value.key === c.key) {
    // 气泡已收起时再点同一项：重新展开，而不是取消选中
    if (subClosed.value) {
      subClosed.value = false
      nextTick(() => {
        requestAnimationFrame(() => placeSub())
        setTimeout(placeSub, 260)
      })
      return
    }
    cat.value = null
    sub.value = null
    subClosed.value = false
    return
  }
  cat.value = c
  /* 二级不预选：让用户自己点，没点之前格子上还是这一级的名字和图标 */
  sub.value = null
  subClosed.value = false
  // 选完把气泡对到它下面；纵向位置在切换动画后可能再变一次，补量一次
  nextTick(() => {
    requestAnimationFrame(() => placeSub())
    setTimeout(placeSub, 260)
  })
}

/**
 * 气泡展开时，点面板里除「一级分类」和「气泡」以外的任何地方都收起气泡，
 * 同时不影响那一下原本的点击（数字键、备注、日期 chip 照常生效）。
 * 用 document 捕获阶段：即使目标元素被 pointer-events:none 穿透，也能拿到真实落点。
 */
function onDocTap(e) {
  if (!state.composeOpen || !cat.value || subClosed.value) return
  const mbs = document.querySelector('.mbs')
  if (!mbs || !mbs.contains(e.target)) return
  if (e.target.closest('.mbs-sub') || e.target.closest('.mbs-lv1')) return
  subClosed.value = true
}

function pickSub(s) {
  sub.value = s
  // 让蓝色选中环闪一下，再收起卡片回到可输入状态
  setTimeout(() => (subClosed.value = true), 170)
}

function press(k) {
  if (k === 'done') {
    if (!canDone.value) {
      if (!evalAmount(amount.value)) return toast('先输个金额')
      return toast('先选个分类')
    }
    return save()
  }
  if (k === 'clear') return resetForm()
  if (k === 'back') return (amount.value = amount.value.slice(0, -1))
  if (k === 'plus' || k === 'minus') {
    const s0 = amount.value
    if (!s0) return
    const op = k === 'plus' ? '+' : '-'
    const cleaned = s0.replace(/\.$/, '')
    /* 连按运算符只替换最后一个，不叠成 11+- */
    if (/[+\-]$/.test(cleaned)) {
      amount.value = cleaned.slice(0, -1) + op
      return
    }
    if (cleaned.replace(/[+\-.]/g, '').length >= 7) return
    amount.value = cleaned + op
    return
  }
  if (k === 'dot') {
    const cur = curPart()
    if (cur.includes('.')) return
    if (!cur) amount.value = amount.value ? amount.value + '0.' : '0.'
    else amount.value += '.'
    return
  }
  const cur = curPart()
  const parts = cur.split('.')
  if (parts[1] && parts[1].length >= 2) return
  if (cur.replace('.', '').length >= 7) return
  if (cur === '0') amount.value = amount.value.slice(0, -1) + k
  else amount.value += k
}

async function save() {
  const value = evalAmount(amount.value)
  if (!value || value <= 0) return toast('先输个金额')
  if (!cat.value) return toast('先选个分类')

  const chosen = cat.value
  /* 有二级的分类必须点到二级才能记，不然会被悄悄记成第一个 */
  if (chosen.subs.length && !sub.value) {
    toast('再选个二级分类')
    subClosed.value = false
    nextTick(() => {
      requestAnimationFrame(() => placeSub())
      setTimeout(placeSub, 260)
    })
    return
  }
  const chosenSub = sub.value || { key: chosen.key, name: chosen.name }
  const form = {
    billDate: date.value,
    billTime: time.value,
    catKey: chosen.key,
    catName: chosen.name,
    subKey: chosenSub.key,
    subName: chosenSub.name,
    note: note.value || chosenSub.name,
    amount: value,
    expense: type.value === 'pay',
    account: account.value,
    inBudget: type.value === 'pay' ? inBudget.value : true,
    countFlow: countFlow.value,
    tag: tag.value,
    ledgerId: bookId.value
  }
  /* 近一天里已经有一笔一模一样的，先问一句再落库 */
  const hit = await findRecentDuplicate(form)
  if (hit) {
    dupHit.value = hit
    pending.value = { form }
    dupOpen.value = true
    return
  }
  await submit(form)
}

async function submit(form) {
  try {
    await createBill(form)
    const targetBook = state.ledgers.find((l) => Number(l.id) === Number(form.ledgerId))
    toast(form.ledgerId !== state.currentLedger && targetBook ? `已记到「${targetBook.name}」` : '已记一笔')
    close()
  } catch (e) {
    toast(e.message || '保存失败')
  }
}

function cancelDup() {
  dupOpen.value = false
  dupHit.value = null
  pending.value = null
}

async function forceDup() {
  const p = pending.value
  cancelDup()
  if (p) await submit(p.form)
}

/** 切到 AI 记账面板，两个面板互斥 */
function openAi() {
  document.body.classList.remove('mbs-typing')
  state.composeOpen = false
  /* 从手动面板的「AI 助手」进来还是原来的底部弹层 */
  state.aiStyle = 'sheet'
  state.aiOpen = true
}

/** 备注聚焦时不再收起自绘数字键盘，键盘常驻 */
function onNoteFocus() {
  document.body.classList.remove('mbs-typing')
}

function onNoteBlur() {
  document.body.classList.remove('mbs-typing')
}

/** 物理键盘直接输金额：数字、小数点、退格、回车完成、Esc 关闭 */
function onKeydown(e) {
  if (!state.composeOpen || dupOpen.value) return
  if (e.metaKey || e.ctrlKey || e.altKey) return
  const el = document.activeElement
  const tagName = el ? el.tagName : ''
  const typing = tagName === 'INPUT' || tagName === 'TEXTAREA'
  if (e.key === 'Escape') {
    if (typing) el.blur()
    else close()
    return
  }
  if (typing) return
  if (e.key === 'Enter') {
    if (tagName === 'BUTTON') return
    e.preventDefault()
    press('done')
    return
  }
  if (/^[0-9]$/.test(e.key)) {
    e.preventDefault()
    press(e.key)
  } else if (e.key === '.' || e.key === ',') {
    e.preventDefault()
    press('dot')
  } else if (e.key === 'Backspace') {
    e.preventDefault()
    press('back')
  } else if (e.key === '+') {
    e.preventDefault()
    press('plus')
  } else if (e.key === '-') {
    e.preventDefault()
    press('minus')
  }
}

onMounted(() => {
  window.addEventListener('resize', placeSub)
  window.addEventListener('keydown', onKeydown)
  document.addEventListener('click', onDocTap, true)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', placeSub)
  window.removeEventListener('keydown', onKeydown)
  document.removeEventListener('click', onDocTap, true)
})

function close() {
  document.body.classList.remove('mbs-typing')
  state.composeOpen = false
  cancelDup()
}
</script>

