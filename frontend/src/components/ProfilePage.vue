<template>
  <section class="tabpage active" id="page-profile">
    <div class="pf-head">
      <button class="dtp-back" title="返回" @click="setTab('me')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>用户信息</h2>
    </div>

    <div class="card pf-card">
      <div class="pf-avatar">{{ initial }}</div>
      <h3>{{ user ? user.nickname : '' }}</h3>
      <p>@{{ user ? user.username : '' }}</p>
      <div class="me-tags">
        <span v-if="demo" class="me-tag demo">演示</span>
        <span class="me-tag">本月 {{ b.count }} 笔</span>
        <span class="me-tag">连续 {{ streak }} 天</span>
        <span class="me-tag">本月已记账 {{ dayCount }} 天</span>
      </div>
    </div>

    <div class="card">
      <div class="chart-title">
        <h3>账号</h3>
      </div>
      <div class="dr-list">
        <div class="dr-row">
          <i>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="8.5" r="3.6" /><path d="M4.8 20c.6-3.7 3.6-5.8 7.2-5.8s6.6 2.1 7.2 5.8" />
            </svg>
          </i>
          <span>用户名</span>
          <em>{{ user ? user.username : '' }}</em>
        </div>
        <div class="dr-row">
          <i>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9" /><path d="M12 7.5V12l3 2" />
            </svg>
          </i>
          <span>注册时间</span>
          <em>{{ joinDay }}</em>
        </div>
        <div v-if="haloUser" class="dr-row">
          <i>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7" />
              <path d="M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7" />
            </svg>
          </i>
          <span>博客账号</span>
          <em>{{ haloUser }}</em>
        </div>
      </div>
    </div>

    <button class="pf-logout" @click="confirmOut = true">退出登录</button>

    <div v-if="confirmOut" class="ac-mask" @click.self="confirmOut = false">
      <div class="ac-dialog">
        <b>{{ demo ? '确定退出演示账号？' : '确定退出登录？' }}</b>
        <p v-if="demo">演示账号是临时账号，退出后无法再次登录；演示数据满 24 小时后由系统自动清理。</p>
        <p v-else>退出后不会删除任何历史数据，下次登录仍然可以使用本账号</p>
        <div class="ac-acts">
          <button class="ac-btn" @click="confirmOut = false">取消</button>
          <button class="ac-btn danger" @click="onLogout">退出</button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'
import { state, budget, setTab } from '../store/ledger'
import { auth, logout, isDemo } from '../store/auth'

const b = budget
const user = computed(() => auth.user)
const demo = computed(() => isDemo())
const confirmOut = ref(false)
const haloUser = computed(() => (user.value && user.value.haloUser) || '')

const initial = computed(() => {
  const n = user.value && user.value.nickname ? user.value.nickname : ''
  return n ? n.slice(0, 1).toUpperCase() : 'T'
})

const joinDay = computed(() => {
  const t = user.value && user.value.createdAt
  return t ? String(t).slice(0, 10) : ''
})

const dayCount = computed(() => new Set(state.bills.map((x) => x.billDate)).size)

const streak = computed(() => {
  const set = new Set(state.bills.map((x) => x.billDate))
  let n = 0
  const d = new Date()
  for (;;) {
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    if (!set.has(key)) break
    n++
    d.setDate(d.getDate() - 1)
  }
  return n
})

async function onLogout() {
  confirmOut.value = false
  await logout()
}
</script>

<style scoped>
.me-tag.demo {
  background: var(--soft-warm);
  color: var(--inc);
}

/* 四个标签在 390 宽的屏上会挤成一团，允许换行并居中 */
.pf-card .me-tags {
  flex-wrap: wrap;
  justify-content: center;
}

.pf-card .me-tag {
  white-space: nowrap;
}

/* 全局样式只给了 img 尺寸，这里补上 svg，否则图标占位是空的 */
.dr-row i svg {
  width: 22px;
  height: 22px;
  color: var(--g1);
}
</style>