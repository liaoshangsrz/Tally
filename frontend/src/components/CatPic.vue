<template>
  <img v-if="ok && url" :src="url" alt="" @error="ok = false" />
  <i v-else class="cat-fb">{{ ch }}</i>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  subKey: { type: String, default: '' },
  src: { type: String, default: '' },
  name: { type: String, default: '' }
})

/* 新加的分类没有图标文件，加载失败就退回卡通字体首字 */
const ok = ref(true)
const url = computed(() => props.src || (props.subKey ? `/icons/${props.subKey}.webp` : ''))
watch(
  () => [props.subKey, props.src],
  () => (ok.value = true)
)
const ch = computed(() => (props.name || '？').trim().charAt(0) || '？')
</script>
