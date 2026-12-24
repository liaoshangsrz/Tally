<template>
  <div class="mp acd" v-show="state.page === 'tagd' || state.page === 'catd'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="back">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>{{ isCatGroup ? (info ? info.name : '') : (isTag ? '标签详情' : '分类详情') }}</h2>
    </div>

    <!-- 一级分类下的二级分类列表 -->
    <div v-if="isCatGroup" class="mp-body acd-body">
      <div class="mg-card ct-subs">
        <button class="mg-row tap" v-for="s in groupSubs" :key="s.key" @click="openEditSub(s)">
          <CatIcon :sub-key="s.key" :name="s.name" />
          <span class="mg-main">
            <b class="mg-n">{{ s.name }}</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
          </b>
        </button>
        <div class="mg-empty" v-if="!groupSubs.length">这个一级分类下还没有二级分类</div>
      </div>

      <button class="mg-add ct-add-sub" @click="openAddSub">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M12 6v12M6 12h12" />
        </svg>
        新建二级分类
      </button>
    </div>

    <div v-else-if="info" class="mp-body acd-body">
      <!-- 头部卡片 -->
      <section class="acd-card">
        <div class="acd-head">
          <span class="acd-ic" :class="{ 'tcd-ic': !isTag }">
            <i v-if="isTag" class="tcd-dot" :style="{ background: info.color || '#8E9AAB' }"></i>
            <CatIcon v-else :sub-key="info.subKey || ''" :name="info.name" />
          </span>
          <span class="acd-tit">
            <span class="acd-name">
              <b>{{ info.name }}</b>
            </span>
            <small>{{ subline }}</small>
          </span>

          <!-- 改名 / 删除统一收进二级页「⋯」菜单；一级分类不显示管理菜单 -->
          <div v-if="canManage" class="acd-morewrap">
            <button class="acd-more" title="更多" aria-label="管理菜单" @click.stop="moreOpen = !moreOpen">
              <svg viewBox="0 0 24 24" fill="currentColor">
                <circle cx="5.5" cy="12" r="1.7" /><circle cx="12" cy="12" r="1.7" /><circle cx="18.5" cy="12" r="1.7" />
              </svg>
            </button>
            <div v-if="moreOpen" class="acd-pop" @click.stop>
              <button @click="startRename">改名</button>
              <button class="danger" @click="askDelete">删除</button>
            </div>
          </div>
        </div>

        <div class="tcd-stats">
          <div>
            <span>支出</span>
            <b class="out">{{ '¥' + fmt(totalOut) }}</b>
          </div>
          <div>
            <span>收入</span>
            <b class="in">{{ '¥' + fmt(totalIn) }}</b>
          </div>
          <div>
            <span>笔数</span>
            <b>{{ rows.length }}</b>
          </div>
        </div>
      </section>

      <!-- 账单（只保留账单视图） -->
      <div class="acd-sec">
        <h3>{{ isTag ? '标签账单' : '分类账单' }}</h3>
      </div>

      <div class="acd-mwrap">
        <div class="acd-mrow">
          <button class="acd-mbtn" @click.stop="monthMenu = !monthMenu">
            <span>{{ selY }}年{{ selM }}月</span>
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6 9.5l6 6 6-6" />
            </svg>
          </button>
          <div class="acd-flow">
            <span>流出</span><b class="out">{{ '¥' + fmt(monthOut) }}</b>
            <span class="sep">｜</span>
            <span>流入</span><b class="in">{{ '¥' + fmt(monthIn) }}</b>
          </div>
        </div>

        <div v-if="monthMenu" class="acd-menu" @click.stop>
          <button
            v-for="m in monthOptions"
            :key="m.key"
            :class="{ on: m.y === selY && m.m === selM }"
            @click="pickMonth(m)"
          >{{ m.y }}年{{ m.m }}月</button>
        </div>
      </div>

      <div v-if="!days.length" class="acd-empty">{{ emptyText }}</div>
      <div v-for="d in days" :key="d.key" class="acd-dcard">
        <div class="acd-dh">{{ d.label }}（{{ d.wd }}）</div>
        <button v-for="b in d.list" :key="b.id" class="acd-brow" @click="openDetail(b)">
          <span class="acd-bic">
            <CatIcon :sub-key="b.subKey || b.catKey || ''" :name="b.subName || b.catName || ''" />
          </span>
          <span class="acd-bmain">
            <span class="acd-b1">
              <b>{{ rowTitle(b) }}</b>
              <em :class="{ in: b.amount > 0 }">{{ money(b.amount) }}</em>
            </span>
            <span class="acd-b2">{{ rowSub(b) }}</span>
            <span class="acd-chip" v-if="chipText(b)">{{ chipText(b) }}</span>
          </span>
        </button>
      </div>
    </div>

    <!-- 右上角菜单遮罩 -->
    <div v-if="moreOpen" class="acd-mask" @click="moreOpen = false"></div>

    <!-- 改名弹层：移动端底部、桌面端 468 居中（复用账户详情的 .acd-tr） -->
    <div v-if="renameOpen" class="acd-trmask" @click.self="renameOpen = false">
      <div class="acd-tr tcd-dlg">
        <h4>{{ isTag ? '修改标签' : '修改分类名称' }}</h4>
        <input ref="nameEl" v-model="renameName" class="mg-in tcd-name-in" maxlength="8" :placeholder="isTag ? '标签名，最多 6 个字' : '分类名，最多 8 个字'" @keydown.enter="doRename" />
        <template v-if="isTag">
          <span class="acd-tr-lab">颜色</span>
          <div class="mg-colors tcd-colors">
            <i v-for="c in TAG_COLORS" :key="c" :style="{ background: c }" :class="{ on: renameColor === c }" @click="renameColor = c"></i>
          </div>
        </template>
        <div class="tcd-dlg-acts">
          <button class="tcd-btn" @click="renameOpen = false">取消</button>
          <button class="tcd-btn primary" :disabled="busy" @click="doRename">{{ busy ? '保存中…' : '保存' }}</button>
        </div>
      </div>
    </div>

    <!-- 二级分类新建/修改弹层 -->
    <div v-if="subEditOpen" class="acd-trmask" @click.self="closeSubEdit">
      <div class="acd-tr tcd-dlg">
        <h4>{{ subEditMode === 'add' ? '新建二级分类' : '修改二级分类' }}</h4>
        <div v-if="subEditMode === 'edit'" class="ct-edit-head">
          <CatIcon :sub-key="subEditKey" :name="subEditName" />
          <span>{{ subEditOrig }}</span>
        </div>
        <input ref="subNameEl" v-model="subEditName" class="mg-in tcd-name-in" maxlength="8" placeholder="二级分类名，最多 8 个字" @keydown.enter="saveSubEdit" />
        <template v-if="confirmDelSub">
          <p class="acd-tr-from">需先删除该分类下的全部账单</p>
          <div class="tcd-dlg-acts">
            <button class="tcd-btn" @click="confirmDelSub = false">取消</button>
            <button class="tcd-btn danger" :disabled="busy" @click="doDeleteSub">{{ busy ? '删除中…' : '删除' }}</button>
          </div>
        </template>
        <template v-else>
          <div class="tcd-dlg-acts">
            <button class="tcd-btn" @click="closeSubEdit">取消</button>
            <button class="tcd-btn primary" :disabled="busy" @click="saveSubEdit">{{ busy ? '保存中…' : (subEditMode === 'add' ? '创建' : '保存') }}</button>
          </div>
          <button v-if="subEditMode === 'edit'" class="ct-del-link" @click="confirmDelSub = true">删除这个分类</button>
        </template>
      </div>
    </div>

    <!-- 删除确认 -->
    <div v-if="delOpen" class="acd-trmask" @click.self="delOpen = false">
      <div class="acd-tr tcd-dlg">
        <h4>确定删除「{{ info ? info.name : '' }}」？</h4>
        <p class="acd-tr-from">{{ isTag ? '删除后，所有账单上的这个标签会被移除' : '需先删除该分类下的全部账单' }}</p>
        <div class="tcd-dlg-acts">
          <button class="tcd-btn" @click="delOpen = false">取消</button>
          <button class="tcd-btn danger" :disabled="busy" @click="doDelete">{{ busy ? '删除中…' : '删除' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import CatIcon from './CatIcon.vue'
import api from '../api'
import { state, loadTags, loadCats, closePage, openDetail, toast } from '../store/ledger'
import { fmt, money, pad2, todayStr, weekdayOf } from '../utils/format'
import { TAG_COLORS } from '../utils/tagColors'
import { hasTag, renameTag, tagLabel } from '../utils/tags'

const isTag = computed(() => state.page === 'tagd')
const rows = ref([])
const selY = ref(state.year)
const selM = ref(state.month)
const monthMenu = ref(false)
const moreOpen = ref(false)
const renameOpen = ref(false)
const delOpen = ref(false)
const renameName = ref('')
const renameColor = ref(TAG_COLORS[0])
const nameEl = ref(null)
const busy = ref(false)
const subEditOpen = ref(false)
const subEditMode = ref('edit')
const subEditKey = ref('')
const subEditOrig = ref('')
const subEditName = ref('')
const confirmDelSub = ref(false)
const subNameEl = ref(null)

const info = computed(() => {
  if (isTag.value) {
    if (!state.tagName) return null
    const t = state.tags.find((x) => x.name === state.tagName)
    return { name: state.tagName, color: t ? t.color : '', tagId: t ? t.id : null }
  }
  const d = state.catDetail
  if (!d) return null
  return {
    name: d.subName || d.catName,
    catName: d.catName,
    subKey: d.subKey || '',
    catKey: d.catKey,
    kind: d.kind || 'pay'
  }
})

const isCatGroup = computed(() => !isTag.value && !!(state.catDetail && !state.catDetail.subKey))

const groupSubs = computed(() => {
  const d = state.catDetail
  if (!d) return []
  const tree = (d.kind === 'inc' ? state.cats.inc : state.cats.pay) || []
  const g = tree.find((x) => x.key === d.catKey)
  return g ? g.subs || [] : []
})

/* 只有标签和二级分类支持在详情页改名/删除 */
const canManage = computed(() => isTag.value || !!(info.value && info.value.subKey))

const subline = computed(() => {
  if (!info.value) return ''
  if (isTag.value) return '标签'
  return info.value.subKey ? `${info.value.catName} · 二级分类` : '一级分类'
})

const emptyText = computed(() => (isTag.value ? '这个月没有这一标签的记录' : '这个月没有这一分类的记录'))

const totalOut = computed(() =>
  Math.round(rows.value.filter((b) => b.amount < 0).reduce((s, b) => s + Number(b.amount), 0) * -100) / 100
)
const totalIn = computed(() =>
  Math.round(rows.value.filter((b) => b.amount > 0).reduce((s, b) => s + Number(b.amount), 0) * 100) / 100
)

const months = computed(() => {
  const set = new Set()
  rows.value.forEach((b) => set.add(String(b.billDate || '').slice(0, 7)))
  set.add(`${state.year}-${pad2(state.month)}`)
  return [...set].filter(Boolean).sort((a, b) => (a < b ? 1 : -1))
})

const monthOptions = computed(() =>
  months.value.map((k) => ({ key: k, y: Number(k.slice(0, 4)), m: Number(k.slice(5, 7)) }))
)

const monthRows = computed(() => {
  const pre = `${selY.value}-${pad2(selM.value)}`
  return rows.value.filter((b) => String(b.billDate || '').startsWith(pre))
})

const monthOut = computed(() =>
  Math.round(monthRows.value.filter((b) => b.amount < 0).reduce((s, b) => s + Number(b.amount), 0) * -100) / 100
)
const monthIn = computed(() =>
  Math.round(monthRows.value.filter((b) => b.amount > 0).reduce((s, b) => s + Number(b.amount), 0) * 100) / 100
)

const days = computed(() => {
  const map = new Map()
  monthRows.value.forEach((b) => {
    const k = b.billDate
    if (!map.has(k)) map.set(k, [])
    map.get(k).push(b)
  })
  return [...map.entries()]
    .sort((a, b) => (a[0] < b[0] ? 1 : -1))
    .map(([k, list]) => ({
      key: k,
      label: `${Number(k.slice(5, 7))}月${Number(k.slice(8, 10))}日`,
      wd: weekdayOf(k),
      list: list.sort((x, y) => String(y.billTime || '').localeCompare(String(x.billTime || '')))
    }))
})

function rowTitle(b) {
  return b.subName || b.catName || '未分类'
}

function rowSub(b) {
  return `${b.billTime || '--:--'} ｜ ${b.note || b.catName || ''}`
}

function chipText(b) {
  if (isTag.value) return [b.account, b.catName].filter(Boolean).join(' · ')
  return [tagLabel(b.tag), b.account].filter(Boolean).join(' · ')
}

async function reload() {
  const res = await api.range('2019-01-01', todayStr())
  const list = res || []
  if (isTag.value) {
    rows.value = list.filter((b) => hasTag(b.tag, state.tagName))
    return
  }
  const d = state.catDetail
  if (!d) {
    rows.value = []
    return
  }
  rows.value = d.subKey
    ? list.filter((b) => (b.subKey || b.catKey) === d.subKey)
    : list.filter((b) => b.catKey === d.catKey)
}

watch(
  () => state.page,
  async (p) => {
    if (p !== 'tagd' && p !== 'catd') return
    monthMenu.value = false
    moreOpen.value = false
    renameOpen.value = false
    delOpen.value = false
    closeSubEdit()
    if (!info.value) {
      closePage()
      return
    }
    if (isCatGroup.value) {
      if (!state.cats.pay.length && !state.cats.inc.length) {
        try {
          await loadCats()
        } catch (e) {}
      }
      return
    }
    if (isTag.value && !state.tags.length) {
      try {
        await loadTags()
      } catch (e) {}
    }
    selY.value = state.year
    selM.value = state.month
    try {
      await reload()
      if (!monthRows.value.length && rows.value.length && months.value.length) {
        const first = months.value[0].split('-')
        selY.value = Number(first[0])
        selM.value = Number(first[1])
      }
    } catch (e) {
      rows.value = []
    }
  }
)

function pickMonth(m) {
  selY.value = m.y
  selM.value = m.m
  monthMenu.value = false
}

function startRename() {
  moreOpen.value = false
  renameName.value = info.value ? info.value.name : ''
  if (isTag.value) renameColor.value = info.value.color || TAG_COLORS[0]
  renameOpen.value = true
  nextTick(() => nameEl.value?.focus())
}

function askDelete() {
  moreOpen.value = false
  delOpen.value = true
}

async function doRename() {
  const name = renameName.value.trim()
  if (!name) return toast('名字不能为空')
  if (busy.value) return
  busy.value = true
  try {
    if (isTag.value) {
      const t = state.tags.find((x) => x.name === state.tagName)
      if (!t) return
      const old = state.tagName
      await api.updateTag(t.id, { name, color: renameColor.value })
      await loadTags()
      state.tagName = name
      if (state.catDetail) state.catDetail = { ...state.catDetail }
      rows.value = rows.value.map((b) => (hasTag(b.tag, old) ? { ...b, tag: renameTag(b.tag, old, name) } : b))
      toast('已保存')
    } else {
      const d = state.catDetail
      if (!d || !d.subKey) return
      await api.renameCat(d.subKey, name)
      await loadCats()
      state.catDetail = { ...d, subName: name }
      rows.value = rows.value.map((b) => (b.subKey === d.subKey ? { ...b, subName: name } : b))
      toast('已改名，历史账单一起更新')
    }
    renameOpen.value = false
  } catch (e) {
    toast(e.message || '改名失败')
  } finally {
    busy.value = false
  }
}

async function doDelete() {
  if (busy.value) return
  busy.value = true
  try {
    if (isTag.value) {
      const t = state.tags.find((x) => x.name === state.tagName)
      if (!t) return
      await api.removeTag(t.id)
      await loadTags()
    } else {
      const d = state.catDetail
      await api.removeCat(d.subKey)
      await loadCats()
    }
    delOpen.value = false
    toast('已删除')
    closePage()
  } catch (e) {
    toast(e.message || '删除失败')
  } finally {
    busy.value = false
  }
}

function openEditSub(s) {
  subEditMode.value = 'edit'
  subEditKey.value = s.key
  subEditOrig.value = s.name
  subEditName.value = s.name
  confirmDelSub.value = false
  subEditOpen.value = true
  nextTick(() => subNameEl.value?.focus())
}

function openAddSub() {
  subEditMode.value = 'add'
  subEditKey.value = ''
  subEditOrig.value = ''
  subEditName.value = ''
  confirmDelSub.value = false
  subEditOpen.value = true
  nextTick(() => subNameEl.value?.focus())
}

function closeSubEdit() {
  subEditOpen.value = false
  confirmDelSub.value = false
  subEditName.value = ''
  subEditKey.value = ''
  subEditOrig.value = ''
}

async function saveSubEdit() {
  if (busy.value) return
  const name = subEditName.value.trim()
  if (!name) return toast('先给分类起个名字')
  const d = state.catDetail
  if (!d) return
  if (subEditMode.value === 'edit') {
    if (name === subEditOrig.value) {
      closeSubEdit()
      return
    }
    busy.value = true
    try {
      await api.renameCat(subEditKey.value, name)
      await loadCats()
      toast('已保存')
      closeSubEdit()
    } catch (e) {
      toast(e.message || '保存失败')
    } finally {
      busy.value = false
    }
    return
  }
  busy.value = true
  try {
    await api.addCat({ catKey: d.catKey, catName: d.catName, subName: name, kind: d.kind || 'pay' })
    await loadCats()
    toast(`已新建「${name}」`)
    closeSubEdit()
  } catch (e) {
    toast(e.message || '新建失败')
  } finally {
    busy.value = false
  }
}

async function doDeleteSub() {
  if (busy.value || !subEditKey.value) return
  busy.value = true
  try {
    await api.removeCat(subEditKey.value)
    await loadCats()
    toast('已删除')
    closeSubEdit()
  } catch (e) {
    toast(e.message || '删除失败')
  } finally {
    busy.value = false
  }
}

function back() {
  closePage()
}
</script>

<style>
/* 「⋯」菜单锚定在按钮右下方，不再飘到屏幕最右 */
.acd-morewrap{position:relative;flex:0 0 34px;}
.acd-morewrap .acd-pop{right:0;top:calc(100% + 6px);}
.tcd-dlg .tcd-name-in{width:100%;margin-top:16px;box-sizing:border-box;text-align:center;}
.tcd-colors{margin-top:10px;}
.tcd-dlg-acts{display:flex;gap:10px;margin-top:18px;}
.tcd-btn{flex:1;height:48px;border-radius:14px;background:var(--fill);font-family:inherit;font-size:15.5px;font-weight:600;color:var(--ink);}
.tcd-btn.primary{background:var(--blue);color:#fff;}
.tcd-btn.danger{background:rgba(255,69,58,.13);color:#E8564C;}
.tcd-btn:disabled{opacity:.6;}
</style>
