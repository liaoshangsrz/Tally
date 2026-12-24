<template>
  <div class="mp" v-show="state.page === 'set'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>设置</h2>
    </div>

    <div class="mp-body">
      <div class="st-group">
        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#7B6CF6" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M13.4 9.2q1.5 3.7 5.2 5.2-3.7 1.5-5.2 5.2-1.5-3.7-5.2-5.2 3.7-1.5 5.2-5.2z" />
              <path d="M6.4 3.4q.7 1.9 2.6 2.6-1.9.7-2.6 2.6-.7-1.9-2.6-2.6 1.9-.7 2.6-2.6z" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">AI 功能</b>
          </span>
          <button
            class="sw"
            :class="{ on: aiOn, off: demo }"
            :disabled="demo"
            :aria-label="aiOn ? '关闭 AI 功能' : '启用 AI 功能'"
            @click="toggleAi"
          >
            <i></i>
          </button>
        </div>
        <p v-if="demo" class="st-hint">演示账号不支持 AI 功能</p>
      </div>

      <div class="st-group">
        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 9.2a8 8 0 0 1 13.6-3.4L20 8" />
              <path d="M20 4v4h-4" />
              <path d="M20 14.8a8 8 0 0 1-13.6 3.4L4 16" />
              <path d="M4 20v-4h4" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">动态日预算</b>
          </span>
          <button
            class="sw"
            :class="{ on: dynOn }"
            :aria-label="dynOn ? '关闭动态日预算' : '开启动态日预算'"
            @click="toggleDyn"
          >
            <i></i>
          </button>
        </div>
        <p class="st-hint">
          开启后，每天可用的预算按「月预算剩余 ÷ 剩余天数」逐日重算：今天超支了，明天起每天额度会自动收紧；关掉后按「月预算 ÷ 当月天数」固定平均，每天额度不变。
        </p>
      </div>

      <div class="st-group">
        <button class="mg-row st-nav" @click="go('acctmgr')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="8.4" r="3.4" />
              <path d="M5 19.2c0-3.3 3.1-5.4 7-5.4s7 2.1 7 5.4" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">账号管理</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>

        <button class="mg-row st-nav" @click="go('theme')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#B58A45" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 14.2A8.2 8.2 0 0 1 9.8 4a8.4 8.4 0 1 0 10.2 10.2z" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">深色模式</b>
          </span>
          <span class="st-val">{{ modeLabel }}</span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>

        <button class="mg-row st-nav" @click="go('about')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#34B37E" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" />
              <path d="M12 10.6v5.2M12 7.6v.1" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">关于我们</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>
      </div>

      <div class="st-group">
        <button class="mg-row st-nav st-danger" @click="go('deldata')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#FF453A" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4.5 6.6h15M9.4 6.6V4.9h5.2v1.7" />
              <path d="M6.6 6.6l.9 12.1a1.7 1.7 0 0 0 1.7 1.6h5.6a1.7 1.7 0 0 0 1.7-1.6l.9-12.1" />
              <path d="M10.4 10.4v6.2M13.6 10.4v6.2" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">删除数据</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { state, closePage, openSubPage, toast, setDynDaily } from '../store/ledger'
import { theme, setTheme } from '../store/theme'
import { auth, isDemo, setAiEnabled } from '../store/auth'

/* 演示账号在后端就被判死，这里只负责把开关显示成不可用 */
const demo = computed(() => isDemo())

/* 没设置过（老账号）按开启算 */
const aiOn = computed(() => !demo.value && (auth.user?.aiEnabled ?? 1) !== 0)

const LABEL = { system: '跟随系统', light: '浅色模式', dark: '深色模式' }
const modeLabel = computed(() => LABEL[theme.mode] || '跟随系统')

/* 动态日预算：老账号 / 没存过都按开启算 */
const dynOn = computed(() => state.settings.dynDaily !== false)

async function toggleDyn() {
  try {
    await setDynDaily(!dynOn.value)
  } catch (e) {
    toast(e.message || '设置失败')
  }
}

function go(key) {
  openSubPage(key)
}

async function toggleAi() {
  if (demo.value) return toast('演示账号不支持 AI 功能')
  try {
    await setAiEnabled(!aiOn.value)
  } catch (e) {
    toast(e.message || '设置失败')
  }
}

function close() {
  closePage()
}
</script>

<style>
.st-group{display:flex;flex-direction:column;gap:9px;}
.st-group + .st-group{margin-top:20px;}
.st-ic{width:34px;height:34px;border-radius:11px;background:var(--card);display:grid;place-items:center;flex-shrink:0;}
.st-nav{width:100%;text-align:left;transition:background .16s;}
.st-nav:active{background:var(--line);}
.st-chev{display:flex;align-items:center;color:var(--g2);flex-shrink:0;}
.st-chev svg{width:15px;height:15px;}
.st-val{font-size:12.5px;color:var(--muted);flex-shrink:0;}
.st-hint{font-size:12px;color:var(--muted);padding:2px 4px 0;line-height:1.5;}
.st-danger .mg-n{color:#FF453A;}
.st-danger .st-chev{color:rgba(255,69,58,.4);}
/* 演示账号那颗开关：灰掉但不消失，让人看得出"有这功能只是不能用" */
.sw.off{opacity:.6;cursor:not-allowed;}
</style>