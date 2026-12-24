<template>
  <div class="mp" v-show="state.page === 'doc'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>{{ doc.name }}</h2>
    </div>

    <div class="mp-body">
      <p class="dc-date" v-if="doc.updated">生效日期 {{ doc.updated }}</p>

      <section v-for="(b, i) in doc.blocks" :key="i" class="dc-block">
        <h3 v-if="b.h">{{ b.h }}</h3>

        <p v-for="(t, j) in (b.p || [])" :key="'p' + j" class="dc-p">{{ t }}</p>

        <ul v-if="b.ul" class="dc-ul">
          <li v-for="(t, j) in b.ul" :key="'u' + j">{{ t }}</li>
        </ul>

        <dl v-if="b.kv" class="dc-kv">
          <template v-for="(row, j) in b.kv" :key="'k' + j">
            <dt>{{ row[0] }}</dt>
            <dd>{{ row[1] }}</dd>
          </template>
        </dl>
      </section>

      <p class="dc-foot">admin@mail.bambird.top</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { state, closePage } from '../store/ledger'
import { DOCS } from '../data/docs'

/* docKey 认不出来时退到帮助页，别让整页空着 */
const doc = computed(() => DOCS[state.docKey] || DOCS.help)

function close() {
  closePage()
}
</script>

<style>
.dc-date{font-size:12px;color:var(--muted);padding:0 2px 18px;}
.dc-block{margin-bottom:24px;}
.dc-block h3{font-size:14.5px;font-weight:600;color:var(--ink);letter-spacing:-0.01em;margin-bottom:9px;}
.dc-p{font-size:13.5px;line-height:1.78;color:var(--ink2);margin-bottom:9px;}
.dc-ul{margin:0 0 10px;padding-left:2px;list-style:none;}
.dc-ul li{position:relative;font-size:13.5px;line-height:1.78;color:var(--ink2);padding-left:15px;margin-bottom:7px;}
.dc-ul li::before{content:"";position:absolute;left:2px;top:10px;width:4px;height:4px;border-radius:50%;background:var(--muted);opacity:.6;}
.dc-kv{display:grid;grid-template-columns:104px 1fr;gap:10px 14px;margin:2px 0 6px;}
.dc-kv dt{font-size:13px;font-weight:600;color:var(--ink);line-height:1.6;}
.dc-kv dd{font-size:13px;color:var(--ink2);line-height:1.72;}
.dc-foot{margin-top:30px;padding-top:18px;border-top:1px solid var(--line);
  font-size:12.5px;color:var(--muted);text-align:center;}
@media (max-width:619px){
  .dc-kv{grid-template-columns:1fr;gap:3px;}
  .dc-kv dd{margin-bottom:9px;}
}
</style>