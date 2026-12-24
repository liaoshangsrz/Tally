<template>
  <header class="topbar">
    <div class="top-left">
      <button id="drawerOpen" class="icon-btn" title="菜单" @click="state.drawerOpen = true">
        <svg class="ic-menu" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M4 7h16M4 12h16M4 17h10" />
        </svg>
      </button>
    </div>

    <!-- 记账页：搜索 + 账本切换 -->
    <div v-if="state.tab === 'record'" class="top-actions">
      <button class="icon-btn" title="搜索" @click="openSearch()">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <circle cx="11" cy="11" r="7" />
          <path d="M20 20l-3.5-3.5" />
        </svg>
      </button>
      <button class="ledger-switch" :class="{ open: state.bookSwitch }" @click="openBookSwitch()">
        {{ currentLedgerName }}
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
          <path d="M6 9l6 6 6-6" />
        </svg>
      </button>
    </div>

    <!-- 助手页：清空做成带文字的胶囊按钮 -->
    <div v-else-if="state.tab === 'chat'" class="top-actions">
      <button class="ai-clear-pill" @click="newChat">清空</button>
    </div>
  </header>
</template>

<script setup>
import { state, toast, openSearch, currentLedgerName, clearAiMsgs, restoreAiMsgs, openBookSwitch } from '../store/ledger'

/* 助手页的清空：跟面板里「清空」是同一份对话，一起清掉，并给一次撤销 */
function newChat() {
  const old = clearAiMsgs()
  if (!old.length) return
  toast('对话已清空', () => restoreAiMsgs(old))
}
</script>

