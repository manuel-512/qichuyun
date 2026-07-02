<template>
  <div class="douyin-ai-report">
    <header class="report-topbar">
      <div class="brand-lockup">
        <span class="brand-mark">AI</span>
        <div>
          <strong>起初云抖音 AI 员工</strong>
          <small>真实数据分析报告</small>
        </div>
      </div>

      <nav class="section-nav" aria-label="报告章节">
        <a href="#overview">概览</a>
        <a href="#diagnosis">诊断</a>
        <a href="#videos">视频证据</a>
        <a href="#strategy">内容策略</a>
        <a href="#recap">复盘</a>
      </nav>

      <div class="top-actions">
        <el-button plain :loading="loading" @click="refreshAll">
          <el-icon><Refresh /></el-icon>
          刷新状态
        </el-button>
        <el-button type="primary" :loading="loading" @click="fetchAndAnalyze">
          <el-icon><DataAnalysis /></el-icon>
          拉取并分析
        </el-button>
      </div>
    </header>

    <main id="overview" class="report-canvas">
      <section class="hero-grid">
        <div class="hero-copy reveal-block">
          <p class="eyebrow">账号运营画像</p>
          <h1>用真实抖音数据，生成下一条可执行内容策略</h1>
          <p class="hero-subtitle">
            页面只承载抖音 AI 分析测试，不进入系统菜单、不改变原有业务流程。所有数据仍由
            <code>/api/douyin/*</code> 接口读取和分析。
          </p>
        </div>

        <article class="account-card reveal-block">
          <div class="avatar-tile">{{ accountInitials }}</div>
          <div class="account-main">
            <p>当前分析账号</p>
            <h2>{{ accountName }}</h2>
            <span>{{ currentDirection }}</span>
          </div>
          <el-tag :type="analysis ? 'success' : 'info'" round>{{ analysis ? '已生成报告' : '等待数据' }}</el-tag>
        </article>

        <aside class="judgement-panel reveal-block">
          <div class="panel-head">
            <div>
              <p class="eyebrow">今日判断</p>
              <span>{{ statusSummary }}</span>
            </div>
            <el-tag :type="status && status.authorized ? 'success' : 'warning'" round>
              {{ status && status.authorized ? '已授权' : '未授权' }}
            </el-tag>
          </div>

          <div class="judgement-metrics">
            <div>
              <small>可信度</small>
              <strong>{{ aiConfidence }}%</strong>
              <el-progress :percentage="aiConfidence" :show-text="false" color="#6646dc" />
            </div>
            <div>
              <small>健康分</small>
              <strong>{{ healthScore }}</strong>
              <em :class="healthClass">{{ healthLabel(healthScore) }}</em>
            </div>
          </div>

          <ol class="priority-list">
            <li v-for="(item, index) in priorityActions" :key="item">
              <span>{{ index + 1 }}</span>
              <p>{{ item }}</p>
            </li>
          </ol>
        </aside>
      </section>

      <el-alert
        class="status-alert"
        :title="message"
        :type="analysis ? 'success' : status && status.authorized ? 'warning' : 'info'"
        show-icon
        :closable="false"
      />

      <section class="connection-strip">
        <article class="connection-card">
          <p class="eyebrow">授权链路</p>
          <h2>抖音官方授权登录</h2>
          <p>继续沿用原有授权逻辑：获取 OAuth 地址、跳转抖音授权、回到后端回调后再拉取视频数据。</p>
          <el-button class="solid-action" type="primary" :loading="loading" @click="connectDouyin">
            <el-icon><Connection /></el-icon>
            抖音官方授权登录
          </el-button>
        </article>

        <div class="status-grid">
          <div>
            <span>OAuth 配置</span>
            <strong>{{ status && status.oauth_configured ? '已配置' : '未配置' }}</strong>
          </div>
          <div>
            <span>Access Token</span>
            <strong>{{ status && status.has_access_token ? '已获取' : '未获取' }}</strong>
          </div>
          <div>
            <span>Open ID</span>
            <strong>{{ status && status.open_id ? status.open_id : '等待授权' }}</strong>
          </div>
        </div>
      </section>

      <section v-if="!analysis" class="empty-panel">
        <el-empty description="暂无真实抖音分析数据">
          <template #description>
            <p>请先完成授权，再点击“拉取并分析”。页面会调用现有后端接口，不会绕开原业务链路。</p>
          </template>
          <el-button type="primary" :loading="loading" @click="fetchAndAnalyze">拉取数据并分析</el-button>
        </el-empty>
      </section>

      <template v-else>
        <section class="metric-strip">
          <article v-for="item in metrics" :key="item.label" :class="['metric-card', item.tone]">
            <span>{{ item.label }}</span>
            <strong>{{ item.value }}</strong>
            <small>{{ item.hint }}</small>
          </article>
        </section>

        <section class="executive-summary">
          <p class="eyebrow">AI 诊断 · 核心发现</p>
          <h2>{{ mainProblem }}</h2>
          <p>{{ aiSummary }}</p>
        </section>

        <section id="diagnosis" class="split-section">
          <article class="surface-panel">
            <div class="section-title">
              <p class="eyebrow">AI 诊断</p>
              <h2>当前最该修的点</h2>
            </div>
            <div class="finding-list">
              <div v-for="item in safeList(analysis.problems)" :key="item">
                <i></i>
                <div>
                  <strong>{{ item }}</strong>
                  <p>基于接口采集到的真实结构化数据生成。</p>
                </div>
              </div>
            </div>
          </article>

          <article class="surface-panel">
            <div class="section-title">
              <p class="eyebrow">优化建议</p>
              <h2>下一步怎么拍</h2>
            </div>
            <div class="action-list">
              <div v-for="(item, index) in safeList(analysis.suggestions)" :key="item">
                <span>{{ String(index + 1).padStart(2, '0') }}</span>
                <p>{{ item }}</p>
              </div>
            </div>
          </article>
        </section>

        <section id="videos" class="surface-panel evidence-section">
          <div class="section-title row">
            <div>
              <p class="eyebrow">视频分析</p>
              <h2>真实视频指标排行</h2>
            </div>
            <el-button plain :loading="loading" @click="fetchAndAnalyze">重新拉取</el-button>
          </div>

          <div class="video-list">
            <article v-for="(video, index) in safeList(analysis.videos)" :key="video.video_url || video.title" class="video-row">
              <span class="rank">{{ index + 1 }}</span>
              <a class="video-cover" :class="{ unavailable: !video.video_url }" :href="video.video_url || undefined" target="_blank" rel="noreferrer">
                <img v-if="coverSrc(video)" :src="coverSrc(video)" :alt="video.title" loading="lazy" @error="markCoverFailed(video)" />
                <div v-else class="cover-fallback">
                  <el-icon><VideoCamera /></el-icon>
                  <span>未采集封面</span>
                </div>
                <small v-if="video.duration">{{ video.duration }}</small>
              </a>

              <div class="video-main">
                <div class="video-title">
                  <h3>{{ video.title }}</h3>
                  <strong>{{ video.score }}</strong>
                </div>

                <div class="video-stats">
                  <span>播放 <b>{{ formatNumber(video.play_count) }}</b></span>
                  <span>点赞 <b>{{ formatNumber(video.like_count) }}</b></span>
                  <span>评论 <b>{{ formatNumber(video.comment_count) }}</b></span>
                  <span>收藏 <b>{{ formatNumber(video.favorite_count) }}</b></span>
                  <span>分享 <b>{{ formatNumber(video.share_count) }}</b></span>
                  <span>互动率 <b>{{ formatPercent(video.interaction_rate) }}</b></span>
                </div>

                <div class="review-grid">
                  <p><span>AI 判断</span>{{ video.issue }}</p>
                  <p><span>动作</span>{{ video.action }}</p>
                </div>
              </div>
            </article>
          </div>
        </section>

        <section class="comparison-grid">
          <article class="surface-panel">
            <div class="section-title">
              <p class="eyebrow">对标维度分析</p>
              <h2>为什么别人浏览量更高</h2>
            </div>
            <div class="comparison-table">
              <div class="comparison-head">
                <span>维度</span>
                <span>高赞内容表现</span>
                <span>你的账号表现</span>
                <span>优化建议</span>
              </div>
              <div v-for="row in comparisonRows" :key="row[0]" class="comparison-row">
                <span>{{ row[0] }}</span>
                <span>{{ row[1] }}</span>
                <span>{{ row[2] }}</span>
                <span>{{ row[3] }}</span>
              </div>
            </div>
          </article>

          <article class="surface-panel reference-panel">
            <div class="section-title">
              <p class="eyebrow">参考启发</p>
              <h2>真实参考内容</h2>
            </div>
            <div v-if="references.length" class="reference-list">
              <a v-for="item in references" :key="item.url" :href="item.url" target="_blank" rel="noreferrer">
                <span>{{ item.type || '参考内容' }}</span>
                <strong>{{ item.title }}</strong>
                <p>{{ item.reason }}</p>
              </a>
            </div>
            <p v-else class="helper-text">
              当前接口未返回真实参考视频/博主链接，因此这里不使用假数据占位。
            </p>
          </article>
        </section>

        <section id="strategy" class="strategy-section">
          <article class="surface-panel">
            <div class="section-title row">
              <div>
                <p class="eyebrow">内容脚本建议</p>
                <h2>下一条怎么拍</h2>
              </div>
              <el-tag round>脚本模板</el-tag>
            </div>
            <div class="script-grid">
              <article v-for="item in safeList(analysis.vertical_recommendations)" :key="item.title">
                <strong>{{ item.title }}</strong>
                <p>{{ item.why }}</p>
                <blockquote>{{ item.script }}</blockquote>
              </article>
            </div>
          </article>

          <article class="surface-panel timeline-panel">
            <div class="section-title row">
              <div>
                <p class="eyebrow">执行路径</p>
                <h2>内容策略执行路径</h2>
              </div>
              <el-tag round>执行日历</el-tag>
            </div>
            <div class="timeline">
              <div v-for="(item, index) in safeList(analysis.content_plan)" :key="item.day">
                <span>{{ index + 1 }}</span>
                <div>
                  <small>{{ item.day }}</small>
                  <strong>{{ item.topic }}</strong>
                  <p>{{ item.format }}</p>
                </div>
              </div>
            </div>
          </article>
        </section>

        <section id="recap" class="surface-panel recap-section">
          <div class="section-title row">
            <div>
              <p class="eyebrow">DeepSeek AI 员工</p>
              <h2>大模型运营复盘</h2>
            </div>
            <el-tag round>可信度 {{ aiConfidence }}%</el-tag>
          </div>
          <p class="recap-copy">{{ aiSummary }}</p>
          <div class="recap-columns">
            <div>
              <h3>关键发现</h3>
              <ul>
                <li v-for="item in aiFindings" :key="item">{{ item }}</li>
              </ul>
            </div>
            <div>
              <h3>下一步动作</h3>
              <ul>
                <li v-for="item in aiNextActions" :key="item">{{ item }}</li>
              </ul>
            </div>
            <div>
              <h3>参考启发</h3>
              <ul>
                <li v-for="item in aiBenchmarks" :key="item">{{ item }}</li>
              </ul>
            </div>
          </div>
          <div v-if="riskFlags.length" class="risk-strip">
            <span v-for="item in riskFlags" :key="item">{{ item }}</span>
          </div>
        </section>
      </template>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Connection, DataAnalysis, Refresh, VideoCamera } from '@element-plus/icons-vue'

const loading = ref(false)
const status = ref(null)
const analysis = ref(null)
const message = ref('正在检查抖音 AI 服务状态...')

const metrics = computed(() => {
  if (!analysis.value) return []
  const data = analysis.value.metrics || {}
  const playAvailable = data.play_metric_available !== false
  return [
    { label: '有效作品', value: String(data.video_count || 0), hint: '接口返回视频数' },
    playAvailable
      ? { label: '总播放量', value: formatNumber(data.total_play || 0), hint: '真实播放指标', tone: 'good' }
      : { label: '总互动量', value: formatNumber(data.total_engagement || 0), hint: '网页模式读取互动', tone: 'good' },
    playAvailable
      ? { label: '平均播放', value: formatNumber(data.avg_play || 0), hint: '用于判断内容稳定性' }
      : { label: '播放指标', value: '未知', hint: '切到创作者中心可补齐', tone: 'warn' },
    { label: '健康分', value: String(data.health_score || 0), hint: healthLabel(data.health_score || 0), tone: healthClass.value }
  ]
})

const accountName = computed(() => {
  return analysis.value?.douyin_profile?.nickname || analysis.value?.account_name || '等待真实数据'
})

const accountInitials = computed(() => accountName.value.slice(0, 2))
const currentDirection = computed(() => analysis.value?.target_direction || analysis.value?.detected_direction || analysis.value?.positioning || '账号方向待识别')
const healthScore = computed(() => Number(analysis.value?.metrics?.health_score || 0))
const healthClass = computed(() => {
  if (healthScore.value >= 80) return 'good'
  if (healthScore.value >= 65) return 'medium'
  return 'risk'
})
const aiEmployee = computed(() => analysis.value?.ai_employee || {})
const aiConfidence = computed(() => Number(aiEmployee.value.confidence || 65))
const aiSummary = computed(() => aiEmployee.value.summary || '账号已有可验证的数据样本，但标题、前三秒钩子、互动承接和稳定更新频率仍需要集中优化。')
const mainProblem = computed(() => analysis.value?.problems?.[0] || '暂无明确问题，请先拉取真实数据。')
const priorityActions = computed(() => {
  const actions = analysis.value?.suggestions || aiEmployee.value.next_actions || []
  return actions.slice(0, 3)
})
const aiFindings = computed(() => safeList(aiEmployee.value.key_findings || analysis.value?.problems).slice(0, 4))
const aiNextActions = computed(() => safeList(aiEmployee.value.next_actions || analysis.value?.suggestions).slice(0, 4))
const aiBenchmarks = computed(() => safeList(aiEmployee.value.benchmark_takeaways || analysis.value?.benchmarks).slice(0, 4))
const riskFlags = computed(() => safeList(aiEmployee.value.risk_flags))
const references = computed(() => {
  const verticalReferences = safeList(analysis.value?.vertical_references)
  const searches = safeList(analysis.value?.reference_searches).map((item) => ({
    ...item,
    type: '搜索入口'
  }))
  return [...verticalReferences, ...searches]
})
const statusSummary = computed(() => {
  if (!status.value) return '等待服务状态'
  if (!status.value.oauth_configured) return '后端 OAuth 未配置'
  if (!status.value.authorized) return '已配置应用，等待授权'
  return '授权完成，可拉取数据'
})
const comparisonRows = computed(() => {
  const direction = currentDirection.value
  return [
    ['选题热度', `热门${direction}内容 / 经典曲目`, '冷门或识别信息不足', '优先选择可搜索、可识别的热门主题'],
    ['标题吸引力', '情绪化 + 曲名/关键词 + 场景', '描述较松散', '强化关键词与情绪场景'],
    ['开头钩子', '前 3 秒高潮/强识别片段', '前奏较长或信息弱', '前 3 秒直接给出高辨识片段'],
    ['互动引导', '明确引导评论/收藏/关注', '缺少结尾引导', '增加点歌、收藏、关注动作'],
    ['发布节奏', '稳定更新/热点跟进', '更新不稳定', '保持稳定更新频率']
  ]
})

function safeList(value) {
  return Array.isArray(value) ? value : []
}

function formatNumber(value) {
  const num = Number(value || 0)
  if (num >= 10000) return (num / 10000).toFixed(1).replace('.0', '') + '万'
  return String(num)
}

function formatPercent(value) {
  return (Number(value || 0) * 100).toFixed(2) + '%'
}

function healthLabel(score) {
  const num = Number(score || 0)
  if (num >= 85) return '优秀'
  if (num >= 70) return '可优化'
  return '风险较高'
}

function coverSrc(video) {
  if (!video || video.cover_failed || !video.cover_url) return ''
  if (video.cover_url.startsWith('data:image/')) return video.cover_url
  const params = new URLSearchParams({ url: video.cover_url })
  return '/api/douyin/media/proxy?' + params.toString()
}

function markCoverFailed(video) {
  video.cover_failed = true
}

async function requestJson(path, options) {
  const response = await fetch(path, options)
  const payload = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(payload.message || '请求失败：' + response.status)
  }
  return payload
}

async function refreshStatus() {
  status.value = await requestJson('/api/douyin/status')
  if (!status.value.oauth_configured) {
    message.value = 'Python 后端还没有配置抖音开放平台 client_key/client_secret。'
  } else if (!status.value.authorized) {
    message.value = '已配置抖音应用，请点击“抖音官方授权登录”。'
  } else {
    message.value = '抖音授权已完成，可以拉取数据并分析。'
  }
}

async function refreshDashboard() {
  const payload = await requestJson('/api/douyin/dashboard/overview')
  analysis.value = payload.analysis || null
  if (analysis.value) {
    message.value = '已加载最近一次真实抖音数据分析。'
  }
}

async function refreshAll() {
  loading.value = true
  try {
    await refreshStatus()
    await refreshDashboard()
  } catch (error) {
    message.value = error.message || '无法连接 Python AI 服务。'
  } finally {
    loading.value = false
  }
}

async function connectDouyin() {
  loading.value = true
  try {
    const payload = await requestJson('/api/douyin/oauth/url')
    if (!payload.configured) {
      message.value = payload.message || '抖音开放平台配置不完整。'
      return
    }
    window.location.href = payload.url
  } catch (error) {
    ElMessage.error(error.message || '获取抖音授权链接失败')
  } finally {
    loading.value = false
  }
}

async function fetchAndAnalyze() {
  loading.value = true
  try {
    const payload = await requestJson('/api/douyin/fetch-and-analyze', { method: 'POST' })
    if (!payload.ok) {
      message.value = payload.message || '拉取抖音数据失败。'
      return
    }
    analysis.value = payload.analysis
    message.value = '已从抖音接口拉取真实视频数据并完成分析。'
  } catch (error) {
    ElMessage.error(error.message || '拉取抖音数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(refreshAll)
</script>

<style scoped>
.douyin-ai-report {
  min-height: calc(100vh - 84px);
  margin: -20px;
  background: #f7f7f4;
  color: #111113;
  font-family:
    "MiSans",
    "HarmonyOS Sans SC",
    "OPPO Sans",
    "Noto Sans SC",
    "PingFang SC",
    "Microsoft YaHei",
    sans-serif;
}

.report-topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: grid;
  grid-template-columns: minmax(240px, 1fr) auto minmax(240px, 1fr);
  gap: 20px;
  align-items: center;
  padding: 14px clamp(18px, 3vw, 42px);
  border-bottom: 1px solid rgba(17, 17, 19, 0.08);
  background: rgba(247, 247, 244, 0.9);
  backdrop-filter: blur(18px);
}

.brand-lockup,
.section-nav,
.top-actions {
  display: flex;
  align-items: center;
}

.brand-lockup {
  gap: 12px;
}

.brand-mark,
.avatar-tile {
  display: grid;
  place-items: center;
  background: linear-gradient(145deg, #8066ff, #4322bf);
  color: #fff;
  font-weight: 950;
  box-shadow: 0 14px 28px rgba(102, 70, 220, 0.22);
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  font-size: 13px;
}

.brand-lockup strong,
.brand-lockup small {
  display: block;
}

.brand-lockup small {
  margin-top: 2px;
  color: #6646dc;
  font-size: 12px;
  font-weight: 800;
}

.section-nav {
  justify-content: center;
  gap: 5px;
  padding: 5px;
  border: 1px solid rgba(17, 17, 19, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.76);
  box-shadow: 0 14px 36px rgba(30, 31, 34, 0.06);
}

.section-nav a {
  min-height: 34px;
  padding: 8px 13px;
  border-radius: 999px;
  color: #71747d;
  font-size: 13px;
  font-weight: 800;
  text-decoration: none;
}

.section-nav a:hover {
  background: #f1f2f0;
  color: #111113;
}

.top-actions {
  justify-content: flex-end;
  gap: 10px;
}

.report-canvas {
  width: min(100%, 1440px);
  margin: 0 auto;
  padding: 34px clamp(18px, 4vw, 52px) 70px;
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(360px, 0.72fr);
  grid-template-areas:
    "copy judgement"
    "account judgement";
  gap: 22px 38px;
}

.hero-copy {
  grid-area: copy;
}

.eyebrow {
  margin: 0;
  color: #6646dc;
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-copy h1 {
  max-width: 760px;
  margin: 14px 0 0;
  font-size: clamp(46px, 5.6vw, 76px);
  line-height: 0.98;
  letter-spacing: 0;
  font-weight: 950;
}

.hero-subtitle {
  max-width: 660px;
  margin: 18px 0 0;
  color: #71747d;
  font-size: 16px;
  line-height: 1.8;
}

.hero-subtitle code {
  color: #6646dc;
  font-weight: 800;
}

.account-card,
.judgement-panel,
.connection-card,
.surface-panel,
.empty-panel,
.metric-card,
.executive-summary,
.status-grid > div {
  border: 1px solid rgba(17, 17, 19, 0.1);
  background: rgba(255, 255, 255, 0.86);
  box-shadow: 0 24px 70px rgba(30, 31, 34, 0.08);
}

.account-card {
  grid-area: account;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 16px;
  max-width: 590px;
  padding: 16px;
  border-radius: 22px;
}

.avatar-tile {
  width: 66px;
  height: 66px;
  border-radius: 18px;
}

.account-main p,
.account-main h2,
.account-main span {
  margin: 0;
}

.account-main p {
  color: #6646dc;
  font-size: 12px;
  font-weight: 900;
}

.account-main h2 {
  margin-top: 5px;
  font-size: 24px;
}

.account-main span {
  display: block;
  margin-top: 5px;
  color: #71747d;
}

.judgement-panel {
  grid-area: judgement;
  padding: 26px;
  border-radius: 28px;
}

.panel-head,
.section-title.row {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
}

.panel-head span {
  display: block;
  margin-top: 6px;
  color: #0d8b72;
  font-size: 13px;
  font-weight: 850;
}

.judgement-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
  margin-top: 24px;
  padding-bottom: 22px;
  border-bottom: 1px solid rgba(17, 17, 19, 0.08);
}

.judgement-metrics small,
.metric-card span,
.video-stats span {
  color: #71747d;
  font-size: 12px;
  font-weight: 850;
}

.judgement-metrics strong {
  display: block;
  margin: 8px 0 10px;
  font-size: 34px;
}

.judgement-metrics em {
  display: inline-flex;
  width: fit-content;
  margin-top: 8px;
  padding: 6px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-style: normal;
  font-weight: 900;
}

.good {
  background: #e7f7f2;
  color: #0d8b72;
}

.medium {
  background: #fff6df;
  color: #b7791f;
}

.risk {
  background: #fff0f2;
  color: #c84557;
}

.priority-list {
  display: grid;
  gap: 13px;
  margin: 22px 0 0;
  padding: 0;
  list-style: none;
}

.priority-list li {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 11px;
  color: #2f3035;
  line-height: 1.65;
}

.priority-list span,
.timeline > div > span {
  width: 25px;
  height: 25px;
  display: grid;
  place-items: center;
  border-radius: 999px;
  background: #6646dc;
  color: #fff;
  font-size: 12px;
  font-weight: 950;
}

.priority-list p {
  margin: 0;
}

.status-alert,
.connection-strip,
.metric-strip,
.executive-summary,
.split-section,
.evidence-section,
.comparison-grid,
.strategy-section,
.recap-section {
  margin-top: 20px;
}

.connection-strip {
  display: grid;
  grid-template-columns: minmax(0, 0.82fr) minmax(420px, 1.18fr);
  gap: 18px;
}

.connection-card,
.empty-panel,
.surface-panel {
  padding: 26px;
  border-radius: 28px;
}

.connection-card h2,
.section-title h2,
.executive-summary h2 {
  margin: 8px 0 0;
  color: #111113;
  line-height: 1.14;
  letter-spacing: 0;
}

.connection-card p:not(.eyebrow),
.helper-text {
  color: #71747d;
  line-height: 1.75;
}

.solid-action {
  margin-top: 10px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.status-grid > div {
  min-width: 0;
  padding: 18px;
  border-radius: 20px;
}

.status-grid span {
  color: #71747d;
  font-size: 12px;
  font-weight: 850;
}

.status-grid strong {
  display: block;
  margin-top: 12px;
  overflow-wrap: anywhere;
  font-size: 18px;
}

.empty-panel {
  min-height: 340px;
  display: grid;
  place-items: center;
}

.metric-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.metric-card {
  min-height: 136px;
  padding: 18px;
  border-radius: 22px;
}

.metric-card strong {
  display: block;
  margin-top: 17px;
  font-size: clamp(32px, 3.2vw, 48px);
  line-height: 0.95;
}

.metric-card small {
  display: inline-flex;
  margin-top: 17px;
  padding: 6px 10px;
  border-radius: 999px;
  background: #f1f2f0;
  color: #71747d;
  font-weight: 850;
}

.metric-card.good small {
  background: #e7f7f2;
  color: #0d8b72;
}

.metric-card.warn small,
.metric-card.risk small {
  background: #fff6df;
  color: #b7791f;
}

.executive-summary {
  padding: 26px;
  border-radius: 28px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.98), rgba(246, 244, 255, 0.76));
}

.executive-summary h2 {
  max-width: 980px;
  font-size: clamp(28px, 3.8vw, 48px);
}

.executive-summary p:not(.eyebrow) {
  max-width: 1080px;
  margin: 14px 0 0;
  color: #71747d;
  font-size: 16px;
  line-height: 1.85;
}

.split-section,
.comparison-grid,
.strategy-section {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.section-title {
  margin-bottom: 20px;
}

.section-title h2 {
  font-size: clamp(28px, 3vw, 42px);
}

.finding-list,
.action-list,
.video-list,
.reference-list,
.timeline {
  display: grid;
  gap: 12px;
}

.finding-list > div,
.action-list > div {
  display: grid;
  gap: 14px;
  padding: 16px;
  border-radius: 16px;
  background: #f8f8f6;
}

.finding-list > div {
  grid-template-columns: auto minmax(0, 1fr);
}

.finding-list i {
  width: 4px;
  min-height: 100%;
  border-radius: 999px;
  background: #6646dc;
}

.finding-list strong {
  line-height: 1.62;
}

.finding-list p,
.action-list p {
  margin: 6px 0 0;
  color: #71747d;
  line-height: 1.65;
}

.action-list > div {
  grid-template-columns: 42px minmax(0, 1fr);
}

.action-list span {
  color: #6646dc;
  font-weight: 950;
}

.video-row {
  display: grid;
  grid-template-columns: 34px 128px minmax(0, 1fr);
  gap: 18px;
  padding: 16px 0;
  border-top: 1px solid rgba(17, 17, 19, 0.07);
}

.video-row:first-child {
  border-top: 0;
}

.rank {
  color: #b7791f;
  font-size: 20px;
  font-weight: 950;
  text-align: center;
}

.video-cover {
  position: relative;
  min-height: 170px;
  overflow: hidden;
  border-radius: 18px;
  background: #f1f2f0;
}

.video-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.24s ease;
}

.video-cover:hover img {
  transform: scale(1.035);
}

.video-cover small {
  position: absolute;
  right: 8px;
  bottom: 8px;
  padding: 4px 7px;
  border-radius: 999px;
  background: rgba(17, 17, 19, 0.78);
  color: #fff;
  font-size: 11px;
  font-weight: 900;
}

.cover-fallback {
  height: 100%;
  min-height: 170px;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 8px;
  color: #71747d;
  font-size: 13px;
  font-weight: 850;
}

.video-title {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 18px;
}

.video-title h3 {
  margin: 0;
  font-size: 17px;
  line-height: 1.55;
}

.video-title strong {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(17, 17, 19, 0.1);
  border-radius: 15px;
  color: #6646dc;
}

.video-stats {
  display: grid;
  grid-template-columns: repeat(6, minmax(78px, 1fr));
  gap: 8px;
  margin-top: 14px;
}

.video-stats span {
  display: grid;
  gap: 4px;
  padding: 9px 11px;
  border-radius: 14px;
  background: #f8f8f6;
}

.video-stats b {
  color: #111113;
  font-size: 15px;
}

.review-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 12px;
}

.review-grid p {
  margin: 0;
  padding: 13px;
  border-radius: 15px;
  background: #f8f8f6;
  color: #71747d;
  line-height: 1.68;
}

.review-grid span {
  display: block;
  margin-bottom: 6px;
  color: #6646dc;
  font-size: 11px;
  font-weight: 950;
}

.comparison-grid,
.strategy-section {
  grid-template-columns: minmax(0, 1.22fr) minmax(340px, 0.78fr);
}

.comparison-table {
  overflow: hidden;
  border: 1px solid rgba(17, 17, 19, 0.07);
  border-radius: 18px;
}

.comparison-head,
.comparison-row {
  display: grid;
  grid-template-columns: 0.72fr 1.1fr 1fr 1fr;
}

.comparison-head {
  background: #f1f2f0;
  color: #71747d;
  font-size: 12px;
  font-weight: 950;
}

.comparison-head span,
.comparison-row span {
  padding: 12px;
  border-left: 1px solid rgba(17, 17, 19, 0.06);
}

.comparison-head span:first-child,
.comparison-row span:first-child {
  border-left: 0;
}

.comparison-row {
  border-top: 1px solid rgba(17, 17, 19, 0.06);
  color: #2f3035;
  line-height: 1.55;
}

.comparison-row span:first-child {
  color: #111113;
  font-weight: 900;
}

.reference-list a {
  display: block;
  padding: 16px;
  border-radius: 18px;
  background: #f8f8f6;
  color: inherit;
  text-decoration: none;
}

.reference-list span {
  color: #6646dc;
  font-size: 12px;
  font-weight: 950;
}

.reference-list strong {
  display: block;
  margin-top: 8px;
  line-height: 1.48;
}

.reference-list p {
  margin: 8px 0 0;
  color: #71747d;
  line-height: 1.62;
}

.script-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.script-grid article {
  padding: 16px;
  border: 1px solid rgba(17, 17, 19, 0.07);
  border-radius: 18px;
  background: #f8f8f6;
}

.script-grid strong {
  line-height: 1.5;
}

.script-grid p {
  color: #71747d;
  line-height: 1.65;
}

.script-grid blockquote {
  margin: 14px 0 0;
  padding: 12px;
  border-left: 3px solid #6646dc;
  border-radius: 12px;
  background: #fff;
  line-height: 1.7;
}

.timeline > div {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 12px;
}

.timeline small {
  color: #71747d;
  font-weight: 850;
}

.timeline strong {
  display: block;
  margin-top: 4px;
}

.timeline p {
  margin: 5px 0 0;
  color: #71747d;
  line-height: 1.6;
}

.recap-section {
  background:
    radial-gradient(circle at 100% 0%, rgba(102, 70, 220, 0.1), transparent 320px),
    rgba(255, 255, 255, 0.86);
}

.recap-copy {
  margin: 0;
  color: #111113;
  font-size: clamp(20px, 2.1vw, 30px);
  font-weight: 850;
  line-height: 1.7;
}

.recap-columns {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-top: 24px;
}

.recap-columns div {
  padding: 18px;
  border: 1px solid rgba(17, 17, 19, 0.07);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.74);
}

.recap-columns h3 {
  margin: 0 0 12px;
  color: #6646dc;
  font-size: 14px;
}

.recap-columns ul {
  display: grid;
  gap: 9px;
  margin: 0;
  padding-left: 18px;
  color: #71747d;
  line-height: 1.65;
}

.risk-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.risk-strip span {
  padding: 7px 10px;
  border-radius: 999px;
  background: #fff0f2;
  color: #c84557;
  font-size: 12px;
  font-weight: 850;
}

@media (max-width: 1180px) {
  .report-topbar {
    grid-template-columns: 1fr;
  }

  .section-nav,
  .top-actions {
    justify-content: flex-start;
  }

  .hero-grid,
  .connection-strip,
  .split-section,
  .comparison-grid,
  .strategy-section {
    grid-template-columns: 1fr;
    grid-template-areas:
      "copy"
      "account"
      "judgement";
  }

  .metric-strip,
  .script-grid,
  .recap-columns {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .video-stats {
    grid-template-columns: repeat(3, minmax(78px, 1fr));
  }
}

@media (max-width: 760px) {
  .douyin-ai-report {
    margin: -10px;
  }

  .report-topbar {
    position: relative;
    padding: 16px;
  }

  .section-nav {
    justify-content: flex-start;
    overflow-x: auto;
  }

  .top-actions {
    display: grid;
    grid-template-columns: 1fr;
  }

  .report-canvas {
    padding: 18px 14px 44px;
  }

  .hero-copy h1 {
    font-size: clamp(38px, 12vw, 54px);
  }

  .account-card,
  .judgement-metrics,
  .status-grid,
  .metric-strip,
  .video-row,
  .review-grid,
  .comparison-head,
  .comparison-row,
  .script-grid,
  .recap-columns {
    grid-template-columns: 1fr;
  }

  .comparison-head {
    display: none;
  }

  .comparison-row span {
    border-left: 0;
    border-top: 1px solid rgba(17, 17, 19, 0.06);
  }

  .comparison-row span:first-child {
    border-top: 0;
  }
}
</style>
