<template>
  <div class="nb" :class="{ on: state.newBook }">
    <div class="nb-scrim" @click="close"></div>

    <div class="nb-panel">
      <div class="nb-head">
        <b>新建账本</b>
        <button class="nb-x" title="关闭" @click="close">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round">
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
      </div>

      <div class="nb-body">
        <!-- 图标：两行，横向滚动 -->
        <div class="nb-icons">
          <div v-for="(row, ri) in iconRows" :key="ri" class="nb-irow">
            <button
              v-for="ic in row"
              :key="ic.key"
              class="nb-ic"
              :class="{ on: icon === ic.key }"
              @click="pickIcon(ic, $event)"
            >
              <span class="c"><BookIcon :name="ic.key" :size="40" :alt="ic.name" /></span>
              <em>{{ ic.name }}</em>
            </button>
          </div>
        </div>

        <!-- 名字 + 月预算 -->
        <div class="nb-card">
          <label class="nb-row">
            <span class="nb-lb">名称</span>
            <input
              v-model="name"
              class="nb-name"
              maxlength="12"
              placeholder="给账本起个名字"
              @keydown.enter="submit"
            />
          </label>
          <i class="nb-hr"></i>
          <label class="nb-row money">
            <span class="nb-yen">¥</span>
            <input
              v-model.number="budget"
              class="nb-money"
              type="number"
              inputmode="decimal"
              min="0"
              placeholder="0.00"
            />
            <small>每月预算</small>
          </label>
        </div>

        <!-- 分类预算 -->
        <div class="nb-sect">
          <div class="nb-sect-top">
            <span class="nb-tt">分类预算</span>
            <span class="nb-sum" :class="{ over: sumCat > Number(budget || 0) }">
              合计 ¥{{ fmt(sumCat) }}
            </span>
            <button class="nb-add" @click="adding = !adding">{{ adding ? '收起' : '+ 添加' }}</button>
          </div>

          <div v-if="adding" class="nb-pick">
            <button v-for="g in pickable" :key="g.key" class="nb-pickone" @click="addCat(g)">
              <span class="c"><img :src="`/icons/lv1_${g.key}.webp`" :alt="g.name" /></span>
              <em>{{ g.name }}</em>
            </button>
          </div>

          <div v-if="rows.length" class="nb-rows">
            <div v-for="r in rows" :key="r.catKey" class="nb-crow">
              <span class="ic"><img :src="`/icons/lv1_${r.catKey}.webp`" :alt="r.catName" /></span>
              <b>{{ r.catName }}</b>
              <span class="amt">
                <i>¥</i>
                <input
                  v-model.number="r.amount"
                  type="number"
                  inputmode="decimal"
                  min="0"
                  placeholder="0"
                />
              </span>
              <button class="rm" title="移除" @click="removeCat(r.catKey)">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
                  <path d="M6 6l12 12M18 6L6 18" />
                </svg>
              </button>
            </div>
          </div>

          <button v-else-if="!adding" class="nb-empty" @click="adding = true">+ 添加分类预算</button>
        </div>
      </div>

      <div class="nb-foot">
        <button class="nb-next" :disabled="!canSubmit || saving" @click="submit">
          {{ saving ? '创建中…' : '创建账本' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import api from '../api'
import BookIcon from './BookIcon.vue'
import { fmt } from '../utils/format'
import { BOOK_ICONS } from '../utils/bookIcons'
import { state, createLedger, loadCats, closeNewBook, toast, switchLedger } from '../store/ledger'

const icon = ref('bk_main')
const name = ref('')
const budget = ref(3000)
const rows = ref([])
const adding = ref(false)
const saving = ref(false)
const tree = reactive({ pay: [] })

const payCats = computed(() => tree.pay || [])

/** 两行横滑：上行 10 个常用用途，下行 10 个场景用途，一起横向移动 */
const iconRows = computed(() => [BOOK_ICONS.slice(0, 10), BOOK_ICONS.slice(10)])

const pickable = computed(() => payCats.value.filter((g) => !rows.value.some((r) => r.catKey === g.key)))
const sumCat = computed(() => rows.value.reduce((s, r) => s + (Number(r.amount) || 0), 0))

watch(
  () => state.newBook,
  async (v) => {
    if (!v) return
    icon.value = 'bk_main'
    name.value = '总账本'
    budget.value = 3000
    rows.value = []
    adding.value = false
    saving.value = false
    await loadTree()
  }
)

/** 分类清单取全量，不受当前账本已绑分类影响 */
async function loadTree() {
  try {
    const data = await api.categories(0)
    tree.pay = data.pay || []
  } catch (e) {
    tree.pay = []
  }
}

function pickIcon(ic, ev) {
  icon.value = ic.key
  const auto = ['总账本', ''].includes(name.value) || /账本$/.test(name.value)
  if (auto) name.value = ic.key === 'bk_main' ? '总账本' : `${ic.name}账本`
  nextTick(() => {
    const el = ev?.currentTarget
    const box = el?.closest('.nb-icons')
    if (!el || !box) return
    const left = el.getBoundingClientRect().left - box.getBoundingClientRect().left + box.scrollLeft
    box.scrollLeft = left - box.clientWidth / 2 + el.clientWidth / 2
  })
}

async function addCat(g) {
  if (rows.value.some((r) => r.catKey === g.key)) return
  rows.value.push({ catKey: g.key, catName: g.name, amount: '' })
  if (!pickable.value.length) adding.value = false
  await nextTick()
  const list = document.querySelectorAll('.nb-crow .amt input')
  list[list.length - 1]?.focus()
}

function removeCat(key) {
  rows.value = rows.value.filter((r) => r.catKey !== key)
}

const canSubmit = computed(() => name.value.trim().length > 0 && Number(budget.value) > 0)

async function submit() {
  if (!canSubmit.value || saving.value) return
  saving.value = true
  try {
    const one = await createLedger({
      name: name.value.trim(),
      icon: icon.value,
      budget: Number(budget.value),
      catBudgets: rows.value
        .filter((r) => Number(r.amount) > 0)
        .map((r) => ({ catKey: r.catKey, amount: Number(r.amount) }))
    })
    closeNewBook()
    /* 新建完直接切过去，建了不切还得自己去下拉里找一遍 */
    await switchLedger(one.id)
    toast(`「${one.name}」已创建`)
    loadCats()
  } catch (e) {
    toast(e.message || '创建失败')
  } finally {
    saving.value = false
  }
}

function close() {
  closeNewBook()
}
</script>

<style>
.nb {
  position: fixed;
  inset: 0;
  z-index: 140;
  pointer-events: none;
}
.nb.on {
  pointer-events: auto;
}
.nb-scrim {
  position: absolute;
  inset: 0;
  background: rgba(16, 20, 32, 0.26);
  backdrop-filter: blur(3px);
  -webkit-backdrop-filter: blur(3px);
  opacity: 0;
  transition: opacity 0.24s;
}
.nb.on .nb-scrim {
  opacity: 1;
}

.nb-panel {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  background: var(--card);
  border-radius: 26px 26px 0 0;
  box-shadow: 0 -12px 40px rgba(16, 20, 32, 0.18);
  transform: translateY(101%);
  transition: transform 0.3s cubic-bezier(0.22, 0.61, 0.36, 1);
}
.nb.on .nb-panel {
  transform: none;
}

@media (min-width: 760px) {
  .nb-panel {
    left: 50%;
    right: auto;
    bottom: auto;
    top: 50%;
    width: 468px;
    max-height: min(760px, 86vh);
    border-radius: 26px;
    transform: translate(-50%, -46%) scale(0.98);
    opacity: 0;
    transition: transform 0.26s cubic-bezier(0.22, 0.61, 0.36, 1), opacity 0.2s;
  }
  .nb.on .nb-panel {
    transform: translate(-50%, -50%) scale(1);
    opacity: 1;
  }
}

.nb-head {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 18px 4px 20px;
}
.nb-head b {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.01em;
}
.nb-x {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: var(--fill);
  color: var(--g1);
  display: flex;
  align-items: center;
  justify-content: center;
}
.nb-x svg {
  width: 15px;
  height: 15px;
}

.nb-body {
  flex: 1;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 8px 0 6px;
}
.nb-body::-webkit-scrollbar {
  display: none;
}

/* 图标：两行，横向滚动 */
.nb-icons {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px 2px;
  padding: 8px 16px 10px;
}
.nb-irow {
  display: contents;
}
.nb-ic {
  width: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 0;
}
.nb-ic .c {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  background: var(--fill);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.16s, box-shadow 0.16s;
}
.nb-ic em {
  font-size: 11.5px;
  line-height: 18px;
  font-style: normal;
  color: var(--g1);
  white-space: nowrap;
}
.nb-ic.on .c {
  background: var(--card);
  box-shadow: inset 0 0 0 1.7px var(--blue), 0 5px 14px rgba(59, 110, 245, 0.16);
}
.nb-ic.on em {
  color: var(--blue);
  font-weight: 700;
}

/* 字段卡 */
.nb-card {
  margin: 2px 16px 14px;
  padding: 2px 16px;
  border-radius: 20px;
  background: var(--fill);
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 22px rgba(172, 148, 106, 0.06);
}
.nb-row {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 56px;
}
.nb-row.money {
  height: 72px;
}
.nb-lb {
  flex: 0 0 auto;
  font-size: 13px;
  color: var(--g1);
}
.nb-name {
  flex: 1;
  min-width: 0;
  background: transparent;
  border: 0;
  outline: none;
  font-size: 16.5px;
  font-weight: 600;
  color: var(--ink);
}
.nb-name::placeholder {
  color: #b6bcc8;
  font-weight: 400;
}
.nb-hr {
  display: block;
  height: 1px;
  background: var(--fill);
}
.nb-yen {
  font-size: 20px;
  font-weight: 600;
  color: #9aa3b2;
}
.nb-money {
  flex: 1;
  min-width: 0;
  background: transparent;
  border: 0;
  outline: none;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}
.nb-money::-webkit-outer-spin-button,
.nb-money::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}
.nb-money::placeholder {
  color: #c8cdd7;
}
.nb-row small {
  flex: 0 0 auto;
  font-size: 11.5px;
  color: var(--g1);
}

/* 分类预算 */
.nb-sect {
  padding: 0 16px 4px;
}
.nb-sect-top {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 2px 4px;
}
.nb-tt {
  flex: 0 0 auto;
  font-size: 13px;
  font-weight: 600;
  color: var(--g1);
}
.nb-sum {
  flex: 1;
  text-align: right;
  font-size: 12px;
  color: var(--g1);
  font-variant-numeric: tabular-nums;
}
.nb-sum.over {
  color: var(--red);
  font-weight: 600;
}
.nb-add {
  flex: 0 0 auto;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--blue);
  padding: 2px 0 2px 4px;
}

.nb-pick {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px 2px;
  padding: 8px 0 10px;
  border-radius: 16px;
  background: var(--fill);
  margin-bottom: 6px;
}
@media (min-width: 760px) {
  .nb-pick {
    grid-template-columns: repeat(6, 1fr);
  }
}
.nb-pickone {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 2px 0;
}
.nb-pickone .c {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  background: var(--card);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: inset 0 0 0 1px var(--soft-blue);
}
.nb-pickone .c img {
  width: 40px;
  height: 40px;
  object-fit: contain;
}
.nb-pickone em {
  font-size: 11.5px;
  line-height: 18px;
  font-style: normal;
  color: var(--g1);
}

.nb-rows {
  display: flex;
  flex-direction: column;
}
.nb-crow {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
}
.nb-crow .ic {
  flex: 0 0 34px;
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: var(--fill);
  display: flex;
  align-items: center;
  justify-content: center;
}
.nb-crow .ic img {
  width: 24px;
  height: 24px;
  object-fit: contain;
}
.nb-crow b {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
}
.nb-crow .amt {
  display: flex;
  align-items: center;
  gap: 1px;
}
.nb-crow .amt i {
  font-style: normal;
  font-size: 12px;
  color: #b3b9c6;
}
.nb-crow .amt input {
  width: 74px;
  height: 32px;
  padding: 0 8px;
  border-radius: 10px;
  background: var(--fill);
  text-align: right;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
  font-variant-numeric: tabular-nums;
}
.nb-crow .amt input::placeholder {
  color: #c3c9d6;
  font-weight: 500;
}
.nb-crow .amt input::-webkit-outer-spin-button,
.nb-crow .amt input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}
.nb-crow .rm {
  flex: 0 0 auto;
  width: 22px;
  height: 22px;
  color: #c8cedb;
  display: flex;
  align-items: center;
  justify-content: center;
}
.nb-crow .rm svg {
  width: 11px;
  height: 11px;
}

.nb-empty {
  width: 100%;
  height: 44px;
  border-radius: 14px;
  border: 1.4px dashed var(--soft-blue);
  font-size: 12.5px;
  font-weight: 600;
  color: #a6aebe;
  margin: 2px 0 4px;
}

.nb-foot {
  flex: 0 0 auto;
  padding: 8px 16px calc(14px + env(safe-area-inset-bottom, 0px));
  border-top: 1px solid var(--soft-blue);
}
.nb-next {
  width: 100%;
  height: 50px;
  border-radius: 15px;
  background: var(--blue);
  color: #fff;
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: 0.01em;
  box-shadow: 0 8px 20px rgba(59, 110, 245, 0.26);
  transition: opacity 0.16s, background 0.16s;
}
.nb-next:disabled {
  background: var(--blue-soft);
  color: #a9b1c0;
  box-shadow: none;
}
</style>
