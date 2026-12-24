<template>
  <div class="compose" :class="['t-' + state.composeType, { ai: aiMode }]">
    <div class="compose-card">
      <!-- 手动态：最近记过的二级分类，点一下直接带分类进面板 -->
      <div v-if="!aiMode" class="cp-chips" :class="{ n4: quickCats.length === 4 }">
        <button v-for="c in quickCats" :key="c.subKey" class="cp-chip" :title="`记一笔${c.name}`" @click="quick(c)">
          <span class="c"><CatPic :src="`/icons/${c.icon}`" :name="c.name" /></span>
          <em>{{ c.name }}</em>
        </button>
      </div>
      <!-- AI 态：常用分类收起来，这一行改成聊天框的镜像，点开就是完整对话 -->
      <button v-else class="cp-mirror" :title="state.aiMsgs.length ? '打开 AI 对话' : 'AI 记账会记进聊天框'" @click="openChat">
        <img class="mri" src="/icons/ai_spark.webp" alt="" />
        <em>{{ mirrorText }}</em>
        <svg class="mrg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M9.5 6l6 6-6 6" />
        </svg>
      </button>

      <div class="compose-bar">
        <!-- 手动态：票据圆钮，点一下切收支 -->
        <button
          v-if="!aiMode"
          class="cp-ava"
          aria-label="切换收支"
          :title="state.composeType === 'inc' ? '正在记收入，点一下改记支出' : '正在记支出，点一下改记收入'"
          @click="toggleType"
        >
          <svg :class="{ pop: poping }" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15.2 7.8a3.2 3.2 0 00-3.2-3.2H6.4A3.2 3.2 0 003.2 7.8v8.4a3.2 3.2 0 003.2 3.2h5.6a3.2 3.2 0 003.2-3.2" />
            <path d="M7.8 8.1l1.6 2.1 1.6-2.1M9.4 10.2v4.7M7.6 12.1h3.6M7.6 14.2h3.6" />
            <template v-if="state.composeType === 'inc'">
              <path d="M21.2 12h-7.4M16.8 9l-3 3 3 3" />
            </template>
            <template v-else>
              <path d="M13.8 12h7.4M18.2 9l3 3-3 3" />
            </template>
          </svg>
        </button>
        <!-- AI 态：星芒 + 呼吸光圈 -->
        <span v-else class="cp-ava cp-ava-ai"><img src="/icons/ai_spark.webp" alt="" /></span>

        <button v-if="!aiMode" class="cp-open" @click="open">
          <span class="cp-ph">{{ state.composeType === 'inc' ? '记一笔收入' : '来记笔账吧' }}</span>
        </button>
        <!-- AI 态：中间这一格不再是真输入，点一下就把对话卡片唤出来 -->
        <button v-else class="cp-open cp-cue" title="打开 AI 对话" @click="openPanel">
          <span class="cp-ph">说一句，如“午饭 25 微信”</span>
        </button>

        <button
          v-if="!aiMode && aiOn"
          class="cp-ai"
          title="AI 记账：说一句就记"
          @click="enterAi"
        >
          <img class="aii" src="/icons/ai_spark.webp" alt="" />
          <em>AI 记账</em>
        </button>
        <!-- AI 态：这里就是退出按钮，药丸形，和上面那颗同一套配色。
             AI 关掉的账号两个都不显示，不然会冒出一颗点不了的「退出 AI 记账」 -->
        <button v-else-if="aiMode" class="cp-exit" title="退出 AI 记账" @click="exitAi">
          <em>退出 AI 记账</em>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, ref } from 'vue'
import { state } from '../store/ledger'
import { aiOff } from '../store/auth'

const poping = ref(false)
let popTimer = 0

/* 演示账号、或者用户自己关掉了 AI，这颗按钮就不该出现 */
const aiOn = computed(() => !aiOff())

/* ===== AI 记账：同一张卡片切形态 ===== */
const aiMode = ref(false)

/* 卡片顶行显示聊天框最后一条 AI 消息，没有就显示引导语 */
const mirrorText = computed(() => {
  const last = [...state.aiMsgs].reverse().find((m) => m.role === 'ai')
  if (last) return last.text
  if (state.aiMsgs.length) return '在 AI 里接着聊…'
  return '说一句，AI 记进聊天框'
})

function enterAi() {
  aiMode.value = true
}

function exitAi() {
  aiMode.value = false
}

function openChat() {
  openPanel()
}

/* 点中间那格：对话卡片从记账条的位置长出来（浮起卡片样式） */
function openPanel() {
  state.aiStyle = 'float'
  state.aiOpen = true
}

/* 当前记账方向下最近用过的二级分类，最多 4 个；一条记录都没有时给几个常用项兜底 */
const FALLBACK = {
  pay: [
    { catKey: 'canyin', subKey: 'canyin_kuaican', name: '快餐' },
    { catKey: 'canyin', subKey: 'canyin_huoguo', name: '火锅' },
    { catKey: 'jiaotong', subKey: 'jiaotong_dache', name: '打车租车' },
    { catKey: 'gouwu', subKey: 'gouwu_shenghuo', name: '生活用品' }
  ],
  inc: [
    { catKey: 'zhiye', subKey: 'zhiye_gongzi', name: '基本工资' },
    { catKey: 'zhiye', subKey: 'zhiye_jiangjin', name: '绩效奖金' },
    { catKey: 'jingying', subKey: 'jingying_fuye', name: '副业兼职' },
    { catKey: 'touzi', subKey: 'touzi_shouru', name: '投资收入' }
  ]
}

/* 空账本补位时的分类优先级 */
const HOT = ['canyin', 'jiaotong', 'gouwu', 'shenghuo', 'juzhu', 'yule', 'yiliao', 'xuexi']

const quickCats = computed(() => {
  const wantInc = state.composeType === 'inc'
  const seen = new Set()
  const out = []
  const bills = [...state.bills].sort((a, b) =>
    `${b.billDate} ${b.billTime}`.localeCompare(`${a.billDate} ${a.billTime}`)
  )
  for (const b of bills) {
    /* 收入态只看进账，支出态只看花出去的 */
    if ((Number(b.amount) > 0) !== wantInc || !b.subKey || seen.has(b.subKey)) continue
    seen.add(b.subKey)
    out.push({
      catKey: b.catKey,
      subKey: b.subKey,
      name: b.subName || b.catName,
      icon: `${b.subKey}.webp`
    })
    if (out.length === 4) break
  }
  /* 一条都没记过时，用当前账本能选的分类补位：推荐里不能出现这本账没有的分类 */
  if (!out.length) {
    const tree = [...((wantInc ? state.cats.inc : state.cats.pay) || [])]
    /* 高频的先排：空账本第一眼看到餐饮、交通，比按建表顺序排更像回事 */
    const rank = (k) => {
      const i = HOT.indexOf(k)
      return i < 0 ? 99 : i
    }
    tree.sort((a, b) => rank(a.key) - rank(b.key))
    for (const g of tree) {
      const sub = (g.subs || [])[0]
      if (!sub) continue
      out.push({ catKey: g.key, subKey: sub.key, name: sub.name, icon: `${sub.key}.webp` })
      if (out.length === 4) break
    }
    if (out.length) return out
    return FALLBACK[state.composeType].map((f) => ({ ...f, icon: `${f.subKey}.webp` }))
  }
  return out
})

function toggleType() {
  state.composeType = state.composeType === 'inc' ? 'pay' : 'inc'
  poping.value = true
  clearTimeout(popTimer)
  popTimer = setTimeout(() => { poping.value = false }, 340)
}

function open() {
  state.composeOpen = true
}

/* 点分类胶囊：直接带着这个分类进面板，省掉「打开→找分类」两步 */
function quick(c) {
  state.composePreset = { catKey: c.catKey, subKey: c.subKey || null }
  state.composeOpen = true
}
</script>
