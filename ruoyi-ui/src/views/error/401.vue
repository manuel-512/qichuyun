<template>
  <div class="error-page">
    <div class="error-bg">
      <div class="bg-gradient"></div>
      <div class="bg-orb bg-orb-1"></div>
      <div class="bg-orb bg-orb-2"></div>
    </div>
    <div class="error-content">
      <div class="error-code">401</div>
      <h2 class="error-title">您没有访问权限</h2>
      <p class="error-desc">对不起，您没有访问该页面的权限。请联系管理员或返回首页。</p>
      <div class="error-actions">
        <a class="error-btn error-btn-outline" @click="back">返回上页</a>
        <router-link to="/" class="error-btn">回到首页</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
let { proxy } = getCurrentInstance()

function back() {
  if (proxy.$route.query.noGoBack) {
    proxy.$router.push({ path: "/" })
  } else {
    proxy.$router.go(-1)
  }
}
</script>

<style lang="scss" scoped>
.error-page {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  position: relative;
  overflow: hidden;
  background: #0F172A;
}

.error-bg {
  position: absolute;
  inset: 0;
  z-index: 0;

  .bg-gradient {
    position: absolute;
    inset: 0;
    background: linear-gradient(135deg, #0F172A 0%, #1E293B 50%, #0F172A 100%);
  }

  .bg-orb {
    position: absolute;
    border-radius: 50%;
    filter: blur(80px);
    opacity: 0.35;
    animation: float 20s ease-in-out infinite;
  }

  .bg-orb-1 {
    width: 400px;
    height: 400px;
    background: radial-gradient(circle, #EF4444, transparent 70%);
    top: -10%;
    left: 10%;
  }

  .bg-orb-2 {
    width: 300px;
    height: 300px;
    background: radial-gradient(circle, #2563EB, transparent 70%);
    bottom: -5%;
    right: 15%;
    animation-delay: -10s;
  }
}

@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(20px, -15px) scale(1.03); }
  66% { transform: translate(-15px, 10px) scale(0.97); }
}

.error-content {
  position: relative;
  z-index: 1;
  text-align: center;
  animation: fadeInUp 0.6s ease forwards;
}

.error-code {
  font-family: 'Poppins', sans-serif;
  font-size: 140px;
  font-weight: 800;
  line-height: 1;
  background: linear-gradient(135deg, #EF4444, #F87171, #F59E0B);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin-bottom: 16px;
}

.error-title {
  font-family: 'Poppins', 'PingFang SC', sans-serif;
  font-size: 24px;
  font-weight: 700;
  color: #fff;
  margin: 0 0 12px 0;
}

.error-desc {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.5);
  margin: 0 0 32px 0;
  max-width: 400px;
  line-height: 1.6;
}

.error-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.error-btn {
  display: inline-block;
  padding: 12px 28px;
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  color: #fff;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
  transition: all 0.25s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 20px rgba(37, 99, 235, 0.4);
  }

  &.error-btn-outline {
    background: transparent;
    border: 1px solid rgba(255, 255, 255, 0.2);
    color: rgba(255, 255, 255, 0.7);

    &:hover {
      border-color: rgba(255, 255, 255, 0.4);
      color: #fff;
      box-shadow: none;
    }
  }
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 768px) {
  .error-code { font-size: 80px; }
  .error-title { font-size: 18px; }
  .error-desc { font-size: 13px; max-width: 280px; margin-bottom: 24px; }
  .error-actions { flex-direction: column; gap: 10px; }
  .error-btn { padding: 10px 24px; font-size: 13px; }
  .error-bg .bg-orb-1 { width: 200px; height: 200px; }
  .error-bg .bg-orb-2 { width: 150px; height: 150px; }
}
</style>
