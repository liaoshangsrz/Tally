<template>
  <div class="mp" v-show="state.page === 'theme'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>深色模式</h2>
    </div>

    <div class="mp-body">
      <div class="st-group">
        <button class="mg-row tm-row" :class="{ on: theme.mode === 'system' }" @click="pick('system')">
          <span class="st-ic tm-ic">
            <!-- 跟随系统：一个圆被切成明暗两半 -->
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.2" />
              <path d="M12 3.8a8.2 8.2 0 0 1 0 16.4z" fill="currentColor" stroke="none" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">跟随系统</b>
          </span>
          <b class="tm-tick" :class="{ show: theme.mode === 'system' }">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M5 12.6l4.4 4.4L19 7.4" />
            </svg>
          </b>
        </button>

        <button class="mg-row tm-row" :class="{ on: theme.mode === 'light' }" @click="pick('light')">
          <span class="st-ic tm-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="4.2" />
              <path d="M12 3.2v2.2M12 18.6v2.2M3.2 12h2.2M18.6 12h2.2M5.8 5.8l1.6 1.6M16.6 16.6l1.6 1.6M18.2 5.8l-1.6 1.6M7.4 16.6l-1.6 1.6" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">浅色模式</b>
          </span>
          <b class="tm-tick" :class="{ show: theme.mode === 'light' }">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M5 12.6l4.4 4.4L19 7.4" />
            </svg>
          </b>
        </button>

        <button class="mg-row tm-row" :class="{ on: theme.mode === 'dark' }" @click="pick('dark')">
          <span class="st-ic tm-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 14.4A8.4 8.4 0 0 1 9.6 4a8.6 8.6 0 1 0 10.4 10.4z" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">深色模式</b>
          </span>
          <b class="tm-tick" :class="{ show: theme.mode === 'dark' }">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
              <path d="M5 12.6l4.4 4.4L19 7.4" />
            </svg>
          </b>
        </button>
      </div>

      <div class="tm-preview">
        <span class="tm-pv-bar"></span>
        <span class="tm-pv-txt"></span>
        <span class="tm-pv-txt short"></span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { state, closePage } from '../store/ledger'
import { theme, setTheme } from '../store/theme'

function pick(k) {
  setTheme(k)
}

function close() {
  closePage()
}
</script>

<style>
.tm-row{transition:background .16s;}
.tm-row.on{background:var(--blue-soft);}
.tm-ic{color:var(--ink2);}
.tm-row.on .tm-ic{color:var(--blue);}
.tm-tick{display:grid;place-items:center;width:22px;height:22px;flex-shrink:0;color:var(--blue);
  opacity:0;transform:scale(.7);transition:opacity .18s,transform .18s;}
.tm-tick.show{opacity:1;transform:scale(1);}
.tm-tick svg{width:18px;height:18px;}
/* 一张小样卡：切到哪一档，下面这块就跟着变，不用退出去看效果 */
.tm-preview{margin-top:22px;border-radius:18px;padding:16px 16px 18px;display:flex;flex-direction:column;gap:9px;
  background:var(--fill);transition:background .24s;}
.tm-pv-bar{height:9px;width:42%;border-radius:5px;background:var(--blue);opacity:.85;}
.tm-pv-txt{height:8px;width:78%;border-radius:5px;background:var(--muted);opacity:.42;}
.tm-pv-txt.short{width:52%;}
</style>