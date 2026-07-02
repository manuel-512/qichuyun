<template>
   <div class="profile-page">
      <section class="profile-hero">
         <div class="hero-copy">
            <span class="eyebrow">个人中心</span>
            <h1>{{ displayName }}</h1>
            <p>统一管理账号资料、安全验证与微信绑定。</p>
         </div>
         <div class="hero-stats" aria-label="账号状态">
            <div class="stat-item">
               <span>绑定手机</span>
               <strong>{{ maskPhone(state.user.phonenumber) || '未设置' }}</strong>
            </div>
            <div class="stat-item">
               <span>账号角色</span>
               <strong>{{ state.roleGroup || '-' }}</strong>
            </div>
         </div>
      </section>

      <section class="profile-layout">
         <aside class="identity-panel">
            <div class="avatar-wrap">
               <userAvatar />
            </div>
            <div class="identity-main">
               <h2>{{ displayName }}</h2>
               <p>{{ state.user.userName || '-' }}</p>
            </div>

            <div class="quick-tags">
               <span>{{ state.user.dept?.deptName || '未分配部门' }}</span>
               <span>{{ state.postGroup || '未设置岗位' }}</span>
            </div>

            <dl class="profile-meta">
               <div v-for="item in metaItems" :key="item.label" class="meta-row">
                  <dt>
                     <svg-icon :icon-class="item.icon" />
                     {{ item.label }}
                  </dt>
                  <dd>{{ item.value || '-' }}</dd>
               </div>
            </dl>
         </aside>

         <main class="content-panel">
            <div class="content-header">
               <div>
                  <span class="eyebrow">Account</span>
                  <h2>{{ currentTabTitle }}</h2>
               </div>
               <el-tag v-if="selectedTab === 'userinfo'" effect="plain" type="success">手机号变更需短信验证</el-tag>
            </div>

            <el-tabs v-model="selectedTab" class="profile-tabs">
               <el-tab-pane label="基本资料" name="userinfo">
                  <userInfo :user="state.user" @refresh="getUser" />
               </el-tab-pane>
               <el-tab-pane label="修改密码" name="resetPwd">
                  <resetPwd />
               </el-tab-pane>
               <el-tab-pane label="微信绑定" name="wechatBind">
                  <wechatBind />
               </el-tab-pane>
            </el-tabs>
         </main>
      </section>
   </div>
</template>

<script setup name="Profile">
import userAvatar from "./userAvatar"
import userInfo from "./userInfo"
import resetPwd from "./resetPwd"
import wechatBind from "./wechatBind"
import { getUserProfile } from "@/api/system/user"

const route = useRoute()
const selectedTab = ref("userinfo")
const state = reactive({
  user: {},
  roleGroup: {},
  postGroup: {}
})

const displayName = computed(() => state.user.realName || state.user.nickName || state.user.userName || '个人资料')

const currentTabTitle = computed(() => {
  const titleMap = {
    userinfo: '基本资料',
    resetPwd: '账号密码',
    wechatBind: '微信绑定'
  }
  return titleMap[selectedTab.value] || '基本资料'
})

const metaItems = computed(() => [
  { icon: 'phone', label: '手机号码', value: maskPhone(state.user.phonenumber) },
  { icon: 'email', label: '用户邮箱', value: state.user.email },
  { icon: 'peoples', label: '所属角色', value: state.roleGroup },
  { icon: 'date', label: '创建日期', value: state.user.createTime }
])

function maskPhone(phone) {
  if (!phone) return ''
  return String(phone).replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2')
}

function getUser() {
  getUserProfile().then(response => {
    state.user = response.data
    state.roleGroup = response.roleGroup
    state.postGroup = response.postGroup
  })
}

onMounted(() => {
  const activeTab = route.params && route.params.activeTab
  if (activeTab) {
    selectedTab.value = activeTab
  }
  getUser()
})
</script>

<style lang="scss" scoped>
.profile-page {
  min-height: calc(100vh - 84px);
  padding: 24px;
  color: var(--text-primary, #3F3551);
}

.profile-hero {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 20px;
  padding: 26px 28px;
  border: 1px solid var(--card-border, rgba(139, 92, 246, 0.12));
  border-radius: 24px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(255, 255, 255, 0.72)),
    linear-gradient(135deg, rgba(139, 92, 246, 0.12), rgba(16, 185, 129, 0.08));
  box-shadow: var(--card-shadow, 0 2px 8px rgba(139, 92, 246, 0.08));
}

.hero-copy {
  min-width: 0;

  h1 {
    margin: 8px 0 8px;
    font-size: 28px;
    line-height: 1.25;
    font-weight: 800;
    color: var(--text-primary, #3F3551);
  }

  p {
    margin: 0;
    color: var(--text-secondary, #6B5B7F);
  }
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  font-weight: 800;
  color: var(--brand-primary, #8B5CF6);
  text-transform: uppercase;
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(120px, 1fr));
  gap: 12px;
  min-width: 330px;
}

.stat-item {
  padding: 16px;
  border: 1px solid rgba(139, 92, 246, 0.12);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.74);

  span {
    display: block;
    margin-bottom: 8px;
    color: var(--text-secondary, #6B5B7F);
    font-size: 13px;
  }

  strong {
    display: block;
    color: var(--text-primary, #3F3551);
    font-size: 16px;
    overflow-wrap: anywhere;
  }
}

.profile-layout {
  display: grid;
  grid-template-columns: minmax(280px, 360px) minmax(0, 1fr);
  gap: 24px;
  margin-top: 24px;
}

.identity-panel,
.content-panel {
  border: 1px solid var(--card-border, rgba(139, 92, 246, 0.12));
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: var(--card-shadow, 0 2px 8px rgba(139, 92, 246, 0.08));
}

.identity-panel {
  padding: 28px;
  align-self: start;
}

.avatar-wrap {
  display: flex;
  justify-content: center;
}

.identity-main {
  margin-top: 18px;
  text-align: center;

  h2 {
    margin: 0 0 6px;
    font-size: 22px;
    color: var(--text-primary, #3F3551);
  }

  p {
    margin: 0;
    color: var(--text-secondary, #6B5B7F);
  }
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin: 18px 0 22px;

  span {
    max-width: 100%;
    padding: 6px 10px;
    border-radius: 999px;
    background: var(--brand-primary-lighter, #F3E8FF);
    color: var(--brand-primary, #8B5CF6);
    font-size: 12px;
    font-weight: 700;
    overflow-wrap: anywhere;
  }
}

.profile-meta {
  margin: 0;
}

.meta-row {
  display: grid;
  gap: 8px;
  padding: 14px 0;
  border-top: 1px solid rgba(139, 92, 246, 0.1);

  dt {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--text-secondary, #6B5B7F);
    font-size: 13px;
  }

  dd {
    margin: 0;
    color: var(--text-primary, #3F3551);
    font-weight: 700;
    overflow-wrap: anywhere;
  }
}

.content-panel {
  min-width: 0;
  padding: 0 28px 28px;
}

.content-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 26px 0 18px;
  border-bottom: 1px solid rgba(139, 92, 246, 0.1);

  h2 {
    margin: 6px 0 0;
    font-size: 22px;
    color: var(--text-primary, #3F3551);
  }
}

.profile-tabs {
  margin-top: 18px;

  :deep(.el-tabs__nav-wrap::after) {
    height: 1px;
    background: rgba(139, 92, 246, 0.14);
  }

  :deep(.el-tabs__item) {
    height: 44px;
    font-weight: 700;
    color: var(--text-secondary, #6B5B7F);
  }

  :deep(.el-tabs__item.is-active) {
    color: var(--brand-primary, #8B5CF6);
  }

  :deep(.el-tabs__active-bar) {
    height: 3px;
    border-radius: 99px;
    background: var(--brand-primary, #8B5CF6);
  }
}

@media (max-width: 1100px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .profile-page {
    padding: 14px;
  }

  .profile-hero {
    flex-direction: column;
    padding: 20px;
    border-radius: 20px;
  }

  .hero-stats {
    grid-template-columns: 1fr;
    min-width: 0;
  }

  .identity-panel,
  .content-panel {
    border-radius: 20px;
  }

  .content-panel {
    padding: 0 18px 22px;
  }

  .content-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
