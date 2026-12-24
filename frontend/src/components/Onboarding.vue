<template>
  <div class="ob">
    <div class="ob-wrap">
      <div class="ob-brand">
        <img class="mark" src="/logo-badge.png" alt="Tally" />
        <span class="word">Tally</span>
      </div>

      <transition name="obsw" mode="out-in">
        <section v-if="step === 1" key="book" class="ob-step">
          <h1>给账本起个名字</h1>

          <input
            v-model="bookName"
            class="ob-name"
            maxlength="20"
            placeholder="我的账本"
            autocomplete="off"
          />

          <div class="ob-icons">
            <button
              v-for="i in BOOK_ICONS"
              :key="i.key"
              class="ob-icon"
              :class="{ on: bookIcon === i.key }"
              @click="bookIcon = i.key"
            >
              <img :src="`/icons/books/${i.key}.webp`" alt="" />
            </button>
          </div>
        </section>

        <section v-else key="budget" class="ob-step">
          <h1>月预算</h1>

          <div class="ob-money">
            <span>¥</span>
            <input v-model="budget" inputmode="decimal" placeholder="0" autocomplete="off" />
          </div>

          <div class="ob-toggle">
            <span class="ob-toggle-main">
              <b>动态日预算</b>
              <em>{{ dyn ? '今日可用 = 剩余预算 ÷ 剩余天数' : '今日可用 = 月预算 ÷ 当月天数' }}</em>
            </span>
            <button
              class="sw"
              :class="{ on: dyn }"
              :aria-label="dyn ? '关闭动态日预算' : '开启动态日预算'"
              @click="dyn = !dyn"
            >
              <i></i>
            </button>
          </div>
        </section>
      </transition>

      <div class="ob-foot">
        <button class="ob-next" :disabled="busy || !canNext" @click="next">
          {{ step === 1 ? '下一步' : busy ? '保存中' : '开始记账' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { BOOK_ICONS } from '../utils/bookIcons'
import { onboard } from '../store/auth'

const step = ref(1)
const bookName = ref('')
const bookIcon = ref('bk_main')
const budget = ref('')
const dyn = ref(true)
const busy = ref(false)

/* 引导不给跳过：第一步账本名可留空（后端会落成「我的账本」），第二步必须填个数 */
const canNext = computed(() => {
  if (step.value === 1) return true
  const n = Number(budget.value)
  return budget.value !== '' && Number.isFinite(n) && n > 0
})

function next() {
  if (busy.value || !canNext.value) return
  if (step.value === 1) {
    step.value = 2
    return
  }
  save()
}

async function save() {
  if (busy.value) return
  busy.value = true
  try {
    await onboard(bookName.value, bookIcon.value, budget.value, dyn.value)
  } catch (e) {
    busy.value = false
  }
}
</script>

<style scoped>
.ob {
  position: fixed;
  inset: 0;
  display: flex;
  justify-content: center;
  overflow-y: auto;
  background: var(--bg);
  -webkit-font-smoothing: antialiased;
}

.ob-wrap {
  width: 100%;
  max-width: 468px;
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
  padding: 52px 26px calc(26px + env(safe-area-inset-bottom, 0px));
}

.ob-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 40px;
}

.ob-brand .mark {
  width: 34px;
  height: 34px;
  display: block;
  object-fit: contain;
  flex-shrink: 0;
}

.ob-brand .word {
  font-size: 16px;
  font-weight: 650;
  letter-spacing: -0.2px;
  color: var(--ink);
}

.ob-step {
  flex: 1;
}

h1 {
  margin: 0 0 26px;
  font-size: 25px;
  font-weight: 700;
  letter-spacing: -0.6px;
  line-height: 1.3;
  color: var(--ink);
}

.ob-name {
  width: 100%;
  height: 58px;
  padding: 0 18px;
  border: 0;
  border-radius: 18px;
  background: var(--card);
  box-shadow: 0 1px 3px rgba(12, 16, 28, 0.05);
  font-family: inherit;
  font-size: 17px;
  font-weight: 550;
  color: var(--ink);
  outline: none;
}

.ob-name::placeholder {
  color: #b3b8c6;
  font-weight: 450;
}

.ob-icons {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin-top: 18px;
}

.ob-icon {
  position: relative;
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: 1.5px solid transparent;
  border-radius: 17px;
  background: var(--card);
  box-shadow: 0 1px 3px rgba(12, 16, 28, 0.05);
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
  transition: border-color 0.18s ease, transform 0.18s cubic-bezier(0.32, 0.72, 0, 1);
}

.ob-icon img {
  width: 58%;
  height: 58%;
  object-fit: contain;
}

.ob-icon:active {
  transform: scale(0.94);
}

.ob-icon.on {
  border-color: var(--blue);
}

.ob-money {
  display: flex;
  align-items: baseline;
  gap: 8px;
  height: 96px;
  padding: 0 20px;
  border-radius: 22px;
  background: var(--card);
  box-shadow: 0 1px 3px rgba(12, 16, 28, 0.05);
}

.ob-money span {
  font-size: 24px;
  font-weight: 600;
  color: #8b90a0;
}

.ob-money input {
  flex: 1;
  min-width: 0;
  border: 0;
  background: transparent;
  font-family: inherit;
  font-size: 40px;
  font-weight: 700;
  letter-spacing: -1px;
  color: var(--ink);
  outline: none;
}

.ob-money input::placeholder {
  color: #d3d7e0;
}

.ob-toggle {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 12px;
  padding: 14px 16px;
  border-radius: 18px;
  background: var(--card);
  box-shadow: 0 1px 3px rgba(12, 16, 28, 0.05);
}

.ob-toggle-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.ob-toggle-main b {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  letter-spacing: -0.01em;
}

.ob-toggle-main em {
  font-style: normal;
  font-size: 12.5px;
  line-height: 1.45;
  color: var(--muted);
}

.ob-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
  padding-top: 26px;
}

.ob-next {
  min-width: 132px;
  height: 52px;
  padding: 0 26px;
  border: 0;
  border-radius: 17px;
  background: var(--blue);
  font-family: inherit;
  font-size: 16px;
  font-weight: 650;
  color: #fff;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
  transition: transform 0.18s cubic-bezier(0.32, 0.72, 0, 1), opacity 0.2s ease;
}

.ob-next:active {
  transform: scale(0.975);
}

.ob-next:disabled {
  opacity: 0.42;
  cursor: default;
}

.obsw-enter-active,
.obsw-leave-active {
  transition: opacity 0.22s ease, transform 0.24s cubic-bezier(0.32, 0.72, 0, 1);
}

.obsw-enter-from {
  opacity: 0;
  transform: translateX(14px);
}

.obsw-leave-to {
  opacity: 0;
  transform: translateX(-14px);
}

@media (min-width: 720px) {
  .ob {
    align-items: center;
    padding: 24px;
  }

  .ob-wrap {
    min-height: 0;
    padding: 44px 32px 30px;
    border-radius: 26px;
    background: var(--fill);
    box-shadow: 0 18px 50px rgba(20, 26, 46, 0.08);
  }
}
</style>