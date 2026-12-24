<template>
  <div class="bdp-pick" :class="{ on: !!state.pick }">
    <div class="pk-mask" @click="dismiss"></div>

    <div class="pk-sheet">
      <div class="pk-bar">
        <button v-if="canBack" class="pk-back" @click="back">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 6l-6 6 6 6" />
          </svg>
          返回
        </button>
        <b>{{ pick.title }}</b>
        <button class="pk-close" @click="confirm">{{ showSave ? '保存' : '关闭' }}</button>
      </div>

      <div class="pk-body">
        <!-- 普通列表：账户 / 账本 / 标签 -->
        <div v-if="pick.mode === 'list'" class="pk-list">
          <button
            v-for="it in listItems"
            :key="it.value"
            class="pk-item"
            :class="{ on: isChecked(it) }"
            @click="chooseItem(it)"
          >
            <span class="pk-l">
              <BookIcon v-if="it.kind === 'book'" :name="it.icon" :size="26" :alt="it.label" />
              <AcIcon v-else-if="it.icon" :icon="it.icon" :size="26" />
              <i v-else-if="it.color" class="pk-dot" :style="{ background: it.color }"></i>
              <span v-else class="pk-ic-ph"></span>
              <span>{{ it.label }}</span>
            </span>
            <svg v-if="isChecked(it)" class="arw" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" style="color:#3b6ef5">
              <path d="M5 12.5l4.5 4.5L19 7" />
            </svg>
          </button>
        </div>

        <!-- 分类：一级 -->
        <div v-else-if="pick.level !== 'l2'" class="pk-grid">
          <button
            v-for="c in cats"
            :key="c.key"
            class="pk-cell"
            :class="{ on: c.key === pick.catKey }"
            @click="enterCat(c)"
          >
            <CatPic :src="`/icons/lv1_${c.key}.webp`" :name="c.name" />
            <span>{{ c.name }}</span>
          </button>
        </div>

        <!-- 分类：二级 -->
        <div v-else class="pk-grid">
          <button
            v-for="s in subs"
            :key="s.key"
            class="pk-cell"
            :class="{ on: s.key === pick.subKey }"
            @click="chooseSub(s)"
          >
            <CatPic :sub-key="s.key" :name="s.name" />
            <span>{{ s.name }}</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import CatPic from './CatPic.vue'
import { computed, ref, watch } from 'vue'
import { state, closePick } from '../store/ledger'
import { CATS } from '../data/categories'
import AcIcon from './AcIcon.vue'
import BookIcon from './BookIcon.vue'
import { tagList, joinTags } from '../utils/tags'

const empty = { mode: '', title: '', items: [], level: 'l1', type: 'pay', catKey: null, subKey: null, current: '', multi: false, selected: [], initial: [], dirty: false }
/* 关闭时 state.pick 立即变 null，但面板还要滑下去，先留住最后一次内容避免瞬间清空抖动 */
const lastPick = ref({ ...empty })
const pick = computed(() => state.pick || lastPick.value)

const cats = computed(() => CATS[pick.value.type] || [])

/** 账户列表实时跟账户表走：删掉账户，这里就少一行 */
const listItems = computed(() => {
  if (pick.value.source === 'account') {
    const rows = (state.accounts || []).map((a) => ({ label: a.name, icon: a.icon, kind: 'account', value: a.name }))
    rows.push({ label: '不关联已有账户', icon: '', value: '' })
    return rows
  }
  return pick.value.items
})
const canBack = computed(() => pick.value.mode === 'cat' && pick.value.level === 'l2')
const isMulti = computed(() => !!pick.value.multi)
const selected = computed(() => pick.value.selected || [])
const showSave = computed(() => isMulti.value && !!pick.value.dirty)
function isChecked(it) {
  if (isMulti.value) {
    if (!it.value) return !selected.value.length
    return selected.value.includes(it.value)
  }
  return it.value === pick.value.current
}

const subs = computed(() => {
  const c = cats.value.find((x) => x.key === pick.value.catKey)
  return c ? c.subs : []
})

// 打开时锁滚动
watch(
  () => state.pick,
  (v) => {
    if (v) lastPick.value = v
    document.body.classList.toggle('bdp-open', !!v || !!state.detail)
  }
)

function enterCat(c) {
  /* 只要一级（比如设分类预算），点完直接回 */
  if (pick.value.l1Only) {
    if (pick.value.onDone) pick.value.onDone({ cat: c })
    close()
    return
  }
  pick.value.catKey = c.key
  pick.value.subKey = null
  pick.value.level = 'l2'
  pick.value.title = c.name
}

function back() {
  pick.value.level = 'l1'
  pick.value.title = '选择分类'
}

function chooseSub(s) {
  pick.value.subKey = s.key
  const c = cats.value.find((x) => x.key === pick.value.catKey)
  if (pick.value.onDone) pick.value.onDone({ cat: c, sub: s })
  close()
}

function chooseItem(it) {
  if (isMulti.value) {
    if (!it.value) {
      pick.value.selected = []
    } else {
      const cur = [...selected.value]
      const i = cur.indexOf(it.value)
      if (i >= 0) cur.splice(i, 1)
      else cur.push(it.value)
      pick.value.selected = cur
    }
    const a = joinTags(pick.value.selected)
    const b = joinTags(pick.value.initial)
    pick.value.dirty = a !== b
    return
  }
  pick.value.current = it.value
  if (pick.value.onDone) pick.value.onDone(it.value)
  close()
}

function confirm() {
  const p = pick.value
  if (p.multi && p.dirty && p.onDone) p.onDone(joinTags(p.selected))
  closePick()
}

function dismiss() {
  closePick()
}

function close() {
  closePick()
}
</script>
