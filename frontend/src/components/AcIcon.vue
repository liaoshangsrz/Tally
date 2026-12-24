<template>
  <span class="aci" :style="{ width: px, height: px }">
    <!-- 银行：底色 + 一个汉字，比硬画 logo 干净，也认得出是哪家 -->
    <svg v-if="bank" :width="px" :height="px" viewBox="0 0 40 40" fill="none">
      <circle cx="20" cy="20" r="14.5" :fill="bank[1]" />
      <text x="20" y="20" text-anchor="middle" dominant-baseline="central" font-size="17" font-weight="700" fill="#fff">{{ bank[0] }}</text>
    </svg>
    <img v-else-if="src && imgOk" :src="src" alt="" draggable="false" @error="imgOk = false" />
    <svg v-else :width="px" :height="px" viewBox="0 0 40 40" fill="none">
      <circle cx="20" cy="20" r="14.5" class="aci-def" />
      <text x="20" y="20" text-anchor="middle" dominant-baseline="central" font-size="15" font-weight="700" class="aci-def-t">?</text>
    </svg>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const imgOk = ref(true)
const props = defineProps({
  icon: { type: String, default: 'savings' },
  size: { type: [Number, String], default: 30 }
})

const px = computed(() => Number(props.size) + 'px')

const BANKS = {
  icbc: ['工', '#C8102E'],
  ccb: ['建', '#0066B3'],
  abc: ['农', '#00954E'],
  boc: ['中', '#B01F24'],
  cmb: ['招', '#C7000B'],
  comm: ['交', '#0A4C9E'],
  psbc: ['邮', '#007A33'],
  cmbc: ['民', '#0F5EA8']
}

const PICS = [
  'wechat', 'alipay', 'savings', 'creditcard', 'cash', 'huabei', 'jiebei', 'jd',
  'bus', 'meal', 'yuebao', 'lingqian', 'deposit', 'stock', 'fund', 'custom'
]

/* 老数据里的通用 bank 图标统一显示成招行，避免破图 */
const key = computed(() => (props.icon === 'bank' ? 'cmb' : props.icon))
const bank = computed(() => BANKS[key.value] || null)
const src = computed(() => (PICS.includes(key.value) ? `/icons/acc/${key.value}.webp` : ''))
watch(key, () => (imgOk.value = true))
</script>

<style>
.aci {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
}
.aci img,
.aci svg {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: contain;
}
/* 没认出来的账户给个中性问号圈，跟着主题走 */
.aci-def { fill: var(--fill); }
.aci-def-t { fill: var(--g1); }
</style>
