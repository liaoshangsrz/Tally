<template>
  <div v-if="!auth.ready" class="boot">
    <img src="/favicon.svg" alt="" />
  </div>
  <NotFound v-else-if="routeState.notFound" />
  <PublicDoc v-else-if="routeState.legal" />
  <LoginView v-else-if="!auth.user" />
  <!-- 刚开的号还没有账本名和预算，先走一遍引导再进站 -->
  <Onboarding v-else-if="!auth.user.onboarded" />
  <App v-else :key="auth.user.id" />
</template>

<script setup>
import { onMounted } from 'vue'
import App from './App.vue'
import LoginView from './components/LoginView.vue'
import Onboarding from './components/Onboarding.vue'
import NotFound from './components/NotFound.vue'
import PublicDoc from './components/PublicDoc.vue'
import { auth, fetchMe, watchUnauthorized } from './store/auth'
import { routeState, syncPublicRoute } from './router'

/* 令牌过期时拦截器会广播事件，这里把界面退回登录页 */
watchUnauthorized()
onMounted(() => {
  syncPublicRoute()
  fetchMe()
})
</script>

<style>
.boot {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--fill);
}

.boot img {
  width: 64px;
  height: 64px;
  border-radius: 18px;
  animation: bootPulse 1.4s ease-in-out infinite;
}

@keyframes bootPulse {
  0%,
  100% {
    opacity: 0.5;
    transform: scale(0.96);
  }
  50% {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
