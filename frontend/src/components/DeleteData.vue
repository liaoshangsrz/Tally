<template>
  <div class="mp" v-show="state.page === 'deldata'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>删除数据</h2>
    </div>

    <div class="mp-body">
      <div class="st-group">
        <button class="mg-row st-nav st-danger" @click="ask('bills')">
          <span class="mg-main">
            <b class="mg-n">删除所有历史账单</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>

        <button class="mg-row st-nav st-danger" @click="ask('all')">
          <span class="mg-main">
            <b class="mg-n">删除所有配置</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M9 6l6 6-6 6" />
            </svg>
          </b>
        </button>
      </div>

      <p class="dd-foot">删掉就找不回来了，账号本身不受影响。</p>
    </div>

    <div v-if="which" class="ac-mask" @click.self="which = ''">
      <div class="ac-dialog">
        <b>{{ which === 'bills' ? '删除所有历史账单？' : '删除所有配置？' }}</b>
        <p v-if="which === 'bills'">所有账本里的每一笔记录都会被清空，账本、分类和账户保留。</p>
        <p v-else>账本、分类、标签、账户、攒钱计划、定时记账和设置全部清空，随后回到新用户引导。</p>
        <div class="ac-acts">
          <button class="ac-btn" @click="which = ''">取消</button>
          <button class="ac-btn danger" :disabled="busy" @click="run">
            {{ busy ? '删除中…' : '确认删除' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { state, closePage, toast, loadLedgers, load } from '../store/ledger'
import api from '../api'
import { fetchMe } from '../store/auth'

const which = ref('')
const busy = ref(false)

function ask(k) {
  which.value = k
}

async function run() {
  if (busy.value) return
  busy.value = true
  try {
    if (which.value === 'bills') {
      /* 账本还在，只是记录清空：把列表重新拉一遍，首页自然变空 */
      await api.clearBills()
      await load(state.year, state.month)
      toast('历史账单已清空')
    } else {
      /* 配置全清之后 onboarded 会回到 0，Root 会自己切到引导页 */
      await api.resetData()
      await fetchMe()
      await loadLedgers()
      await load(state.year, state.month)
      toast('配置已重置')
    }
    which.value = ''
    closePage()
  } catch (e) {
    toast(e.message || '删除失败')
  } finally {
    busy.value = false
  }
}

function close() {
  closePage()
}
</script>

<style>
.dd-foot{margin-top:22px;font-size:12px;color:var(--muted);line-height:1.7;padding:0 4px;}
</style>