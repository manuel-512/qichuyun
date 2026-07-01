<template>
  <div class="app-container sales-agent-chat-page" :class="{ 'sales-agent-chat-page--no-context': !displayCurrentCustomer }">
    <section class="sales-agent-hero">
      <div class="sales-agent-titlebar">
        <div>
          <h1>AI 销售副驾 <el-tag class="agent-open-tag" size="small" :type="agentEnabled ? 'success' : 'info'">{{ agentEnabled ? '已开放' : '未开放' }}</el-tag></h1>
          <p>把客户跟进、话术生成和复盘串成一个闭环</p>
        </div>
        <el-button class="hero-refresh-btn" icon="Refresh" :disabled="!agentEnabled" :loading="priorityLoading" @click="loadTodayPriority(true)">刷新建议</el-button>
      </div>

      <div class="sales-agent-kpi-grid">
        <article class="sales-kpi-card kpi-purple">
          <span class="kpi-icon"><el-icon><OfficeBuilding /></el-icon></span>
          <div>
            <p>优先客户</p>
            <strong>{{ priorityCustomerCount }}</strong>
            <small>来自今日推荐</small>
          </div>
        </article>
        <article class="sales-kpi-card kpi-orange">
          <span class="kpi-icon"><el-icon><UserFilled /></el-icon></span>
          <div>
            <p>高意向客户</p>
            <strong>{{ highIntentCount }}</strong>
            <small>按推荐等级</small>
          </div>
        </article>
        <article class="sales-kpi-card kpi-blue">
          <span class="kpi-icon"><el-icon><DocumentChecked /></el-icon></span>
          <div>
            <p>已生成草稿</p>
            <strong>{{ generatedDraftCount }}</strong>
            <small>来自对话/采纳</small>
          </div>
        </article>
        <article class="sales-kpi-card kpi-red kpi-card-clickable" role="button" tabindex="0" @click="openApprovalDialog" @keydown.enter.prevent="openApprovalDialog">
          <span class="kpi-icon"><el-icon><Suitcase /></el-icon></span>
          <div>
            <p>待确认事项</p>
            <strong>{{ approvalRows.length }}</strong>
            <small>来自人工确认</small>
          </div>
        </article>
      </div>
    </section>

    <aside class="agent-sidebar">
      <div class="sidebar-header">
        <p>客户跟进工作台</p>
        <h2>起初小云</h2>
      </div>
      <el-button class="new-chat-btn" type="primary" plain icon="Plus" @click="startNewChat">新建对话</el-button>

      <div class="history-section">
        <div class="section-label">
          <span>历史对话</span>
          <button @click="loadConversations">刷新</button>
        </div>
        <div v-loading="conversationLoading" class="conversation-list">
          <div
            v-for="conversation in conversations"
            :key="conversation.id"
            class="conversation-item"
            :class="{ active: currentConversationId === conversation.id }"
          >
            <button class="conversation-open-btn" @click="openConversation(conversation)">
              <strong>{{ getConversationTitle(conversation) }}</strong>
              <span>{{ formatConversationTime(conversation) }}</span>
            </button>
            <el-button class="conversation-archive-btn" link type="info" size="small" icon="FolderDelete" @click.stop="archiveConversation(conversation)">归档</el-button>
          </div>
          <el-empty v-if="conversations.length === 0" description="暂无历史对话" :image-size="70" />
        </div>
      </div>

      <div class="priority-section">
        <div class="section-label">
          <span>今日优先客户</span>
          <div class="section-label-actions">
            <button :disabled="!agentEnabled" @click="openIgnoredFeedbackDialog">已暂不跟进</button>
            <button :disabled="!agentEnabled" @click="loadTodayPriority(true)">刷新</button>
          </div>
        </div>
        <div v-loading="priorityLoading" class="priority-context-list">
          <div
            v-for="(item, index) in priorityRows"
            :key="item.customerId"
            class="priority-context-item"
            :class="{ active: selectedCustomerId === item.customerId }"
            role="button"
            tabindex="0"
            @click="selectCustomerContext(item)"
            @keydown.enter.prevent="selectCustomerContext(item)"
            @keydown.space.prevent="selectCustomerContext(item)"
          >
            <span class="priority-avatar">{{ index + 1 }}</span>
            <span class="priority-card-main">
              <span class="priority-card-title">
                <strong>{{ item.customerName || '未命名客户' }}</strong>
                <em :class="'priority-label--' + (item.priorityLevel || 'unknown')">{{ formatPriorityLevel(item.priorityLevel).replace('优先级', '意向') }}</em>
              </span>
              <span class="priority-card-meta">
                {{ formatCustomerIndustry(item) }} | {{ formatCustomerScale(item) }}
              </span>
              <span class="priority-card-sub">
                {{ firstText(item.reasons, item.llmReason || item.nextAction || `上次跟进 ${formatPriorityLastFollow(item)}`) }}
              </span>
            </span>
            <span class="priority-card-actions">
              <button type="button" class="priority-action priority-action--call" @click.stop="selectCustomerContext(item)">
                电话
              </button>
              <button type="button" class="priority-action priority-action--script" :disabled="!agentEnabled" @click.stop="selectCustomerAndGenerateDraft(item)">
                话术
              </button>
            </span>
          </div>
          <el-empty v-if="priorityRows.length === 0" description="暂无推荐" :image-size="70" />
        </div>
      </div>

    </aside>

    <main class="agent-chat-main">
      <section class="agent-dialog-card">
        <div class="module-heading dialog-heading">
          <h3>与小云协作</h3>
          <el-button link type="info" icon="Delete" @click="startNewChat">清空对话</el-button>
        </div>

        <section class="copilot-action-bar" :class="{ 'is-empty': !displayCurrentCustomer, 'is-free-chat': !chatContextCustomer }">
          <div class="copilot-action-main">
            <span class="copilot-action-icon">AI</span>
            <div>
              <p>{{ chatContextCustomer ? '已带入客户上下文' : '自由对话模式' }}</p>
              <strong>{{ chatContextCustomer?.customerName || '可以直接问小云任何销售跟进问题' }}</strong>
            </div>
          </div>
          <div v-if="chatContextCustomer" class="copilot-action-tags">
            <el-tag size="small" effect="plain" type="danger">AI评分 {{ getDisplayAiScore(chatContextCustomer) }}</el-tag>
            <el-tag size="small" effect="plain" type="warning">{{ formatPriorityLastFollow(chatContextCustomer) }}</el-tag>
            <el-tag size="small" effect="plain" :type="getPriorityTagType(chatContextCustomer.priorityLevel)">{{ formatPriorityLevel(chatContextCustomer.priorityLevel) }}</el-tag>
          </div>
          <div class="copilot-action-buttons">
            <el-button v-if="!chatContextCustomer && displayCurrentCustomer" :disabled="!agentEnabled" @click="selectPreviewCustomer">带入推荐客户</el-button>
            <el-button v-else-if="chatContextCustomer" type="primary" :disabled="!agentEnabled" :loading="draftLoading" @click="generateDraft">生成开场白</el-button>
            <el-button v-if="displayCurrentCustomer" :disabled="!displayCurrentCustomer" @click="selectPreviewCustomer">查看依据</el-button>
          </div>
        </section>

      <section v-if="selectedCustomer || selectedAudioRecord" class="active-context-strip">
        <div class="active-context-pills">
          <div v-if="selectedCustomer" class="context-pill context-pill--customer">
            <span>{{ selectedCustomer.customerName || '-' }}</span>
            <button class="context-pill-remove" @click="clearCustomerContext">x</button>
          </div>
          <div v-if="selectedAudioRecord" class="context-pill context-pill--audio">
            <span>{{ formatAudioTitle(selectedAudioRecord) || '-' }}</span>
            <button class="context-pill-remove" @click="clearAudioSelection">x</button>
          </div>
        </div>
      </section>

      <section ref="messagePanelRef" class="message-panel" @scroll="handleMessagePanelScroll">
        <div class="copilot-guidance-card">
          <div class="copilot-guidance-intro">
            <span class="message-avatar">云</span>
            <div class="message-bubble">
              <p v-if="chatContextCustomer">
                已带入「{{ chatContextCustomer.customerName || '未命名客户' }}」作为对话上下文。你可以继续询问跟进策略、话术、异议处理或下一步动作。
              </p>
              <p v-else>
                小云默认是自由对话模式。你可以直接问销售策略、客户分析、话术生成或今日工作安排；只有当你主动选择客户时，才会带入客户上下文。
              </p>
            </div>
          </div>
          <div class="copilot-strategy-card">
            <div class="copilot-strategy-header">
              <strong>推荐跟进策略</strong>
              <span>围绕采购计划、交付周期和决策人推进</span>
            </div>
            <button
              v-for="step in copilotStrategySteps"
              :key="step.title"
              type="button"
              class="copilot-strategy-row"
              :disabled="!agentEnabled"
              @click="usePrompt(step.prompt)"
            >
              <span>{{ step.title }}</span>
              <small>{{ step.desc }}</small>
              <em>›</em>
            </button>
          </div>
        </div>
        <div v-for="message in renderedMessages" :key="message.id" class="message-row" :class="message.role">
          <div class="message-avatar">{{ message.role === 'user' ? '我' : '云' }}</div>
          <div class="message-content">
            <div
              v-if="message.reasoningSteps && message.reasoningSteps.length"
              class="reasoning-card"
              :class="{ 'is-complete': message.reasoningComplete }"
            >
              <div class="reasoning-card-header">
                <strong>分析过程</strong>
                <span v-if="message.reasoningComplete">已完成</span>
                <span v-else>分析中</span>
              </div>
              <TransitionGroup name="reasoning-step-motion" tag="div" class="reasoning-step-list">
                <div
                  v-for="(step, index) in message.reasoningSteps"
                  :key="step.id || index"
                  class="reasoning-step"
                  :class="{ active: step.done === false }"
                >
                  <span class="reasoning-step-dot"></span>
                  <div>
                    <strong>{{ step.title || '分析步骤' }}</strong>
                    <p>{{ step.content || step }}</p>
                  </div>
                </div>
              </TransitionGroup>
            </div>
            <div
              v-if="message.role === 'user' || message.content || message.answerStarted"
              class="message-bubble"
              :class="{ 'is-streaming': message.isStreaming && message.answerStarted }"
              v-html="formatMessage(message.content)"
            ></div>
            <div v-if="shouldShowStreamDebug(message)" class="stream-debug">
              {{ formatStreamDebug(message) }}
            </div>
            <div v-if="message.role === 'assistant' && hasTrustMetadata(message)" class="trust-summary trust-summary--message">
              <div class="trust-summary-header">
                <span>依据提示</span>
                <el-tag v-if="message.confidenceLevel" size="small" effect="plain" :type="getConfidenceTagType(message.confidenceLevel)">
                  依据：{{ formatConfidenceLevel(message.confidenceLevel) }}
                </el-tag>
              </div>
              <div class="trust-chip-row">
                <el-tag v-for="evidence in compactList(message.evidenceFields, 4)" :key="'message-evidence-' + evidence" size="small" effect="plain">
                  依据：{{ formatEvidenceField(evidence) }}
                </el-tag>
                <el-tag v-for="risk in compactList(message.riskWarnings, 3)" :key="'message-risk-' + risk" size="small" effect="plain" type="warning">
                  风险：{{ risk }}
                </el-tag>
                <el-tag v-for="missing in compactList(message.missingInfo, 3)" :key="'message-missing-' + missing" size="small" effect="plain" type="info">
                  缺失：{{ missing }}
                </el-tag>
                <el-tag v-for="checkItem in compactList(message.manualCheckItems, 3)" :key="'message-check-' + checkItem" size="small" effect="plain" type="danger">
                  确认：{{ checkItem }}
                </el-tag>
              </div>
            </div>
            <div v-if="message.draft" class="draft-card">
              <div class="draft-card-header">
                <div>
                  <strong>跟进草稿</strong>
                  <span>仅供人工确认，未写入正式跟进记录</span>
                </div>
                <el-tag v-if="message.draft.confidenceLevel" size="small" effect="plain" :type="getConfidenceTagType(message.draft.confidenceLevel)">
                  依据：{{ formatConfidenceLevel(message.draft.confidenceLevel) }}
                </el-tag>
              </div>
              <div class="draft-section">
                <label>跟进内容</label>
                <p>{{ message.draft.draftContent || '暂无' }}</p>
              </div>
              <div class="draft-grid">
                <div>
                  <label>跟进方式</label>
                  <p>{{ message.draft.followType || '待确认' }}</p>
                </div>
                <div>
                  <label>下次跟进</label>
                  <p>{{ message.draft.nextFollowTimeText || '待确认' }}</p>
                </div>
              </div>
              <div v-if="message.draft.customerSituation" class="draft-section">
                <label>客户情况</label>
                <p>{{ message.draft.customerSituation }}</p>
              </div>
              <div v-if="message.draft.nextPlan" class="draft-section">
                <label>下一步计划</label>
                <p>{{ message.draft.nextPlan }}</p>
              </div>
              <div v-if="message.draft.suggestedScript" class="draft-section">
                <label>建议话术</label>
                <p>{{ message.draft.suggestedScript }}</p>
              </div>
              <div v-if="message.draft.risks && message.draft.risks.length" class="draft-tags">
                <el-tag v-for="risk in message.draft.risks" :key="risk" type="warning">{{ risk }}</el-tag>
              </div>
              <div v-if="hasTrustMetadata(message.draft)" class="trust-summary trust-summary--draft">
                <div class="trust-summary-header">
                  <span>生成依据与待确认项</span>
                </div>
                <div class="trust-chip-row">
                  <el-tag v-for="evidence in compactList(message.draft.evidenceFields, 4)" :key="'draft-evidence-' + evidence" size="small" effect="plain">
                    依据：{{ formatEvidenceField(evidence) }}
                  </el-tag>
                  <el-tag v-for="missing in compactList(message.draft.missingInfo, 3)" :key="'draft-missing-' + missing" size="small" effect="plain" type="info">
                    缺失：{{ missing }}
                  </el-tag>
                  <el-tag v-for="checkItem in compactList(message.draft.manualCheckItems, 3)" :key="'draft-check-' + checkItem" size="small" effect="plain" type="danger">
                    确认：{{ checkItem }}
                  </el-tag>
                </div>
              </div>
              <div class="draft-actions">
                <el-button size="small" type="primary" plain @click="copyDraft(message.draft)">复制草稿</el-button>
                <el-button size="small" @click="optimizeDraft(message.draft)">继续优化</el-button>
                <el-button size="small" type="success" :loading="adoptLoading" @click="adoptDraft(message.draft, false)">标记采纳</el-button>
                <el-button size="small" type="warning" :loading="adoptLoading" @click="adoptDraft(message.draft, true)">采纳并创建待办</el-button>
                <el-button size="small" type="danger" plain :loading="approvalSubmitting" @click="requestDraftApproval(message.draft, true)">提交确认</el-button>
              </div>
            </div>
            <div v-if="message.toolName === 'recommendTodayPriority'" class="tool-card">
              <div class="tool-card-header">
                <div>
                  <strong>今日优先客户</strong>
                  <span>按客户价值、沉默时间和跟进风险排序</span>
                </div>
                <el-tag size="small" type="primary">共 {{ (message.toolResult || []).length }} 位</el-tag>
              </div>
              <div v-if="message.toolResult && message.toolResult.length" class="tool-priority-list">
                <div v-for="item in message.toolResult" :key="item.customerId" class="tool-priority-item" @click="selectCustomerContext(item)">
                  <div class="priority-rank" :class="'priority-rank--' + (item.priorityLevel || 'unknown')">{{ formatPriorityLevel(item.priorityLevel).slice(0, 1) }}</div>
                  <div class="priority-item-main">
                    <div class="priority-item-title">
                      <strong>{{ item.customerName || '未命名客户' }}</strong>
                      <el-tag size="small" :type="getPriorityTagType(item.priorityLevel)">{{ formatPriorityLevel(item.priorityLevel) }}</el-tag>
                      <el-tag v-if="item.confidenceLevel" size="small" effect="plain" :type="getConfidenceTagType(item.confidenceLevel)">
                        {{ formatConfidenceLevel(item.confidenceLevel) }}
                      </el-tag>
                    </div>
                    <div class="priority-item-meta">
                      <span>推荐分 {{ item.priorityScore ?? item.aiScore ?? '-' }}</span>
                      <span>规则分 {{ item.ruleScore ?? '-' }}</span>
                      <span>沉默 {{ item.silentDays ?? '-' }} 天</span>
                      <span>{{ formatCustomerStatus(item.customerStatus) }}</span>
                    </div>
                    <div v-if="item.conclusion" class="priority-item-conclusion">{{ item.conclusion }}</div>
                    <div v-if="item.actionType || item.actionDeadlineText" class="priority-action-summary">
                      <span v-if="item.actionType">动作：{{ item.actionType }}</span>
                      <span v-if="item.actionDeadlineText">时限：{{ item.actionDeadlineText }}</span>
                    </div>
                    <div class="priority-item-reason">{{ firstText(item.reasons, item.llmReason || item.nextAction || '暂无推荐原因') }}</div>
                    <div v-if="hasRecommendationHints(item)" class="priority-evidence-strip">
                      <el-tag v-if="item.recommendationSource" size="small" effect="plain" type="info">
                        {{ formatRecommendationSource(item.recommendationSource) }}
                      </el-tag>
                      <el-tag v-for="risk in compactList(item.risks, 2)" :key="'risk-' + risk" size="small" effect="plain" type="warning">
                        风险：{{ risk }}
                      </el-tag>
                      <el-tag v-for="evidence in compactList(item.evidenceFields, 2)" :key="'evidence-' + evidence" size="small" effect="plain">
                        依据：{{ formatEvidenceField(evidence) }}
                      </el-tag>
                      <el-tag v-for="missing in compactList(item.missingInfo, 2)" :key="'missing-' + missing" size="small" effect="plain" type="info">
                        缺失：{{ missing }}
                      </el-tag>
                      <el-tag v-for="checkItem in compactList(item.manualCheckItems, 2)" :key="'check-' + checkItem" size="small" effect="plain" type="danger">
                        确认：{{ checkItem }}
                      </el-tag>
                    </div>
                  </div>
                  <div class="priority-item-actions">
                    <el-button size="small" link type="primary" @click.stop="selectCustomerContext(item)">设为上下文</el-button>
                    <el-button size="small" link type="primary" :disabled="!agentEnabled" @click.stop="selectCustomerAndGenerateDraft(item)">生成草稿</el-button>
                    <el-button
                      size="small"
                      link
                      type="success"
                      :loading="isPriorityTodoLoading(item)"
                      :disabled="!agentEnabled || isPriorityTodoCreated(item)"
                      @click.stop="createPriorityTodo(item)"
                    >
                      {{ isPriorityTodoCreated(item) ? '已建待办' : '创建待办' }}
                    </el-button>
                    <el-button
                      size="small"
                      link
                      type="warning"
                      :loading="isPriorityApprovalLoading(item)"
                      :disabled="!agentEnabled || isPriorityTodoCreated(item)"
                      @click.stop="requestPriorityApproval(item)"
                    >
                      提交确认
                    </el-button>
                    <el-button
                      size="small"
                      link
                      type="info"
                      :loading="isPriorityFeedbackLoading(item)"
                      :disabled="!agentEnabled || isPriorityIgnored(item)"
                      @click.stop="openIgnoreDialog(item)"
                    >
                      {{ isPriorityIgnored(item) ? '已暂不跟进' : '暂不跟进' }}
                    </el-button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无推荐结果" :image-size="60" />
            </div>
            <div v-if="message.toolName === 'queryCustomerContext'" class="tool-card">
              <div class="tool-card-header">
                <div>
                  <strong>客户上下文</strong>
                  <span>用于判断跟进优先级和生成草稿</span>
                </div>
                <div class="tool-card-actions">
                  <el-button
                    size="small"
                    type="success"
                    plain
                    :loading="isContextTodoLoading(message)"
                    :disabled="!agentEnabled || message.isStreaming || isContextTodoCreated(message)"
                    @click="createContextTodo(message)"
                  >
                    {{ message.isStreaming ? '分析中' : (isContextTodoCreated(message) ? '已建待办' : '创建待办') }}
                  </el-button>
                </div>
              </div>
              <div class="context-summary-grid">
                <div>
                  <label>客户</label>
                  <p>{{ (message.toolResult || {}).customer?.customerName || '暂无' }}</p>
                </div>
                <div>
                  <label>AI等级</label>
                  <p>{{ (message.toolResult || {}).customerAi?.aiLevel || '暂无' }}</p>
                </div>
                <div>
                  <label>最近跟进</label>
                  <p>{{ ((message.toolResult || {}).recentFollows || []).length }} 条</p>
                </div>
                <div>
                  <label>录音摘要</label>
                  <p>{{ ((message.toolResult || {}).recentAudioSummaries || []).length }} 条</p>
                </div>
              </div>
            </div>
            <div v-if="message.suggestions && message.suggestions.length > 0" class="suggestion-list">
              <button v-for="suggestion in message.suggestions" :key="suggestion" @click="usePrompt(suggestion)">{{ suggestion }}</button>
            </div>
          </div>
        </div>
      </section>
      <button v-if="showScrollToLatest" class="scroll-latest-btn" type="button" @click="resumeAutoScroll">
        查看最新输出
      </button>

      <footer class="chat-input-area">
        <div v-if="selectedCustomer" class="context-pill">
          <span>已选择：{{ selectedCustomer.customerName || '未命名客户' }}</span>
          <button @click="clearCustomerContext">移除</button>
        </div>
        <div v-if="selectedAudioRecord" class="context-pill context-pill--audio">
          <span>已选通话：{{ formatAudioTitle(selectedAudioRecord) }}</span>
          <button @click="clearAudioSelection">移除</button>
        </div>
        <div class="chat-quick-prompts" aria-label="快捷提问">
          <span>快捷提问</span>
          <button
            v-for="prompt in visibleQuickPrompts"
            :key="prompt"
            type="button"
            class="chat-prompt-chip"
            :disabled="!agentEnabled"
            @click="usePrompt(prompt)"
          >
            {{ prompt }}
          </button>
        </div>
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="4"
          maxlength="1000"
          show-word-limit
          resize="none"
          :disabled="!agentEnabled"
          :placeholder="agentEnabled ? '输入跟进问题，例如：今天优先跟进谁？或者帮我给当前客户写一段电话开场话术' : agentStatusMessage"
          @keydown.ctrl.enter.prevent="sendMessage"
        />
        <div class="input-actions">
          <span>Ctrl + Enter 发送。默认自由对话；主动选择客户或通话后，才会带入对应上下文。</span>
          <div class="input-button-group">
            <el-button :disabled="!agentEnabled || !selectedCustomerId" :loading="draftLoading" @click="generateDraft">
              {{ selectedAudioRecordId ? '基于通话生成草稿' : '生成跟进草稿' }}
            </el-button>
            <el-button type="primary" :disabled="!agentEnabled" :loading="chatLoading" @click="sendMessage">发送</el-button>
          </div>
        </div>
      </footer>
      </section>
    </main>

    <aside v-if="displayCurrentCustomer" class="agent-context-panel">
      <el-card shadow="never" class="context-card current-customer-card">
        <template #header>
          <div class="context-card-header">
            <span>{{ chatContextCustomer ? '当前客户' : '推荐客户' }}</span>
            <el-button v-if="selectedCustomer" link type="info" @click="clearCustomerContext">移除上下文</el-button>
          </div>
        </template>
        <template v-if="displayCurrentCustomer">
          <div class="customer-context-name">{{ displayCurrentCustomer.customerName || '未命名客户' }}</div>
          <div class="customer-context-tags">
            <el-tag size="small" :type="getPriorityTagType(displayCurrentCustomer.priorityLevel)">{{ formatPriorityLevel(displayCurrentCustomer.priorityLevel) }}</el-tag>
            <el-tag v-if="displayCurrentCustomer.confidenceLevel" size="small" effect="plain" :type="getConfidenceTagType(displayCurrentCustomer.confidenceLevel)">
              {{ formatConfidenceLevel(displayCurrentCustomer.confidenceLevel) }}
            </el-tag>
            <el-tag size="small" type="info">{{ formatCustomerStatus(displayCurrentCustomer.customerStatus) }}</el-tag>
            <el-tag v-if="formatPoolStatus(displayCurrentCustomer)" size="small" type="warning">{{ formatPoolStatus(displayCurrentCustomer) }}</el-tag>
          </div>
          <div class="context-metrics">
            <div>
              <span>AI分</span>
              <strong>{{ getDisplayAiScore(displayCurrentCustomer) }}</strong>
            </div>
            <div>
              <span>规则分</span>
              <strong>{{ displayCurrentCustomer.ruleScore ?? '-' }}</strong>
            </div>
            <div>
              <span>沉默天数</span>
              <strong>{{ displayCurrentCustomer.silentDays ?? '-' }}</strong>
            </div>
          </div>
          <div v-if="displayCurrentCustomer.conclusion" class="context-conclusion">{{ displayCurrentCustomer.conclusion }}</div>
          <div v-if="displayCurrentCustomer.actionType || displayCurrentCustomer.actionDeadlineText" class="context-action-summary">
            <span v-if="displayCurrentCustomer.actionType">动作：{{ displayCurrentCustomer.actionType }}</span>
            <span v-if="displayCurrentCustomer.actionDeadlineText">时限：{{ displayCurrentCustomer.actionDeadlineText }}</span>
          </div>
          <div class="context-reason">{{ firstText(displayCurrentCustomer.reasons, displayCurrentCustomer.llmReason || displayCurrentCustomer.nextAction || '暂无推荐原因') }}</div>
          <details v-if="hasRecommendationHints(displayCurrentCustomer)" class="context-evidence-details">
            <summary>查看判断依据</summary>
            <div class="context-evidence-strip">
              <el-tag v-if="displayCurrentCustomer.recommendationSource" size="small" effect="plain" type="info">
                {{ formatRecommendationSource(displayCurrentCustomer.recommendationSource) }}
              </el-tag>
              <el-tag v-for="risk in compactList(displayCurrentCustomer.risks, 3)" :key="'selected-risk-' + risk" size="small" effect="plain" type="warning">
                风险：{{ risk }}
              </el-tag>
              <el-tag v-for="evidence in compactList(displayCurrentCustomer.evidenceFields, 3)" :key="'selected-evidence-' + evidence" size="small" effect="plain">
                依据：{{ formatEvidenceField(evidence) }}
              </el-tag>
              <el-tag v-for="missing in compactList(displayCurrentCustomer.missingInfo, 3)" :key="'selected-missing-' + missing" size="small" effect="plain" type="info">
                缺失：{{ missing }}
              </el-tag>
              <el-tag v-for="checkItem in compactList(displayCurrentCustomer.manualCheckItems, 3)" :key="'selected-check-' + checkItem" size="small" effect="plain" type="danger">
                确认：{{ checkItem }}
              </el-tag>
            </div>
          </details>
          <el-button class="context-primary-action" type="primary" plain :disabled="!agentEnabled || !selectedCustomerId" :loading="draftLoading" @click="generateDraft">生成跟进草稿</el-button>
        </template>
        <el-empty v-else description="先从推荐客户中选择一个客户" :image-size="72" />
      </el-card>

      <el-card v-if="selectedCustomerId" shadow="never" class="context-card recent-call-card">
        <template #header>
          <div class="context-card-header">
            <span>最近通话</span>
            <el-button link type="primary" :disabled="!selectedCustomerId" :loading="audioLoading" @click="loadRecentAudioRecords(selectedCustomerId, true)">刷新</el-button>
          </div>
        </template>
        <div v-loading="audioLoading" class="context-audio-list">
          <el-empty v-if="!selectedCustomerId" description="未选择客户" :image-size="64" />
          <el-empty v-else-if="customerAudioRecords.length === 0" description="暂无最近通话" :image-size="64" />
          <button
            v-for="record in customerAudioRecords"
            :key="record.id"
            class="context-audio-item"
            :class="{ active: selectedAudioRecordId === record.id }"
            @click="selectAudioRecord(record)"
          >
            <strong>{{ formatAudioTitle(record) }}</strong>
            <span>{{ record.summary || record.transcriptText || '暂无摘要' }}</span>
          </button>
        </div>
      </el-card>

      <el-card shadow="never" class="context-card context-next-card">
        <template #header>
          <div class="context-card-header">
            <span>下一步</span>
          </div>
        </template>
        <div class="context-next-list">
          <button
            v-for="step in contextNextSteps"
            :key="step.title"
            type="button"
            :disabled="!agentEnabled"
            @click="usePrompt(step.prompt)"
          >
            <span></span>
            <strong>{{ step.title }}</strong>
            <em>{{ step.time }}</em>
          </button>
        </div>
        <el-button class="context-detail-action" plain type="primary" :disabled="!displayCurrentCustomer" @click="selectPreviewCustomer">查看客户详情</el-button>
      </el-card>

      <el-card v-if="showSecondaryContextCards" shadow="never" class="context-card closure-card">
        <template #header>
          <div class="context-card-header">
            <span>起初小云闭环</span>
            <div class="context-card-actions">
              <el-button link type="primary" :loading="approvalLoading" @click="openApprovalDialog">待确认 {{ approvalRows.length }}</el-button>
              <el-button link type="primary" :loading="closureLoading" @click="loadClosureMetrics()">刷新</el-button>
            </div>
          </div>
        </template>
        <div v-loading="closureLoading" class="closure-panel">
          <div class="closure-period">近 {{ closureMetrics.days || 30 }} 天</div>
          <div class="closure-metric-grid">
            <div class="closure-metric-item closure-metric-primary">
              <span>采纳</span>
              <strong>{{ closureMetrics.adoptedCount || 0 }}</strong>
            </div>
            <div class="closure-metric-item">
              <span>覆盖客户</span>
              <strong>{{ closureMetrics.adoptedCustomerCount || 0 }}</strong>
            </div>
            <div class="closure-metric-item">
              <span>小云待办</span>
              <strong>{{ closureMetrics.todoCreatedCount || 0 }}</strong>
            </div>
            <div class="closure-metric-item closure-metric-success">
              <span>完成率</span>
              <strong>{{ closureMetrics.todoCompletionRate || 0 }}%</strong>
            </div>
          </div>
          <div class="closure-footnote">
            已完成 {{ closureMetrics.todoCompletedCount || 0 }} 个，待完成 {{ closureMetrics.openTodoCount || 0 }} 个
          </div>
          <div v-if="false" class="closure-runtime-strip">
            <div>
              <span>运行成功率</span>
              <strong>{{ closureMetrics.agentRunSuccessRate || 0 }}%</strong>
            </div>
            <div>
              <span>失败率</span>
              <strong>{{ closureMetrics.agentRunFailureRate || 0 }}%</strong>
            </div>
            <div>
              <span>平均耗时</span>
              <strong>{{ formatLatency(closureMetrics.averageLatencyMs) }}</strong>
            </div>
          </div>
        </div>
      </el-card>

      <el-card v-if="showSecondaryContextCards" shadow="never" class="context-card next-step-card">
        <template #header>
          <div class="context-card-header">
            <span>下一步建议</span>
          </div>
        </template>
        <div class="next-suggestion-list">
          <button type="button" class="suggestion-tip suggestion-tip--purple" :disabled="!agentEnabled" @click="usePrompt('建议今天优先跟进谁，并给出具体跟进理由')">
            建议今天优先跟进高意向客户，跟进设备方案细节
          </button>
          <button type="button" class="suggestion-tip suggestion-tip--orange" :disabled="!agentEnabled || !selectedCustomerId" @click="generateDraft">
            当前客户有新的采购需求，建议生成电话开场白
          </button>
          <button type="button" class="suggestion-tip suggestion-tip--green" :disabled="!agentEnabled" @click="openApprovalDialog">
            有 {{ approvalRows.length }} 个动作待确认，建议先处理闭环事项
          </button>
        </div>
      </el-card>
    </aside>

    <el-dialog v-model="ignoreDialogVisible" title="暂不跟进原因" width="460px" append-to-body>
      <div class="ignore-reason-panel">
        <p class="ignore-reason-customer">{{ pendingIgnoreItem?.customerName || '未命名客户' }}</p>
        <el-radio-group v-model="ignoreReason" class="ignore-reason-grid">
          <el-radio-button
            v-for="option in ignoreReasonOptions"
            :key="option.value"
            :label="option.value"
          >
            {{ option.label }}
          </el-radio-button>
        </el-radio-group>
        <el-input
          v-if="ignoreReason === 'other'"
          v-model="ignoreReasonText"
          class="ignore-reason-input"
          maxlength="80"
          show-word-limit
          placeholder="补充原因"
        />
      </div>
      <template #footer>
        <el-button @click="closeIgnoreDialog">取消</el-button>
        <el-button type="primary" :loading="ignoreSubmitting" @click="submitIgnoreReason">确认暂不跟进</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="ignoredFeedbackDialogVisible" title="已暂不跟进" width="620px" append-to-body @open="loadIgnoredFeedback">
      <div v-loading="ignoredFeedbackLoading" class="ignored-feedback-list">
        <div v-for="item in ignoredFeedbackRows" :key="item.id || item.customerId" class="ignored-feedback-item">
          <div class="ignored-feedback-main">
            <strong>{{ item.customerName || '未命名客户' }}</strong>
            <span>{{ item.feedbackReasonText || '暂不跟进' }} · {{ formatConversationTime(item) }}</span>
          </div>
          <el-button
            link
            type="primary"
            :loading="isRestoreFeedbackLoading(item)"
            :disabled="!agentEnabled"
            @click="restoreIgnoredFeedback(item)"
          >
            恢复推荐
          </el-button>
        </div>
        <el-empty v-if="ignoredFeedbackRows.length === 0" description="暂无已暂不跟进客户" :image-size="72" />
      </div>
    </el-dialog>

    <el-dialog v-model="approvalDialogVisible" title="Agent 人工确认" width="720px" append-to-body @open="loadApprovals">
      <div v-loading="approvalLoading" class="approval-list">
        <div v-for="item in approvalRows" :key="item.id" class="approval-item">
          <div class="approval-main">
            <div class="approval-title-row">
              <strong>{{ formatApprovalTitle(item) }}</strong>
              <el-tag size="small" :type="getApprovalStatusType(item.approvalStatus)">{{ formatApprovalStatus(item.approvalStatus) }}</el-tag>
            </div>
            <span>{{ formatApprovalSummary(item) }}</span>
            <small>{{ formatConversationTime(item) }}</small>
          </div>
          <div class="approval-actions">
            <el-button
              size="small"
              type="success"
              plain
              :loading="isApprovalDecisionLoading(item)"
              :disabled="item.approvalStatus !== 'pending'"
              @click="approveApproval(item)"
            >
              确认执行
            </el-button>
            <el-button
              size="small"
              type="danger"
              link
              :loading="isApprovalDecisionLoading(item)"
              :disabled="item.approvalStatus !== 'pending'"
              @click="rejectApproval(item)"
            >
              驳回
            </el-button>
          </div>
        </div>
        <el-empty v-if="approvalRows.length === 0" description="暂无待确认动作" :image-size="72" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="SalesAgentChat">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DocumentChecked, OfficeBuilding, Suitcase, UserFilled } from '@element-plus/icons-vue'
import { adoptSalesAgentSuggestion, approveSalesAgentApproval, archiveSalesAgentConversation, chatWithSalesAgentStream, getSalesAgentClosureMetrics, getSalesAgentStatus, getTodayPriority, listIgnoredSalesAgentFeedback, listSalesAgentApprovals, listSalesAgentConversations, listSalesAgentMessages, recordSalesAgentFeedback, rejectSalesAgentApproval, requestSalesAgentApproval, restoreSalesAgentFeedback } from '@/api/system/salesAgent'
import { listAudioAnalysis } from '@/api/system/audioAnalysis'
import { normalizeRecommendationRow, normalizeRecommendationRows, formatPriorityLevel, formatRecommendationSource, firstText } from '@/utils/salesAgentRecommendation'

let messageId = 0
let streamStepId = 0
let scrollFrame = null
let programmaticScroll = false
const router = useRouter()
const STREAM_REASONING_FIRST_STEP_DELAY_MS = 80
const STREAM_REASONING_STEP_GAP_MS = 150
const STREAM_REASONING_DONE_DELAY_MS = 70
const STREAM_STEP_CHAR_INTERVAL_MS = 10
const STREAM_ANSWER_CHAR_INTERVAL_MS = 24
const STREAM_ANSWER_MIN_CPS = 38
const STREAM_ANSWER_MAX_CPS = 96
const STREAM_PUNCTUATION_PAUSE_MS = 70
const STREAM_COMMA_PAUSE_MS = 30
const agentEnabled = ref(true)
const agentStatusMessage = ref('起初小云暂未开放')
const priorityLoading = ref(false)
const conversationLoading = ref(false)
const chatLoading = ref(false)
const draftLoading = ref(false)
const adoptLoading = ref(false)
const closureLoading = ref(false)
const priorityTodoLoading = ref({})
const priorityFeedbackLoading = ref({})
const priorityApprovalLoading = ref({})
const restoreFeedbackLoading = ref({})
const contextTodoLoading = ref({})
const approvalDecisionLoading = ref({})
const priorityRows = ref([])
const ignoredFeedbackRows = ref([])
const conversations = ref([])
const closureMetrics = ref(defaultClosureMetrics())
const currentConversationId = ref(null)
const selectedCustomer = ref(null)
const selectedCustomerId = ref(null)
const selectedAudioRecord = ref(null)
const selectedAudioRecordId = ref(null)
const customerAudioRecords = ref([])
const audioLoading = ref(false)
const inputMessage = ref('')
const messagePanelRef = ref(null)
const shouldAutoScroll = ref(true)
const showScrollToLatest = ref(false)
const ignoreDialogVisible = ref(false)
const ignoredFeedbackDialogVisible = ref(false)
const approvalDialogVisible = ref(false)
const ignoreSubmitting = ref(false)
const ignoredFeedbackLoading = ref(false)
const approvalLoading = ref(false)
const approvalSubmitting = ref(false)
const pendingIgnoreItem = ref(null)
const approvalRows = ref([])
const ignoreReason = ref('already_contacted')
const ignoreReasonText = ref('')
const ignoreReasonOptions = [
  { value: 'already_contacted', label: '已联系过' },
  { value: 'customer_paused', label: '客户暂缓' },
  { value: 'data_inaccurate', label: '资料不准' },
  { value: 'duplicate_recommendation', label: '重复推荐' },
  { value: 'ownership_unclear', label: '归属不清' },
  { value: 'low_value', label: '暂无价值' },
  { value: 'other', label: '其他' }
]
const quickPrompts = [
  '今天我应该优先跟进哪些客户？',
  '帮我生成一段电话开场白',
  '如何唤醒一个超过30天未跟进的客户？',
  '客户一直说再看看，我应该怎么推进？'
]
const showSecondaryContextCards = false
const copilotStrategySteps = [
  {
    title: '先电话确认采购计划',
    desc: '了解近期是否有明确的设备采购计划和预算安排',
    prompt: '帮我生成一段电话开场白，目标是确认客户近期采购计划和预算安排。'
  },
  {
    title: '询问设备交付周期',
    desc: '确认客户对交付周期的要求，判断匹配度',
    prompt: '请帮我设计三个问题，用来确认客户对设备交付周期的真实要求。'
  },
  {
    title: '记录预算与决策人',
    desc: '补齐预算范围和关键决策人，推进下一步',
    prompt: '我应该如何询问客户预算和决策人信息，语气自然一点。'
  }
]
const contextNextSteps = [
  { title: '电话联系，确认采购计划', time: '今天', prompt: '请基于当前客户生成电话联系话术，重点确认采购计划。' },
  { title: '发送产品方案与案例资料', time: '明天', prompt: '请帮我整理一段给客户发送产品方案和案例资料的微信文案。' },
  { title: '跟进预算与决策人信息', time: '本周', prompt: '请帮我设计跟进预算和决策人信息的沟通问题。' },
  { title: '预约上门拜访演示', time: '本周', prompt: '请帮我生成预约上门拜访或演示的邀请话术。' }
]
const CONTEXT_SECTION_LABELS = ['客户现状', 'AI画像', '最近跟进', '通话摘要', '关键判断', '跟进风险', '今天动作', '建议话术', '需人工确认']
const messages = ref([
  {
    id: nextMessageId(),
    role: 'assistant',
    content: '你好，我是起初小云。你可以直接询问客户优先级、跟进策略、异议处理和话术草稿。',
    suggestions: quickPrompts.slice(0, 2)
  }
])
const priorityCustomerCount = computed(() => priorityRows.value.length)
const highIntentCount = computed(() => priorityRows.value.filter(item => item.priorityLevel === 'high').length)
const generatedDraftCount = computed(() => {
  const messageDraftCount = messages.value.filter(message => message.draft).length
  return Math.max(messageDraftCount, closureMetrics.value.adoptedCount || 0)
})
const previewWorkbenchCustomer = computed(() => priorityRows.value[0] || null)
const chatContextCustomer = computed(() => selectedCustomer.value || null)
const activeWorkbenchCustomer = computed(() => chatContextCustomer.value)
const displayCurrentCustomer = computed(() => chatContextCustomer.value || previewWorkbenchCustomer.value)
const visibleQuickPrompts = computed(() => quickPrompts.slice(0, 2))
const renderedMessages = computed(() => {
  const rows = Array.isArray(messages.value) ? messages.value : []
  const first = rows[0]
  if (!currentConversationId.value && first?.role === 'assistant' && Array.isArray(first.suggestions)) {
    return rows.slice(1)
  }
  return rows
})

function defaultClosureMetrics() {
  return {
    days: 30,
    adoptedCount: 0,
    adoptedCustomerCount: 0,
    todoCreatedCount: 0,
    todoCompletedCount: 0,
    openTodoCount: 0,
    todoCompletionRate: 0,
    agentRunCount: 0,
    agentRunSuccessCount: 0,
    agentRunFailedCount: 0,
    agentRunDisabledCount: 0,
    agentRunSuccessRate: 0,
    agentRunFailureRate: 0,
    averageLatencyMs: 0
  }
}

function formatLatency(value) {
  const ms = Number(value || 0)
  if (!Number.isFinite(ms) || ms <= 0) return '-'
  if (ms >= 1000) return `${(ms / 1000).toFixed(ms >= 10000 ? 0 : 1)}s`
  return `${Math.round(ms)}ms`
}

function nextMessageId() {
  messageId += 1
  return messageId
}

function nextStreamStepId() {
  streamStepId += 1
  return `step-${streamStepId}`
}

function loadAgentStatus() {
  getSalesAgentStatus().then(res => {
    const data = res.data || {}
    agentEnabled.value = data.enabled !== false
    agentStatusMessage.value = data.message || (agentEnabled.value ? '起初小云已启用' : '起初小云暂未开放')
  }).catch(() => {
    agentEnabled.value = false
    agentStatusMessage.value = '起初小云状态获取失败，请稍后重试或联系管理员'
  })
}

function loadClosureMetrics(days = closureMetrics.value.days || 30) {
  closureLoading.value = true
  getSalesAgentClosureMetrics({ days }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      closureMetrics.value = { ...defaultClosureMetrics(), days }
      return
    }
    closureMetrics.value = { ...defaultClosureMetrics(), ...data }
  }).catch(() => {
    closureMetrics.value = { ...defaultClosureMetrics(), days }
  }).finally(() => {
    closureLoading.value = false
  })
}

function loadTodayPriority(refresh = false) {
  priorityLoading.value = true
  getTodayPriority({ limit: 10, refresh }).then(res => {
    priorityRows.value = normalizeRecommendationRows(res)
  }).catch(() => {
    priorityRows.value = []
  }).finally(() => {
    priorityLoading.value = false
  })
}

function loadConversations() {
  conversationLoading.value = true
  listSalesAgentConversations({ limit: 20 }).then(res => {
    conversations.value = res.data || []
  }).catch(() => {
    conversations.value = []
  }).finally(() => {
    conversationLoading.value = false
  })
}

function openConversation(conversation) {
  currentConversationId.value = conversation.id
  selectedCustomerId.value = conversation.customerId || null
  selectedCustomer.value = conversation.customerId ? { customerId: conversation.customerId, customerName: conversation.title } : null
  if (conversation.customerId) {
    loadRecentAudioRecords(conversation.customerId)
  } else {
    clearAudioSelection()
  }
  listSalesAgentMessages(conversation.id).then(res => {
    const rows = res.data || []
    messages.value = rows.map(restoreHistoryMessage)
    if (messages.value.length === 0) {
      resetWelcomeMessage()
    }
    scrollToBottom()
  })
}

function archiveConversation(conversation) {
  if (!conversation || !conversation.id) {
    return
  }
  ElMessageBox.confirm(`确认归档「${getConversationTitle(conversation)}」吗？归档后将不再显示在历史对话中。`, '归档历史对话', {
    confirmButtonText: '归档',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return archiveSalesAgentConversation(conversation.id)
  }).then(() => {
    ElMessage.success('已归档')
    conversations.value = conversations.value.filter(item => item.id !== conversation.id)
    if (currentConversationId.value === conversation.id) {
      startNewChat()
    }
  }).catch(() => {})
}

function restoreHistoryMessage(item) {
  const contentJson = parseContentJson(item.contentJson)
  const message = {
    id: item.id || nextMessageId(),
    role: item.role === 'assistant' ? 'assistant' : 'user',
    content: item.content || contentJson?.answer || ''
  }
  if (message.role === 'assistant') {
    message.content = sanitizeStreamText(message.content)
  }
  if (!contentJson) {
    return message
  }
  applyTrustMetadata(message, contentJson)
  if (Array.isArray(contentJson.suggestions)) {
    message.suggestions = contentJson.suggestions
  }
  if (contentJson.intent) {
    message.intent = contentJson.intent
  }
  if (Array.isArray(contentJson.reasoningSteps) && contentJson.reasoningSteps.length) {
    message.reasoningSteps = contentJson.reasoningSteps.map(step => ({
      id: nextStreamStepId(),
      title: step.title || '分析步骤',
      content: step.content || ''
    }))
    message.isStreaming = false
    message.reasoningComplete = true
  }
  if (contentJson.toolName) {
    message.toolName = contentJson.toolName
    message.toolResult = normalizeToolResult(contentJson)
  }
  if (contentJson.draft) {
    message.draft = contentJson.draft
  } else if (contentJson.draftContent) {
    message.draft = contentJson
  }
  if (message.draft) {
    applyTrustMetadata(message.draft, message.draft)
  }
  return message
}

function parseContentJson(contentJson) {
  if (!contentJson) {
    return null
  }
  if (typeof contentJson === 'object') {
    return contentJson
  }
  try {
    return JSON.parse(contentJson)
  } catch (e) {
    return null
  }
}

function selectCustomerContext(item) {
  const normalizedItem = normalizeRecommendationRow(item)
  selectedCustomer.value = normalizedItem
  selectedCustomerId.value = normalizedItem.customerId
  loadRecentAudioRecords(normalizedItem.customerId, true)
}

function selectCustomerAndGenerateDraft(item) {
  selectCustomerContext(item)
  nextTick(() => generateDraft())
}

function selectPreviewCustomer() {
  if (!displayCurrentCustomer.value) {
    ElMessage.info('暂无可查看的客户依据')
    return
  }
  selectCustomerContext(displayCurrentCustomer.value)
}

function selectActiveWorkbenchCustomer() {
  selectPreviewCustomer()
}

function getDisplayAiScore(item) {
  return item?.aiScore ?? item?.priorityScore ?? item?.ruleScore ?? '-'
}

function generateForActiveWorkbenchCustomer() {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (!activeWorkbenchCustomer.value) {
    usePrompt('帮我生成一段电话开场白')
    return
  }
  if (!selectedCustomerId.value || selectedCustomerId.value !== activeWorkbenchCustomer.value.customerId) {
    selectCustomerAndGenerateDraft(activeWorkbenchCustomer.value)
    return
  }
  generateDraft()
}

function getPriorityTodoKey(item) {
  if (!item) return ''
  return String(item.customerId || item.customerName || '')
}

function isPriorityTodoLoading(item) {
  const key = getPriorityTodoKey(item)
  return !!(key && priorityTodoLoading.value[key])
}

function isPriorityTodoCreated(item) {
  return !!(item && (item.todoCreated || item.todoUpdated || item.agentTodoCreated || item.agentTodoId || item.todoId))
}

function setPriorityTodoLoading(item, loading) {
  const key = getPriorityTodoKey(item)
  if (!key) return
  if (loading) {
    priorityTodoLoading.value = { ...priorityTodoLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...priorityTodoLoading.value }
  delete nextLoading[key]
  priorityTodoLoading.value = nextLoading
}

function isPriorityFeedbackLoading(item) {
  const key = getPriorityTodoKey(item)
  return !!(key && priorityFeedbackLoading.value[key])
}

function isPriorityIgnored(item) {
  return !!(item && (item.feedbackIgnored || item.adoptionFeedbackStatus === 'ignored_today'))
}

function setPriorityFeedbackLoading(item, loading) {
  const key = getPriorityTodoKey(item)
  if (!key) return
  if (loading) {
    priorityFeedbackLoading.value = { ...priorityFeedbackLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...priorityFeedbackLoading.value }
  delete nextLoading[key]
  priorityFeedbackLoading.value = nextLoading
}

function isPriorityApprovalLoading(item) {
  const key = getPriorityTodoKey(item)
  return !!(key && priorityApprovalLoading.value[key])
}

function setPriorityApprovalLoading(item, loading) {
  const key = getPriorityTodoKey(item)
  if (!key) return
  if (loading) {
    priorityApprovalLoading.value = { ...priorityApprovalLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...priorityApprovalLoading.value }
  delete nextLoading[key]
  priorityApprovalLoading.value = nextLoading
}

function markPriorityIgnored(item, feedback = {}) {
  if (!item) return
  const patch = {
    feedbackIgnored: true,
    adoptionFeedbackStatus: 'ignored_today',
    feedbackReason: feedback.feedbackReason || item.feedbackReason || 'other',
    feedbackReasonText: feedback.feedbackReasonText || item.feedbackReasonText || getIgnoreReasonLabel(feedback.feedbackReason || item.feedbackReason || 'other')
  }
  Object.assign(item, patch)
  const customerId = item.customerId
  if (customerId != null) {
    priorityRows.value = priorityRows.value.filter(row => String(row.customerId) !== String(customerId))
    messages.value.forEach(message => {
      if (message.toolName === 'recommendTodayPriority' && Array.isArray(message.toolResult)) {
        message.toolResult = message.toolResult.filter(row => String(row.customerId) !== String(customerId))
      }
    })
    if (selectedCustomer.value && selectedCustomer.value.customerId === customerId) {
      Object.assign(selectedCustomer.value, patch)
    }
  }
}

function markPriorityTodoCreated(item, data = {}) {
  if (!item) return
  const todoId = data.todoId || item.todoId || item.agentTodoId || null
  const patch = {
    todoCreated: data.todoCreated !== false,
    todoUpdated: !!data.todoUpdated,
    agentTodoCreated: true,
    agentTodoId: todoId
  }
  Object.assign(item, patch)
  const customerId = item.customerId
  if (customerId != null) {
    priorityRows.value
      .filter(row => row.customerId === customerId)
      .forEach(row => Object.assign(row, patch))
    messages.value.forEach(message => {
      if (message.toolName === 'recommendTodayPriority' && Array.isArray(message.toolResult)) {
        message.toolResult
          .filter(row => row.customerId === customerId)
          .forEach(row => Object.assign(row, patch))
      }
    })
    if (selectedCustomer.value && selectedCustomer.value.customerId === customerId) {
      Object.assign(selectedCustomer.value, patch)
    }
  }
}

function requestPriorityApproval(item) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (!item || !item.customerId) {
    ElMessage.warning('缺少客户信息，无法提交确认')
    return
  }
  const content = buildPriorityTodoContent(item)
  if (!content) {
    ElMessage.warning('推荐内容为空，无法提交确认')
    return
  }
  setPriorityApprovalLoading(item, true)
  requestSalesAgentApproval({
    conversationId: currentConversationId.value,
    customerId: item.customerId,
    actionType: 'today_priority_todo_created',
    title: buildPriorityTodoTitle(item),
    content,
    createTodo: true,
    sourceType: 'today_priority',
    sourcePayload: JSON.stringify(buildPrioritySourcePayload(item))
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '提交确认失败，请稍后再试'))
      return
    }
    ElMessage.success(`已提交「${item.customerName || '未命名客户'}」待办确认`)
    loadApprovals(false)
    appendActionAssistantMessage(`已提交人工确认：${item.customerName || '未命名客户'}\n确认后会创建或更新跟进待办。`)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '提交确认请求失败，请稍后再试'))
  }).finally(() => {
    setPriorityApprovalLoading(item, false)
    scrollToBottom()
  })
}

function createPriorityTodo(item) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (!item || !item.customerId) {
    ElMessage.warning('缺少客户信息，无法创建待办')
    return
  }
  if (isPriorityTodoCreated(item) || isPriorityTodoLoading(item)) {
    return
  }
  const content = buildPriorityTodoContent(item)
  if (!content) {
    ElMessage.warning('推荐内容为空，无法创建待办')
    return
  }
  setPriorityTodoLoading(item, true)
  adoptSalesAgentSuggestion({
    conversationId: currentConversationId.value,
    customerId: item.customerId,
    actionType: 'today_priority_todo_created',
    title: buildPriorityTodoTitle(item),
    content,
    createTodo: true,
    sourceType: 'today_priority',
    sourcePayload: JSON.stringify(buildPrioritySourcePayload(item))
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '创建跟进待办失败，请稍后再试'))
      return
    }
    markPriorityTodoCreated(item, data)
    const customerName = item.customerName || '未命名客户'
    const nextAction = item.nextAction || firstText(item.reasons, item.llmReason || '建议今天完成一次有效触达，并在跟进记录里同步客户反馈。')
    ElMessage.success(`已为「${customerName}」创建/更新跟进待办`)
    loadClosureMetrics()
    appendActionAssistantMessage(`已创建跟进待办：${customerName}\n下一步：${nextAction}`)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '创建跟进待办请求失败，请稍后再试'))
  }).finally(() => {
    setPriorityTodoLoading(item, false)
    scrollToBottom()
  })
}

function openIgnoreDialog(item) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (!item || !item.customerId) {
    ElMessage.warning('缺少客户信息，无法记录反馈')
    return
  }
  if (isPriorityFeedbackLoading(item) || isPriorityIgnored(item)) {
    return
  }
  pendingIgnoreItem.value = item
  ignoreReason.value = 'already_contacted'
  ignoreReasonText.value = ''
  ignoreDialogVisible.value = true
}

function closeIgnoreDialog() {
  if (ignoreSubmitting.value) return
  ignoreDialogVisible.value = false
  pendingIgnoreItem.value = null
  ignoreReasonText.value = ''
}

function submitIgnoreReason() {
  ignorePriorityRecommendation(pendingIgnoreItem.value, {
    feedbackReason: ignoreReason.value,
    feedbackReasonText: getIgnoreReasonLabel(ignoreReason.value, ignoreReasonText.value)
  })
}

function ignorePriorityRecommendation(item, feedback = {}) {
  if (!item || !item.customerId) {
    ElMessage.warning('缺少客户信息，无法记录反馈')
    return
  }
  if (isPriorityFeedbackLoading(item) || isPriorityIgnored(item)) {
    return
  }
  ignoreSubmitting.value = true
  setPriorityFeedbackLoading(item, true)
  recordSalesAgentFeedback({
    conversationId: currentConversationId.value,
    customerId: item.customerId,
    actionType: 'today_priority_ignored',
    title: buildPriorityIgnoreTitle(item),
    content: buildPriorityIgnoreContent(item, feedback),
    feedbackReason: feedback.feedbackReason || 'other',
    feedbackReasonText: feedback.feedbackReasonText || '',
    createTodo: false,
    sourceType: 'today_priority',
    sourcePayload: JSON.stringify({
      ...buildPrioritySourcePayload(item),
      feedbackReason: feedback.feedbackReason || 'other',
      feedbackReasonText: feedback.feedbackReasonText || ''
    })
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '反馈记录失败，请稍后再试'))
      return
    }
    const customerName = item.customerName || '未命名客户'
    const reasonText = data.feedbackReasonText || feedback.feedbackReasonText || getIgnoreReasonLabel(feedback.feedbackReason)
    markPriorityIgnored(item, {
      feedbackReason: data.feedbackReason || feedback.feedbackReason || 'other',
      feedbackReasonText: reasonText
    })
    ignoreDialogVisible.value = false
    ElMessage.success(`已将「${customerName}」标记为暂不跟进`)
    appendActionAssistantMessage(`已记录反馈：${customerName} 暂不跟进。原因：${reasonText || '其他'}。后续刷新今日优先客户时，起初小云会降低这类重复推荐。`)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '反馈记录请求失败，请稍后再试'))
  }).finally(() => {
    ignoreSubmitting.value = false
    pendingIgnoreItem.value = null
    setPriorityFeedbackLoading(item, false)
    scrollToBottom()
  })
}

function buildPriorityTodoTitle(item) {
  return `跟进客户：${item?.customerName || '未命名客户'}`
}

function buildPriorityIgnoreTitle(item) {
  return `暂不跟进客户：${item?.customerName || '未命名客户'}`
}

function buildPriorityIgnoreContent(item, feedback = {}) {
  if (!item) return ''
  const reasonText = feedback.feedbackReasonText || getIgnoreReasonLabel(feedback.feedbackReason)
  return [
    `客户：${item.customerName || '未命名客户'}`,
    `反馈：今日暂不跟进`,
    reasonText ? `原因：${reasonText}` : '',
    `原推荐分：${item.priorityScore ?? item.aiScore ?? '-'}`,
    `原推荐原因：${firstText(item.reasons, item.llmReason || item.nextAction || '暂无推荐原因')}`
  ].filter(Boolean).join('\n')
}

function getIgnoreReasonLabel(value, fallback = '') {
  const option = ignoreReasonOptions.find(item => item.value === value)
  return option ? option.label : (fallback || '其他')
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
    `推荐原因：${firstText(item.reasons, item.llmReason || '暂无推荐原因')}`,
    item.recommendationSource ? `推荐来源：${formatRecommendationSource(item.recommendationSource)}` : '',
    item.risks && item.risks.length ? `风险提示：${firstText(compactList(item.risks, 3), '')}` : '',
    item.evidenceFields && item.evidenceFields.length ? `依据字段：${compactList(item.evidenceFields, 3).map(formatEvidenceField).join('、')}` : '',
    item.manualCheckItems && item.manualCheckItems.length ? `人工确认项：${compactList(item.manualCheckItems, 3).join('；')}` : '',
    item.nextAction ? `建议动作：${item.nextAction}` : ''
  ].filter(Boolean).join('\n')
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

function openIgnoredFeedbackDialog() {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  ignoredFeedbackDialogVisible.value = true
}

function loadIgnoredFeedback() {
  ignoredFeedbackLoading.value = true
  listIgnoredSalesAgentFeedback({ limit: 50 }).then(res => {
    ignoredFeedbackRows.value = normalizeIgnoredFeedbackRows(res.data || [])
  }).catch(() => {
    ignoredFeedbackRows.value = []
  }).finally(() => {
    ignoredFeedbackLoading.value = false
  })
}

function normalizeIgnoredFeedbackRows(rows) {
  return (Array.isArray(rows) ? rows : []).map(row => {
    const content = parseContentJson(row.actionContent) || {}
    const sourcePayload = parseContentJson(content.sourcePayload) || {}
    const customerId = row.actionTargetId || content.customerId || sourcePayload.customerId
    return {
      ...row,
      customerId,
      customerName: sourcePayload.customerName || extractCustomerNameFromTitle(row.actionTitle) || `客户${customerId || ''}`,
      feedbackReason: content.feedbackReason || sourcePayload.feedbackReason || 'other',
      feedbackReasonText: content.feedbackReasonText || sourcePayload.feedbackReasonText || getIgnoreReasonLabel(content.feedbackReason || sourcePayload.feedbackReason),
      createTime: row.createTime || row.adoptedTime
    }
  })
}

function extractCustomerNameFromTitle(title) {
  const text = String(title || '')
  const index = text.indexOf('：')
  return index >= 0 ? text.slice(index + 1).trim() : ''
}

function isRestoreFeedbackLoading(item) {
  const key = String(item?.customerId || item?.id || '')
  return !!(key && restoreFeedbackLoading.value[key])
}

function setRestoreFeedbackLoading(item, loading) {
  const key = String(item?.customerId || item?.id || '')
  if (!key) return
  if (loading) {
    restoreFeedbackLoading.value = { ...restoreFeedbackLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...restoreFeedbackLoading.value }
  delete nextLoading[key]
  restoreFeedbackLoading.value = nextLoading
}

function restoreIgnoredFeedback(item) {
  if (!item || !item.customerId) {
    ElMessage.warning('缺少客户信息，无法恢复推荐')
    return
  }
  if (isRestoreFeedbackLoading(item)) {
    return
  }
  setRestoreFeedbackLoading(item, true)
  restoreSalesAgentFeedback({
    conversationId: currentConversationId.value,
    customerId: item.customerId,
    actionType: 'today_priority_restored',
    title: `恢复推荐客户：${item.customerName || '未命名客户'}`,
    content: `恢复推荐：${item.customerName || '未命名客户'}`,
    createTodo: false,
    sourceType: 'today_priority_feedback_restore',
    sourcePayload: JSON.stringify({
      customerId: item.customerId,
      customerName: item.customerName || '',
      restoredFromActionLogId: item.id || null,
      feedbackReason: item.feedbackReason || '',
      feedbackReasonText: item.feedbackReasonText || ''
    })
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '恢复推荐失败，请稍后再试'))
      return
    }
    ignoredFeedbackRows.value = ignoredFeedbackRows.value.filter(row => String(row.customerId) !== String(item.customerId))
    ElMessage.success(`已恢复「${item.customerName || '未命名客户'}」推荐`)
    appendActionAssistantMessage(`已恢复推荐：${item.customerName || '未命名客户'}。刷新今日优先客户后，起初小云会重新纳入判断。`)
    loadTodayPriority(true)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '恢复推荐请求失败，请稍后再试'))
  }).finally(() => {
    setRestoreFeedbackLoading(item, false)
  })
}

function openApprovalDialog() {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  approvalDialogVisible.value = true
}

function loadApprovals(showLoading = true) {
  if (showLoading) {
    approvalLoading.value = true
  }
  return listSalesAgentApprovals({ status: 'pending', limit: 50 }).then(res => {
    approvalRows.value = normalizeApprovalRows(res.data || [])
  }).catch(() => {
    approvalRows.value = []
  }).finally(() => {
    if (showLoading) {
      approvalLoading.value = false
    }
  })
}

function normalizeApprovalRows(rows) {
  return (Array.isArray(rows) ? rows : []).map(row => {
    const requestContent = parseContentJson(row.requestContent) || {}
    const sourcePayload = parseContentJson(requestContent.sourcePayload) || {}
    return {
      ...row,
      requestContentJson: requestContent,
      sourcePayloadJson: sourcePayload,
      customerName: sourcePayload.customerName || extractCustomerNameFromTitle(requestContent.title) || `客户${row.targetId || ''}`
    }
  })
}

function formatApprovalTitle(item) {
  const request = item?.requestContentJson || {}
  return request.title || item?.remark || 'Agent待确认动作'
}

function formatApprovalSummary(item) {
  const request = item?.requestContentJson || {}
  const source = item?.sourcePayloadJson || {}
  const action = request.createTodo ? '确认后创建或更新跟进待办' : '确认后记录采纳'
  const reason = source.nextAction || source.reason || request.content || ''
  return `${item?.customerName || '未命名客户'} · ${action}${reason ? ' · ' + String(reason).slice(0, 60) : ''}`
}

function formatApprovalStatus(status) {
  const map = {
    pending: '待确认',
    approved: '已确认',
    rejected: '已驳回',
    cancelled: '已取消',
    executed: '已执行'
  }
  return map[status] || '未知'
}

function getApprovalStatusType(status) {
  if (status === 'pending') return 'warning'
  if (status === 'executed' || status === 'approved') return 'success'
  if (status === 'rejected') return 'danger'
  return 'info'
}

function isApprovalDecisionLoading(item) {
  const key = String(item?.id || '')
  return !!(key && approvalDecisionLoading.value[key])
}

function setApprovalDecisionLoading(item, loading) {
  const key = String(item?.id || '')
  if (!key) return
  if (loading) {
    approvalDecisionLoading.value = { ...approvalDecisionLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...approvalDecisionLoading.value }
  delete nextLoading[key]
  approvalDecisionLoading.value = nextLoading
}

function approveApproval(item) {
  if (!item || !item.id || isApprovalDecisionLoading(item)) return
  setApprovalDecisionLoading(item, true)
  approveSalesAgentApproval(item.id).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '确认执行失败，请稍后再试'))
      return
    }
    ElMessage.success('已确认并执行')
    approvalRows.value = approvalRows.value.filter(row => row.id !== item.id)
    markExecutedApprovalTarget(item, data)
    loadClosureMetrics()
    appendActionAssistantMessage(`已确认执行：${formatApprovalTitle(item)}`)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '确认执行请求失败，请稍后再试'))
  }).finally(() => {
    setApprovalDecisionLoading(item, false)
    scrollToBottom()
  })
}

function rejectApproval(item) {
  if (!item || !item.id || isApprovalDecisionLoading(item)) return
  ElMessageBox.prompt('可以填写驳回原因，便于后续复盘。', '驳回确认单', {
    confirmButtonText: '驳回',
    cancelButtonText: '取消',
    inputPlaceholder: '例如：客户归属需先确认'
  }).then(({ value }) => {
    setApprovalDecisionLoading(item, true)
    return rejectSalesAgentApproval(item.id, { reason: value || '' })
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '驳回失败，请稍后再试'))
      return
    }
    ElMessage.success('已驳回')
    approvalRows.value = approvalRows.value.filter(row => row.id !== item.id)
  }).catch(error => {
    if (error !== 'cancel') {
      ElMessage.error(resolveAdoptErrorMessage(error, '驳回请求失败，请稍后再试'))
    }
  }).finally(() => {
    setApprovalDecisionLoading(item, false)
  })
}

function markExecutedApprovalTarget(item, data = {}) {
  const request = item?.requestContentJson || {}
  const customerId = request.customerId || item?.targetId
  if (!customerId || !request.createTodo) return
  const patch = {
    todoCreated: data.todoCreated !== false,
    todoUpdated: !!data.todoUpdated,
    agentTodoCreated: true,
    agentTodoId: data.todoId || null,
    todoId: data.todoId || null
  }
  priorityRows.value
    .filter(row => row.customerId === customerId)
    .forEach(row => Object.assign(row, patch))
  messages.value.forEach(message => {
    if (message.toolName === 'recommendTodayPriority' && Array.isArray(message.toolResult)) {
      message.toolResult
        .filter(row => row.customerId === customerId)
        .forEach(row => Object.assign(row, patch))
    }
  })
  if (selectedCustomer.value && selectedCustomer.value.customerId === customerId) {
    Object.assign(selectedCustomer.value, patch)
  }
}

function getContextTodoKey(message) {
  if (!message) return ''
  return String(resolveContextCustomerId(message) || message.id || '')
}

function isContextTodoLoading(message) {
  const key = getContextTodoKey(message)
  return !!(key && contextTodoLoading.value[key])
}

function isContextTodoCreated(message) {
  const result = message?.toolResult || {}
  return !!(message && (message.contextTodoCreated || message.contextTodoUpdated || message.contextTodoId || message.agentTodoId || result.agentTodoId || result.todoId))
}

function setContextTodoLoading(message, loading) {
  const key = getContextTodoKey(message)
  if (!key) return
  if (loading) {
    contextTodoLoading.value = { ...contextTodoLoading.value, [key]: true }
    return
  }
  const nextLoading = { ...contextTodoLoading.value }
  delete nextLoading[key]
  contextTodoLoading.value = nextLoading
}

function createContextTodo(message) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (message?.isStreaming) {
    ElMessage.warning('分析还在输出中，请等待完整内容后再创建待办')
    return
  }
  const customerId = resolveContextCustomerId(message)
  if (!customerId) {
    ElMessage.warning('缺少客户信息，无法创建待办')
    return
  }
  if (isContextTodoCreated(message) || isContextTodoLoading(message)) {
    return
  }
  const content = buildContextTodoContent(message)
  if (!content) {
    ElMessage.warning('单客户分析内容为空，无法创建待办')
    return
  }
  setContextTodoLoading(message, true)
  adoptSalesAgentSuggestion({
    conversationId: currentConversationId.value,
    customerId,
    actionType: 'customer_context_todo_created',
    title: buildContextTodoTitle(message),
    content,
    createTodo: true,
    sourceType: 'customer_context_plan',
    sourcePayload: JSON.stringify(buildContextSourcePayload(message))
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '创建跟进待办失败，请稍后再试'))
      return
    }
    markContextTodoCreated(message, data)
    const customerName = resolveContextCustomerName(message)
    const todayAction = extractContextSection(message?.content, '今天动作') || '请按单客户方案完成一次有效跟进，并补充正式跟进记录。'
    ElMessage.success(`已为「${customerName}」创建/更新跟进待办`)
    loadClosureMetrics()
    appendActionAssistantMessage(`已创建单客户跟进待办：${customerName}\n今日动作：${todayAction}`)
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '创建跟进待办请求失败，请稍后再试'))
  }).finally(() => {
    setContextTodoLoading(message, false)
    scrollToBottom()
  })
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
      if (row !== message && row.toolName === 'queryCustomerContext' && resolveContextCustomerId(row) === customerId) {
        Object.assign(row, patch)
      }
    })
    priorityRows.value
      .filter(row => row.customerId === customerId)
      .forEach(row => Object.assign(row, { agentTodoCreated: true, agentTodoId: todoId }))
    if (selectedCustomer.value && selectedCustomer.value.customerId === customerId) {
      Object.assign(selectedCustomer.value, { agentTodoCreated: true, agentTodoId: todoId })
    }
  }
}

function buildContextTodoTitle(message) {
  return `跟进客户：${resolveContextCustomerName(message)}`
}

function buildContextTodoContent(message) {
  const content = normalizePlainText(message?.content)
  const customerName = resolveContextCustomerName(message)
  const sections = [
    ['客户', customerName],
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
  const result = message?.toolResult || {}
  return result.customer || {}
}

function resolveContextCustomerId(message) {
  const customer = resolveContextCustomer(message)
  return customer.customerId || customer.id || message?.customerId || selectedCustomerId.value || null
}

function resolveContextCustomerName(message) {
  const customer = resolveContextCustomer(message)
  if (customer.customerName || customer.name) {
    return customer.customerName || customer.name
  }
  return selectedCustomer.value?.customerName || '未命名客户'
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
    if (isContextSectionStart(line)) {
      break
    }
    if (line) {
      collected.push(line)
    }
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

function appendActionAssistantMessage(content) {
  const assistantMessage = appendStreamingAssistantMessage()
  enqueueAnswerDelta(assistantMessage, content)
  markStreamDone(assistantMessage)
}

function clearCustomerContext() {
  selectedCustomer.value = null
  selectedCustomerId.value = null
  customerAudioRecords.value = []
  clearAudioSelection()
}

function usePrompt(prompt) {
  inputMessage.value = prompt
}

function startNewChat() {
  clearCustomerContext()
  currentConversationId.value = null
  inputMessage.value = ''
  resetWelcomeMessage()
}

function loadRecentAudioRecords(customerId, refresh = false) {
  if (!customerId) {
    customerAudioRecords.value = []
    clearAudioSelection()
    return Promise.resolve([])
  }
  if (!refresh && customerAudioRecords.value.length && selectedCustomerId.value === customerId) {
    return Promise.resolve(customerAudioRecords.value)
  }
  audioLoading.value = true
  return listAudioAnalysis({ customerId, pageNum: 1, pageSize: 6 }).then(res => {
    const rows = Array.isArray(res.rows) ? res.rows.slice() : []
    rows.sort((a, b) => new Date(b.createTime || b.callTime || 0) - new Date(a.createTime || a.callTime || 0))
    customerAudioRecords.value = rows.slice(0, 6)
    if (selectedAudioRecordId.value && !customerAudioRecords.value.some(item => item.id === selectedAudioRecordId.value)) {
      clearAudioSelection()
    }
    return customerAudioRecords.value
  }).catch(() => {
    customerAudioRecords.value = []
    clearAudioSelection()
    return []
  }).finally(() => {
    audioLoading.value = false
  })
}

function selectAudioRecord(item) {
  selectedAudioRecord.value = item
  selectedAudioRecordId.value = item?.id || null
}

function clearAudioSelection() {
  selectedAudioRecord.value = null
  selectedAudioRecordId.value = null
}

async function sendMessage() {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  const content = inputMessage.value.trim()
  if (!content || chatLoading.value) return
  messages.value.push({ id: nextMessageId(), role: 'user', content })
  inputMessage.value = ''
  chatLoading.value = true
  const assistantMessage = appendStreamingAssistantMessage()
  scrollToBottom({ force: true })
  const request = {
    conversationId: currentConversationId.value,
    message: content,
    customerId: selectedCustomerId.value,
    scenario: 'sales_agent_chat'
  }
  const streamController = new AbortController()
  let terminalReceived = false
  try {
    await chatWithSalesAgentStream(request, event => {
      handleStreamEvent(event, assistantMessage)
      if (isTerminalStreamEvent(event)) {
        terminalReceived = true
      }
    }, { signal: streamController.signal })
    if (terminalReceived) {
      ensureStreamDone(assistantMessage)
    } else {
      markStreamInterrupted(assistantMessage)
    }
  } catch (e) {
    if (!terminalReceived) {
      markFrontendFallback(assistantMessage, e)
      enqueueReasoningStep(assistantMessage, {
        title: '流式连接异常',
        content: '未能建立 Agent 流式连接，本次不会回落到阻塞接口，请稍后重试。'
      })
      enqueueAnswerDelta(assistantMessage, '流式连接失败，请检查网络、登录状态或起初小云服务配置后重试。')
      markStreamDone(assistantMessage)
    }
  } finally {
    await waitForStreamPlayback(assistantMessage)
    chatLoading.value = false
    scrollToBottom()
  }
}

function createStreamingAssistantMessage() {
  const assistantMessage = {
    id: nextMessageId(),
    role: 'assistant',
    content: '',
    reasoningSteps: [],
    reasoningComplete: false,
    suggestions: [],
    isStreaming: true,
    answerStarted: false,
    pendingToolName: null,
    pendingToolResult: null,
    pendingDraft: null,
    streamDebug: createStreamDebug()
  }
  initStreamPlayback(assistantMessage)
  return assistantMessage
}

function appendStreamingAssistantMessage() {
  messages.value.push(createStreamingAssistantMessage())
  return messages.value[messages.value.length - 1]
}

function handleStreamEvent(event, assistantMessage) {
  const data = event?.data || {}
  const eventName = event?.event
  recordStreamEvent(assistantMessage, eventName, data)
  applyTrustMetadata(assistantMessage, data)
  if (eventName === 'analysis_step_start') {
    enqueueReasoningStepStart(assistantMessage, data)
    scrollToBottom()
    return
  }
  if (eventName === 'analysis_step_delta') {
    enqueueReasoningStepDelta(assistantMessage, data.stepId, data.delta || data.content || '', data.title)
    scrollToBottom()
    return
  }
  if (eventName === 'analysis_step_done') {
    enqueueReasoningStepDone(assistantMessage, data.stepId, data.title)
    scrollToBottom()
    return
  }
  const shouldRenderLegacyStep = ['thinking_start', 'step', 'tool_start', 'reasoning_summary', 'tool_delta', 'tool_done'].includes(eventName)
    || (eventName === 'tool_result' && !data.seq)
  if (shouldRenderLegacyStep) {
    enqueueReasoningStep(assistantMessage, {
      title: data.title || formatStreamEventTitle(eventName),
      content: data.content || ''
    })
  }
  if (eventName === 'tool_result' || eventName === 'tool_done' || eventName === 'card_ready') {
    assistantMessage.pendingToolName = data.toolName || assistantMessage.pendingToolName
    assistantMessage.pendingToolResult = normalizeToolResult(data)
    assistantMessage.pendingDraft = data.draft || assistantMessage.pendingDraft || null
    if (assistantMessage.pendingDraft) {
      applyTrustMetadata(assistantMessage.pendingDraft, assistantMessage.pendingDraft)
    }
    if (assistantMessage.answerStarted) {
      revealPendingToolPayload(assistantMessage)
    }
  }
  if (eventName === 'answer_start') {
    ensureStreamPlayback(assistantMessage).answerStartReceived = true
    if (!assistantMessage.content) {
      assistantMessage.content = ''
    }
  }
  if (eventName === 'answer_delta') {
    enqueueAnswerDelta(assistantMessage, data.delta || data.content || '')
  }
  if (eventName === 'stream_fallback') {
    markBackendFallback(assistantMessage, data)
    enqueueReasoningStep(assistantMessage, {
      title: 'Stream fallback',
      content: data.content || data.errorMessage || 'The streaming model call fell back to a non-streaming response.'
    })
  }
  if (eventName === 'error') {
    const playback = assistantMessage.streamPlayback
    if (!playback?.answerReceived) {
      enqueueAnswerDelta(assistantMessage, data.errorMessage || data.content || '请求失败，请检查起初小云配置或稍后重试。')
    }
    markStreamDone(assistantMessage)
  }
  if (eventName === 'done') {
    const response = data || {}
    if (response.conversationId) {
      currentConversationId.value = response.conversationId
    }
    assistantMessage.intent = response.intent
    assistantMessage.suggestions = response.suggestions || assistantMessage.suggestions || []
    applyTrustMetadata(assistantMessage, response)
    assistantMessage.pendingToolName = response.toolName || assistantMessage.pendingToolName
    if (response.toolResult) {
      assistantMessage.pendingToolResult = normalizeToolResult(response)
    }
    assistantMessage.pendingDraft = response.draft || assistantMessage.pendingDraft || null
    if (assistantMessage.pendingDraft) {
      applyTrustMetadata(assistantMessage.pendingDraft, assistantMessage.pendingDraft)
    }
    const playback = assistantMessage.streamPlayback
    if (!playback?.answerReceived) {
      if (response.success === false) {
        enqueueAnswerDelta(assistantMessage, response.errorMessage || '起初小云暂时无法回答，请稍后再试。')
      } else if (response.answer) {
        enqueueAnswerDelta(assistantMessage, response.answer)
      } else if (!assistantMessage.content) {
        enqueueAnswerDelta(assistantMessage, '我暂时没有生成有效回答。')
      }
    }
    markStreamDone(assistantMessage)
  }
  scrollToBottom()
}

function initStreamPlayback(assistantMessage) {
  const playback = {
    reasoningEventQueue: [],
    answerQueue: [],
    answerUnitQueue: [],
    reasoningPlaying: false,
    reasoningEventReceived: false,
    firstReasoningPainted: false,
    reasoningStepPaintCount: 0,
    lastReasoningStepId: null,
    answerPlaying: false,
    answerStartReceived: false,
    answerReceived: false,
    doneReceived: false,
    completed: false,
    answerCarry: 0,
    answerLastFrameAt: 0,
    answerPauseUntil: 0,
    timers: [],
    rafIds: [],
    resolve: null
  }
  playback.completionPromise = new Promise(resolve => {
    playback.resolve = resolve
  })
  assistantMessage.streamPlayback = playback
}

function createStreamDebug() {
  return {
    enabled: isStreamDebugEnabled(),
    mode: 'stream',
    startedAt: window.performance?.now ? window.performance.now() : Date.now(),
    firstEventMs: null,
    firstAnswerDeltaMs: null,
    eventCount: 0,
    answerDeltaCount: 0,
    maxAnswerDeltaChars: 0,
    lastEventGapMs: 0,
    lastEventAt: null,
    backendFallback: false,
    frontendFallback: false,
    error: ''
  }
}

function isStreamDebugEnabled() {
  const query = new URLSearchParams(window.location.search)
  return query.get('agentStreamDebug') === '1' || window.localStorage?.getItem('agentStreamDebug') === '1'
}

function recordStreamEvent(assistantMessage, eventName, data) {
  const debug = assistantMessage?.streamDebug
  if (!debug) return
  const now = window.performance?.now ? window.performance.now() : Date.now()
  debug.eventCount += 1
  if (debug.firstEventMs == null) {
    debug.firstEventMs = Math.round(now - debug.startedAt)
  }
  if (debug.lastEventAt != null) {
    debug.lastEventGapMs = Math.round(now - debug.lastEventAt)
  }
  debug.lastEventAt = now
  if (eventName === 'answer_delta') {
    const text = String(data?.delta || data?.content || '')
    debug.answerDeltaCount += 1
    debug.maxAnswerDeltaChars = Math.max(debug.maxAnswerDeltaChars, Array.from(text).length)
    if (debug.firstAnswerDeltaMs == null) {
      debug.firstAnswerDeltaMs = Math.round(now - debug.startedAt)
    }
  }
  if (debug.enabled) {
    console.debug('[sales-agent-stream]', eventName, data)
  }
}

function markBackendFallback(assistantMessage, data) {
  const debug = assistantMessage?.streamDebug
  if (!debug) return
  debug.backendFallback = true
  debug.mode = 'backend-fallback'
  debug.error = data?.errorMessage || data?.content || debug.error
}

function markFrontendFallback(assistantMessage, error) {
  const debug = assistantMessage?.streamDebug
  if (!debug) return
  debug.frontendFallback = true
  debug.mode = 'frontend-fallback'
  debug.error = error?.message || String(error || '')
}

function enqueueReasoningStep(assistantMessage, step) {
  enqueueReasoningEvent(assistantMessage, {
    type: 'legacy',
    title: step.title || '分析步骤',
    content: sanitizeStreamText(step.content || '')
  })
}

function enqueueReasoningStepStart(assistantMessage, data = {}) {
  const stepId = data.stepId || nextStreamStepId()
  enqueueReasoningEvent(assistantMessage, {
    type: 'start',
    stepId,
    title: data.title || '分析步骤'
  })
  return stepId
}

function enqueueReasoningStepDelta(assistantMessage, stepId, text, title) {
  const delta = sanitizeStreamText(text)
  if (!delta) return
  enqueueReasoningEvent(assistantMessage, {
    type: 'delta',
    stepId,
    title: title || '分析步骤',
    delta
  })
}

function enqueueReasoningStepDone(assistantMessage, stepId, title) {
  enqueueReasoningEvent(assistantMessage, {
    type: 'done',
    stepId,
    title: title || '分析步骤'
  })
}

function enqueueReasoningEvent(assistantMessage, event) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.reasoningEventReceived = true
  playback.reasoningEventQueue.push(event)
  assistantMessage.reasoningComplete = false
  playReasoningEventQueue(assistantMessage)
}

async function playReasoningEventQueue(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (playback.reasoningPlaying) return
  playback.reasoningPlaying = true
  while (playback.reasoningEventQueue.length) {
    const event = playback.reasoningEventQueue.shift()
    if (event.type === 'start') {
      await revealReasoningStepStart(assistantMessage, event)
    } else if (event.type === 'delta') {
      await revealReasoningStepDelta(assistantMessage, event)
    } else if (event.type === 'done') {
      await revealReasoningStepDone(assistantMessage, event)
    } else if (event.type === 'legacy') {
      await revealLegacyReasoningStep(assistantMessage, event)
    }
    updateReasoningCompletion(assistantMessage)
    playAnswerQueue(assistantMessage)
  }
  playback.reasoningPlaying = false
  updateReasoningCompletion(assistantMessage)
  playAnswerQueue(assistantMessage)
  tryCompleteStreamPlayback(assistantMessage)
}

async function revealReasoningStepStart(assistantMessage, event) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (findReasoningStep(assistantMessage, event.stepId)) {
    playback.lastReasoningStepId = event.stepId
    playback.firstReasoningPainted = true
    return
  }
  await waitBeforeNextReasoningStep(assistantMessage)
  const step = {
    id: event.stepId || nextStreamStepId(),
    title: event.title || '分析步骤',
    content: '',
    done: false
  }
  assistantMessage.reasoningSteps.push(step)
  playback.reasoningStepPaintCount += 1
  playback.lastReasoningStepId = step.id
  playback.firstReasoningPainted = true
  scrollToBottom()
}

async function revealReasoningStepDelta(assistantMessage, event) {
  const playback = ensureStreamPlayback(assistantMessage)
  const stepId = event.stepId || playback.lastReasoningStepId || nextStreamStepId()
  let step = findReasoningStep(assistantMessage, stepId)
  if (!step) {
    step = ensureReasoningStepVisible(assistantMessage, stepId, event.title)
  }
  playback.lastReasoningStepId = step.id
  await typeText(assistantMessage, event.delta, chunk => {
    step.content += chunk
  }, STREAM_STEP_CHAR_INTERVAL_MS, 1, 'reasoning')
}

async function revealReasoningStepDone(assistantMessage, event) {
  const playback = ensureStreamPlayback(assistantMessage)
  const stepId = event.stepId || playback.lastReasoningStepId
  const step = stepId ? findReasoningStep(assistantMessage, stepId) : null
  if (!step && stepId) {
    ensureReasoningStepVisible(assistantMessage, stepId, event.title).done = true
    return
  }
  if (step) {
    await streamDelay(assistantMessage, STREAM_REASONING_DONE_DELAY_MS)
    step.done = true
    playback.lastReasoningStepId = step.id
  }
}

async function revealLegacyReasoningStep(assistantMessage, event) {
  await waitBeforeNextReasoningStep(assistantMessage)
  const step = ensureReasoningStepVisible(assistantMessage, nextStreamStepId(), event.title)
  await typeText(assistantMessage, event.content, chunk => {
    step.content += chunk
  }, STREAM_STEP_CHAR_INTERVAL_MS, 1, 'reasoning')
  await streamDelay(assistantMessage, STREAM_REASONING_DONE_DELAY_MS)
  step.done = true
}

function waitBeforeNextReasoningStep(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  const delay = playback.reasoningStepPaintCount > 0 ? STREAM_REASONING_STEP_GAP_MS : STREAM_REASONING_FIRST_STEP_DELAY_MS
  return streamDelay(assistantMessage, delay)
}

function ensureReasoningStepVisible(assistantMessage, stepId, title) {
  const playback = ensureStreamPlayback(assistantMessage)
  const resolvedStepId = stepId || nextStreamStepId()
  let step = findReasoningStep(assistantMessage, resolvedStepId)
  if (step) return step
  step = {
    id: resolvedStepId,
    title: title || '分析步骤',
    content: '',
    done: false
  }
  assistantMessage.reasoningSteps.push(step)
  playback.reasoningStepPaintCount += 1
  playback.lastReasoningStepId = step.id
  playback.firstReasoningPainted = true
  scrollToBottom()
  return step
}

function updateReasoningCompletion(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  assistantMessage.reasoningComplete = assistantMessage.reasoningSteps.length > 0
    && !playback.reasoningPlaying
    && !playback.reasoningEventQueue.length
    && assistantMessage.reasoningSteps.every(step => step.done !== false)
}

function findReasoningStep(assistantMessage, stepId) {
  if (!assistantMessage || !stepId) return null
  return assistantMessage.reasoningSteps.find(step => step.id === stepId) || null
}

function enqueueAnswerDelta(assistantMessage, text) {
  const playback = ensureStreamPlayback(assistantMessage)
  const delta = sanitizeStreamText(text)
  if (!delta) return
  playback.answerReceived = true
  playback.answerQueue.push(delta)
  playAnswerQueue(assistantMessage)
}

async function playAnswerQueue(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (playback.answerPlaying) return
  if (!hasPendingAnswerPlayback(playback)) return
  if (!canStartAnswerPlayback(playback)) return
  playback.answerPlaying = true
  if (!assistantMessage.answerStarted) {
    assistantMessage.content = ''
    assistantMessage.answerStarted = true
    revealPendingToolPayload(assistantMessage)
  }
  playback.answerCarry = Math.max(1, playback.answerCarry || 0)
  playback.answerLastFrameAt = 0
  playAnswerFrame(assistantMessage)
}

function canStartAnswerPlayback(playback) {
  return !playback.reasoningEventReceived
    || (!playback.reasoningPlaying && !playback.reasoningEventQueue.length)
}

function hasPendingAnswerPlayback(playback) {
  return !!(playback?.answerQueue?.length || playback?.answerUnitQueue?.length)
}

function markStreamDone(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  playback.doneReceived = true
  if (!playback.reasoningPlaying && !playback.reasoningEventQueue.length) {
    updateReasoningCompletion(assistantMessage)
  }
  tryCompleteStreamPlayback(assistantMessage)
}

function tryCompleteStreamPlayback(assistantMessage) {
  const playback = assistantMessage?.streamPlayback
  if (!playback || playback.completed || !playback.doneReceived) return
  if (playback.reasoningPlaying || playback.answerPlaying || playback.reasoningEventQueue.length || playback.answerQueue.length || playback.answerUnitQueue?.length) return
  assistantMessage.isStreaming = false
  revealPendingToolPayload(assistantMessage)
  playback.completed = true
  if (typeof playback.resolve === 'function') {
    playback.resolve()
  }
  loadConversations()
  scrollToBottom()
}

function waitForStreamPlayback(assistantMessage) {
  return assistantMessage?.streamPlayback?.completionPromise || Promise.resolve()
}

function isTerminalStreamEvent(event) {
  return event?.event === 'done' || event?.event === 'error'
}

function ensureStreamDone(assistantMessage) {
  const playback = assistantMessage?.streamPlayback
  if (playback && !playback.doneReceived) {
    markStreamDone(assistantMessage)
  }
}

function markStreamInterrupted(assistantMessage) {
  markFrontendFallback(assistantMessage, new Error('stream ended before terminal event'))
  enqueueReasoningStep(assistantMessage, {
    title: '流式连接提前结束',
    content: '前端没有收到 Agent 的结束信号，本次回答可能不完整。'
  })
  enqueueAnswerDelta(assistantMessage, '\n\n提示：本次流式连接提前结束，回答可能不完整。请重新发送问题或刷新后再试。')
  markStreamDone(assistantMessage)
}

function ensureStreamPlayback(assistantMessage) {
  if (!assistantMessage.streamPlayback) {
    initStreamPlayback(assistantMessage)
  }
  return assistantMessage.streamPlayback
}

function streamDelay(assistantMessage, ms) {
  const playback = ensureStreamPlayback(assistantMessage)
  return new Promise(resolve => {
    const timer = window.setTimeout(resolve, ms)
    playback.timers.push(timer)
  })
}

async function typeText(assistantMessage, text, append, interval, chunkSize, mode = 'answer') {
  const value = String(text || '')
  const units = splitStreamUnits(value, mode)
  for (let index = 0; index < units.length;) {
    const currentChunkSize = resolveStreamChunkSize(units, index, chunkSize, mode)
    const chunk = units.slice(index, index + currentChunkSize).join('')
    append(chunk)
    index += currentChunkSize
    scrollToBottom()
    await streamDelay(assistantMessage, resolveTypingDelay(chunk, interval, mode))
  }
}

function playAnswerFrame(assistantMessage) {
  const playback = ensureStreamPlayback(assistantMessage)
  if (!canStartAnswerPlayback(playback)) {
    playback.answerPlaying = false
    return
  }
  moveAnswerDeltasToUnitQueue(playback)
  if (!playback.answerUnitQueue.length) {
    playback.answerPlaying = false
    tryCompleteStreamPlayback(assistantMessage)
    return
  }
  const rafId = window.requestAnimationFrame(now => {
    if (!assistantMessage.isStreaming && !playback.answerUnitQueue.length && !playback.answerQueue.length) {
      playback.answerPlaying = false
      tryCompleteStreamPlayback(assistantMessage)
      return
    }
    if (playback.answerPauseUntil && now < playback.answerPauseUntil) {
      playAnswerFrame(assistantMessage)
      return
    }
    const elapsed = playback.answerLastFrameAt ? Math.max(0, now - playback.answerLastFrameAt) : 0
    playback.answerLastFrameAt = now
    playback.answerCarry += elapsed * resolveAnswerTypingSpeed(playback) / 1000
    let take = Math.max(1, Math.floor(playback.answerCarry))
    take = Math.min(take, resolveAnswerFrameTake(playback))
    if (take <= 0) {
      playAnswerFrame(assistantMessage)
      return
    }
    let appended = ''
    let pauseDelay = 0
    while (take > 0) {
      moveAnswerDeltasToUnitQueue(playback)
      const unit = playback.answerUnitQueue.shift()
      if (!unit) break
      appended += unit
      take -= 1
      playback.answerCarry = Math.max(0, playback.answerCarry - 1)
      if (isStrongPauseUnit(unit) || unit === '\n') {
        pauseDelay = STREAM_PUNCTUATION_PAUSE_MS
        break
      }
      if (isSoftPauseUnit(unit)) {
        pauseDelay = STREAM_COMMA_PAUSE_MS
        break
      }
    }
    if (appended) {
      assistantMessage.content += appended
      scrollToBottom()
      if (pauseDelay) {
        playback.answerPauseUntil = now + pauseDelay
      }
    }
    playAnswerFrame(assistantMessage)
  })
  playback.rafIds.push(rafId)
}

function moveAnswerDeltasToUnitQueue(playback) {
  if (!playback.answerUnitQueue) {
    playback.answerUnitQueue = []
  }
  while (playback.answerQueue.length) {
    const delta = playback.answerQueue.shift()
    playback.answerUnitQueue.push(...splitStreamUnits(delta, 'answer'))
  }
}

function splitStreamUnits(text, mode = 'answer') {
  const chars = Array.from(String(text || ''))
  if (mode === 'reasoning') {
    return chars
  }
  const units = []
  let latinBuffer = ''
  chars.forEach(char => {
    if (/^[A-Za-z0-9_./#%+-]$/.test(char)) {
      latinBuffer += char
      return
    }
    if (latinBuffer) {
      units.push(latinBuffer)
      latinBuffer = ''
    }
    units.push(char)
  })
  if (latinBuffer) {
    units.push(latinBuffer)
  }
  return units
}

function resolveStreamChunkSize(units, index, chunkSize, mode) {
  const unit = units[index] || ''
  if (isStrongPauseUnit(unit) || isSoftPauseUnit(unit) || unit === '\n') return 1
  if (mode === 'reasoning') return 1
  if (/^[A-Za-z0-9_./#%+-]+$/.test(unit)) return 1
  return typeof chunkSize === 'function' ? Math.max(1, chunkSize()) : Math.max(1, Number(chunkSize) || 1)
}

function typeAnswerWithAnimationFrame(assistantMessage, text, append) {
  const playback = ensureStreamPlayback(assistantMessage)
  const value = String(text || '')
  if (!value) return Promise.resolve()
  return new Promise(resolve => {
    let index = 0
    let carry = 0
    let lastTime = window.performance.now()
    const tick = now => {
      const elapsed = Math.max(0, now - lastTime)
      lastTime = now
      carry += elapsed * resolveAnswerTypingSpeed(playback) / 1000
      let take = Math.floor(carry)
      if (take <= 0) {
        const rafId = window.requestAnimationFrame(tick)
        playback.rafIds.push(rafId)
        return
      }
      carry -= take
      const nextIndex = Math.min(value.length, index + take)
      append(value.slice(index, nextIndex))
      index = nextIndex
      scrollToBottom()
      if (index >= value.length) {
        resolve()
        return
      }
      const rafId = window.requestAnimationFrame(tick)
      playback.rafIds.push(rafId)
    }
    const rafId = window.requestAnimationFrame(tick)
    playback.rafIds.push(rafId)
  })
}

function resolveAnswerTypingSpeed(playback) {
  const queuedLength = getAnswerBacklogLength(playback)
  if (queuedLength > 400) return STREAM_ANSWER_MAX_CPS
  if (queuedLength > 180) return 38
  if (queuedLength > 80) return 30
  return STREAM_ANSWER_MIN_CPS
}

function resolveAnswerFrameTake(playback) {
  const queuedLength = getAnswerBacklogLength(playback)
  if (queuedLength > 360) return 2
  return 1
}

function getAnswerBacklogLength(playback) {
  const deltaLength = (playback?.answerQueue || []).reduce((total, item) => total + Array.from(String(item || '')).length, 0)
  return deltaLength + (playback?.answerUnitQueue || []).length
}

function sanitizeStreamText(text) {
  return String(text || '').replace(/\*/g, '')
}

function resolveAnswerChunkSize(playback) {
  return () => {
    const queuedLength = playback.answerQueue.reduce((total, item) => total + String(item || '').length, 0)
    if (queuedLength > 360) return 2
    return 1
  }
}

function resolveTypingDelay(chunk, baseDelay, mode) {
  const last = Array.from(String(chunk || '')).pop() || ''
  const delay = mode === 'answer' ? Math.max(baseDelay, Math.round(1000 / resolveAnswerTypingSpeed(ensureAnyActivePlayback()))) : baseDelay
  if (isStrongPauseUnit(last) || last === '\n') return delay + STREAM_PUNCTUATION_PAUSE_MS
  if (isSoftPauseUnit(last)) return delay + STREAM_COMMA_PAUSE_MS
  return delay
}

function ensureAnyActivePlayback() {
  const latest = [...messages.value].reverse().find(item => item.streamPlayback && item.isStreaming)
  return latest?.streamPlayback || { answerQueue: [] }
}

function isStrongPauseUnit(value) {
  return /[\u3002\uff01\uff1f\uff1b\uff1a.!?;:]$/.test(value)
}

function isSoftPauseUnit(value) {
  return /[\uff0c\u3001,]$/.test(value)
}

function revealPendingToolPayload(assistantMessage) {
  if (!assistantMessage) return
  if (assistantMessage.pendingToolName) {
    assistantMessage.toolName = assistantMessage.pendingToolName
  }
  if (assistantMessage.pendingToolResult) {
    assistantMessage.toolResult = assistantMessage.pendingToolResult
  }
  if (assistantMessage.pendingDraft) {
    assistantMessage.draft = assistantMessage.pendingDraft
  }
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

async function generateDraft() {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  if (!selectedCustomerId.value) {
    ElMessage.warning('请先从左侧选择一个客户')
    return
  }
  if (draftLoading.value) return
  const requirement = inputMessage.value.trim()
  messages.value.push({
    id: nextMessageId(),
    role: 'user',
    content: selectedAudioRecordId.value
      ? (requirement ? `基于通话生成草稿：${requirement}` : `请基于当前客户的通话「${formatAudioTitle(selectedAudioRecord.value)}」生成一份跟进草稿。`)
      : (requirement ? `生成跟进草稿：${requirement}` : '请基于当前客户生成一份跟进草稿。')
  })
  inputMessage.value = ''
  draftLoading.value = true
  const assistantMessage = appendStreamingAssistantMessage()
  scrollToBottom({ force: true })
  const request = {
    conversationId: currentConversationId.value,
    customerId: selectedCustomerId.value,
    audioRecordId: selectedAudioRecordId.value,
    message: selectedAudioRecordId.value
      ? (requirement ? `基于这条通话生成跟进草稿：${requirement}` : '请基于当前客户这条通话生成一份跟进草稿。')
      : (requirement ? `生成跟进草稿：${requirement}` : '请基于当前客户生成一份跟进草稿。'),
    scenario: selectedAudioRecordId.value ? 'sales_audio_follow_draft' : 'sales_follow_draft'
  }
  const streamController = new AbortController()
  let terminalReceived = false
  try {
    await chatWithSalesAgentStream(request, event => {
      handleStreamEvent(event, assistantMessage)
      if (isTerminalStreamEvent(event)) {
        terminalReceived = true
      }
    }, { signal: streamController.signal })
    if (terminalReceived) {
      ensureStreamDone(assistantMessage)
    } else {
      markStreamInterrupted(assistantMessage)
    }
  } catch (e) {
    if (!terminalReceived) {
      markFrontendFallback(assistantMessage, e)
      enqueueReasoningStep(assistantMessage, {
        title: '流式连接异常',
        content: '未能建立草稿生成的流式连接，本次不会回落到阻塞接口。'
      })
      enqueueAnswerDelta(assistantMessage, '草稿生成流式连接失败，请检查起初小云配置或稍后重试。')
      markStreamDone(assistantMessage)
    }
  } finally {
    await waitForStreamPlayback(assistantMessage)
    draftLoading.value = false
    scrollToBottom()
  }
}

function copyDraft(draft) {
  const content = buildDraftText(draft)
  if (!content) return
  if (!navigator.clipboard || !navigator.clipboard.writeText) {
    inputMessage.value = content
    ElMessage.warning('当前浏览器不支持直接复制，已放入输入框')
    return
  }
  navigator.clipboard.writeText(content).then(() => {
    ElMessage.success('草稿已复制')
  }).catch(() => {
    inputMessage.value = content
    ElMessage.warning('复制失败，已放入输入框')
  })
}

function optimizeDraft(draft) {
  inputMessage.value = `请继续优化这份跟进草稿，让它更适合当前客户：\n${buildDraftText(draft)}`
}

function adoptDraft(draft, createTodo) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  const content = buildDraftText(draft)
  if (!selectedCustomerId.value) {
    ElMessage.warning('请先选择客户')
    return
  }
  if (!content) {
    ElMessage.warning('草稿内容为空，无法采纳')
    return
  }
  adoptLoading.value = true
  adoptSalesAgentSuggestion({
    conversationId: currentConversationId.value,
    customerId: selectedCustomerId.value,
    actionType: 'follow_draft_adopted',
    title: createTodo ? 'Agent跟进建议待处理' : '采纳Agent跟进草稿',
    content,
    createTodo
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '采纳记录失败，请稍后再试'))
      return
    }
    ElMessage.success(createTodo ? '已采纳并创建/更新待办' : '已标记采纳')
    messages.value.push({
      id: nextMessageId(),
      role: 'assistant',
      content: createTodo ? '已记录你采纳了这份草稿，并创建或更新了跟进待办。' : '已记录你采纳了这份草稿，便于后续统计采纳率。'
    })
    loadClosureMetrics()
    if (createTodo) {
      router.push({
        path: '/customer/follow',
        query: {
          openAgentTodo: '1',
          customerId: selectedCustomerId.value,
          todoId: data.todoId || '',
          customerName: selectedCustomer.value?.customerName || ''
        }
      })
    }
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '采纳记录请求失败，请稍后再试'))
  }).finally(() => {
    adoptLoading.value = false
    scrollToBottom()
  })
}

function requestDraftApproval(draft, createTodo) {
  if (!agentEnabled.value) {
    ElMessage.warning(agentStatusMessage.value || '起初小云暂未开放')
    return
  }
  const content = buildDraftText(draft)
  if (!selectedCustomerId.value) {
    ElMessage.warning('请先选择客户')
    return
  }
  if (!content) {
    ElMessage.warning('草稿内容为空，无法提交确认')
    return
  }
  approvalSubmitting.value = true
  requestSalesAgentApproval({
    conversationId: currentConversationId.value,
    customerId: selectedCustomerId.value,
    actionType: 'follow_draft_adopted',
    title: createTodo ? 'Agent跟进建议待确认' : '采纳Agent跟进草稿待确认',
    content,
    createTodo,
    sourceType: 'follow_draft',
    sourcePayload: JSON.stringify({
      customerId: selectedCustomerId.value,
      customerName: selectedCustomer.value?.customerName || '',
      confidenceLevel: draft?.confidenceLevel || '',
      risks: compactList(draft?.risks, 5),
      evidenceFields: compactList(draft?.evidenceFields, 5),
      manualCheckItems: compactList(draft?.manualCheckItems, 5),
      nextAction: draft?.nextPlan || draft?.draftContent || ''
    })
  }).then(res => {
    const data = res.data || {}
    if (data.success === false) {
      ElMessage.error(resolveAdoptErrorMessage(data, '提交确认失败，请稍后再试'))
      return
    }
    ElMessage.success('已提交人工确认')
    loadApprovals(false)
    messages.value.push({
      id: nextMessageId(),
      role: 'assistant',
      content: '已提交人工确认。确认通过后，会记录采纳并按需创建或更新跟进待办。'
    })
  }).catch(error => {
    ElMessage.error(resolveAdoptErrorMessage(error, '提交确认请求失败，请稍后再试'))
  }).finally(() => {
    approvalSubmitting.value = false
    scrollToBottom()
  })
}

function resolveAdoptErrorMessage(error, fallback) {
  const rawMessage = String(
    error?.errorMessage ||
    error?.message ||
    error?.msg ||
    error?.response?.data?.msg ||
    ''
  )
  if (/Data too long|Data truncation|Mysql|SQLException|###|column 'content'|SQL/.test(rawMessage)) {
    return '待办内容过长，请刷新后重试；若仍失败请联系管理员。'
  }
  if (rawMessage && rawMessage.length <= 80) {
    return rawMessage
  }
  return fallback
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

function normalizeToolResult(data) {
  if (!data || !data.toolResult) return null
  if (data.toolName === 'recommendTodayPriority') {
    return normalizeRecommendationRows({ data: { rows: data.toolResult } })
  }
  return data.toolResult
}

function resetWelcomeMessage() {
  messages.value = [{
    id: nextMessageId(),
    role: 'assistant',
    content: '你好，我是起初小云。你可以直接询问客户优先级、跟进策略、异议处理和话术草稿。',
    suggestions: quickPrompts.slice(0, 2)
  }]
}

function scrollToBottom(options = {}) {
  const force = options.force === true
  if (!force && !shouldAutoScroll.value) {
    showScrollToLatest.value = hasActiveStreamingMessage()
    return
  }
  if (force) {
    shouldAutoScroll.value = true
    showScrollToLatest.value = false
  }
  if (scrollFrame) return
  scrollFrame = window.requestAnimationFrame(() => {
    scrollFrame = null
    nextTick(() => {
      if (messagePanelRef.value) {
        programmaticScroll = true
        messagePanelRef.value.scrollTop = messagePanelRef.value.scrollHeight
        window.setTimeout(() => {
          programmaticScroll = false
          updateAutoScrollState()
        }, 0)
      }
    })
  })
}

function handleMessagePanelScroll() {
  if (programmaticScroll) return
  updateAutoScrollState()
}

function updateAutoScrollState() {
  const panel = messagePanelRef.value
  if (!panel) return
  const nearBottom = panel.scrollHeight - panel.scrollTop - panel.clientHeight <= 80
  shouldAutoScroll.value = nearBottom
  showScrollToLatest.value = !nearBottom && hasActiveStreamingMessage()
}

function hasActiveStreamingMessage() {
  return messages.value.some(message => message.isStreaming)
}

function resumeAutoScroll() {
  scrollToBottom({ force: true })
}

function formatMessage(content) {
  return String(content || '')
    .split(/\r?\n/)
    .map(formatMessageLine)
    .join('<br>')
}

function formatMessageLine(line) {
  const text = String(line || '')
  const headingMatch = text.match(/^\s{0,3}#{1,6}\s*(.+?)\s*$/)
  if (headingMatch) {
    return `<div class="message-heading">${escapeHtml(headingMatch[1])}</div>`
  }
  if (/^\s*-{3,}\s*$/.test(text)) {
    return '<div class="message-divider"></div>'
  }
  if (!text.trim()) {
    return ''
  }
  return escapeHtml(text)
}

function escapeHtml(value) {
  return String(value || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function shouldShowStreamDebug(message) {
  return !!message?.streamDebug?.enabled
}

function formatStreamDebug(message) {
  const debug = message?.streamDebug
  if (!debug) return ''
  const firstEvent = debug.firstEventMs == null ? '-' : `${debug.firstEventMs}ms`
  const firstAnswer = debug.firstAnswerDeltaMs == null ? '-' : `${debug.firstAnswerDeltaMs}ms`
  return [
    `mode=${debug.mode}`,
    `events=${debug.eventCount}`,
    `answerDeltas=${debug.answerDeltaCount}`,
    `maxDelta=${debug.maxAnswerDeltaChars}`,
    `firstEvent=${firstEvent}`,
    `firstAnswer=${firstAnswer}`,
    `lastGap=${debug.lastEventGapMs || 0}ms`,
    debug.backendFallback ? 'backendFallback=1' : '',
    debug.frontendFallback ? 'frontendFallback=1' : '',
    debug.error ? `error=${debug.error}` : ''
  ].filter(Boolean).join(' | ')
}

function getPriorityTagType(level) {
  const map = {
    high: 'danger',
    medium: 'warning',
    low: 'info'
  }
  return map[level] || 'info'
}

function compactList(values, limit = 2) {
  if (!Array.isArray(values)) {
    return []
  }
  return values.filter(Boolean).slice(0, limit)
}

function applyTrustMetadata(target, source) {
  if (!target || !source) {
    return
  }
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
  if (!item) {
    return false
  }
  return compactList(item.evidenceFields, 1).length > 0
    || compactList(item.missingInfo, 1).length > 0
    || compactList(item.manualCheckItems, 1).length > 0
    || compactList(item.riskWarnings, 1).length > 0
}

function hasRecommendationHints(item) {
  if (!item) {
    return false
  }
  return !!item.recommendationSource
    || !!item.confidenceLevel
    || compactList(item.risks, 1).length > 0
    || compactList(item.evidenceFields, 1).length > 0
    || compactList(item.missingInfo, 1).length > 0
    || compactList(item.manualCheckItems, 1).length > 0
}

function formatConfidenceLevel(level) {
  const map = {
    high: '依据充分',
    medium: '部分依据',
    low: '依据不足，建议复核'
  }
  return map[level] || '待复核'
}

function getConfidenceTagType(level) {
  const map = {
    high: 'success',
    medium: 'warning',
    low: 'info'
  }
  return map[level] || 'info'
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
    'customer.lastFollowTime': '最近跟进',
    'customer.intention': '客户意向',
    customer: '客户资料',
    customerAi: 'AI画像',
    recentFollows: '最近跟进',
    recentAudioSummaries: '最近通话摘要',
    targetAudio: '指定通话',
    'customerAi.aiScore': 'AI评分',
    'customerAi.riskLevel': 'AI风险',
    'agentAction.adoptedTime': '\u6700\u8fd1\u91c7\u7eb3',
    'agentAction.ignoredTime': '\u6682\u4e0d\u8ddf\u8fdb'
  }
  return map[field] || field
}

function getCustomerShortName(item) {
  const name = item?.customerName || item?.companyName || '客'
  return String(name).slice(0, 1)
}

function formatCustomerIndustry(item) {
  return item?.industryName
    || item?.industry
    || item?.customerIndustry
    || item?.confirmedIndustry
    || formatRecommendationSource(item?.recommendationSource)
}

function formatCustomerScale(item) {
  return item?.companyScale
    || item?.staffSize
    || item?.employeeScale
    || item?.customerScale
    || '规模待确认'
}

function formatPriorityLastFollow(item) {
  const value = item?.lastFollowTime || item?.latestFollowTime || item?.lastContactTime || item?.updateTime
  if (value) {
    return formatShortTime(value).slice(5)
  }
  if (item?.silentDays != null || item?.daysSinceLastFollow != null) {
    return `${item.silentDays ?? item.daysSinceLastFollow}天前`
  }
  return '待确认'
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

function formatPoolStatus(item) {
  if (!item) return ''
  if (item.inPool === true || item.isInPool === true || item.inPool === 1 || item.isInPool === 1) {
    return '公海池'
  }
  return ''
}

function getStatusText(status) {
  const map = { pending: '排队中', converting: '音频转换中', recognizing: '语音识别中', analyzing: 'AI分析中', completed: '已完成', failed: '分析失败' }
  return map[status] || '未知状态'
}

function formatAudioTitle(record) {
  if (!record) return '未命名通话'
  const timeText = record.createTime || record.callTime ? formatShortTime(record.createTime || record.callTime) : '-'
  return `${timeText} · ${getStatusText(record.status)}`
}

function getConversationTitle(conversation) {
  if (!conversation) return '未命名会话'
  return conversation.title || conversation.remark || '未命名会话'
}

function formatConversationTime(conversation) {
  const value = conversation?.lastMessageTime || conversation?.updateTime || conversation?.createTime
  return value ? `最近：${formatShortTime(value)}` : '最近：暂无时间'
}

function formatShortTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).slice(0, 16)
  const pad = num => String(num).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

onMounted(() => {
  loadAgentStatus()
  loadClosureMetrics()
  loadApprovals(false)
  loadTodayPriority(false)
  loadConversations()
})

onBeforeUnmount(() => {
  if (scrollFrame) {
    window.cancelAnimationFrame(scrollFrame)
    scrollFrame = null
  }
  messages.value.forEach(message => {
    const timers = message.streamPlayback?.timers || []
    timers.forEach(timer => window.clearTimeout(timer))
    const rafIds = message.streamPlayback?.rafIds || []
    rafIds.forEach(rafId => window.cancelAnimationFrame(rafId))
  })
})
</script>

<style scoped>
.sales-agent-chat-page {
  height: auto;
  min-height: 720px;
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr) 320px;
  gap: 16px;
  padding: 16px;
  overflow: visible;
  border: 1px solid var(--card-border, #E8E6EF);
  border-radius: 16px;
  background: #F3F2F7;
  box-shadow: 0 10px 34px rgba(37, 29, 65, 0.05);
  color: var(--text-regular, #5B4F6B);

  --agent-surface: #FFFFFF;
  --agent-surface-soft: #FAF9FC;
  --agent-surface-muted: #F5F3F9;
  --agent-border: #E7E3ED;
  --agent-border-strong: #D7D0E2;
  --agent-shadow: 0 2px 12px rgba(37, 29, 65, 0.045);
  --agent-shadow-hover: 0 8px 22px rgba(37, 29, 65, 0.07);
  --agent-accent: #7656E8;
  --agent-accent-strong: #6242D2;
  --agent-accent-soft: rgba(118, 86, 232, 0.08);
  --agent-ink: #24202D;
  --agent-ink-muted: #746D80;
  --agent-line: #EFEDF3;
  --card-bg: var(--agent-surface);
  --card-border: var(--agent-border);
  --card-shadow: var(--agent-shadow);
  --card-shadow-hover: var(--agent-shadow-hover);
  --brand-primary-lighter: rgba(124, 58, 237, 0.08);
  --text-primary: var(--agent-ink);
  --text-regular: #475467;
  --text-secondary: var(--agent-ink-muted);
  --text-placeholder: #98A2B3;
}

.agent-sidebar,
.agent-chat-main,
.agent-context-panel {
  min-height: 0;
}

.agent-sidebar {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 18px 16px;
  overflow-x: hidden;
  overflow-y: visible;
  border: 1px solid var(--card-border, rgba(139, 92, 246, 0.12));
  border-radius: 14px;
  background: var(--agent-surface);
  box-shadow: var(--card-shadow, 0 2px 8px rgba(139, 92, 246, 0.08));
  scrollbar-gutter: stable;
}

.sidebar-header {
  padding-bottom: 12px;
  border-bottom: 1px solid var(--agent-line);
}

.sidebar-header p {
  margin: 0 0 8px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 13px;
  font-weight: 600;
}

.sidebar-header h2 {
  margin: 0;
  color: var(--text-primary, #3F3551);
  font-size: 19px;
  line-height: 1.4;
}

.new-chat-btn {
  width: 100%;
}

.section-label {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 13px;
  font-weight: 600;
}

.section-label-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.section-label button {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--brand-primary, #8B5CF6);
  cursor: pointer;
}

.section-label button:disabled {
  color: var(--text-placeholder, #A593B5);
  cursor: not-allowed;
}

.prompt-section,
.priority-section,
.history-section {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 12px 11px;
  border: 1px solid var(--agent-border);
  border-radius: 14px;
  background: #FBFAFD;
}

.prompt-section {
  order: 1;
  flex-shrink: 0;
}

.priority-section {
  order: 2;
  min-height: 168px;
  flex-shrink: 0;
}

.history-section {
  order: 3;
  min-height: 0;
  flex: 0 0 auto;
}

.prompt-item,
.priority-context-item,
.conversation-item,
.context-audio-item {
  width: 100%;
  margin-bottom: 8px;
  padding: 11px 13px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: var(--agent-surface, #fff);
  color: var(--text-regular, #5B4F6B);
  text-align: left;
  line-height: 1.5;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
  transition: border-color .2s ease, background-color .2s ease, box-shadow .2s ease;
}

.prompt-item:hover,
.priority-context-item:hover,
.priority-context-item.active,
.conversation-item:hover,
.conversation-item.active,
.context-audio-item:hover,
.context-audio-item.active {
  border-color: var(--agent-border-strong);
  background: #F7F5FB;
  box-shadow: 0 4px 14px rgba(37, 29, 65, 0.05);
}

.prompt-item:disabled {
  cursor: not-allowed;
  opacity: .6;
}

.priority-context-list {
  min-height: 126px;
  padding-right: 2px;
  overflow: visible;
}

.conversation-list {
  min-height: 80px;
  padding-right: 2px;
  overflow: visible;
}

.priority-context-item,
.conversation-item,
.context-audio-item {
  display: flex;
  gap: 4px;
}

.priority-context-item,
.context-audio-item {
  flex-direction: column;
}

.conversation-item {
  align-items: center;
  flex-direction: row;
  justify-content: space-between;
  gap: 8px;
  padding: 0;
}

.conversation-open-btn {
  min-width: 0;
  flex: 1;
  padding: 11px 0 11px 12px;
  border: none;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.conversation-archive-btn {
  flex-shrink: 0;
  margin-right: 8px;
}

.priority-context-item strong,
.conversation-open-btn strong,
.context-audio-item strong {
  display: block;
  overflow: hidden;
  color: var(--text-primary, #3F3551);
  font-size: 13px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.priority-context-item span,
.conversation-open-btn span,
.context-audio-item span {
  display: -webkit-box;
  overflow: hidden;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.agent-chat-main {
  display: grid;
  grid-template-rows: auto auto minmax(0, 1fr) auto;
  position: relative;
  overflow: hidden;
  border: 1px solid var(--card-border, rgba(139, 92, 246, 0.12));
  border-radius: 14px;
  background: var(--card-bg, #fff);
  box-shadow: var(--card-shadow, 0 2px 8px rgba(139, 92, 246, 0.08));
}

.chat-header {
  grid-row: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 22px;
  border-bottom: 1px solid var(--agent-line);
  background: #FFFFFF;
}

.chat-header h3 {
  margin: 0 0 4px;
  color: var(--text-primary, #3F3551);
  font-size: 18px;
  line-height: 1.4;
}

.chat-header p {
  margin: 0;
  color: var(--text-secondary, #6B5B7F);
  font-size: 13px;
}

.chat-header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.active-context-strip {
  grid-row: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 22px;
  border-bottom: 1px solid var(--agent-line);
  background: #FAF9FC;
}

.active-context-pills {
  min-width: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.active-context-strip .context-pill {
  margin: 0;
}

.message-panel {
  grid-row: 3;
  padding: 22px;
  overflow: auto;
  background: #FBFAFD;
  scrollbar-gutter: stable;
}

.scroll-latest-btn {
  position: absolute;
  right: 28px;
  bottom: 154px;
  z-index: 4;
  padding: 8px 14px;
  border: 1px solid rgba(124, 58, 237, 0.18);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.96);
  color: #6D28D9;
  font-size: 13px;
  line-height: 1;
  cursor: pointer;
  box-shadow: 0 8px 20px rgba(15, 23, 42, 0.12);
}

.scroll-latest-btn:hover {
  border-color: rgba(124, 58, 237, 0.32);
  background: #fff;
  color: #5B21B6;
}

.message-row {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
}

.message-row.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--agent-border);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.96);
  color: var(--brand-primary, #8B5CF6);
  font-size: 13px;
  font-weight: 600;
  box-shadow: 0 4px 10px rgba(15, 23, 42, 0.04);
}

.message-row.user .message-avatar {
  background: #F0ECFD;
  color: #6D28D9;
}

.message-content {
  max-width: min(760px, 78%);
}

.message-row.user .message-content {
  max-width: min(680px, 72%);
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.message-bubble {
  padding: 14px 16px;
  border: 1px solid var(--agent-border);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.98);
  color: var(--text-regular, #5B4F6B);
  line-height: 1.75;
  word-break: break-word;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.05);
  animation: answerBubbleIn .18s ease-out both;
  transition: box-shadow .2s ease, transform .2s ease;
}

.message-row.assistant .message-bubble {
  border-top-left-radius: 6px;
}

.message-bubble :deep(.message-heading) {
  margin: 8px 0 4px;
  color: var(--text-primary, #3F3551);
  font-size: 15px;
  font-weight: 700;
  line-height: 1.5;
}

.message-bubble :deep(.message-heading:first-child) {
  margin-top: 0;
}

.message-bubble :deep(.message-divider) {
  height: 1px;
  margin: 12px 0;
  background: rgba(139, 92, 246, 0.14);
}

.stream-debug {
  margin-top: 6px;
  color: #8A7A9D;
  font-size: 11px;
  line-height: 1.5;
  font-family: Consolas, Monaco, monospace;
  word-break: break-all;
}

.trust-summary {
  margin-top: 10px;
  padding: 10px 12px;
  border: 1px solid rgba(59, 130, 246, 0.16);
  border-radius: 10px;
  background: rgba(239, 246, 255, 0.55);
}

.trust-summary--draft {
  margin-top: 12px;
}

.trust-summary-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  font-weight: 600;
}

.trust-chip-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.trust-chip-row:empty {
  display: none;
}

.message-row.user .message-bubble {
  border-color: rgba(124, 58, 237, 0.18);
  background: linear-gradient(135deg, #6D28D9 0%, #7C3AED 52%, #8B5CF6 100%);
  color: #fff;
  border-top-right-radius: 6px;
}

.message-bubble.is-streaming::after {
  content: '';
  width: 6px;
  height: 1.1em;
  display: inline-block;
  margin-left: 3px;
  border-radius: 2px;
  background: rgba(139, 92, 246, 0.72);
  vertical-align: -0.18em;
  animation: typingCursor 1s ease-in-out infinite;
}

.reasoning-card + .message-bubble {
  margin-top: 12px;
}

.tool-card,
.reasoning-card,
.draft-card {
  margin-top: 12px;
  border: 1px solid var(--agent-border);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.06);
}

.tool-card {
  padding: 16px;
}

.tool-card-header,
.reasoning-card-header,
.draft-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--agent-line);
}

.tool-card-header strong,
.reasoning-card-header strong,
.draft-card-header strong {
  display: block;
  color: var(--text-primary, #3F3551);
  font-size: 15px;
  font-weight: 700;
}

.tool-card-header span,
.reasoning-card-header span,
.draft-card-header span {
  display: block;
  margin-top: 3px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
}

.tool-card-header .el-tag,
.draft-card-header .el-tag {
  display: inline-flex;
  flex-shrink: 0;
  margin-top: 0;
}

.tool-card-actions {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 8px;
}

.reasoning-card {
  padding: 12px 14px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98) 0%, rgba(248, 250, 252, 0.96) 100%);
  animation: reasoningCardIn .2s ease-out both;
  transition: border-color .25s ease, background-color .25s ease, box-shadow .25s ease;
}

.reasoning-card.is-complete {
  border-color: rgba(124, 58, 237, 0.08);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
}

.reasoning-card-header {
  margin-bottom: 10px;
}

.reasoning-step-list {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.reasoning-step {
  display: grid;
  grid-template-columns: 14px minmax(0, 1fr);
  gap: 8px;
  color: var(--text-regular, #5B4F6B);
  transition: opacity .22s ease, transform .22s ease;
}

.reasoning-step-dot {
  width: 8px;
  height: 8px;
  margin-top: 7px;
  border-radius: 50%;
  background: var(--agent-accent, #8B5CF6);
  box-shadow: 0 0 0 4px rgba(124, 58, 237, 0.08);
  transition: background-color .2s ease, box-shadow .2s ease, transform .2s ease;
}

.reasoning-step.active .reasoning-step-dot {
  transform: scale(1.08);
  box-shadow: 0 0 0 4px rgba(124, 58, 237, 0.12), 0 0 0 8px rgba(124, 58, 237, 0.06);
  animation: reasoningPulse 1.35s ease-in-out infinite;
}

.reasoning-step strong {
  display: block;
  color: var(--text-primary, #3F3551);
  font-size: 13px;
  font-weight: 600;
}

.reasoning-step p {
  margin: 2px 0 0;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  line-height: 1.6;
}

.reasoning-step.active p::after {
  content: '';
  display: inline-block;
  width: 5px;
  height: 1em;
  margin-left: 3px;
  border-radius: 2px;
  background: rgba(139, 92, 246, 0.46);
  vertical-align: -0.15em;
  animation: typingCursor 1s ease-in-out infinite;
}

.reasoning-card.is-complete .reasoning-step-dot {
  background: #A78BFA;
  box-shadow: 0 0 0 3px rgba(167, 139, 250, 0.1);
  animation: none;
}

.reasoning-step-motion-enter-active,
.reasoning-step-motion-leave-active {
  transition: opacity .22s ease, transform .22s ease;
}

.reasoning-step-motion-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.reasoning-step-motion-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@keyframes reasoningCardIn {
  from {
    opacity: 0;
    transform: translateY(5px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes answerBubbleIn {
  from {
    opacity: 0;
    transform: translateY(5px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes typingCursor {
  0%, 45% {
    opacity: 1;
  }
  46%, 100% {
    opacity: 0.16;
  }
}

@keyframes reasoningPulse {
  0%, 100% {
    box-shadow: 0 0 0 4px rgba(139, 92, 246, 0.12), 0 0 0 8px rgba(139, 92, 246, 0.05);
  }
  50% {
    box-shadow: 0 0 0 5px rgba(139, 92, 246, 0.14), 0 0 0 11px rgba(139, 92, 246, 0.03);
  }
}

.tool-priority-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.tool-priority-item {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr) auto;
  gap: 14px;
  align-items: center;
  padding: 14px;
  border: 1px solid var(--agent-border);
  border-radius: 14px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98) 0%, rgba(248, 250, 252, 0.9) 100%);
  cursor: pointer;
  transition: background-color .2s ease, border-color .2s ease, box-shadow .2s ease, transform .2s ease;
}

.tool-priority-item:hover {
  border-color: rgba(124, 58, 237, 0.22);
  background: #fff;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.07);
  transform: translateY(-1px);
}

.priority-rank {
  width: 38px;
  height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #F5F3FF;
  color: var(--brand-primary, #8B5CF6);
  font-weight: 700;
}

.priority-rank--high {
  background: #FEF2F2;
  color: #EF4444;
}

.priority-rank--medium {
  background: #FFFBEB;
  color: #F59E0B;
}

.priority-rank--low {
  background: #F1F5F9;
  color: #64748B;
}

.priority-item-main {
  min-width: 0;
}

.priority-item-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
}

.priority-item-title strong {
  overflow: hidden;
  color: var(--text-primary, #3F3551);
  font-size: 14px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.priority-item-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-top: 6px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
}

.priority-item-reason {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 6px;
  color: var(--text-regular, #5B4F6B);
  font-size: 13px;
  line-height: 1.6;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.priority-item-conclusion,
.context-conclusion {
  margin-top: 8px;
  color: #172554;
  font-size: 13px;
  font-weight: 700;
  line-height: 1.5;
}

.priority-action-summary,
.context-action-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
}

.priority-action-summary span,
.context-action-summary span {
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(59, 130, 246, 0.08);
  color: #1D4ED8;
}

.priority-evidence-strip,
.context-evidence-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.priority-evidence-strip {
  margin-top: 8px;
}

.context-evidence-strip {
  margin-top: 10px;
}

.priority-item-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  flex-shrink: 0;
}

.draft-card {
  padding: 16px;
  color: var(--text-regular, #5B4F6B);
}

.draft-section {
  margin-top: 12px;
  padding: 12px;
  border: 1px solid var(--agent-border);
  border-radius: 12px;
  background: rgba(248, 250, 252, 0.78);
}

.draft-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 12px;
}

.draft-grid > div {
  min-width: 0;
  padding: 12px;
  border: 1px solid var(--agent-border);
  border-radius: 12px;
  background: rgba(248, 250, 252, 0.78);
}

.draft-card label {
  display: block;
  margin-bottom: 6px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  font-weight: 600;
}

.draft-card p {
  margin: 0;
  color: var(--text-regular, #5B4F6B);
  line-height: 1.7;
}

.draft-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.draft-actions {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--agent-line);
}

.context-card-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.approval-list {
  min-height: 180px;
}

.approval-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 0;
  border-bottom: 1px solid var(--agent-line);
}

.approval-item:last-child {
  border-bottom: 0;
}

.approval-main {
  min-width: 0;
  flex: 1;
}

.approval-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.approval-title-row strong {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.approval-main span,
.approval-main small {
  display: block;
  color: var(--agent-muted);
  line-height: 1.7;
}

.approval-main small {
  font-size: 12px;
}

.approval-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.context-summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.context-summary-grid > div {
  min-width: 0;
  padding: 12px;
  border: 1px solid var(--agent-border);
  border-radius: 12px;
  background: rgba(248, 250, 252, 0.88);
}

.context-summary-grid label {
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
}

.context-summary-grid p {
  margin: 6px 0 0;
  overflow: hidden;
  color: var(--text-primary, #3F3551);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.suggestion-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.suggestion-list button {
  max-width: 100%;
  padding: 8px 11px;
  border: 1px solid var(--agent-border);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.98);
  color: var(--brand-primary, #8B5CF6);
  font-size: 13px;
  line-height: 1.4;
  cursor: pointer;
  transition: border-color .2s ease, background-color .2s ease, box-shadow .2s ease;
}

.suggestion-list button:hover {
  border-color: rgba(124, 58, 237, 0.24);
  background: rgba(124, 58, 237, 0.06);
  box-shadow: 0 6px 14px rgba(15, 23, 42, 0.05);
}

.chat-input-area {
  grid-row: 4;
  padding: 16px 22px;
  border-top: 1px solid var(--agent-line);
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(10px);
}

.chat-input-area > .context-pill {
  display: none;
}

.context-pill {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: 100%;
  margin: 0 8px 10px 0;
  padding: 7px 10px;
  border-radius: 999px;
  background: var(--brand-primary-lighter, #F3E8FF);
  color: var(--brand-primary, #8B5CF6);
  font-size: 13px;
}

.context-pill--audio {
  background: #F0FDF4;
  color: #10B981;
}

.context-pill span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.context-pill button {
  padding: 0;
  border: none;
  background: transparent;
  color: inherit;
  cursor: pointer;
}

.context-pill-remove {
  width: 16px;
  height: 16px;
  line-height: 16px;
  text-align: center;
  font-size: 12px;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 13px;
}

.input-button-group {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.agent-context-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: auto;
}

.agent-context-panel .context-card:nth-child(1) {
  order: 1;
}

.agent-context-panel .context-card:nth-child(2) {
  order: 2;
}

.agent-context-panel .context-card:nth-child(3) {
  order: 3;
}

.context-card {
  border-color: var(--card-border, rgba(139, 92, 246, 0.12));
  border-radius: 18px;
  box-shadow: var(--card-shadow, 0 2px 8px rgba(139, 92, 246, 0.08));
}

.context-card :deep(.el-card__header) {
  padding: 14px 16px 10px !important;
  background: rgba(248, 250, 252, 0.96);
}

.context-card :deep(.el-card__body) {
  padding: 14px 16px 16px !important;
  background: rgba(255, 255, 255, 0.98);
}

.context-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  color: var(--text-primary, #3F3551);
  font-size: 14px;
  font-weight: 600;
}

.closure-panel {
  min-height: 142px;
}

.closure-period {
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  line-height: 1;
}

.closure-metric-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-top: 12px;
}

.closure-metric-item {
  min-width: 0;
  padding: 10px;
  border: 1px solid rgba(88, 105, 122, 0.12);
  border-radius: 8px;
  background: #F8FAFC;
}

.closure-metric-primary {
  border-color: rgba(59, 130, 246, 0.18);
  background: #EFF6FF;
}

.closure-metric-success {
  border-color: rgba(34, 197, 94, 0.18);
  background: #F0FDF4;
}

.closure-metric-item span {
  display: block;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  line-height: 1.2;
}

.closure-metric-item strong {
  display: block;
  margin-top: 6px;
  color: var(--text-primary, #3F3551);
  font-size: 20px;
  line-height: 1.1;
}

.closure-footnote {
  margin-top: 10px;
  color: var(--text-regular, #5B4F6B);
  font-size: 12px;
  line-height: 1.5;
  word-break: break-word;
}

.closure-runtime-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid rgba(88, 105, 122, 0.12);
}

.closure-runtime-strip div {
  min-width: 0;
}

.closure-runtime-strip span {
  display: block;
  color: var(--text-secondary, #6B5B7F);
  font-size: 11px;
  line-height: 1.2;
}

.closure-runtime-strip strong {
  display: block;
  margin-top: 4px;
  color: var(--text-primary, #3F3551);
  font-size: 14px;
  line-height: 1.2;
}

.customer-context-name {
  color: var(--text-primary, #3F3551);
  font-size: 16px;
  font-weight: 600;
  line-height: 1.45;
  word-break: break-word;
}

.customer-context-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.context-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-top: 12px;
}

.context-metrics div {
  padding: 10px 8px;
  border: 1px solid rgba(139, 92, 246, 0.1);
  border-radius: 10px;
  background: #FAF8FF;
  text-align: center;
}

.context-metrics span {
  display: block;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
}

.context-metrics strong {
  display: block;
  margin-top: 4px;
  color: var(--text-primary, #3F3551);
  font-size: 18px;
}

.context-reason {
  margin-top: 12px;
  color: var(--text-regular, #5B4F6B);
  font-size: 13px;
  line-height: 1.7;
}

.context-primary-action {
  width: 100%;
  margin-top: 14px;
}

.context-audio-list {
  min-height: 110px;
}

.ignore-reason-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ignore-reason-customer {
  margin: 0;
  color: var(--text-primary, #3F3551);
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  word-break: break-word;
}

.ignore-reason-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.ignore-reason-grid :deep(.el-radio-button__inner) {
  width: 100%;
  border-left: var(--el-border) !important;
  border-radius: 8px !important;
}

.ignore-reason-input {
  width: 100%;
}

.ignored-feedback-list {
  min-height: 160px;
  max-height: 420px;
  overflow: auto;
}

.ignored-feedback-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--agent-line);
}

.ignored-feedback-item:last-child {
  border-bottom: none;
}

.ignored-feedback-main {
  min-width: 0;
}

.ignored-feedback-main strong {
  display: block;
  overflow: hidden;
  color: var(--text-primary, #3F3551);
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ignored-feedback-main span {
  display: block;
  margin-top: 4px;
  color: var(--text-secondary, #6B5B7F);
  font-size: 12px;
  line-height: 1.5;
}

@media (max-width: 1280px) {
  .sales-agent-chat-page {
    grid-template-columns: 260px minmax(0, 1fr);
  }

  .agent-context-panel {
    grid-column: 1 / -1;
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .agent-context-panel .context-card:nth-child(1) {
    grid-column: 1 / -1;
  }
}

@media (max-width: 960px) {
  .sales-agent-chat-page {
    height: auto;
    min-height: auto;
    grid-template-columns: 1fr;
  }

  .agent-context-panel {
    display: flex;
  }

  .agent-sidebar {
    overflow-x: hidden;
    overflow-y: visible;
  }

  .message-content {
    max-width: 88%;
  }
}

@media (max-width: 640px) {
  .sales-agent-chat-page {
    padding: 12px;
  }

  .chat-header,
  .active-context-strip,
  .input-actions,
  .tool-card-header,
  .draft-card-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .message-panel,
  .chat-input-area,
  .chat-header,
  .active-context-strip {
    padding: 16px;
  }

  .scroll-latest-btn {
    right: 18px;
    bottom: 142px;
  }

  .active-context-pills {
    width: 100%;
  }

  .active-context-strip .el-button {
    width: 100%;
  }

  .tool-card-actions,
  .tool-card-actions .el-button {
    width: 100%;
  }

  .context-pill {
    max-width: 100%;
  }

  .message-content {
    max-width: 90%;
  }

  .tool-priority-item {
    grid-template-columns: 32px minmax(0, 1fr);
  }

  .priority-item-actions {
    grid-column: 1 / -1;
    justify-content: flex-end;
  }

  .input-button-group,
  .input-actions .el-button {
    width: 100%;
  }

  .input-button-group,
  .draft-card-header {
    flex-direction: column;
  }

  .draft-grid,
  .context-summary-grid {
    grid-template-columns: 1fr;
  }

  .ignore-reason-grid {
    grid-template-columns: 1fr;
  }

  .ignored-feedback-item {
    align-items: flex-start;
    flex-direction: column;
  }
}
.sales-agent-chat-page {
  background:
    radial-gradient(circle at 8% 0%, rgba(118, 86, 232, 0.09), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f3f2f7 100%);
}

.agent-sidebar,
.agent-chat-main,
.agent-context-panel {
  border-color: #e8e5f1;
  border-radius: 18px;
  box-shadow: 0 12px 32px rgba(49, 39, 83, 0.055);
}

.sidebar-header {
  margin: -18px -16px 0;
  padding: 20px 18px 16px;
  border-bottom-color: #efedf4;
  border-radius: 18px 18px 0 0;
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 55%, #f3efff 100%);
}

.sidebar-header h2,
.chat-header h3,
.context-card-title,
.draft-card-header strong,
.tool-card-header strong {
  color: #262033;
}

.sidebar-header p,
.chat-header p,
.section-label,
.priority-context-item span,
.conversation-open-btn span {
  color: #746d80;
}

.prompt-section,
.priority-section,
.history-section,
.context-card,
.draft-card,
.tool-card,
.reasoning-card,
.trust-summary {
  border-color: #ece8f5;
  border-radius: 16px;
  background: #fbfaff;
}

.prompt-item,
.priority-context-item,
.conversation-item,
.context-audio-item {
  border-radius: 14px;
}

.prompt-item:hover,
.priority-context-item:hover,
.priority-context-item.active,
.conversation-item:hover,
.conversation-item.active,
.context-audio-item:hover,
.context-audio-item.active {
  border-color: rgba(118, 86, 232, 0.26);
  background: #f7f4ff;
}

.chat-header {
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 100%);
}

.message-panel {
  background:
    linear-gradient(180deg, rgba(251, 250, 253, 0.96), rgba(247, 246, 251, 0.96));
}

.closure-card {
  border-color: rgba(118, 86, 232, 0.18);
  background: linear-gradient(180deg, #ffffff 0%, #fbfaff 100%);
}

.closure-card :deep(.el-card__header) {
  background: linear-gradient(135deg, #ffffff 0%, #f4f0ff 100%);
}

.closure-metric-grid {
  gap: 10px;
}

.closure-metric-item {
  border-radius: 14px;
  background: #fff;
}

.closure-metric-primary {
  border-color: rgba(118, 86, 232, 0.22);
  background: linear-gradient(135deg, #f8f5ff 0%, #ffffff 100%);
}

.closure-runtime-strip {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
}

.closure-runtime-strip div {
  display: block;
  padding: 7px 6px;
  border-radius: 10px;
  background: rgba(248, 245, 255, 0.72);
}

.closure-runtime-strip span,
.closure-runtime-strip strong {
  line-height: 1.2;
}

.closure-runtime-strip span {
  overflow: hidden;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.closure-runtime-strip strong {
  margin-top: 4px;
  font-size: 13px;
}

.chat-input-area > .context-pill {
  display: none;
}

.message-bubble,
.draft-card,
.tool-card {
  border-radius: 16px;
}

.message-row.assistant .message-bubble {
  border: 1px solid #ece8f5;
  background: #fff;
}

.message-row.user .message-bubble {
  background: linear-gradient(135deg, #7656e8 0%, #6242d2 100%);
  box-shadow: 0 8px 20px rgba(118, 86, 232, 0.2);
}

.message-avatar {
  border-radius: 12px;
  background: linear-gradient(135deg, #7656e8 0%, #33c7a1 100%);
}

.chat-input-panel {
  border-top-color: #efedf4;
  background: #fff;
}

.composer,
.input-card,
.context-panel-section {
  border-color: #ece8f5;
  border-radius: 16px;
}

/* AI 销售副驾设计稿二次对稿：作战台布局 */
.sales-agent-chat-page.sales-agent-chat-page {
  display: grid;
  grid-template-columns: minmax(270px, 318px) minmax(760px, 1.45fr) minmax(300px, 342px);
  grid-template-rows: auto minmax(0, 1fr);
  gap: 16px;
  min-height: calc(100vh - 84px);
  padding: 22px 24px 18px;
  overflow: visible;
  background:
    radial-gradient(circle at 76% 0%, rgba(118, 86, 232, 0.08), transparent 28%),
    linear-gradient(180deg, #fbfaff 0%, #f4f3f9 100%);
  color: #172044;
}

.sales-agent-hero {
  grid-column: 1 / -1;
}

.sales-agent-titlebar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.sales-agent-titlebar h1 {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0;
  color: #162140;
  font-size: 28px;
  font-weight: 850;
  letter-spacing: -0.02em;
}

.sales-agent-titlebar p {
  margin: 7px 0 0;
  color: #717b96;
  font-size: 14px;
}

.agent-open-tag {
  border-radius: 999px;
  font-weight: 800;
}

.hero-refresh-btn.hero-refresh-btn {
  height: 40px;
  padding: 0 18px;
  border-color: #d8ccff;
  border-radius: 10px;
  background: #f6f2ff;
  color: #7656e8;
  font-weight: 800;
}

.sales-agent-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.sales-kpi-card {
  display: grid;
  grid-template-columns: 58px minmax(0, 1fr);
  align-items: center;
  gap: 18px;
  min-height: 92px;
  padding: 18px 24px;
  border: 1px solid #e8e4f0;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 28px rgba(39, 32, 68, 0.04);
}

.sales-kpi-card p,
.sales-kpi-card small {
  margin: 0;
  color: #6f7892;
  font-size: 13px;
}

.sales-kpi-card strong {
  display: inline-block;
  margin-top: 4px;
  color: #172044;
  font-size: 28px;
  line-height: 1.1;
}

.sales-kpi-card small {
  margin-left: 26px;
  color: #18af72;
  font-weight: 800;
}

.kpi-icon {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border-radius: 14px;
  font-size: 25px;
}

.kpi-purple .kpi-icon {
  background: #eee9ff;
  color: #7656e8;
}

.kpi-orange .kpi-icon {
  background: #fff0e4;
  color: #f59b35;
}

.kpi-blue .kpi-icon {
  background: #eaf3ff;
  color: #2f7cf6;
}

.kpi-red .kpi-icon {
  background: #ffeded;
  color: #ef5252;
}

.agent-sidebar.agent-sidebar,
.agent-chat-main.agent-chat-main,
.agent-context-panel.agent-context-panel {
  min-width: 0;
  height: auto;
  max-height: none;
}

.agent-sidebar.agent-sidebar {
  grid-column: 1;
  grid-row: 2;
  display: flex;
  width: auto;
  padding: 0;
  overflow-y: visible;
  flex-direction: column;
  gap: 14px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.sidebar-header,
.new-chat-btn {
  display: none !important;
}

.priority-section,
.prompt-section,
.history-section {
  padding: 16px;
  border: 1px solid #e8e4f0;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(39, 32, 68, 0.04);
}

.priority-section {
  order: 1;
}

.prompt-section {
  order: 2;
}

.history-section {
  order: 3;
  max-height: none;
}

.section-label {
  margin-bottom: 12px;
  color: #1b2545;
  font-size: 15px;
  font-weight: 850;
}

.section-label button,
.section-label-actions button {
  color: #7656e8;
  font-weight: 700;
}

.priority-context-list {
  gap: 0;
}

.priority-context-item.priority-context-item {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  align-items: start;
  gap: 10px 12px;
  width: 100%;
  min-height: 104px;
  padding: 12px 10px;
  border: 1px solid transparent;
  border-bottom-color: #f0eef6;
  border-radius: 12px;
  background: linear-gradient(180deg, #fff 0%, #fdfcff 100%);
  text-align: left;
  cursor: pointer;
}

.priority-context-item.priority-context-item:hover,
.priority-context-item.priority-context-item.active {
  border-color: rgba(118, 86, 232, 0.18);
  background: linear-gradient(135deg, rgba(118, 86, 232, 0.07), #fff 72%);
  box-shadow: 0 10px 22px rgba(37, 29, 65, 0.06);
}

.priority-avatar {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  border: 1px solid rgba(118, 86, 232, 0.18);
  border-radius: 10px;
  background: linear-gradient(135deg, #7656e8 0%, #6aa8ff 100%);
  color: #fff;
  font-size: 13px;
  font-weight: 900;
  box-shadow: 0 8px 14px rgba(118, 86, 232, 0.2);
}

.priority-card-main,
.priority-card-title,
.priority-card-meta,
.priority-card-sub {
  display: block;
  min-width: 0;
}

.priority-card-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.priority-card-title strong {
  overflow: hidden;
  color: #1b2545;
  font-size: 14.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.priority-card-title em {
  flex: 0 0 auto;
  padding: 2px 6px;
  border-radius: 6px;
  font-size: 12px;
  font-style: normal;
  font-weight: 800;
}

.priority-label--high {
  background: #fff0f0;
  color: #ef5252;
}

.priority-label--medium {
  background: #fff4e5;
  color: #f59b35;
}

.priority-label--low,
.priority-label--unknown {
  background: #eef4ff;
  color: #4678e8;
}

.priority-card-meta,
.priority-card-sub {
  margin-top: 4px;
  overflow: hidden;
  color: #768099;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.priority-card-actions {
  grid-column: 2;
  display: flex;
  justify-content: flex-start;
  gap: 8px;
  margin-top: 6px;
}

.priority-action {
  height: 26px;
  padding: 0 10px;
  border: 1px solid #ddd5fb;
  border-radius: 999px;
  background: #f7f3ff;
  color: #7656e8;
  font-size: 12px;
  font-weight: 800;
  cursor: pointer;
}

.priority-action:hover {
  border-color: #b9a8ff;
  background: #eee8ff;
}

.priority-action:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.priority-action--call {
  border-color: #dbe8ff;
  background: #f1f6ff;
  color: #3574e8;
}

.priority-action--script {
  border-color: #ded6ff;
  background: #f7f3ff;
  color: #7656e8;
}

.prompt-item.prompt-item {
  min-height: 40px;
  margin-bottom: 9px;
  border-color: #ece8f5;
  border-radius: 10px;
  background: #fff;
  color: #26324f;
}

.agent-chat-main.agent-chat-main {
  grid-column: 2;
  grid-row: 2;
  display: block;
  overflow: visible;
  gap: 12px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.agent-dialog-card {
  border: 1px solid #e8e4f0;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 14px 34px rgba(39, 32, 68, 0.055);
}

.module-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.module-heading h3 {
  margin: 0;
  color: #1b2545;
  font-size: 16px;
  font-weight: 850;
}

.module-heading span {
  color: #707b96;
  font-size: 13px;
}

.agent-dialog-card {
  display: flex;
  min-height: 0;
  overflow: visible;
  flex-direction: column;
}

.dialog-heading {
  padding: 20px 26px 10px;
}

.active-context-strip {
  margin: 0 22px 8px;
}

.message-panel.message-panel {
  flex: 1 1 auto;
  min-height: 520px;
  padding: 12px 26px 18px;
  overflow-y: visible;
  background: #fff;
}

.message-row {
  margin-bottom: 14px;
}

.message-row.assistant .message-bubble {
  max-width: 760px;
  border-color: #e3e2ec;
  border-radius: 12px;
  color: #26324f;
}

.suggestion-list {
  gap: 10px;
}

.suggestion-list button {
  border-color: #ddd5fb;
  border-radius: 999px;
  color: #7656e8;
  font-weight: 700;
}

.chat-input-area.chat-input-area {
  flex: 0 0 auto;
  padding: 14px 26px 18px;
  border-top: 0;
  background: #fff;
}

.chat-input-area :deep(.el-textarea__inner) {
  min-height: 118px !important;
  border-color: #a996ff;
  border-radius: 12px;
  box-shadow: 0 0 0 1px rgba(118, 86, 232, 0.12);
}

.input-actions {
  margin-top: 10px;
}

.input-button-group .el-button {
  border-radius: 10px;
  font-weight: 800;
}

.input-button-group .el-button--primary {
  background: #7656e8;
  border-color: #7656e8;
}

.agent-context-panel.agent-context-panel {
  grid-column: 3;
  grid-row: 2;
  display: flex;
  width: auto;
  padding: 0;
  overflow-y: visible;
  flex-direction: column;
  gap: 14px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.context-card.context-card {
  border: 1px solid #e8e4f0;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(39, 32, 68, 0.04);
}

.context-card :deep(.el-card__header) {
  padding: 15px 18px;
  border-bottom-color: #eceaf3;
}

.context-card :deep(.el-card__body) {
  padding: 14px 18px 16px;
}

.current-customer-card {
  order: 1;
}

.recent-call-card {
  order: 2;
}

.closure-card {
  order: 3;
}

.next-step-card {
  order: 4;
}

.context-card-header span {
  color: #1b2545;
  font-weight: 850;
}

.customer-context-name {
  color: #1b2545;
  font-size: 16px;
  font-weight: 850;
}

.context-metrics,
.closure-metric-grid {
  gap: 10px;
}

.context-metrics div,
.closure-metric-item {
  border-color: #ece8f5;
  border-radius: 10px;
  background: #fbfaff;
}

.context-audio-item {
  border-color: #f0edf7;
  border-radius: 10px;
}

.next-suggestion-list {
  display: grid;
  gap: 10px;
}

.context-evidence-details {
  margin-top: 12px;
  border-top: 1px dashed #e7e1f5;
  color: #7656e8;
}

.context-evidence-details summary {
  padding: 10px 0 0;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
}

.context-evidence-details .context-evidence-strip {
  margin-top: 10px;
}

.suggestion-tip {
  width: 100%;
  min-height: 36px;
  padding: 8px 12px;
  border: 1px solid transparent;
  border-radius: 10px;
  text-align: left;
  font-size: 13px;
  line-height: 1.5;
  cursor: pointer;
}

.suggestion-tip:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.suggestion-tip--purple {
  border-color: #ded6ff;
  background: #f7f3ff;
  color: #7656e8;
}

.suggestion-tip--orange {
  border-color: #ffdcb8;
  background: #fff7ed;
  color: #d97706;
}

.suggestion-tip--green {
  border-color: #bcebd1;
  background: #edfff5;
  color: #15945c;
}

/* AI 销售副驾：首屏工作台节奏修正 */
.sales-agent-chat-page.sales-agent-chat-page {
  height: calc(100vh - 124px);
  min-height: 0;
  overflow: hidden;
}

.agent-sidebar.agent-sidebar,
.agent-chat-main.agent-chat-main,
.agent-context-panel.agent-context-panel {
  min-height: 0;
  max-height: 100%;
  overflow: hidden;
}

.agent-sidebar.agent-sidebar {
  display: flex;
  flex-direction: column;
}

.history-section.history-section {
  order: 1;
  flex: 0 0 auto;
  max-height: 210px;
}

.priority-section.priority-section {
  order: 2;
  flex: 1 1 auto;
  min-height: 0;
}

.conversation-list.conversation-list {
  max-height: 142px;
  overflow: auto;
  padding-right: 4px;
}

.history-section :deep(.el-empty) {
  padding: 12px 0 8px;
}

.history-section :deep(.el-empty__image) {
  width: 56px;
}

.priority-context-list.priority-context-list {
  flex: 1 1 auto;
  min-height: 0;
  overflow: auto;
  padding-right: 4px;
}

.agent-dialog-card.agent-dialog-card {
  height: 100%;
  min-height: 0;
}

.message-panel.message-panel {
  min-height: 0;
  padding-bottom: 10px;
}

.chat-input-area.chat-input-area {
  padding-top: 10px;
}

.chat-quick-prompts {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.chat-quick-prompts > span {
  flex: 0 0 auto;
  color: #8a8196;
  font-size: 12px;
  font-weight: 800;
}

.chat-prompt-chip {
  height: 30px;
  padding: 0 12px;
  border: 1px solid #ded6ff;
  border-radius: 999px;
  background: #fbf9ff;
  color: #7656e8;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.18s ease;
}

.chat-prompt-chip:hover {
  border-color: #bcaeff;
  background: #f1ecff;
  transform: translateY(-1px);
}

.chat-prompt-chip:disabled {
  cursor: not-allowed;
  opacity: 0.55;
  transform: none;
}

.chat-input-area :deep(.el-textarea__inner) {
  min-height: 96px !important;
}

@media (max-width: 1440px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: minmax(240px, 270px) minmax(460px, 1fr) minmax(250px, 280px);
    gap: 12px;
    padding: 14px;
  }

  .sales-agent-kpi-grid {
    gap: 12px;
  }

  .sales-kpi-card {
    gap: 12px;
    padding: 16px;
  }

  .agent-dialog-card.agent-dialog-card {
    border-radius: 12px;
  }
}

@media (max-width: 1180px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: 1fr;
    grid-template-rows: auto auto auto auto;
    overflow: visible;
  }

  .sales-agent-hero,
  .agent-sidebar.agent-sidebar,
  .agent-chat-main.agent-chat-main,
  .agent-context-panel.agent-context-panel {
    grid-column: 1;
    grid-row: auto;
    max-height: none;
    overflow: visible;
  }

  .sales-agent-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .sales-agent-kpi-grid {
    grid-template-columns: 1fr;
  }
}

/* AI 销售副驾：恢复自然阅读流，强化中间对话区 */
.sales-agent-chat-page.sales-agent-chat-page {
  height: auto;
  min-height: calc(100vh - 84px);
  overflow: visible;
  grid-template-columns: minmax(260px, 300px) minmax(760px, 1.9fr) minmax(250px, 292px);
}

.agent-sidebar.agent-sidebar,
.agent-chat-main.agent-chat-main,
.agent-context-panel.agent-context-panel {
  height: auto;
  max-height: none;
  overflow: visible;
}

.history-section.history-section {
  order: 1;
  flex: 0 0 auto;
  max-height: none;
}

.priority-section.priority-section {
  order: 2;
  flex: 0 0 auto;
  min-height: 0;
}

.conversation-list.conversation-list,
.priority-context-list.priority-context-list {
  max-height: none;
  overflow: visible;
  padding-right: 0;
}

.agent-dialog-card.agent-dialog-card {
  height: auto;
  min-height: 680px;
  overflow: visible;
}

.message-panel.message-panel {
  flex: 0 0 auto;
  min-height: clamp(430px, 48vh, 600px);
  overflow: visible;
}

.chat-input-area.chat-input-area {
  padding-top: 14px;
}

.agent-context-panel.agent-context-panel {
  flex: 0 0 auto;
}

@media (max-width: 1440px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: minmax(238px, 258px) minmax(0, 1.65fr) minmax(220px, 248px);
    gap: 12px;
    padding: 14px;
  }

  .agent-dialog-card.agent-dialog-card {
    min-height: 640px;
  }

  .message-panel.message-panel {
    min-height: 390px;
  }
}

@media (max-width: 1180px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: 1fr;
  }

  .agent-dialog-card.agent-dialog-card,
  .message-panel.message-panel {
    min-height: auto;
  }
}

/* AI 销售副驾：主角化中间对话区，弱化两侧辅助信息 */
.sales-agent-chat-page.sales-agent-chat-page {
  grid-template-columns: minmax(232px, 268px) minmax(860px, 2.75fr) minmax(188px, 218px);
  column-gap: 14px;
}

.sales-agent-chat-page--no-context.sales-agent-chat-page {
  grid-template-columns: minmax(232px, 268px) minmax(0, 1fr);
}

.kpi-card-clickable {
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.kpi-card-clickable:hover {
  border-color: rgba(255, 111, 111, 0.28);
  box-shadow: 0 16px 36px rgba(255, 111, 111, 0.12);
  transform: translateY(-1px);
}

.agent-sidebar.agent-sidebar,
.agent-context-panel.agent-context-panel {
  background: rgba(255, 255, 255, 0.58);
  border-color: rgba(232, 228, 240, 0.72);
  box-shadow: 0 10px 28px rgba(47, 39, 84, 0.035);
}

.agent-chat-main.agent-chat-main {
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(252, 250, 255, 0.98));
  border-color: rgba(118, 86, 232, 0.16);
  box-shadow:
    0 22px 54px rgba(62, 45, 112, 0.105),
    0 0 0 1px rgba(255, 255, 255, 0.72) inset;
}

.agent-dialog-card.agent-dialog-card {
  min-height: clamp(560px, 60vh, 690px);
  border-color: rgba(118, 86, 232, 0.2);
  border-radius: 18px;
  box-shadow:
    0 18px 48px rgba(67, 50, 117, 0.105),
    0 1px 0 rgba(255, 255, 255, 0.88) inset;
}

.dialog-heading.dialog-heading {
  padding-bottom: 4px;
}

.dialog-heading h3 {
  font-size: 22px;
  letter-spacing: -0.02em;
}

.message-panel.message-panel {
  min-height: clamp(250px, 30vh, 380px);
  background:
    radial-gradient(circle at 18% 0%, rgba(118, 86, 232, 0.055), transparent 36%),
    linear-gradient(180deg, rgba(253, 252, 255, 0.98), rgba(255, 255, 255, 1));
  border-top: 1px solid rgba(232, 228, 240, 0.72);
  border-bottom: 1px solid rgba(232, 228, 240, 0.72);
}

.message-bubble.message-bubble {
  max-width: min(820px, 82%);
}

.chat-input-area.chat-input-area {
  margin-top: auto;
  padding: 18px 28px 22px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.88), #ffffff);
}

.chat-quick-prompts.chat-quick-prompts {
  padding: 10px 12px;
  margin-bottom: 12px;
  border: 1px solid rgba(118, 86, 232, 0.12);
  border-radius: 14px;
  background: rgba(248, 246, 255, 0.72);
}

.chat-quick-prompts.chat-quick-prompts > span {
  color: #7b7190;
}

.chat-input-area :deep(.el-textarea__inner) {
  min-height: 126px !important;
  border-radius: 14px;
  box-shadow: 0 12px 28px rgba(79, 59, 132, 0.055);
}

.history-section.history-section,
.priority-section.priority-section {
  border-color: rgba(232, 228, 240, 0.7);
  background: rgba(255, 255, 255, 0.72);
  box-shadow: none;
}

.priority-section.priority-section {
  padding: 14px;
}

.priority-context-list.priority-context-list {
  gap: 10px;
}

.priority-context-card.priority-context-card {
  padding: 12px;
  border-color: rgba(232, 228, 240, 0.78);
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 8px 20px rgba(47, 39, 84, 0.035);
}

.priority-context-card.priority-context-card:hover,
.priority-context-card.priority-context-card.active {
  border-color: rgba(118, 86, 232, 0.34);
  background: #ffffff;
  box-shadow: 0 12px 28px rgba(118, 86, 232, 0.11);
}

.priority-card-actions.priority-card-actions {
  opacity: 0.82;
}

.priority-action.priority-action {
  height: 24px;
  padding: 0 9px;
  font-size: 12px;
}

.agent-context-panel.agent-context-panel {
  gap: 12px;
}

.agent-context-panel--idle.agent-context-panel {
  align-self: start;
  opacity: 0.72;
}

.agent-context-panel--idle .current-customer-card.context-card {
  min-height: 170px;
  background: rgba(255, 255, 255, 0.64);
  box-shadow: none;
}

.agent-context-panel--idle .current-customer-card :deep(.el-card__header),
.agent-context-panel--idle .current-customer-card :deep(.el-card__body) {
  background: transparent;
}

.agent-context-panel--idle :deep(.el-empty) {
  padding: 12px 0 6px;
}

.current-customer-card.current-customer-card {
  border-radius: 16px;
  box-shadow: 0 10px 24px rgba(47, 39, 84, 0.045);
}

.customer-context-name.customer-context-name {
  font-size: 15px;
  line-height: 1.4;
}

.context-metrics.context-metrics {
  grid-template-columns: 1fr;
  gap: 8px;
}

.context-metrics.context-metrics > div {
  padding: 10px 12px;
}

.context-conclusion.context-conclusion,
.context-reason.context-reason {
  font-size: 12px;
  line-height: 1.6;
}

.context-primary-action.context-primary-action {
  width: 100%;
}

.recent-call-card.recent-call-card {
  opacity: 0.86;
}

@media (max-width: 1440px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: minmax(218px, 238px) minmax(680px, 2.35fr) minmax(176px, 204px);
  }

  .sales-agent-chat-page--no-context.sales-agent-chat-page {
    grid-template-columns: minmax(218px, 238px) minmax(0, 1fr);
  }

  .agent-dialog-card.agent-dialog-card {
    min-height: clamp(540px, 58vh, 660px);
  }

  .message-panel.message-panel {
    min-height: clamp(240px, 28vh, 340px);
  }

  .chat-input-area.chat-input-area {
    padding: 16px 22px 20px;
  }
}

@media (max-width: 1180px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: 1fr;
  }

  .agent-context-panel--idle.agent-context-panel {
    opacity: 1;
  }
}

/* AI 销售副驾：Copilot 主舱版 */
.sales-agent-chat-page.sales-agent-chat-page {
  --copilot-primary: #6f4df6;
  --copilot-primary-dark: #5738d8;
  --copilot-bg: #f7f6fb;
  --copilot-surface: #ffffff;
  --copilot-border: #e7e3f1;
  --copilot-text: #17213c;
  --copilot-muted: #7a8298;
  grid-template-columns: minmax(268px, 286px) minmax(640px, 1fr) minmax(248px, 276px);
  gap: 12px;
  padding: 16px;
  background:
    radial-gradient(circle at 30% 0%, rgba(111, 77, 246, 0.07), transparent 34%),
    linear-gradient(180deg, #fbfaff 0%, var(--copilot-bg) 100%);
  color: var(--copilot-text);
}

.sales-agent-chat-page--no-context.sales-agent-chat-page {
  grid-template-columns: minmax(268px, 286px) minmax(0, 1fr);
}

.sales-agent-hero {
  gap: 12px;
}

.sales-agent-titlebar {
  padding: 4px 0 0;
}

.sales-agent-titlebar h1 {
  letter-spacing: -0.03em;
}

.sales-agent-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0;
  min-height: 58px;
  padding: 0 16px;
  border: 1px solid var(--copilot-border);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 10px 24px rgba(42, 34, 78, 0.035);
}

.sales-kpi-card.sales-kpi-card {
  min-height: 58px;
  padding: 10px 22px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.sales-kpi-card + .sales-kpi-card {
  border-left: 1px solid #eeeaf7;
}

.sales-kpi-card .kpi-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
}

.sales-kpi-card p {
  margin: 0 0 3px;
  color: var(--copilot-muted);
  font-size: 12px;
  font-weight: 700;
}

.sales-kpi-card strong {
  color: var(--copilot-text);
  font-size: 20px;
  line-height: 1;
}

.sales-kpi-card small {
  color: #16a06d;
  font-size: 12px;
  font-weight: 700;
}

.agent-sidebar.agent-sidebar,
.agent-chat-main.agent-chat-main,
.agent-context-panel.agent-context-panel {
  border: 1px solid var(--copilot-border);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 14px 36px rgba(38, 31, 70, 0.045);
}

.agent-sidebar.agent-sidebar {
  padding: 0;
  gap: 0;
  overflow: hidden;
}

.sidebar-header,
.new-chat-btn {
  display: none;
}

.priority-section.priority-section {
  order: 1;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
}

.history-section.history-section {
  order: 2;
  margin: 12px;
  border-radius: 10px;
  background: rgba(248, 247, 252, 0.82);
  box-shadow: none;
}

.priority-section .section-label {
  height: 54px;
  padding: 0 16px;
  border-bottom: 1px solid var(--copilot-border);
}

.priority-section .section-label > span,
.history-section .section-label > span {
  color: var(--copilot-text);
  font-size: 15px;
  font-weight: 850;
}

.section-label-actions button,
.history-section .section-label button {
  color: var(--copilot-primary);
  font-weight: 700;
}

.priority-context-list.priority-context-list {
  gap: 0;
  padding: 0;
}

.priority-context-item.priority-context-item {
  position: relative;
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  gap: 12px;
  min-height: 104px;
  padding: 14px 16px;
  border: 0;
  border-bottom: 1px solid #f0edf7;
  border-radius: 0;
  background: #fff;
  box-shadow: none;
}

.priority-context-item.priority-context-item.active,
.priority-context-item.priority-context-item:hover {
  background: linear-gradient(90deg, rgba(111, 77, 246, 0.08), rgba(255, 255, 255, 1) 74%);
  box-shadow: inset 3px 0 0 var(--copilot-primary);
}

.priority-avatar.priority-avatar {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #f5f3ff;
  color: var(--copilot-primary);
  font-size: 15px;
  font-weight: 850;
  box-shadow: none;
}

.priority-card-title strong {
  color: var(--copilot-text);
  font-size: 14px;
  line-height: 1.35;
}

.priority-card-title em {
  padding: 2px 6px;
  border-radius: 6px;
  font-size: 11px;
}

.priority-card-meta,
.priority-card-sub {
  color: var(--copilot-muted);
  font-size: 12px;
  line-height: 1.5;
}

.priority-card-actions.priority-card-actions {
  grid-column: 2;
  justify-content: flex-start;
  margin-top: 8px;
  opacity: 1;
}

.priority-action.priority-action {
  height: 24px;
  min-width: 58px;
  border-radius: 999px;
}

.agent-chat-main.agent-chat-main {
  padding: 0;
  overflow: hidden;
  border-color: rgba(111, 77, 246, 0.18);
  box-shadow: 0 18px 44px rgba(58, 45, 112, 0.075);
}

.agent-dialog-card.agent-dialog-card {
  min-height: 0;
  height: auto;
  border: 0;
  border-radius: 0;
  box-shadow: none;
}

.dialog-heading.dialog-heading {
  min-height: 56px;
  padding: 0 18px;
  border-bottom: 1px solid var(--copilot-border);
}

.dialog-heading h3 {
  font-size: 18px;
  font-weight: 900;
}

.copilot-action-bar {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) auto auto;
  align-items: center;
  gap: 12px;
  min-height: 58px;
  padding: 10px 18px;
  border-bottom: 1px solid #eeeaf7;
  background: linear-gradient(90deg, rgba(111, 77, 246, 0.055), rgba(255, 255, 255, 0.96));
}

.copilot-action-main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.copilot-action-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 30px;
  height: 30px;
  border-radius: 999px;
  background: #f1edff;
  color: var(--copilot-primary);
  font-size: 12px;
  font-weight: 900;
}

.copilot-action-main p {
  margin: 0 0 2px;
  color: var(--copilot-muted);
  font-size: 12px;
  font-weight: 800;
}

.copilot-action-main strong {
  display: block;
  overflow: hidden;
  color: var(--copilot-text);
  font-size: 14px;
  font-weight: 850;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.copilot-action-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: flex-end;
}

.copilot-action-buttons {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.copilot-action-buttons :deep(.el-button--primary) {
  border-color: var(--copilot-primary);
  background: var(--copilot-primary);
  box-shadow: 0 10px 22px rgba(111, 77, 246, 0.22);
}

.active-context-strip.active-context-strip {
  display: none;
}

.message-panel.message-panel {
  min-height: 292px;
  padding: 16px 18px 12px;
  background:
    radial-gradient(circle at 12% 6%, rgba(111, 77, 246, 0.055), transparent 32%),
    linear-gradient(180deg, #fff 0%, #fcfbff 100%);
  border: 0;
}

.copilot-guidance-card {
  display: grid;
  gap: 12px;
  margin-bottom: 8px;
}

.copilot-guidance-intro {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.copilot-guidance-intro .message-bubble {
  max-width: min(680px, 88%);
  margin: 0;
  padding: 12px 16px;
  border: 1px solid var(--copilot-border);
  border-radius: 12px;
  background: #fff;
  color: #27324f;
  line-height: 1.75;
  box-shadow: 0 10px 24px rgba(39, 31, 76, 0.045);
}

.copilot-guidance-intro .message-bubble p {
  margin: 0;
}

.copilot-strategy-card {
  width: min(650px, 92%);
  margin-left: 46px;
  padding: 12px 14px;
  border: 1px solid var(--copilot-border);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.92);
}

.copilot-strategy-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 4px;
}

.copilot-strategy-header strong {
  color: var(--copilot-text);
  font-size: 15px;
  font-weight: 900;
}

.copilot-strategy-header span {
  color: var(--copilot-muted);
  font-size: 12px;
}

.copilot-strategy-row {
  display: grid;
  grid-template-columns: minmax(120px, 0.45fr) minmax(0, 1fr) 16px;
  align-items: center;
  width: 100%;
  padding: 9px 6px;
  border: 0;
  border-top: 1px solid #f0edf7;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.copilot-strategy-row:hover {
  color: var(--copilot-primary);
}

.copilot-strategy-row span {
  font-weight: 850;
}

.copilot-strategy-row small {
  color: var(--copilot-muted);
  font-size: 12px;
}

.copilot-strategy-row em {
  color: #9b8df3;
  font-size: 20px;
  font-style: normal;
}

.message-row.message-row {
  margin-bottom: 10px;
}

.message-bubble.message-bubble {
  max-width: min(700px, 86%);
  border-radius: 12px;
}

.chat-input-area.chat-input-area {
  padding: 12px 20px 14px;
  border-top: 1px solid var(--copilot-border);
  background: #fff;
}

.chat-quick-prompts.chat-quick-prompts {
  display: grid;
  grid-template-columns: auto repeat(4, minmax(0, auto));
  justify-content: start;
  gap: 7px;
  padding: 0;
  margin-bottom: 8px;
  border: 0;
  background: transparent;
}

.chat-quick-prompts > span {
  align-self: center;
  color: var(--copilot-muted);
  font-weight: 800;
}

.chat-prompt-chip.chat-prompt-chip {
  height: 30px;
  padding: 0 12px;
  border: 1px solid #e6e0ff;
  border-radius: 10px;
  background: #fff;
  color: var(--copilot-primary);
  font-weight: 800;
}

.chat-input-area :deep(.el-textarea__inner) {
  min-height: 88px !important;
  border-color: #c9bdff;
  border-radius: 10px;
  box-shadow: 0 0 0 1px rgba(111, 77, 246, 0.035), 0 12px 24px rgba(55, 42, 96, 0.04);
}

.input-actions.input-actions {
  margin-top: 10px;
}

.input-button-group :deep(.el-button--primary) {
  border-color: var(--copilot-primary);
  background: var(--copilot-primary);
  box-shadow: 0 10px 22px rgba(111, 77, 246, 0.22);
}

.agent-context-panel.agent-context-panel {
  gap: 12px;
  padding: 0;
  overflow: hidden;
}

.context-card.context-card {
  border: 0;
  border-bottom: 1px solid var(--copilot-border);
  border-radius: 0;
  background: #fff;
  box-shadow: none;
}

.context-card:last-child {
  border-bottom: 0;
}

.context-card :deep(.el-card__header) {
  padding: 14px 16px 10px !important;
  border-bottom: 0;
  background: #fff;
}

.context-card :deep(.el-card__body) {
  padding: 4px 16px 16px !important;
  background: #fff;
}

.context-card-header span {
  color: var(--copilot-text);
  font-size: 15px;
  font-weight: 900;
}

.customer-context-name {
  margin-bottom: 8px;
  font-size: 15px;
  font-weight: 900;
}

.customer-context-tags {
  gap: 6px;
  margin-bottom: 12px;
}

.context-metrics.context-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}

.context-metrics.context-metrics > div {
  min-height: 58px;
  padding: 9px;
  border: 1px solid #eeeaf7;
  border-radius: 10px;
  background: #fbfaff;
}

.context-conclusion,
.context-reason {
  color: #4f5873;
  font-size: 12px;
  line-height: 1.65;
}

.context-audio-list {
  gap: 8px;
  min-height: 0;
}

.context-audio-item {
  border-radius: 10px;
  background: #fbfaff;
}

.recent-call-card.recent-call-card .el-empty {
  padding: 6px 0 10px;
}

.recent-call-card.recent-call-card .el-empty__image {
  display: none;
}

.recent-call-card.recent-call-card .el-empty__description {
  margin-top: 0;
}

.copilot-action-bar.is-free-chat {
  background: linear-gradient(90deg, rgba(111, 77, 246, 0.045), rgba(255, 255, 255, 0.98));
}

.copilot-action-bar.is-free-chat .copilot-action-icon {
  background: linear-gradient(135deg, #f1edff, #eaf7ff);
}

.context-reason.context-reason,
.context-conclusion.context-conclusion {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
}

.dialog-heading :deep(.el-button),
.context-card-header :deep(.el-button.is-link) {
  color: #8a8196;
  font-weight: 700;
}

.context-next-list {
  display: grid;
  gap: 8px;
}

.context-next-list button {
  display: grid;
  grid-template-columns: 16px minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 9px 10px;
  border: 1px solid #eeeaf7;
  border-radius: 10px;
  background: #fff;
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.context-next-list button:hover {
  border-color: #cfc5ff;
  background: #fbfaff;
}

.context-next-list button span {
  width: 12px;
  height: 12px;
  border: 2px solid var(--copilot-primary);
  border-radius: 999px;
}

.context-next-list button strong {
  overflow: hidden;
  color: #34405f;
  font-size: 12px;
  font-weight: 800;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.context-next-list button em {
  color: var(--copilot-muted);
  font-size: 12px;
  font-style: normal;
}

.context-detail-action {
  width: 100%;
  margin-top: 12px;
}

@media (max-width: 1440px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: minmax(252px, 274px) minmax(584px, 1fr) minmax(232px, 260px);
    gap: 10px;
  }

  .sales-agent-chat-page--no-context.sales-agent-chat-page {
    grid-template-columns: minmax(252px, 274px) minmax(0, 1fr);
  }

  .sales-kpi-card.sales-kpi-card {
    padding: 10px 14px;
  }

  .copilot-action-bar {
    grid-template-columns: minmax(200px, 1fr) auto;
  }

  .copilot-action-tags {
    display: none;
  }

  .message-panel.message-panel {
    min-height: 280px;
  }

  .copilot-strategy-card {
    width: calc(100% - 46px);
  }
}

@media (max-width: 1180px) {
  .sales-agent-chat-page.sales-agent-chat-page {
    grid-template-columns: 1fr;
  }

  .sales-agent-kpi-grid,
  .chat-quick-prompts.chat-quick-prompts,
  .copilot-action-bar {
    grid-template-columns: 1fr;
  }

  .copilot-strategy-card {
    width: 100%;
    margin-left: 0;
  }
}
</style>
