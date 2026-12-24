<template>
  <div class="pdoc-page">
    <header class="pdoc-top">
      <a class="pdoc-back" href="/">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
        返回 Tally
      </a>
      <img src="/logo-badge.png" alt="Tally" class="pdoc-logo" />
    </header>
    <main class="pdoc-main">
      <h1>{{ doc.name }}</h1>
      <p v-if="doc.updated" class="pdoc-date">生效日期 {{ doc.updated }}</p>
      <section v-for="(b, i) in doc.blocks" :key="i" class="pdoc-block">
        <h2 v-if="b.h">{{ b.h }}</h2>
        <p v-for="(t, j) in b.p || []" :key="'p' + j">{{ t }}</p>
        <ul v-if="b.ul">
          <li v-for="(t, j) in b.ul" :key="'u' + j">{{ t }}</li>
        </ul>
        <dl v-if="b.kv">
          <template v-for="(row, j) in b.kv" :key="'k' + j">
            <dt>{{ row[0] }}</dt>
            <dd>{{ row[1] }}</dd>
          </template>
        </dl>
      </section>
      <p class="pdoc-foot">如有疑问：admin@mail.bambird.top</p>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { DOCS } from '../data/docs'
import { routeState } from '../router'

const doc = computed(() => DOCS[routeState.legal] || DOCS.privacy || DOCS.agree)
</script>

<style scoped>
.pdoc-page {
  min-height: 100vh;
  background: var(--bg);
  color: var(--ink2);
  padding-bottom: 44px;
}
.pdoc-top {
  max-width: 760px;
  margin: 0 auto;
  padding: 20px 20px 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.pdoc-back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--ink);
  text-decoration: none;
  font-size: 14px;
  font-weight: 550;
}
.pdoc-back svg {
  width: 18px;
  height: 18px;
}
.pdoc-logo {
  width: 32px;
  height: 32px;
  border-radius: 9px;
}
.pdoc-main {
  max-width: 760px;
  margin: 0 auto;
  padding: 20px 22px 30px;
  background: var(--card);
  border-radius: 24px;
  margin-top: 10px;
  box-shadow: 0 8px 30px rgba(20, 26, 46, 0.06);
  box-sizing: border-box;
}
.pdoc-main h1 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
  color: var(--ink);
}
.pdoc-date {
  font-size: 12px;
  color: var(--muted);
  margin-bottom: 26px;
}
.pdoc-block {
  margin-bottom: 22px;
}
.pdoc-block h2 {
  font-size: 15px;
  font-weight: 650;
  color: var(--ink);
  margin: 0 0 8px;
}
.pdoc-block p {
  margin: 0 0 9px;
  font-size: 13.5px;
  line-height: 1.78;
}
.pdoc-block ul {
  margin: 0 0 10px;
  padding-left: 18px;
  font-size: 13.5px;
  line-height: 1.78;
}
.pdoc-block li {
  margin-bottom: 5px;
}
.pdoc-block dl {
  display: grid;
  grid-template-columns: 112px 1fr;
  gap: 8px 14px;
  margin: 0 0 8px;
  font-size: 13px;
  line-height: 1.7;
}
.pdoc-block dt {
  font-weight: 600;
  color: var(--ink);
}
.pdoc-block dd {
  margin: 0;
}
.pdoc-foot {
  margin-top: 28px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
  text-align: center;
  font-size: 12.5px;
  color: var(--muted);
}
@media (max-width: 619px) {
  .pdoc-top {
    padding: 16px 16px 4px;
  }
  .pdoc-main {
    margin: 8px 12px 0;
    padding: 18px 16px 24px;
    border-radius: 20px;
  }
  .pdoc-block dl {
    grid-template-columns: 1fr;
    gap: 2px;
  }
  .pdoc-block dd {
    margin-bottom: 8px;
  }
}
</style>
