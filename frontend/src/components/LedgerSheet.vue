<template>
  <div class="mp bk2-page" v-show="state.page === 'ledger'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>账本管理</h2>
      <button class="bk2-add" @click="openNewBook()">新建</button>
    </div>

    <div class="mp-body">
      <div class="bk2-list">
        <article
          v-for="l in state.ledgers"
          :key="l.id"
          class="bk2-card"
          :class="{ open: editing === l.id }"
        >
          <button class="bk2-main" @click="toggleEdit(l)">
            <span class="bk2-ic">
              <BookIcon :name="l.icon" :size="38" :alt="l.name" />
            </span>

            <span class="bk2-info">
              <span class="bk2-name">
                <b>{{ l.name }}</b>
                <em v-if="l.id === state.currentLedger" class="bk2-cur">使用中</em>
              </span>
              <small class="bk2-meta">{{ meta(l) }}</small>
              <span v-if="bud(l)" class="bk2-bar">
                <i :style="barStyle(l)"></i>
              </span>
              <small v-if="bud(l)" class="bk2-bud">{{ budText(l) }}</small>
            </span>

            <span class="bk2-go">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M6 9l6 6 6-6" />
              </svg>
            </span>
          </button>

          <div v-if="editing === l.id" class="bk2-panel">
            <!-- 展开后的两件事：切到这本记账 / 进它的预算管理 -->
            <div class="bk2-ops">
              <button v-if="l.id !== state.currentLedger" class="bk2-op" @click="use(l)">
                <span class="bk2-op-t">切换到此账本记账</span>
                <span class="bk2-op-go">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M9 6l6 6-6 6" />
                  </svg>
                </span>
              </button>

              <button class="bk2-op" @click="toBudget(l)">
                <span class="bk2-op-l">
                  <em>分类预算</em>
                  <b>{{ catCount(l) }} 项</b>
                </span>
                <span class="bk2-op-go">
                  预算管理
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M9 6l6 6-6 6" />
                  </svg>
                </span>
              </button>
            </div>

            <!-- 改名和删除收进次级工具栏，点开才展开 -->
            <div class="bk2-tools">
              <button class="bk2-tool" @click="openRename(l)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 20h4l10.5-10.5a2.1 2.1 0 00-3-3L5 17v3z" />
                  <path d="M13.5 7.5l3 3" />
                </svg>
                名字与图标
              </button>
              <button
                v-if="l.id !== 1"
                class="bk2-tool danger"
                :class="{ confirm: pendingDel === l.id }"
                @click="confirmRemove(l)"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 7h16M9 7V4.5h6V7M6.5 7l.8 12h9.4l.8-12M10 11v4.5M14 11v4.5" />
                </svg>
                {{ pendingDel === l.id ? '确认删除' : '删除' }}
              </button>
            </div>

          </div>
        </article>
      </div>

      </div>

    <!-- 修改账本名与图标弹层 -->
    <div class="es-layer" :class="{ on: !!renameTarget }">
      <div class="es-mask" @click="closeRename" @wheel.prevent @touchmove.prevent></div>
      <div class="es-sheet">
        <div class="es-head">
          <b class="es-title">修改账本</b>
          <button class="es-x" title="关闭" @click="closeRename">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </div>
        <div class="bk2-editor bk2-editor-modal">
          <div class="bk2-ed-row">
            <button class="bk2-pic" title="换图标" @click="picking = !picking">
              <span class="bk2-pic-ic"><BookIcon :name="iconDraft" :size="32" alt="账本图标" /></span>
              <em>换图标</em>
            </button>
            <div class="bk2-ed-box">
              <input
                ref="nameEl"
                v-model="draft"
                maxlength="12"
                placeholder="账本名字"
                aria-label="账本名字"
                @keydown.enter="saveRename"
              />
            </div>
          </div>
          <div v-if="picking" class="bk2-pics">
            <button
              v-for="ic in BOOK_ICONS"
              :key="ic.key"
              class="bk2-p"
              :class="{ on: iconDraft === ic.key }"
              :title="ic.name"
              :aria-label="ic.name"
              @click="iconDraft = ic.key"
            >
              <span class="bk2-p-ic"><BookIcon :name="ic.key" :size="28" :alt="ic.name" /></span>
            </button>
          </div>
          <div class="es-acts bk2-modal-acts">
            <button class="es-btn" @click="closeRename">取消</button>
            <button class="es-btn primary" :disabled="!renameDirty" @click="saveRename">保存</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import api from '../api'
import BookIcon from './BookIcon.vue'
import { fmt } from '../utils/format'
import { BOOK_ICONS } from '../utils/bookIcons'
import {
  state,
  renameLedger,
  removeLedger,
  switchLedger,
  openNewBook,
  openPage,
  toast,
  closePage
} from '../store/ledger'

const editing = ref(null)
const renameTarget = ref(null)
const picking = ref(false)
const draft = ref('')
const iconDraft = ref('bk_main')
const nameEl = ref(null)
const pendingDel = ref(null)
const stats = reactive({})
const catNums = reactive({})

let delTimer = null

function open() {
  editing.value = null
  renameTarget.value = null
  picking.value = false
  pendingDel.value = null
  loadStats()
}

watch(() => state.page === 'ledger', (v) => v && open())
watch(() => [state.year, state.month], () => state.page === 'ledger' && loadStats())
/* 新建 / 删除账本后卡片上的体量也要跟着补齐 */
watch(() => state.ledgers.length, () => state.page === 'ledger' && loadStats())

/** 每本账各自拉一次本月汇总，卡片上直接看得到体量 */
async function loadStats() {
  Object.keys(stats).forEach((k) => delete stats[k])
  Object.keys(catNums).forEach((k) => delete catNums[k])
  await Promise.all(
    state.ledgers.map(async (l) => {
      try {
        const [s, b] = await Promise.all([
          api.summary(state.year, state.month, l.id),
          api.budgets(state.year, state.month, l.id).catch(() => null)
        ])
        stats[l.id] = s
        catNums[l.id] = (b?.cats || []).filter((c) => Number(c.budget) > 0).length
      } catch (e) {
        stats[l.id] = null
        catNums[l.id] = 0
      }
    })
  )
}

const catCount = (l) => catNums[l.id] || 0

/** 直接进预算管理页，顺便切到这本来 */
async function toBudget(l) {
  if (l.id !== state.currentLedger) await switchLedger(l.id)
  openPage('bud')
}

const sum = (l) => stats[l.id] || null
const bud = (l) => {
  const s = sum(l)
  return Number(s ? s.budget : l.budget) || 0
}

function meta(l) {
  const s = sum(l)
  if (!s || !s.count) return `${state.month}月还没有记录`
  return `${s.count} 笔 · 支出 ¥${fmt(Number(s.expense || 0))}`
}

function pct(l) {
  const b = bud(l)
  if (!b) return 0
  return Math.min(100, Math.round((Number(sum(l)?.expense || 0) / b) * 100))
}

function barStyle(l) {
  const over = pct(l) >= 100
  return {
    width: pct(l) + '%',
    background: over ? 'linear-gradient(90deg,#ffb26b,#ff7a45)' : 'linear-gradient(90deg,#7ea6ff,#3b6ef5)'
  }
}

function budText(l) {
  const b = bud(l)
  const left = b - Number(sum(l)?.expense || 0)
  return left >= 0 ? `预算 ¥${fmt(b)} · 剩 ¥${fmt(left)}` : `预算 ¥${fmt(b)} · 超 ¥${fmt(-left)}`
}

/* 点卡片展开管理操作，但改名输入和删除不默认露出来 */
function toggleEdit(l) {
  if (editing.value === l.id) {
    editing.value = null
    pendingDel.value = null
    return
  }
  editing.value = l.id
  pendingDel.value = null
}

function openRename(l) {
  renameTarget.value = { ...l }
  draft.value = l.name
  iconDraft.value = l.icon || 'bk_main'
  picking.value = false
  pendingDel.value = null
  nextTick(() => nameEl.value?.focus?.())
}

function closeRename() {
  renameTarget.value = null
  picking.value = false
}

const renameDirty = computed(() => {
  const l = renameTarget.value
  if (!l) return false
  const name = draft.value.trim()
  return !!name && (name !== l.name || iconDraft.value !== (l.icon || 'bk_main'))
})

async function saveRename() {
  const l = renameTarget.value
  if (!l || !renameDirty.value) return
  try {
    await renameLedger(l.id, { name: draft.value.trim(), icon: iconDraft.value })
    toast('账本已更新')
    closeRename()
  } catch (e) {
    toast(e.message || '保存失败')
  }
}

/** 删除要点两次：第一次只亮红，3 秒内再点才真删 */
function confirmRemove(l) {
  if (pendingDel.value !== l.id) {
    pendingDel.value = l.id
    clearTimeout(delTimer)
    delTimer = setTimeout(() => {
      if (pendingDel.value === l.id) pendingDel.value = null
    }, 3000)
    return
  }
  doRemove(l)
}

async function doRemove(l) {
  pendingDel.value = null
  clearTimeout(delTimer)
  try {
    await removeLedger(l.id)
    delete stats[l.id]
    if (editing.value === l.id) {
      editing.value = null
    }
    if (renameTarget.value && renameTarget.value.id === l.id) closeRename()
    toast('账本已删除')
  } catch (e) {
    toast(e.message || '删除失败')
  }
}

/* 切到这本记账：切换后整页自动关掉，回到首页 */
async function use(l) {
  if (l.id === state.currentLedger) return
  await switchLedger(l.id)
  toast(`已切到「${l.name}」`)
}

function close() {
  closePage()
}
</script>

<style>
.bk2-add {
  position: absolute;
  right: var(--pad);
  top: 50%;
  transform: translateY(-50%);
  height: 36px;
  padding: 0 16px;
  border-radius: 12px;
  font-size: 13.5px;
  font-weight: 700;
  color: #fff;
  background: var(--blue);
  box-shadow: 0 6px 14px rgba(47, 91, 224, 0.24);
  transition: transform 0.16s, box-shadow 0.16s;
}
.bk2-add:active {
  transform: translateY(-50%) scale(0.96);
}

.bk2-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 0 0 4px;
}
@media (min-width: 760px) {
  .bk2-page .mp-top,
  .bk2-page .mp-body {
    max-width: 900px;
  }
}

.bk2-card {
  position: relative;
  border-radius: 24px;
  background: var(--card);
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 22px rgba(172, 148, 106, 0.07);
  transition: box-shadow 0.18s;
}
.bk2-card.open {
  box-shadow: 0 2px 4px rgba(16, 20, 32, 0.05), 0 12px 30px rgba(172, 148, 106, 0.12);
}

.bk2-main {
  display: flex;
  align-items: center;
  gap: 15px;
  width: 100%;
  padding: 17px 18px;
  text-align: left;
}
.bk2-ic {
  flex: 0 0 auto;
  width: 54px;
  height: 54px;
  border-radius: 50%;
  background: var(--fill);
  display: flex;
  align-items: center;
  justify-content: center;
}

.bk2-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
  min-width: 0;
}
.bk2-name {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
}
.bk2-name b {
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bk2-cur {
  flex: 0 0 auto;
  font-size: 10px;
  font-style: normal;
  font-weight: 700;
  color: var(--blue);
  background: rgba(59, 110, 245, 0.1);
  border-radius: 6px;
  padding: 2px 6px;
}
.bk2-meta {
  font-size: 12.5px;
  color: var(--g1);
  letter-spacing: 0;
}
.bk2-bar {
  display: block;
  height: 5px;
  margin-top: 2px;
  border-radius: 999px;
  background: var(--blue-soft);
  overflow: hidden;
}
.bk2-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  transition: width 0.32s cubic-bezier(0.22, 0.61, 0.36, 1);
}
.bk2-bud {
  font-size: 11.5px;
  color: #b0b5bf;
  font-variant-numeric: tabular-nums;
}

.bk2-go {
  flex: 0 0 auto;
  width: 16px;
  height: 16px;
  color: #ccd2dd;
  transition: transform 0.2s;
}
.bk2-go svg {
  width: 16px;
  height: 16px;
}
.bk2-card.open .bk2-go {
  transform: rotate(180deg);
}

.bk2-panel {
  padding: 0 16px 16px;
  animation: bkEditIn 0.18s ease-out;
}
@keyframes bkEditIn {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }
}

/* 切换账本 / 预算入口 */
.bk2-ops {
  display: flex;
  flex-direction: column;
  border-radius: 16px;
  background: var(--fill);
  overflow: hidden;
}
.bk2-op {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  min-height: 46px;
  padding: 0 14px;
  text-align: left;
}
.bk2-op + .bk2-op {
  box-shadow: inset 0 1px 0 var(--soft-blue);
}
.bk2-op-t {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--blue);
}
.bk2-op-l {
  display: flex;
  align-items: baseline;
  gap: 5px;
}
.bk2-op-l em {
  font-size: 11.5px;
  font-style: normal;
  color: var(--g1);
}
.bk2-op-l b {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}
.bk2-op-go {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 1px;
  font-size: 12px;
  font-weight: 600;
  color: var(--blue);
}
.bk2-op-go svg {
  width: 12px;
  height: 12px;
}

/* 次级操作：两个文字按钮靠右，不抢主操作的位置 */
.bk2-tools {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 6px;
}
.bk2-tool {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 32px;
  padding: 0 8px;
  border-radius: 9px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--g1);
  transition: background 0.16s, color 0.16s;
}
.bk2-tool svg {
  width: 14px;
  height: 14px;
}
.bk2-tool:active,
.bk2-tool.on {
  background: var(--fill);
  color: var(--blue);
}
.bk2-tool.danger {
  color: #e4674a;
}
.bk2-tool.danger.confirm {
  background: #e4674a;
  color: #fff;
}

/* 改名与图标编辑 */
.bk2-editor-modal{margin-top:0;background:var(--fill);}
.bk2-modal-acts{margin-top:14px;}
.bk2-editor {
  margin-top: 8px;
  padding: 12px;
  border-radius: 16px;
  background: var(--fill);
  display: flex;
  flex-direction: column;
  gap: 10px;
  animation: bkEditIn 0.18s ease-out;
}
.bk2-ed-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.bk2-pic {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 6px 8px;
  border-radius: 12px;
  background: var(--card);
  transition: box-shadow 0.16s;
}
.bk2-pic:hover {
  box-shadow: inset 0 0 0 1.2px rgba(59, 110, 245, 0.36);
}
.bk2-pic-ic {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.bk2-pic em {
  font-style: normal;
  font-size: 10.5px;
  font-weight: 600;
  color: var(--blue);
  line-height: 1;
}
.bk2-ed-box {
  flex: 1;
  min-width: 0;
  height: 44px;
  display: flex;
  align-items: center;
  padding: 0 13px;
  border-radius: 13px;
  background: var(--card);
  border: 1.5px solid transparent;
  transition: border-color 0.16s;
}
.bk2-ed-box:focus-within {
  border-color: rgba(59, 110, 245, 0.45);
}
.bk2-ed-box input {
  width: 100%;
  height: 100%;
  font-size: 14.5px;
  color: var(--ink);
  background: none;
}
.bk2-ed-box input::placeholder {
  color: #aeb3bd;
}

.bk2-pics {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  background: var(--card);
  border-radius: 14px;
  padding: 10px;
}
.bk2-p {
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--fill);
  transition: background 0.16s, box-shadow 0.16s;
}
.bk2-p:hover {
  background: var(--blue-soft);
}
.bk2-p.on {
  background: var(--blue-soft);
  box-shadow: inset 0 0 0 2px var(--blue);
}
.bk2-p-ic {
  width: 35px;
  height: 35px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bk2-ed-acts {
  display: flex;
  gap: 8px;
}
.bk2-ed-cancel {
  flex: 0 0 34%;
  height: 42px;
  border-radius: 13px;
  background: var(--card);
  font-size: 14px;
  font-weight: 600;
  color: var(--g1);
}
.bk2-ed-save {
  flex: 1;
  height: 42px;
  border-radius: 13px;
  background: var(--blue);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  box-shadow: 0 6px 14px rgba(47, 91, 224, 0.22);
  transition: opacity 0.16s, background 0.16s;
}
.bk2-ed-save:disabled {
  color: #aab1be;
  background: var(--soft-blue);
  box-shadow: none;
  cursor: default;
}

/* 底部新建入口 */
.bk2-newcard {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  margin-top: 14px;
  padding: 15px 18px;
  border-radius: 22px;
  background: var(--card);
  text-align: left;
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 22px rgba(172, 148, 106, 0.07);
  transition: transform 0.16s;
}
.bk2-newcard:active {
  transform: scale(0.99);
}
.bk2-plus {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--blue-soft);
  color: var(--blue);
  display: flex;
  align-items: center;
  justify-content: center;
}
.bk2-plus svg {
  width: 20px;
  height: 20px;
}
.bk2-newtxt {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.bk2-newtxt b {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink);
}
.bk2-newtxt small {
  font-size: 12px;
  color: var(--g1);
}
.bk2-chev {
  flex: 0 0 auto;
  width: 16px;
  height: 16px;
  color: #ccd2dd;
}

/* 账本说明 */
.bk2-note {
  margin-top: 12px;
  padding: 16px 18px;
  border-radius: 22px;
  background: var(--card);
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 22px rgba(172, 148, 106, 0.07);
}
.bk2-note b {
  display: block;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  margin-bottom: 7px;
}
.bk2-note p {
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--g1);
}
</style>
