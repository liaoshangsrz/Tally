<template>
  <span class="bico" :style="{ width: size + 'px', height: size + 'px' }">
    <img v-if="!bad" :src="src" :alt="alt" @error="bad = true" />
    <span
      v-else
      class="bico-ph"
      :style="{ background: bg, fontSize: Math.round(size * 0.4) + 'px' }"
    >{{ (alt || '账').slice(0, 1) }}</span>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  name: { type: String, default: 'bk_main' },
  size: { type: Number, default: 40 },
  alt: { type: String, default: '账本' }
})

const bad = ref(false)
const src = computed(() => {
  const raw = props.name || 'bk_main'
  /* 兼容老数据里存的完整路径，例如旧版 /icons/books/1.png */
  if (raw.startsWith('/')) {
    const base = raw.split('/').pop().replace(/\.(png|webp)$/i, '')
    return `/icons/books/${base === '1' ? 'bk_main' : base}.webp`
  }
  return `/icons/books/${raw}.webp`
})

watch(src, () => (bad.value = false))

/* 没有图标时用名字首字兜底，底色按名字散列挑一个 */
const COLORS = ['#3b6ef5', '#ff8a1f', '#2fa87e', '#7c58e0', '#e0517f']
const bg = computed(() => {
  let h = 0
  for (const ch of props.alt) h = (h * 31 + ch.charCodeAt(0)) % 997
  return COLORS[h % COLORS.length]
})
</script>

<style>
.bico {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
}
.bico img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
}
.bico-ph {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 700;
}
</style>
