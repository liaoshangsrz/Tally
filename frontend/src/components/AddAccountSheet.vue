<template>
  <div class="es-layer acct-es" :class="{ on: open }">
    <div class="es-mask" @click="back" @wheel.prevent @touchmove.prevent></div>
    <div class="es-sheet acct-es-sheet">
      <div class="es-head">
        <b class="es-title">{{ editing ? '编辑账户' : '添加账户' }}</b>
        <button class="es-x" title="关闭" @click="back">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18" /></svg>
        </button>
      </div>
      <div class="aa-body">
      <!-- 第一步：选个账户类型 -->
      <template v-if="!picked">
        <div v-for="g in GROUPS" :key="g.key" class="aa-grp">
          <div class="aa-gt">
            <b>{{ g.title }}</b>
          </div>
          <div class="aa-grid">
            <button v-for="it in g.items" :key="g.key + it.icon" class="aa-item" @click="choose(g, it)">
              <span class="aa-cir"><AcIcon :icon="it.icon" :size="46" /></span>
              <span class="aa-t">{{ it.label }}</span>
            </button>
          </div>
        </div>
      </template>

      <!-- 第二步：名字 + 余额 -->
      <template v-else>
        <div class="aa-head">
          <span class="aa-cir big">
            <AcIcon :icon="form.icon" :size="46" />
            <i class="as-badge" v-if="form.cardType">{{ form.cardType }}</i>
          </span>
          <span class="aa-kind">{{ kindText }}</span>
        </div>

        <div class="aa-form">
          <label class="aa-f">
            <span>账户名称</span>
            <input ref="nameEl" v-model="form.name" class="aa-in" maxlength="14" :placeholder="picked.label" />
          </label>

          <label class="aa-f">
            <span>{{ form.liability === 1 ? '当前欠款' : '当前余额' }}</span>
            <input v-model="form.balance" class="aa-in num" type="number" inputmode="decimal" placeholder="0.00" />
          </label>
        </div>

        <div class="aa-acts">
          <button class="aa-save" :disabled="busy" @click="save">{{ busy ? '保存中…' : '保存' }}</button>
          <button v-if="editing" class="aa-del" @click="del">删除账户</button>
          <button v-else class="aa-del" @click="picked = null">换一个类型</button>
        </div>
      </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import AcIcon from './AcIcon.vue'
import api from '../api'
import { state, loadAccounts, toast, openPage } from '../store/ledger'

/* 就按原型这五组摆 */
const GROUPS = [
  {
    key: 'fund',
    title: '资金账户（资产）',
    items: [
      { icon: 'savings', label: '储蓄卡', cardType: '储蓄卡' },
      { icon: 'wechat', label: '微信', cardType: '' },
      { icon: 'alipay', label: '支付宝', cardType: '' },
      { icon: 'cash', label: '现金', cardType: '现金' },
      { icon: 'custom', label: '自定义', cardType: '' }
    ]
  },
  {
    key: 'credit',
    title: '信用账户（负债）',
    items: [
      { icon: 'creditcard', label: '信用卡', cardType: '信用卡' },
      { icon: 'huabei', label: '花呗', cardType: '' },
      { icon: 'jd', label: '京东白条', cardType: '' },
      { icon: 'jiebei', label: '借呗', cardType: '' },
      { icon: 'custom', label: '自定义', cardType: '' }
    ]
  },
  {
    key: 'prepaid',
    title: '充值账户（资产）',
    items: [
      { icon: 'bus', label: '公交卡', cardType: '公交卡' },
      { icon: 'meal', label: '饭卡', cardType: '饭卡' },
      { icon: 'custom', label: '自定义', cardType: '' }
    ]
  },
  {
    key: 'invest',
    title: '理财账户（资产）',
    items: [
      { icon: 'stock', label: '股票', cardType: '' },
      { icon: 'fund', label: '基金', cardType: '' },
      { icon: 'yuebao', label: '余额宝', cardType: '' },
      { icon: 'lingqian', label: '零钱通', cardType: '' },
      { icon: 'deposit', label: '定期存款', cardType: '' },
      { icon: 'custom', label: '自定义', cardType: '' }
    ]
  }
]

const editing = computed(() => !!(state.acctEdit && state.acctEdit.id))
const picked = ref(state.acctEdit ? { label: state.acctEdit.name } : null)
const busy = ref(false)
const nameEl = ref(null)

const form = reactive({
  id: null,
  name: '',
  icon: 'savings',
  category: 'fund',
  cardType: '',
  liability: 0,
  starred: 0,
  balance: '',
  delta: 0
})

const open = computed(() => !!state.acctAddOpen || state.page === 'addacct')

watch(
  open,
  (v) => {
    if (!v) return
    busy.value = false
    const a = state.acctEdit
    if (a && a.id) {
      picked.value = { label: a.name }
      /* 输入框显示「当前余额」（含流水），提交时再倒推开户余额，两页数字才对得上 */
      const open = Number(a.openBalance || 0)
      const cur = a.balance == null ? open : Number(a.balance)
      Object.assign(form, {
        id: a.id,
        name: a.name,
        icon: a.icon || 'savings',
        category: a.category || 'fund',
        cardType: a.cardType || '',
        liability: a.liability === 1 ? 1 : 0,
        starred: a.starred === 1 ? 1 : 0,
        balance: cur.toFixed(2),
        delta: Math.round((cur - open) * 100) / 100
      })
    } else {
      picked.value = null
      Object.assign(form, { id: null, name: '', icon: 'savings', category: 'fund', cardType: '', liability: 0, starred: 0, balance: '', delta: 0 })
    }
  },
  { immediate: true }
)

const kindText = computed(() => {
  const g = GROUPS.find((x) => x.key === form.category)
  return g ? g.title.replace(/（.*?）/, '') : '资金账户'
})

function choose(g, it) {
  picked.value = it
  form.icon = it.icon
  form.category = g.key
  form.cardType = it.cardType || ''
  form.liability = g.key === 'credit' ? 1 : 0
  form.name = it.label === '自定义' ? '' : it.label
  nextTick(() => nameEl.value?.focus())
}

function typeOf(icon, category) {
  if (icon === 'wechat') return 'wechat'
  if (icon === 'alipay') return 'alipay'
  if (icon === 'cash') return 'cash'
  if (['savings', 'icbc', 'ccb', 'abc', 'boc', 'cmb', 'psbc', 'creditcard'].includes(icon)) return 'bank'
  return category === 'fund' ? 'other' : 'other'
}

async function save() {
  const name = (form.name || '').trim()
  if (!name) return toast('账户名不能为空')
  busy.value = true
  const body = {
    name,
    type: typeOf(form.icon, form.category),
    category: form.category,
    icon: form.icon,
    cardType: form.cardType || null,
    liability: form.liability,
    starred: form.starred,
    openBalance: Math.round((Number(form.balance || 0) - (form.delta || 0)) * 100) / 100
  }
  try {
    if (form.id) await api.updateAccount(form.id, body)
    else await api.createAccount(body)
    await loadAccounts()
    const sid = form.id
    const deep = state.page === 'addacct'
    state.acctEdit = null
    toast('已保存')
    /* 弹层直接收回，底下仍是资产页或账户详情；深链进入时保持原来的退页逻辑 */
    if (deep) openPage(sid ? 'acct' : 'asset')
    else state.acctAddOpen = false
  } catch (e) {
    toast(e.message || '保存失败')
  } finally {
    busy.value = false
  }
}

async function del() {
  if (!form.id) return
  try {
    await api.removeAccount(form.id)
    await loadAccounts()
    const deep = state.page === 'addacct'
    state.acctEdit = null
    state.acctId = null
    state.acctAddOpen = false
    toast('账户已删除')
    if (deep) openPage('asset')
  } catch (e) {
    toast(e.message || '删除失败')
  }
}

function back() {
  if (picked.value && !editing.value) {
    picked.value = null
    return
  }
  const sid = form.id
  const deep = state.page === 'addacct'
  state.acctEdit = null
  state.acctAddOpen = false
  if (deep) openPage(sid ? 'acct' : 'asset')
}
</script>


