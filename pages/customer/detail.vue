<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 头部信息 -->
    <view class="header-card">
      <view class="header-main">
        <view class="avatar">{{ getAvatarText(customer.contactPerson || customer.customerName) }}</view>
        <view class="header-info">
          <view class="title">{{ customer.customerName }}</view>
          <view class="sub-info">
            <text>{{ customer.contactPerson || '暂无联系人' }}</text>
            <text class="dot">·</text>
            <text>{{ customer.contactPhone || '暂无电话' }}</text>
          </view>
        </view>
      </view>
      <!-- 主操作 -->
      <view class="action-row">
        <button class="action-btn outline" @click="callPhone">
          <uni-icons type="phone-filled" size="18" color="var(--brand)"></uni-icons> <text style="margin-left: 8rpx;">电话</text>
        </button>
        <button class="action-btn solid" @click="goAddFollow">
          <uni-icons type="chatbubble-filled" size="18" color="#fff"></uni-icons> <text style="margin-left: 8rpx;">跟进</text>
        </button>
      </view>
    </view>

    <!-- 苹果风分段选择器 -->
    <view class="segment-wrap">
      <view class="segment-control">
        <view class="segment-item" :class="{ active: activeTab === 'info' }" @click="activeTab = 'info'">基本信息</view>
        <view class="segment-item" :class="{ active: activeTab === 'follows' }" @click="activeTab = 'follows'">跟进记录</view>
        <view class="segment-item" :class="{ active: activeTab === 'analysis' }" @click="activeTab = 'analysis'">AI智能分析</view>
        <view class="segment-item" :class="{ active: activeTab === 'calls' }" @click="activeTab = 'calls'">通话记录</view>
      </view>
    </view>

    <!-- 基本信息 -->
    <view class="tab-content" v-if="activeTab === 'info'">
      <view class="card-block">
        <view class="block-title"><view class="v-line"></view>基本信息</view>
        <view class="info-list">
          <view class="info-row"><text class="label">公司全称</text><text class="value">{{ customer.customerName || '-' }}</text></view>
          <view class="info-row"><text class="label">联系人</text><text class="value">{{ customer.contactPerson || '-' }}</text></view>
          <view class="info-row"><text class="label">联系电话</text><text class="value">{{ customer.contactPhone || '-' }}</text></view>
          <view class="info-row"><text class="label">所属行业</text><text class="value">{{ customer.industryType || '-' }}</text></view>
          <view class="info-row"><text class="label">主营产品</text><text class="value">{{ customer.mainProducts || '-' }}</text></view>
          <view class="info-row"><text class="label">所在地区</text><text class="value">{{ customer.region || '-' }}</text></view>
          <view class="info-row"><text class="label">企业地址</text><text class="value">{{ customer.companyAddress || '-' }}</text></view>
          <view class="info-row"><text class="label">意向等级</text><text class="value">{{ customer.intention || '-' }}</text></view>
          <view class="info-row"><text class="label">负责人</text><text class="value">{{ customer.ownerName || '-' }}</text></view>
        </view>
      </view>

      <view class="card-block">
        <view class="block-title"><view class="v-line"></view>商务信息</view>
        <view class="info-list">
          <view class="info-row"><text class="label">产值</text><text class="value">{{ customer.outputValue ? customer.outputValue + '万元' : '-' }}</text></view>
          <view class="info-row"><text class="label">税收</text><text class="value">{{ customer.taxRevenue ? customer.taxRevenue + '万元' : '-' }}</text></view>
          <view class="info-row"><text class="label">需求面积</text><text class="value">{{ customer.requiredArea ? customer.requiredArea + '㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">场地性质</text><text class="value">{{ customer.siteNature || '-' }}</text></view>
          <view class="info-row"><text class="label">租金预算</text><text class="value">{{ customer.rent ? customer.rent + '元/㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">当前面积</text><text class="value">{{ customer.area ? customer.area + '㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">车位需求</text><text class="value">{{ customer.parkingSpaces ? customer.parkingSpaces + '个' : '-' }}</text></view>
        </view>
      </view>

      <view class="card-block">
        <view class="block-title"><view class="v-line"></view>客户分析</view>
        <view class="info-list">
          <view class="info-row full"><text class="label">痛点分析</text><text class="value">{{ customer.painPoints || '-' }}</text></view>
          <view class="info-row full"><text class="label">客情概览</text><text class="value">{{ customer.customerSituation || '-' }}</text></view>
        </view>
      </view>
    </view>

    <!-- 跟进记录时间轴 -->
    <view class="tab-content timelines" v-if="activeTab === 'follows'">
      <view v-if="follows.length === 0" class="empty-state">暂无跟进数据</view>
      
      <view class="timeline-container" v-else>
        <view v-for="(item, index) in follows" :key="item.id" class="timeline-item">
          <view class="timeline-dot"></view>
          <view class="timeline-content">
            <view class="tl-header">
              <text class="tl-title">{{ getFollowTypeText(item.followType) }}</text>
              <text class="tl-time">{{ formatDate(item.followTime || item.createTime) }}</text>
            </view>
            <view class="tl-body">{{ item.followContent }}</view>
            <view class="tl-footer">{{ item.createBy || customer.ownerName }} · 客户经理</view>
            
            <!-- 编辑/删除操作 -->
            <view class="tl-actions">
              <text class="tl-act-btn edit" @click.stop="goEditFollow(item)">✏️ 编辑</text>
              <text class="tl-act-btn delete" @click.stop="handleDelFollow(item)">🗑️ 删除</text>
            </view>
            
            <!-- AI智能分析小卡片 (独立API，基于followId) -->
            <!-- 加载状态 -->
            <view class="ai-mini-card" v-if="followAiLoading">
              <view class="ai-header"><view class="sparkle-icon"></view>AI 深度分析</view>
              <view style="text-align: center; padding: 40rpx 0; color: var(--text-muted); font-size: 26rpx;">
                <view class="loading-spinner" style="width: 40rpx; height: 40rpx; margin: 0 auto 16rpx; border-width: 3rpx;"></view>
                <text>AI分析中...</text>
              </view>
            </view>

            <!-- 分析结果 -->
            <view class="ai-mini-card" v-else-if="getFollowAnalysis(item.id)">
              <view class="ai-header"><view class="sparkle-icon"></view>AI 深度分析</view>
              
              <!-- 意向度评分 -->
              <view class="ai-score">
                <text class="score-label">意向度评分</text>
                <text class="score-val">{{ getFollowAnalysis(item.id).score }}分（{{ getScoreLabel(getFollowAnalysis(item.id).score) }}）</text>
              </view>
              <view class="ai-progress"><view class="ai-bar" :style="{width: getFollowAnalysis(item.id).score + '%'}"></view></view>
              
              <!-- 当前阶段 + 客户情绪 -->
              <view class="ai-meta-row" v-if="getFollowAnalysis(item.id).stage || getFollowAnalysis(item.id).emotion">
                <view class="ai-meta-item" v-if="getFollowAnalysis(item.id).stage">
                  <text class="meta-label">当前阶段</text>
                  <text class="meta-value">{{ getFollowAnalysis(item.id).stage }}</text>
                </view>
                <view class="ai-meta-item" v-if="getFollowAnalysis(item.id).emotion">
                  <text class="meta-label">客户情绪</text>
                  <text class="meta-value sentiment-tag">{{ getFollowAnalysis(item.id).emotion }}</text>
                </view>
              </view>
              
              <!-- 关键信息提取 -->
              <view class="ai-keyinfo" v-if="getFollowAnalysis(item.id).key_info && getFollowAnalysis(item.id).key_info.length">
                <view class="keyinfo-title">关键信息提取</view>
                <view class="keyinfo-tags">
                  <text class="keyinfo-tag" v-for="(kv, ki) in getFollowAnalysis(item.id).key_info" :key="ki">
                    {{ kv.label }}：{{ kv.value }}
                  </text>
                </view>
              </view>
              
              <!-- 下一步行动 -->
              <view class="ai-next" v-if="getFollowAnalysis(item.id).next_action">
                <view class="next-title"><view class="bulb-icon"></view>行动建议</view>
                <view class="next-desc">
                  {{ getFollowAnalysis(item.id).next_action.action }}
                  <text v-if="getFollowAnalysis(item.id).next_action.deadline"> · 截止时间：{{ getFollowAnalysis(item.id).next_action.deadline }}</text>
                </view>
                <view class="next-priority" v-if="getFollowAnalysis(item.id).next_action.priority">
                  优先级：<text :class="'priority-dot ' + getFollowAnalysis(item.id).next_action.priority">●</text>
                  {{ getPriorityText(getFollowAnalysis(item.id).next_action.priority) }}
                </view>
              </view>
              
              <!-- AI建议 -->
              <view class="ai-follow-suggest" v-if="getFollowAnalysis(item.id).suggestion">
                <text class="suggest-label">AI建议：</text>
                <text class="suggest-text">{{ getFollowAnalysis(item.id).suggestion }}</text>
              </view>
            </view>

          </view>
        </view>
      </view>
    </view>

    <!-- AI等级分析 -->
    <view class="tab-content" v-if="activeTab === 'analysis'">
      <!-- 加载状态 -->
      <view v-if="aiLoading && !aiAnalysis" class="ai-loading">
        <view class="loading-spinner"></view>
        <text class="loading-text">AI正在分析中...</text>
      </view>

      <!-- 无数据状态 -->
      <view v-else-if="!aiAnalysis" class="empty-state">
        <text>暂无AI分析数据</text>
        <button class="action-btn solid small" @click="handleReAnalyze">开始分析</button>
      </view>

      <!-- 正常展示 -->
      <template v-else>
        <!-- 顶部操作栏 -->
        <view class="analysis-header">
          <view class="header-left">
            <text class="analysis-title">AI智能分析</text>
            <text class="analysis-source" v-if="aiAnalysis.fromLlm">大模型分析</text>
            <text class="analysis-source rule" v-else>规则引擎</text>
          </view>
          <button class="reanalyze-btn-top" :disabled="aiAnalyzing" @click="handleReAnalyze">
            {{ aiAnalyzing ? '分析中...' : '重新分析' }}
          </button>
        </view>

        <!-- 过期提示 -->
        <view class="stale-banner" v-if="aiAnalysis.stale">
          <text class="stale-text">有新跟进记录未纳入分析</text>
          <text class="stale-link" @click="handleReAnalyze">立即更新</text>
        </view>

        <!-- 综合评分卡片 -->
        <view class="card-block">
          <view class="block-title"><view class="v-line"></view>综合评分</view>
          <view class="score-hero">
            <view class="score-num">{{ aiAnalysis.aiScore }}</view>
            <view class="score-meta">
              <view :class="['level-badge', getLevelClass(aiAnalysis.aiLevel)]">
                {{ aiAnalysis.aiLevel }}级客户
              </view>
              <text class="score-desc">{{ getCurrentLevelDuration() }}</text>
            </view>
          </view>
          <view class="ai-progress lg"><view class="ai-bar" :style="{width: aiAnalysis.aiScore + '%'}"></view></view>

          <!-- 当前等级持续天数 -->
          <view class="level-duration" v-if="aiAnalysis.currentLevelDays !== undefined">
            <text class="duration-text">当前{{ aiAnalysis.aiLevel }}级已持续 <text class="duration-num">{{ aiAnalysis.currentLevelDays }}</text> 天</text>
          </view>

          <!-- 标签 -->
          <view class="ai-tags" v-if="getAiTags().length">
            <text class="ai-tag" v-for="(tag, i) in getAiTags()" :key="i">{{ tag }}</text>
          </view>
        </view>

        <!-- 等级变化轨迹 -->
        <view class="card-block" v-if="levelHistory.length > 0">
          <view class="block-title"><view class="v-line"></view>等级变化轨迹</view>
          <view class="level-timeline-box">
            <view class="level-tl-item" v-for="(h, hi) in levelHistory" :key="h.id">
              <view :class="['level-tl-badge', getLevelClass(h.aiLevel)]">{{ h.aiLevel }}级</view>
              <view class="level-tl-bar">
                <view class="level-tl-fill" :style="{width: h.aiScore + '%'}"></view>
              </view>
              <view class="level-tl-score">{{ h.aiScore }}分</view>
              <view class="level-tl-dur">{{ h.daysInLevel || 0 }}天</view>
            </view>
            <view class="level-tl-period" v-for="(h, hi) in levelHistory" :key="'p'+h.id">
              {{ formatDate(h.analyzedAt) }}
            </view>
          </view>
        </view>

        <!-- 变化原因分析 -->
        <view class="card-block" v-if="getLevelFactors().length > 0">
          <view class="block-title"><view class="v-line"></view>变化原因分析</view>
          <view class="factor-list">
            <view class="factor-item" v-for="(f, fi) in getLevelFactors()" :key="fi">
              <view class="factor-left">
                <view :class="['factor-dot', f.direction]"></view>
                <text class="factor-name">{{ f.name }}</text>
              </view>
              <text :class="['factor-impact', f.direction]">{{ f.impact }} (权重{{ f.weight }})</text>
            </view>
          </view>
        </view>

        <!-- 风险评估 -->
        <view class="card-block">
          <view class="block-title"><view class="v-line"></view>风险评估</view>
          <view :class="['risk-badge', getRiskClass(aiAnalysis.riskLevel)]">
            风险等级：{{ getRiskText(aiAnalysis.riskLevel) }}
          </view>
          <view class="risk-reason" v-if="aiAnalysis.riskReason">{{ aiAnalysis.riskReason }}</view>
        </view>

        <!-- AI建议 -->
        <view class="card-block">
          <view class="block-title"><view class="v-line"></view>AI建议</view>
          <view class="ai-suggest-box" :class="{'expanded': suggestionExpanded}">
            <text class="suggest-content">{{ aiAnalysis.suggestion || '暂无建议' }}</text>
          </view>
          <view class="expand-btn" v-if="aiAnalysis.suggestion && aiAnalysis.suggestion.length > 50" @click="suggestionExpanded = !suggestionExpanded">
            <text>{{ suggestionExpanded ? '收起' : '展开全部' }}</text>
            <text class="arrow">{{ suggestionExpanded ? '▲' : '▼' }}</text>
          </view>
        </view>

        <!-- 产业链位置 -->
        <view class="card-block">
          <view class="block-title"><view class="v-line"></view>产业链位置</view>
          <view class="chain-text" v-if="aiAnalysis.industryChain">{{ aiAnalysis.industryChain }}</view>
          <view class="chain-box">
            <view class="chain-node upstream">上游供应商</view>
            <view class="chain-arrow">↓</view>
            <view class="chain-node current">
              <view class="c-name">{{ customer.customerName }}</view>
              <view class="c-desc">{{ customer.industryType || '制造加工' }}</view>
            </view>
            <view class="chain-arrow">↓</view>
            <view class="chain-node downstream">下游客户 / 整车厂</view>
          </view>
        </view>
      </template>
    </view>

    <!-- 通话记录 -->
    <view class="tab-content" v-if="activeTab === 'calls'">
      <!-- 上传按钮 -->
      <view class="upload-section">
        <button class="upload-btn" @click="handleUploadRecording">
          <uni-icons type="mic-filled" size="24" color="var(--brand)"></uni-icons>
          <text>上传通话录音</text>
        </button>
      </view>

      <view v-if="callRecords.length === 0" class="empty-state">暂无通话记录</view>

      <view class="call-timeline" v-else>
        <view class="call-record-item" v-for="item in callRecords" :key="item.id">
          <!-- 通话基本信息 -->
          <view class="call-info-card">
            <view class="call-meta">
              <text class="call-time">{{ formatDate(item.createTime) }}</text>
              <text class="call-duration" v-if="item.duration">{{ item.duration }}秒</text>
              <view class="call-actions">
                <text class="action-btn" @click="editCallRecord(item)">编辑</text>
                <text class="action-btn delete" @click="deleteCallRecord(item.id)">删除</text>
              </view>
            </view>

            <!-- 识别文本 -->
            <view class="call-content-box" v-if="item.summary || item.transcriptText">
              <text class="content-label"><uni-icons type="compose" size="14" color="var(--text-title)"></uni-icons> 通话摘要</text>
              <text class="content-text">{{ item.summary || item.transcriptText }}</text>
            </view>
            <view class="call-content-box" v-else>
              <text class="content-text" style="color: #999;">AI识别中，请稍候...</text>
            </view>
          </view>

          <!-- AI智能分析 -->
          <view class="ai-mini-card" v-if="getCallAnalysis(item)">
            <view class="ai-header"><view class="sparkle-icon"></view>AI 深度分析</view>

            <!-- 意向度评分 -->
            <view class="ai-score">
              <text class="score-label">意向度评分</text>
              <text class="score-val">{{ getCallAnalysis(item).score }}分（{{ getScoreLabel(getCallAnalysis(item).score) }}）</text>
            </view>
            <view class="ai-progress"><view class="ai-bar" :style="{width: getCallAnalysis(item).score + '%'}"></view></view>

            <!-- 当前阶段 + 客户情绪 -->
            <view class="ai-meta-row" v-if="getCallAnalysis(item).stage || getCallAnalysis(item).emotion">
              <view class="ai-meta-item" v-if="getCallAnalysis(item).stage">
                <text class="meta-label">当前阶段</text>
                <text class="meta-value">{{ getCallAnalysis(item).stage }}</text>
              </view>
              <view class="ai-meta-item" v-if="getCallAnalysis(item).emotion">
                <text class="meta-label">客户情绪</text>
                <text class="meta-value sentiment-tag">{{ getCallAnalysis(item).emotion }}</text>
              </view>
            </view>

            <!-- 关键信息提取 -->
            <view class="ai-keyinfo" v-if="getCallAnalysis(item).key_info && getCallAnalysis(item).key_info.length">
              <view class="keyinfo-title">关键信息提取</view>
              <view class="keyinfo-tags">
                <text class="keyinfo-tag" v-for="(kv, ki) in getCallAnalysis(item).key_info" :key="ki">
                  {{ kv.label }}：{{ kv.value }}
                </text>
              </view>
            </view>

            <!-- 下一步行动 -->
            <view class="ai-next" v-if="getCallAnalysis(item).next_action">
              <view class="next-title"><view class="bulb-icon"></view>行动建议</view>
              <view class="next-desc">
                {{ getCallAnalysis(item).next_action.action }}
                <text v-if="getCallAnalysis(item).next_action.deadline"> · 截止时间：{{ getCallAnalysis(item).next_action.deadline }}</text>
              </view>
              <view class="next-priority" v-if="getCallAnalysis(item).next_action.priority">
                优先级：<text :class="'priority-dot ' + getCallAnalysis(item).next_action.priority">●</text>
                {{ getPriorityText(getCallAnalysis(item).next_action.priority) }}
              </view>
            </view>

            <!-- AI建议 -->
            <view class="ai-follow-suggest" v-if="getCallAnalysis(item).suggestion">
              <text class="suggest-label">AI建议：</text>
              <text class="suggest-text">{{ getCallAnalysis(item).suggestion }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- 底部功能区 -->
    <view class="bottom-actions">
      <view class="grid-actions">
        <button class="grid-btn" @click="goEdit"><text>编辑资料</text></button>
        <button class="grid-btn" v-if="customer.isInPool !== 1" @click="handleTransfer"><text>转移该客户</text></button>
        <button class="grid-btn" v-if="customer.isInPool !== 1" @click="handleRelease"><text>释放至公海</text></button>
        <button class="grid-btn danger" @click="handleDelete"><text>删除客户</text></button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, getCurrentInstance, watch } from 'vue'
import { onLoad, onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { getCustomer, delCustomer, releaseCustomer, transferCustomer } from '@/api/customer'
import { listFollowByCustomer, delFollow, addFollow } from '@/api/follow'
import { getCustomerAiAnalysis, reAnalyzeCustomer, getFollowAiList, getLevelHistory } from '@/api/customerAi'
import { listCallRecord, delCallRecord } from '@/api/callRecord'
import upload from '@/utils/upload'

const { proxy } = getCurrentInstance()
const customerId = ref(null)
const customer = ref({})
const follows = ref([])
const activeTab = ref('info')
const aiAnalysis = ref(null)
const aiLoading = ref(false)
const aiAnalyzing = ref(false)
const followAiMap = ref({})
const followAiLoading = ref(false)
const levelHistory = ref([])
const suggestionExpanded = ref(false)
const callRecords = ref([])
const callAiMap = ref({})
let pollingTimer = null

// 监听tab切换，加载通话记录
watch(activeTab, (newTab) => {
  if (newTab === 'calls' && callRecords.value.length === 0) {
    loadCallRecords()
  }
})

onLoad((options) => {
  if (options && options.id) {
    customerId.value = options.id
    loadDetail()
    loadFollows()
    loadFollowAi()
    loadAiAnalysis()
    loadLevelHistory()
  }
})

onShow(() => {
  if (customerId.value) {
    loadDetail()
    loadFollows()
    loadFollowAi()
    loadAiAnalysis()
    loadLevelHistory()
  }
})

onPullDownRefresh(async () => {
  if (customerId.value) {
    await Promise.all([loadDetail(), loadFollows(), loadFollowAi(), loadAiAnalysis(), loadLevelHistory()])
  }
  uni.stopPullDownRefresh()
})

const loadDetail = async () => {
  try {
    const res = await getCustomer(customerId.value)
    if (res.code === 200) customer.value = res.data
  } catch (error) {}
}

const loadFollows = async () => {
  if (!customerId.value) return
  try {
    const res = await listFollowByCustomer(customerId.value)
    if (res.code === 200) follows.value = res.rows || []
  } catch (error) {}
}

const loadAiAnalysis = async () => {
  if (!customerId.value) return
  aiLoading.value = true
  try {
    const res = await getCustomerAiAnalysis(customerId.value)
    if (res.code === 200) aiAnalysis.value = res.data
  } catch (error) {} finally { aiLoading.value = false }
}

const handleReAnalyze = async () => {
  if (aiAnalyzing.value) return
  aiAnalyzing.value = true
  try {
    const res = await reAnalyzeCustomer(customerId.value)
    if (res.code === 200) {
      aiAnalysis.value = res.data
      loadLevelHistory()
      uni.showToast({ title: '分析完成', icon: 'success' })
    }
  } catch (error) {
    uni.showToast({ title: '分析失败，请重试', icon: 'none' })
  } finally { aiAnalyzing.value = false }
}

const getAiTags = () => {
  if (!aiAnalysis.value || !aiAnalysis.value.tags) return []
  try { return JSON.parse(aiAnalysis.value.tags) } catch { return [] }
}

const loadCallRecords = async () => {
  if (!customerId.value) return
  try {
    const res = await listCallRecord({ customerId: customerId.value })
    if (res.code === 200) {
      callRecords.value = res.rows || []
      // 加载每条通话记录的AI分析
      for (const call of callRecords.value) {
        if (call.aiAnalysis) {
          try {
            callAiMap.value[call.id] = JSON.parse(call.aiAnalysis)
          } catch (e) {}
        }
      }
    }
  } catch (error) {}
}

// 轮询检查识别状态
const startPollingCallRecords = (uploadedRecordId) => {
  let pollCount = 0
  const maxPolls = 60 // 最多轮询60次(2分钟)

  if (pollingTimer) clearInterval(pollingTimer)

  pollingTimer = setInterval(async () => {
    pollCount++
    await loadCallRecords()

    // 查找刚上传的记录
    const record = callRecords.value.find(r => r.id === uploadedRecordId) || callRecords.value[0]

    // 如果识别完成(有文本且不是错误信息)
    if (record && record.transcriptText && !record.transcriptText.startsWith('识别失败')) {
      clearInterval(pollingTimer)
      pollingTimer = null
      uni.showToast({ title: '识别完成', icon: 'success' })
    }

    // 超时停止
    if (pollCount >= maxPolls) {
      clearInterval(pollingTimer)
      pollingTimer = null
    }
  }, 2000)
}

const getCallAnalysis = (callRecord) => {
  const raw = callAiMap.value[callRecord.id]
  if (!raw) return null

  // 解析 JSON 字符串字段
  const parsed = { ...raw }
  if (typeof raw.key_info === 'string') {
    try { parsed.key_info = JSON.parse(raw.key_info) } catch (e) { parsed.key_info = [] }
  }
  if (typeof raw.next_action === 'string') {
    try { parsed.next_action = JSON.parse(raw.next_action) } catch (e) { parsed.next_action = null }
  }
  return parsed
}

const handleUploadRecording = () => {
  // #ifdef APP-PLUS
  plus.android.requestPermissions(['android.permission.READ_EXTERNAL_STORAGE'], () => {
    uni.showLoading({ title: '正在查找录音文件...' })

    try {
      const File = plus.android.importClass('java.io.File')
      const Environment = plus.android.importClass('android.os.Environment')
      const externalStorage = Environment.getExternalStorageDirectory().getAbsolutePath()

      let audioFiles = []
      let debugInfo = []

      const scanDir = (dirPath, depth = 0) => {
        if (depth > 3) return
        const dir = new File(dirPath)
        if (!dir.exists() || !dir.isDirectory()) return

        const files = dir.listFiles()
        if (!files) return

        for (let i = 0; i < files.length; i++) {
          const file = files[i]
          if (file.isDirectory()) {
            debugInfo.push(`目录: ${file.getName()}`)
            scanDir(file.getAbsolutePath(), depth + 1)
          } else {
            const name = file.getName()
            debugInfo.push(`文件: ${name}`)
            if (/\.(m4a|mp3|wav|amr|aac|3gp)$/i.test(name)) {
              audioFiles.push({
                name: name,
                path: file.getAbsolutePath(),
                time: file.lastModified()
              })
            }
          }
        }
      }

      scanDir(externalStorage + '/Recordings')
      audioFiles.sort((a, b) => b.time - a.time)
      uni.hideLoading()

      if (audioFiles.length === 0) {
        uni.showModal({
          title: '调试信息',
          content: `扫描路径: ${externalStorage}/Recordings\n找到内容:\n${debugInfo.slice(0, 20).join('\n')}`,
          showCancel: false
        })
        return
      }

      uni.showActionSheet({
        itemList: audioFiles.slice(0, 10).map(f => f.name),
        success: (res) => {
          const selectedFile = audioFiles[res.tapIndex]
          uni.showLoading({ title: '上传中...' })
          upload({
            url: '/system/audioAnalysis/upload',
            filePath: selectedFile.path,
            name: 'file',
            formData: { customerId: customerId.value }
          }).then(uploadRes => {
            uni.hideLoading()
            if (uploadRes.code === 200) {
              uni.showToast({ title: '上传成功，AI分析中...', icon: 'success' })
              loadCallRecords()
              // 启动轮询检查识别状态
              startPollingCallRecords(uploadRes.data?.id)
            }
          }).catch(() => {
            uni.hideLoading()
            uni.showToast({ title: '上传失败', icon: 'none' })
          })
        }
      })
    } catch (e) {
      uni.hideLoading()
      uni.showToast({ title: '错误: ' + e.message, icon: 'none' })
    }
  }, () => {
    uni.showToast({ title: '需要存储权限', icon: 'none' })
  })
  // #endif
  // #ifdef H5 || MP-WEIXIN
  uni.chooseMessageFile({
    count: 1,
    type: 'file',
    extension: ['.m4a', '.mp3', '.wav'],
    success: async (res) => {
      uni.showLoading({ title: '上传中...' })
      try {
        const uploadRes = await upload({
          url: '/system/audioAnalysis/upload',
          filePath: res.tempFiles[0].path,
          name: 'file',
          formData: { customerId: customerId.value }
        })
        uni.hideLoading()
        if (uploadRes.code === 200) {
          uni.showToast({ title: '上传成功，AI分析中...', icon: 'success' })
          loadCallRecords()
          // 启动轮询检查识别状态
          startPollingCallRecords(uploadRes.data?.id)
        }
      } catch (error) {
        uni.hideLoading()
        uni.showToast({ title: '上传失败', icon: 'none' })
      }
    }
  })
  // #endif
}

const editCallContent = (callRecord) => {
  uni.showModal({
    title: '编辑通话内容',
    editable: true,
    placeholderText: '请输入通话内容概括',
    content: callRecord.callContent || '',
    success: async (res) => {
      if (res.confirm && res.content) {
        try {
          const updateRes = await updateCall({
            id: callRecord.id,
            customerId: customerId.value,
            callContent: res.content
          })
          if (updateRes.code === 200) {
            // 触发AI分析
            const analyzeRes = await analyzeCall(callRecord.id)
            if (analyzeRes.code === 200 && analyzeRes.data.aiAnalysis) {
              callAiMap.value[callRecord.id] = JSON.parse(analyzeRes.data.aiAnalysis)
            }
            loadCallRecords()
            uni.showToast({ title: '更新成功', icon: 'success' })
          }
        } catch (error) {
          uni.showToast({ title: '更新失败', icon: 'none' })
        }
      }
    }
  })
}

const editCallRecord = (callRecord) => {
  editCallContent(callRecord)
}

const deleteCallRecord = (recordId) => {
  uni.showModal({
    title: '确认删除',
    content: '确定要删除这条通话记录吗？',
    success: async (res) => {
      if (res.confirm) {
        try {
          const delRes = await delCallRecord(recordId)
          if (delRes.code === 200) {
            uni.showToast({ title: '删除成功', icon: 'success' })
            loadCallRecords()
          }
        } catch (error) {
          uni.showToast({ title: '删除失败', icon: 'none' })
        }
      }
    }
  })
}

const saveToFollow = async (callRecord) => {
  if (!callRecord.callContent) {
    uni.showToast({ title: '请先补充通话内容', icon: 'none' })
    return
  }

  try {
    const res = await addFollow({
      customerId: customerId.value,
      followType: 1,
      followContent: callRecord.callContent,
      followTime: callRecord.callTime
    })
    if (res.code === 200) {
      uni.showToast({ title: '已保存到跟进记录', icon: 'success' })
      loadFollows()
    }
  } catch (error) {
    uni.showToast({ title: '保存失败', icon: 'none' })
  }
}

const loadLevelHistory = async () => {
  if (!customerId.value) return
  try {
    const res = await getLevelHistory(customerId.value)
    if (res.code === 200) {
      const allHistory = res.data || []
      const llmHistory = allHistory.filter(h => h.fromLlm === true || h.fromLlm === 1)
      const sourceHistory = llmHistory.length > 0 ? llmHistory : allHistory

      if (sourceHistory.length === 0) {
        levelHistory.value = []
        return
      }

      // 保留最新记录 + 等级变化的历史节点
      const filtered = [sourceHistory[0]] // 最新记录
      for (let i = 1; i < sourceHistory.length; i++) {
        if (sourceHistory[i].aiLevel !== sourceHistory[i - 1].aiLevel) {
          filtered.push(sourceHistory[i]) // 等级变化节点
        }
      }

      levelHistory.value = filtered
    }
  } catch (error) {}
}

const getLevelFactors = () => {
  if (!aiAnalysis.value || !aiAnalysis.value.levelFactors) return []
  try { return JSON.parse(aiAnalysis.value.levelFactors) } catch { return [] }
}

const calcDuration = (item, index) => {
  const start = new Date(item.analyzedAt)
  const list = levelHistory.value
  const end = index < list.length - 1 ? new Date(list[index + 1].analyzedAt) : new Date()
  const days = Math.max(1, Math.round((end - start) / (1000 * 60 * 60 * 24)))
  return days + '天'
}

const formatPeriod = (item, index) => {
  const start = new Date(item.analyzedAt)
  const list = levelHistory.value
  const end = index < list.length - 1 ? new Date(list[index + 1].analyzedAt) : null
  const fmt = (d) => d.getFullYear() + '.' + String(d.getMonth() + 1).padStart(2, '0')
  return fmt(start) + ' - ' + (end ? fmt(end) : '至今')
}

const getCurrentLevelDuration = () => {
  if (!levelHistory.value || levelHistory.value.length === 0) {
    return aiAnalysis.value?.levelReason || '综合评估'
  }
  const latest = levelHistory.value[0]
  const days = latest.daysInLevel || 0
  return `当前${latest.aiLevel}级已持续${days}天`
}

const loadFollowAi = async () => {
  if (!customerId.value) return
  followAiLoading.value = true
  try {
    const res = await getFollowAiList(customerId.value)
    if (res.code === 200 && res.data) {
      const map = {}
      res.data.forEach(item => { map[item.followId] = item })
      followAiMap.value = map
    }
  } catch (error) {}
  finally {
    followAiLoading.value = false
  }
}

const getFollowAnalysis = (followId) => {
  const raw = followAiMap.value[followId]
  if (!raw) return null

  // 解析 JSON 字符串字段
  const parsed = { ...raw }
  if (typeof raw.key_info === 'string') {
    try { parsed.key_info = JSON.parse(raw.key_info) } catch (e) { parsed.key_info = [] }
  }
  if (typeof raw.next_action === 'string') {
    try { parsed.next_action = JSON.parse(raw.next_action) } catch (e) { parsed.next_action = null }
  }
  return parsed
}

const getScoreLabel = (score) => {
  if (score >= 80) return '高'
  if (score >= 60) return '中高'
  if (score >= 40) return '中'
  return '低'
}

const getEmotionEmoji = (emotion) => {
  if (emotion === '积极') return '😊'
  if (emotion === '消极') return '😟'
  return '😐'
}

const getPriorityText = (priority) => {
  if (priority === 'high') return '高'
  if (priority === 'medium') return '中'
  return '低'
}

const getRiskClass = (level) => {
  if (level === 'high') return 'danger'
  if (level === 'medium') return 'warning'
  return 'safe'
}

const getRiskText = (level) => {
  if (level === 'high') return '高'
  if (level === 'medium') return '中'
  return '低'
}

const getLevelClass = (level) => {
  return (level || 'c').toLowerCase()
}

const getAvatarText = (name) => {
  if (!name) return '客'
  return name.charAt(0)
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return dateStr.substring(0, 10)
}

const getFollowTypeText = (type) => {
  const map = { 1: '电话沟通', 2: '微信联络', 3: '邮件往来', 4: '现场拜访', 'CALL': '电话沟通', 'VISIT': '现场拜访', 'EMAIL': '邮件联系', 'MEETING': '业务会议' }
  return map[type] || type || '其他跟进'
}

const callPhone = () => {
  if (customer.value.contactPhone) {
    uni.makePhoneCall({
      phoneNumber: customer.value.contactPhone,
      success: async () => {
        try {
          const res = await addCall({
            customerId: customerId.value,
            callType: 1,
            callTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
            callDuration: 0,
            callContent: ''
          })
          if (res.code === 200) {
            loadCallRecords()
            activeTab.value = 'calls'
          }
        } catch (error) {}
      }
    })
  } else {
    uni.showToast({ title: '暂无联系电话', icon: 'none' })
  }
}

const goAddFollow = () => { uni.navigateTo({ url: '/pages/customer/follow-add?customerId=' + customerId.value }) }
const goEditFollow = (item) => { uni.navigateTo({ url: '/pages/customer/follow-add?customerId=' + customerId.value + '&id=' + item.id }) }
const handleDelFollow = (item) => {
  uni.showModal({
    title: '删除跟进记录', content: '确定要删除这条跟进记录吗？不可恢复。', confirmColor: '#DC2626',
    success: async (res) => {
      if (res.confirm) {
        try {
          const result = await delFollow(item.id)
          if (result.code === 200) {
            uni.showToast({ title: '删除成功', icon: 'success' })
            loadFollows()
          } else { uni.showToast({ title: result.msg || '删除失败', icon: 'none' }) }
        } catch (e) { uni.showToast({ title: '删除失败', icon: 'none' }) }
      }
    }
  })
}
const goEdit = () => { uni.navigateTo({ url: '/pages/customer/customer-add?id=' + customerId.value }) }

const handleTransfer = () => {
  uni.showModal({
    title: '转移客户', content: '确定要转移该客户给其他负责人吗？',
    success: async (res) => {
      if (res.confirm) {
        await transferCustomer(customerId.value, '', '')
        uni.showToast({ title: '转移成功', icon: 'success' }); setTimeout(() => { uni.navigateBack() }, 1000)
      }
    }
  })
}

const handleRelease = () => {
  uni.showModal({
    title: '释放客户', content: '确定要将该客户释放到公海吗？',
    success: async (res) => {
      if (res.confirm) {
        await releaseCustomer(customerId.value)
        uni.showToast({ title: '释放成功', icon: 'success' }); setTimeout(() => { uni.navigateBack() }, 1000)
      }
    }
  })
}

const handleDelete = () => {
  uni.showModal({
    title: '删除警告', content: '确定要删除此客户及所有记录吗？不可恢复。', confirmColor: '#DC2626',
    success: async (res) => {
      if (res.confirm) {
        await delCustomer(customerId.value)
        uni.showToast({ title: '删除成功' }); setTimeout(() => { uni.navigateBack() }, 1000)
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.container { min-height: 100vh; background: var(--bg-base); padding-bottom: 60rpx; position: relative; overflow: hidden; }

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -15vw;
  width: 80vw; height: 80vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.35); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

/* 头部 Header */
.header-card {
  position: relative; z-index: 1;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  padding: 40rpx; border-bottom-left-radius: 48rpx; border-bottom-right-radius: 48rpx;
  box-shadow: 0 12rpx 36rpx rgba(191,162,219,0.1); margin-bottom: 32rpx; border-bottom: 1px solid rgba(255,255,255,0.8);
  
  .header-main {
    display: flex; align-items: center; gap: 32rpx; margin-bottom: 40rpx;
    .avatar { width: 100rpx; height: 100rpx; border-radius: 50%; background: var(--bg-inset); color: var(--text-title); font-size: 40rpx; font-weight: 700; display: flex; align-items: center; justify-content: center; }
    .header-info { flex: 1; 
      .title { font-size: 40rpx; font-weight: 700; color: var(--text-title); margin-bottom: 12rpx; line-height: 1.3; }
      .sub-info { font-size: 28rpx; color: var(--text-label); display: flex; align-items: center; 
        .dot { margin: 0 16rpx; color: var(--text-disabled); }
      }
    }
  }

  .action-row {
    display: flex; gap: 24rpx;
    .action-btn { flex: 1; height: 88rpx; line-height: 88rpx; border-radius: 44rpx; font-size: 32rpx; font-weight: 700; display: flex; align-items: center; justify-content: center; margin: 0; &::after { display: none; } transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); &:active { transform: scale(0.96); box-shadow: none; } }
    .outline { background: rgba(255,255,255,0.6); color: var(--text-title); border: 1px solid rgba(255,255,255,0.8); box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.02); }
    .solid { background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4); border: 1px solid rgba(255,255,255,0.5); }
  }
}

/* 分段选择 Segment */
.segment-wrap { padding: 0 40rpx; margin-bottom: 32rpx; position: relative; z-index: 1; }
.segment-control { display: flex; background: rgba(255,255,255,0.4); backdrop-filter: blur(12px); border-radius: 20rpx; padding: 6rpx; border: 1px solid rgba(255,255,255,0.6); }
.segment-item { flex: 1; text-align: center; padding: 14rpx 0; font-size: 28rpx; font-weight: 600; color: var(--text-secondary); border-radius: 16rpx; transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
  &.active { background: rgba(255,255,255,0.8); color: var(--brand); font-weight: 800; box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.2); transform: scale(1.02); }
}

.tab-content { padding: 0 32rpx; animation: fadeIn 0.3s ease; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(10rpx); } to { opacity: 1; transform: translateY(0); } }

/* 通用卡片块 */
.card-block {
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px); border: 1px solid rgba(255,255,255,0.8);
  border-radius: 32rpx; padding: 40rpx; margin-bottom: 24rpx; box-shadow: var(--shadow-sm); position: relative; z-index: 2;
  .block-title { display: flex; align-items: center; font-size: 32rpx; font-weight: 800; color: var(--text-title); margin-bottom: 32rpx; 
    .v-line { width: 8rpx; height: 32rpx; background: linear-gradient(180deg, var(--brand), var(--brand-light)); border-radius: 6rpx; margin-right: 16rpx; }
    .icon { margin-right: 16rpx; font-size: 36rpx; }
  }
  .info-list { display: flex; flex-direction: column; gap: 24rpx;
    .info-row { display: flex; justify-content: space-between; font-size: 28rpx; line-height: 1.5;
      .label { color: var(--text-label); width: 160rpx; flex-shrink: 0; }
      .value { color: var(--text-title); font-weight: 500; text-align: right; flex: 1; word-break: break-all; }
      &.full { flex-direction: column; gap: 12rpx;
        .label { width: auto; }
        .value { text-align: left; line-height: 1.6; }
      }
    }
  }
}

/* 时间轴 */
.empty-state { text-align: center; color: var(--text-muted); padding: 100rpx 0; font-size: 28rpx; }
.timeline-container { padding-left: 20rpx; }
.timeline-item { position: relative; padding-left: 48rpx; padding-bottom: 48rpx;
  &::before { content: ''; position: absolute; left: 14rpx; top: 32rpx; bottom: -8rpx; width: 2rpx; background: var(--border); }
  &:last-child::before { display: none; }
  .timeline-dot { position: absolute; left: 0; top: 12rpx; width: 24rpx; height: 24rpx; border-radius: 50%; border: 6rpx solid var(--brand); background: #fff; z-index: 2; box-shadow: 0 0 10rpx rgba(191,162,219,0.5); }
  .timeline-content {
    background: rgba(255,255,255,0.7); backdrop-filter: blur(12px); border-radius: 32rpx; padding: 32rpx; border: 1px solid rgba(255,255,255,0.8); box-shadow: var(--shadow-sm); transition: transform 0.3s;
    &:active { transform: scale(0.98); }
    .tl-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16rpx;
      .tl-title { font-size: 30rpx; font-weight: 700; color: var(--indigo); }
      .tl-time { font-size: 24rpx; color: var(--text-muted); }
    }
    .tl-body { font-size: 28rpx; color: var(--text-body); line-height: 1.6; margin-bottom: 24rpx; }
    .tl-footer { font-size: 24rpx; color: var(--text-label); }
    .tl-actions { display: flex; gap: 32rpx; margin-top: 16rpx; padding-top: 16rpx; border-top: 2rpx solid var(--border-light);
      .tl-act-btn { font-size: 24rpx; font-weight: 600; padding: 6rpx 0;
        &.edit { color: var(--brand); }
        &.delete { color: var(--error); }
        &:active { opacity: 0.6; }
      }
    }
  }
}

/* Icon Design (Replacing Emojis) */
.sparkle-icon {
  width: 32rpx; height: 32rpx; margin-right: 12rpx; display: inline-block;
  background: radial-gradient(circle at center, #fff 0%, var(--brand) 40%, transparent 100%);
  border-radius: 50%; box-shadow: 0 0 12rpx var(--brand);
  position: relative;
  &::after { content: ''; position: absolute; top: -10%; left: 45%; width: 10%; height: 120%; background: #fff; transform: rotate(45deg); border-radius: 50%; }
  &::before { content: ''; position: absolute; top: -10%; left: 45%; width: 10%; height: 120%; background: #fff; transform: rotate(-45deg); border-radius: 50%; }
}

.bulb-icon {
  width: 32rpx; height: 32rpx; margin-right: 12rpx; display: inline-block;
  background: var(--warning); border-radius: 50% 50% 20% 20%;
  position: relative; box-shadow: 0 0 16rpx rgba(245,158,11,0.6);
  &::after { content: ''; position: absolute; bottom: -8rpx; left: 20%; width: 60%; height: 12rpx; background: #D97706; border-radius: 4rpx; }
}

.sentiment-tag {
  display: inline-flex; align-items: center; justify-content: center;
  padding: 4rpx 16rpx; border-radius: 12rpx;
  background: linear-gradient(135deg, rgba(191,162,219,0.2), rgba(191,162,219,0.05));
  border: 1px solid rgba(191,162,219,0.4);
  color: var(--brand); font-size: 24rpx; font-weight: 800;
}

/* AI智能卡片 */
.ai-mini-card {
  margin-top: 32rpx; background: rgba(255,255,255,0.6); backdrop-filter: blur(12px); border-radius: 28rpx; padding: 32rpx; border: 1px solid rgba(191,162,219,0.4); box-shadow: inset 0 2rpx 12rpx rgba(255,255,255,0.7), 0 8rpx 24rpx rgba(191,162,219,0.1);
  .ai-header { font-size: 28rpx; font-weight: 900; color: var(--brand); margin-bottom: 24rpx; display: flex; align-items: center; }
  .ai-score { display: flex; justify-content: space-between; font-size: 24rpx; margin-bottom: 12rpx; .score-label{color:var(--text-secondary); font-weight:700;} .score-val{font-weight:900; color:var(--brand);} }
  .ai-progress { height: 16rpx; background: rgba(191,162,219,0.15); border-radius: 8rpx; overflow: hidden; margin-bottom: 28rpx; box-shadow: inset 0 2rpx 4rpx rgba(0,0,0,0.05); .ai-bar { height: 100%; background: linear-gradient(90deg, var(--brand), var(--brand-light)); border-radius: 8rpx; } }

  /* 阶段 + 情绪 行 */
  .ai-meta-row { display: flex; border-top: 1px dashed rgba(191,162,219,0.3); padding-top: 24rpx; margin-bottom: 28rpx; gap: 24rpx;
    .ai-meta-item { flex: 1; display: flex; flex-direction: column; gap: 8rpx; align-items: flex-start;
      .meta-label { font-size: 22rpx; color: var(--text-secondary); font-weight: 700; }
      .meta-value { font-size: 26rpx; font-weight: 800; color: var(--text-title); display: flex; align-items: center; }
    }
  }

  /* 关键信息 */
  .ai-keyinfo { margin-bottom: 28rpx;
    .keyinfo-title { font-size: 24rpx; font-weight: 800; color: var(--text-title); margin-bottom: 16rpx; }
    .keyinfo-tags { display: flex; flex-direction: column; gap: 12rpx;
      .keyinfo-tag { font-size: 24rpx; padding: 12rpx 20rpx; background: rgba(255,255,255,0.5); border-radius: 16rpx; border: 1px solid rgba(191,162,219,0.3); color: var(--text-body); font-weight: 600; line-height: 1.4; display: block; }
    }
  }

  /* 下一步行动 */
  .ai-next { margin-bottom: 28rpx; background: rgba(255,255,255,0.7); padding: 24rpx; border-radius: 20rpx; border: 1px solid rgba(245,158,11,0.2); box-shadow: inset 0 2rpx 8rpx rgba(255,255,255,0.8);
    .next-title { font-size: 26rpx; font-weight: 800; color: #D97706; margin-bottom: 12rpx; display: flex; align-items: center; }
    .next-desc { font-size: 26rpx; color: var(--text-title); font-weight: 700; line-height: 1.6; margin-bottom: 12rpx; }
    .next-priority { font-size: 22rpx; color: var(--text-secondary); font-weight: 600; display: flex; align-items: center;
      .priority-dot { margin: 0 8rpx 0 12rpx; font-size: 20rpx; &.high{color: #DC2626;} &.medium{color: #F59E0B;} &.low{color: #10B981;} }
    }
  }

  /* AI建议 */
  .ai-follow-suggest { background: linear-gradient(135deg, rgba(255,255,255,0.7), rgba(255,255,255,0.3)); padding: 20rpx 24rpx; border-radius: 20rpx; border: 1px solid rgba(191,162,219,0.3); font-size: 26rpx; line-height: 1.6;
    .suggest-label { font-weight: 800; color: var(--brand); display: block; margin-bottom: 8rpx; }
    .suggest-text { color: var(--text-title); font-weight: 600; }
  }

  .ai-tags { display: flex; flex-wrap: wrap; gap: 12rpx; margin-bottom: 24rpx;
    .ai-tag { padding: 6rpx 20rpx; background: rgba(255,255,255,0.5); border: 1px solid rgba(191,162,219,0.4); border-radius: 16rpx; font-size: 24rpx; color: var(--text-title); font-weight: 700; box-shadow: 0 2rpx 8rpx rgba(191,162,219,0.1); }
  }
}

/* AI 加载状态 */
.ai-loading { text-align: center; padding: 120rpx 0;
  .loading-spinner { width: 60rpx; height: 60rpx; margin: 0 auto 24rpx; border: 4rpx solid var(--border); border-top-color: var(--brand); border-radius: 50%; animation: spin 0.8s linear infinite; }
  .loading-text { font-size: 28rpx; color: var(--text-muted); }
}
@keyframes spin { to { transform: rotate(360deg); } }

/* AI分析顶部操作栏 */
.analysis-header { display: flex; justify-content: space-between; align-items: center; padding: 24rpx 32rpx; background: rgba(255,255,255,0.7); backdrop-filter: blur(12px); border-radius: 24rpx; border: 1px solid rgba(255,255,255,0.8); box-shadow: var(--shadow-sm); margin-bottom: 24rpx; position: relative; z-index: 2;
  .header-left { display: flex; align-items: center; gap: 16rpx;
    .analysis-title { font-size: 32rpx; font-weight: 800; color: var(--text-title); }
    .analysis-source { font-size: 22rpx; padding: 4rpx 12rpx; background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; border-radius: 8rpx; font-weight: 700; }
    .analysis-source.rule { background: rgba(148,163,184,0.3); color: var(--text-secondary); }
  }
  .reanalyze-btn-top { padding: 12rpx 24rpx; background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; border-radius: 12rpx; font-size: 26rpx; font-weight: 700; border: none; box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.3); &::after { display: none; } &:disabled { opacity: 0.6; } &:active { transform: scale(0.96); } }
}

/* 过期提示横幅 */
.stale-banner { display: flex; justify-content: space-between; align-items: center; margin: 0 32rpx 24rpx; padding: 20rpx 24rpx; background: #FEF3C7; border-radius: 16rpx; border: 2rpx solid #FDE68A;
  .stale-text { font-size: 24rpx; color: #92400E; }
  .stale-link { font-size: 24rpx; color: var(--brand); font-weight: 700; }
}

/* 评分大数字 */
.score-hero { display: flex; align-items: center; justify-content: center; flex-direction: column; padding: 40rpx 0; margin-bottom: 16rpx; position: relative;
  &::before { content: ''; position: absolute; width: 200rpx; height: 200rpx; background: radial-gradient(circle, rgba(191,162,219,0.2) 0%, transparent 70%); border-radius: 50%; z-index: 0; }
  .score-num { font-size: 100rpx; font-weight: 900; color: transparent; background: linear-gradient(135deg, var(--brand), var(--text-title)); -webkit-background-clip: text; background-clip: text; line-height: 1.1; z-index: 1; }
  .score-meta { display: flex; flex-direction: column; align-items: center; gap: 12rpx; z-index: 1; margin-top: 16rpx;
    .score-desc { font-size: 26rpx; color: var(--text-secondary); font-weight: 600; display: block; }
  }
}
.ai-progress.lg { height: 16rpx; margin-bottom: 28rpx; }

/* 等级徽章 */
.level-badge { display: inline-block; padding: 4rpx 20rpx; border-radius: 12rpx; font-size: 26rpx; font-weight: 700;
  &.a { background: #FEE2E2; color: #DC2626; }
  &.b { background: #FEF3C7; color: #D97706; }
  &.c { background: #DBEAFE; color: #2563EB; }
  &.d { background: var(--bg-inset); color: var(--text-label); }
}

/* AI来源标签 */
.ai-source { margin-left: auto; font-size: 22rpx; font-weight: 600; padding: 4rpx 16rpx; border-radius: 10rpx; background: #DBEAFE; color: #2563EB; &.rule { background: var(--bg-inset); color: var(--text-label); } }

/* ===== 等级变化轨迹 ===== */
.level-timeline-box { padding: 8rpx 0; }
.level-tl-item { display: flex; align-items: center; gap: 16rpx; margin-bottom: 20rpx;
  .level-tl-badge { width: 80rpx; height: 52rpx; border-radius: 12rpx; display: flex; align-items: center; justify-content: center; font-size: 26rpx; font-weight: 700; flex-shrink: 0;
    &.a { background: #FEE2E2; color: #DC2626; }
    &.b { background: #FEF3C7; color: #D97706; }
    &.c { background: #DBEAFE; color: #2563EB; }
    &.d { background: var(--bg-inset); color: var(--text-label); }
  }
  .level-tl-bar { flex: 1; height: 10rpx; background: var(--bg-inset); border-radius: 5rpx; overflow: hidden;
    .level-tl-fill { height: 100%; background: var(--brand); border-radius: 5rpx; }
  }
  .level-tl-score { font-size: 22rpx; font-weight: 600; color: var(--text-title); flex-shrink: 0; width: 72rpx; text-align: right; }
  .level-tl-dur { font-size: 22rpx; color: var(--text-muted); flex-shrink: 0; width: 80rpx; text-align: right; font-family: monospace; }
}
.level-tl-period { font-size: 22rpx; color: var(--text-muted); margin-left: 96rpx; margin-bottom: 16rpx; }

/* ===== 变化原因因子 ===== */
.factor-list { display: flex; flex-direction: column; gap: 20rpx; }
.factor-item { display: flex; align-items: center; justify-content: space-between;
  .factor-left { display: flex; align-items: center; gap: 12rpx; }
  .factor-dot { width: 12rpx; height: 12rpx; border-radius: 50%; background: var(--brand); &.down { background: #DC2626; } &.up { background: #059669; } }
  .factor-name { font-size: 26rpx; color: var(--text-body); }
  .factor-impact { font-size: 26rpx; font-weight: 700; color: var(--text-title); font-family: monospace; &.down { color: #DC2626; } &.up { color: #059669; } }
}

/* 风险文案 */
.risk-reason { font-size: 24rpx; color: var(--text-secondary); margin-top: 12rpx; line-height: 1.5; }
.risk-badge { display: inline-block; padding: 12rpx 24rpx; border-radius: 16rpx; font-size: 26rpx; font-weight: 600;
  &.danger { background: rgba(239,68,68,0.1); color: #DC2626; }
  &.warning { background: rgba(245,158,11,0.1); color: #D97706; }
  &.safe { background: rgba(16,185,129,0.1); color: #059669; }
}

/* 重新分析按钮 */
.reanalyze-row-wrap { padding: 24rpx 0 40rpx; text-align: center; }
.reanalyze-btn { display: inline-block; background: var(--bg-card); color: var(--brand); font-size: 28rpx; font-weight: 600; padding: 16rpx 48rpx; border-radius: 40rpx; border: 2rpx solid var(--border); &::after { display: none; } &:active { transform: scale(0.96); } &[disabled] { opacity: 0.5; } }

/* 空状态的分析按钮 */
.empty-state .action-btn.solid.small { margin-top: 32rpx; display: inline-block; padding: 16rpx 48rpx; border-radius: 40rpx; background: var(--brand); color: var(--text-inverse); font-size: 28rpx; font-weight: 600; &::after { display: none; } }

/* AI建议框 */
.ai-suggest-box {
  background: linear-gradient(135deg, rgba(255,255,255,0.7), rgba(255,255,255,0.3));
  border-radius: 24rpx;
  padding: 32rpx;
  font-size: 28rpx;
  color: var(--text-title);
  font-weight: 600;
  line-height: 1.7;
  border: 1px solid rgba(191,162,219,0.3);
  box-shadow: inset 0 4rpx 16rpx rgba(255,255,255,0.6);
  max-height: 140rpx;
  overflow: hidden;
  position: relative;
  &.expanded { max-height: none; }
  .suggest-content { display: block; }
}

/* 展开按钮 */
.expand-btn {
  text-align: center;
  padding: 16rpx 0;
  font-size: 24rpx;
  color: var(--brand);
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  .arrow { font-size: 20rpx; }
}

/* 当前等级持续天数 */
.level-duration {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 16rpx 24rpx;
  background: var(--bg-input);
  border-radius: 16rpx;
  margin-top: 16rpx;
  .duration-icon { font-size: 28rpx; }
  .duration-text { font-size: 24rpx; color: var(--text-secondary); }
  .duration-num { font-size: 28rpx; font-weight: 700; color: var(--brand); }
}

/* 产业链文字描述 */
.chain-text { font-size: 26rpx; color: var(--text-body); line-height: 1.6; padding: 16rpx 24rpx; background: var(--bg-input); border-radius: 16rpx; margin-bottom: 24rpx; }

/* 产业链结构 */
.chain-box { display: flex; flex-direction: column; align-items: center; padding: 20rpx 0;
  .chain-node { width: 100%; padding: 24rpx; border-radius: 20rpx; text-align: center; font-size: 28rpx; font-weight: 600; background: var(--bg-input); border: 2rpx solid var(--border); color: var(--text-secondary); }
  .chain-node.current { background: #F5F3FF; border: 2rpx solid var(--purple); color: var(--indigo); padding: 32rpx; box-shadow: 0 8rpx 20rpx rgba(139,92,246,0.1); .c-name { font-size: 32rpx; margin-bottom: 8rpx; } .c-desc { font-size: 24rpx; font-weight: 400; opacity: 0.8; } }
  .chain-node.sub { margin: 0 40rpx; width: unset; padding: 16rpx 40rpx; border-radius: 40rpx; font-size: 26rpx; }
  .chain-arrow { font-size: 32rpx; color: var(--text-disabled); margin: 16rpx 0; }
}

/* 通话记录 */
.upload-section { padding: 0 32rpx 32rpx; position: relative; z-index: 2; }
.upload-btn { 
  width: 100%; height: 112rpx;
  background: rgba(255,255,255,0.5); backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
  border: 1px dashed rgba(191,162,219,0.8); 
  color: var(--brand); border-radius: 36rpx; font-size: 30rpx; font-weight: 800; 
  display: flex; align-items: center; justify-content: center; gap: 16rpx; 
  box-shadow: 0 8rpx 24rpx rgba(191,162,219,0.1); 
  transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1); 
  &::after { display: none; }
  &:active { transform: scale(0.96); box-shadow: 0 4rpx 12rpx rgba(191,162,219,0.05); background: rgba(191,162,219,0.1); }
}
.upload-icon { font-size: 38rpx; }

.call-timeline { display: flex; flex-direction: column; gap: 32rpx; }
.call-record-item { margin-bottom: 32rpx; }

.call-info-card { background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); border-radius: 28px; padding: 32rpx; border: 1px solid rgba(255,255,255,0.8); box-shadow: var(--shadow-sm); margin-bottom: 24rpx; position: relative; z-index: 2; transition: all 0.3s;
  &:active { transform: scale(0.98); }
  .call-meta { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24rpx;
    .call-actions { display: flex; gap: 16rpx;
      .action-btn { font-size: 24rpx; color: var(--brand); padding: 8rpx 16rpx; background: rgba(255,255,255,0.6); border: 1px solid rgba(191,162,219,0.3); border-radius: 12rpx; font-weight: 700; transition: transform 0.2s; &:active { transform: scale(0.9); } &.delete { color: var(--error); border-color: rgba(220,38,38,0.2); } }
    }
  }
  .call-type-badge { display: flex; align-items: center; gap: 12rpx; padding: 8rpx 20rpx; background: rgba(255,255,255,0.6); border-radius: 16rpx; font-size: 26rpx; font-weight: 700; color: var(--text-title);
    .type-icon { font-size: 28rpx; }
  }
  .call-time { font-size: 24rpx; color: var(--text-secondary); font-weight: 600; }
  .call-duration { font-size: 24rpx; color: var(--text-muted); margin-left: 16rpx; }

  .call-content-box { margin-bottom: 24rpx;
    .content-label { display: block; font-size: 26rpx; font-weight: 800; color: var(--text-title); margin-bottom: 12rpx; }
    .content-text { display: block; font-size: 28rpx; color: var(--text-title); font-weight: 600; line-height: 1.7; padding: 24rpx; background: rgba(255,255,255,0.4); border-radius: 24rpx; border: 1px solid rgba(191,162,219,0.3); box-shadow: inset 0 2rpx 8rpx rgba(255,255,255,0.5); }
  }

  .call-actions { display: flex; gap: 24rpx; padding-top: 16rpx; border-top: 1px dashed rgba(191,162,219,0.3);
    .call-act-btn { flex: 1; height: 80rpx; border-radius: 24rpx; font-size: 28rpx; font-weight: 700; display: flex; align-items: center; justify-content: center; border: none; &::after { display: none; } transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); &:active { transform: scale(0.94); }
      &.edit { background: rgba(255,255,255,0.6); color: var(--brand); border: 1px solid rgba(191,162,219,0.3); }
      &.save { background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; box-shadow: 0 6rpx 20rpx rgba(191,162,219,0.3); }
    }
  }
}

/* 底部操作网格 */
.bottom-actions { padding: 40rpx 32rpx; margin-top: 20rpx; position: relative; z-index: 2; }
.grid-actions { display: grid; grid-template-columns: 1fr 1fr; gap: 24rpx;
  .grid-btn { background: rgba(255,255,255,0.7); backdrop-filter: blur(12px); font-size: 28rpx; font-weight: 800; color: var(--text-title); height: 100rpx; display: flex; align-items: center; justify-content: center; border-radius: 28rpx; box-shadow: 0 4rpx 16rpx rgba(191,162,219,0.1); border: 1px solid rgba(255,255,255,0.8); &::after { display: none; } transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1); &:active { transform: scale(0.95); box-shadow: none; } &.danger { color: var(--error); border-color: rgba(220,38,38,0.2); background: rgba(255,255,255,0.8); } }
}

/* ===== 暗色模式覆盖 ===== */
.dark-mode {
  .header-card, .card-block, .timeline-content, .call-info-card, .ai-mini-card, .analysis-header, .stale-banner, .level-timeline-box, .factor-list {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    box-shadow: 0 12rpx 36rpx rgba(0,0,0,0.3);
  }

  .action-btn.outline {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
  }

  .segment-control {
    background: rgba(30,41,59,0.5);
  }

  .upload-btn, .grid-btn, .reanalyze-btn-top {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
    &:active { background: rgba(30,41,59,0.8); }
  }

  .content-text, .chain-text, .ai-suggest-box, .suggest-box {
    background: rgba(30,41,59,0.5);
    border-color: rgba(255,255,255,0.1);
  }

  .chain-node {
    background: rgba(30,41,59,0.5);
    border-color: rgba(255,255,255,0.1);
    &.current {
      background: rgba(139,92,246,0.2);
      border-color: var(--purple);
    }
  }

  .call-type-badge, .risk-badge {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
  }
}
</style>
