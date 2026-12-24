<template>
  <div class="bdp" :class="{ on: !!d }">
    <div class="bdp-mask" @click="close"></div>

    <div v-if="d" class="bdp-sheet">
      <div class="bdp-bar">
        <button class="bdp-cancel" @click="close">取消</button>
        <div class="bdp-title">账单详情</div>
        <button class="bdp-done" @click="save">完成</button>
      </div>

      <div class="bdp-body">
        <div class="bdp-card">
          <!-- 实付 / 实收金额：点击后弹层修改，不在原行直接输入 -->
          <button class="bdp-row" @click="openAmountModal">
            <span class="bdp-k">{{ isPay ? '实付金额' : '实收金额' }}</span>
            <span class="bdp-v">
              <b class="bdp-amt" :class="{ in: !isPay }">{{ money(d.amount) }}</b>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>

          <!-- 分类 -->
          <button class="bdp-row" @click="pickCat">
            <span class="bdp-k">分类</span>
            <span class="bdp-v">
              <CatPic class="bdp-cico" :sub-key="d.subKey || d.catKey || ''" :name="d.subName || d.catName || ''" />
              <span>{{ d.subName }}</span>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>

          <!-- 备注：点击弹层修改 -->
          <div class="bdp-note">
            <div class="bdp-k">备注</div>
            <button class="bdp-note-btn" @click="openNoteModal">
              <span :class="{ ph: !d.note }">{{ d.note || '请输入备注' }}</span>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </button>
            <button class="bdp-img" title="添加图片" @click="tip('后续版本支持')">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M12 5v14M5 12h14" /></svg>
            </button>
          </div>
        </div>

        <div class="bdp-card">
          <button class="bdp-row" @click="pickTime">
            <span class="bdp-k">账单时间</span>
            <span class="bdp-v">
              <b class="bdp-tv">{{ dateText }} {{ d.billTime }}</b>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>

          <button class="bdp-row" @click="pickAccount">
            <span class="bdp-k">{{ isPay ? '付款账户' : '收款账户' }}</span>
            <span class="bdp-v">
              <AcIcon v-if="accIcon" :icon="accIcon" :size="24" />
              <span :style="d.account ? '' : 'color:#c0c4ce'">{{ d.account || '未选择' }}</span>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>

          <button class="bdp-row" @click="pickBook">
            <span class="bdp-k">所属账本</span>
            <span class="bdp-v">
              <BookIcon :name="bookIcon" :size="24" :alt="bookName" />
              <span>{{ bookName }}</span>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>
        </div>

        <div class="bdp-card">
          <button class="bdp-row" @click="pickTag">
            <span class="bdp-k">标签</span>
            <span class="bdp-v">
              <span :style="d.tag ? '' : 'color:#c0c4ce'">{{ tagLabel(d.tag) || '添加' }}</span>
              <svg class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5.5l6.5 6.5L9 18.5" /></svg>
            </span>
          </button>
        </div>

        <div v-if="isPay" class="bdp-card">
          <div class="bdp-row">
            <span class="bdp-k">计入收支</span>
            <button class="sw" :class="{ on: countFlow }" :aria-checked="countFlow" role="switch" @click="countFlow = !countFlow" aria-label="计入收支"></button>
          </div>
          <div class="bdp-row">
            <span class="bdp-k">计入预算</span>
            <button class="sw" :class="{ on: inBudget }" :aria-checked="inBudget" role="switch" @click="inBudget = !inBudget" aria-label="计入预算"></button>
          </div>
        </div>

        <div v-else class="bdp-card">
          <div class="bdp-row">
            <span class="bdp-k">计入收支</span>
            <button class="sw" :class="{ on: countFlow }" :aria-checked="countFlow" role="switch" @click="countFlow = !countFlow" aria-label="计入收支"></button>
          </div>
        </div>

        <button class="bdp-danger" @click="askRemove">删除这笔账单</button>
      </div>
    </div>

    <div class="bdp-tip" :class="{ on: !!tipText }">{{ tipText }}</div>

    <div v-if="confirmDel" class="ac-mask" @click.self="confirmDel = false">
      <div class="ac-dialog">
        <b>删除「{{ d.note || d.subName }}」这笔账单？</b>
        <div class="ac-acts">
          <button class="ac-btn" :disabled="deleting" @click="confirmDel = false">取消</button>
          <button class="ac-btn danger" :disabled="deleting" @click="doRemove">{{ deleting ? '删除中…' : '删除' }}</button>
        </div>
      </div>
    </div>
  </div>

  <!-- 修改实付/实收金额弹层 -->
  <div class="bd-ep" :class="{ on: amountOpen }">
    <div class="bd-ep-mask" @click="closeAmount" @wheel.prevent @touchmove.prevent></div>
    <div class="bd-ep-sheet">
      <div class="bd-ep-bar">
        <b>{{ isPay ? '修改实付金额' : '修改实收金额' }}</b>
        <button class="bd-ep-close" @click="closeAmount">关闭</button>
      </div>
      <div class="bd-ep-body">
        <div class="es-amtbox">
          <span>{{ amountSign < 0 ? '-¥' : '+¥' }}</span>
          <input ref="amountEl" v-model="amountDraft" inputmode="decimal" placeholder="0.00" @keydown.enter="closeAmount" />
        </div>
      </div>
    </div>
  </div>

  <!-- 修改备注弹层 -->
  <div class="bd-ep" :class="{ on: noteOpen }">
    <div class="bd-ep-mask" @click="commitNote" @wheel.prevent @touchmove.prevent></div>
    <div class="bd-ep-sheet">
      <div class="bd-ep-bar">
        <b>修改备注</b>
        <button class="bd-ep-close" @click="commitNote">关闭</button>
      </div>
      <div class="bd-ep-body">
        <textarea ref="noteEl" v-model="noteDraft" class="es-textarea" placeholder="请输入备注" maxlength="60"></textarea>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, nextTick, ref, watch } from 'vue'
import {
  state,
  closeDetail,
  saveBill,
  removeBill,
  openCatPick,
  openAccountPick,
  openBookPick,
  openTagPick,
  openDtq
} from '../store/ledger'
import { CATS } from '../data/categories'
import { money } from '../utils/format'
import { billFlagState } from '../utils/billFlags'
import AcIcon from './AcIcon.vue'
import BookIcon from './BookIcon.vue'
import { tagLabel } from '../utils/tags'

const d = computed(() => state.detail)
const isPay = computed(() => Number(d.value && d.value.amount) < 0)

const amountOpen = ref(false)
const noteOpen = ref(false)
const amountDraft = ref('')
const noteDraft = ref('')
const amountSign = ref(-1)
const amountEl = ref(null)
const noteEl = ref(null)
const inBudget = ref(true)
const countFlow = ref(true)
const tipText = ref('')
const confirmDel = ref(false)
const deleting = ref(false)
let tipTimer = 0

watch(
  () => state.detail,
  (v) => {
    document.body.classList.toggle('bdp-open', !!v)
    amountOpen.value = false
    noteOpen.value = false
    confirmDel.value = false
    deleting.value = false
    if (!v) return
    /* 0/1、true/false、字符串都统一归一，保证打开已有记录时两个开关严格反映真实状态 */
    const flags = billFlagState(v)
    inBudget.value = flags.inBudget
    countFlow.value = flags.countFlow
  },
  { immediate: true }
)

/** 2026.12.04 */
const dateText = computed(() => {
  if (!d.value) return ''
  return String(d.value.billDate || '').replace(/-/g, '.')
})

const bookName = computed(() => {
  if (!d.value) return '总账本'
  const one = state.ledgers.find((l) => l.id === Number(d.value.ledgerId))
  return one ? one.name : '总账本'
})
const bookIcon = computed(() => {
  if (!d.value) return 'bk_main'
  const one = state.ledgers.find((l) => l.id === Number(d.value.ledgerId))
  return one ? one.icon || 'bk_main' : 'bk_main'
})

/** 账户图标跟着名字找：账单车里只存名字，图标在账户表里
 *  「银行卡」这类旧数据在账户表里找不到同名项，用兜底表补上 */
const ACC_ICON_FALLBACK = {
  微信: 'wechat',
  支付宝: 'alipay',
  银行卡: 'icbc',
  信用卡: 'creditcard',
  现金: 'cash'
}
const accIcon = computed(() => {
  const name = d.value && d.value.account
  if (!name) return ''
  const one = (state.accounts || []).find((a) => a.name === name)
  return one ? one.icon : ACC_ICON_FALLBACK[name] || ''
})

function tip(msg) {
  tipText.value = msg
  clearTimeout(tipTimer)
  tipTimer = setTimeout(() => (tipText.value = ''), 1600)
}

function openAmountModal() {
  const cur = Number(d.value.amount) || 0
  amountSign.value = cur < 0 ? -1 : 1
  amountDraft.value = Math.abs(cur) ? Math.abs(cur).toFixed(2) : ''
  amountOpen.value = true
  nextTick(() => {
    amountEl.value?.focus?.()
    amountEl.value?.select?.()
  })
}

function closeAmount() {
  const n = Math.round(Number(String(amountDraft.value).replace(/[^\d.]/g, '')) * 100) / 100
  if (isFinite(n) && n > 0) d.value.amount = amountSign.value * n
  amountOpen.value = false
}

function openNoteModal() {
  noteDraft.value = d.value.note || ''
  noteOpen.value = true
  nextTick(() => noteEl.value?.focus?.())
}

function commitNote() {
  d.value.note = noteDraft.value.trim()
  noteOpen.value = false
}

function pickCat() {
  const type = isPay.value ? 'pay' : 'inc'
  const cat = (CATS[type] || []).find((c) => c.key === d.value.catKey) || null
  const sub = cat ? cat.subs.find((s) => s.key === d.value.subKey) || null : null
  openCatPick({
    type,
    cat,
    sub,
    onDone: ({ cat: c, sub: s }) => {
      if (!c || !s) return
      d.value.catKey = c.key
      d.value.catName = c.name
      d.value.subKey = s.key
      d.value.subName = s.name
    }
  })
}

function pickAccount() {
  openAccountPick(d.value.account, (a) => {
    d.value.account = a
  })
}

function pickBook() {
  openBookPick(d.value.ledgerId, (id) => {
    d.value.ledgerId = Number(id)
  })
}

function pickTag() {
  openTagPick(d.value.tag, (t) => {
    d.value.tag = t
  })
}

function pickTime() {
  openDtq(d.value.billDate, d.value.billTime, ({ date, time }) => {
    d.value.billDate = date
    d.value.billTime = time
  })
}

async function save() {
  const value = Math.abs(Number(d.value.amount) || 0)
  if (!value) return tip('金额要大于 0')

  try {
    await saveBill({
      id: d.value.id,
      billDate: d.value.billDate,
      billTime: d.value.billTime,
      catKey: d.value.catKey,
      catName: d.value.catName,
      subKey: d.value.subKey,
      subName: d.value.subName,
      note: d.value.note,
      amount: value,
      expenseSigned: Number(d.value.amount),
      account: d.value.account,
      inBudget: inBudget.value,
      tag: d.value.tag || '',
      countFlow: countFlow.value,
      ledgerId: Number(d.value.ledgerId || state.currentLedger),
      picture: d.value.picture || ''
    })
    close()
  } catch (e) {
    tip(e.message || '保存失败')
  }
}

function askRemove() {
  confirmDel.value = true
}

async function doRemove() {
  if (deleting.value) return
  deleting.value = true
  try {
    await removeBill(d.value.id)
    confirmDel.value = false
    close()
  } catch (e) {
    deleting.value = false
    confirmDel.value = false
    tip(e.message || '删除失败')
  }
}

function close() {
  closeDetail()
}
</script>

<style>
/* 金额就地编辑时左边那个正负号 */
.bdp-note-btn{display:flex;align-items:center;justify-content:space-between;gap:10px;width:100%;min-height:44px;margin-top:4px;padding:0 0 2px;text-align:left;font-size:15px;color:var(--ink);}
.bdp-note-btn .ph{color:var(--g2);}
.bdp-note-btn .arw{width:14px;height:14px;color:#c6c9d2;flex:0 0 auto;}
.bdp-note-btn span:first-child{min-width:0;overflow-wrap:anywhere;line-height:1.5;}
.bdp-ain {
  -moz-appearance: textfield;
  appearance: textfield;
}
.bdp-ain::-webkit-outer-spin-button,
.bdp-ain::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

/* 账单详情内的修改弹层：与选择账户/账本弹层保持同一套底部面板样式 */
.bd-ep{position:fixed;inset:0;z-index:120;visibility:hidden;pointer-events:none;
  transition:visibility 0s linear .28s;}
.bd-ep.on{visibility:visible;pointer-events:auto;transition-delay:0s;}
.bd-ep-mask{position:absolute;inset:0;background:rgba(12,16,28,.26);opacity:0;transition:opacity .22s;}
.bd-ep.on .bd-ep-mask{opacity:1;}
.bd-ep-sheet{position:absolute;left:50%;bottom:0;width:min(468px,100%);background:var(--bg);
  border-radius:26px 26px 0 0;transform:translate(-50%,calc(100% + max(24px, 4vh) + 12px));
  transition:transform .28s cubic-bezier(.32,.72,0,1);will-change:transform;
  box-shadow:0 -14px 44px rgba(12,16,28,.22);}
.bd-ep.on .bd-ep-sheet{transform:translate(-50%,0);}
.bd-ep-bar{height:52px;display:flex;align-items:center;justify-content:center;position:relative;}
.bd-ep-bar b{font-size:16px;font-weight:600;color:var(--ink);}
.bd-ep-close{position:absolute;right:0;top:0;height:52px;padding:0 18px;color:var(--blue);font-weight:600;font-size:15px;}
.bd-ep-close:active{opacity:.6;}
.bd-ep-body{padding:4px 16px calc(26px + env(safe-area-inset-bottom,0px));}
@media (max-width:619px){
  .bd-ep-sheet{left:0;width:100%;transform:translateY(100%);}
  .bd-ep.on .bd-ep-sheet{transform:translateY(0);}
}
@media (min-width:620px){
  .bd-ep-sheet{bottom:max(24px, 4vh);width:min(468px, calc(100% - 32px));border-radius:26px;
    box-shadow:0 26px 70px rgba(12,16,28,.26);}
}
:root[data-theme="dark"] .bd-ep-body .es-textarea{background:var(--fill);}
:root[data-theme="dark"] .bd-ep-sheet{background:#1a1e27;
  box-shadow:inset 0 1px 0 rgba(255,255,255,.12),0 -16px 44px rgba(0,0,0,.5);}
@media (min-width:620px){
  :root[data-theme="dark"] .bd-ep-sheet{box-shadow:0 26px 70px rgba(0,0,0,.5),inset 0 1px 0 rgba(255,255,255,.12);}
}
</style>
