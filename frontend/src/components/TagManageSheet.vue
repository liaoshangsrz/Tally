<template>
  <div class="mp" v-show="state.page === 'tag'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>标签管理</h2>
    </div>

    <div class="mp-body">
      <p class="mp-tip">标签打在单笔账上，方便筛「可报销」「冲动消费」这类</p>

      <div>
        <div class="mg-skel" v-if="!ready"><i></i><i></i></div>
        <div class="mg-card" v-else>
          <div class="mg-row tap" v-for="t in state.tags" :key="t.id" @click="open(t)">
            <span class="mg-ic"><i class="dot" :style="{ background: t.color }"></i></span>
            <span class="mg-main">
              <b class="mg-n">{{ t.name }}</b>
              <small class="mg-m">{{ t.count ? `已用在 ${t.count} 笔上` : '还没用过' }}</small>
            </span>
            <b class="st-chev">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
            </b>
          </div>
          <div class="mg-empty" v-if="ready && !state.tags.length">还没有标签，新建一个试试</div>
        </div>

        <div class="mg-form" v-if="adding">
          <span class="mg-lab">名字</span>
          <input ref="nameEl" v-model="form.name" class="mg-in" maxlength="6" placeholder="标签名，最多 6 个字" @keydown.enter="save" />
          <span class="mg-lab">颜色</span>
          <div class="mg-colors">
            <i v-for="c in COLORS" :key="c" :style="{ background: c }" :class="{ on: form.color === c }" @click="form.color = c"></i>
          </div>
          <div class="mg-chips">
            <button class="mg-chip on" @click="save">保存</button>
            <button class="mg-chip" @click="adding = false">取消</button>
          </div>
        </div>

        <button class="mg-add" v-else @click="startNew">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M12 6v12M6 12h12" />
          </svg>
          新建标签
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, reactive, ref, watch } from 'vue'
import api from '../api'
import { state, loadTags, toast, closePage, openTagDetail } from '../store/ledger'
import { TAG_COLORS } from '../utils/tagColors'

const COLORS = TAG_COLORS

const adding = ref(false)
const ready = ref(false)
const nameEl = ref(null)
const form = reactive({ name: '', color: COLORS[0] })

watch(
  () => state.page === 'tag',
  (v) => {
    if (!v) return
    adding.value = false
    ready.value = false
    loadTags().catch(() => {}).finally(() => { ready.value = true })
  }
)

function startNew() {
  adding.value = true
  form.name = ''
  form.color = COLORS[0]
  nextTick(() => nameEl.value?.focus())
}

async function save() {
  const name = form.name.trim()
  if (!name) return toast('标签名不能为空')
  try {
    await api.createTag({ name, color: form.color })
    await loadTags()
    adding.value = false
    toast('已保存')
  } catch (e) {
    toast(e.message || '保存失败')
  }
}

function open(t) {
  adding.value = false
  openTagDetail(t.name)
}

function close() {
  closePage()
}
</script>
