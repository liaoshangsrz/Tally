<template>
  <!-- 助手页就是 AI 记账：同一份 state.aiMsgs、同一套卡片，只是把面板摊平成整页 -->
  <section class="tabpage active" id="page-chat">
    <AiSheet mode="page" />
  </section>
</template>

<script setup>
import AiSheet from './AiSheet.vue'
</script>

<style>
/* 助手页占满顶栏到视口底部，头卡和功能入口固定在上方，中间对话区自己滚 */
.shell.chat-on {
  padding-bottom: 0;
}
#page-chat {
  height: calc(100dvh - var(--top-h) - env(safe-area-inset-top, 0px));
  min-height: 420px;
  margin-bottom: 0;
  padding-bottom: 0;
}
@media (min-width: 620px) {
  #page-chat {
    height: calc(100dvh - var(--top-h) - var(--page-top));
  }
}
#page-chat .cpanel.page {
  position: static;
  inset: auto;
  z-index: auto;
  display: flex;
  height: 100%;
  min-height: 0;
}
#page-chat .cpanel-sheet.ai-page {
  position: relative;
  left: auto;
  bottom: auto;
  transform: none;
  width: 100%;
  height: 100%;
  max-height: none;
  overflow: hidden;
  padding: 0 0 calc(58px + env(safe-area-inset-bottom, 0px) + 12px + 50px + 8px);
  border-radius: 0;
  background: transparent;
  box-shadow: none;
  animation: none;
}

/* 顶部蓝紫渐变头卡 */
.pg-top {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 2px;
}
.pg-hero {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 96px;
  padding: 18px 20px;
  border-radius: 26px;
  overflow: hidden;
  background: linear-gradient(135deg, #2f5be0 0%, #4c6ef5 48%, #7b6cf6 100%);
  color: #fff;
  box-shadow: 0 14px 34px rgba(63, 84, 214, 0.24), 0 2px 6px rgba(12, 16, 28, 0.06);
}
.pg-hero::after {
  content: '';
  position: absolute;
  right: -34px;
  top: -46px;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  pointer-events: none;
}
.pg-hero::before {
  content: '';
  position: absolute;
  right: 56px;
  bottom: -58px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}
.pg-hero-t {
  position: relative;
  z-index: 1;
  flex: 1;
  min-width: 0;
}
.pg-hero-t h3 {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.2;
}
.pg-hero-t p {
  margin-top: 6px;
  font-size: 12.5px;
  line-height: 1.5;
  color: rgba(255, 255, 255, 0.84);
}
.pg-hero-ic {
  position: relative;
  z-index: 1;
  flex: 0 0 auto;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.2);
}
.pg-hero-ic img {
  width: 32px;
  height: 32px;
  object-fit: contain;
}

/* 三个功能入口卡 */
.pg-feats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}
.pg-feat {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 3px;
  min-width: 0;
  padding: 13px 11px 12px;
  border-radius: 20px;
  background: var(--card);
  text-align: left;
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 20px rgba(172, 148, 106, 0.07);
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}
.pg-feat:active {
  transform: scale(0.97);
}
.pg-feat-ic {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--fill);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 4px;
}
.pg-feat-ic img {
  width: 26px;
  height: 26px;
  object-fit: contain;
}
.pg-feat b {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: -0.01em;
}
.pg-feat small {
  width: 100%;
  font-size: 10.5px;
  line-height: 1.35;
  color: var(--g1);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 对话区：有消息时从功能卡下面开始滚 */
#page-chat .ai-page .cp-thread {
  flex: 1 1 auto;
  min-height: 0;
  max-height: none;
  margin: 12px 0 0;
  padding: 2px 2px 6px 0;
  overflow-y: auto;
  overscroll-behavior: contain;
}
#page-chat .ai-page .cp-msgs {
  margin-top: 0;
  padding-bottom: 0;
  gap: 12px;
}
#page-chat .ai-page .cp-by {
  right: 18px;
  bottom: calc(58px + env(safe-area-inset-bottom, 0px) + 12px + 50px + 18px);
  margin: 0;
}

/* 空状态 + 两列示例胶囊 */
#page-chat .pg-empty-wrap {
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 18px;
  padding: 8px 0 6px;
  overflow-y: auto;
}
.pg-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  text-align: center;
}
.pg-empty-ic {
  width: 76px;
  height: 76px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--soft-blue), var(--soft-violet));
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 26px rgba(91, 105, 232, 0.16);
}
.pg-empty-ic img {
  width: 42px;
  height: 42px;
  object-fit: contain;
}
.pg-empty b {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--ink2);
}
.pg-hints {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.pg-hint {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
  height: 46px;
  padding: 0 13px;
  border-radius: 999px;
  background: var(--card);
  text-align: left;
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 6px 16px rgba(172, 148, 106, 0.07);
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}
.pg-hint:active {
  transform: scale(0.97);
}
.pg-hi {
  flex: 0 0 auto;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--fill);
  display: flex;
  align-items: center;
  justify-content: center;
}
.pg-hi img {
  width: 17px;
  height: 17px;
  object-fit: contain;
}
.pg-hint em {
  flex: 1;
  min-width: 0;
  font-style: normal;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 对话气泡：用户蓝底白字靠右，AI 文字白卡靠左 */
#page-chat .cp-msg.me .cp-bub {
  background: linear-gradient(135deg, var(--blue-deep), #5b7cff);
  color: #fff;
  border-radius: 18px 18px 6px 18px;
  box-shadow: 0 6px 18px rgba(47, 91, 224, 0.24);
}
#page-chat .cp-msg.ai .cp-ans {
  width: 100%;
}
#page-chat .cp-msg.ai .cp-ans .cp-p {
  font-size: 14.5px;
  line-height: 1.65;
  color: var(--ink);
}
#page-chat .cp-msg.ai .cp-ans .cp-p + .cp-p {
  margin-top: 6px;
}
#page-chat .cp-msg.ai .cp-ans .cp-meta {
  margin-bottom: 6px;
}
#page-chat .ac {
  box-shadow: 0 1px 2px rgba(16, 20, 32, 0.04), 0 8px 20px rgba(172, 148, 106, 0.08);
}

/* 输入框：和首页记账框统一的悬浮胶囊 */
#page-chat .ai-page .cp-input {
  position: fixed;
  left: 50%;
  bottom: calc(58px + env(safe-area-inset-bottom, 0px) + 12px);
  transform: translateX(-50%);
  width: calc(100% - 32px);
  max-width: 468px;
  z-index: 45;
  height: 50px;
  margin: 0;
  padding: 6px 6px 6px 12px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.65);
  -webkit-backdrop-filter: blur(18px) saturate(150%);
  backdrop-filter: blur(18px) saturate(150%);
  box-shadow: 0 10px 30px rgba(12, 16, 28, 0.13), 0 2px 6px rgba(12, 16, 28, 0.05);
}
#page-chat .ai-page .cp-input input {
  font-size: 14.5px;
}
#page-chat .ai-page .cp-send {
  width: 36px;
  height: 36px;
  background: #cfdcff;
}
#page-chat .ai-page .cp-send.on {
  background: var(--blue);
  box-shadow: 0 5px 14px rgba(47, 91, 224, 0.28);
}
@media (min-width: 620px) {
  #page-chat .cpanel-sheet.ai-page {
    padding-bottom: calc(var(--page-edge) + 62px + 12px + 50px + 8px);
  }
  #page-chat .ai-page .cp-input {
    bottom: calc(var(--page-edge) + 62px + 12px);
  }
  #page-chat .ai-page .cp-by {
    right: calc(var(--page-edge) + 12px);
    bottom: calc(var(--page-edge) + 62px + 12px + 50px + 18px);
  }
}
html.kb-up #page-chat .ai-page .cp-input {
  bottom: calc(var(--kb, 0px) + 12px);
}
:root[data-theme="dark"] #page-chat .ai-page .cp-input {
  background: rgba(28, 28, 30, 0.82);
  border-color: rgba(255, 255, 255, 0.08);
}
:root[data-theme="dark"] .pg-feat,
:root[data-theme="dark"] .pg-hint,
:root[data-theme="dark"] #page-chat .ac {
  box-shadow: inset 0 0 0 0.5px var(--hi), 0 8px 20px rgba(0, 0, 0, 0.42);
}
</style>
