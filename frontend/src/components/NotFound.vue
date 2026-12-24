<template>
  <div class="nf-page">
    <div class="nf-card">
      <img src="/logo-badge.png" alt="Tally" class="nf-logo" />
      <div class="nf-code">404</div>
      <h1>这个页面不存在</h1>
      <p>地址可能写错了，或者页面已经被移走。</p>
      <a class="nf-btn" href="/">回到 Tally 首页</a>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { applyDocumentTitle, routeState } from '../router'

onMounted(() => {
  routeState.notFound = true
  applyDocumentTitle('页面不存在 · Tally')
})
</script>

<style scoped>
.nf-page {
  min-height: 100vh;
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 24px;
  background: var(--bg);
  box-sizing: border-box;
}
.nf-card {
  width: 100%;
  max-width: 420px;
  padding: 38px 26px 32px;
  border-radius: 26px;
  background: var(--card);
  box-shadow: 0 18px 50px rgba(20, 26, 46, 0.09), 0 2px 6px rgba(20, 26, 46, 0.04);
  text-align: center;
}
.nf-logo {
  width: 56px;
  height: 56px;
  border-radius: 16px;
}
.nf-code {
  margin-top: 14px;
  font-size: 56px;
  line-height: 1;
  font-weight: 750;
  letter-spacing: -0.04em;
  color: var(--blue);
}
.nf-card h1 {
  margin: 14px 0 8px;
  font-size: 20px;
  font-weight: 650;
  color: var(--ink);
}
.nf-card p {
  margin: 0 0 24px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--muted);
}
.nf-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 46px;
  padding: 0 26px;
  border-radius: 14px;
  background: var(--blue);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  text-decoration: none;
}
</style>
