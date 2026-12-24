<template>
  <section class="tabpage active" id="page-me">
    <div class="card">
      <div class="me-card">
        <div class="me-avatar">{{ initial }}</div>
        <button class="me-id" title="账号管理" @click="openPage('acctmgr')">
          <span class="me-name">
            <h2>{{ nick }}</h2>
            <b class="me-chev">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
            </b>
          </span>
          <p>累计记账 {{ dayCount }} 天</p>
        </button>
      </div>
      <div class="me-stats">
        <div><b>{{ dayCount }}</b><span>累计记录天数</span></div>
        <div><b>{{ monthCount }}</b><span>本月笔数</span></div>
        <div><b>{{ streak }}</b><span>连续天数</span></div>
      </div>
    </div>

    <div class="card">
      <div class="dr-card-h">更多功能</div>
      <div class="dr-grid">
        <button v-for="f in FNS" :key="f.k" class="dr-fn" @click="openPage(f.k)">
          <i><img :src="f.icon" :alt="f.label" /></i>
          <span>{{ f.label }}</span>
        </button>
      </div>
    </div>

    <div class="card">
      <div class="dr-card-h">快捷记账</div>
      <div class="dr-grid">
        <button v-for="f in QUICK" :key="f.k" class="dr-fn" @click="openPage(f.k)">
          <i><img :src="f.icon" :alt="f.label" /></i>
          <span>{{ f.label }}</span>
        </button>
      </div>
    </div>

    <div class="card dr-rows">
      <button class="dr-row" @click="openPage('set')">
        <i><img src="/icons/drawer/set.webp?v=2" alt="设置" /></i>
        <span>设置</span>
        <b class="chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M9 6l6 6-6 6" /></svg></b>
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { state, openPage } from '../store/ledger'
import api from '../api'
import { auth } from '../store/auth'

/* 抽屉里那几块功能，整体搬到这一页，图标复用同一套 */
const FNS = [
  { k: 'stat', label: '图表统计', icon: '/icons/drawer/stat.webp?v=2' },
  { k: 'bud', label: '预算管理', icon: '/icons/drawer/budget.webp?v=2' },
  { k: 'asset', label: '资产管理', icon: '/icons/drawer/asset.webp?v=2' },
  { k: 'ledger', label: '账本管理', icon: '/icons/drawer/book.webp?v=2' },
  { k: 'cat', label: '分类管理', icon: '/icons/drawer/cat.webp?v=2' },
  { k: 'tag', label: '标签管理', icon: '/icons/drawer/tag.webp?v=2' },
  { k: 'goal', label: '攒钱计划', icon: '/icons/drawer/goal.webp?v=2' }
]

const QUICK = [
  { k: 'sched', label: '定时记账', icon: '/icons/drawer/sched.webp?v=2' },
  { k: 'io', label: '导入导出', icon: '/icons/drawer/io.webp?v=2' }
]

/* 这一页的统计看的是所有账本，不是当前账本：
   账本不多，逐本拉回来在前端合并，不用给后端加接口 */
/* 头像和名字取当前登录用户，没有就退到一个中性占位 */
const nick = computed(() => (auth.user && auth.user.nickname) || '我')
const initial = computed(() => nick.value.slice(0, 1).toUpperCase())

const monthBills = ref([])
const allBills = ref([])

/* 记录天数按全部历史去重，不是只算当月 */
const dayCount = computed(() => new Set(allBills.value.map((x) => x.billDate)).size)
const monthCount = computed(() => monthBills.value.length)

/* 今天记了就从今天往回数；今天还没记、昨天记了就从昨天算起，别把还在坚持的连击判死 */
const streak = computed(() => {
  const set = new Set(allBills.value.map((x) => x.billDate))
  if (!set.size) return 0
  const d = new Date()
  if (!set.has(ymd(d))) {
    d.setDate(d.getDate() - 1)
    if (!set.has(ymd(d))) return 0
  }
  let n = 0
  while (set.has(ymd(d))) {
    n++
    d.setDate(d.getDate() - 1)
  }
  return n
})

function ymd(d) {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

async function loadAll() {
  const ids = state.ledgers.map((l) => l.id)
  if (!ids.length) return
  const to = ymd(new Date())
  const [months, ranges] = await Promise.all([
    Promise.all(ids.map((id) => api.billsOf(id, state.year, state.month).catch(() => []))),
    Promise.all(ids.map((id) => api.rangeOf(id, '2000-01-01', to).catch(() => [])))
  ])
  monthBills.value = months.flat()
  allBills.value = ranges.flat()
}

/* 账本列表是异步到的，到了再拉一次；账本增减也跟着刷新 */
watch(() => state.ledgers.map((l) => l.id).join(','), loadAll, { immediate: true })

</script>

<style>
.dr-list {
  display: flex;
  flex-direction: column;
}
.dr-list .dr-row + .dr-row {
  border-top: 1px solid rgba(60, 60, 67, 0.07);
}
</style>


