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
        <button v-if="permFollowAdd" class="action-btn solid" @click="goAddFollow">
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
          <view class="info-row"><text class="label">客户状态</text><text class="value">{{ displayCustomerStatus(customer.customerStatus) }}</text></view>
          <view class="info-row"><text class="label">状态</text><text class="value">{{ customer.visitStatus || '-' }}</text></view>
          <view class="info-row"><text class="label">客户分类</text><text class="value">{{ displayCustomerCategory(customer.customerCategory || customer.intention) }}</text></view>
          <view class="info-row"><text class="label">意向</text><text class="value">{{ displayIntention(customer.intention) }}</text></view>
          <view class="info-row"><text class="label">性别</text><text class="value">{{ customer.gender || '-' }}</text></view>
          <view class="info-row"><text class="label">出生日期</text><text class="value">{{ customer.birthDate || '-' }}</text></view>
          <view class="info-row"><text class="label">星座</text><text class="value">{{ customer.constellation || '-' }}</text></view>
          <view class="info-row"><text class="label">土地类别</text><text class="value">{{ customer.landCategory || '-' }}</text></view>
          <view class="info-row"><text class="label">供地/产业园</text><text class="value">{{ customer.landSupplyPark || '-' }}</text></view>
          <view class="info-row"><text class="label">到访次数</text><text class="value">{{ customer.visitCount || '-' }}</text></view>
          <view class="info-row"><text class="label">到访渠道</text><text class="value">{{ customer.visitChannel || '-' }}</text></view>
          <view class="info-row"><text class="label">拜访时间</text><text class="value">{{ customer.visitDate || '-' }}</text></view>
          <view class="info-row"><text class="label">负责人</text><text class="value">{{ customer.ownerName || '-' }}</text></view>
          <view class="info-row"><text class="label">跟单员</text><text class="value">{{ customer.follower || '-' }}</text></view>
        </view>
      </view>

      <view class="card-block">
        <view class="block-title"><view class="v-line"></view>商务信息</view>
        <view class="info-list">
          <view class="info-row"><text class="label">产值</text><text class="value">{{ customer.outputValue ? customer.outputValue + '万元' : '-' }}</text></view>
          <view class="info-row"><text class="label">税收</text><text class="value">{{ customer.taxRevenue ? customer.taxRevenue + '万元' : '-' }}</text></view>
          <view class="info-row"><text class="label">注册金</text><text class="value">{{ customer.registeredCapital ? customer.registeredCapital + '万元' : '-' }}</text></view>
          <view class="info-row"><text class="label">需求面积</text><text class="value">{{ customer.requiredArea ? customer.requiredArea + '㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">场地性质</text><text class="value">{{ customer.siteNature || '-' }}</text></view>
          <view class="info-row"><text class="label">租金预算</text><text class="value">{{ customer.rent ? customer.rent + '元/㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">当前面积</text><text class="value">{{ customer.area ? customer.area + '㎡' : '-' }}</text></view>
          <view class="info-row"><text class="label">需求楼层</text><text class="value">{{ customer.requiredFloor || '-' }}</text></view>
          <view class="info-row"><text class="label">需求布局</text><text class="value">{{ customer.requiredLayout || '-' }}</text></view>
          <view class="info-row"><text class="label">宿舍间数</text><text class="value">{{ customer.dormitoryCount || '-' }}</text></view>
          <view class="info-row"><text class="label">车位需求</text><text class="value">{{ customer.parkingSpaces ? customer.parkingSpaces + '个' : '-' }}</text></view>
          <view class="info-row full"><text class="label">需求说明</text><text class="value">{{ customer.requiredSpaceNote || '-' }}</text></view>
        </view>
      </view>

      <view class="card-block">
        <view class="block-title"><view class="v-line"></view>客户分析</view>
        <view class="info-list">
          <view class="info-row full"><text class="label">痛点分析</text><text class="value">{{ customer.painPoints || '-' }}</text></view>
          <view class="info-row full"><text class="label">成交抗性</text><text class="value">{{ customer.dealResistance || '-' }}</text></view>
          <view class="info-row full"><text class="label">客情概览</text><text class="value">{{ customer.customerSituation || '-' }}</text></view>
          <view class="info-row full"><text class="label">备注</text><text class="value">{{ customer.remark || '-' }}</text></view>
        </view>
      </view>
    </view>

    <!-- 跟进记录时间轴 -->
    <view class="tab-content timelines" v-if="activeTab === 'follows'">
      <view v-if="follows.length === 0" class="empty-state">暂无跟进数据</view>
      
      <view class="timeline-container" v-else>
        <view v-for="item in follows" :key="item.id" class="timeline-item">
          <view class="timeline-dot"></view>
          <view class="timeline-content">
            <view class="tl-header">
              <text class="tl-title">{{ getFollowTypeText(item.followType) }}</text>
              <text class="tl-time">{{ formatDate(item.followTime || item.createTime) }}</text>
            </view>
            <view class="tl-body">{{ followRecordBody(item) }}</view>
            <view class="tl-footer">{{ (item.followerSnapshot && String(item.followerSnapshot).trim()) || item.followBy || customer.ownerName || '未填写' }}</view>
            
            <!-- 编辑/删除操作 -->
            <view class="tl-actions" v-if="permFollowEdit || permFollowRemove">
              <text v-if="permFollowEdit" class="tl-act-btn edit" @click.stop="goEditFollow(item)">编辑</text>
              <text v-if="permFollowRemove" class="tl-act-btn delete" @click.stop="handleDelFollow(item)">删除</text>
            </view>
            
            <!-- AI智能分析小卡片 (独立API，基于followId) -->
            <!-- 加载状态 -->
            <view class="ai-mini-card" v-if="followAiLoading && !getFollowAnalysis(item.id)">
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
      <view v-if="analysisProgress.visible" class="analysis-progress-card first-load">
        <view class="analysis-progress-head">
          <view class="analysis-progress-copy">
            <text class="progress-badge">AI 分析进度</text>
            <text class="progress-hint">{{ analysisProgress.message }}</text>
          </view>
          <text class="progress-number">{{ analysisProgress.percent }}%</text>
        </view>
        <view class="progress-bar-track">
          <view class="progress-bar-fill" :class="analysisProgress.status" :style="{ width: analysisProgress.percent + '%' }"></view>
        </view>
        <view class="analysis-stage-track">
          <template v-for="(stage, idx) in ANALYSIS_PROGRESS_STAGES" :key="stage.key">
            <view class="analysis-stage-item" :class="{ active: getAnalysisStageIndex() >= idx + 1 }">
              <view class="analysis-stage-dot"></view>
              <text>{{ stage.label }}</text>
            </view>
            <view
              v-if="idx < ANALYSIS_PROGRESS_STAGES.length - 1"
              class="analysis-stage-line"
              :class="{ active: getAnalysisStageIndex() >= idx + 2 }"
            ></view>
          </template>
        </view>
      </view>
      <!-- 加载状态 -->
      <view v-if="aiLoading && !aiAnalysis && !analysisProgress.visible" class="ai-loading">
        <view class="loading-spinner"></view>
        <text class="loading-text">AI正在分析中...</text>
      </view>

      <!-- 无数据状态 -->
      <view v-else-if="!aiAnalysis && !analysisProgress.visible" class="empty-state">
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
          <button class="reanalyze-btn-top" :disabled="analysisBusy" @click="handleReAnalyze">
            {{ analysisBusy ? '分析中...' : '重新分析' }}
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
          <view class="level-duration" v-if="currentLevelDays !== null">
            <text class="duration-text">当前{{ aiAnalysis.aiLevel }}级已持续 <text class="duration-num">{{ currentLevelDays }}</text> 天</text>
          </view>

          <!-- 标签 -->
          <view class="ai-tags" v-if="getAiTags().length">
            <text class="ai-tag" v-for="(tag, i) in getAiTags()" :key="i">{{ tag }}</text>
          </view>
        </view>

        <!-- 等级变化轨迹 -->
        <view class="card-block" v-if="levelHistoryDisplay.length > 0">
          <view class="block-title"><view class="v-line"></view>等级变化轨迹</view>
          <view class="level-timeline-box">
            <view class="level-tl-item" v-for="h in levelHistoryDisplay" :key="h.key">
              <view class="level-tl-row">
                <view :class="['level-tl-badge', getLevelClass(h.aiLevel)]">{{ h.aiLevel }}级</view>
                <view class="level-tl-bar">
                  <view class="level-tl-fill" :style="{width: h.aiScore + '%'}"></view>
                </view>
                <view class="level-tl-score">{{ h.aiScore }}分</view>
                <view class="level-tl-dur">{{ h.daysInLevel || 0 }}天</view>
              </view>
              <view class="level-tl-period">{{ h.periodText || formatDate(h.analyzedAt) }}</view>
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
          <view class="ai-suggest-box">
            <text class="suggest-content">{{ aiAnalysis.suggestion || '暂无建议' }}</text>
          </view>
        </view>

        <!-- 产业链位置 -->
        <view class="card-block chain-card-block">
          <view class="chain-panel-head">
            <view class="chain-panel-copy">
              <view class="block-title"><view class="v-line"></view>产业链位置</view>
              <view class="chain-panel-meta">
                <text class="chain-source-badge" :class="industryChain.chainText ? 'manual' : (aiAnalysis.industryChain ? 'ai' : 'empty')">{{ industryChain.chainText ? '手动维护' : (aiAnalysis.industryChain ? 'AI 分析' : '待补充') }}</text>
                <text class="chain-summary">{{ chainItems.length ? `共 ${chainItems.length} 个节点` : '尚未配置链路节点' }}</text>
              </view>
            </view>
            <view class="chain-actions" v-if="permEdit">
              <button class="chain-action-btn edit" @click="openChainEditor">编辑链路</button>
              <button class="chain-action-btn delete" @click="confirmDeleteChain">清空</button>
            </view>
          </view>
          <view class="chain-panel-tip" v-if="chainItems.length">聚焦客户在产业链中的上下游位置，用于快速判断供应关系与商务推进顺序。</view>
          <view class="chain-box chain-flow" v-if="chainItems.length">
            <template v-for="(node, idx) in chainItems" :key="node.key">
              <view class="chain-step">
                <view class="chain-node" :class="[node.position || (node.isCurrent ? 'current' : 'sub'), { current: node.isCurrent, sub: !node.isCurrent }]">
                  <view class="chain-node-meta">
                    <text class="chain-node-index">{{ idx + 1 }}</text>
                    <text class="chain-node-tag">{{ getChainNodeLabel(node, idx, chainItems.length) }}</text>
                  </view>
                  <template v-if="node.isCurrent">
                    <view class="c-name chain-node-text">{{ node.text }}</view>
                    <view class="c-desc">{{ customer.industryType || '当前客户' }}</view>
                  </template>
                  <template v-else>
                    <view class="chain-node-text">{{ node.text }}</view>
                  </template>
                </view>
                <view v-if="idx < chainItems.length - 1" class="chain-arrow">↓</view>
              </view>
            </template>
          </view>
          <view v-else class="empty-state" style="padding: 32rpx 0 0;">暂未配置产业链位置</view>
        </view>
      </template>
    </view>

    <view class="tab-content" v-if="activeTab === 'calls'">
      <view class="upload-section">
        <AppPickerField
          :model-value="currentAsrLanguageValue"
          :options="asrLanguageOptions"
          title="选择识别语言"
          @change="handleAsrLanguageChange"
        >
          <view class="asr-language-picker">
            <text>识别语言</text>
            <text>{{ currentAsrLanguageLabel }}</text>
          </view>
        </AppPickerField>
        <button class="upload-btn" @click="handleUploadRecording">
          <uni-icons type="mic-filled" size="24" color="var(--brand)"></uni-icons>
          <text>{{ uploadRecordingLabel }}</text>
        </button>
      </view>

      <view v-if="callRecords.length === 0" class="empty-state">暂无通话记录</view>

      <view class="call-timeline" v-else>
        <view class="call-record-item" v-for="item in callRecords" :key="item.id">
          <view class="call-info-card">
            <view class="call-meta">
              <view class="call-type-badge">
                <text class="type-icon">{{ Number(item.callType) === 1 ? '↗' : '↘' }}</text>
                <text>{{ Number(item.callType) === 1 ? '呼出通话' : '呼入通话' }}</text>
              </view>
              <view class="call-actions">
                <text class="action-btn" v-if="canSyncCall(item)" @click="syncCallToFollow(item)">同步到跟进</text>
                <text class="action-btn" @click="editCallRecord(item)">编辑</text>
                <text class="action-btn delete" @click="deleteCallRecord(item.id)">删除</text>
              </view>
            </view>

            <view class="call-submeta">
              <text class="call-time">{{ formatDateTime(item.callTime || item.createTime) }}</text>
              <text class="call-duration" v-if="getCallDurationText(item)">{{ getCallDurationText(item) }}</text>
              <text class="call-status" v-if="item.status">{{ getStatusText(item.status) }}</text>
            </view>

            <view class="call-content-box" v-if="callSummaryText(item)">
              <text class="content-label">通话摘要</text>
              <text class="content-text">{{ callSummaryText(item) }}</text>
            </view>

            <view class="call-content-box" v-else-if="item.status && item.status !== 'completed'">
              <view class="processing-status">
                <view class="status-header">
                  <view class="loading-spinner small"></view>
                  <text class="status-text">{{ getStatusText(item.status) }}</text>
                </view>
                <view class="progress-bar">
                  <view class="progress-fill" :style="{ width: (item.progress || 0) + '%' }"></view>
                </view>
                <text class="progress-text">{{ item.progress || 0 }}%</text>
              </view>
              <text class="error-message" v-if="item.status === 'failed' && item.errorMessage">{{ item.errorMessage }}</text>
            </view>

            <view class="call-content-box" v-else>
              <text class="content-text content-text--muted">录音已上传，等待 AI 生成摘要...</text>
            </view>
          </view>

          <view class="ai-mini-card" v-if="getCallAnalysis(item)">
            <view class="ai-header"><view class="sparkle-icon"></view>AI 通话分析</view>

            <view class="ai-score">
              <text class="score-label">意向度评分</text>
              <text class="score-val">{{ getCallAnalysis(item).score }}分（{{ getScoreLabel(getCallAnalysis(item).score) }}）</text>
            </view>
            <view class="ai-progress"><view class="ai-bar" :style="{ width: getCallAnalysis(item).score + '%' }"></view></view>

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

            <view class="ai-keyinfo" v-if="getCallAnalysis(item).key_info && getCallAnalysis(item).key_info.length">
              <view class="keyinfo-title">关键信息提取</view>
              <view class="keyinfo-tags">
                <text class="keyinfo-tag" v-for="(kv, ki) in getCallAnalysis(item).key_info" :key="ki">
                  {{ kv.label }}：{{ kv.value }}
                </text>
              </view>
            </view>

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

            <view class="ai-follow-suggest" v-if="getCallAnalysis(item).suggestion">
              <text class="suggest-label">AI建议：</text>
              <text class="suggest-text">{{ getCallAnalysis(item).suggestion }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <view v-if="chainEditorOpen" class="mask chain-editor-mask" @click.self="closeChainEditor">
      <view class="sheet chain-editor-sheet">
        <view class="row-between section-head editor-head">
          <view>
            <view class="section-title">编辑产业链位置</view>
            <view class="editor-subtitle">手动维护内容会优先展示，并覆盖 AI 结果。</view>
          </view>
          <text class="link editor-close" @click="closeChainEditor">关闭</text>
        </view>
        <view class="editor-hero">
          <view class="editor-hero-badge">产业链编排</view>
          <view class="editor-hero-title">围绕当前客户，精细维护上下游节点关系</view>
          <view class="editor-hero-desc">更适合表达供应链位置、合作链路和商务推进顺序，保存后会在客户详情中优先展示。</view>
        </view>
        <view class="action-row small-gap wrap editor-toolbar">
          <button class="editor-btn" @click="insertNodeBeforeCurrent">上方插入</button>
          <button class="editor-btn" @click="insertNodeAfterCurrent">下方插入</button>
          <button class="editor-btn" @click="appendNode">追加节点</button>
        </view>
        <view class="muted editor-tip">当前客户节点固定不删，只调整上下游关系。</view>
        <view class="editor-list">
          <view v-for="(node, idx) in chainEditorNodes" :key="node.key" class="editor-item" :class="{ current: node.isCurrent }">
            <view class="editor-index">{{ idx + 1 }}</view>
            <view class="editor-main">
              <view class="editor-node-head">
                <text class="editor-node-tag" :class="[node.position || (node.isCurrent ? 'current' : 'sub'), { current: node.isCurrent }]">{{ getChainNodeLabel(node, idx, chainEditorNodes.length) }}</text>
                <text class="editor-node-note">{{ node.isCurrent ? '当前客户节点固定保留' : '可调整顺序或删除' }}</text>
              </view>
              <view v-if="node.isCurrent" class="editor-fixed current">{{ node.text || customer.customerName || '当前客户' }}</view>
              <input v-else v-model="node.text" class="editor-input" placeholder="请输入企业名称" />
              <view class="action-row small-gap wrap editor-item-actions">
                <button class="editor-btn" @click="insertNodeAt(idx, 'before')">上方插入</button>
                <button class="editor-btn" @click="insertNodeAt(idx, 'after')">下方插入</button>
                <button class="editor-btn" :disabled="!canMoveNode(idx, -1)" @click="moveNode(idx, -1)">上移</button>
                <button class="editor-btn" :disabled="!canMoveNode(idx, 1)" @click="moveNode(idx, 1)">下移</button>
                <button class="editor-btn danger" :disabled="node.isCurrent" @click="removeNode(idx)">删除</button>
              </view>
            </view>
          </view>
        </view>
        <view class="action-row editor-footer">
          <button class="editor-btn ghost" @click="closeChainEditor">取消</button>
          <button class="editor-btn primary" :disabled="chainSaving" @click="saveChainEdit">{{ chainSaving ? '保存中...' : '保存' }}</button>
        </view>
      </view>
    </view>

    <view v-if="callEditorOpen" class="mask dialog-mask" @click.self="closeCallEditor">
      <view class="sheet dialog-sheet">
        <view class="row-between dialog-head">
          <view>
            <view class="section-title">编辑通话内容</view>
            <view class="dialog-subtitle">保存后会自动重新分析这条通话记录。</view>
          </view>
          <text class="link dialog-close" @click="closeCallEditor">关闭</text>
        </view>
        <textarea
          v-model="callEditorContent"
          class="dialog-textarea"
          maxlength="1000"
          placeholder="请输入通话内容概括"
        ></textarea>
        <view class="dialog-meta">
          <text>建议填写摘要、关键诉求和下一步动作。</text>
          <text>{{ callEditorContent.length }}/1000</text>
        </view>
        <view class="dialog-actions">
          <button class="editor-btn ghost" @click="closeCallEditor">取消</button>
          <button class="editor-btn primary" :disabled="callEditorSaving" @click="saveCallEdit">{{ callEditorSaving ? '保存中...' : '保存' }}</button>
        </view>
      </view>
    </view>

    <view v-if="confirmDialog.visible" class="mask dialog-mask" @click.self="closeConfirmDialog">
      <view class="sheet dialog-sheet confirm-sheet">
        <view class="section-title">{{ confirmDialog.title }}</view>
        <view class="dialog-message">{{ confirmDialog.message }}</view>
        <view class="dialog-actions">
          <button class="editor-btn ghost" @click="closeConfirmDialog">取消</button>
          <button class="editor-btn" :class="confirmDialog.danger ? 'danger-fill' : 'primary'" :disabled="confirmDialog.loading" @click="handleConfirmDialog">{{ confirmDialog.loading ? '处理中...' : confirmDialog.confirmText }}</button>
        </view>
      </view>
    </view>

    <view v-if="showBottomActions" class="bottom-bar-spacer" :style="bottomBarSpacerStyle"></view>

    <view v-if="showBottomActions" class="bottom-bar">
      <button v-if="permEdit" class="bottom-btn" @click="goEdit">编辑资料</button>
      <button v-if="permEdit && customer.isInPool !== 1" class="bottom-btn" @click="goTransfer">转移客户</button>
      <button v-if="permAdminAssign && customer.isInPool !== 1" class="bottom-btn" @click="goAdminAssign">管理员分配</button>
      <button v-if="permEdit && customer.isInPool !== 1" class="bottom-btn" @click="handleRelease">释放至公海</button>
      <button v-if="permRemove" class="bottom-btn danger" @click="handleDelete">删除客户</button>
    </view>

    <AppOverlayHost />
  </view>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onHide, onLoad, onPullDownRefresh, onShow, onUnload } from '@dcloudio/uni-app'
import { getCustomer, delCustomer, releaseCustomer } from '@/api/customer'
import { listFollowByCustomer, delFollow } from '@/api/follow'
import { getCustomerAiAnalysis, reAnalyzeCustomer, getCustomerAiProgress, getFollowAiList, getLevelHistory } from '@/api/customerAi'
import { getCustomerIndustryChain, saveCustomerIndustryChain } from '@/api/customerIndustryChain'
import { listCallRecord, delCallRecord } from '@/api/callRecord'
import { addCall, analyzeCall, updateCall } from '@/api/call'
import { syncToFollow } from '@/api/audioAnalysis'
import upload from '@/utils/upload'
import { canAdminAssignCustomer, canCustomerEdit, canCustomerRemove, canFollowAdd, canFollowEdit, canFollowRemove, canViewCustomerDetail } from '@/utils/customerPerms'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const permEdit = canCustomerEdit()
const permRemove = canCustomerRemove()
const permFollowAdd = canFollowAdd()
const permFollowEdit = canFollowEdit()
const permFollowRemove = canFollowRemove()
const permAdminAssign = canAdminAssignCustomer()
const showBottomActions = permEdit || permRemove || permAdminAssign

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
const industryChain = ref({})
const callRecords = ref([])
const callAiMap = ref({})
const chainEditorOpen = ref(false)
const chainEditorNodes = ref([])
const chainSaving = ref(false)
const callEditorOpen = ref(false)
const callEditorRecordId = ref(null)
const callEditorContent = ref('')
const callEditorSaving = ref(false)
const selectedAsrLanguageIndex = ref(0)
const asrLanguageOptions = [
  { label: '普通话/中文', value: 'mandarin' },
  { label: '方言/口音中文', value: 'dialect' },
  { label: '粤语', value: 'cantonese' },
  { label: '英语', value: 'english' }
]
const confirmDialog = reactive({ visible: false, title: '', message: '', confirmText: '确定', loading: false, danger: false, onConfirm: null })

const ANALYSIS_PROGRESS_STAGES = [
  { key: 'profile', label: '客户画像', cap: 24, message: '正在整理客户基本资料...' },
  { key: 'follow', label: '记录清洗', cap: 48, message: '正在汇总跟进与通话数据...' },
  { key: 'llm', label: '模型推理', cap: 78, message: '正在调用大模型分析客户等级...' },
  { key: 'result', label: '输出结论', cap: 92, message: '正在生成建议和风险结论...' }
]

const analysisProgress = reactive({ visible: false, percent: 0, message: '', status: '' })
const analysisBusy = computed(() => aiLoading.value || aiAnalyzing.value || analysisProgress.visible)
const levelHistoryDisplay = computed(() => buildLevelHistoryDisplay())
const currentLevelDays = computed(() => {
  const latest = levelHistoryDisplay.value[0]
  if (latest && latest.aiLevel === aiAnalysis.value?.aiLevel && latest.daysInLevel !== undefined && latest.daysInLevel !== null) {
    return latest.daysInLevel
  }
  return aiAnalysis.value?.currentLevelDays ?? null
})
const chainItems = computed(() => getDisplayChainItems())
const uploadRecordingLabel = computed(() => isAppIOS() ? '从文件导入录音并分析' : '上传通话录音并分析')
const currentAsrLanguageLabel = computed(() => asrLanguageOptions[selectedAsrLanguageIndex.value]?.label || asrLanguageOptions[0].label)
const currentAsrLanguageValue = computed(() => asrLanguageOptions[selectedAsrLanguageIndex.value]?.value || asrLanguageOptions[0].value)
const bottomActionCount = computed(() => {
  let count = 0
  if (permEdit) count += 1
  if (permEdit && customer.value?.isInPool !== 1) count += 1
  if (permAdminAssign && customer.value?.isInPool !== 1) count += 1
  if (permEdit && customer.value?.isInPool !== 1) count += 1
  if (permRemove) count += 1
  return count
})
const bottomBarRows = computed(() => Math.max(1, Math.ceil(bottomActionCount.value / 2)))
const bottomBarSpacerStyle = computed(() => ({ '--bottom-bar-rows': bottomBarRows.value }))

let chainNodeSeq = 0
let analysisProgressTimer = null
let analysisProgressHideTimer = null
let analysisProgressPollTimer = null
let callPollingTimer = null

const AUDIO_FILE_EXTENSIONS = ['m4a', 'mp3', 'wav', 'amr', 'aac', '3gp', 'caf', 'mp4']
const AUDIO_UPLOAD_TIMEOUT = 120000

watch(activeTab, (tab) => {
  if (tab === 'calls') loadCallRecords()
  if (tab === 'follows') loadFollowAi()
  if (tab === 'analysis') {
    loadAiAnalysis({ trackProgress: !aiAnalysis.value })
    loadIndustryChain()
  }
})

onLoad((options) => {
  if (!canViewCustomerDetail()) {
    uni.showToast({ title: '你没有查看客户详情的权限', icon: 'none' })
    setTimeout(() => uni.navigateBack(), 1200)
    return
  }
  if (options?.id) {
    customerId.value = options.id
    bootstrapDetail(true)
  }
})

onShow(() => {
  if (customerId.value) bootstrapDetail(false)
})

onPullDownRefresh(async () => {
  if (customerId.value) {
    await loadDetail()
    await loadFollows()
    await Promise.all([loadFollowAi(), loadAiAnalysis(), loadIndustryChain(), loadLevelHistory(), activeTab.value === 'calls' ? loadCallRecords() : Promise.resolve()])
  }
  uni.stopPullDownRefresh()
})

onHide(() => stopAnalysisProgress({ reset: true }))
onUnload(() => { stopAnalysisProgress({ reset: true }); stopCallPolling() })
onBeforeUnmount(() => { stopAnalysisProgress({ reset: true }); stopCallPolling() })

async function bootstrapDetail(trackProgress) {
  await loadDetail()
  await loadFollows()
  await Promise.all([loadFollowAi(), loadAiAnalysis({ trackProgress }), loadIndustryChain(), loadLevelHistory(), activeTab.value === 'calls' ? loadCallRecords() : Promise.resolve()])
}

async function loadDetail() {
  if (!customerId.value) return
  const res = await getCustomer(customerId.value).catch(() => null)
  if (res?.code === 200) customer.value = res.data || {}
}

async function loadFollows() {
  if (!customerId.value) return
  const res = await listFollowByCustomer(customerId.value).catch(() => null)
  if (res?.code === 200) follows.value = res.rows || res.data || []
}

async function loadFollowAi() {
  if (!customerId.value) return
  followAiMap.value = {}
  if (!Array.isArray(follows.value) || follows.value.length === 0) return
  followAiLoading.value = true
  const res = await getFollowAiList(customerId.value).catch(() => null)
  if (res?.code === 200 && Array.isArray(res.data)) {
    const map = {}
    res.data.forEach((item) => {
      const key = item.followId ?? item.follow_id
      if (key !== undefined && key !== null) {
        map[key] = item
        map[String(key)] = item
      }
    })
    followAiMap.value = map
  }
  followAiLoading.value = false
}

async function loadLevelHistory() {
  if (!customerId.value) return
  const res = await getLevelHistory(customerId.value).catch(() => null)
  if (res?.code === 200) {
    const all = Array.isArray(res.data) ? res.data : []
    const llm = all.filter((item) => item.fromLlm === true || item.fromLlm === 1)
    levelHistory.value = llm.length ? llm : all
  }
}
async function loadAiAnalysis(options = {}) {
  if (!customerId.value) return
  const trackProgress = options.trackProgress === true
  if (trackProgress) {
    startAnalysisProgress()
    startAnalysisProgressPolling()
  }
  aiLoading.value = true
  const res = await getCustomerAiAnalysis(customerId.value).catch(() => null)
  if (res?.code === 200) {
    aiAnalysis.value = res.data
    if (trackProgress) completeAnalysisProgress(buildAnalysisCompleteMessage(res.data, false))
  } else if (trackProgress) {
    failAnalysisProgress((res && res.msg) || 'AI 等级分析加载失败')
  }
  aiLoading.value = false
}

async function handleReAnalyze() {
  if (!customerId.value || aiAnalyzing.value) return
  aiAnalyzing.value = true
  startAnalysisProgress()
  startAnalysisProgressPolling()
  const res = await reAnalyzeCustomer(customerId.value).catch(() => null)
  if (res?.code === 200) {
    aiAnalysis.value = res.data
    await loadLevelHistory()
    completeAnalysisProgress(buildAnalysisCompleteMessage(res.data, true))
    uni.showToast({ title: '分析完成', icon: 'success' })
  } else {
    const msg = (res && res.msg) || '分析失败，请重试'
    failAnalysisProgress(msg)
    uni.showToast({ title: msg, icon: 'none' })
  }
  aiAnalyzing.value = false
}

async function fetchAnalysisProgress() {
  if (!customerId.value) return
  const res = await getCustomerAiProgress(customerId.value).catch(() => null)
  if (res?.code !== 200 || !res.data) return
  applyAnalysisProgress(res.data)
  if (['completed', 'failed'].includes(res.data.status)) stopAnalysisProgressPolling()
}

async function loadIndustryChain() {
  if (!customerId.value) return
  const res = await getCustomerIndustryChain(customerId.value).catch(() => null)
  if (res?.code === 200) industryChain.value = res.data || {}
}

function startAnalysisProgress() {
  stopAnalysisProgress({ reset: true })
  analysisProgress.visible = true
  analysisProgress.percent = 6
  analysisProgress.message = ANALYSIS_PROGRESS_STAGES[0].message
  analysisProgressTimer = setInterval(() => {
    if (analysisProgress.percent >= 92) return
    analysisProgress.percent = Math.min(92, analysisProgress.percent + (analysisProgress.percent < 24 ? 4 : analysisProgress.percent < 48 ? 3 : analysisProgress.percent < 78 ? 2 : 1))
    syncAnalysisProgressMessage()
  }, 550)
}
function startAnalysisProgressPolling() { stopAnalysisProgressPolling(); fetchAnalysisProgress(); analysisProgressPollTimer = setInterval(fetchAnalysisProgress, 800) }
function stopAnalysisProgressPolling() { if (analysisProgressPollTimer) { clearInterval(analysisProgressPollTimer); analysisProgressPollTimer = null } }
function stopAnalysisProgress({ reset = false } = {}) {
  if (analysisProgressTimer) { clearInterval(analysisProgressTimer); analysisProgressTimer = null }
  if (analysisProgressHideTimer) { clearTimeout(analysisProgressHideTimer); analysisProgressHideTimer = null }
  stopAnalysisProgressPolling()
  if (reset) { analysisProgress.visible = false; analysisProgress.percent = 0; analysisProgress.message = ''; analysisProgress.status = '' }
}
function getAnalysisStageIndex() { const percent = Number(analysisProgress.percent || 0); if (percent >= 100) return ANALYSIS_PROGRESS_STAGES.length; const idx = ANALYSIS_PROGRESS_STAGES.findIndex((stage) => percent <= stage.cap); return idx === -1 ? ANALYSIS_PROGRESS_STAGES.length : idx + 1 }
function syncAnalysisProgressMessage() { const index = Math.max(0, getAnalysisStageIndex() - 1); analysisProgress.message = ANALYSIS_PROGRESS_STAGES[Math.min(index, ANALYSIS_PROGRESS_STAGES.length - 1)]?.message || '正在生成分析结论...' }
function applyAnalysisProgress(progress) { if (!progress) return; analysisProgress.visible = true; analysisProgress.percent = Math.max(Number(analysisProgress.percent || 0), Math.min(100, Number(progress.progress || 0))); analysisProgress.message = progress.message || analysisProgress.message; analysisProgress.status = progress.status === 'completed' ? 'success' : progress.status === 'failed' ? 'exception' : '' }
function completeAnalysisProgress(message) { stopAnalysisProgress(); analysisProgress.visible = true; analysisProgress.percent = 100; analysisProgress.status = 'success'; analysisProgress.message = message; analysisProgressHideTimer = setTimeout(() => stopAnalysisProgress({ reset: true }), 1200) }
function failAnalysisProgress(message) { stopAnalysisProgress(); analysisProgress.visible = true; analysisProgress.percent = 100; analysisProgress.status = 'exception'; analysisProgress.message = message; analysisProgressHideTimer = setTimeout(() => stopAnalysisProgress({ reset: true }), 1800) }
function buildAnalysisCompleteMessage(data, updated) { return `AI 等级分析${updated ? '已更新' : '已完成'}${data?.fromLlm === true ? '（大模型）' : data?.fromLlm === false ? '（规则引擎）' : ''}` }

async function loadCallRecords() {
  if (!customerId.value) return
  const res = await listCallRecord({ customerId: customerId.value }).catch(() => null)
  if (res?.code === 200) {
    callRecords.value = res.rows || res.data || []
    const map = {}
    callRecords.value.forEach((item) => {
      if (!item.aiAnalysis) return
      try { map[item.id] = typeof item.aiAnalysis === 'string' ? JSON.parse(item.aiAnalysis) : item.aiAnalysis } catch (error) { map[item.id] = null }
    })
    callAiMap.value = map
    ensureCallPolling()
  }
}
function hasPendingCalls() { return callRecords.value.some((item) => item.status && !['completed', 'failed'].includes(item.status)) }
function ensureCallPolling() { if (!hasPendingCalls()) return stopCallPolling(); if (!callPollingTimer) callPollingTimer = setInterval(async () => { await loadCallRecords(); if (!hasPendingCalls()) stopCallPolling() }, 2500) }
function stopCallPolling() { if (callPollingTimer) { clearInterval(callPollingTimer); callPollingTimer = null } }

function isAppPlus() {
  // #ifdef APP-HARMONY
  return false
  // #endif
  return typeof plus !== 'undefined'
}
function isAppIOS() { return isAppPlus() && plus.os?.name === 'iOS' }
function getNativeFileChooser() {
  try {
    // #ifdef APP-PLUS
    // #ifndef APP-HARMONY
    const modulePath = '@/uni_modules/' + 'dh-' + 'choose-file'
    if (typeof require === 'function') {
      return require(modulePath)?.chooseFile || null
    }
    // #endif
    // #endif
  } catch (error) {}
  return null
}
function getAudioExtension(nameOrPath) {
  const text = String(nameOrPath || '').trim()
  const dotIndex = text.lastIndexOf('.')
  return dotIndex >= 0 ? text.slice(dotIndex + 1).toLowerCase() : ''
}
function getAudioBaseName(nameOrPath) {
  const text = String(nameOrPath || '').trim().replace(/\\/g, '/')
  return text ? text.slice(text.lastIndexOf('/') + 1) : ''
}
function normalizePickedFile(raw) {
  if (!raw) return null
  const path = raw.path || raw.tempFilePath || raw.filePath || ''
  const name = raw.name || getAudioBaseName(path)
  return path ? { path, name, size: Number(raw.size || 0), extension: raw.extension || '' } : null
}
function isUserCancelled(error) {
  const message = String(error?.errMsg || error?.message || error || '').toLowerCase()
  return error?.errCode === 8020001 || message.includes('cancel')
}
function ensureAudioFile(file) {
  if (!file?.path) throw new Error('未选择有效的录音文件')
  const ext = String(file.extension || getAudioExtension(file.name || file.path)).toLowerCase()
  if (!ext || !AUDIO_FILE_EXTENSIONS.includes(ext)) throw new Error('请选择 m4a、mp3、wav、amr、aac、3gp 等音频文件')
}
function chooseAudioWithDhFile() {
  return new Promise((resolve, reject) => {
    try {
      const nativeChooseFile = getNativeFileChooser()
      if (typeof nativeChooseFile !== 'function') {
        reject(new Error('原生文件选择器不可用'))
        return
      }
      nativeChooseFile({
        count: 1,
        extensions: AUDIO_FILE_EXTENSIONS,
        success: (res) => resolve(normalizePickedFile(res?.files?.[0])),
        fail: (error) => {
          if (isUserCancelled(error)) {
            resolve(null)
            return
          }
          reject(new Error(error?.errMsg || '选择录音文件失败'))
        }
      })
    } catch (error) {
      reject(new Error('文件选择器打开失败，请重新制作包含原生文件选择器的自定义基座'))
    }
  })
}
function chooseAudioWithUniApi(chooser) {
  return new Promise((resolve, reject) => {
    if (typeof chooser !== 'function') {
      reject(new Error('当前平台暂不支持直接选择录音文件'))
      return
    }
    chooser({
      count: 1,
      type: chooser === uni.chooseFile ? 'all' : 'file',
      extension: AUDIO_FILE_EXTENSIONS.map((item) => `.${item}`),
      success: (res) => {
        const file = normalizePickedFile(
          res?.tempFiles?.[0]
          || res?.tempFile
          || (res?.tempFilePaths?.[0] ? { path: res.tempFilePaths[0], name: getAudioBaseName(res.tempFilePaths[0]) } : null)
        )
        resolve(file)
      },
      fail: (error) => {
        if (isUserCancelled(error)) {
          resolve(null)
          return
        }
        reject(new Error('选择录音文件失败'))
      }
    })
  })
}
async function chooseGenericAudioFile() {
  if (isAppPlus()) {
    try {
      return await chooseAudioWithDhFile()
    } catch (error) {}
  }
  if (typeof uni.chooseFile === 'function') {
    try {
      const file = await chooseAudioWithUniApi(uni.chooseFile)
      if (file || file === null) return file
    } catch (error) {}
  }
  if (typeof uni.chooseMessageFile === 'function') return chooseAudioWithUniApi(uni.chooseMessageFile)
  throw new Error('当前平台暂不支持选择录音文件')
}
async function chooseAudioFile() {
  return chooseGenericAudioFile()
}
async function normalizeAudioUploadPath(file) {
  return file.path
}
async function uploadRecordingFile(file) {
  ensureAudioFile(file)
  if (!customerId.value) throw new Error('缺少客户信息，无法上传录音')
  uni.showLoading({ title: '上传中...' })
  try {
    const filePath = await normalizeAudioUploadPath(file)
    const uploadRes = await upload({
      url: '/system/audioAnalysis/upload',
      filePath,
      name: 'file',
      formData: { customerId: customerId.value, asrLanguage: currentAsrLanguageValue.value },
      timeout: AUDIO_UPLOAD_TIMEOUT
    })
    if (uploadRes?.code === 200) {
      uni.showToast({ title: '上传成功，AI 正在处理中', icon: 'success' })
      await loadCallRecords()
      return
    }
    throw new Error((uploadRes && uploadRes.msg) || '上传失败')
  } finally {
    uni.hideLoading()
  }
}
async function handleUploadRecording() {
  try {
    const file = await chooseAudioFile()
    if (!file) return
    await uploadRecordingFile(file)
  } catch (error) {
    uni.showToast({ title: error?.message || '上传失败', icon: 'none' })
  }
}
function handleAsrLanguageChange(event) {
  selectedAsrLanguageIndex.value = Number(event?.detail?.value || 0)
}
function canSyncCall(item) { return Boolean((item.summary || item.transcriptText || item.callContent) && !item.syncedToFollow) }
async function syncCallToFollow(item) { const res = await syncToFollow(item.id).catch(() => null); if (res?.code === 200) { uni.showToast({ title: '已转为跟进', icon: 'success' }); await Promise.all([loadCallRecords(), loadFollows(), loadFollowAi()]) } else { uni.showToast({ title: (res && res.msg) || '同步失败', icon: 'none' }) } }
function openCallEditor(item) {
  callEditorRecordId.value = item?.id || null
  callEditorContent.value = item?.summary || item?.transcriptText || item?.callContent || ''
  callEditorOpen.value = true
}
function closeCallEditor() {
  if (callEditorSaving.value) return
  callEditorOpen.value = false
  callEditorRecordId.value = null
  callEditorContent.value = ''
}
async function saveCallEdit() {
  if (!callEditorRecordId.value || callEditorSaving.value) return
  callEditorSaving.value = true
  try {
    const updateRes = await updateCall({ id: callEditorRecordId.value, customerId: customerId.value, callContent: callEditorContent.value || '' }).catch(() => null)
    if (updateRes?.code === 200) {
      const analyzeRes = await analyzeCall(callEditorRecordId.value).catch(() => null)
      if (analyzeRes?.code === 200) {
        const payload = analyzeRes.data?.aiAnalysis || analyzeRes.data
        if (payload) callAiMap.value[callEditorRecordId.value] = typeof payload === 'string' ? JSON.parse(payload) : payload
      }
      await loadCallRecords()
      callEditorSaving.value = false
      closeCallEditor()
      uni.showToast({ title: '更新成功', icon: 'success' })
    } else {
      uni.showToast({ title: (updateRes && updateRes.msg) || '更新失败', icon: 'none' })
    }
  } finally {
    callEditorSaving.value = false
  }
}
function showConfirmDialog(options = {}) {
  confirmDialog.visible = true
  confirmDialog.title = options.title || '操作确认'
  confirmDialog.message = options.message || '确定继续当前操作吗？'
  confirmDialog.confirmText = options.confirmText || '确定'
  confirmDialog.danger = options.danger === true
  confirmDialog.loading = false
  confirmDialog.onConfirm = typeof options.onConfirm === 'function' ? options.onConfirm : null
}
function closeConfirmDialog(force = false) {
  if (confirmDialog.loading && !force) return
  confirmDialog.visible = false
  confirmDialog.title = ''
  confirmDialog.message = ''
  confirmDialog.confirmText = '确定'
  confirmDialog.loading = false
  confirmDialog.danger = false
  confirmDialog.onConfirm = null
}
async function handleConfirmDialog() {
  if (confirmDialog.loading || typeof confirmDialog.onConfirm !== 'function') return
  confirmDialog.loading = true
  try {
    const shouldClose = await confirmDialog.onConfirm()
    if (shouldClose !== false) {
      closeConfirmDialog(true)
      return
    }
  } finally {
    if (confirmDialog.visible) confirmDialog.loading = false
  }
}
function editCallRecord(item) { openCallEditor(item) }
function deleteCallRecord(id) {
  showConfirmDialog({
    title: '删除通话记录',
    message: '删除后无法恢复，这条通话记录及其分析结果都会一起失效。',
    confirmText: '确认删除',
    danger: true,
    onConfirm: async () => {
      const res = await delCallRecord(id).catch(() => null)
      if (res?.code === 200) {
        uni.showToast({ title: '删除成功', icon: 'success' })
        await loadCallRecords()
        return true
      }
      uni.showToast({ title: (res && res.msg) || '删除失败', icon: 'none' })
      return false
    }
  })
}

function openChainEditor() { chainEditorNodes.value = buildChainNodes(); chainEditorOpen.value = true }
function closeChainEditor() { chainEditorOpen.value = false }
async function saveChainEdit() { if (!customerId.value || chainSaving.value) return; chainSaving.value = true; const res = await saveCustomerIndustryChain(buildChainPayloadFromNodes(chainEditorNodes.value)).catch(() => null); chainSaving.value = false; if (res?.code === 200) { uni.showToast({ title: '保存成功', icon: 'success' }); chainEditorOpen.value = false; await loadIndustryChain() } else { uni.showToast({ title: (res && res.msg) || '保存失败', icon: 'none' }) } }
function confirmDeleteChain() {
  showConfirmDialog({
    title: '删除产业链位置',
    message: '删除后会清空手动维护内容；如果 AI 已分析过产业链位置，页面将回退展示 AI 结果。',
    confirmText: '确认删除',
    danger: true,
    onConfirm: async () => {
      const res = await saveCustomerIndustryChain(buildEmptyChainPayload()).catch(() => null)
      if (res?.code === 200) {
        uni.showToast({ title: '删除成功', icon: 'success' })
        await loadIndustryChain()
        return true
      }
      uni.showToast({ title: (res && res.msg) || '删除失败', icon: 'none' })
      return false
    }
  })
}
function normalizeAnalysisPayload(raw) { return { ...raw, score: Number(raw.score ?? raw.intentScore ?? raw.intenScore ?? 0), key_info: parseJsonArray(raw.key_info ?? raw.keyInfo), next_action: parseJsonObject(raw.next_action ?? raw.nextAction), stage: raw.stage || raw.currentStage || '', emotion: raw.emotion || raw.sentiment || '', suggestion: raw.suggestion || raw.advice || '' } }
function getFollowAnalysis(id) { const raw = followAiMap.value[id] ?? followAiMap.value[String(id)]; return raw ? normalizeAnalysisPayload(raw) : null }
function getCallAnalysis(item) { const raw = callAiMap.value[item.id]; return raw ? normalizeAnalysisPayload(raw) : null }
function parseJsonArray(value) { if (Array.isArray(value)) return value; if (typeof value === 'string' && value.trim()) { try { const parsed = JSON.parse(value); return Array.isArray(parsed) ? parsed : [] } catch (error) { return [] } } return [] }
function parseJsonObject(value) { if (value && typeof value === 'object' && !Array.isArray(value)) return value; if (typeof value === 'string' && value.trim()) { try { const parsed = JSON.parse(value); return parsed && typeof parsed === 'object' ? parsed : null } catch (error) { return null } } return null }
function buildLevelHistoryDisplay() { const list = (levelHistory.value || []).filter((item) => item && item.analyzedAt); if (!list.length) return []; const sorted = list.slice().sort((a, b) => new Date(a.analyzedAt) - new Date(b.analyzedAt)); const segments = []; sorted.forEach((item) => { const date = toDateOnly(item.analyzedAt); const last = segments[segments.length - 1]; if (!last || last.aiLevel !== item.aiLevel) { segments.push({ aiLevel: item.aiLevel, aiScore: Number(item.aiScore || 0), startDate: date, endDate: date }); return } last.endDate = date; last.aiScore = Number(item.aiScore || last.aiScore || 0) }); return segments.map((item, idx) => ({ ...item, daysInLevel: calcDays(item.startDate, item.endDate), periodText: item.startDate === item.endDate ? item.startDate : `${item.startDate} ~ ${item.endDate}`, key: `${item.aiLevel}-${item.startDate}-${idx}` })).reverse() }
function getAiTags() { return parseJsonArray(aiAnalysis.value?.tags) }
function getLevelFactors() { return parseJsonArray(aiAnalysis.value?.levelFactors) }
function getCurrentLevelDuration() { if (aiAnalysis.value?.aiLevel && currentLevelDays.value !== null) return `当前 ${aiAnalysis.value.aiLevel} 级已持续 ${currentLevelDays.value} 天`; const latest = levelHistoryDisplay.value[0]; return latest ? `当前 ${latest.aiLevel} 级已持续 ${latest.daysInLevel} 天` : (aiAnalysis.value?.levelReason || '综合评估结果') }
function getPriorityText(priority) { if (priority === 'high') return '高'; if (priority === 'medium') return '中'; if (priority === 'low') return '低'; return '普通' }
function getLevelClass(level) { const value = String(level || '').trim().toLowerCase(); if (!value) return 'd'; if (value.startsWith('a')) return 'a'; if (value.startsWith('b')) return 'b'; if (value.startsWith('c')) return 'c'; return 'd' }
function formatDate(value) { const text = toDateOnly(value); return text || '-' }
function displayCustomerStatus(status) { const map = { 0: '潜在客户', 1: '意向客户', 2: '成交客户' }; return map[Number(status)] || '-' }
function normalizeCustomerCategory(value) { if (!value) return ''; const match = String(value).trim().match(/^([A-D])/i); return match ? match[1].toUpperCase() : '' }
function displayCustomerCategory(value) { const category = normalizeCustomerCategory(value); return category ? `${category}类客户` : '-' }
function displayIntention(value) { if (!value) return '-'; return normalizeCustomerCategory(value) && String(value).includes('类客户') ? '-' : value }
function getStatusText(status) { const map = { uploaded: '已上传', processing: '识别中', transcribing: '转写中', completed: '已完成', failed: '处理失败' }; return map[status] || String(status || '处理中') }
function getCallDurationText(item) { const duration = Number(item?.duration ?? item?.callDuration ?? 0); return duration > 0 ? `${duration}秒` : '' }
function callSummaryText(item) { return item?.summary || item?.transcriptText || item?.callContent || '' }
function getScoreLabel(score) { if (score >= 90) return '高'; if (score >= 70) return '中高'; if (score >= 50) return '中'; return '低' }
function getRiskClass(level) { if (level === 'high') return 'danger'; if (level === 'medium') return 'warning'; return 'safe' }
function getRiskText(level) { if (level === 'high') return '高'; if (level === 'medium') return '中'; return '低' }
function getFollowTypeText(type) { const map = { 0: '电话沟通', 1: '微信联络', 2: '现场拜访', CALL: '电话沟通', WECHAT: '微信联络', VISIT: '现场拜访', EMAIL: '邮件往来', MEETING: '业务会议' }; if (type === null || type === undefined || type === '') return '其他跟进'; const key = typeof type === 'string' && /^\d+$/.test(type) ? Number(type) : type; return map[key] || String(type) }
function getAvatarText(name) { return String(name || '客').trim().charAt(0) || '客' }
function formatDateTime(value) { const text = String(value || '').replace('T', ' '); return text ? (text.length >= 19 ? text.slice(0, 19) : text) : '-' }
function formatNextFollowDate(value) { const text = String(value || ''); return text ? (text.length >= 10 ? text.slice(0, 10) : text) : '-' }
function followRecordBody(item) { const situation = String(item.customerSituation || '').trim(); const content = String(item.followContent || '').trim(); if (situation && content) return situation === content ? situation : `${situation}\n\n${content}`; return situation || content || '未填写跟进内容' }
function getCurrentName() { return String(customer.value?.customerName || '').trim() }
function normalizeChainText(value) { return String(value || '').replace(/&amp;gt;/gi, '>').replace(/&gt;/gi, '>').replace(/&amp;#62;/gi, '>').replace(/\s+/g, ' ').trim() }
function parseChainItems(text) { const value = normalizeChainText(text); return value ? value.split(/->|>/).map((item) => item.trim()).filter(Boolean) : [] }
function normalizeChainTexts(list) { const texts = (list || []).map((item) => String(item).trim()).filter(Boolean); const current = getCurrentName(); if (current && !texts.includes(current)) texts.splice(texts.length >= 1 ? 1 : 0, 0, current); return texts }
function getFallbackChainList() {
  const current = getCurrentName()
  const list = [
    industryChain.value?.upstreamNode || '上游供应商',
    current,
    industryChain.value?.downstreamNode || '下游客户 / 整车厂'
  ]
  return list.filter(Boolean)
}
function buildChainNodes() {
  const source = parseChainItems(industryChain.value?.chainText || '').length ? parseChainItems(industryChain.value?.chainText || '') : getFallbackChainList()
  const texts = normalizeChainTexts(source)
  const current = getCurrentName()
  let marked = false
  return texts.map((text, index) => {
    const isCurrent = Boolean(current) && !marked && text === current
    if (isCurrent) marked = true
    let position = 'sub'
    if (isCurrent) position = 'current'
    else if (index === 0) position = 'upstream'
    else if (index === texts.length - 1) position = 'downstream'
    return { key: ++chainNodeSeq, text, isCurrent, position }
  })
}
function getChainNodeLabel(node, index, total) {
  if (node?.isCurrent || node?.position === 'current') return '当前客户'
  if (node?.position === 'upstream') return '上游环节'
  if (node?.position === 'downstream') return '下游环节'
  if (index === 0) return '链路起点'
  if (index === total - 1) return '链路终点'
  return '关联节点'
}
function getDisplayChainItems() { return buildChainNodes().map((item, idx) => ({ ...item, key: `${idx}-${item.text}-${item.position}` })) }
function buildChainPayloadFromNodes(nodes) { const texts = normalizeChainTexts(nodes.map((node) => node.isCurrent ? getCurrentName() : node.text).filter(Boolean)); const current = getCurrentName(); const index = texts.indexOf(current); return { customerId: customerId.value, chainText: texts.join(' -> '), upstreamNode: index > 0 ? texts[index - 1] : '', downstreamNode: index >= 0 && index < texts.length - 1 ? texts[index + 1] : '' } }
function buildEmptyChainPayload() { return { customerId: customerId.value, chainText: '', upstreamNode: '', downstreamNode: '' } }
function insertNodeAt(index, position) { chainEditorNodes.value.splice(position === 'before' ? index : index + 1, 0, { key: ++chainNodeSeq, text: '', isCurrent: false }) }
function insertNodeBeforeCurrent() { const idx = chainEditorNodes.value.findIndex((item) => item.isCurrent); chainEditorNodes.value.splice(idx < 0 ? 0 : idx, 0, { key: ++chainNodeSeq, text: '', isCurrent: false }) }
function insertNodeAfterCurrent() { const idx = chainEditorNodes.value.findIndex((item) => item.isCurrent); chainEditorNodes.value.splice(idx < 0 ? chainEditorNodes.value.length : idx + 1, 0, { key: ++chainNodeSeq, text: '', isCurrent: false }) }
function appendNode() { chainEditorNodes.value.push({ key: ++chainNodeSeq, text: '', isCurrent: false }) }
function removeNode(index) { if (!chainEditorNodes.value[index]?.isCurrent) chainEditorNodes.value.splice(index, 1) }
function canMoveNode(index, direction) { const next = index + direction; return next >= 0 && next < chainEditorNodes.value.length && !chainEditorNodes.value[index]?.isCurrent && !chainEditorNodes.value[next]?.isCurrent }
function moveNode(index, direction) { if (!canMoveNode(index, direction)) return; const next = index + direction; const [item] = chainEditorNodes.value.splice(index, 1); chainEditorNodes.value.splice(next, 0, item) }
function toDateOnly(value) { const text = String(value || ''); return text ? text.slice(0, 10) : '' }
function calcDays(startDate, endDate) { if (!startDate || !endDate) return 0; return Math.max(1, Math.floor((new Date(endDate.replace(/-/g, '/')) - new Date(startDate.replace(/-/g, '/'))) / 86400000) + 1) }
function callPhone() { if (!customer.value.contactPhone) return uni.showToast({ title: '暂无联系电话', icon: 'none' }); uni.makePhoneCall({ phoneNumber: customer.value.contactPhone, success: async () => { const res = await addCall({ customerId: customerId.value, callType: 1, callTime: new Date().toISOString().slice(0, 19).replace('T', ' '), callDuration: 0, callContent: '' }).catch(() => null); if (res?.code === 200) { activeTab.value = 'calls'; await loadCallRecords() } } }) }
function goAddFollow() { if (!permFollowAdd) return uni.showToast({ title: '你没有新增跟进权限', icon: 'none' }); uni.navigateTo({ url: '/pages/customer/follow-add?customerId=' + customerId.value }) }
function goEditFollow(item) { if (permFollowEdit) uni.navigateTo({ url: '/pages/customer/follow-add?customerId=' + customerId.value + '&id=' + item.id }) }
async function handleDelFollow(item) { if (!permFollowRemove) return uni.showToast({ title: '你没有删除跟进权限', icon: 'none' }); const res = await delFollow(item.id).catch(() => null); if (res?.code === 200) { uni.showToast({ title: '删除成功', icon: 'success' }); await Promise.all([loadFollows(), loadFollowAi()]) } else { uni.showToast({ title: (res && res.msg) || '删除失败', icon: 'none' }) } }
function goEdit() { if (!permEdit) return uni.showToast({ title: '你没有编辑客户权限', icon: 'none' }); uni.navigateTo({ url: '/pages/customer/customer-add?id=' + customerId.value }) }
function goTransfer() { if (permEdit) uni.navigateTo({ url: '/pages/customer/transfer?id=' + customerId.value }) }
function goAdminAssign() { if (permAdminAssign) uni.navigateTo({ url: '/pages/customer/transfer?id=' + customerId.value + '&mode=admin' }) }
async function handleRelease() { if (!permEdit) return uni.showToast({ title: '你没有释放客户权限', icon: 'none' }); const res = await releaseCustomer(customerId.value).catch(() => null); if (res?.code === 200) { uni.showToast({ title: '释放成功', icon: 'success' }); setTimeout(() => uni.navigateBack(), 1000) } else { uni.showToast({ title: (res && res.msg) || '释放失败', icon: 'none' }) } }
function handleDelete() {
  if (!permRemove) return uni.showToast({ title: '你没有删除客户权限', icon: 'none' })
  const customerName = String(customer.value?.customerName || '当前客户').trim()
  showConfirmDialog({
    title: '删除客户',
    message: `删除后将无法恢复，“${customerName}”的客户资料、跟进记录及关联分析数据都可能一并失效，请确认是否继续。`,
    confirmText: '确认删除',
    danger: true,
    onConfirm: async () => {
      const res = await delCustomer(customerId.value).catch(() => null)
      if (res?.code === 200) {
        uni.showToast({ title: '删除成功', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 1000)
        return true
      }
      uni.showToast({ title: (res && res.msg) || '删除失败', icon: 'none' })
      return false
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

.ai-score { display: flex; justify-content: space-between; align-items: center; gap: 24rpx; margin-bottom: 12rpx;
  .score-label { color: var(--text-secondary); font-size: 24rpx; font-weight: 700; }
  .score-val { color: var(--brand); font-size: 24rpx; font-weight: 900; text-align: right; }
}

.ai-progress { height: 16rpx; background: rgba(191,162,219,0.15); border-radius: 8rpx; overflow: hidden; margin-bottom: 24rpx; box-shadow: inset 0 2rpx 4rpx rgba(0,0,0,0.05);
  .ai-bar { height: 100%; background: linear-gradient(90deg, var(--brand), var(--brand-light)); border-radius: 8rpx; }
  .ai-bar.success { background: linear-gradient(90deg, #10B981, #34D399); }
  .ai-bar.exception { background: linear-gradient(90deg, #EF4444, #F87171); }
}

.ai-tags { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 20rpx;
  .ai-tag { padding: 6rpx 20rpx; background: rgba(255,255,255,0.5); border: 1px solid rgba(191,162,219,0.4); border-radius: 16rpx; font-size: 24rpx; color: var(--text-title); font-weight: 700; box-shadow: 0 2rpx 8rpx rgba(191,162,219,0.1); }
  .ai-tag.active { background: linear-gradient(135deg, rgba(191,162,219,0.22), rgba(191,162,219,0.1)); color: var(--brand); border-color: rgba(191,162,219,0.55); }
}

.analysis-progress-card { background: rgba(255,255,255,0.72); backdrop-filter: blur(18px); -webkit-backdrop-filter: blur(18px); border: 1px solid rgba(191,162,219,0.24); border-radius: 28rpx; padding: 28rpx 30rpx; box-shadow: var(--shadow-sm); position: relative; z-index: 2; margin-bottom: 24rpx; }
.analysis-progress-card.first-load { margin-bottom: 24rpx; }
.analysis-progress-card.inline { margin-bottom: 24rpx; }
.analysis-progress-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20rpx; margin-bottom: 20rpx; }
.analysis-progress-copy { display: flex; flex-direction: column; gap: 10rpx; flex: 1; }
.progress-badge { display: inline-flex; width: fit-content; padding: 8rpx 18rpx; border-radius: 999rpx; background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; font-size: 22rpx; font-weight: 700; }
.progress-hint { font-size: 24rpx; color: var(--text-secondary); line-height: 1.5; }
.progress-number { font-size: 34rpx; font-weight: 800; color: var(--text-title); line-height: 1; }
.progress-bar-track { height: 16rpx; border-radius: 999rpx; background: rgba(191,162,219,0.18); overflow: hidden; }
.progress-bar-fill { height: 100%; border-radius: 999rpx; background: linear-gradient(90deg, var(--brand), var(--brand-light)); transition: width 0.4s ease; }
.progress-bar-fill.success { background: linear-gradient(90deg, #10B981, #34D399); }
.progress-bar-fill.exception { background: linear-gradient(90deg, #EF4444, #F87171); }
.analysis-stage-track { display: flex; align-items: center; gap: 10rpx; margin-top: 18rpx; flex-wrap: wrap; }
.analysis-stage-item { display: inline-flex; align-items: center; gap: 8rpx; font-size: 22rpx; color: var(--text-muted); }
.analysis-stage-item.active { color: var(--text-title); font-weight: 700; }
.analysis-stage-dot { width: 14rpx; height: 14rpx; border-radius: 50%; background: rgba(191,162,219,0.45); transition: all 0.3s ease; }
.analysis-stage-item.active .analysis-stage-dot { background: var(--brand); box-shadow: 0 0 0 8rpx rgba(191,162,219,0.16); }
.analysis-stage-line { flex: 1; min-width: 32rpx; height: 4rpx; border-radius: 999rpx; background: rgba(191,162,219,0.2); }
.analysis-stage-line.active { background: linear-gradient(90deg, var(--brand), var(--brand-light)); }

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
.level-tl-item { display: flex; flex-direction: column; gap: 8rpx; margin-bottom: 24rpx; }
.level-tl-row { display: flex; align-items: center; gap: 16rpx;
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
.level-tl-period { font-size: 22rpx; color: var(--text-muted); margin-left: 96rpx; }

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
  position: relative;
  .suggest-content {
    display: block;
    white-space: pre-wrap;
    word-break: break-word;
  }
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
.chain-card-block { position: relative; overflow: hidden; }
.chain-card-block::before { content: ''; position: absolute; inset: 0; background: radial-gradient(circle at top right, rgba(191,162,219,0.12), transparent 32%), radial-gradient(circle at bottom left, rgba(96,165,250,0.08), transparent 28%); pointer-events: none; }
.chain-card-block .block-title { margin-bottom: 16rpx; }
.chain-panel-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20rpx; margin-bottom: 20rpx; position: relative; z-index: 1; }
.chain-panel-copy { flex: 1; min-width: 0; }
.chain-panel-meta { display: flex; align-items: center; gap: 12rpx; flex-wrap: wrap; margin-top: -10rpx; }
.chain-source-badge, .chain-summary { display: inline-flex; align-items: center; padding: 8rpx 16rpx; border-radius: 999rpx; font-size: 22rpx; font-weight: 700; }
.chain-source-badge.manual { background: rgba(139,92,246,0.14); color: #7C3AED; }
.chain-source-badge.ai { background: rgba(59,130,246,0.12); color: #2563EB; }
.chain-source-badge.empty { background: rgba(148,163,184,0.12); color: #64748B; }
.chain-summary { background: rgba(255,255,255,0.78); color: var(--text-secondary); border: 1px solid rgba(191,162,219,0.16); }
.chain-actions { display: flex; gap: 12rpx; flex-wrap: wrap; justify-content: flex-end; }
.chain-actions { flex-shrink: 0; }
.chain-action-btn { min-width: 132rpx; height: 68rpx; padding: 0 26rpx; border-radius: 999rpx; border: none; font-size: 24rpx; font-weight: 800; display: inline-flex; align-items: center; justify-content: center; box-shadow: 0 10rpx 24rpx rgba(15,23,42,0.08); }
.chain-action-btn::after { display: none; }
.chain-action-btn.edit { color: #fff; background: linear-gradient(135deg, #8B5CF6, #A78BFA); }
.chain-action-btn.delete { color: #DC2626; background: rgba(255,255,255,0.88); border: 1px solid rgba(220,38,38,0.16); }
.chain-action-btn:active { transform: scale(0.98); }
.chain-panel-tip { position: relative; z-index: 1; margin-bottom: 24rpx; padding: 18rpx 22rpx; border-radius: 22rpx; background: linear-gradient(135deg, rgba(255,255,255,0.92), rgba(250,245,255,0.96)); border: 1px solid rgba(191,162,219,0.16); font-size: 24rpx; color: var(--text-secondary); line-height: 1.7; }
.chain-box { display: flex; flex-direction: column; align-items: center; padding: 8rpx 0 20rpx; width: 100%; position: relative; z-index: 1; }
.chain-step { display: flex; flex-direction: column; align-items: center; gap: 12rpx; width: 100%; }
.chain-flow .chain-node { width: 100%; padding: 28rpx; border-radius: 30rpx; text-align: left; font-size: 28rpx; font-weight: 600; background: linear-gradient(135deg, rgba(255,255,255,0.96), rgba(248,250,252,0.98)); border: 2rpx solid rgba(226,232,240,0.92); color: var(--text-secondary); display: flex; flex-direction: column; gap: 14rpx; box-sizing: border-box; box-shadow: 0 14rpx 34rpx rgba(15,23,42,0.06); }
.chain-flow .chain-node.current { background: linear-gradient(135deg, rgba(245,243,255,0.98), rgba(250,245,255,0.98)); border: 2rpx solid rgba(168,85,247,0.42); color: var(--indigo); padding: 34rpx; box-shadow: 0 16rpx 36rpx rgba(139,92,246,0.12); }
.chain-flow .chain-node.current .c-name { font-size: 34rpx; margin-bottom: 4rpx; }
.chain-flow .chain-node.current .c-desc { font-size: 24rpx; font-weight: 600; opacity: 0.82; }
.chain-flow .chain-node.sub { background: linear-gradient(135deg, rgba(255,255,255,0.98), rgba(248,250,252,0.98)); }
.chain-flow .chain-node.upstream { background: linear-gradient(135deg, rgba(232,244,255,0.98), rgba(243,249,255,0.98)); border-color: rgba(96,165,250,0.34); color: #2563EB; }
.chain-flow .chain-node.downstream { background: linear-gradient(135deg, rgba(236,253,245,0.98), rgba(245,255,251,0.98)); border-color: rgba(16,185,129,0.30); color: #059669; }
.chain-node-meta { display: flex; align-items: center; gap: 12rpx; }
.chain-node-index { width: 44rpx; height: 44rpx; border-radius: 50%; background: rgba(226,232,240,0.95); display: flex; align-items: center; justify-content: center; font-size: 22rpx; color: #334155; flex-shrink: 0; font-weight: 800; }
.chain-node-tag { font-size: 22rpx; color: var(--brand); background: rgba(191,162,219,0.18); padding: 6rpx 14rpx; border-radius: 999rpx; font-weight: 700; }
.chain-node-text { font-size: 30rpx; font-weight: 700; color: var(--text-title); word-break: break-all; line-height: 1.45; }
.chain-arrow { font-size: 40rpx; color: rgba(148,163,184,0.90); margin: 12rpx 0 18rpx; }

/* 通话记录 */
.upload-section { padding: 0 32rpx 32rpx; position: relative; z-index: 2; }
.asr-language-picker {
  height: 72rpx;
  margin-bottom: 18rpx;
  padding: 0 28rpx;
  border-radius: 24rpx;
  background: rgba(255,255,255,0.68);
  border: 1px solid rgba(191,162,219,0.26);
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 26rpx;
  font-weight: 700;
}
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
.call-submeta { display: flex; align-items: center; gap: 16rpx; margin: -8rpx 0 24rpx; flex-wrap: wrap; }
.call-status { font-size: 22rpx; padding: 6rpx 14rpx; border-radius: 999rpx; background: rgba(191,162,219,0.12); color: var(--brand); font-weight: 700; }
.content-text--muted { color: var(--text-muted) !important; }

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
    .processing-status { padding: 24rpx; background: rgba(255,255,255,0.4); border-radius: 24rpx; border: 1px solid rgba(191,162,219,0.3); }
    .status-header { display: flex; align-items: center; gap: 12rpx; margin-bottom: 16rpx; }
    .status-text { font-size: 28rpx; color: var(--brand); font-weight: 600; }
    .progress-bar { height: 12rpx; background: rgba(191,162,219,0.2); border-radius: 6rpx; overflow: hidden; margin-bottom: 8rpx; }
    .progress-fill { height: 100%; background: linear-gradient(90deg, var(--brand), var(--brand-light)); border-radius: 6rpx; transition: width 0.3s ease; }
    .progress-text { font-size: 24rpx; color: var(--text-secondary); text-align: right; display: block; }
    .error-message { display: block; margin-top: 12rpx; font-size: 24rpx; color: var(--error); }
    .loading-spinner.small { width: 32rpx; height: 32rpx; border-width: 3rpx; }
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
  .header-card, .card-block, .timeline-content, .call-info-card, .ai-mini-card, .analysis-header, .analysis-progress-card, .stale-banner, .level-timeline-box, .factor-list {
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

  .progress-bar-track, .analysis-stage-line, .progress-bar {
    background: rgba(255,255,255,0.12);
  }

  .chain-node {
    background: rgba(30,41,59,0.5);
    border-color: rgba(255,255,255,0.1);
    &.current {
      background: rgba(139,92,246,0.2);
      border-color: var(--purple);
    }
    &.upstream {
      background: rgba(37,99,235,0.16);
      border-color: rgba(96,165,250,0.28);
      color: #93C5FD;
    }
    &.downstream {
      background: rgba(5,150,105,0.16);
      border-color: rgba(52,211,153,0.28);
      color: #86EFAC;
    }
  }

  .chain-node-index {
    background: rgba(148,163,184,0.24);
    color: #E2E8F0;
  }

  .chain-node-tag {
    background: rgba(139,92,246,0.18);
    color: #DDD6FE;
  }

  .call-type-badge, .risk-badge {
    background: rgba(30,41,59,0.6);
    border-color: rgba(255,255,255,0.1);
  }
}
.mask { position: fixed; inset: 0; background: rgba(15,23,42,.48); display: flex; justify-content: center; z-index: 80; padding: 32rpx; box-sizing: border-box; }
.sheet { width: 100%; background: linear-gradient(180deg, #ffffff 0%, #fbf8ff 100%); border-radius: 28rpx; padding: 28rpx; box-sizing: border-box; border: 1px solid rgba(191,162,219,0.2); box-shadow: 0 20rpx 60rpx rgba(15,23,42,0.18); }
.chain-editor-mask, .dialog-mask { align-items: center; }
.chain-editor-sheet { height: 78vh; max-height: 80vh; display: flex; flex-direction: column; gap: 16rpx; overflow: hidden; }
.dialog-sheet { max-width: 680rpx; display: flex; flex-direction: column; gap: 20rpx; }
.confirm-sheet { max-width: 620rpx; }
.row-between, .action-row { display: flex; align-items: center; justify-content: space-between; }
.small-gap { gap: 12rpx; }
.wrap { flex-wrap: wrap; }
.section-title { font-size: 32rpx; font-weight: 800; color: var(--text-title); line-height: 1.4; }
.editor-subtitle, .dialog-subtitle { margin-top: 8rpx; font-size: 22rpx; color: var(--text-muted); line-height: 1.6; }
.section-head, .dialog-head { gap: 20rpx; }
.link { font-size: 24rpx; color: var(--brand); background: rgba(191,162,219,0.12); border: 1px solid rgba(191,162,219,0.24); padding: 10rpx 20rpx; border-radius: 999rpx; font-weight: 700; flex-shrink: 0; }
.editor-toolbar { margin-top: 4rpx; }
.muted { color: var(--text-muted); }
.editor-tip { margin: 0; padding: 18rpx 20rpx; border-radius: 20rpx; background: rgba(248,250,252,0.95); border: 1px solid rgba(191,162,219,0.16); font-size: 24rpx; line-height: 1.7; }
.editor-list { flex: 1; display: flex; flex-direction: column; gap: 16rpx; margin: 0; overflow: auto; padding-right: 4rpx; }
.editor-item { display: flex; gap: 16rpx; padding: 20rpx; border-radius: 24rpx; background: rgba(255,255,255,0.72); border: 1px solid rgba(191,162,219,0.16); }
.editor-index { width: 48rpx; height: 48rpx; border-radius: 24rpx; background: linear-gradient(135deg, rgba(191,162,219,0.2), rgba(191,162,219,0.08)); color: var(--brand); display: flex; align-items: center; justify-content: center; font-size: 24rpx; font-weight: 800; flex-shrink: 0; }
.editor-main { flex: 1; }
.editor-input, .editor-fixed { width: 100%; min-height: 84rpx; padding: 20rpx 22rpx; border-radius: 18rpx; background: #f8fafc; border: 1px solid rgba(191,162,219,0.18); font-size: 26rpx; color: var(--text-title); display: flex; align-items: center; margin-bottom: 14rpx; box-sizing: border-box; }
.editor-fixed.current { background: linear-gradient(135deg, rgba(191,162,219,0.18), rgba(191,162,219,0.08)); color: var(--brand); font-weight: 700; }
.editor-footer, .dialog-actions { display: flex; justify-content: flex-end; gap: 16rpx; }
.editor-btn { min-width: 128rpx; border: none; background: rgba(255,255,255,0.9); color: var(--text-title); padding: 0 24rpx; height: 68rpx; border-radius: 18rpx; font-size: 24rpx; font-weight: 700; border: 1px solid rgba(191,162,219,0.18); box-shadow: 0 8rpx 20rpx rgba(191,162,219,0.12); &::after { display: none; } &.ghost { background: rgba(255,255,255,0.7); } &.primary { background: linear-gradient(135deg, var(--brand), var(--brand-light)); color: #fff; border-color: transparent; } &.danger { color: var(--error); border-color: rgba(220,38,38,0.18); } &.danger-fill { background: linear-gradient(135deg, #ef4444, #dc2626); color: #fff; border-color: transparent; } &:disabled { opacity: .45; box-shadow: none; } }
.dialog-textarea { width: 100%; min-height: 240rpx; padding: 22rpx; border-radius: 22rpx; background: rgba(248,250,252,0.95); border: 1px solid rgba(191,162,219,0.18); font-size: 28rpx; color: var(--text-title); line-height: 1.7; box-sizing: border-box; }
.dialog-meta { display: flex; align-items: center; justify-content: space-between; gap: 16rpx; font-size: 22rpx; color: var(--text-muted); }
.dialog-message { padding: 22rpx 24rpx; border-radius: 22rpx; background: rgba(248,250,252,0.95); border: 1px solid rgba(191,162,219,0.16); font-size: 26rpx; color: var(--text-title); line-height: 1.7; }
.chain-editor-sheet { position: relative; background: linear-gradient(180deg, #ffffff 0%, #fcf8ff 46%, #f8fbff 100%); border-color: rgba(191,162,219,0.24); box-shadow: 0 28rpx 72rpx rgba(88,28,135,0.12); }
.chain-editor-sheet::before { content: ''; position: absolute; inset: 0; background: radial-gradient(circle at top right, rgba(191,162,219,0.16), transparent 28%), radial-gradient(circle at bottom left, rgba(96,165,250,0.10), transparent 24%); pointer-events: none; }
.editor-head, .editor-hero, .editor-toolbar, .editor-tip, .editor-list, .editor-footer { position: relative; z-index: 1; }
.editor-hero { padding: 24rpx 26rpx; border-radius: 26rpx; background: linear-gradient(135deg, rgba(255,255,255,0.96), rgba(248,245,255,0.92)); border: 1px solid rgba(191,162,219,0.18); box-shadow: inset 0 1rpx 0 rgba(255,255,255,0.75); }
.editor-hero-badge { display: inline-flex; align-items: center; padding: 8rpx 16rpx; border-radius: 999rpx; background: rgba(139,92,246,0.12); color: #7C3AED; font-size: 22rpx; font-weight: 800; margin-bottom: 12rpx; }
.editor-hero-title { font-size: 32rpx; font-weight: 800; color: var(--text-title); line-height: 1.4; }
.editor-hero-desc { margin-top: 10rpx; font-size: 24rpx; color: var(--text-secondary); line-height: 1.7; }
.editor-toolbar { margin-top: 0; padding: 8rpx 0 2rpx; }
.editor-item { gap: 18rpx; padding: 22rpx; border-radius: 28rpx; background: rgba(255,255,255,0.82); border: 1px solid rgba(191,162,219,0.18); box-shadow: 0 12rpx 30rpx rgba(15,23,42,0.05); }
.editor-item.current { background: linear-gradient(135deg, rgba(248,245,255,0.96), rgba(255,255,255,0.92)); border-color: rgba(168,85,247,0.24); box-shadow: 0 14rpx 34rpx rgba(139,92,246,0.10); }
.editor-node-head { display: flex; align-items: center; justify-content: space-between; gap: 14rpx; margin-bottom: 12rpx; flex-wrap: wrap; }
.editor-node-tag { display: inline-flex; align-items: center; padding: 8rpx 16rpx; border-radius: 999rpx; font-size: 22rpx; font-weight: 800; background: rgba(148,163,184,0.12); color: #64748B; }
.editor-node-tag.upstream { background: rgba(59,130,246,0.12); color: #2563EB; }
.editor-node-tag.downstream { background: rgba(16,185,129,0.12); color: #059669; }
.editor-node-tag.current { background: rgba(139,92,246,0.14); color: #7C3AED; }
.editor-node-note { font-size: 22rpx; color: var(--text-muted); }
.editor-item-actions { justify-content: flex-start; }
.editor-input, .editor-fixed { margin-bottom: 16rpx; border-radius: 20rpx; min-height: 88rpx; }
.editor-btn { min-width: 132rpx; height: 70rpx; border-radius: 999rpx; font-weight: 800; }
.editor-btn.ghost { background: rgba(255,255,255,0.78); }
.editor-footer { padding-top: 8rpx; }
.bottom-bar-spacer {
  height: calc((var(--bottom-bar-rows, 1) * 78rpx) + ((var(--bottom-bar-rows, 1) - 1) * 12rpx) + 44rpx + constant(safe-area-inset-bottom));
  height: calc((var(--bottom-bar-rows, 1) * 78rpx) + ((var(--bottom-bar-rows, 1) - 1) * 12rpx) + 44rpx + env(safe-area-inset-bottom));
}
.bottom-bar { position: fixed; left: 0; right: 0; bottom: 0; background: rgba(248,250,252,.92); backdrop-filter: blur(18px); padding: 16rpx 20rpx calc(16rpx + constant(safe-area-inset-bottom)); padding: 16rpx 20rpx calc(16rpx + env(safe-area-inset-bottom)); display: grid; grid-template-columns: repeat(2, minmax(0,1fr)); gap: 12rpx; z-index: 40; box-shadow: 0 -10rpx 30rpx rgba(15,23,42,.06); }
.bottom-btn { width: 100%; border: none; height: 78rpx; border-radius: 18rpx; background: rgba(255,255,255,0.78); color: var(--text-title); font-size: 26rpx; font-weight: 700; &::after { display: none; } &.danger { color: #DC2626; } }
</style>
