<template>
  <div class="mp" v-show="state.page === 'about'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>关于我们</h2>
    </div>

    <div class="mp-body">
      <div class="ab-brand">
        <img class="ab-logo" src="/icon-192.png" alt="Tally" />
        <b>Tally</b>
        <span>v{{ VERSION }}</span>
      </div>
      <p class="ab-desc">Tally 是一个记账工具，支持预算、统计和 CSV 导出。版本 {{ VERSION }}</p>

      <div class="st-group">
        <button class="mg-row st-nav" @click="open('help')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" />
              <path d="M9.6 9.4a2.5 2.5 0 1 1 3.3 2.4c-.6.2-.9.8-.9 1.4v.4M12 16.8v.1" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">帮助与反馈</b>
          </span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>

        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="4.4" y="4.4" width="15.2" height="15.2" rx="3.4" />
              <path d="M8.4 9.4h7.2M8.4 12.4h7.2M8.4 15.4h4.2" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">当前版本信息</b>
          </span>
          <span class="st-val">v{{ VERSION }}</span>
        </div>
      </div>

      <div class="st-group">
        <button class="mg-row st-nav" @click="open('agree')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#B58A45" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6.4 3.8h7.2l4 4v12.4H6.4z" />
              <path d="M13.4 3.8v4.2h4.2M9 12.4h6M9 15.8h4.2" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">用户协议</b></span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>

        <button class="mg-row st-nav" @click="open('privacy')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#34B37E" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 3.6l6.6 2.4v5.6c0 4-2.7 7.1-6.6 8.8-3.9-1.7-6.6-4.8-6.6-8.8V6z" />
              <path d="M9.2 12.2l2 2 3.6-3.8" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">隐私政策</b></span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>

        <button class="mg-row st-nav" @click="open('privacyBrief')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#34B37E" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 3.6l6.6 2.4v5.6c0 4-2.7 7.1-6.6 8.8-3.9-1.7-6.6-4.8-6.6-8.8V6z" />
              <path d="M9.4 11.4h5.2M9.4 14.2h3.4" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">隐私政策（简要版）</b></span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>

        <button class="mg-row st-nav" @click="open('aiNotice')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#7B6CF6" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M13.4 9.2q1.5 3.7 5.2 5.2-3.7 1.5-5.2 5.2-1.5-3.7-5.2-5.2 3.7-1.5 5.2-5.2z" />
              <path d="M6.4 3.4q.7 1.9 2.6 2.6-1.9.7-2.6 2.6-.7-1.9-2.6-2.6 1.9-.7 2.6-2.6z" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">AI 内容标识的公告</b></span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>

        <button class="mg-row st-nav" @click="open('infoList')">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M6 4.6h12v14.8H6z" />
              <path d="M9 8.6h6M9 12h6M9 15.4h3.6" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">个人信息收集清单</b></span>
          <b class="st-chev"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg></b>
        </button>
      </div>

      <div class="st-group">
        <a class="mg-row st-nav" :href="ICP.link" target="_blank" rel="noopener">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" />
              <path d="M3.8 12h16.4M12 3.6c2.2 2.3 3.4 5.3 3.4 8.4s-1.2 6.1-3.4 8.4c-2.2-2.3-3.4-5.3-3.4-8.4S9.8 5.9 12 3.6z" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">网页备案号</b></span>
          <span class="st-val">{{ ICP.text }}</span>
        </a>

        <a class="mg-row st-nav" :href="'mailto:' + MAIL">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="3.4" y="5.6" width="17.2" height="12.8" rx="3" />
              <path d="M4.4 7.4l7.6 5.4 7.6-5.4" />
            </svg>
          </span>
          <span class="mg-main"><b class="mg-n">联系邮箱</b></span>
          <span class="st-val">{{ MAIL }}</span>
        </a>
      </div>

      <p class="ab-foot">
        {{ ICP.text }} · {{ GONGAN.text }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { state, closePage, openDoc } from '../store/ledger'

const VERSION = '1.0.0'
const MAIL = 'admin@mail.bambird.top'

/* 和博客页脚保持同一组备案信息 */
const ICP = { text: '粤ICP备2026124094号', link: 'https://beian.miit.gov.cn/' }
const GONGAN = { text: '粤公网安备44172302000153号', link: 'https://beian.mps.gov.cn/#/query/webSearch' }

function open(key) {
  openDoc(key)
}

function close() {
  closePage()
}
</script>

<style>
.ab-brand{display:flex;flex-direction:column;align-items:center;gap:8px;padding:6px 0 26px;}
.ab-logo{width:68px;height:68px;border-radius:19px;display:block;}
.ab-brand b{font-size:17px;font-weight:600;color:var(--ink);letter-spacing:-0.01em;}
.ab-desc{margin:0 0 22px;text-align:center;font-size:13px;color:var(--muted);line-height:1.7;}
.ab-brand span{font-size:12.5px;color:var(--muted);font-variant-numeric:tabular-nums;}
.st-nav[href]{text-decoration:none;}
.ab-foot{margin-top:26px;text-align:center;font-size:11.5px;color:var(--muted);line-height:1.8;padding-bottom:8px;}
</style>