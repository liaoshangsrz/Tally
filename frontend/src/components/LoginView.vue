<template>
  <div class="auth-page">
    <div class="landing">
      <header class="land-head">
        <div class="land-brand">
          <img class="auth-logo" src="/logo-badge.png" alt="Tally" />
          <span>Tally</span>
        </div>
        <a class="land-login-link" :href="LOGIN_URL">登录</a>
      </header>

      <section class="land-hero">
        <p class="land-kicker">个人记账工具</p>
        <h1>记账、预算、统计，<br />都在这里</h1>
        <p class="land-desc">
          支持多账本、分类、标签、资产账户、攒钱计划、定时记账和 CSV 导出。
        </p>
        <div class="land-cta">
          <a class="auth-submit" :href="LOGIN_URL">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15 3h4a2 2 0 012 2v14a2 2 0 01-2 2h-4M10 17l5-5-5-5M15 12H3" />
            </svg>
            使用 bambird 账号登录
          </a>
          <button class="auth-demo" :disabled="busy" @click="onDemo">
            <span v-if="busy" class="demo-spin" aria-hidden="true"></span>
            {{ busy ? '正在准备演示账号…' : '先逛逛，体验演示' }}
          </button>
        </div>
        <p v-if="error" class="auth-error">{{ error }}</p>
        <p class="demo-note">
          演示账号是独立临时账号，数据与真实账号隔离，<strong>满 24 小时后由系统自动清理</strong>；演示账号不开启 AI 功能。
        </p>
      </section>

      <section class="land-features" aria-label="产品特性">
        <div class="land-feat">
          <i class="fi fi-1">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M4 20h16M6 16l4-5 3 3 5-7" /><circle cx="6" cy="16" r="1.4" /><circle cx="10" cy="11" r="1.4" /><circle cx="13" cy="14" r="1.4" /><circle cx="18" cy="7" r="1.4" />
            </svg>
          </i>
          <b>记一笔</b>
          <span>支持分类选择、一句话记账</span>
        </div>
        <div class="land-feat">
          <i class="fi fi-2">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" /><path d="M12 7.4V12l3.4 2" />
            </svg>
          </i>
          <b>月预算与今日可用</b>
          <span>按剩余预算和剩余天数计算</span>
        </div>
        <div class="land-feat">
          <i class="fi fi-3">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <path d="M5 19V9M12 19V5M19 19v-7" />
            </svg>
          </i>
          <b>统计与标签</b>
          <span>分类、标签、月度趋势</span>
        </div>
        <div class="land-feat">
          <i class="fi fi-4">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <rect x="3.4" y="5.2" width="17.2" height="13.6" rx="3" /><path d="M3.4 10h17.2M7 14.6h4" />
            </svg>
          </i>
          <b>多账本与资产</b>
          <span>支持多账本、账户资产、攒钱计划、定时记账</span>
        </div>
      </section>

      <section class="land-account">
        <div class="land-account-head">
          <span class="la-badge">账号说明</span>
          <h2>bambird 账号与 Tally 的关系</h2>
        </div>
        <p>
          Tally 与 <a href="https://bambird.top/" target="_blank" rel="noopener">BamBird 博客</a>共用同一个 bambird 账号。登录由 bambird.top 统一完成，Tally 仅获取用户名、昵称与注册时间用于账号展示，不读取密码，也不读取你在博客里的任何内容。首次登录会自动创建对应的 Tally 账号。
        </p>
        <div class="land-account-actions">
          <a class="auth-ghost" :href="SIGNUP_URL">注册 bambird 账号</a>
          <span>已有账号？<a :href="LOGIN_URL">直接登录</a></span>
        </div>
      </section>

      <footer class="land-foot">
        <span>© 2026 Tally · bambird.top</span>
        <div class="land-links">
          <a href="/legal/terms">用户协议</a>
          <a href="/legal/privacy">隐私政策</a>
          <a href="https://bambird.top/" target="_blank" rel="noopener">BamBird 博客</a>
        </div>
      </footer>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { auth, enterDemo } from '../store/auth'
import { applyDocumentTitle } from '../router'

const error = computed(() => auth.error)
const busy = ref(false)

/* 直接进博客登录，登录完成后由 bambird.top 自动授权并带回 Tally，不再多一层中间页 */
const LOGIN_URL = 'https://bambird.top/login?method=local&from=tally'
const SIGNUP_URL = 'https://bambird.top/signup?from=tally'

onMounted(() => {
  applyDocumentTitle('Tally · 记账与预算')
})

async function onDemo() {
  if (busy.value) return
  auth.error = ''
  busy.value = true
  try {
    await enterDemo()
  } catch (e) {
    auth.error = e.message || '进不去演示，稍后再试'
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  min-height: 100dvh;
  background: var(--bg);
  padding: 0 0 32px;
  box-sizing: border-box;
  color: var(--ink);
}
.landing {
  width: 100%;
  max-width: 860px;
  margin: 0 auto;
  padding: 0 22px;
  box-sizing: border-box;
}
.land-head {
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.land-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.land-brand .auth-logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}
.land-login-link {
  font-size: 14px;
  font-weight: 600;
  color: var(--blue);
  text-decoration: none;
  padding: 8px 16px;
  border-radius: 999px;
  background: var(--soft-blue, rgba(59, 110, 245, 0.08));
}
.land-hero {
  padding: 34px 0 30px;
  text-align: center;
}
.land-kicker {
  display: inline-block;
  margin: 0 0 14px;
  padding: 5px 12px;
  border-radius: 999px;
  background: var(--soft-blue, rgba(59, 110, 245, 0.08));
  color: var(--blue);
  font-size: 12px;
  font-weight: 600;
}
.land-hero h1 {
  margin: 0 0 14px;
  font-size: clamp(30px, 6vw, 44px);
  line-height: 1.22;
  font-weight: 750;
  letter-spacing: -0.035em;
  color: var(--ink);
}
.land-desc {
  max-width: 540px;
  margin: 0 auto;
  font-size: 15px;
  line-height: 1.75;
  color: var(--muted);
}
.land-cta {
  max-width: 360px;
  margin: 26px auto 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.auth-submit {
  width: 100%;
  height: 50px;
  border: 0;
  border-radius: 15px;
  background: var(--blue);
  font-family: inherit;
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  text-decoration: none;
  box-shadow: 0 8px 22px -8px rgba(59, 110, 245, 0.55);
  transition: transform 0.18s cubic-bezier(0.32, 0.72, 0, 1), opacity 0.2s ease;
  -webkit-tap-highlight-color: transparent;
}
.auth-submit svg {
  width: 18px;
  height: 18px;
}
.auth-submit:active {
  transform: scale(0.985);
}
.auth-demo {
  width: 100%;
  height: 46px;
  border: 1px solid var(--line, rgba(20, 26, 46, 0.1));
  border-radius: 15px;
  background: var(--card);
  font-family: inherit;
  font-size: 14.5px;
  font-weight: 550;
  color: var(--ink);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  -webkit-tap-highlight-color: transparent;
}
.auth-demo:disabled {
  opacity: 0.65;
  cursor: default;
}
.demo-spin {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 2px solid rgba(59, 110, 245, 0.22);
  border-top-color: var(--blue);
  animation: demoSpin 0.7s linear infinite;
}
@keyframes demoSpin {
  to {
    transform: rotate(360deg);
  }
}
.auth-error {
  margin: 12px 2px 0;
  font-size: 13px;
  line-height: 1.4;
  color: var(--red);
  text-align: center;
}
.demo-note {
  max-width: 440px;
  margin: 12px auto 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--muted);
}
.demo-note strong {
  font-weight: 600;
  color: var(--ink2, var(--ink));
}
.land-features {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin: 6px 0 24px;
}
.land-feat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 18px 16px;
  border-radius: 20px;
  background: var(--card);
  box-shadow: 0 4px 16px rgba(20, 26, 46, 0.05);
}
.land-feat b {
  font-size: 14px;
  font-weight: 650;
  color: var(--ink);
}
.land-feat span {
  font-size: 12.5px;
  line-height: 1.55;
  color: var(--muted);
}
.fi {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  margin-bottom: 4px;
}
.fi svg {
  width: 19px;
  height: 19px;
}
.fi-1 {
  background: rgba(59, 110, 245, 0.1);
  color: #3b6ef5;
}
.fi-2 {
  background: rgba(52, 179, 126, 0.12);
  color: #2a9d6c;
}
.fi-3 {
  background: rgba(240, 169, 59, 0.14);
  color: #c98518;
}
.fi-4 {
  background: rgba(123, 108, 246, 0.12);
  color: #6b5ce0;
}
.land-account {
  padding: 22px 24px;
  border-radius: 22px;
  background: var(--card);
  box-shadow: 0 4px 16px rgba(20, 26, 46, 0.05);
}
.land-account-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.la-badge {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--blue);
  background: var(--soft-blue, rgba(59, 110, 245, 0.08));
  padding: 4px 9px;
  border-radius: 999px;
}
.land-account h2 {
  margin: 0;
  font-size: 15.5px;
  font-weight: 650;
  color: var(--ink);
}
.land-account p {
  margin: 0 0 14px;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--ink2, var(--ink));
}
.land-account a {
  color: var(--blue);
  text-decoration: none;
}
.land-account-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 16px;
  font-size: 13px;
  color: var(--ink2, var(--ink));
}
.auth-ghost {
  display: inline-flex;
  align-items: center;
  height: 38px;
  padding: 0 16px;
  border-radius: 12px;
  border: 1px solid rgba(59, 110, 245, 0.28);
  font-weight: 600;
  font-size: 13.5px;
}
.land-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px solid var(--line, rgba(20, 26, 46, 0.08));
  font-size: 12px;
  color: var(--muted);
}
.land-links {
  display: flex;
  align-items: center;
  gap: 16px;
}
.land-links a {
  color: var(--muted);
  text-decoration: none;
}
@media (max-width: 720px) {
  .land-features {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 420px) {
  .landing {
    padding: 0 16px;
  }
  .land-features {
    gap: 10px;
  }
  .land-feat {
    padding: 15px 13px;
  }
  .land-account {
    padding: 18px 16px;
  }
}
</style>
