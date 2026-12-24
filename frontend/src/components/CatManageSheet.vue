<template>
  <div class="mp" v-show="state.page === 'cat'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>分类管理</h2>
    </div>

    <div class="mp-body">
      <div class="mg-seg">
        <button :class="{ on: kind === 'pay' }" @click="kind = 'pay'">支出分类</button>
        <button :class="{ on: kind === 'inc' }" @click="kind = 'inc'">收入分类</button>
      </div>

      <div class="mg-card ct-lv1">
        <button class="mg-row tap" v-for="g in tree" :key="g.key" @click="openGroup(g)">
          <CatIcon :src="`/icons/lv1_${g.key}.webp`" :name="g.name" />
          <span class="mg-main">
            <b class="mg-n">{{ g.name }}</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
          </b>
        </button>
        <div class="mg-empty" v-if="!tree.length">还没有分类</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import CatIcon from './CatIcon.vue'
import { state, loadCats, closePage, openCatDetail } from '../store/ledger'

const kind = ref('pay')
const tree = computed(() => (kind.value === 'pay' ? state.cats.pay : state.cats.inc) || [])

watch(
  () => state.page === 'cat',
  (v) => {
    if (!v) return
    if (!state.cats.pay.length && !state.cats.inc.length) loadCats()
  }
)

function openGroup(g) {
  openCatDetail({ kind: kind.value, catKey: g.key, catName: g.name, subKey: '', subName: '' })
}

function close() {
  closePage()
}
</script>
