<template>
  <div class="mp" v-show="state.page === 'acctmgr'">
    <div class="mp-top">
      <button class="dtp-back" title="返回" @click="close">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
          <path d="M19 12H5M11 6l-6 6 6 6" />
        </svg>
      </button>
      <h2>账号管理</h2>
    </div>

    <div class="mp-body">
      <div class="ac-head">
        <span class="ac-ava">{{ initial }}</span>
        <div class="ac-id">
          <b>{{ user.nickname || user.username }}</b>
          <span>@{{ user.username }}</span>
        </div>
      </div>

      <div class="mg-card ac-info">
        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="8.4" r="3.6" />
              <path d="M5 19.4c.6-3.4 3.4-5.4 7-5.4s6.4 2 7 5.4" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">显示名称</b>
          </span>
          <span class="st-val">{{ user.nickname || user.username }}</span>
        </div>

        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="3.4" y="5.6" width="17.2" height="12.8" rx="3" />
              <path d="M8 10.4h3.4M8 13.8h5.6" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">用户名</b>
          </span>
          <span class="st-val">{{ user.haloUser || user.username }}</span>
        </div>

        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="3.4" y="5.6" width="17.2" height="12.8" rx="3" />
              <path d="M4.4 7.4l7.6 5.4 7.6-5.4" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">电子邮箱</b>
          </span>
          <span class="st-val">{{ user.email || '—' }}</span>
        </div>

        <div class="mg-row">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8E9AAB" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" />
              <path d="M12 7.4V12l3 1.8" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">注册时间</b>
          </span>
          <span class="st-val">{{ regTime }}</span>
        </div>
      </div>

      <div class="mg-card ac-links">
        <a class="mg-row st-nav" :href="BLOG" target="_blank" rel="noopener">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="8.4" />
              <path d="M3.8 12h16.4M12 3.6c2.2 2.3 3.4 5.3 3.4 8.4s-1.2 6.1-3.4 8.4c-2.2-2.3-3.4-5.3-3.4-8.4S9.8 5.9 12 3.6z" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">前往 BamBird 博客</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
          </b>
        </a>

        <a class="mg-row st-nav" :href="PROFILE" target="_blank" rel="noopener">
          <span class="st-ic">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#3B6EF5" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="8.4" r="3.6" />
              <path d="M5 19.4c.6-3.4 3.4-5.4 7-5.4s6.4 2 7 5.4" />
            </svg>
          </span>
          <span class="mg-main">
            <b class="mg-n">修改资料</b>
          </span>
          <b class="st-chev">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6" /></svg>
          </b>
        </a>
      </div>

      <div class="st-group ac-out">
        <button class="mg-row st-nav st-danger ac-quit" @click="askOut">
          <span class="mg-main">
            <b class="mg-n">退出登录</b>
          </span>
        </button>
      </div>
    </div>

    <!-- 退出是一次性的确认，不复用全局弹层，省得和页面栈抢层级 -->
    <div v-if="confirmOut" class="ac-mask" @click.self="confirmOut = false">
      <div class="ac-dialog">
        <b>{{ demo ? '确定退出演示账号？' : '确定退出登录？' }}</b>
        <p v-if="demo">演示账号是临时账号，退出后无法再次登录；演示数据满 24 小时后由系统自动清理。</p>
        <p v-else>退出后不会删除任何历史数据，下次登录仍然可以使用本账号</p>
        <div class="ac-acts">
          <button class="ac-btn" @click="confirmOut = false">取消</button>
          <button class="ac-btn danger" @click="doOut">退出</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { state, closePageDirect, toast } from '../store/ledger'
import { auth, logout, isDemo } from '../store/auth'

const BLOG = 'https://bambird.top/'
const PROFILE = 'https://bambird.top/uc/profile'

const user = computed(() => auth.user || {})
const confirmOut = ref(false)
const demo = computed(() => isDemo())

const initial = computed(() => (user.value.nickname || user.value.username || '?').slice(0, 1).toUpperCase())

/* 注册时间优先用博客那边的（和 bambird.top 个人资料显示的一致）；没绑博客就用本地注册时间 */
const regTime = computed(() => {
  const u = user.value
  if (u.haloRegisteredAt) return u.haloRegisteredAt
  const t = u.createdAt ? String(u.createdAt).replace('T', ' ').slice(0, 16) : ''
  return t || '—'
})

watch(
  () => state.page === 'acctmgr',
  (v) => {
    if (v) {
      confirmOut.value = false
    }
  }
)

function askOut() {
  confirmOut.value = true
}

async function doOut() {
  confirmOut.value = false
  try {
    await logout()
    closePage()
  } catch (e) {
    toast(e.message || '退出失败')
  }
}

function close() {
  closePageDirect()
}
</script>

<style>
.ac-head{display:flex;align-items:center;gap:14px;padding:2px 2px 22px;}
.ac-ava{width:58px;height:58px;border-radius:50%;flex-shrink:0;display:grid;place-items:center;
  background:linear-gradient(135deg,var(--blue-deep),var(--blue));color:#fff;font-size:23px;font-weight:600;}
.ac-id{display:flex;flex-direction:column;gap:3px;min-width:0;}
.ac-id b{font-size:18px;font-weight:600;color:var(--ink);letter-spacing:-0.01em;}
.ac-id span{font-size:12.5px;color:var(--muted);}
.ac-info .mg-main{flex:1;min-width:0;}
.ac-info .st-val{min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-variant-numeric:tabular-nums;}
.ac-links{margin-top:16px;}
.ac-out{margin-top:24px;}
/* 退出登录按 iOS 习惯居中，读起来是动作而不是一条设置项；这一行给得高一点，好按 */
.ac-quit{min-height:54px;padding-top:0;padding-bottom:0;border-radius:16px;}
.ac-quit:active{background:rgba(255,69,58,.08);}
.ac-quit .mg-main{text-align:center;}
.ac-quit .mg-n{font-size:15.5px;}
.ac-mask{position:fixed;inset:0;z-index:120;background:var(--mask);display:grid;place-items:center;padding:0 24px;
  -webkit-backdrop-filter:blur(10px);backdrop-filter:blur(10px);animation:acFade .16s ease;}
.ac-dialog{width:100%;max-width:468px;background:var(--card);border-radius:26px;padding:24px 22px 18px;
  box-shadow:0 24px 60px rgba(0,0,0,.24);animation:acPop .2s cubic-bezier(.2,.9,.3,1.2);}
.ac-dialog b{display:block;font-size:16.5px;font-weight:600;color:var(--ink);letter-spacing:-0.01em;}
.ac-dialog p{font-size:13px;color:var(--muted);line-height:1.6;margin-top:7px;text-wrap:balance;}
.ac-acts{display:flex;gap:10px;margin-top:20px;}
.ac-btn{flex:1;height:46px;border-radius:14px;background:var(--fill);color:var(--ink);font-size:14.5px;font-weight:600;transition:opacity .15s,transform .15s;}
.ac-btn:active{opacity:.7;transform:scale(.98);}
.ac-btn.danger{background:rgba(255,69,58,.12);color:#FF453A;}
@keyframes acFade{from{opacity:0}to{opacity:1}}
@keyframes acPop{from{opacity:0;transform:scale(.94)}to{opacity:1;transform:scale(1)}}
@media (max-width:619px){
  .ac-mask{place-items:end center;padding:0;}
  .ac-dialog{max-width:none;border-radius:26px 26px 0 0;padding-bottom:calc(18px + env(safe-area-inset-bottom,0px));animation:acUp .22s cubic-bezier(.2,.9,.3,1);}
}
@keyframes acUp{from{transform:translateY(100%)}to{transform:translateY(0)}}
</style>