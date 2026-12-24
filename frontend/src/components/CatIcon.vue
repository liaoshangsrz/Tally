<template>
  <span class="mg-ic cat-ic" :class="{ 'fb-ic': !(ok && url) }">
    <img v-if="ok && url" :src="url" alt="" @error="ok = false" />
    <i v-else class="fb">{{ ch }}</i>
  </span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  subKey: { type: String, default: '' },
  src: { type: String, default: '' },
  name: { type: String, default: '' }
})

// 新加的分类没有图标文件，加载失败就退成首字方块，不留破图
const ok = ref(true)
const url = computed(() => props.src || (props.subKey ? `/icons/${props.subKey}.webp` : ''))
watch(
  () => [props.subKey, props.src],
  () => (ok.value = true)
)

const ch = computed(() => (props.name || '？').charAt(0))
</script>
