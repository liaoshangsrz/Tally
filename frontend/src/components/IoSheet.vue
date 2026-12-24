<template>
  <div class="mp" v-show="state.page === 'io'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>导入导出</h2>
    </div>

    <div class="mp-body">
      <section class="io-sec">
        <h3 class="io-sec-h">导出账单</h3>
        <div class="io-card">
          <button type="button" class="io-date" @click="pickDate('from')">
            <span>开始日期</span>
            <b class="io-date-val">{{ from.replace(/-/g, '/') }}
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
            </b>
          </button>
          <button type="button" class="io-date" @click="pickDate('to')">
            <span>结束日期</span>
            <b class="io-date-val">{{ to.replace(/-/g, '/') }}
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
            </b>
          </button>
          <div class="io-presets">
            <button v-for="p in PRESETS" :key="p.k" :class="{ on: preset === p.k }" @click="applyPreset(p.k)">{{ p.name }}</button>
          </div>
          <div class="io-actions">
            <button class="io-btn primary" :disabled="!!exporting" @click="exportRange('csv')">{{ exporting === 'csv' ? '导出中…' : '导出 CSV' }}</button>
            <button class="io-btn" :disabled="!!exporting" @click="exportRange('json')">{{ exporting === 'json' ? '导出中…' : '导出 JSON' }}</button>
          </div>
        </div>
      </section>

      <section class="io-sec">
        <h3 class="io-sec-h">导入到「{{ currentLedgerName }}」</h3>
        <div class="io-card io-import">
          <label class="io-pick">
            <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 17V6.5M8.2 10.2 12 6.5l3.8 3.7" />
              <path d="M5 18.5h14" />
            </svg>
            <span>{{ fileName || '选择一个 .json 文件' }}</span>
            <input type="file" accept=".json,application/json" @change="pick" />
          </label>

          <template v-if="parsed">
            <div class="io-status">读到 {{ parsed.length }} 条，第一条 {{ parsed[0].billDate || '缺日期' }}</div>
            <div class="io-actions">
              <button class="io-btn primary" :disabled="busy" @click="doImport">{{ busy ? '导入中…' : '开始导入' }}</button>
              <button class="io-btn" @click="reset">清空</button>
            </div>
          </template>

          <div class="io-result" v-if="result">
            <div>成功 {{ result.ok }} 条，失败 {{ result.fail }} 条。</div>
            <div v-if="result.unmatched" class="io-warn">{{ result.unmatched }} 条的账户名在账户表里找不到，已按「不关联已有账户」存下</div>
            <div v-if="result.unmatchedLedger" class="io-warn">{{ result.unmatchedLedger }} 条的所属账本找不到，已导入当前账本</div>
            <div v-if="result.tagsCreated">已自动创建 {{ result.tagsCreated }} 个新标签</div>
            <div v-for="(e, i) in result.errors" :key="i" class="io-err">{{ e }}</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import api from '../api'
import { state, importBills, toast, closePage, currentLedgerName, openDtq } from '../store/ledger'

const from = ref('')
const to = ref('')
const preset = ref('month')
const exporting = ref('')
const fileName = ref('')
const parsed = ref(null)
const result = ref(null)
const busy = ref(false)

const PRESETS = [
  { k: 'month', name: '本月' },
  { k: 'last', name: '上月' },
  { k: 'year', name: '今年' },
  { k: 'all', name: '全部' }
]

const pad = (n) => String(n).padStart(2, '0')
const ymd = (y, m, d) => `${y}-${pad(m)}-${pad(d)}`
const monthRange = (y, m) => [ymd(y, m, 1), ymd(y, m, new Date(y, m, 0).getDate())]

function applyPreset(k) {
  preset.value = k
  const now = new Date()
  const y = now.getFullYear()
  const m = now.getMonth() + 1
  if (k === 'month') {
    ;[from.value, to.value] = monthRange(state.year, state.month)
  } else if (k === 'last') {
    const ly = m === 1 ? y - 1 : y
    const lm = m === 1 ? 12 : m - 1
    ;[from.value, to.value] = monthRange(ly, lm)
  } else if (k === 'year') {
    from.value = ymd(y, 1, 1)
    to.value = ymd(y, 12, 31)
  } else {
    from.value = '2000-01-01'
    to.value = '2099-12-31'
  }
}

watch(
  () => state.page === 'io',
  (v) => {
    if (!v) return
    reset()
    applyPreset('month')
  }
)

function pickDate(which) {
  const cur = which === 'from' ? from.value : to.value
  openDtq(cur, '00:00', ({ date }) => {
    if (which === 'from') {
      from.value = date
      if (to.value && date > to.value) to.value = date
    } else {
      to.value = date
      if (from.value && date < from.value) from.value = date
    }
    preset.value = ''
  }, { title: which === 'from' ? '开始时间' : '结束时间', dateOnly: true, allowFuture: true })
}

function download(name, text, type) {
  const blob = new Blob([text], { type })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = name
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

const csvCell = (v) => {
  const s = String(v ?? '')
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s
}

async function exportRange(kind) {
  if (exporting.value) return
  if (!from.value || !to.value) return toast('请选择开始和结束日期')
  if (from.value > to.value) return toast('开始日期不能晚于结束日期')
  exporting.value = kind
  try {
    const rows = await api.range(from.value, to.value)
    const list = rows || []
    const f = from.value
    const t = to.value
    if (kind === 'csv') {
      const head = ['日期', '时间', '收支', '一级分类', '二级分类', '备注', '金额', '账户', '标签', '计入预算']
      const lines = [head.join(',')]
      for (const b of list) {
        const amount = Number(b.amount) || 0
        lines.push([
          b.billDate || '',
          b.billTime || '',
          amount > 0 ? '收入' : '支出',
          b.catName || '',
          b.subName || '',
          b.note || '',
          Math.abs(amount),
          b.account || '',
          b.tag || '',
          b.inBudget !== 0 && b.inBudget !== false ? '是' : '否'
        ].map(csvCell).join(','))
      }
      download(`账单_${f}_${t}.csv`, '\uFEFF' + lines.join('\r\n') + '\r\n', 'text/csv;charset=utf-8')
      toast(`已导出 ${list.length} 条 CSV 账单`)
    } else {
      const out = list.map((b) => {
        const lid = b.ledgerId || state.currentLedger
        const ledger = state.ledgers.find((l) => l.id === lid)
        return {
          id: b.id,
          ledgerId: lid,
          ledgerName: ledger?.name || currentLedgerName.value,
          billDate: b.billDate,
          billTime: b.billTime,
          catKey: b.catKey,
          catName: b.catName,
          subKey: b.subKey,
          subName: b.subName,
          note: b.note,
          amount: Math.abs(Number(b.amount)),
          expense: Number(b.amount) < 0,
          account: b.account,
          tag: b.tag || '',
          inBudget: b.inBudget !== 0 && b.inBudget !== false,
          countFlow: b.countFlow !== 0 && b.countFlow !== false,
          createdAt: b.createdAt || ''
        }
      })
      download(`${currentLedgerName.value}-${f}_${t}.json`, JSON.stringify(out, null, 2), 'application/json')
      toast(`已导出 ${out.length} 条账单`)
    }
  } catch (e) {
    toast(e.message || '导出失败')
  } finally {
    exporting.value = ''
  }
}

function pick(ev) {
  const file = ev.target.files && ev.target.files[0]
  if (!file) return
  fileName.value = file.name
  result.value = null
  const reader = new FileReader()
  reader.onload = () => {
    try {
      const data = JSON.parse(String(reader.result || '[]'))
      const list = Array.isArray(data) ? data : data.bills
      if (!Array.isArray(list) || !list.length) {
        parsed.value = null
        return toast('文件里没有账单数组')
      }
      parsed.value = list
    } catch (e) {
      parsed.value = null
      toast('不是合法的 JSON 文件')
    }
  }
  reader.readAsText(file, 'utf-8')
  ev.target.value = ''
}

async function doImport() {
  if (!parsed.value || busy.value) return
  busy.value = true
  try {
    result.value = await importBills(parsed.value)
    toast(`导入完成：成功 ${result.value.ok} 条`)
  } catch (e) {
    toast(e.message || '导入失败')
  } finally {
    busy.value = false
  }
}

function reset() {
  fileName.value = ''
  parsed.value = null
  result.value = null
  busy.value = false
}

function close() {
  closePage()
}
</script>

<style scoped>
.io-sec + .io-sec{margin-top:22px;}
.io-sec-h{margin:0 2px 10px;font-size:14.5px;font-weight:700;letter-spacing:-.01em;color:var(--ink);}
.io-card{background:var(--card);border-radius:18px;box-shadow:inset 0 0 0 .5px var(--hi),0 1px 2px rgba(12,16,28,.04);overflow:hidden;}
.io-date{width:100%;display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 14px;background:none;border:0;font-family:inherit;cursor:pointer;text-align:left;}
.io-date + .io-date{border-top:1px solid var(--sep);}
.io-date > span{font-size:14.5px;font-weight:500;color:var(--ink);white-space:nowrap;}
.io-date-val{
  display:inline-flex;align-items:center;gap:4px;height:36px;padding:0 9px 0 13px;border-radius:11px;
  background:var(--fill);color:var(--ink);font-size:14px;font-weight:600;
  font-variant-numeric:tabular-nums;white-space:nowrap;
}
.io-date-val svg{width:14px;height:14px;color:var(--muted);}
.io-presets{display:flex;gap:8px;padding:2px 14px 12px;flex-wrap:wrap;}
.io-presets button{
  height:32px;padding:0 14px;border-radius:999px;background:var(--fill);
  color:var(--ink2);font-size:13px;font-weight:500;transition:background .16s,color .16s;
}
.io-presets button.on{background:var(--blue-soft);color:var(--blue-ink);font-weight:600;box-shadow:inset 0 0 0 1px rgba(76,125,255,.28);}
.io-actions{display:grid;grid-template-columns:1fr 1fr;gap:10px;padding:12px 14px 14px;border-top:1px solid var(--sep);}
.io-btn{
  height:48px;border-radius:14px;background:var(--fill);color:var(--ink);
  font-size:15px;font-weight:600;transition:opacity .16s,transform .16s;
}
.io-btn.primary{background:var(--blue);color:#fff;box-shadow:0 6px 16px rgba(47,91,224,.22);}
.io-btn:active{transform:scale(.985);}
.io-btn:disabled{opacity:.55;}
.io-import{padding:14px;}
.io-pick{
  display:flex;align-items:center;justify-content:center;gap:8px;min-height:52px;padding:0 12px;
  border:1px dashed var(--line);border-radius:14px;color:var(--blue);font-size:15px;font-weight:600;
  cursor:pointer;text-align:center;word-break:break-all;
}
.io-pick svg{flex-shrink:0;}
.io-pick input{position:absolute;inset:0;opacity:0;pointer-events:none;}
.io-status{margin:12px 2px 0;font-size:13px;color:var(--g1);line-height:1.5;}
.io-import .io-actions{margin:2px -14px 0;padding-left:14px;padding-right:14px;}
.io-result{margin-top:12px;font-size:13px;line-height:1.65;color:var(--ink2);}
.io-warn{color:#e0a33a;}
.io-err{color:#e5687a;word-break:break-word;}
</style>
