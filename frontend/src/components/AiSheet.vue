<template>
  <div class="cpanel" :class="{ on: state.aiOpen, page: mode === 'page', float: isFloat }">
    <div v-if="mode !== 'page'" class="cpanel-scrim" @click="close"></div>

    <div class="cpanel-sheet ai-sheet" :class="{ 'ai-page': mode === 'page', 'ai-float': isFloat }">
      <div v-if="mode !== 'page'" class="cp-head">
        <div class="cp-tl">
          <div class="cp-title">AI 记账</div>
          <button v-if="state.aiMsgs.length" class="cp-clear" title="清空对话" @click="clear">清空</button>
        </div>
        <div class="cp-acts">
          <button class="cp-mini" @click="toManual">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 8.5h13l-3.2-3.2M20 15.5H7l3.2 3.2" />
            </svg>
            手动记账
          </button>
          <button class="cp-x" title="关闭" @click="close">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round">
              <path d="M6 6l12 12M18 6L6 18" />
            </svg>
          </button>
        </div>
      </div>

      <!-- 清空的回执放在标题下面，不压输入条 -->
      <transition name="cp-note">
        <div v-if="cleared" class="cp-note">
          <span>对话已清空</span>
          <button @click="undoClear">撤销</button>
        </div>
      </transition>

      <!-- 整页模式：渐变头部卡 + 三个功能入口 -->
      <div v-if="isPage && !state.aiMsgs.length" class="pg-top">
        <div class="pg-hero">
          <div class="pg-hero-t">
            <h3>AI 助手</h3>
            <p>说一句话记账，也可以问我账单问题</p>
          </div>
          <span class="pg-hero-ic"><img src="/icons/ai_spark.webp" alt="" /></span>
        </div>
        <div class="pg-feats">
          <button v-for="f in FEATS" :key="f.k" class="pg-feat" @click="useFeat(f)">
            <span class="pg-feat-ic"><img :src="f.icon" :alt="f.name" /></span>
            <b>{{ f.name }}</b>
            <small>{{ f.sample }}</small>
          </button>
        </div>
      </div>

      <!-- 有对话就接着以前的记录往下排，没有就给几个能直接点的例子 -->
      <div v-if="state.aiMsgs.length" ref="threadEl" class="cp-thread">
        <div class="cp-msgs">
          <div v-for="(m, i) in state.aiMsgs" :key="i" class="cp-msg" :class="[m.role, { wide: m.card || m.chipWrap }]">
            <!-- 时间只挂在我发的那句上面，绝不夹在提问和回答中间 -->
            <div v-if="m.at && m.role === 'me'" class="cp-time">{{ m.at }}</div>
            <!-- 我说的那句：还是蓝气泡 -->
            <div v-if="m.role === 'me'" class="cp-bub">{{ m.text }}</div>

            <!-- 它回的：不上气泡，正文按段落排，卡接在下面 -->
            <div v-else class="cp-ans">
            <div v-if="m.typing" class="cp-think">
              <img class="cp-spark" src="/icons/ai_spark.webp" alt="" />
              <span>思考中</span>
            </div>
            <div v-else-if="i === lastAi" class="cp-meta">
              <span class="cp-done">
                <img src="/icons/ai_spark.webp" alt="" />
                回答完毕
              </span>
            </div>
            <template v-if="!m.typing">
              <p v-for="(p, pi) in paras(m.text)" :key="pi" class="cp-p">{{ p }}</p>
            </template>

            <!-- 记账回执：这笔账 + 记完之后的支出与预算 -->
            <div v-if="m.card === 'receipt'" class="ac">
              <div class="ac-rc">
                <span class="ac-ico"><CatPic :sub-key="m.data.iconKey" :name="m.data.subName" /></span>
                <div class="ac-mid">
                  <div class="ac-n">{{ m.data.subName }}</div>
                  <div class="ac-m">{{ m.data.catName }} · 今天 {{ m.data.time }} · {{ m.data.account }}</div>
                </div>
                <div class="ac-val" :class="{ pos: !m.data.expense }">
                  {{ m.data.expense ? '-' : '+' }}{{ mfmt(m.data.amount) }}
                </div>
              </div>
              <div class="ac-dash"></div>
              <div class="ac-two">
                <div><div class="k">{{ m.data.monthLabel }}支出</div><div class="v">{{ mfmt(m.data.expenseTotal) }}</div></div>
                <div><div class="k">预算还剩</div><div class="v">{{ mfmt(m.data.budgetLeft) }}</div></div>
              </div>
              <div class="ac-bar"><i :style="{ width: m.data.usedPct + '%' }"></i></div>
              <div class="ac-foot"><span>已用 {{ m.data.usedPctTxt }}</span><span>今日可用 {{ mfmt(m.data.dailyLeft) }}</span></div>
            </div>

            <!-- 消费明细：按一级分类拆开排一排 -->
            <div v-else-if="m.card === 'detail'" class="ac">
              <div class="ac-h"><b>{{ m.data.title }}</b><span>{{ m.data.range }}</span></div>
              <div v-for="c in m.data.cats" :key="c.name" class="ac-crow">
                <div class="ac-rt"><span>{{ c.name }}</span><b>¥{{ c.value }}</b></div>
                <div class="ac-bar thin"><i :style="{ width: c.pct + '%' }"></i></div>
              </div>
              <div v-if="m.data.more" class="ac-foot"><span>{{ m.data.more }}</span><span>按一级分类</span></div>
            </div>

            <!-- 收支：三栏 + 结余率 -->
            <div v-else-if="m.card === 'flow'" class="ac">
              <div class="ac-h"><b>收支构成</b><span>{{ m.data.month }}</span></div>
              <div class="ac-three">
                <div><div class="k">收入</div><div class="v">{{ mfmt(m.data.income) }}</div></div>
                <div><div class="k">支出</div><div class="v dim">{{ mfmt(m.data.expense) }}</div></div>
                <div><div class="k">结余率</div><div class="v blue">{{ m.data.saveRate }}</div></div>
              </div>
              <div class="ac-bar"><i :style="{ width: m.data.saveRateNum + '%' }"></i></div>
              <div class="ac-foot"><span>每 100 元收入留下 {{ m.data.savePer100 }} 元</span><span>{{ m.data.count }} 笔</span></div>
            </div>

            <!-- 期间对比：两行条形，一眼看出多花还是少花 -->
            <div v-else-if="m.card === 'period'" class="ac">
              <div class="ac-h">
                <b>{{ m.data.title }}</b>
                <span class="ac-delta" :class="{ down: m.data.down }">{{ m.data.deltaTxt }}</span>
              </div>
              <div class="ac-cmp">
                <div class="ac-rt"><span>{{ m.data.aLabel }}</span><b>{{ mfmt(m.data.a) }}</b></div>
                <div class="ac-bar"><i style="width: 100%"></i></div>
              </div>
              <div class="ac-cmp old">
                <div class="ac-rt"><span>{{ m.data.bLabel }}</span><b>{{ mfmt(m.data.b) }}</b></div>
                <div class="ac-bar"><i :style="{ width: m.data.bW + '%' }"></i></div>
              </div>
              <div class="ac-foot"><span>最多是{{ m.data.topName }} {{ mfmt(m.data.topValue) }}</span><span>占 {{ m.data.topPct }}</span></div>
            </div>

            <!-- 某一类的账：一笔一行，跟明细页同一种行式 -->
            <div v-else-if="m.card === 'bills'" class="ac">
              <div class="ac-h"><b>{{ m.data.title }}</b><span>{{ m.data.range }}</span></div>
              <div v-for="b in billsFor(m, i)" :key="b.id" class="ac-item">
                <span class="ac-ico sm"><CatPic :sub-key="b.iconKey" :name="b.subName" /></span>
                <div class="ac-mid">
                  <div class="ac-n">{{ b.note }}</div>
                  <div class="ac-m">{{ b.time }} · {{ b.subName }}{{ b.account ? ' · ' + b.account : '' }}</div>
                </div>
                <div class="ac-val">-{{ mfmt(b.amount) }}</div>
              </div>
              <button v-if="m.data.items.length > BILLS_PREVIEW" class="ac-more" @click="toggleBills(i)">
                <span>{{ openBills[i] ? '收起' : `展开全部 ${m.data.items.length} 笔` }}</span>
                <svg :class="{ open: openBills[i] }" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M6 9l6 6 6-6" />
                </svg>
              </button>
            </div>

            <!-- 大额：把最大的几笔列出来 -->
            <div v-else-if="m.card === 'top'" class="ac">
              <div class="ac-h"><b>{{ m.data.title || '本月大额' }}</b><span>{{ m.data.range || '前 ' + m.data.items.length + ' 笔' }}</span></div>
              <div v-for="b in m.data.items" :key="b.id" class="ac-item">
                <span class="ac-ico sm"><CatPic :sub-key="b.iconKey" :name="b.subName" /></span>
                <div class="ac-mid">
                  <div class="ac-n">{{ b.subName }}</div>
                  <div class="ac-m">{{ b.catName }} · {{ b.dateTxt }}{{ b.account ? ' · ' + b.account : '' }}</div>
                </div>
                <div class="ac-val">-{{ mfmt(b.amount) }}</div>
              </div>
            </div>

            <!-- 预算执行卡：数字之外给一条能看的进度 -->
            <div v-else-if="m.card === 'budget'" class="cp-card">
              <div class="cp-card-h">{{ state.month }}月预算执行（截至{{ state.month }}月{{ dayInfo.passed }}日）</div>

              <div class="cp-crow">
                <div class="cp-ct"><span>总预算已用</span><b>{{ pc(budget.pct) }}</b></div>
                <div class="cp-cbar"><i :style="{ width: barW(budget.pct) }"></i></div>
                <div class="cp-cs">已用 ¥{{ fmt(budgetUsed) }} / 预算 ¥{{ fmt(budget.budget) }}（{{ pc(budget.pct) }}）</div>
              </div>

              <div v-if="topCat" class="cp-crow">
                <div class="cp-ct"><span>{{ topCat.name }}已用</span><b>{{ pc(topShare) }}</b></div>
                <div class="cp-cbar alt"><i :style="{ width: barW(topShare) }"></i></div>
                <div class="cp-cs">已用 ¥{{ fmt(topCat.value) }} / 占本月支出 {{ pc(topShare) }}</div>
              </div>

              <div class="cp-crow">
                <div class="cp-ct"><span>本月时间进度</span><b>{{ pc(dayInfo.pct) }}</b></div>
                <div class="cp-cbar green"><i :style="{ width: barW(dayInfo.pct) }"></i></div>
                <div class="cp-cs">已过 {{ dayInfo.passed }} 天 / 共 {{ dayInfo.total }} 天（{{ pc(dayInfo.pct) }}）</div>
              </div>
            </div>
            </div>

            <!-- AI 给的建议都用同一种浅灰胶囊，点了就直接问 -->
            <div v-if="m.chips && i === lastAi" class="cp-sugg" :class="{ wrap: m.chipWrap }">
              <button v-for="(c, k) in m.chips" :key="k" class="cp-chip" @click="runChip(c, m)">
                {{ c.t || c }}
              </button>
            </div>

            <!-- 认出来的分类先摆出来，点了「记进账本」才真落库 -->
            <div v-if="m.draft && i === lastAi" class="cp-pick">
              <button class="cp-ok" :disabled="m.busy" @click="confirmMsg(i)">
                {{ m.busy ? '记着…' : '记进账本' }}
              </button>
              <button class="cp-chip" @click="editIt(m.draft)">改一下</button>
            </div>
            <!-- 只听出金额、没有分类线索：交回手动面板填 -->
            <div v-else-if="m.amt && !m.chips && i === lastAi" class="cp-sugg">
              <button class="cp-chip" @click="toManualAmount(m.amt)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4.5 19.5h4L19.6 8.4a2.4 2.4 0 0 0-3.4-3.4L5.1 16.1l-.6 3.4Z" />
                </svg>
                手动记一笔
              </button>
              <button class="cp-chip" @click="sayCat(m)">直接说个分类</button>
            </div>
            <button v-else-if="m.bill && !m.chips && i === lastAi" class="cp-chip sm" @click="editIt(m.bill)">改一下这笔</button>
          </div>
        </div>
      </div>
      <div v-else-if="isPage" class="pg-empty-wrap">
        <div class="pg-empty">
          <span class="pg-empty-ic"><img src="/icons/ai_spark.webp" alt="" /></span>
          <b>还没有对话，试试下面的例子</b>
        </div>
        <div class="pg-hints">
          <button v-for="h in PAGE_HINTS" :key="h.t" class="pg-hint" @click="usePageHint(h)">
            <span class="pg-hi"><img :src="h.icon" alt="" /></span>
            <em>{{ h.t }}</em>
          </button>
        </div>
      </div>
      <div v-else class="cp-hints">
        <button v-for="h in hints" :key="h" class="cp-hint" @click="useHint(h)">{{ h }}</button>
      </div>

      <!-- 内容由AI生成：固定在面板右下角，跟对话滚不滚无关 -->
      <div class="cp-by">内容由AI生成</div>

      <div class="cp-input">
        <span class="cp-ai-badge" aria-label="AI 记账"><img src="/icons/ai_spark.webp" alt="" />AI</span>
        <input
          ref="inputEl"
          v-model="text"
          type="text"
          :placeholder="placeholder"
          @keydown.enter="send"
        />
        <button class="cp-send" :class="{ on: text.trim() }" title="发送" @click="send">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 19V5M5.5 11.5L12 5l6.5 6.5" />
          </svg>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { state, createBill, budget, catStat, pushAiMsg, updateAiMsg, clearAiMsgs, restoreAiMsgs } from '../store/ledger'
import { fmt, todayStr, pad2 } from '../utils/format'
import { CATS } from '../data/categories'
import api from '../api'

/* mode='sheet' 是底部弹出的记账面板；mode='page' 是助手 tab 的整页，
   两种形态共用同一份 state.aiMsgs 和同一套卡片，只是壳子不一样 */
const props = defineProps({
  mode: { type: String, default: 'sheet' }
})
const isPage = computed(() => props.mode === 'page')
/* 首页记账条唤出来的是浮起卡片，手动面板的「AI 助手」进来还是底部弹层 */
const isFloat = computed(() => !isPage.value && state.aiStyle === 'float')

function mfmt(v) {
  return '¥' + fmt(v)
}

const hints = ['每天花费如何统计', '分析本月总账单', '这个月有哪些大额消费']

/* 整页助手的功能入口和示例问题：点击功能卡先填入输入框，方便改数字再发 */
const FEATS = [
  { k: 'record', name: '记账', sample: '午饭 25 微信', icon: '/icons/lv1_canyin.webp' },
  { k: 'query', name: '查账', sample: '这个月花了多少', icon: '/icons/drawer/stat.webp?v=2' },
  { k: 'analyze', name: '分析', sample: '哪类花得最多', icon: '/icons/drawer/budget.webp?v=2' }
]
const PAGE_HINTS = [
  { t: '每天花费如何统计', icon: '/icons/drawer/stat.webp?v=2' },
  { t: '分析本月总账单', icon: '/icons/drawer/budget.webp?v=2' },
  { t: '这个月有哪些大额消费', icon: '/icons/lv1_gouwu.webp' },
  { t: '本周比上周多花了吗', icon: '/icons/lv1_jiaotong.webp' }
]
/* 输入条的「猜你想问」：每次打开换一句，不喧宾夺主 */
const prompts = ['这个月花了多少', '还剩多少预算', '这个月哪个分类花得最多', '本周比上周多花了吗']
const PLACEHOLDERS = [
  '猜你想问：午饭 25 微信',
  '猜你想问：超市 86 支付宝',
  '猜你想问：咖啡 18 微信',
  '猜你想问：打车 32 支付宝',
  '猜你想问：话费 50 微信',
  '猜你想问：这个月花了多少',
  '猜你想问：预算还剩多少',
  '猜你想问：哪类花得最多'
]
const placeholder = ref(PLACEHOLDERS[0])
let phCursor = 0
function nextPlaceholder(initial = false) {
  if (initial) phCursor = Math.floor(Math.random() * PLACEHOLDERS.length)
  else phCursor = (phCursor + 1 + Math.floor(Math.random() * 2)) % PLACEHOLDERS.length
  placeholder.value = PLACEHOLDERS[phCursor]
}
const theHint = ref(prompts[0])
const text = ref('')
const inputEl = ref(null)
const threadEl = ref(null)
const cleared = ref(false)
const BILLS_PREVIEW = 4
const openBills = ref({})
function billsFor(m, i) {
  return openBills.value[i] ? m.data.items : m.data.items.slice(0, BILLS_PREVIEW)
}
function toggleBills(i) {
  openBills.value = { ...openBills.value, [i]: !openBills.value[i] }
}
let clearedBackup = []
let noteTimer = 0
/* 上一句问过「记到哪一类」，这里记着那笔金额等用户补类目 */
let slot = null
/* 上个月汇总：面板一开就拉好，问「上个月」时模型才有数可引用 */
const prevSum = ref(null)

async function loadPrev() {
  const prev = new Date(state.year, state.month - 2, 1)
  try {
    const s = await api.summary(prev.getFullYear(), prev.getMonth() + 1)
    prevSum.value = {
      month: `${prev.getFullYear()}年${prev.getMonth() + 1}月`,
      expense: fmt(Number(s.expense || 0)),
      income: fmt(Number(s.income || 0)),
      count: s.count || 0
    }
  } catch (e) {
    prevSum.value = null
  }
}

/* 回答后面的追问按回答类型轮换，同类型也不重复上一组 */
const CHIP_POOLS = {
  total: [
    ['本月花了多少', '哪类花得最多'],
    ['预算还剩多少', '本周比上周多花了吗'],
    ['本月收支情况', '这个月有哪些大额消费'],
    ['上个月花了多少', '本月花了多少']
  ],
  category: [
    ['餐饮花了多少', '购物花了多少'],
    ['交通花了多少', '预算还剩多少'],
    ['哪类花得最多', '本月花了多少'],
    ['这个月有哪些大额消费', '本周比上周多花了吗']
  ],
  bills: [
    ['这个月有哪些大额消费', '本月收支情况'],
    ['本月花了多少', '预算还剩多少'],
    ['哪类花得最多', '本周比上周多花了吗'],
    ['上个月花了多少', '本月收支情况']
  ],
  budget: [
    ['预算还剩多少', '今天花了多少'],
    ['本月花了多少', '哪类花得最多'],
    ['本周比上周多花了吗', '本月收支情况'],
    ['上个月花了多少', '预算还剩多少']
  ],
  week: [
    ['本周比上周多花了吗', '本月花了多少'],
    ['哪类花得最多', '预算还剩多少'],
    ['本月收支情况', '这个月有哪些大额消费'],
    ['今天花了多少', '查看本周消费报告']
  ]
}
const chipCursor = {}
let lastChipSig = ''
function pickChips(kind = 'total', avoid = '') {
  const pool = CHIP_POOLS[kind] || CHIP_POOLS.total
  let i = chipCursor[kind] ?? -1
  let group = null
  let sig = ''
  for (let n = 0; n < pool.length; n++) {
    i = (i + 1) % pool.length
    const g = pool[i]
    const gs = g.join('|')
    if (gs === lastChipSig || (avoid && g.includes(avoid))) continue
    group = g
    sig = gs
    break
  }
  if (!group) {
    i = ((chipCursor[kind] ?? -1) + 1) % pool.length
    group = pool[i]
    sig = group.join('|')
  }
  chipCursor[kind] = i
  lastChipSig = sig
  return group.map((t) => ({ t, a: 'ask' }))
}

function chipKind(intent) {
  if (intent === 'budget') return 'budget'
  if (intent === 'category') return 'category'
  if (intent === 'top') return 'bills'
  if (intent === 'flow') return 'bills'
  if (intent === 'week') return 'week'
  return 'total'
}

const budgetUsed = computed(() => Math.max(0, budget.value.budget - budget.value.left))
/* 只有最新那条回答才带建议胶囊 / 确认卡，旧的一律收起，免得整屏都是按钮 */
const lastAi = computed(() => {
  const a = state.aiMsgs
  for (let i = a.length - 1; i >= 0; i--) {
    if (a[i].role === 'ai') return i
  }
  return -1
})
const topCat = computed(() => catStat.value[0] || null)
const topShare = computed(() => {
  const t = topCat.value
  const e = budget.value.expense
  return t && e > 0 ? Math.min(1, t.value / e) : 0
})
const dayInfo = computed(() => {
  const total = new Date(state.year, state.month, 0).getDate()
  const passed = state.summary?.daysPassed || new Date().getDate()
  return { total, passed, pct: Math.min(1, Math.max(0, passed / total)) }
})

/* 本周、上周、最贵的三笔：模型要答「本周」「大额」得先看到这些 */
const weekInfo = computed(() => {
  const now = new Date()
  const wd = (now.getDay() + 6) % 7
  const mon = new Date(now.getFullYear(), now.getMonth(), now.getDate() - wd)
  const lastMon = new Date(mon.getFullYear(), mon.getMonth(), mon.getDate() - 7)
  const lastSun = new Date(mon.getTime() - 86400000)
  const pick = (from, to) =>
    state.bills.filter((b) => Number(b.amount) < 0 && b.billDate >= ymd(from) && b.billDate <= ymd(to))
  const out = pick(mon, now)
  const prevOut = pick(lastMon, lastSun)
  const sum = (arr) => +arr.reduce((s, x) => s + Math.abs(Number(x.amount)), 0).toFixed(2)
  const map = new Map()
  out.forEach((b) => {
    const k = b.catName || '其他'
    map.set(k, (map.get(k) || 0) + Math.abs(Number(b.amount)))
  })
  const first = [...map.entries()].sort((a, b) => b[1] - a[1])[0]
  return {
    expense: sum(out),
    prev: sum(prevOut),
    count: out.length,
    topName: first ? first[0] : '',
    topValue: first ? first[1] : 0,
    cats: [...map.entries()]
      .sort((a, b) => b[1] - a[1])
      .slice(0, 4)
      .map(([name, v]) => ({ name, value: fmt(v), pct: out.length ? +((v / sum(out)) * 100).toFixed(1) : 0 }))
  }
})

const topBills = computed(() =>
  state.bills
    .filter((b) => Number(b.amount) < 0)
    .sort((a, b) => Math.abs(Number(b.amount)) - Math.abs(Number(a.amount)))
    .slice(0, 3)
    .map((b) => ({
      name: b.subName,
      cat: b.catName,
      amount: fmt(Math.abs(Number(b.amount))),
      date: b.billDate
    }))
)

function pc(v) {
  const n = (Math.max(0, Math.min(1, v)) * 100).toFixed(1)
  return `${n.replace(/\.0$/, '')}%`
}

function barW(v) {
  return `${Math.max(2, Math.min(100, v * 100))}%`
}

watch(
  () => state.aiOpen,
  (v) => {
    if (!v) return
    text.value = ''
    nextPlaceholder(true)
    theHint.value = prompts[Math.floor(Math.random() * prompts.length)]
    loadPrev()
    nextTick(() => {
      setTimeout(() => inputEl.value?.focus(), 140)
      scrollEnd()
    })
  }
)

/* 首页记账条发过来的那句：落进对话，接着在这里回。
   整页形态跟面板同时挂载，只让面板这份接活，免得同一句跑两遍 */
watch(
  () => state.aiPending,
  (v) => {
    if (!v || isPage.value) return
    state.aiPending = null
    pushAiMsg({ role: 'me', text: v, at: hhmm() })
    nextTick(scrollEnd)
    reply(v)
  }
)

/* 整页形态没有「打开」这个动作，挂载即完成面板打开时那套初始化 */
onMounted(() => {
  if (!isPage.value) return
  nextPlaceholder(true)
  theHint.value = prompts[Math.floor(Math.random() * prompts.length)]
  loadPrev()
  nextTick(() => {
    scrollEnd()
    setTimeout(scrollEnd, 260)
  })
})

/* 对话停在最新一条：内容少时贴底，多时滚到底而不是顶到最上面 */
function scrollEnd() {
  const el = threadEl.value
  if (!el) return
  const to = () => { el.scrollTop = el.scrollHeight }
  to()
  requestAnimationFrame(to)
  setTimeout(to, 120)
}

function useHint(h) {
  text.value = h
  send()
}

function useFeat(f) {
  text.value = f.sample
  nextTick(() => inputEl.value?.focus())
}

function usePageHint(h) {
  text.value = h.t
  send()
}

function send() {
  const q = text.value.trim()
  if (!q) return
  text.value = ''
  nextPlaceholder()
  pushAiMsg({ role: 'me', text: q, at: hhmm() })
  nextTick(scrollEnd)
  reply(q)
}

/* 最小值类问题本地直接答，避免模型只看大额快照说没有 */
function lowKind(q) {
  const s = String(q || '')
  if (!/(最少|最小|最低|最便宜)/.test(s)) return ''
  if (/(一笔|单笔|哪笔|哪一笔)/.test(s)) return 'min_bill'
  return 'least_cat'
}

function showLow(i, kind) {
  if (kind === 'min_bill') {
    const list = state.bills
      .filter((b) => Number(b.amount) < 0)
      .sort((a, b) => Math.abs(Number(a.amount)) - Math.abs(Number(b.amount)))
    if (!list.length) {
      updateAiMsg(i, { typing: false, text: '这个月还没有支出记录。', chips: pickChips('total') })
      return
    }
    const b0 = list[0]
    const items = list.slice(0, 3).map((b) => ({
      id: b.id,
      iconKey: b.subKey || b.catKey,
      subName: b.subName,
      catName: b.catName,
      account: b.account || '',
      dateTxt: monthDay(b.billDate),
      amount: fmt(Math.abs(Number(b.amount)))
    }))
    updateAiMsg(i, {
      typing: false,
      text: `本月最小的一笔是${b0.subName || b0.note}，¥${fmt(Math.abs(Number(b0.amount)))}，${monthDay(b0.billDate)}${b0.account ? '，' + b0.account : ''}，属于${b0.catName}。`,
      card: 'top',
      data: { title: '本月小额', range: '最小 3 笔', items },
      chips: pickChips('total')
    })
    return
  }
  const total = budget.value.expense || 0
  const rows = catStat.value
    .filter((c) => Number(c.value) > 0)
    .slice()
    .sort((a, b) => Number(a.value) - Number(b.value))
  if (!rows.length || total <= 0) {
    updateAiMsg(i, { typing: false, text: '这个月还没有支出记录。', chips: pickChips('category') })
    return
  }
  const first = rows[0]
  const cats = rows.map((c) => ({
    name: c.name,
    value: fmt(c.value),
    pct: Math.max(1, +((Number(c.value) / total) * 100).toFixed(1))
  }))
  updateAiMsg(i, {
    typing: false,
    text: `本月分类里花得最少的是${first.name}，¥${fmt(first.value)}，占总支出 ${pc(Number(first.value) / total)}。`,
    card: 'detail',
    data: {
      title: `${state.month}月支出构成`,
      range: `${budget.value.count} 笔 · 从少到多`,
      cats,
      more: ''
    },
    chips: pickChips('category')
  })
}

/* 一句话只问模型一次：它自己判要干什么，前端按它给的意图挂本地算好的卡 */
async function reply(q) {
  const i = pushAiMsg({ role: 'ai', typing: true, at: hhmm() })
  nextTick(scrollEnd)

  /* 上一句问了「记到哪一类」，这句只回类目：把记着的金额接上，不再打扰模型 */
  const slotHit = slot && hitCat(q)
  if (slotHit) {
    const amount = slot.amount
    slot = null
    draftMsg(
      buildBill({
        cat: slotHit.cat,
        sub: slotHit.sub,
        amount,
        note: slotHit.sub ? slotHit.sub.name : slotHit.cat.name,
        expense: !CATS.inc.some((c) => c.key === slotHit.cat.key)
      })
    )
    updateAiMsg(i, { typing: false, text: '' })
    return
  }

  const low = lowKind(q)
  if (low) {
    showLow(i, low)
    nextTick(scrollEnd)
    return
  }

  let r = null
  try {
    r = await api.aiAsk(q, snapshot({ prevMonth: prevSum.value }))
  } catch (e) {
    r = null
  }

  /* 模型没答上来：只说实话，不猜用户想问什么，免得答非所问 */
  if (!r || !r.intent) {
    updateAiMsg(i, { typing: false, text: '后端没连上，这句没答上来，等下再问一次？', chips: null })
    nextTick(scrollEnd)
    return
  }

  const text = (r.text || '').trim()
  const chips = r.intent === 'record' ? pickChips('total') : []

  if (r.intent === 'record') {
    const rec = r.rec || {}
    /* 只给了大类（「午饭」「买菜」这种笼统说法）：先问是哪一种，别替人挑二级 */
    const cat = catByKey(rec.catKey)
    if (cat && !rec.subKey && cat.subs.length) {
      updateAiMsg(i, {
        typing: false,
        text: text || `这句算到${cat.name}，具体是哪一种？`,
        amt: Number(rec.amount) || null,
        chipWrap: true,
        chips: cat.subs.map((s) => ({ t: s.name, a: 'sub', v: s.name, c: cat.key }))
      })
      nextTick(scrollEnd)
      return
    }
    const bill = billFromRec(rec, q)
    if (!bill) {
      updateAiMsg(i, { typing: false, text: text || '这句里没认出金额，像「午饭 26」这样说就行。', chips })
      nextTick(scrollEnd)
      return
    }
    updateAiMsg(i, {
      typing: false,
      text: text || '确认一下就记进账本',
      chips: null,
      card: 'receipt',
      data: receiptData(bill, true),
      draft: bill
    })
    nextTick(scrollEnd)
    return
  }

  if (r.intent === 'clarify') {
    const amt = Number((r.rec && r.rec.amount) || 0)
    slot = amt ? { amount: amt } : null
    updateAiMsg(i, {
      typing: false,
      text: text || `这句只听出金额 ¥${fmt(amt)}，要记到哪个分类？`,
      chips: null,
      amt: amt || null
    })
    nextTick(scrollEnd)
    return
  }

  const spec = specOf(r.intent, r.category)
  let outChips = chips.length ? chips : spec.chips || null
  if (outChips && outChips.some((c) => (c.t || c) === q)) outChips = pickChips(chipKind(r.intent), q)
  updateAiMsg(i, {
    typing: false,
    text: text || spec.text || '',
    chips: outChips,
    card: spec.card || null,
    data: spec.data || null
  })
  nextTick(scrollEnd)
}

/* 意图 → 本地算好的卡；数字一个都不让模型碰 */
function specOf(intent, category) {
  if (intent === 'budget') return budgetSpec()
  if (intent === 'flow') return flowSpec()
  if (intent === 'week') return weekSpec()
  if (intent === 'month_prev') return prevSpec()
  if (intent === 'top') return topSpec()
  if (intent === 'category') return catSpec(category)
  if (intent === 'expense_total') return detailSpec()
  return { chips: pickChips('total') }
}

/* 本月支出明细：按一级分类排开 */
function detailSpec() {
  const b = budget.value
  if (!b.count) return { chips: pickChips('total') }
  const cats = catStat.value.slice(0, 4).map((c) => ({
    name: c.name,
    value: fmt(c.value),
    pct: b.expense > 0 ? Math.max(3, +((c.value / b.expense) * 100).toFixed(1)) : 0
  }))
  return {
    card: 'detail',
    data: {
      title: `${state.month}月支出构成`,
      range: `${b.count} 笔`,
      cats,
      more: catStat.value.length > 4 ? `还有 ${catStat.value.length - 4} 类没列出来` : ''
    },
    chips: pickChips('total')
  }
}

/* 预算执行：还是那三条进度 */
function budgetSpec() {
  return { card: 'budget', chips: pickChips('budget') }
}

/* 本月收支：三栏 + 结余率 */
function flowSpec() {
  const b = budget.value
  const rate = b.income > 0 ? Math.max(0, Math.min(1, b.net / b.income)) : 0
  return {
    card: 'flow',
    data: {
      month: `${state.year}年${state.month}月`,
      income: fmt(b.income),
      expense: fmt(b.expense),
      saveRate: pc(rate),
      saveRateNum: +(rate * 100).toFixed(1),
      savePer100: (rate * 100).toFixed(0),
      count: b.count
    },
    chips: pickChips('bills')
  }
}

/* 单看一类：把这一类这个月的账一笔行式列出来 */
function catSpec(name) {
  const catName = name || (catStat.value[0] && catStat.value[0].name)
  const rows = state.bills
    .filter((b) => Number(b.amount) < 0 && b.catName === catName)
    .sort((a, b) => Math.abs(Number(b.amount)) - Math.abs(Number(a.amount)))
  if (!rows.length) return { chips: pickChips('category') }
  return {
    card: 'bills',
    data: {
      title: `${catName} · 本月`,
      range: `${rows.length} 笔`,
      items: rows.map((b) => ({
        id: b.id,
        iconKey: b.subKey || b.catKey,
        note: b.note || b.subName,
        subName: b.subName,
        account: b.account || '',
        time: b.billTime || monthDay(b.billDate),
        amount: fmt(Math.abs(Number(b.amount)))
      }))
    },
    chips: pickChips('category')
  }
}

/* 上个月：用已经拉到的汇总摆收支卡 */
function prevSpec() {
  const p = prevSum.value
  if (!p || !p.count) return { chips: pickChips('total') }
  const i = Number(p.income.replace(/,/g, ''))
  const e = Number(p.expense.replace(/,/g, ''))
  const rate = i > 0 ? Math.max(0, Math.min(1, (i - e) / i)) : 0
  return {
    card: 'flow',
    data: {
      month: p.month,
      income: p.income,
      expense: p.expense,
      saveRate: pc(rate),
      saveRateNum: +(rate * 100).toFixed(1),
      savePer100: (rate * 100).toFixed(0),
      count: p.count
    },
    chips: pickChips('total')
  }
}

/* 本周 vs 上周：本地按日期筛 */
function weekSpec() {
  const now = new Date()
  const wd = (now.getDay() + 6) % 7
  const mon = new Date(now.getFullYear(), now.getMonth(), now.getDate() - wd)
  const lastMon = new Date(mon.getFullYear(), mon.getMonth(), mon.getDate() - 7)
  const lastSun = new Date(mon.getTime() - 86400000)
  const pick = (from, to) =>
    state.bills.filter((b) => Number(b.amount) < 0 && b.billDate >= ymd(from) && b.billDate <= ymd(to))
  const out = pick(mon, now)
  const prevOut = pick(lastMon, lastSun)
  if (!out.length) return { chips: pickChips('week') }
  const t = (arr) => +arr.reduce((s, x) => s + Math.abs(Number(x.amount)), 0).toFixed(2)
  const sum = t(out)
  const prev = t(prevOut)
  const map = new Map()
  out.forEach((b) => {
    const k = b.catName || '其他'
    map.set(k, (map.get(k) || 0) + Math.abs(Number(b.amount)))
  })
  const first = [...map.entries()].sort((a, b) => b[1] - a[1])[0]
  const diff = +(sum - prev).toFixed(2)
  return {
    card: 'period',
    data: {
      title: '本周 vs 上周',
      aLabel: '本周',
      a: fmt(sum),
      bLabel: '上周',
      b: fmt(prev),
      bW: sum > 0 ? Math.min(100, Math.round((prev / sum) * 100)) : 0,
      deltaTxt: prev > 0 ? `${diff >= 0 ? '+' : ''}${((diff / prev) * 100).toFixed(1)}%` : '上周没花',
      down: diff < 0,
      topName: first[0],
      topValue: fmt(first[1]),
      topPct: pc(first[1] / sum)
    },
    chips: pickChips('week')
  }
}

/* 大额：把最贵的三笔列出来 */
function topSpec() {
  const list = state.bills
    .filter((b) => Number(b.amount) < 0)
    .sort((a, b) => Math.abs(Number(b.amount)) - Math.abs(Number(a.amount)))
    .slice(0, 3)
  if (!list.length) return { chips: pickChips('bills') }
  return {
    card: 'top',
    data: {
      count: state.bills.filter((b) => Number(b.amount) < 0).length,
      items: list.map((b) => ({
        id: b.id,
        iconKey: b.subKey || b.catKey,
        subName: b.subName,
        catName: b.catName,
        account: b.account || '',
        dateTxt: monthDay(b.billDate),
        amount: fmt(Math.abs(Number(b.amount)))
      }))
    },
    chips: pickChips('bills')
  }
}

function ymd(d) {
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`
}

/* 在分类表里找用户说到的类目：先认二级，再认一级 */
function hitCat(q) {
  const all = [...CATS.pay, ...CATS.inc]
  for (const cat of all) {
    for (const sub of cat.subs) {
      if (sub.name && q.includes(sub.name)) return { cat, sub }
    }
  }
  for (const cat of all) {
    if (q.includes(cat.name)) return { cat, sub: cat.subs[0] || null }
  }
  return null
}

function buildBill(o) {
  const d = new Date()
  if (o.from) {
    const r = o.from
    return {
      billDate: todayStr(),
      billTime: `${pad2(d.getHours())}:${pad2(d.getMinutes())}`,
      catKey: r.catKey,
      catName: r.catName,
      subKey: r.subKey,
      subName: r.subName,
      note: r.note || r.subName,
      amount: r.amount,
      expense: r.expense,
      account: '微信'
    }
  }
  return {
    billDate: todayStr(),
    billTime: `${pad2(d.getHours())}:${pad2(d.getMinutes())}`,
    catKey: o.cat.key,
    catName: o.cat.name,
    subKey: o.sub ? o.sub.key : o.cat.key,
    subName: o.sub ? o.sub.name : o.cat.name,
    note: o.note,
    amount: o.amount,
    expense: o.expense,
    account: '微信'
  }
}

function firstLine(b) {
  return `要记：${b.catName} · ${b.subName} ${money(b)}`
}

/* 收入带个加号，省掉「（收入）」这种要换行的尾巴 */
function money(b) {
  return `${b.expense ? '' : '+'}¥${fmt(b.amount)}`
}

function monthDay(s) {
  if (!s) return ''
  const [, m, d] = String(s).split('-')
  return `${Number(m)}月${Number(d)}日`
}

/* 回执卡要的数字：这笔算进去之后的支出、剩余预算和日均 */
function receiptData(b, apply) {
  const amt = Number(b.amount) || 0
  const add = apply && b.expense ? amt : 0
  const exp = budget.value.expense + add
  const left = Math.max(0, budget.value.left - add)
  const used = budget.value.budget > 0 ? Math.min(1, Math.max(0, (budget.value.budget - left) / budget.value.budget)) : 0
  const d = dayInfo.value
  const rest = Math.max(1, d.total - d.passed)
  /* 口径跟设置里的动态日预算开关一致：关掉就是「月预算 ÷ 当月天数」 */
  const dyn = state.settings.dynDaily !== false
  const dayLeft = dyn ? left / rest : (budget.value.budget > 0 ? budget.value.budget / d.total : left / rest)
  return {
    iconKey: b.subKey || b.catKey,
    subName: b.subName,
    catName: b.catName,
    time: b.billTime || '',
    account: b.account || '微信',
    amount: amt,
    expense: !!b.expense,
    monthLabel: `${state.month}月`,
    expenseTotal: exp,
    budgetLeft: left,
    usedPct: (used * 100).toFixed(1),
    usedPctTxt: pc(used),
    dailyLeft: dayLeft
  }
}

/* 认出来的那笔先摆成回执，按「记进账本」才真写 */
function draftMsg(b) {
  say('', { eyebrow: '要记一笔', text: '确认一下就记进账本', card: 'receipt', data: receiptData(b, true), draft: b })
}

/* 确认后才写账单，回执原地改成「记好了」 */
async function confirmMsg(i) {
  const m = state.aiMsgs[i]
  if (!m || !m.draft || m.busy) return
  m.busy = true
  const b = m.draft
  try {
    await createBill(b)
    const data = receiptData(b, false)
    updateAiMsg(i, {
      text: `这是本月第 ${budget.value.count || 1} 笔，预算已经用掉 ${data.usedPctTxt}`,
      eyebrow: '记好了',
      card: 'receipt',
      data,
      draft: null,
      busy: false,
      bill: b,
      chips: [
        pickChips('budget')[0],
        { t: '改一下这笔', a: 'edit' }
      ]
    })
  } catch (e) {
    m.busy = false
    say('这句没记进去，后端没连上')
  }
  nextTick(scrollEnd)
}

/* 只认出金额：带着这个数进手动面板 */
function toManualAmount(a) {
  slot = null
  state.composeType = 'pay'
  state.composePreset = { amount: a }
  state.aiOpen = false
  state.composeOpen = true
}

function say(t, extra) {
  pushAiMsg({ role: 'ai', text: t, at: hhmm(), ...(extra || {}) })
  nextTick(scrollEnd)
}

function hhmm() {
  const d = new Date()
  return `${pad2(d.getHours())}:${pad2(d.getMinutes())}`
}

/* 模型可能用 \n 分段，界面上按段落排 */
function paras(t) {
  if (!t) return []
  return String(t)
    .split(/\n+/)
    .map((s) => s.trim())
    .filter(Boolean)
}

/* 模型给的分类 key / 中文名，都换成本地那套分类对象 */
function catByKey(key) {
  if (!key) return null
  const k = String(key).trim()
  return [...CATS.pay, ...CATS.inc].find((c) => c.key === k || c.name === k) || null
}

/* 补上二级：用上一条记着的金额直接出回执 */
function pickSub(m, c) {
  const cat = catByKey(c.c)
  const sub = cat && cat.subs.find((s) => s.name === c.v || s.key === c.v)
  const amount = m.amt
  if (!cat || !sub || !amount) return
  const idx = state.aiMsgs.indexOf(m)
  if (idx >= 0) updateAiMsg(idx, { chips: null, chipWrap: false, amt: null })
  draftMsg(
    buildBill({
      cat,
      sub,
      amount,
      note: sub.name,
      expense: !CATS.inc.some((x) => x.key === cat.key)
    })
  )
}

function billFromRec(rec, q) {
  if (!rec) return null
  const amount = Number(rec.amount) || 0
  if (!amount) return null
  const all = [...CATS.pay, ...CATS.inc]
  const catKey = (rec.catKey || '').trim()
  const subKey = (rec.subKey || '').trim()
  let hit = null
  if (catKey || subKey) {
    for (const cat of all) {
      if (catKey && cat.key !== catKey && cat.name !== catKey) continue
      for (const sub of cat.subs) {
        if (subKey && sub.key !== subKey && sub.name !== subKey) continue
        hit = { cat, sub }
        break
      }
      if (hit) break
      /* 只给了一级：落它第一个二级 */
      if (catKey && (cat.key === catKey || cat.name === catKey)) {
        hit = { cat, sub: cat.subs[0] || null }
        break
      }
    }
  }
  if (!hit) return null
  return buildBill({
    cat: hit.cat,
    sub: hit.sub,
    amount,
    note: rec.note || (hit.sub ? hit.sub.name : hit.cat.name),
    expense: !CATS.inc.some((c) => c.key === hit.cat.key)
  })
}

/* 账本快照：数字全在本地算好、格式化好，模型只负责引用，不许自己算 */
function snapshot(extra) {
  const b = budget.value
  const d = dayInfo.value
  return {
    month: `${state.year}年${state.month}月`,
    income: fmt(b.income),
    expense: fmt(b.expense),
    net: fmt(b.net),
    count: b.count,
    budget: fmt(b.budget),
    budgetLeft: fmt(b.left),
    usedPct: Number((b.pct * 100).toFixed(1)),
    daysPassed: d.passed,
    daysTotal: d.total,
    timePct: Number((d.pct * 100).toFixed(1)),
    topCats: catStat.value.slice(0, 5).map((c) => ({
      name: c.name,
      value: fmt(c.value),
      pct: b.expense > 0 ? Number(((c.value / b.expense) * 100).toFixed(1)) : 0
    })),
    /* 问某一类时不能只说「没有」，把各分类总额摆全 */
    catList: catStat.value.map((c) => ({
      name: c.name,
      value: fmt(c.value),
      pct: b.expense > 0 ? Number(((c.value / b.expense) * 100).toFixed(1)) : 0
    })),
    week: {
      expense: fmt(weekInfo.value.expense),
      prev: fmt(weekInfo.value.prev),
      count: weekInfo.value.count,
      topName: weekInfo.value.topName,
      topValue: fmt(weekInfo.value.topValue),
      cats: weekInfo.value.cats
    },
    topBills: topBills.value,
    ...(extra || {})
  }
}

/* 点建议胶囊：能直接问的就当发了一句，能直接做的就去做 */
function runChip(c, m) {
  if (typeof c === 'string') {
    text.value = c
    send()
    return
  }
  if (c.a === 'edit' && m.bill) {
    editIt(m.bill)
    return
  }
  if (c.a === 'sub') {
    pickSub(m, c)
    return
  }
  if (c.a === 'manual') {
    toManualAmount(c.v)
    return
  }
  if (c.a === 'pick') {
    pickCat(m, c.v)
    return
  }
  text.value = c.t
  send()
}

/* 「直接说个分类」：就地把几类常用的摆成胶囊，省得打字 */
function sayCat(m) {
  const names = ['餐饮', '交通', '购物', '休闲娱乐', '住房', '医疗健康']
  const idx = state.aiMsgs.indexOf(m)
  if (idx < 0) return
  updateAiMsg(idx, {
    chipWrap: true,
    chips: [
      { t: '手动记一笔', a: 'manual', v: m.amt },
      ...names.map((n) => ({ t: n, a: 'pick', v: n }))
    ]
  })
  nextTick(scrollEnd)
}

/* 补上类目就用上一条记着的金额出确认卡 */
function pickCat(m, name) {
  const hit = hitCat(name)
  if (!hit || !m.amt) return
  const amount = m.amt
  const idx = state.aiMsgs.indexOf(m)
  slot = null
  if (idx >= 0) updateAiMsg(idx, { chips: null, chipWrap: false, amt: null })
  const bill = buildBill({
    cat: hit.cat,
    sub: hit.sub,
    amount,
    note: hit.sub ? hit.sub.name : hit.cat.name,
    expense: !CATS.inc.some((c) => c.key === hit.cat.key)
  })
  draftMsg(bill)
}

/* 记账结果不对：带着这句进手动面板改 */
function editIt(b) {
  state.composeType = 'pay'
  state.composePreset = b
  state.aiOpen = false
  state.composeOpen = true
}

function toManual() {
  state.aiOpen = false
  state.composeOpen = true
}

/* 清空对话：面板内出一条回执，撤销能把整段拉回来 */
function clear() {
  const old = clearAiMsgs()
  if (!old.length) return
  text.value = ''
  nextPlaceholder()
  slot = null
  openBills.value = {}
  clearedBackup = old
  cleared.value = true
  clearTimeout(noteTimer)
  noteTimer = setTimeout(() => { cleared.value = false }, 4000)
  nextTick(() => inputEl.value?.focus())
}

function undoClear() {
  restoreAiMsgs(clearedBackup)
  cleared.value = false
  clearedBackup = []
  clearTimeout(noteTimer)
  nextTick(scrollEnd)
}

onUnmounted(() => clearTimeout(noteTimer))

function close() {
  slot = null
  state.aiOpen = false
}
</script>
