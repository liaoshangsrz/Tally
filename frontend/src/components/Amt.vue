<script setup>
import { computed } from 'vue'
import { splitAmt } from '../utils/format'

/**
 * 大号金额：整数段用当前字号，小数段小一号（.64em）
 * 小号金额（列表行、脚注）不要用它，整串同字号才不碎
 */
const props = defineProps({
  v: { type: [Number, String], default: 0 },
  prefix: { type: String, default: '¥' },
})

const p = computed(() => splitAmt(props.v))
</script>

<template>
  <span class="amt">{{ prefix }}{{ p.i }}<em class="amt-d">.{{ p.d }}</em></span>
</template>
