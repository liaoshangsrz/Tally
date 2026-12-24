<template>
  <Teleport to="body">
    <div v-if="state.bookSwitch" class="bs-wrap" @click.self="close">
      <div class="bs-panel" :style="pos">
        <button
          v-for="l in state.ledgers"
          :key="l.id"
          class="bs-it"
          :class="{ on: l.id === state.currentLedger }"
          @click="pick(l)"
        >
          <BookIcon :name="l.icon" :size="24" :alt="l.name" />
          <span class="bs-nm">{{ l.name }}</span>
          <span class="bs-ck">
            <svg v-if="l.id === state.currentLedger" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M5 12.5l4.5 4.5L19 7" />
            </svg>
          </span>
        </button>

        <button class="bs-foot" @click="manage">
          <span>账本管理</span>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 6l6 6-6 6" />
          </svg>
        </button>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, reactive, watch } from 'vue'
import BookIcon from './BookIcon.vue'
import { state, closeBookSwitch, switchLedger, openPage } from '../store/ledger'

const anchor = reactive({ top: 64, right: 16 })

const pos = computed(() => ({ top: anchor.top + 'px', right: anchor.right + 'px' }))

/** 贴在「总账本 ▾」按钮右下角，跟着窗口宽度走。
    首页在顶栏，预算页/统计页在页头，按当前页挑可见的那个当锚点。 */
function place() {
  const inPage = [...document.querySelectorAll('.mp .ledger-switch')].find(
    (b) => b.getBoundingClientRect().width > 0
  )
  const btn = state.page ? inPage : document.querySelector('.topbar .ledger-switch')
  if (!btn) return
  const r = btn.getBoundingClientRect()
  anchor.top = Math.round(r.bottom + 8)
  anchor.right = Math.max(12, Math.round(window.innerWidth - r.right))
}

watch(
  () => state.bookSwitch,
  async (v) => {
    if (!v) return
    place()
    await nextTick()
    place()
  }
)

async function pick(l) {
  closeBookSwitch()
  if (l.id === state.currentLedger) return
  /* 预算页、统计页里切账本：不卸载页面，就地换数据，避免整页重建的硬跳 */
  await switchLedger(l.id, ['bud', 'stat'].includes(state.page))
}

function manage() {
  closeBookSwitch()
  openPage('ledger')
}

function close() {
  closeBookSwitch()
}
</script>

<style>
.bs-wrap {
  position: fixed;
  inset: 0;
  z-index: 130;
}
.bs-panel {
  position: fixed;
  width: 258px;
  padding: 6px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(18px) saturate(1.5);
  -webkit-backdrop-filter: blur(18px) saturate(1.5);
  box-shadow: 0 2px 6px rgba(16, 20, 32, 0.06), 0 18px 44px rgba(16, 20, 32, 0.16);
  transform-origin: top right;
  animation: bsIn 0.24s cubic-bezier(0.32, 0.72, 0, 1);
}
@keyframes bsIn {
  from {
    opacity: 0;
    transform: translateY(-6px) scale(0.97);
  }
}
.bs-it {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  height: 44px;
  padding: 0 10px 0 8px;
  border-radius: 12px;
  text-align: left;
  transition: background 0.14s;
}
.bs-it:hover {
  background: rgba(15, 20, 32, 0.04);
}
.bs-it.on {
  background: rgba(59, 110, 245, 0.07);
}
.bs-nm {
  flex: 1;
  min-width: 0;
  font-size: 14.5px;
  font-weight: 600;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bs-ck {
  flex: 0 0 auto;
  width: 16px;
  height: 16px;
  color: var(--blue);
  display: flex;
  align-items: center;
  justify-content: center;
}
.bs-ck svg {
  width: 15px;
  height: 15px;
}
.bs-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: 42px;
  margin-top: 4px;
  padding: 0 10px;
  border-radius: 12px;
  border-top: 1px solid rgba(16, 20, 32, 0.06);
  font-size: 13px;
  font-weight: 600;
  color: #7b8496;
  transition: background 0.14s, color 0.14s;
}
.bs-foot svg {
  width: 15px;
  height: 15px;
}
.bs-foot:hover {
  background: rgba(15, 20, 32, 0.04);
  color: var(--ink);
}
</style>

<style>
/* 深色模式：账本切换面板同步换成深色底，避免白字落在浅色面板上看不见 */
:root[data-theme="dark"] .bs-panel{
  background:#252a36;
  box-shadow:inset 0 0 0 1px rgba(255,255,255,.12),0 2px 6px rgba(0,0,0,.4),0 18px 44px rgba(0,0,0,.55);
}
:root[data-theme="dark"] .bs-it:hover{background:rgba(255,255,255,.08);}
:root[data-theme="dark"] .bs-it.on{background:rgba(76,125,255,.22);}
:root[data-theme="dark"] .bs-ck{color:var(--blue-ink);}
:root[data-theme="dark"] .bs-foot{border-top-color:var(--sep);color:var(--g1);}
:root[data-theme="dark"] .bs-foot:hover{background:rgba(255,255,255,.08);color:var(--ink);}
</style>
