<template>
  <view class="agent-screen" :class="{ 'dark-mode': themeStore.isDark, 'theme-transitioning': themeStore.isTransitioning }">
    <view class="ambient-blob blob-a"></view>
    <view class="ambient-blob blob-b"></view>

    <view class="app-bar">
      <view :style="{ height: statusBarHeight + 'px' }"></view>
      <view class="app-bar-inner">
        <view class="icon-btn" @click="openDrawer">
          <text class="hamburger">☰</text>
        </view>
        <view class="title-wrap">
          <text class="app-title">起初小云</text>
          <text class="app-subtitle">{{ activeConversationTitle }}</text>
        </view>
        <view class="status-dot-btn" :class="{ disabled: !agentAvailable }" @click="loadAgent(true)">
          <view class="status-dot"></view>
        </view>
      </view>
    </view>

    <scroll-view scroll-y class="content-scroll" :scroll-into-view="scrollTarget" scroll-with-animation>
      <view class="content-inner">
        <view v-if="!agentAvailable" class="notice-card">
          <text class="notice-title">{{ statusMessage }}</text>
          <text class="notice-desc">当前账号暂时无法使用起初小云，客户、跟进和消息功能不受影响。</text>
        </view>

        <view v-if="isWelcomeMode" class="welcome-panel">
          <text class="welcome-kicker">{{ greetingName }}，你好</text>
          <text class="welcome-title">今天需要我帮你推进哪些客户？</text>
          <view class="capability-grid">
            <view v-for="item in capabilityPrompts" :key="item.title" class="capability-chip" @click="sendQuickPrompt(item.prompt)">
              <text class="cap-icon">{{ item.icon }}</text>
              <text class="cap-title">{{ item.title }}</text>
            </view>
          </view>
        </view>

        <view v-if="selectedCustomer" class="active-context-strip">
          <view class="active-context-main">
            <text class="active-context-label">当前客户</text>
            <text class="active-context-name">{{ selectedCustomer.customerName || '未命名客户' }}</text>
          </view>
          <view class="active-context-actions">
            <view class="context-action" @click="clearCustomerContext">移除</view>
            <view class="context-action" @click="openAudioSheet">
              {{ selectedAudioRecord ? '已选通话' : '选通话' }}
            </view>
            <view class="context-action primary" @click="draftForCustomer(selectedCustomer)">
              {{ selectedAudioRecord ? '通话草稿' : '生成草稿' }}
            </view>
          </view>
        </view>

        <view class="priority-strip" :class="{ expanded: priorityExpanded }">
          <view class="strip-head" @click="priorityExpanded = !priorityExpanded">
            <view class="strip-left">
              <text class="strip-title">今日优先</text>
              <text class="strip-count">{{ priorityRows.length || 0 }} 个客户</text>
            </view>
            <view class="strip-actions">
              <view class="mini-refresh" @click.stop="drawerAskIgnored">暂不跟进</view>
              <view class="mini-refresh" @click.stop="loadPriority(true)">{{ priorityLoading ? '...' : '刷新' }}</view>
              <text class="chevron">{{ priorityExpanded ? '收起' : '展开' }}</text>
            </view>
          </view>

          <scroll-view v-if="priorityRows.length" scroll-x class="priority-scroll">
            <view class="priority-list">
              <view
                v-for="item in visiblePriorityRows"
                :key="item.customerId"
                class="priority-pill"
                :class="{ active: selectedCustomerId === item.customerId }"
                @click="selectCustomer(item)"
              >
                <view class="pill-main">
                  <text class="pill-name">{{ item.customerName || '未命名客户' }}</text>
                  <text class="pill-meta">{{ formatPriorityLevel(item.priorityLevel) }} · {{ item.silentDays ?? '-' }}天</text>
                </view>
                <view class="pill-action" @click.stop="draftForCustomer(item)">草稿</view>
              </view>
            </view>
          </scroll-view>

          <view v-else class="priority-empty">
            <text>{{ priorityLoading ? '正在生成推荐...' : '暂无优先客户推荐' }}</text>
          </view>
        </view>

        <view class="chat-panel" v-if="messages.length">
          <view
            v-for="(msg, idx) in messages"
            :key="msg.id"
            :id="'msg-' + idx"
            class="message-row"
            :class="msg.role"
          >
            <view class="message-bubble" :class="{ streaming: msg.isStreaming }">
              <view v-if="msg.isStreaming && !msg.content" class="stream-status">
                <view class="stream-dot"></view>
                <text>{{ msg.streamStatusText || '正在连接起初小云...' }}</text>
              </view>
              <view v-if="msg.reasoningSteps && msg.reasoningSteps.length" class="reasoning-card" :class="{ complete: msg.reasoningComplete }">
                <view class="section-head">
                  <text class="section-title">分析过程</text>
                  <text class="section-subtitle">{{ msg.reasoningComplete ? '已完成' : '分析中' }}</text>
                </view>
                <view v-for="step in msg.reasoningSteps" :key="step.id || step.title" class="reasoning-step" :class="{ active: step.done === false }">
                  <view class="reasoning-dot"></view>
                  <view class="reasoning-main">
                    <text class="reasoning-title">{{ step.title || '分析步骤' }}</text>
                    <text class="reasoning-content">{{ step.content || step }}</text>
                  </view>
                </view>
              </view>
              <view v-if="formatMessageSegments(msg.content).length" class="message-text result-text">
                <view v-if="msg.role === 'assistant' && (msg.reasoningSteps && msg.reasoningSteps.length)" class="result-head">
                  <text class="section-title">分析结果</text>
                  <text v-if="msg.isStreaming" class="section-subtitle">生成中</text>
                </view>
                <view
                  v-for="(segment, segmentIndex) in formatMessageSegments(msg.content)"
                  :key="'segment-' + msg.id + '-' + segmentIndex"
                  class="message-segment"
                  :class="'segment-' + segment.type"
                >
                  <text v-if="segment.type !== 'divider'">{{ segment.text }}</text>
                </view>
              </view>
              <view v-if="hasTrustMetadata(msg)" class="trust-strip">
                <text v-if="msg.confidenceLevel" class="trust-chip strong">{{ formatConfidenceLevel(msg.confidenceLevel) }}</text>
                <text v-for="item in compactList(msg.evidenceFields, 3)" :key="'msg-evidence-' + item" class="trust-chip">依据：{{ formatEvidenceField(item) }}</text>
                <text v-for="item in compactList(msg.riskWarnings, 2)" :key="'msg-risk-' + item" class="trust-chip warn">风险：{{ item }}</text>
                <text v-for="item in compactList(msg.missingInfo, 2)" :key="'msg-missing-' + item" class="trust-chip muted">缺失：{{ item }}</text>
                <text v-for="item in compactList(msg.manualCheckItems, 2)" :key="'msg-check-' + item" class="trust-chip danger">确认：{{ item }}</text>
              </view>
              <view v-if="msg.toolName" class="tool-tag">已调用 {{ toolNameText(msg.toolName) }}</view>
              <view v-if="msg.toolName === 'recommendTodayPriority' && msg.toolResult && msg.toolResult.length" class="tool-card">
                <view class="section-head">
                  <text class="section-title">今日优先客户</text>
                  <text class="section-subtitle">共 {{ msg.toolResult.length }} 位</text>
                </view>
                <view v-for="item in msg.toolResult" :key="item.customerId || item.customerName" class="tool-priority-item">
                  <view class="tool-priority-top">
                    <view class="priority-rank" :class="'level-' + (item.priorityLevel || 'unknown')">{{ formatPriorityLevel(item.priorityLevel).slice(0, 1) }}</view>
                    <view class="tool-priority-main">
                      <text class="tool-priority-name">{{ item.customerName || '未命名客户' }}</text>
                      <text class="tool-priority-meta">推荐分 {{ item.priorityScore ?? item.aiScore ?? '-' }} · 沉默 {{ item.silentDays ?? '-' }} 天 · {{ formatCustomerStatus(item.customerStatus) }}</text>
                    </view>
                  </view>
                  <text v-if="item.conclusion" class="tool-desc">{{ item.conclusion }}</text>
                  <text class="tool-desc">{{ firstText(item.reasons, item.llmReason || item.nextAction || '暂无推荐原因') }}</text>
                  <view v-if="hasRecommendationHints(item)" class="trust-strip compact">
                    <text v-if="item.confidenceLevel" class="trust-chip strong">{{ formatConfidenceLevel(item.confidenceLevel) }}</text>
                    <text v-for="risk in compactList(item.risks, 2)" :key="'priority-risk-' + risk" class="trust-chip warn">风险：{{ risk }}</text>
                    <text v-for="evidence in compactList(item.evidenceFields, 2)" :key="'priority-evidence-' + evidence" class="trust-chip">依据：{{ formatEvidenceField(evidence) }}</text>
                    <text v-for="missing in compactList(item.missingInfo, 2)" :key="'priority-missing-' + missing" class="trust-chip muted">缺失：{{ missing }}</text>
                  </view>
                  <view class="tool-actions">
                    <view class="tool-btn" @click="selectCustomer(item)">设为上下文</view>
                    <view class="tool-btn primary" @click="draftForCustomer(item)">生成草稿</view>
                    <view class="tool-btn success" :class="{ disabled: isPriorityTodoCreated(item) }" @click="createPriorityTodo(item)">
                      {{ isPriorityTodoCreated(item) ? '已建待办' : '建待办' }}
                    </view>
                    <view class="tool-btn ghost" :class="{ disabled: isPriorityIgnored(item) }" @click="openIgnoreSheet(item)">
                      {{ isPriorityIgnored(item) ? '已暂不跟进' : '暂不跟进' }}
                    </view>
                  </view>
                </view>
              </view>
              <view v-if="msg.toolName === 'queryCustomerContext' && msg.toolResult" class="tool-card">
                <view class="section-head">
                  <view class="section-title-wrap">
                    <text class="section-title">客户上下文</text>
                    <text class="section-subtitle">用于本轮跟进判断</text>
                  </view>
                  <view
                    class="mini-action success"
                    :class="{ disabled: msg.isStreaming || isContextTodoCreated(msg) || isContextTodoLoading(msg) }"
                    @click="createContextTodo(msg)"
                  >
                    {{ msg.isStreaming ? '分析中' : (isContextTodoCreated(msg) ? '已建待办' : (isContextTodoLoading(msg) ? '创建中' : '建待办')) }}
                  </view>
                </view>
                <view class="context-grid">
                  <view class="context-cell">
                    <text class="context-label">客户</text>
                    <text class="context-value">{{ ((msg.toolResult || {}).customer || {}).customerName || '暂无' }}</text>
                  </view>
                  <view class="context-cell">
                    <text class="context-label">AI画像</text>
                    <text class="context-value">{{ ((msg.toolResult || {}).customerAi || {}).aiLevel || '暂无' }}</text>
                  </view>
                  <view class="context-cell">
                    <text class="context-label">最近跟进</text>
                    <text class="context-value">{{ (msg.toolResult.recentFollows || []).length }} 条</text>
                  </view>
                  <view class="context-cell">
                    <text class="context-label">通话摘要</text>
                    <text class="context-value">{{ (msg.toolResult.recentAudioSummaries || []).length }} 条</text>
                  </view>
                </view>
              </view>
              <view v-if="msg.draft" class="draft-card">
                <view class="section-head">
                  <text class="section-title">跟进草稿</text>
                  <text v-if="msg.draft.confidenceLevel" class="section-subtitle">{{ formatConfidenceLevel(msg.draft.confidenceLevel) }}</text>
                </view>
                <view class="draft-section">
                  <text class="draft-label">跟进内容</text>
                  <text class="draft-content">{{ msg.draft.draftContent || '暂无' }}</text>
                </view>
                <view class="draft-two-col">
                  <view class="draft-mini">
                    <text class="draft-label">跟进方式</text>
                    <text class="draft-content">{{ msg.draft.followType || '待确认' }}</text>
                  </view>
                  <view class="draft-mini">
                    <text class="draft-label">下次跟进</text>
                    <text class="draft-content">{{ msg.draft.nextFollowTimeText || '待确认' }}</text>
                  </view>
                </view>
                <view class="draft-section" v-if="msg.draft.customerSituation">
                  <text class="draft-label">客户情况</text>
                  <text class="draft-content">{{ msg.draft.customerSituation }}</text>
                </view>
                <view class="draft-section" v-if="msg.draft.nextPlan">
                  <text class="draft-label">下一步计划</text>
                  <text class="draft-content">{{ msg.draft.nextPlan }}</text>
                </view>
                <view class="draft-section" v-if="msg.draft.suggestedScript">
                  <text class="draft-label">建议话术</text>
                  <text class="draft-content">{{ msg.draft.suggestedScript }}</text>
                </view>
                <view v-if="hasTrustMetadata(msg.draft) || compactList(msg.draft.risks, 1).length" class="trust-strip">
                  <text v-for="item in compactList(msg.draft.risks, 3)" :key="'draft-risk-' + item" class="trust-chip warn">风险：{{ item }}</text>
                  <text v-for="item in compactList(msg.draft.evidenceFields, 3)" :key="'draft-evidence-' + item" class="trust-chip">依据：{{ formatEvidenceField(item) }}</text>
                  <text v-for="item in compactList(msg.draft.missingInfo, 2)" :key="'draft-missing-' + item" class="trust-chip muted">缺失：{{ item }}</text>
                  <text v-for="item in compactList(msg.draft.manualCheckItems, 2)" :key="'draft-check-' + item" class="trust-chip danger">确认：{{ item }}</text>
                </view>
                <view class="draft-actions">
                  <view class="draft-btn" @click="copyDraft(msg.draft)">复制</view>
                  <view class="draft-btn" @click="optimizeDraft(msg.draft)">优化</view>
                  <view class="draft-btn primary" @click="adoptDraft(msg.draft, false)">采纳</view>
                  <view class="draft-btn primary strong" @click="openFollowPrefill(msg.draft)">填跟进</view>
                </view>
              </view>
              <view v-if="msg.suggestions && msg.suggestions.length" class="suggestion-row">
                <view v-for="item in msg.suggestions" :key="item" class="suggestion-chip" @click="sendQuickPrompt(item)">{{ item }}</view>
              </view>
            </view>
          </view>
          <view v-if="sending && !hasStreamingAssistant" class="message-row assistant">
            <view class="message-bubble typing">
              <text>正在思考销售跟进建议...</text>
            </view>
          </view>
          <view id="chat-bottom" class="chat-bottom"></view>
        </view>
      </view>
    </scroll-view>

    <view class="composer-wrap">
      <view class="composer">
        <textarea
          class="composer-input"
          v-model="inputText"
          confirm-type="send"
          auto-height
          :show-confirm-bar="false"
          :cursor-spacing="18"
          maxlength="-1"
          :disabled="sending || historyLoading || !agentAvailable"
          placeholder="问问今天该跟进谁、怎么说、怎么推进..."
          @confirm="sendMessage"
        />
        <view class="send-btn" :class="{ disabled: !canSend }" @click="sendMessage">
          <text>{{ sending || historyLoading ? '...' : '发送' }}</text>
        </view>
      </view>
    </view>

    <uni-drawer ref="drawerRef" mode="left" :width="drawerWidth" :mask-click="true">
      <scroll-view scroll-y class="drawer-panel" :class="{ 'dark-mode': themeStore.isDark }">
        <view :style="{ height: statusBarHeight + 'px' }"></view>
        <view class="drawer-search">
          <text class="search-icon">⌕</text>
          <input v-model="conversationKeyword" class="search-input" placeholder="搜索对话" />
        </view>
        <view class="drawer-action" @click="startNewConversation">
          <text class="drawer-action-icon">✎</text>
          <text>发起新对话</text>
        </view>
        <view class="agent-health-card">
          <view class="health-head">
            <text class="health-title">起初小云闭环</text>
            <text class="health-refresh" @click="refreshAgentWorkbench">刷新</text>
          </view>
          <view class="health-grid">
            <view class="health-item">
              <text class="health-value">{{ closureMetrics.adoptedCount || 0 }}</text>
              <text class="health-label">采纳</text>
            </view>
            <view class="health-item">
              <text class="health-value">{{ closureMetrics.todoCreatedCount || 0 }}</text>
              <text class="health-label">待办</text>
            </view>
            <view class="health-item">
              <text class="health-value">{{ closureMetrics.todoCompletionRate || 0 }}%</text>
              <text class="health-label">完成率</text>
            </view>
          </view>
          <view class="llm-status-row">
            <view class="llm-dot" :class="{ off: !llmAvailable }"></view>
            <text>{{ llmStatusText }}</text>
          </view>
        </view>
        <view class="drawer-section-title">销售能力</view>
        <view class="drawer-menu-item" @click="drawerAskToday">
          <text>今日优先跟进</text>
          <text class="drawer-arrow">›</text>
        </view>
        <view class="drawer-menu-item" @click="drawerAskSilent">
          <text>沉默客户唤醒</text>
          <text class="drawer-arrow">›</text>
        </view>
        <view class="drawer-menu-item" @click="drawerAskIgnored">
          <text>已暂不跟进</text>
          <text class="drawer-arrow">›</text>
        </view>
        <view class="drawer-section-title">历史对话</view>
        <view class="drawer-segment">
          <view class="segment-item" :class="{ active: drawerTab === 'history' }" @click="drawerTab = 'history'">对话</view>
          <view class="segment-item" :class="{ active: drawerTab === 'ignored' }" @click="openIgnoredTab">暂不跟进</view>
        </view>
        <view v-if="drawerTab === 'history'" class="conversation-list">
          <view
            v-for="item in filteredConversations"
            :key="item.id"
            class="conversation-item"
            :class="{ active: conversationId === item.id }"
            @click="openConversation(item)"
          >
            <view class="conversation-main">
              <text class="conversation-title">{{ item.title || '起初小云对话' }}</text>
              <text class="conversation-time">{{ formatConversationTime(item.lastMessageTime || item.updateTime || item.createTime) }}</text>
            </view>
            <view class="conversation-archive" @click.stop="archiveConversation(item)">归档</view>
          </view>
          <view v-if="conversationListLoading" class="drawer-empty">正在加载历史对话...</view>
          <view v-if="!conversationListLoading && !filteredConversations.length" class="drawer-empty">暂无历史对话</view>
          <view
            v-if="!conversationListLoading && filteredConversations.length && conversationsHasMore && !conversationKeyword.trim()"
            class="drawer-load-more"
            @click="loadMoreConversations"
          >
            <text>加载更多历史对话</text>
          </view>
          <view v-if="!conversationListLoading && filteredConversations.length && !conversationsHasMore" class="drawer-empty">已显示全部历史对话</view>
        </view>
        <view v-else class="conversation-list">
          <view v-if="ignoredFeedbackLoading" class="drawer-empty">正在加载已暂不跟进客户...</view>
          <view
            v-for="item in ignoredFeedbackRows"
            :key="item.id || item.customerId"
            class="ignored-item"
          >
            <view class="ignored-main">
              <text class="ignored-title">{{ item.customerName || '未命名客户' }}</text>
              <text class="ignored-desc">{{ item.feedbackReasonText || '暂不跟进' }} · {{ formatConversationTime(item.feedbackTime || item.createTime || item.updateTime) }}</text>
            </view>
            <view class="restore-btn" @click="restoreIgnoredFeedback(item)">恢复</view>
          </view>
          <view v-if="!ignoredFeedbackLoading && !ignoredFeedbackRows.length" class="drawer-empty">暂无已暂不跟进客户</view>
        </view>
      </scroll-view>
    </uni-drawer>

    <view v-if="audioSheetVisible" class="sheet-mask" @click="closeAudioSheet">
      <view class="ignore-sheet audio-sheet" :class="{ 'dark-mode': themeStore.isDark }" @click.stop>
        <view class="sheet-handle"></view>
        <view class="sheet-head">
          <text class="sheet-title">选择最近通话</text>
          <text class="sheet-subtitle">{{ selectedCustomer?.customerName || '当前客户' }}</text>
        </view>
        <scroll-view scroll-y class="audio-list">
          <view v-if="audioLoading" class="sheet-empty">正在加载通话记录...</view>
          <view
            v-for="item in customerAudioRecords"
            :key="item.id"
            class="audio-item"
            :class="{ active: selectedAudioRecordId === item.id }"
            @click="selectAudioRecord(item)"
          >
            <view class="audio-item-main">
              <text class="audio-title">{{ formatAudioTitle(item) }}</text>
              <text class="audio-desc">{{ item.summary || item.transcriptText || item.aiAnalysis || item.callContent || '暂无通话摘要' }}</text>
            </view>
            <text class="audio-check">{{ selectedAudioRecordId === item.id ? '已选' : '选择' }}</text>
          </view>
          <view v-if="!audioLoading && !customerAudioRecords.length" class="sheet-empty">暂无可用通话记录</view>
        </scroll-view>
        <view class="sheet-actions">
          <view class="sheet-btn" @click="clearAudioSelection">不使用通话</view>
          <view class="sheet-btn primary" :class="{ disabled: !selectedAudioRecord }" @click="generateSelectedAudioDraft">
            基于通话生成草稿
          </view>
        </view>
      </view>
    </view>

    <view v-if="ignoreSheetVisible" class="sheet-mask" @click="closeIgnoreSheet">
      <view class="ignore-sheet" :class="{ 'dark-mode': themeStore.isDark }" @click.stop>
        <view class="sheet-handle"></view>
        <view class="sheet-head">
          <text class="sheet-title">暂不跟进原因</text>
          <text class="sheet-subtitle">{{ pendingIgnoreItem?.customerName || '未命名客户' }}</text>
        </view>
        <view class="ignore-reason-grid">
          <view
            v-for="item in ignoreReasonOptions"
            :key="item.value"
            class="ignore-reason-option"
            :class="{ active: ignoreReason === item.value }"
            @click="ignoreReason = item.value"
          >
            {{ item.label }}
          </view>
        </view>
        <input
          v-if="ignoreReason === 'other'"
          class="ignore-reason-input"
          v-model="ignoreReasonText"
          placeholder="补充原因，例如：客户下周再联系"
        />
        <view class="sheet-actions">
          <view class="sheet-btn" @click="closeIgnoreSheet">取消</view>
          <view class="sheet-btn primary" :class="{ disabled: ignoreSubmitting }" @click="submitIgnoreReason">
            {{ ignoreSubmitting ? '提交中' : '确认暂不跟进' }}
          </view>
        </view>
      </view>
    </view>

    <CustomTabBar :current="2" />
  </view>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { useThemeStore } from '@/store/modules/theme'
import { useUserStore } from '@/store/modules/user'
import CustomTabBar from '@/components/CustomTabBar.vue'
import { listAudioAnalysis } from '@/api/audioAnalysis'
import {
  adoptSalesAgentSuggestion,
  archiveSalesAgentConversation,
  chatWithSalesAgent,
  chatWithSalesAgentStream,
  formatPriorityLevel,
  generateAudioFollowDraft,
  generateSalesFollowDraft,
  getSalesAgentFollowPrefill,
  getSalesAgentClosureMetrics,
  getSalesAgentLlmStatus,
  getSalesAgentStatus,
  getTodayPriority,
  listSalesAgentRunSteps,
  listIgnoredSalesAgentFeedback,
  listSalesAgentConversations,
  listSalesAgentMessages,
  normalizeRecommendationRow,
  normalizeRecommendationRows,
  recordSalesAgentFeedback,
  restoreSalesAgentFeedback
} from '@/api/salesAgent'

const themeStore = useThemeStore()
const userStore = useUserStore()
const sysInfo = uni.getSystemInfoSync()
const statusBarHeight = ref(sysInfo.statusBarHeight || 44)
const drawerWidth = Math.min(Math.floor((sysInfo.windowWidth || 375) * 0.82), 340)
const drawerRef = ref(null)

const agentAvailable = ref(true)
const statusMessage = ref('起初小云暂未开放')
const priorityRows = ref([])
const priorityLoading = ref(false)
const priorityExpanded = ref(false)
const selectedCustomer = ref(null)
const inputText = ref('')
const sending = ref(false)
const historyLoading = ref(false)
const conversationListLoading = ref(false)
const conversationId = ref(null)
const conversationTitle = ref('')
const conversations = ref([])
const conversationsHasMore = ref(true)
const conversationPage = ref(1)
const conversationPageSize = 30
const conversationKeyword = ref('')
const messages = ref([])
const scrollTarget = ref('')
const closureMetrics = ref(defaultClosureMetrics())
const closureLoading = ref(false)
const llmStatus = ref({})
const llmLoading = ref(false)
const ignoredFeedbackRows = ref([])
const ignoredFeedbackLoading = ref(false)
const drawerTab = ref('history')
const priorityTodoLoading = ref({})
const priorityFeedbackLoading = ref({})
const contextTodoLoading = ref({})
const ignoreSheetVisible = ref(false)
const ignoreSubmitting = ref(false)
const pendingIgnoreItem = ref(null)
const ignoreReason = ref('already_contacted')
const ignoreReasonText = ref('')
const audioSheetVisible = ref(false)
const audioLoading = ref(false)
const customerAudioRecords = ref([])
const selectedAudioRecord = ref(null)
const selectedAudioRecordId = ref(null)
let messageSeed = 1
const STREAM_STEP_CHAR_INTERVAL_MS = 14
const STREAM_ANSWER_FRAME_MS = 18
const STREAM_ANSWER_CHUNK_SIZE = 2

const greetingName = computed(() => userStore.name || '销售伙伴')
const selectedCustomerId = computed(() => selectedCustomer.value?.customerId || null)
const isWelcomeMode = computed(() => messages.value.length === 0)
const canSend = computed(() => agentAvailable.value && !sending.value && !historyLoading.value && inputText.value.trim().length > 0)
const activeConversationTitle = computed(() => conversationTitle.value || (selectedCustomer.value?.customerName ? selectedCustomer.value.customerName : '起初小云'))
const visiblePriorityRows = computed(() => priorityExpanded.value ? priorityRows.value : priorityRows.value.slice(0, 3))
const hasStreamingAssistant = computed(() => messages.value.some(item => item.role === 'assistant' && item.isStreaming))
const llmAvailable = computed(() => llmStatus.value.available !== false && llmStatus.value.success !== false)
const llmStatusText = computed(() => {
  if (llmLoading.value) return 'LLM 状态检查中'
  if (!Object.keys(llmStatus.value || {}).length) return 'LLM 状态待检查'
  return llmAvailable.value
    ? (llmStatus.value.message || llmStatus.value.statusText || 'LLM 网关可用')
    : (llmStatus.value.message || llmStatus.value.errorMessage || 'LLM 网关不可用')
})
const filteredConversations = computed(() => {
  const keyword = conversationKeyword.value.trim().toLowerCase()
  if (!keyword) return conversations.value
  return conversations.value.filter(item => String(item.title || '').toLowerCase().includes(keyword))
})

const capabilityPrompts = [
  { icon: '⚡', title: '今日优先客户', prompt: '今天我应该优先跟进谁？请给出原因和建议动作。' },
  { icon: '💬', title: '生成跟进话术', prompt: '帮我生成一份今天可用的客户跟进话术。' },
  { icon: '🔎', title: '风险客户排查', prompt: '帮我整理当前需要关注的高风险客户。' },
  { icon: '📝', title: '写跟进草稿', prompt: '帮我写一份跟进记录草稿，要求简洁可直接确认。' }
]

const ignoreReasonOptions = [
  { value: 'already_contacted', label: '已联系过' },
  { value: 'customer_paused', label: '客户暂缓' },
  { value: 'data_inaccurate', label: '资料不准' },
  { value: 'duplicate_recommendation', label: '重复推荐' },
  { value: 'ownership_unclear', label: '归属不清' },
  { value: 'low_value', label: '暂无价值' },
  { value: 'other', label: '其他' }
]

const CONTEXT_SECTION_LABELS = ['客户现状', 'AI画像', '最近跟进', '通话摘要', '关键判断', '跟进风险', '今天动作', '建议话术', '需人工确认']

function defaultClosureMetrics() {
  return {
    days: 30,
    adoptedCount: 0,
    adoptedCustomerCount: 0,
    todoCreatedCount: 0,
    todoCompletedCount: 0,
    openTodoCount: 0,
    todoCompletionRate: 0
  }
}

onShow(() => {
  uni.hideTabBar({ animation: false })
  loadAgent(false)
})

async function loadAgent(refreshPriority) {
  await Promise.all([
    loadStatus(),
    loadPriority(refreshPriority),
    loadConversations(),
    loadClosureMetrics(),
    loadLlmStatus()
  ])
}

async function loadStatus() {
  try {
    const res = await getSalesAgentStatus()
    const data = res.data || {}
    agentAvailable.value = data.accessAllowed !== false && data.configEnabled !== false
    statusMessage.value = data.message || data.reason || '起初小云暂未开放'
  } catch (e) {
    agentAvailable.value = false
    statusMessage.value = '起初小云状态获取失败'
  }
}

async function loadPriority(refresh = false) {
  if (priorityLoading.value) return
  priorityLoading.value = true
  try {
    const res = await getTodayPriority({ limit: 10, refresh })
    priorityRows.value = normalizeRecommendationRows(res)
  } catch (e) {
    priorityRows.value = []
  } finally {
    priorityLoading.value = false
  }
}

async function loadConversations({ append = false } = {}) {
  if (conversationListLoading.value) return
  if (!append) {
    conversationPage.value = 1
    conversationsHasMore.value = true
  }
  if (!conversationsHasMore.value) return
  conversationListLoading.value = true
  try {
    const res = await listSalesAgentConversations({
      pageNum: conversationPage.value,
      pageSize: conversationPageSize,
      limit: conversationPageSize
    })
    const rows = Array.isArray(res.data) ? res.data : []
    if (append) {
      const existingIds = new Set(conversations.value.map(item => item.id))
      conversations.value = conversations.value.concat(rows.filter(item => !existingIds.has(item.id)))
    } else {
      conversations.value = rows
    }
    conversationsHasMore.value = rows.length >= conversationPageSize
    conversationPage.value += 1
  } catch (e) {
    if (!append) conversations.value = []
    conversationsHasMore.value = false
  } finally {
    conversationListLoading.value = false
  }
}

function loadMoreConversations() {
  if (conversationKeyword.value.trim()) return
  loadConversations({ append: true })
}

async function loadClosureMetrics(days = closureMetrics.value.days || 30) {
  if (closureLoading.value) return
  closureLoading.value = true
  try {
    const res = await getSalesAgentClosureMetrics({ days })
    const data = res.data || {}
    closureMetrics.value = data.success === false
      ? { ...defaultClosureMetrics(), days }
      : { ...defaultClosureMetrics(), ...data, days: data.days || days }
  } catch (e) {
    closureMetrics.value = { ...defaultClosureMetrics(), days }
  } finally {
    closureLoading.value = false
  }
}

async function loadLlmStatus() {
  if (llmLoading.value) return
  llmLoading.value = true
  try {
    const res = await getSalesAgentLlmStatus()
    llmStatus.value = res.data || {}
  } catch (e) {
    llmStatus.value = { available: false, message: 'LLM 状态获取失败' }
  } finally {
    llmLoading.value = false
  }
}

async function refreshAgentWorkbench() {
  await Promise.all([loadClosureMetrics(), loadLlmStatus(), drawerTab.value === 'ignored' ? loadIgnoredFeedback() : Promise.resolve()])
}

function openIgnoredTab() {
  drawerTab.value = 'ignored'
  loadIgnoredFeedback()
}

async function loadIgnoredFeedback() {
  if (ignoredFeedbackLoading.value) return
  ignoredFeedbackLoading.value = true
  try {
    const res = await listIgnoredSalesAgentFeedback({ limit: 50 })
    ignoredFeedbackRows.value = normalizeIgnoredFeedbackRows(res.data || [])
  } catch (e) {
    ignoredFeedbackRows.value = []
  } finally {
    ignoredFeedbackLoading.value = false
  }
}

function openDrawer() {
  loadConversations()
  drawerRef.value?.open()
}

function closeDrawer() {
  drawerRef.value?.close()
}

function startNewConversation() {
  resetTransientChatState()
  conversationId.value = null
  conversationTitle.value = ''
  selectedCustomer.value = null
  clearAudioSelection()
  messages.value = []
  closeDrawer()
}

async function openConversation(item) {
  if (!item?.id || historyLoading.value) return
  resetTransientChatState()
  historyLoading.value = true
  conversationId.value = item.id
  conversationTitle.value = item.title || '起初小云对话'
  selectedCustomer.value = item.customerId ? { customerId: item.customerId, customerName: item.title || '未命名客户' } : null
  closeDrawer()
  try {
    const res = await listSalesAgentMessages(item.id)
    const rows = Array.isArray(res.data) ? res.data : []
    messages.value = rows.map(row => normalizeHistoryMessage(row)).filter(Boolean)
    await hydrateHistoryRunSteps()
    scrollToBottom()
  } catch (e) {
    uni.showToast({ title: '历史对话加载失败', icon: 'none' })
  } finally {
    historyLoading.value = false
  }
}

function resetTransientChatState() {
  inputText.value = ''
  sending.value = false
  messages.value = messages.value
    .filter(item => !(item.role === 'assistant' && item.isStreaming))
    .map(item => ({ ...item, isStreaming: false }))
}

async function archiveConversation(item) {
  if (!item?.id) return
  try {
    await archiveSalesAgentConversation(item.id)
    if (conversationId.value === item.id) {
      startNewConversation()
    }
    await loadConversations()
    uni.showToast({ title: '已归档', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: '归档失败', icon: 'none' })
  }
}

function normalizeHistoryMessage(row) {
  if (!row) return null
  const role = row.role === 'user' ? 'user' : 'assistant'
  let extra = {}
  const parsed = parseContentJson(row.contentJson)
  if (parsed) {
    extra = normalizeAssistantPayload(parsed)
  }
  return {
    id: row.id || messageSeed++,
    role,
    content: row.content || parsed?.answer || row.errorMessage || '',
    runId: row.runId || parsed?.runId,
    ...extra
  }
}

async function hydrateHistoryRunSteps() {
  const targets = messages.value.filter(item => item.role === 'assistant' && item.runId && !(item.reasoningSteps && item.reasoningSteps.length))
  if (!targets.length) return
  await Promise.all(targets.map(async message => {
    try {
      const res = await listSalesAgentRunSteps(message.runId, { limit: 20 })
      const rows = normalizeRunStepRows(res.data || res.rows || [])
      if (rows.length) {
        message.reasoningSteps = rows
        message.reasoningComplete = true
      }
    } catch (e) {}
  }))
}

function normalizeRunStepRows(rows) {
  return (Array.isArray(rows) ? rows : []).map((row, index) => ({
    id: row.id || row.stepId || `history-step-${messageSeed++}-${index}`,
    title: row.title || row.stepTitle || formatStreamEventTitle(row.eventName || row.stepType || row.type),
    content: sanitizeStreamText(row.content || row.summary || row.message || row.delta || ''),
    done: row.done !== false
  })).filter(item => item.title || item.content)
}

function parseContentJson(contentJson) {
  if (!contentJson) return null
  if (typeof contentJson === 'object') return contentJson
  try {
    return JSON.parse(contentJson)
  } catch (e) {
    return null
  }
}

function normalizeIgnoredFeedbackRows(rows) {
  return (Array.isArray(rows) ? rows : []).map(row => {
    const content = parseContentJson(row.actionContent) || {}
    const sourcePayload = parseContentJson(content.sourcePayload) || parseContentJson(row.sourcePayload) || {}
    const customerId = row.actionTargetId || content.customerId || row.customerId || sourcePayload.customerId
    return {
      ...sourcePayload,
      ...row,
      customerId,
      customerName: row.customerName || content.customerName || sourcePayload.customerName || '未命名客户',
      feedbackReason: content.feedbackReason || row.feedbackReason || sourcePayload.feedbackReason,
      feedbackReasonText: content.feedbackReasonText || row.feedbackReasonText || sourcePayload.feedbackReasonText || '暂不跟进',
      feedbackTime: row.createTime || row.updateTime || content.feedbackTime || sourcePayload.feedbackTime
    }
  }).filter(item => item.customerId || item.customerName)
}

function normalizeAssistantPayload(data = {}) {
  const extra = {
    toolName: data.toolName,
    toolResult: normalizeToolResult(data),
    draft: data.draft || (data.draftContent ? data : null),
    suggestions: Array.isArray(data.suggestions) ? data.suggestions.filter(Boolean) : [],
    reasoningSteps: Array.isArray(data.reasoningSteps)
      ? data.reasoningSteps.map((step, index) => ({
        id: step.id || `${Date.now()}-${index}`,
        title: step.title || '分析步骤',
        content: step.content || step
      }))
      : [],
    reasoningComplete: Array.isArray(data.reasoningSteps) && data.reasoningSteps.length > 0,
    runId: data.runId,
    confidenceLevel: data.confidenceLevel
  }
  applyTrustMetadata(extra, data)
  if (extra.draft) {
    applyTrustMetadata(extra.draft, extra.draft)
  }
  return extra
}

function normalizeToolResult(data) {
  if (!data || !data.toolResult) return null
  if (data.toolName === 'recommendTodayPriority') {
    return normalizeRecommendationRows({ data: { rows: data.toolResult } })
  }
  return data.toolResult
}

function selectCustomer(item) {
  if (historyLoading.value || sending.value) return
  const normalized = normalizeRecommendationRow(item)
  const changedCustomer = String(selectedCustomer.value?.customerId || '') !== String(normalized?.customerId || '')
  selectedCustomer.value = normalized
  if (changedCustomer) {
    clearAudioSelection()
    customerAudioRecords.value = []
  }
  if (normalized?.customerName) {
    conversationTitle.value = normalized.customerName
  }
}

function clearCustomerContext() {
  selectedCustomer.value = null
  conversationTitle.value = ''
  clearAudioSelection()
  customerAudioRecords.value = []
}

function getPriorityKey(item) {
  return String(item?.customerId || item?.customerName || '')
}

function isPriorityTodoLoading(item) {
  const key = getPriorityKey(item)
  return !!(key && priorityTodoLoading.value[key])
}

function isPriorityFeedbackLoading(item) {
  const key = getPriorityKey(item)
  return !!(key && priorityFeedbackLoading.value[key])
}

function isPriorityTodoCreated(item) {
  return !!(item && (item.todoCreated || item.todoUpdated || item.agentTodoCreated || item.agentTodoId || item.todoId))
}

function isPriorityIgnored(item) {
  return !!(item && (item.feedbackIgnored || item.adoptionFeedbackStatus === 'ignored_today'))
}

function setPriorityLoading(mapRef, item, loading) {
  const key = getPriorityKey(item)
  if (!key) return
  if (loading) {
    mapRef.value = { ...mapRef.value, [key]: true }
    return
  }
  const next = { ...mapRef.value }
  delete next[key]
  mapRef.value = next
}

function patchPriorityCustomer(customerId, patch) {
  if (customerId == null) return
  priorityRows.value
    .filter(row => String(row.customerId) === String(customerId))
    .forEach(row => Object.assign(row, patch))
  messages.value.forEach(message => {
    if (message.toolName === 'recommendTodayPriority' && Array.isArray(message.toolResult)) {
      message.toolResult
        .filter(row => String(row.customerId) === String(customerId))
        .forEach(row => Object.assign(row, patch))
    }
  })
  if (selectedCustomer.value && String(selectedCustomer.value.customerId) === String(customerId)) {
    Object.assign(selectedCustomer.value, patch)
  }
}

function sendQuickPrompt(text) {
  if (historyLoading.value || sending.value) return
  inputText.value = text
}

function drawerAskToday() {
  closeDrawer()
  sendQuickPrompt('今天我应该优先跟进谁？请按优先级列出原因、风险点和建议动作。')
}

function drawerAskSilent() {
  closeDrawer()
  sendQuickPrompt('帮我找出沉默客户，并给出复联建议和话术。')
}

function drawerAskIgnored() {
  openIgnoredTab()
}

function addMessage(role, content, extra = {}) {
  messages.value.push({ id: messageSeed++, role, content, ...extra })
  scrollToBottom()
}

function createAssistantMessage(content = '', extra = {}) {
  const message = {
    id: messageSeed++,
    role: 'assistant',
    content,
    reasoningSteps: [],
    reasoningComplete: false,
    suggestions: [],
    isStreaming: false,
    answerStarted: false,
    ...extra
  }
  initStreamPlayback(message)
  messages.value.push(message)
  scrollToBottom()
  return message
}

function scrollToBottom() {
  nextTick(() => {
    scrollTarget.value = ''
    nextTick(() => {
      scrollTarget.value = 'chat-bottom'
    })
  })
}

async function sendMessage() {
  if (!canSend.value) return
  const content = inputText.value.trim()
  inputText.value = ''
  addMessage('user', content)
  sending.value = true
  const requestPayload = {
    conversationId: conversationId.value,
    customerId: selectedCustomerId.value,
    message: content,
    scenario: selectedCustomerId.value ? 'app_customer_chat' : 'app_sales_chat'
  }
  try {
    await sendMessageWithStream(requestPayload, content)
    await loadConversations()
  } catch (e) {
    addMessage('assistant', '请求失败了，请检查网络或稍后再试。')
  } finally {
    sending.value = false
  }
}

async function sendMessageBlocking(requestPayload, content, assistantMessage = null) {
  const res = await chatWithSalesAgent(requestPayload)
  const data = res.data || {}
  conversationId.value = data.conversationId || conversationId.value
  updateConversationTitle(content)
  const normalized = normalizeAssistantPayload(data)
  if (assistantMessage) {
    mergeAssistantPayload(assistantMessage, normalized)
    assistantMessage.content = ''
    enqueueAnswerDelta(assistantMessage, data.answer || data.errorMessage || '起初小云暂时没有返回内容，请稍后再试。')
    assistantMessage.reasoningComplete = normalized.reasoningSteps?.length ? true : assistantMessage.reasoningComplete
    return
  }
  addMessage('assistant', data.answer || data.errorMessage || '起初小云暂时没有返回内容，请稍后再试。', normalized)
}

async function sendMessageWithStream(requestPayload, content) {
  const assistantMessage = createAssistantMessage('', {
    isStreaming: true,
    answerStarted: false
  })
  let terminalReceived = false
  try {
    await chatWithSalesAgentStream(requestPayload, event => {
      handleStreamEvent(event, assistantMessage)
      if (isTerminalStreamEvent(event)) {
        terminalReceived = true
      }
    }, {
      onChunk: info => markFirstStreamChunk(assistantMessage, info)
    })
    if (!terminalReceived) {
      markStreamFallback(assistantMessage, '流式连接提前结束，请检查网络或服务端流式配置后重试。')
      markStreamDone(assistantMessage)
    }
  } catch (e) {
    markStreamFallback(assistantMessage, resolveStreamErrorMessage(e))
    markStreamDone(assistantMessage)
  } finally {
    await waitForStreamPlayback(assistantMessage)
    updateConversationTitle(content)
    scrollToBottom()
  }
}

function updateConversationTitle(content) {
  if (!conversationTitle.value) {
    conversationTitle.value = selectedCustomer.value?.customerName || String(content || '').slice(0, 18)
  }
}

function markFirstStreamChunk(assistantMessage, info = {}) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.chunkCount = (playback.chunkCount || 0) + 1
  playback.transport = playback.transport || info.transport || ''
  if (playback.chunkCount === 1) {
    assistantMessage.streamStatusText = `已建立实时流式连接${info.transport ? '：' + info.transport : ''}`
  }
}

function resolveStreamErrorMessage(error) {
  const message = String(error?.message || error || '')
  if (message.includes('不支持')) {
    return '当前运行端暂不支持真实分块流式输出，请使用支持分块请求的APP运行基座或检查打包配置。'
  }
  if (message.includes('401') || message.includes('会话')) {
    return '登录状态可能已过期，请重新登录后再试。'
  }
  return '流式连接失败，请检查网络、网关是否关闭缓冲，以及起初小云服务配置后重试。'
}

function handleStreamEvent(event, assistantMessage) {
  const data = event?.data || {}
  const eventName = event?.event
  assistantMessage.streamStatusText = formatLiveStreamStatus(eventName, data)
  if (eventName === 'analysis_step_start' || eventName === 'reasoning_step_start') {
    enqueueReasoningStepStart(assistantMessage, data.stepId, data.title)
    return
  }
  if (eventName === 'analysis_step_delta' || eventName === 'reasoning_step_delta') {
    enqueueReasoningStepDelta(assistantMessage, data.stepId, data.delta || data.content || '', data.title)
    return
  }
  if (eventName === 'analysis_step_done' || eventName === 'reasoning_step_done') {
    enqueueReasoningStepDone(assistantMessage, data.stepId, data.title)
    return
  }
  const shouldRenderLegacyStep = ['thinking_start', 'step', 'tool_start', 'reasoning_summary', 'tool_delta', 'tool_done'].includes(eventName)
    || (eventName === 'tool_result' && !data.seq)
  if (shouldRenderLegacyStep) {
    enqueueReasoningStepLegacy(assistantMessage, data.title || formatStreamEventTitle(eventName), data.content || '')
  }
  if (eventName === 'tool_result' || eventName === 'tool_done' || eventName === 'card_ready') {
    ensureStreamPlayback(assistantMessage).hasReasoningEvent = true
    const normalized = normalizeAssistantPayload(data)
    if (normalized.toolName) assistantMessage.toolName = normalized.toolName
    if (normalized.toolResult) assistantMessage.toolResult = normalized.toolResult
    if (normalized.draft) assistantMessage.draft = normalized.draft
    if (normalized.suggestions?.length) assistantMessage.suggestions = normalized.suggestions
    applyTrustMetadata(assistantMessage, data)
  }
  if (eventName === 'answer_delta') {
    const text = sanitizeStreamText(data.delta || data.content || '')
    if (text) {
      enqueueAnswerDelta(assistantMessage, text)
      const playback = ensureStreamPlayback(assistantMessage)
      if (!playback.answerGateOpen) {
        assistantMessage.streamStatusText = '分析结果已收到，等待分析过程完成...'
      }
    }
  }
  if (eventName === 'stream_fallback') {
    markStreamFallback(assistantMessage, data.errorMessage || '流式模型已回退。')
    enqueueAnswerDelta(assistantMessage, data.answer || data.content || '流式模型已回退，请稍后重试。')
  }
  if (eventName === 'done') {
    if (data.conversationId) {
      conversationId.value = data.conversationId
    }
    const normalized = normalizeAssistantPayload(data)
    mergeAssistantPayload(assistantMessage, normalized)
    const playback = ensureStreamPlayback(assistantMessage)
    if (!assistantMessage.content && !playback.answerReceived && (data.answer || data.content)) {
      enqueueAnswerDelta(assistantMessage, data.answer || data.content || '')
    }
    markStreamDone(assistantMessage)
  }
  if (eventName === 'error') {
    markStreamFallback(assistantMessage, data.errorMessage || data.content || '流式输出异常。')
    enqueueAnswerDelta(assistantMessage, data.errorMessage || data.content || '流式输出异常，请稍后重试。')
    markStreamDone(assistantMessage)
  }
}

function formatLiveStreamStatus(eventName, data = {}) {
  const map = {
    analysis_step_start: data.title ? `正在分析：${data.title}` : '正在分析客户与业务数据...',
    analysis_step_delta: data.title ? `正在分析：${data.title}` : '正在输出分析过程...',
    analysis_step_done: '分析步骤已完成，继续推理...',
    tool_start: '正在读取业务数据...',
    tool_delta: '业务数据读取中...',
    tool_done: '业务数据已读取...',
    tool_result: '正在生成结果卡片...',
    card_ready: '结果卡片已准备...',
    answer_start: '开始生成回答...',
    answer_delta: '正在实时输出回答...',
    done: '输出完成',
    error: '流式输出异常'
  }
  return map[eventName] || '正在连接起初小云...'
}

function isTerminalStreamEvent(event) {
  return event?.event === 'done' || event?.event === 'error'
}

function mergeAssistantPayload(target, payload = {}) {
  if (!target || !payload) return
  ;['toolName', 'toolResult', 'draft', 'runId', 'confidenceLevel'].forEach(key => {
    if (payload[key]) {
      target[key] = payload[key]
    }
  })
  if (payload.suggestions?.length) {
    target.suggestions = payload.suggestions
  }
  if (payload.reasoningSteps?.length) {
    target.reasoningSteps = payload.reasoningSteps
    target.reasoningComplete = payload.reasoningComplete
  }
  applyTrustMetadata(target, payload)
}

function initStreamPlayback(assistantMessage) {
  assistantMessage.streamPlayback = {
    reasoningQueue: [],
    answerQueue: [],
    reasoningPlaying: false,
    answerPlaying: false,
    answerGateOpen: false,
    hasReasoningEvent: false,
    answerReceived: false,
    doneReceived: false,
    resolve: null,
    completionPromise: null
  }
  assistantMessage.streamPlayback.completionPromise = new Promise(resolve => {
    assistantMessage.streamPlayback.resolve = resolve
  })
}

function ensureStreamPlayback(assistantMessage) {
  if (!assistantMessage.streamPlayback) {
    initStreamPlayback(assistantMessage)
  }
  return assistantMessage.streamPlayback
}

function enqueueReasoningStepStart(assistantMessage, stepId, title) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.hasReasoningEvent = true
  playback.reasoningQueue.push({ type: 'start', stepId: stepId || `step-${messageSeed++}`, title: title || '分析步骤' })
  assistantMessage.reasoningComplete = false
  playReasoningQueue(assistantMessage)
}

function enqueueReasoningStepDelta(assistantMessage, stepId, text, title) {
  const delta = sanitizeStreamText(text || '')
  if (!delta) return
  const playback = ensureStreamPlayback(assistantMessage)
  playback.hasReasoningEvent = true
  playback.reasoningQueue.push({ type: 'delta', stepId, title: title || '分析步骤', delta })
  assistantMessage.reasoningComplete = false
  playReasoningQueue(assistantMessage)
}

function enqueueReasoningStepDone(assistantMessage, stepId, title) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.hasReasoningEvent = true
  playback.reasoningQueue.push({ type: 'done', stepId, title: title || '分析步骤' })
  playReasoningQueue(assistantMessage)
}

function enqueueReasoningStepLegacy(assistantMessage, title, content) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.hasReasoningEvent = true
  playback.reasoningQueue.push({ type: 'legacy', stepId: `step-${messageSeed++}`, title: title || '分析步骤', delta: sanitizeStreamText(content || '') })
  assistantMessage.reasoningComplete = false
  playReasoningQueue(assistantMessage)
}

async function playReasoningQueue(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (playback.reasoningPlaying) return
  playback.reasoningPlaying = true
  while (playback.reasoningQueue.length) {
    const event = playback.reasoningQueue.shift()
    if (event.type === 'start') {
      getOrCreateReasoningStep(assistantMessage, event.stepId, event.title)
      scrollToBottom()
    } else if (event.type === 'delta') {
      const step = getOrCreateReasoningStep(assistantMessage, event.stepId, event.title)
      await typeInto(step, 'content', event.delta, STREAM_STEP_CHAR_INTERVAL_MS, 1)
    } else if (event.type === 'done') {
      const step = getOrCreateReasoningStep(assistantMessage, event.stepId, event.title)
      step.done = true
      scrollToBottom()
    } else if (event.type === 'legacy') {
      const step = getOrCreateReasoningStep(assistantMessage, event.stepId, event.title)
      await typeInto(step, 'content', event.delta, STREAM_STEP_CHAR_INTERVAL_MS, 1)
      step.done = true
    }
  }
  playback.reasoningPlaying = false
  assistantMessage.reasoningComplete = assistantMessage.reasoningSteps.length > 0 && assistantMessage.reasoningSteps.every(item => item.done !== false)
  openAnswerGateIfReady(assistantMessage)
  tryCompleteStreamPlayback(assistantMessage)
}

function getOrCreateReasoningStep(assistantMessage, stepId, title) {
  assistantMessage.reasoningSteps = assistantMessage.reasoningSteps || []
  const resolvedId = stepId || `step-${messageSeed++}`
  let step = assistantMessage.reasoningSteps.find(item => item.id === resolvedId)
  if (!step) {
    step = { id: resolvedId, title: title || '分析步骤', content: '', done: false }
    assistantMessage.reasoningSteps.push(step)
  }
  return step
}

function enqueueAnswerDelta(assistantMessage, text) {
  const delta = sanitizeStreamText(text || '')
  if (!delta) return
  const playback = ensureStreamPlayback(assistantMessage)
  playback.answerReceived = true
  playback.answerQueue.push(delta)
  if (!playback.hasReasoningEvent) {
    playback.answerGateOpen = true
  }
  if (playback.answerGateOpen) {
    playAnswerQueue(assistantMessage)
  }
}

function openAnswerGateIfReady(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (playback.reasoningPlaying || playback.reasoningQueue.length) return
  if (playback.hasReasoningEvent && assistantMessage.reasoningSteps?.length && !assistantMessage.reasoningSteps.every(item => item.done !== false)) return
  playback.answerGateOpen = true
  if (assistantMessage.isStreaming && playback.answerQueue.length) {
    assistantMessage.streamStatusText = '分析已完成，正在生成分析结果...'
  }
  if (playback.answerQueue.length) {
    playAnswerQueue(assistantMessage)
  }
}

async function playAnswerQueue(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (!playback.answerGateOpen) return
  if (playback.answerPlaying) return
  playback.answerPlaying = true
  if (!assistantMessage.answerStarted) {
    assistantMessage.content = ''
    assistantMessage.answerStarted = true
    assistantMessage.streamStatusText = '正在实时输出分析结果...'
  }
  while (playback.answerQueue.length) {
    const delta = playback.answerQueue.shift()
    await typeInto(assistantMessage, 'content', delta, STREAM_ANSWER_FRAME_MS, STREAM_ANSWER_CHUNK_SIZE)
  }
  playback.answerPlaying = false
  tryCompleteStreamPlayback(assistantMessage)
}

async function typeInto(target, key, text, interval, chunkSize) {
  const chars = Array.from(String(text || ''))
  while (chars.length) {
    target[key] += chars.splice(0, chunkSize).join('')
    scrollToBottom()
    await sleep(interval)
  }
}

function markStreamDone(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.doneReceived = true
  finishOpenReasoningSteps(assistantMessage)
  openAnswerGateIfReady(assistantMessage)
  tryCompleteStreamPlayback(assistantMessage)
}

function tryCompleteStreamPlayback(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (!playback.doneReceived || playback.reasoningPlaying || playback.answerPlaying || playback.reasoningQueue.length || playback.answerQueue.length) return
  assistantMessage.isStreaming = false
  if (assistantMessage.reasoningSteps?.length) {
    assistantMessage.reasoningComplete = true
  }
  playback.resolve?.()
}

function waitForStreamPlayback(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  return playback.completionPromise || Promise.resolve()
}

function finishOpenReasoningSteps(assistantMessage) {
  if (!assistantMessage?.reasoningSteps?.length) return
  assistantMessage.reasoningSteps.forEach(step => {
    if (step.done === false) {
      step.done = true
    }
  })
  assistantMessage.reasoningComplete = true
}

function sleep(ms) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

function appendReasoningStep(assistantMessage, title, content) {
  assistantMessage.reasoningSteps = assistantMessage.reasoningSteps || []
  assistantMessage.reasoningSteps.push({
    id: `step-${messageSeed++}`,
    title: title || '分析步骤',
    content: sanitizeStreamText(content || ''),
    done: true
  })
  scrollToBottom()
}

function ensureReasoningStep(assistantMessage, stepId, title) {
  assistantMessage.reasoningSteps = assistantMessage.reasoningSteps || []
  const resolvedId = stepId || `step-${messageSeed++}`
  let step = assistantMessage.reasoningSteps.find(item => item.id === resolvedId)
  if (!step) {
    step = {
      id: resolvedId,
      title: title || '分析步骤',
      content: '',
      done: false
    }
    assistantMessage.reasoningSteps.push(step)
  }
  assistantMessage.reasoningComplete = false
  scrollToBottom()
  return step
}

function appendReasoningStepDelta(assistantMessage, stepId, text, title) {
  const step = ensureReasoningStep(assistantMessage, stepId, title)
  step.content += sanitizeStreamText(text || '')
  scrollToBottom()
}

function finishReasoningStep(assistantMessage, stepId, title) {
  const step = ensureReasoningStep(assistantMessage, stepId, title)
  step.done = true
  assistantMessage.reasoningComplete = assistantMessage.reasoningSteps.every(item => item.done !== false)
  scrollToBottom()
}

function markStreamFallback(assistantMessage, content) {
  if (!assistantMessage) return
  const text = sanitizeStreamText(content || '流式输出异常。')
  enqueueReasoningStepLegacy(assistantMessage, '流式输出状态', text)
  assistantMessage.streamStatusText = text
}

function sanitizeStreamText(text) {
  return String(text || '').replace(/\*/g, '')
}

function formatMessageSegments(content) {
  return String(content || '')
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .split('\n')
    .map(parseMessageLine)
    .filter(Boolean)
}

function parseMessageLine(line) {
  const text = String(line || '')
  const trimmed = text.trim()
  if (!trimmed) return null
  const headingMatch = trimmed.match(/^#{1,6}\s*(.+?)\s*$/)
  if (headingMatch) {
    return { type: 'heading', text: headingMatch[1] }
  }
  if (/^-{3,}$/.test(trimmed)) {
    return { type: 'divider', text: '' }
  }
  const orderedMatch = trimmed.match(/^(\d+)[\.)、）]\s+(.+)$/)
  if (orderedMatch) {
    return { type: 'list', text: `${orderedMatch[1]}. ${orderedMatch[2]}` }
  }
  const bulletMatch = trimmed.match(/^[-+*•]\s+(.+)$/)
  if (bulletMatch) {
    return { type: 'list', text: `• ${bulletMatch[1]}` }
  }
  if (/^(客户现状|AI画像|最近跟进|通话摘要|关键判断|跟进风险|今天动作|建议话术|需人工确认|下一步|推荐原因|风险提示|跟进内容|客户情况)：/.test(trimmed)) {
    return { type: 'keypoint', text: trimmed }
  }
  return { type: 'paragraph', text: trimmed }
}

function formatStreamEventTitle(eventName) {
  const map = {
    thinking_start: '开始分析',
    step: '分析步骤',
    tool_start: '读取业务数据',
    tool_delta: '读取业务数据',
    tool_done: '业务数据已读取',
    tool_result: '业务数据已读取',
    reasoning_summary: '推导摘要',
    card_ready: '推荐卡片已准备'
  }
  return map[eventName] || '分析步骤'
}

async function loadCustomerAudioRecords(customerId, refresh = false) {
  if (!customerId) {
    customerAudioRecords.value = []
    clearAudioSelection()
    return []
  }
  if (!refresh && customerAudioRecords.value.length) {
    return customerAudioRecords.value
  }
  audioLoading.value = true
  try {
    const res = await listAudioAnalysis({ customerId, pageNum: 1, pageSize: 8 })
    const rows = Array.isArray(res.rows) ? res.rows : (Array.isArray(res.data) ? res.data : [])
    customerAudioRecords.value = rows
      .filter(item => item && item.id)
      .sort((a, b) => new Date(b.createTime || b.callTime || 0) - new Date(a.createTime || a.callTime || 0))
      .slice(0, 8)
    if (selectedAudioRecordId.value && !customerAudioRecords.value.some(item => String(item.id) === String(selectedAudioRecordId.value))) {
      clearAudioSelection()
    }
    return customerAudioRecords.value
  } catch (e) {
    customerAudioRecords.value = []
    return []
  } finally {
    audioLoading.value = false
  }
}

async function openAudioSheet() {
  if (!selectedCustomerId.value) {
    uni.showToast({ title: '请先选择客户', icon: 'none' })
    return
  }
  audioSheetVisible.value = true
  await loadCustomerAudioRecords(selectedCustomerId.value, true)
}

function closeAudioSheet() {
  audioSheetVisible.value = false
}

function selectAudioRecord(item) {
  selectedAudioRecord.value = item
  selectedAudioRecordId.value = item?.id || null
}

function clearAudioSelection() {
  selectedAudioRecord.value = null
  selectedAudioRecordId.value = null
  audioSheetVisible.value = false
}

function generateSelectedAudioDraft() {
  if (!selectedAudioRecord.value) {
    uni.showToast({ title: '请先选择通话', icon: 'none' })
    return
  }
  audioSheetVisible.value = false
  draftForCustomer(selectedCustomer.value)
}

async function draftForCustomer(item) {
  if (historyLoading.value || sending.value) return
  selectCustomer(item)
  if (!item?.customerId) {
    uni.showToast({ title: '缺少客户ID', icon: 'none' })
    return
  }
  const audioRecord = selectedAudioRecord.value
  const userMessage = audioRecord
    ? `请基于「${item.customerName || '该客户'}」的通话「${formatAudioTitle(audioRecord)}」生成跟进草稿。`
    : `帮我为「${item.customerName || '该客户'}」生成今天的跟进草稿。`
  addMessage('user', userMessage)
  sending.value = true
  const requestPayload = {
    conversationId: conversationId.value,
    customerId: item.customerId,
    userRequirement: audioRecord
      ? '请基于这次通话内容、客户画像和历史跟进，生成下一步跟进草稿'
      : '生成一份适合今天使用的销售跟进草稿',
    scenario: audioRecord ? 'app_audio_follow_draft' : 'app_follow_draft'
  }
  if (audioRecord) {
    requestPayload.audioRecordId = audioRecord.id
  }
  const assistantMessage = createAssistantMessage('', {
    isStreaming: true,
    answerStarted: false
  })
  try {
    await sendDraftWithStream(requestPayload, assistantMessage, audioRecord)
    loadConversations()
  } catch (e) {
    markStreamFallback(assistantMessage, resolveStreamErrorMessage(e))
    markStreamDone(assistantMessage)
  } finally {
    await waitForStreamPlayback(assistantMessage)
    sending.value = false
  }
}

async function sendDraftWithStream(requestPayload, assistantMessage, audioRecord) {
  let terminalReceived = false
    await chatWithSalesAgentStream({
    conversationId: requestPayload.conversationId,
    customerId: requestPayload.customerId,
    audioRecordId: requestPayload.audioRecordId,
    message: requestPayload.userRequirement,
    scenario: audioRecord ? 'sales_audio_follow_draft' : 'sales_follow_draft'
  }, event => {
    handleStreamEvent(event, assistantMessage)
    if (isTerminalStreamEvent(event)) {
      terminalReceived = true
    }
  }, {
    onChunk: info => markFirstStreamChunk(assistantMessage, info)
  })
  if (!terminalReceived) {
    throw new Error('流式草稿连接提前结束')
  }
  if (!assistantMessage.draft) {
    await hydrateDraftCard(requestPayload, assistantMessage, audioRecord)
  }
}

async function sendDraftBlocking(requestPayload, assistantMessage, audioRecord) {
  markStreamFallback(assistantMessage, '流式草稿生成不可用，已切换为普通草稿生成。')
  try {
    const res = audioRecord
      ? await generateAudioFollowDraft(requestPayload)
      : await generateSalesFollowDraft(requestPayload)
    const data = res.data || {}
    conversationId.value = data.conversationId || conversationId.value
    const normalized = normalizeAssistantPayload(data)
    mergeAssistantPayload(assistantMessage, normalized)
    assistantMessage.content = ''
    enqueueAnswerDelta(assistantMessage, data.success === false ? (data.errorMessage || '草稿生成失败') : '已生成跟进草稿，建议人工确认后再采纳。')
    assistantMessage.draft = data.success === false ? null : data
    assistantMessage.runId = data.runId
    assistantMessage.suggestions = audioRecord ? ['继续优化这份通话草稿', '帮我压缩成微信话术'] : ['继续优化这份草稿', '帮我压缩成微信话术']
  } catch (e) {
    assistantMessage.content = ''
    enqueueAnswerDelta(assistantMessage, '草稿生成失败，请稍后再试。')
    assistantMessage.draft = null
    assistantMessage.suggestions = []
  }
}

async function hydrateDraftCard(requestPayload, assistantMessage, audioRecord) {
  try {
    const res = audioRecord
      ? await generateAudioFollowDraft(requestPayload)
      : await generateSalesFollowDraft(requestPayload)
    const data = res.data || {}
    if (data.success === false) return
    conversationId.value = data.conversationId || conversationId.value
    assistantMessage.draft = data
    assistantMessage.runId = assistantMessage.runId || data.runId
    assistantMessage.suggestions = audioRecord ? ['继续优化这份通话草稿', '帮我压缩成微信话术'] : ['继续优化这份草稿', '帮我压缩成微信话术']
    applyTrustMetadata(assistantMessage.draft, assistantMessage.draft)
  } catch (e) {}
}

function copyDraft(draft) {
  const text = buildDraftText(draft)
  if (!text) return
  uni.setClipboardData({ data: text })
}

function optimizeDraft(draft) {
  inputText.value = `请继续优化这份跟进草稿，让它更适合当前客户：\n${buildDraftText(draft)}`
}

async function createPriorityTodo(item) {
  if (!item?.customerId || historyLoading.value || sending.value || isPriorityTodoCreated(item) || isPriorityTodoLoading(item)) {
    if (!item?.customerId) {
      uni.showToast({ title: '缺少客户ID', icon: 'none' })
    }
    return
  }
  const content = buildPriorityTodoContent(item)
  if (!content) {
    uni.showToast({ title: '推荐内容为空', icon: 'none' })
    return
  }
  setPriorityLoading(priorityTodoLoading, item, true)
  try {
    const res = await adoptSalesAgentSuggestion({
      conversationId: conversationId.value,
      customerId: item.customerId,
      actionType: 'today_priority_todo_created',
      title: buildPriorityTodoTitle(item),
      content,
      createTodo: true,
      sourceType: 'today_priority',
      sourcePayload: JSON.stringify(buildPrioritySourcePayload(item))
    })
    const data = res.data || {}
    if (data.success === false) {
      uni.showToast({ title: resolveAgentErrorMessage(data, '创建失败'), icon: 'none' })
      return
    }
    const todoId = data.todoId || item.todoId || item.agentTodoId || null
    patchPriorityCustomer(item.customerId, {
      todoCreated: data.todoCreated !== false,
      todoUpdated: !!data.todoUpdated,
      agentTodoCreated: true,
      agentTodoId: todoId,
      todoId
    })
    await loadClosureMetrics()
    addActionAssistantMessage(`已创建跟进待办：${item.customerName || '未命名客户'}\n下一步：${item.nextAction || firstText(item.reasons, item.llmReason || '建议今天完成一次有效触达，并同步客户反馈。')}`)
    uni.showToast({ title: '已创建待办', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: resolveAgentErrorMessage(e, '创建失败'), icon: 'none' })
  } finally {
    setPriorityLoading(priorityTodoLoading, item, false)
  }
}

function getContextTodoKey(message) {
  return String(resolveContextCustomerId(message) || message?.id || '')
}

function isContextTodoLoading(message) {
  const key = getContextTodoKey(message)
  return !!(key && contextTodoLoading.value[key])
}

function isContextTodoCreated(message) {
  const result = message?.toolResult || {}
  return !!(message && (message.contextTodoCreated || message.contextTodoUpdated || message.contextTodoId || message.agentTodoId || result.agentTodoId || result.todoId || result.agentTodoCreated))
}

function setContextTodoLoading(message, loading) {
  const key = getContextTodoKey(message)
  if (!key) return
  if (loading) {
    contextTodoLoading.value = { ...contextTodoLoading.value, [key]: true }
    return
  }
  const next = { ...contextTodoLoading.value }
  delete next[key]
  contextTodoLoading.value = next
}

async function createContextTodo(message) {
  if (!agentAvailable.value) {
    uni.showToast({ title: statusMessage.value || '起初小云暂未开放', icon: 'none' })
    return
  }
  if (message?.isStreaming) {
    uni.showToast({ title: '分析中，请稍后', icon: 'none' })
    return
  }
  const customerId = resolveContextCustomerId(message)
  if (!customerId) {
    uni.showToast({ title: '缺少客户ID', icon: 'none' })
    return
  }
  if (isContextTodoCreated(message) || isContextTodoLoading(message)) return
  const content = buildContextTodoContent(message)
  if (!content) {
    uni.showToast({ title: '分析内容为空', icon: 'none' })
    return
  }
  setContextTodoLoading(message, true)
  try {
    const res = await adoptSalesAgentSuggestion({
      conversationId: conversationId.value,
      customerId,
      actionType: 'customer_context_todo_created',
      title: buildContextTodoTitle(message),
      content,
      createTodo: true,
      sourceType: 'customer_context_plan',
      sourcePayload: JSON.stringify(buildContextSourcePayload(message))
    })
    const data = res.data || {}
    if (data.success === false) {
      uni.showToast({ title: resolveAgentErrorMessage(data, '创建失败'), icon: 'none' })
      return
    }
    markContextTodoCreated(message, data)
    await loadClosureMetrics()
    const customerName = resolveContextCustomerName(message)
    const todayAction = extractContextSection(message.content, '今天动作') || '请按单客户分析方案完成一次有效跟进，并补充正式跟进记录。'
    addActionAssistantMessage(`已创建单客户跟进待办：${customerName}\n今日动作：${todayAction}`)
    uni.showToast({ title: '已创建待办', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: resolveAgentErrorMessage(e, '创建失败'), icon: 'none' })
  } finally {
    setContextTodoLoading(message, false)
  }
}

function markContextTodoCreated(message, data = {}) {
  if (!message) return
  const customerId = resolveContextCustomerId(message)
  const todoId = data.todoId || message.contextTodoId || message.agentTodoId || null
  const patch = {
    contextTodoCreated: data.todoCreated !== false,
    contextTodoUpdated: !!data.todoUpdated,
    contextTodoId: todoId,
    agentTodoId: todoId
  }
  Object.assign(message, patch)
  if (message.toolResult && typeof message.toolResult === 'object') {
    Object.assign(message.toolResult, { agentTodoId: todoId, agentTodoCreated: true })
  }
  if (customerId != null) {
    messages.value.forEach(row => {
      if (row !== message && row.toolName === 'queryCustomerContext' && String(resolveContextCustomerId(row)) === String(customerId)) {
        Object.assign(row, patch)
      }
    })
    patchPriorityCustomer(customerId, { agentTodoCreated: true, agentTodoId: todoId, todoId })
  }
}

async function adoptDraft(draft, createTodo) {
  const customerId = selectedCustomerId.value
  if (!customerId) {
    uni.showToast({ title: '请先选择客户', icon: 'none' })
    return
  }
  try {
    const res = await adoptSalesAgentSuggestion({
      runId: draft.runId,
      conversationId: draft.conversationId || conversationId.value,
      customerId,
      actionType: createTodo ? 'adopt_create_todo' : 'adopt',
      title: createTodo ? '起初小云建议跟进客户' : '采纳起初小云跟进草稿',
      content: draft.draftContent || draft.suggestedScript || '',
      sourceType: 'app_sales_agent',
      sourcePayload: JSON.stringify(draft || {}),
      createTodo
    })
    const data = res.data || {}
    uni.showToast({ title: data.success === false ? '操作失败' : (createTodo ? '已创建待办' : '已采纳'), icon: 'none' })
    if (data.success !== false) {
      loadClosureMetrics()
    }
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

async function openFollowPrefill(draft) {
  const customerId = selectedCustomerId.value || draft?.customerId
  if (!customerId) {
    uni.showToast({ title: '请先选择客户', icon: 'none' })
    return
  }
  const draftText = buildDraftText(draft)
  if (!draftText) {
    uni.showToast({ title: '草稿内容为空', icon: 'none' })
    return
  }
  let todoId = draft?.todoId || draft?.agentTodoId || ''
  try {
    const res = await adoptSalesAgentSuggestion({
      runId: draft.runId,
      conversationId: draft.conversationId || conversationId.value,
      customerId,
      actionType: 'follow_draft_adopted',
      title: '采纳起初小云跟进草稿',
      content: draftText,
      sourceType: 'app_sales_agent',
      sourcePayload: JSON.stringify(draft || {}),
      createTodo: true
    })
    const data = res.data || {}
    if (data.success === false) {
      uni.showToast({ title: resolveAgentErrorMessage(data, '采纳失败'), icon: 'none' })
      return
    }
    todoId = data.todoId || todoId
    await loadClosureMetrics()
  } catch (e) {
    uni.showToast({ title: resolveAgentErrorMessage(e, '采纳失败'), icon: 'none' })
    return
  }

  const prefill = await buildFollowPrefillPayload(customerId, todoId, draft)
  uni.setStorageSync('salesAgentFollowPrefill', prefill)
  addActionAssistantMessage(`已准备正式跟进记录：${selectedCustomer.value?.customerName || draft?.customerName || '当前客户'}。请在跟进表单中确认后提交。`)
  uni.navigateTo({
    url: `/pages/customer/follow-add?customerId=${encodeURIComponent(String(customerId))}&agentPrefill=1`
  })
}

async function buildFollowPrefillPayload(customerId, todoId, draft) {
  const fallback = {
    customerId,
    todoId,
    followType: resolveFollowTypeValue(draft?.followType),
    followContent: draft?.draftContent || draft?.suggestedScript || buildDraftText(draft),
    nextFollowDate: normalizeDateOnly(draft?.nextFollowTime || draft?.nextFollowTimeText),
    source: 'sales_agent_draft'
  }
  if (!todoId) return fallback
  try {
    const res = await getSalesAgentFollowPrefill({ customerId, todoId })
    const data = res.data || {}
    return {
      ...fallback,
      customerId: data.customerId || customerId,
      todoId: data.todoId || todoId,
      followType: resolveFollowTypeValue(data.followType ?? data.suggestedFollowType ?? fallback.followType),
      followContent: data.followContent || data.content || data.suggestedContent || fallback.followContent,
      nextFollowDate: normalizeDateOnly(data.nextFollowTime || data.nextFollowDate || fallback.nextFollowDate),
      source: 'sales_agent_prefill'
    }
  } catch (e) {
    return fallback
  }
}

function resolveFollowTypeValue(value) {
  if (value === 0 || value === 1 || value === 2) return value
  const text = String(value || '').toLowerCase()
  if (text.includes('电话') || text.includes('phone') || text.includes('call')) return 0
  if (text.includes('拜访') || text.includes('visit') || text.includes('到访')) return 1
  return 2
}

function normalizeDateOnly(value) {
  if (!value) return ''
  const text = String(value)
  const match = text.match(/\d{4}[-/]\d{1,2}[-/]\d{1,2}/)
  if (!match) return ''
  return match[0].replace(/\//g, '-')
}

function formatAudioTitle(item) {
  if (!item) return ''
  const time = item.callTime || item.createTime || item.updateTime || ''
  const label = item.callType === 1 || item.callType === '1' ? '呼出' : (item.callType === 0 || item.callType === '0' ? '呼入' : '通话')
  return `${label}${time ? ' · ' + formatConversationTime(time) : ''}`
}

function openIgnoreSheet(item) {
  if (!item?.customerId || isPriorityIgnored(item) || isPriorityFeedbackLoading(item)) {
    if (!item?.customerId) {
      uni.showToast({ title: '缺少客户ID', icon: 'none' })
    }
    return
  }
  pendingIgnoreItem.value = item
  ignoreReason.value = 'already_contacted'
  ignoreReasonText.value = ''
  ignoreSheetVisible.value = true
}

function closeIgnoreSheet() {
  if (ignoreSubmitting.value) return
  ignoreSheetVisible.value = false
  pendingIgnoreItem.value = null
  ignoreReasonText.value = ''
}

function submitIgnoreReason() {
  ignoreRecommendation(pendingIgnoreItem.value, {
    feedbackReason: ignoreReason.value,
    feedbackReasonText: getIgnoreReasonLabel(ignoreReason.value, ignoreReasonText.value)
  })
}

async function ignoreRecommendation(item, feedback = {}) {
  if (!item?.customerId || isPriorityIgnored(item) || isPriorityFeedbackLoading(item)) {
    if (!item?.customerId) {
      uni.showToast({ title: '缺少客户ID', icon: 'none' })
    }
    return
  }
  ignoreSubmitting.value = true
  setPriorityLoading(priorityFeedbackLoading, item, true)
  const feedbackReason = feedback.feedbackReason || 'other'
  const feedbackReasonText = feedback.feedbackReasonText || getIgnoreReasonLabel(feedbackReason)
  try {
    await recordSalesAgentFeedback({
      customerId: item.customerId,
      conversationId: conversationId.value,
      runId: item.runId,
      actionType: 'today_priority_ignored',
      title: buildPriorityIgnoreTitle(item),
      content: buildPriorityIgnoreContent(item, { feedbackReason, feedbackReasonText }),
      feedbackType: 'ignored',
      feedbackReason,
      feedbackReasonText,
      createTodo: false,
      sourceType: 'today_priority',
      sourcePayload: JSON.stringify({
        ...buildPrioritySourcePayload(item),
        feedbackReason,
        feedbackReasonText
      })
    })
    patchPriorityCustomer(item.customerId, {
      feedbackIgnored: true,
      adoptionFeedbackStatus: 'ignored_today',
      feedbackReason,
      feedbackReasonText
    })
    if (drawerTab.value === 'ignored') {
      loadIgnoredFeedback()
    }
    ignoreSheetVisible.value = false
    pendingIgnoreItem.value = null
    addActionAssistantMessage(`已记录反馈：${item.customerName || '未命名客户'} 暂不跟进。原因：${feedbackReasonText || '其他'}。后续刷新今日优先客户时，起初小云会降低这类重复推荐。`)
    uni.showToast({ title: '已标记暂不跟进', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: resolveAgentErrorMessage(e, '操作失败'), icon: 'none' })
  } finally {
    ignoreSubmitting.value = false
    setPriorityLoading(priorityFeedbackLoading, item, false)
  }
}

async function restoreIgnoredFeedback(item) {
  if (!item?.customerId) {
    uni.showToast({ title: '缺少客户ID', icon: 'none' })
    return
  }
  try {
    const res = await restoreSalesAgentFeedback({
      customerId: item.customerId,
      feedbackId: item.id,
      actionId: item.actionId || item.id
    })
    const data = res.data || {}
    if (data.success === false) {
      uni.showToast({ title: data.errorMessage || '恢复失败', icon: 'none' })
      return
    }
    ignoredFeedbackRows.value = ignoredFeedbackRows.value.filter(row => String(row.customerId) !== String(item.customerId))
    patchPriorityCustomer(item.customerId, {
      feedbackIgnored: false,
      adoptionFeedbackStatus: '',
      feedbackReason: '',
      feedbackReasonText: ''
    })
    await loadPriority(true)
    addActionAssistantMessage(`已恢复推荐：${item.customerName || '未命名客户'}。刷新今日优先客户后，起初小云会重新纳入判断。`)
    uni.showToast({ title: '已恢复推荐', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: '恢复失败', icon: 'none' })
  }
}

function buildDraftText(draft) {
  if (!draft) return ''
  return [
    draft.draftContent,
    draft.customerSituation ? `客户情况：${draft.customerSituation}` : '',
    draft.followType ? `跟进方式：${draft.followType}` : '',
    draft.nextPlan ? `下一步计划：${draft.nextPlan}` : '',
    draft.nextFollowTimeText ? `下次跟进：${draft.nextFollowTimeText}` : '',
    draft.suggestedScript ? `建议话术：${draft.suggestedScript}` : ''
  ].filter(Boolean).join('\n')
}

function addActionAssistantMessage(content) {
  addMessage('assistant', content)
}

function buildPriorityTodoTitle(item) {
  return `跟进客户：${item?.customerName || '未命名客户'}`
}

function buildPriorityIgnoreTitle(item) {
  return `暂不跟进客户：${item?.customerName || '未命名客户'}`
}

function buildPriorityTodoContent(item) {
  if (!item) return ''
  return [
    `客户：${item.customerName || '未命名客户'}`,
    `优先级：${formatPriorityLevel(item.priorityLevel)}`,
    `推荐分：${item.priorityScore ?? item.aiScore ?? '-'}`,
    `沉默天数：${item.silentDays ?? '-'}`,
    `客户状态：${formatCustomerStatus(item.customerStatus)}`,
    item.conclusion ? `结论：${item.conclusion}` : '',
    item.actionType ? `建议动作类型：${item.actionType}` : '',
    item.actionDeadlineText ? `建议时限：${item.actionDeadlineText}` : '',
    `推荐原因：${firstText(item.reasons, item.llmReason || item.nextAction || '暂无推荐原因')}`,
    item.risks && item.risks.length ? `风险提示：${compactList(item.risks, 3).join('；')}` : '',
    item.evidenceFields && item.evidenceFields.length ? `依据字段：${compactList(item.evidenceFields, 3).map(formatEvidenceField).join('、')}` : '',
    item.manualCheckItems && item.manualCheckItems.length ? `人工确认项：${compactList(item.manualCheckItems, 3).join('；')}` : '',
    item.nextAction ? `建议动作：${item.nextAction}` : ''
  ].filter(Boolean).join('\n')
}

function buildPriorityIgnoreContent(item, feedback = {}) {
  if (!item) return ''
  const reasonText = feedback.feedbackReasonText || getIgnoreReasonLabel(feedback.feedbackReason)
  return [
    `客户：${item.customerName || '未命名客户'}`,
    '反馈：今日暂不跟进',
    reasonText ? `原因：${reasonText}` : '',
    `原推荐分：${item.priorityScore ?? item.aiScore ?? '-'}`,
    `原推荐原因：${firstText(item.reasons, item.llmReason || item.nextAction || '暂无推荐原因')}`
  ].filter(Boolean).join('\n')
}

function getIgnoreReasonLabel(value, fallback = '') {
  if (value === 'other' && fallback) return fallback
  const option = ignoreReasonOptions.find(item => item.value === value)
  return option ? option.label : (fallback || '其他')
}

function buildContextTodoTitle(message) {
  return `跟进客户：${resolveContextCustomerName(message)}`
}

function buildContextTodoContent(message) {
  const content = normalizePlainText(message?.content)
  const sections = [
    ['客户', resolveContextCustomerName(message)],
    ['客户现状', extractContextSection(content, '客户现状')],
    ['关键判断', extractContextSection(content, '关键判断')],
    ['今日动作', extractContextSection(content, '今天动作')],
    ['跟进风险', extractContextSection(content, '跟进风险')],
    ['人工确认', extractContextSection(content, '需人工确认')],
    ['建议话术', extractContextSection(content, '建议话术')]
  ]
  const lines = sections
    .filter(([, value]) => !isBlankText(value))
    .map(([label, value]) => `${label}：${value}`)
  if (!lines.some(line => line.startsWith('今日动作：'))) {
    lines.push('今日动作：请按单客户分析方案完成一次有效跟进，并在完成后补充正式跟进记录。')
  }
  return lines.join('\n')
}

function buildContextSourcePayload(message) {
  const result = message?.toolResult || {}
  const customer = resolveContextCustomer(message)
  const customerAi = result.customerAi || {}
  const content = normalizePlainText(message?.content)
  return {
    customerId: resolveContextCustomerId(message),
    customerName: resolveContextCustomerName(message),
    customerStatus: customer.customerStatus ?? null,
    isInPool: customer.isInPool ?? customer.inPool ?? null,
    aiLevel: customerAi.aiLevel || '',
    riskLevel: customerAi.riskLevel || '',
    todayAction: extractContextSection(content, '今天动作'),
    risks: splitContextItems(extractContextSection(content, '跟进风险'), 5),
    manualCheckItems: splitContextItems(extractContextSection(content, '需人工确认'), 5),
    suggestedScript: extractContextSection(content, '建议话术')
  }
}

function resolveContextCustomer(message) {
  return (message?.toolResult || {}).customer || {}
}

function resolveContextCustomerId(message) {
  const customer = resolveContextCustomer(message)
  return customer.customerId || customer.id || message?.customerId || selectedCustomerId.value || null
}

function resolveContextCustomerName(message) {
  const customer = resolveContextCustomer(message)
  return customer.customerName || customer.name || selectedCustomer.value?.customerName || '未命名客户'
}

function extractContextSection(content, label) {
  const normalized = normalizePlainText(content)
  if (!normalized || !label) return ''
  const lines = normalized.split(/\n/)
  const collected = []
  let collecting = false
  for (const rawLine of lines) {
    const line = cleanContextLine(rawLine)
    if (!collecting) {
      const value = extractLabeledValue(line, label)
      if (value !== null) {
        collecting = true
        if (value) collected.push(value)
      }
      continue
    }
    if (isContextSectionStart(line)) break
    if (line) collected.push(line)
  }
  return collected.join('\n').trim()
}

function extractLabeledValue(line, label) {
  if (!line || !label || !line.startsWith(label)) return null
  const suffix = line.slice(label.length).trim()
  if (!suffix) return ''
  if (suffix.startsWith('：') || suffix.startsWith(':')) {
    return suffix.slice(1).trim()
  }
  return null
}

function isContextSectionStart(line) {
  return CONTEXT_SECTION_LABELS.some(label => extractLabeledValue(line, label) !== null)
}

function cleanContextLine(line) {
  let text = String(line || '').trim()
  while (text.startsWith('#')) {
    text = text.slice(1).trim()
  }
  if (/^[-*+]\s+/.test(text)) {
    text = text.slice(2).trim()
  }
  if (text.startsWith('•')) {
    text = text.slice(1).trim()
  }
  return text.replace(/^\d+[\.)、）]\s*/, '').trim()
}

function splitContextItems(value, limit = 5) {
  return normalizePlainText(value)
    .split(/[；;\n]/)
    .map(item => item.trim())
    .filter(Boolean)
    .slice(0, limit)
}

function normalizePlainText(value) {
  return String(value || '').replace(/\r\n/g, '\n').replace(/\r/g, '\n').trim()
}

function isBlankText(value) {
  return normalizePlainText(value).length === 0
}

function buildPrioritySourcePayload(item) {
  return {
    customerId: item?.customerId || null,
    customerName: item?.customerName || '',
    priorityLevel: item?.priorityLevel || '',
    priorityScore: item?.priorityScore ?? item?.aiScore ?? null,
    ruleScore: item?.ruleScore ?? null,
    silentDays: item?.silentDays ?? null,
    customerStatus: item?.customerStatus ?? null,
    recommendationSource: item?.recommendationSource || '',
    risks: compactList(item?.risks, 5),
    evidenceFields: compactList(item?.evidenceFields, 5),
    conclusion: item?.conclusion || '',
    actionType: item?.actionType || '',
    actionDeadlineText: item?.actionDeadlineText || '',
    manualCheckItems: compactList(item?.manualCheckItems, 5),
    reason: firstText(item?.reasons, item?.llmReason || item?.nextAction || ''),
    nextAction: item?.nextAction || ''
  }
}

function resolveAgentErrorMessage(error, fallback) {
  const raw = String(error?.errorMessage || error?.message || error?.msg || error || '')
  if (!raw || raw === '500') return fallback
  return raw.length > 24 ? fallback : raw
}

function compactList(values, limit = 2) {
  return Array.isArray(values) ? values.filter(Boolean).slice(0, limit) : []
}

function applyTrustMetadata(target, source) {
  if (!target || !source) return
  ;['evidenceFields', 'missingInfo', 'manualCheckItems', 'riskWarnings'].forEach(field => {
    if (Array.isArray(source[field])) {
      target[field] = source[field].filter(Boolean)
    }
  })
  if (Array.isArray(source.risks)) {
    target.risks = source.risks.filter(Boolean)
  }
  if (source.confidenceLevel) {
    target.confidenceLevel = source.confidenceLevel
  }
}

function hasTrustMetadata(item) {
  if (!item) return false
  return compactList(item.evidenceFields, 1).length > 0
    || compactList(item.missingInfo, 1).length > 0
    || compactList(item.manualCheckItems, 1).length > 0
    || compactList(item.riskWarnings, 1).length > 0
}

function hasRecommendationHints(item) {
  if (!item) return false
  return !!item.recommendationSource
    || !!item.confidenceLevel
    || compactList(item.risks, 1).length > 0
    || compactList(item.evidenceFields, 1).length > 0
    || compactList(item.missingInfo, 1).length > 0
    || compactList(item.manualCheckItems, 1).length > 0
}

function firstText(values, fallback = '') {
  if (Array.isArray(values)) {
    const first = values.find(Boolean)
    if (first) return first
  }
  return fallback
}

function formatConfidenceLevel(level) {
  const map = {
    high: '依据充分',
    medium: '部分依据',
    low: '依据不足，建议复核'
  }
  return map[level] || '待复核'
}

function formatEvidenceField(field) {
  const map = {
    aiScore: 'AI评分',
    aiLevel: 'AI等级',
    riskLevel: '风险等级',
    daysSinceLastFollow: '沉默天数',
    silentDays: '沉默天数',
    customerStatus: '客户状态',
    isInPool: '公海状态',
    customer: '客户资料',
    customerAi: 'AI画像',
    recentFollows: '最近跟进',
    recentAudioSummaries: '最近通话摘要',
    targetAudio: '指定通话',
    'customer.lastFollowTime': '最近跟进',
    'customer.intention': '客户意向',
    'customerAi.aiScore': 'AI评分',
    'customerAi.riskLevel': 'AI风险',
    'agentAction.adoptedTime': '最近采纳',
    'agentAction.ignoredTime': '暂不跟进'
  }
  return map[field] || field
}

function formatCustomerStatus(status) {
  const value = status == null ? '' : String(status)
  const map = {
    0: '未成交',
    1: '跟进中',
    2: '已成交',
    potential: '潜在客户',
    intended: '意向客户',
    deal: '已成交'
  }
  return map[value] || '状态待确认'
}

function toolNameText(name) {
  const map = {
    recommendTodayPriority: '今日优先推荐',
    queryCustomerContext: '客户上下文',
    generateFollowDraft: '跟进草稿'
  }
  return map[name] || name
}

function formatConversationTime(value) {
  if (!value) return ''
  const date = new Date(String(value).replace(/-/g, '/'))
  if (Number.isNaN(date.getTime())) return ''
  const now = new Date()
  if (now.toDateString() === date.toDateString()) {
    return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
  }
  return `${date.getMonth() + 1}/${date.getDate()}`
}

onPullDownRefresh(async () => {
  await loadAgent(true)
  uni.stopPullDownRefresh()
})
</script>

<style lang="scss" scoped>
.agent-screen {
  min-height: 100vh;
  background: #EFF4FA;
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.ambient-blob {
  position: fixed;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
  z-index: 0;
}
.blob-a { width: 72vw; height: 72vw; right: -24vw; top: -12vh; background: rgba(154,209,224,0.32); }
.blob-b { width: 66vw; height: 66vw; left: -28vw; top: 30vh; background: rgba(191,162,219,0.22); }

.app-bar {
  position: relative;
  z-index: 4;
}
.app-bar-inner {
  height: 56px;
  padding: 0 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.icon-btn,
.status-dot-btn {
  width: 42px;
  height: 42px;
  border-radius: 21px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.hamburger {
  font-size: 28px;
  line-height: 1;
  color: #20252D;
}
.title-wrap {
  text-align: center;
  max-width: 58vw;
}
.app-title {
  display: block;
  font-size: 22px;
  font-weight: 800;
  color: #20252D;
}
.app-subtitle {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  font-weight: 700;
  color: #7D8795;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.status-dot-btn {
  background: rgba(255,255,255,0.56);
  border: 1px solid rgba(255,255,255,0.86);
  &.disabled .status-dot { background: var(--warning); }
}
.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--success);
  box-shadow: 0 0 0 5px rgba(16,185,129,0.12);
}

.content-scroll {
  flex: 1;
  min-height: 0;
  position: relative;
  z-index: 2;
}
.content-inner {
  padding: 14px 20px 136px;
}
.notice-card {
  padding: 16px;
  border-radius: 24px;
  background: rgba(255,255,255,0.72);
  border: 1px solid rgba(255,255,255,0.86);
  box-shadow: var(--shadow-sm);
}
.notice-title {
  display: block;
  font-size: 15px;
  font-weight: 800;
  color: var(--text-title);
}
.notice-desc {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-secondary);
}

.welcome-panel {
  padding-top: 42px;
  padding-bottom: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.welcome-kicker {
  display: block;
  font-size: 26px;
  font-weight: 700;
  color: #20252D;
  line-height: 1.2;
  text-align: center;
}
.welcome-title {
  display: block;
  margin-top: 8px;
  max-width: 620rpx;
  font-size: 34px;
  font-weight: 900;
  color: #151A22;
  line-height: 1.16;
  text-align: center;
}
.capability-grid {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  margin-top: 26px;
}
.capability-chip {
  min-height: 44px;
  padding: 0 20px;
  border-radius: 22px;
  background: rgba(255,255,255,0.92);
  display: inline-flex;
  align-items: center;
  gap: 12px;
  box-shadow: 0 6px 20px rgba(130,146,166,0.08);
  &:active { transform: scale(0.98); }
}
.cap-icon {
  font-size: 19px;
}
.cap-title {
  font-size: 15px;
  font-weight: 700;
  color: #4B5563;
}

.priority-strip {
  padding: 10px;
  border-radius: 22px;
  background: rgba(255,255,255,0.62);
  border: 1px solid rgba(255,255,255,0.82);
  box-shadow: var(--shadow-sm);
}
.active-context-strip {
  min-height: 58px;
  margin-bottom: 12px;
  padding: 10px 12px;
  border-radius: 22px;
  background: rgba(255,255,255,0.66);
  border: 1px solid rgba(255,255,255,0.84);
  box-shadow: var(--shadow-sm);
  display: flex;
  align-items: center;
  gap: 10px;
}
.active-context-main {
  flex: 1;
  min-width: 0;
}
.active-context-label,
.active-context-name {
  display: block;
}
.active-context-label {
  font-size: 11px;
  font-weight: 800;
  color: var(--text-muted);
}
.active-context-name {
  margin-top: 3px;
  font-size: 15px;
  font-weight: 900;
  color: var(--text-title);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.active-context-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}
.context-action {
  min-height: 34px;
  padding: 0 11px;
  border-radius: 15px;
  background: rgba(255,255,255,0.88);
  color: var(--text-body);
  font-size: 12px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.context-action.primary {
  background: #20252D;
  color: #fff;
}
.strip-head,
.strip-left,
.strip-actions,
.priority-pill,
.draft-actions {
  display: flex;
  align-items: center;
}
.strip-head {
  justify-content: space-between;
}
.strip-left {
  gap: 8px;
}
.strip-title {
  font-size: 15px;
  font-weight: 900;
  color: var(--text-title);
}
.strip-count,
.chevron {
  font-size: 12px;
  font-weight: 700;
  color: var(--text-muted);
}
.strip-actions {
  gap: 10px;
}
.mini-refresh {
  padding: 5px 9px;
  border-radius: 12px;
  background: var(--brand-bg);
  color: var(--text-title);
  font-size: 11px;
  font-weight: 800;
}
.priority-scroll {
  margin-top: 8px;
  white-space: nowrap;
}
.priority-list {
  display: flex;
  gap: 10px;
}
.priority-pill {
  width: 202px;
  height: 58px;
  padding: 0 10px 0 14px;
  border-radius: 18px;
  background: rgba(255,255,255,0.88);
  border: 1px solid rgba(255,255,255,0.92);
  box-sizing: border-box;
  gap: 10px;
  &.active {
    border-color: var(--brand);
    box-shadow: 0 8px 18px rgba(191,162,219,0.16);
  }
}
.pill-main {
  flex: 1;
  min-width: 0;
}
.pill-name {
  display: block;
  font-size: 14px;
  font-weight: 800;
  color: var(--text-title);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pill-meta {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: var(--text-muted);
}
.pill-action {
  padding: 7px 10px;
  border-radius: 14px;
  background: var(--brand);
  color: #fff;
  font-size: 12px;
  font-weight: 800;
}
.priority-empty {
  margin-top: 10px;
  padding: 10px;
  color: var(--text-muted);
  font-size: 13px;
}

.chat-panel {
  margin-top: 18px;
}
.message-row {
  display: flex;
  margin-bottom: 12px;
  &.user { justify-content: flex-end; }
  &.assistant { justify-content: flex-start; }
}
.message-bubble {
  max-width: 84%;
  padding: 13px 15px;
  border-radius: 20px;
  background: rgba(255,255,255,0.78);
  border: 1px solid rgba(255,255,255,0.84);
  box-shadow: var(--shadow-sm);
}
.message-bubble.streaming {
  border-color: rgba(154,209,224,0.72);
}
.message-row.user .message-bubble {
  background: #20252D;
  border-color: transparent;
  .message-text,
  .segment-heading,
  .segment-list,
  .segment-paragraph {
    color: #fff;
  }
  .segment-keypoint {
    background: rgba(255,255,255,0.12);
    color: #fff;
  }
  .segment-divider {
    background: rgba(255,255,255,0.18);
  }
}
.message-text {
  font-size: 14px;
  line-height: 1.68;
  color: var(--text-body);
}
.message-segment {
  margin-top: 7px;
  text {
    color: inherit;
    font-size: inherit;
    line-height: inherit;
  }
}
.message-segment:first-child {
  margin-top: 0;
}
.segment-heading {
  margin-top: 10px;
  color: var(--text-title);
  font-size: 15px;
  font-weight: 900;
  line-height: 1.45;
}
.segment-keypoint {
  padding: 8px 10px;
  border-radius: 12px;
  background: rgba(154,209,224,0.13);
  color: var(--text-title);
  font-size: 13px;
  font-weight: 800;
}
.segment-list {
  padding-left: 8px;
  color: var(--text-body);
  font-size: 13px;
}
.segment-paragraph {
  color: var(--text-body);
  font-size: 14px;
}
.segment-divider {
  height: 1px;
  margin: 12px 0;
  background: rgba(154,209,224,0.28);
}
.typing text {
  font-size: 13px;
  color: var(--text-muted);
}
.stream-status {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 24px;
  text {
    font-size: 13px;
    color: var(--text-muted);
  }
}
.stream-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--brand);
  box-shadow: 0 0 0 0 rgba(154,209,224,0.38);
  animation: streamPulse 1.2s ease-in-out infinite;
}
.tool-tag {
  display: inline-flex;
  margin-top: 10px;
  padding: 5px 9px;
  border-radius: 12px;
  background: var(--info-bg);
  color: var(--info);
  font-size: 11px;
  font-weight: 800;
}
.reasoning-card,
.tool-card,
.draft-card {
  margin-top: 12px;
  padding: 12px;
  border-radius: 16px;
  background: var(--bg-inset);
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
}
.section-title-wrap {
  flex: 1;
  min-width: 0;
}
.section-title {
  display: block;
  font-size: 13px;
  font-weight: 900;
  color: var(--text-title);
}
.section-subtitle {
  font-size: 11px;
  font-weight: 800;
  color: var(--text-muted);
}
.result-text {
  margin-top: 12px;
}
.result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}
.reasoning-step {
  display: flex;
  gap: 9px;
  padding: 8px 0;
}
.reasoning-dot {
  width: 8px;
  height: 8px;
  margin-top: 6px;
  border-radius: 50%;
  background: var(--brand);
  flex-shrink: 0;
}
.reasoning-step:last-child .reasoning-dot {
  box-shadow: 0 0 0 4px rgba(154,209,224,0.15);
}
.reasoning-step.active .reasoning-dot {
  animation: streamPulse 1.2s ease-in-out infinite;
}
.reasoning-card.complete .reasoning-dot {
  background: rgba(154,209,224,0.72);
  animation: none;
}
.reasoning-main {
  flex: 1;
  min-width: 0;
}
.reasoning-title,
.tool-priority-name,
.draft-label,
.context-label {
  display: block;
  font-size: 12px;
  font-weight: 900;
  color: var(--text-title);
}
.reasoning-content,
.tool-desc,
.draft-content,
.context-value {
  display: block;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-body);
  white-space: pre-wrap;
}
.trust-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}
.trust-strip.compact {
  margin-top: 8px;
}
.trust-chip {
  padding: 4px 7px;
  border-radius: 10px;
  background: rgba(154,209,224,0.16);
  color: #277187;
  font-size: 10px;
  font-weight: 800;
  line-height: 1.2;
}
.trust-chip.strong {
  background: rgba(16,185,129,0.14);
  color: #059669;
}
.trust-chip.warn {
  background: rgba(245,158,11,0.16);
  color: #B45309;
}
.trust-chip.muted {
  background: rgba(107,114,128,0.12);
  color: #6B7280;
}
.trust-chip.danger {
  background: rgba(239,68,68,0.12);
  color: #DC2626;
}
.tool-priority-item {
  padding: 12px 0;
  border-top: 1px solid rgba(226,232,240,0.92);
}
.tool-priority-item:first-of-type {
  border-top: 0;
  padding-top: 0;
}
.tool-priority-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}
.priority-rank {
  width: 32px;
  height: 32px;
  border-radius: 16px;
  background: #E9EEF8;
  color: #20252D;
  font-size: 14px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.priority-rank.level-high {
  background: rgba(239,68,68,0.13);
  color: #DC2626;
}
.priority-rank.level-medium {
  background: rgba(245,158,11,0.15);
  color: #B45309;
}
.priority-rank.level-low {
  background: rgba(14,165,233,0.12);
  color: #0284C7;
}
.tool-priority-main {
  flex: 1;
  min-width: 0;
}
.tool-priority-name,
.tool-priority-meta {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tool-priority-meta {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: var(--text-muted);
}
.tool-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}
.tool-btn {
  flex: 1;
  min-height: 32px;
  border-radius: 14px;
  background: #fff;
  color: var(--text-body);
  font-size: 11px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.tool-btn.primary {
  background: var(--brand);
  color: #fff;
}
.tool-btn.success {
  background: rgba(16,185,129,0.14);
  color: #059669;
}
.tool-btn.ghost {
  background: transparent;
  color: var(--text-muted);
}
.tool-btn.disabled {
  opacity: 0.55;
}
.mini-action {
  flex-shrink: 0;
  min-height: 30px;
  padding: 0 11px;
  border-radius: 14px;
  background: #fff;
  color: var(--text-body);
  font-size: 11px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.mini-action.success {
  background: rgba(16,185,129,0.14);
  color: #059669;
}
.mini-action.disabled {
  opacity: 0.55;
}
.context-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.context-cell {
  padding: 10px;
  border-radius: 12px;
  background: rgba(255,255,255,0.7);
}
.context-value {
  margin-top: 4px;
  font-weight: 800;
}
.draft-section,
.draft-two-col {
  margin-top: 10px;
}
.draft-section:first-of-type {
  margin-top: 0;
}
.draft-label {
  margin-bottom: 4px;
  color: var(--text-muted);
}
.draft-two-col {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.draft-mini {
  padding: 10px;
  border-radius: 12px;
  background: rgba(255,255,255,0.68);
}
.draft-actions {
  gap: 8px;
  margin-top: 12px;
}
.draft-btn {
  flex: 1;
  height: 34px;
  border-radius: 15px;
  background: #fff;
  color: var(--text-body);
  font-size: 12px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  &.primary {
    background: var(--brand);
    color: #fff;
  }
  &.strong {
    background: #20252D;
    color: #fff;
  }
}
.suggestion-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.suggestion-chip {
  max-width: 100%;
  padding: 7px 10px;
  border-radius: 14px;
  background: rgba(255,255,255,0.74);
  color: var(--text-body);
  font-size: 12px;
  font-weight: 800;
  line-height: 1.35;
}
.chat-bottom {
  height: 2px;
}

.composer-wrap {
  position: fixed;
  left: 0;
  right: 0;
  bottom: calc(62px + env(safe-area-inset-bottom));
  z-index: 998;
  padding: 10px 14px;
  background: linear-gradient(180deg, rgba(239,244,250,0), rgba(239,244,250,0.94) 34%, #EFF4FA);
}
.composer {
  min-height: 64px;
  border-radius: 30px;
  background: rgba(255,255,255,0.96);
  box-shadow: 0 -2px 22px rgba(72,86,103,0.12);
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 10px 10px;
}
.send-btn {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}
.composer-input {
  flex: 1;
  min-width: 0;
  min-height: 40px;
  max-height: 116px;
  padding: 9px 0;
  box-sizing: border-box;
  font-size: 15px;
  line-height: 22px;
  color: var(--text-title);
  overflow-y: auto;
  word-break: break-word;
}
.send-btn {
  min-width: 54px;
  height: 40px;
  padding: 0 12px;
  border-radius: 20px;
  background: #E9EEF8;
  text {
    color: #20252D;
    font-size: 13px;
    font-weight: 900;
  }
  &.disabled {
    opacity: 0.45;
  }
}

.sheet-mask {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: flex;
  align-items: flex-end;
  background: rgba(15,23,42,0.36);
}
.ignore-sheet {
  width: 100%;
  padding: 10px 20px calc(22px + env(safe-area-inset-bottom));
  border-radius: 26px 26px 0 0;
  background: #EFF4FA;
  box-shadow: 0 -12px 36px rgba(15,23,42,0.16);
  box-sizing: border-box;
}
.sheet-handle {
  width: 42px;
  height: 4px;
  margin: 0 auto 16px;
  border-radius: 4px;
  background: rgba(32,37,45,0.18);
}
.sheet-head {
  margin-bottom: 14px;
}
.sheet-title,
.sheet-subtitle {
  display: block;
}
.sheet-title {
  font-size: 18px;
  font-weight: 900;
  color: #20252D;
}
.sheet-subtitle {
  margin-top: 4px;
  font-size: 13px;
  font-weight: 700;
  color: #7D8795;
}
.ignore-reason-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px;
}
.ignore-reason-option {
  min-height: 42px;
  padding: 0 12px;
  border-radius: 16px;
  background: rgba(255,255,255,0.84);
  color: #303846;
  font-size: 13px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ignore-reason-option.active {
  background: #20252D;
  color: #fff;
}
.ignore-reason-input {
  width: 100%;
  height: 46px;
  margin-top: 12px;
  padding: 0 14px;
  border-radius: 17px;
  background: rgba(255,255,255,0.92);
  color: #20252D;
  font-size: 14px;
  box-sizing: border-box;
}
.sheet-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}
.sheet-btn {
  flex: 1;
  height: 44px;
  border-radius: 19px;
  background: rgba(255,255,255,0.82);
  color: #303846;
  font-size: 14px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.sheet-btn.primary {
  background: var(--brand);
  color: #fff;
}
.sheet-btn.disabled {
  opacity: 0.55;
}
.audio-sheet {
  max-height: 72vh;
}
.audio-list {
  max-height: 44vh;
  min-height: 140px;
}
.audio-item {
  padding: 12px 0;
  border-bottom: 1px solid rgba(255,255,255,0.64);
  display: flex;
  align-items: center;
  gap: 10px;
}
.audio-item.active {
  padding-left: 10px;
  padding-right: 10px;
  border-radius: 16px;
  background: rgba(255,255,255,0.74);
  border-bottom-color: transparent;
}
.audio-item-main {
  flex: 1;
  min-width: 0;
}
.audio-title,
.audio-desc {
  display: block;
}
.audio-title {
  font-size: 14px;
  font-weight: 900;
  color: #20252D;
}
.audio-desc {
  margin-top: 5px;
  font-size: 12px;
  line-height: 1.5;
  color: #7D8795;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.audio-check {
  flex-shrink: 0;
  min-width: 44px;
  height: 28px;
  border-radius: 14px;
  background: rgba(154,209,224,0.18);
  color: #277187;
  font-size: 12px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.sheet-empty {
  padding: 22px 0;
  color: #7D8795;
  font-size: 13px;
  text-align: center;
}

.drawer-panel {
  height: 100vh;
  background: #EFF4FA;
  padding: 0 24px calc(24px + env(safe-area-inset-bottom));
  box-sizing: border-box;
}
.drawer-search {
  height: 56px;
  margin-top: 20px;
  border-radius: 28px;
  background: rgba(255,255,255,0.94);
  display: flex;
  align-items: center;
  padding: 0 18px;
  gap: 12px;
  flex-shrink: 0;
}
.search-icon {
  font-size: 28px;
  color: #20252D;
}
.search-input {
  flex: 1;
  font-size: 16px;
  color: #20252D;
}
.drawer-action,
.drawer-menu-item,
.conversation-item {
  border-radius: 18px;
  &:active {
    background: rgba(255,255,255,0.72);
  }
}
.drawer-action {
  margin-top: 26px;
  height: 48px;
  display: flex;
  align-items: center;
  gap: 14px;
  color: #20252D;
  font-size: 16px;
  font-weight: 800;
  flex-shrink: 0;
}
.drawer-action-icon {
  font-size: 24px;
}
.agent-health-card {
  margin-top: 14px;
  padding: 14px;
  border-radius: 20px;
  background: rgba(255,255,255,0.82);
  border: 1px solid rgba(255,255,255,0.9);
  box-shadow: var(--shadow-sm);
  flex-shrink: 0;
}
.health-head,
.health-grid,
.llm-status-row,
.drawer-segment,
.ignored-item {
  display: flex;
  align-items: center;
}
.health-head {
  justify-content: space-between;
}
.health-title {
  font-size: 14px;
  font-weight: 900;
  color: #20252D;
}
.health-refresh {
  font-size: 12px;
  font-weight: 800;
  color: #7D8795;
}
.health-grid {
  gap: 8px;
  margin-top: 12px;
}
.health-item {
  flex: 1;
  min-width: 0;
  padding: 10px 8px;
  border-radius: 14px;
  background: rgba(239,244,250,0.82);
}
.health-value,
.health-label {
  display: block;
  text-align: center;
}
.health-value {
  font-size: 18px;
  font-weight: 900;
  color: #20252D;
}
.health-label {
  margin-top: 2px;
  font-size: 11px;
  font-weight: 800;
  color: #7D8795;
}
.llm-status-row {
  gap: 8px;
  margin-top: 12px;
  font-size: 12px;
  font-weight: 800;
  color: #7D8795;
}
.llm-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10B981;
  box-shadow: 0 0 0 5px rgba(16,185,129,0.12);
  flex-shrink: 0;
}
.llm-dot.off {
  background: #F59E0B;
  box-shadow: 0 0 0 5px rgba(245,158,11,0.14);
}
.drawer-section-title {
  margin-top: 30px;
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 900;
  color: #20252D;
  flex-shrink: 0;
}
.drawer-menu-item {
  height: 46px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #303846;
  font-size: 15px;
  font-weight: 700;
  flex-shrink: 0;
}
.drawer-arrow {
  font-size: 26px;
  color: #7D8795;
}
.drawer-segment {
  height: 40px;
  padding: 4px;
  margin-bottom: 12px;
  border-radius: 20px;
  background: rgba(255,255,255,0.64);
  flex-shrink: 0;
}
.segment-item {
  flex: 1;
  height: 32px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #7D8795;
  font-size: 13px;
  font-weight: 900;
}
.segment-item.active {
  background: #FFFFFF;
  color: #20252D;
  box-shadow: 0 4px 12px rgba(72,86,103,0.08);
}
.conversation-list {
  padding-bottom: 8px;
  box-sizing: border-box;
}
.conversation-item {
  padding: 12px 0;
  display: flex;
  align-items: center;
  gap: 10px;
}
.conversation-item.active {
  background: rgba(255,255,255,0.78);
  padding-left: 12px;
  padding-right: 12px;
}
.conversation-main {
  flex: 1;
  min-width: 0;
}
.conversation-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #303846;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conversation-time {
  display: block;
  margin-top: 5px;
  font-size: 12px;
  color: #7D8795;
}
.conversation-archive {
  flex-shrink: 0;
  padding: 5px 8px;
  border-radius: 10px;
  background: rgba(255,255,255,0.76);
  color: #7D8795;
  font-size: 11px;
  font-weight: 800;
}
.ignored-item {
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid rgba(255,255,255,0.62);
}
.ignored-main {
  flex: 1;
  min-width: 0;
}
.ignored-title,
.ignored-desc {
  display: block;
}
.ignored-title {
  font-size: 15px;
  font-weight: 800;
  color: #303846;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ignored-desc {
  margin-top: 5px;
  font-size: 12px;
  color: #7D8795;
}
.restore-btn {
  flex-shrink: 0;
  min-width: 48px;
  height: 30px;
  padding: 0 10px;
  border-radius: 15px;
  background: #20252D;
  color: #FFFFFF;
  font-size: 12px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
}
.drawer-empty {
  padding: 16px 0;
  color: #7D8795;
  font-size: 13px;
}
.drawer-load-more {
  height: 44px;
  margin: 10px 0 6px;
  border-radius: 22px;
  background: rgba(255,255,255,0.84);
  border: 1px solid rgba(255,255,255,0.92);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #303846;
  font-size: 13px;
  font-weight: 900;
  box-shadow: 0 4px 14px rgba(72,86,103,0.08);
  &:active {
    background: rgba(255,255,255,0.62);
  }
}

.dark-mode {
  &.agent-screen,
  .drawer-panel {
    background: #141118;
  }
  .app-title,
  .hamburger,
  .welcome-kicker,
  .welcome-title,
  .strip-title,
  .drawer-section-title,
  .drawer-action,
  .drawer-menu-item,
  .drawer-load-more,
  .conversation-title,
  .ignored-title,
  .health-title,
  .health-value {
    color: var(--text-title);
  }
  .app-subtitle,
  .strip-count,
  .chevron,
  .conversation-time,
  .drawer-empty,
  .ignored-desc,
  .health-label,
  .health-refresh,
  .llm-status-row {
    color: var(--text-muted);
  }
  .notice-card,
  .capability-chip,
  .active-context-strip,
  .context-action,
  .priority-strip,
  .priority-pill,
  .message-bubble,
  .context-cell,
  .draft-mini,
  .tool-btn,
  .mini-action,
  .drawer-search,
  .composer,
  .conversation-item.active,
  .conversation-archive,
  .drawer-load-more,
  .agent-health-card,
  .drawer-segment,
  .health-item,
  .suggestion-chip {
    background: rgba(26,22,32,0.86);
    border-color: rgba(255,255,255,0.08);
  }
  .segment-item.active {
    background: rgba(255,255,255,0.08);
    color: var(--text-title);
  }
  .composer-wrap {
    background: linear-gradient(180deg, rgba(20,17,24,0), rgba(20,17,24,0.92) 34%, #141118);
  }
  .send-btn,
  .draft-btn {
    background: rgba(255,255,255,0.08);
    text,
    & {
      color: var(--text-title);
    }
  }
  .message-row.user .message-bubble,
  .draft-btn.strong {
    background: #EBE5F0;
    .message-text,
    & {
      color: #141118;
    }
  }
  .draft-card {
    background: rgba(34,28,41,0.92);
  }
  .reasoning-card,
  .tool-card {
    background: rgba(34,28,41,0.86);
  }
  .ignore-sheet {
    background: #141118;
  }
  .sheet-title {
    color: var(--text-title);
  }
  .sheet-subtitle {
    color: var(--text-muted);
  }
  .sheet-handle {
    background: rgba(255,255,255,0.18);
  }
  .ignore-reason-option,
  .audio-item.active,
  .ignore-reason-input,
  .sheet-btn {
    background: rgba(255,255,255,0.08);
    color: var(--text-title);
  }
  .audio-title {
    color: var(--text-title);
  }
  .audio-desc,
  .sheet-empty {
    color: var(--text-muted);
  }
  .context-action.primary,
  .audio-check {
    background: #EBE5F0;
    color: #141118;
  }
  .ignore-reason-option.active {
    background: #EBE5F0;
    color: #141118;
  }
}

@keyframes streamPulse {
  0%, 100% {
    transform: scale(0.92);
    box-shadow: 0 0 0 0 rgba(154,209,224,0.36);
  }
  50% {
    transform: scale(1.1);
    box-shadow: 0 0 0 7px rgba(154,209,224,0);
  }
}
</style>
