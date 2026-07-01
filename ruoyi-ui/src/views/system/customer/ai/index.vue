<template>
  <div class="app-container customer-ai-page">
    <el-form ref="queryRef" :model="queryParams" :inline="true" v-show="showSearch" label-width="70px">
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="customerStatus">
        <el-select v-model="queryParams.customerStatus" placeholder="请选择状态" clearable>
          <el-option v-for="dict in customer_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="customerList">
      <el-table-column label="客户名称" align="center" prop="customerName" min-width="180" />
      <el-table-column label="联系人" align="center" prop="contactPerson" width="120" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" width="150" />
      <el-table-column label="状态" align="center" prop="customerStatus" width="100">
        <template #default="scope">
          <dict-tag :options="customer_status" :value="scope.row.customerStatus" />
        </template>
      </el-table-column>
      <el-table-column label="招商主管" align="center" prop="createByRealName" min-width="120">
        <template #default="scope">
          {{ scope.row.createByRealName || scope.row.createBy || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="140" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="openAiDialog(scope.row)">客户画像</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="aiDialogOpen" :title="dialogTitle" width="1180px" append-to-body class="ai-dialog" destroy-on-close>
      <div v-if="currentCustomer" class="customer-summary">
        <div class="customer-summary__main">
          <div class="customer-summary__eyebrow">老板视角 · 客户画像分析</div>
          <div class="customer-summary__title">{{ currentCustomer.customerName }}</div>
          <div class="customer-summary__meta">
            <span>联系人：{{ currentCustomer.contactPerson || '-' }}</span>
            <span>电话：{{ currentCustomer.contactPhone || '-' }}</span>
            <span>招商主管：{{ currentCustomer.createByRealName || currentCustomer.createBy || '-' }}</span>
            <span>状态：<dict-tag :options="customer_status" :value="currentCustomer.customerStatus" /></span>
          </div>
          <div v-if="portraitTags.length" class="customer-summary__tags">
            <el-tag v-for="tag in portraitTags" :key="tag" round effect="dark">{{ tag }}</el-tag>
          </div>
        </div>
        <div class="customer-summary__score">
          <div class="customer-summary__score-label">AI综合评分</div>
          <div class="customer-summary__score-value">{{ aiAnalysis?.aiScore ?? '-' }}</div>
          <div class="customer-summary__score-meta">
            <el-tag size="large" :type="getLevelTagType(aiAnalysis?.aiLevel)">{{ aiAnalysis?.aiLevel || '-' }}级</el-tag>
            <el-tag :type="getRiskTagType(aiAnalysis?.riskLevel)">{{ getRiskText(aiAnalysis?.riskLevel) }}风险</el-tag>
          </div>
        </div>
      </div>

      <div v-if="currentCustomer" class="portrait-kpis">
        <el-card v-for="item in portraitMetricCards" :key="item.label" shadow="hover" class="portrait-kpi-card">
          <div class="portrait-kpi-card__label">{{ item.label }}</div>
          <div class="portrait-kpi-card__value">{{ item.value }}</div>
        </el-card>
      </div>

      <el-tabs v-model="activeTab" class="portrait-tabs">
        <el-tab-pane label="画像总览" name="portrait">
          <div class="portrait-pane" v-loading="analysisLoading && !analysisProgress.visible">
            <div v-if="analysisProgress.visible" class="progress-card">
              <div class="progress-card__head">
                <div>
                  <div class="progress-card__title">客户画像分析进行中</div>
                  <div class="progress-card__desc">{{ analysisProgress.message || '系统正在生成客户画像结论...' }}</div>
                </div>
                <el-tag type="primary">{{ analysisProgress.percent }}%</el-tag>
              </div>
              <el-progress :percentage="analysisProgress.percent" />
            </div>

            <template v-if="aiAnalysis">
              <div class="portrait-grid">
                <el-card shadow="hover" class="portrait-card portrait-card--hero">
                  <template #header>
                    <div class="portrait-card__header">
                      <span>管理层判断</span>
                      <el-button type="primary" :loading="analysisBusy" @click="handleReAnalyze">{{ analysisBusy ? '分析中...' : '重新分析' }}</el-button>
                    </div>
                  </template>
                  <div class="portrait-hero-copy">{{ portraitSummaryText }}</div>
                  <div v-if="getLevelFactors().length" class="portrait-factor-list">
                    <div v-for="(factor, idx) in getLevelFactors().slice(0, 4)" :key="idx" class="portrait-factor-item">
                      <span>{{ factor.name }}</span>
                      <span :class="['factor-impact', factor.direction]">{{ factor.impact }}</span>
                    </div>
                  </div>
                </el-card>

                <el-card shadow="hover" class="portrait-card">
                  <template #header>基础画像</template>
                  <div class="portrait-profile">
                    <div v-for="item in customerPortraitItems" :key="item.label" class="portrait-profile__item">
                      <span class="portrait-profile__label">{{ item.label }}</span>
                      <span class="portrait-profile__value">{{ item.value }}</span>
                    </div>
                  </div>
                </el-card>

                <el-card shadow="hover" class="portrait-card">
                  <template #header>行动建议</template>
                  <div v-if="portraitSuggestionList.length" class="portrait-suggestion-list">
                    <div v-for="(item, idx) in portraitSuggestionList" :key="idx" class="portrait-suggestion-item">
                      <span class="portrait-suggestion-item__index">{{ idx + 1 }}</span>
                      <span>{{ item }}</span>
                    </div>
                  </div>
                  <el-empty v-else description="暂无AI建议" />
                </el-card>

                <el-card shadow="hover" class="portrait-card">
                  <template #header>
                    <div class="portrait-card__header">
                      <span>产业链位置</span>
                      <div>
                        <el-button link type="primary" @click="openChainDialog">编辑</el-button>
                        <el-button link type="danger" @click="deleteChain">清空</el-button>
                      </div>
                    </div>
                  </template>
                  <div v-if="chainItems.length" class="chain-flow chain-flow--portrait">
                    <div v-for="(node, idx) in chainItems" :key="node.key" class="chain-flow__item">
                      <div :class="['chain-flow__node', { active: node.isCurrent }]">
                        <span class="chain-flow__index">{{ idx + 1 }}</span>
                        <span>{{ node.text }}</span>
                        <el-tag v-if="node.isCurrent" size="small" type="success">当前客户</el-tag>
                      </div>
                      <div v-if="idx < chainItems.length - 1" class="chain-flow__arrow">→</div>
                    </div>
                  </div>
                  <el-empty v-else description="暂无产业链位置数据" />
                </el-card>

                <el-card shadow="hover" class="portrait-card">
                  <template #header>等级变化轨迹</template>
                  <div v-if="portraitLevelHistory.length" class="portrait-history">
                    <div v-for="item in portraitLevelHistory" :key="item.key" class="portrait-history__item">
                      <div class="portrait-history__main">
                        <el-tag :type="getLevelTagType(item.aiLevel)">{{ item.aiLevel }}级</el-tag>
                        <span>评分 {{ item.aiScore ?? '-' }}</span>
                        <span>{{ item.startDate }} 至 {{ item.endDate }}</span>
                      </div>
                      <div class="portrait-history__days">持续 {{ item.daysInLevel }} 天</div>
                    </div>
                  </div>
                  <el-empty v-else description="暂无等级历史" />
                </el-card>
              </div>
            </template>
            <el-empty v-else description="暂无客户画像分析数据" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="跟进洞察" name="follows">
          <div v-loading="followLoading">
            <el-empty v-if="followList.length === 0" description="暂无跟进记录" />
            <div v-else class="panel-list">
              <el-card v-for="item in followList" :key="item.id" shadow="hover" class="panel-card">
                <div class="record-head">
                  <div class="record-time">{{ formatTime(item.followTime || item.createTime) }}</div>
                  <div class="record-tags">
                    <el-tag size="small">{{ getFollowTypeText(item.followType) }}</el-tag>
                    <el-tag v-if="item.nextFollowTime" size="small" type="info">下次跟进：{{ formatTime(item.nextFollowTime) }}</el-tag>
                  </div>
                </div>
                <div class="record-content">{{ getFollowContent(item) }}</div>

                <template v-if="getFollowAnalysis(item.id)">
                  <el-divider content-position="left">AI跟进分析</el-divider>
                  <div class="metrics-grid">
                    <div class="metric-box"><span class="metric-label">评分</span><span class="metric-value">{{ getFollowAnalysis(item.id).score ?? '-' }}</span></div>
                    <div class="metric-box"><span class="metric-label">阶段</span><span class="metric-value">{{ getFollowAnalysis(item.id).stage || '-' }}</span></div>
                    <div class="metric-box"><span class="metric-label">情绪</span><span class="metric-value">{{ getFollowAnalysis(item.id).emotion || '-' }}</span></div>
                  </div>
                  <div v-if="getFollowAnalysis(item.id).key_info?.length" class="section-block">
                    <div class="section-title">关键信息</div>
                    <div class="chip-wrap"><el-tag v-for="(k, idx) in getFollowAnalysis(item.id).key_info" :key="idx" size="small">{{ k.label }}：{{ k.value }}</el-tag></div>
                  </div>
                  <div v-if="getFollowAnalysis(item.id).next_action" class="section-block">
                    <div class="section-title">下一步行动</div>
                    <div class="line-list">
                      <div>动作：{{ getFollowAnalysis(item.id).next_action.action || '-' }}</div>
                      <div>截止：{{ getFollowAnalysis(item.id).next_action.deadline || '-' }}</div>
                      <div>优先级：{{ getFollowPriorityText(getFollowAnalysis(item.id).next_action.priority) }}</div>
                    </div>
                  </div>
                  <div v-if="getFollowAnalysis(item.id).suggestion" class="section-block">
                    <div class="section-title">AI建议</div>
                    <div class="long-text">{{ getFollowAnalysis(item.id).suggestion }}</div>
                  </div>
                </template>
              </el-card>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="AI深度分析" name="analysis">
          <div v-loading="analysisLoading && !analysisProgress.visible">
            <div class="analysis-toolbar">
              <div class="analysis-source">
                <el-tag v-if="aiAnalysis?.fromLlm === true" type="success">大模型分析</el-tag>
                <el-tag v-else-if="aiAnalysis?.fromLlm === false" type="info">规则引擎</el-tag>
                <el-tag v-else type="warning">待分析</el-tag>
              </div>
              <el-button type="primary" :loading="analysisBusy" @click="handleReAnalyze">{{ analysisBusy ? '分析中...' : '重新分析' }}</el-button>
            </div>

            <div v-if="analysisProgress.visible" class="progress-card">
              <div class="progress-card__head">
                <div>
                  <div class="progress-card__title">AI等级分析进行中</div>
                  <div class="progress-card__hint">{{ analysisProgress.message }}</div>
                </div>
                <div class="progress-card__percent">{{ analysisProgress.percent }}%</div>
              </div>
              <el-progress :percentage="analysisProgress.percent" :show-text="false" :status="analysisProgress.status" />
              <div class="stage-track">
                <div v-for="(stage, idx) in ANALYSIS_PROGRESS_STAGES" :key="stage.key" class="stage-track__item" :class="{ active: getAnalysisStageIndex() >= idx + 1 }">
                  <span class="stage-track__dot"></span>
                  <span>{{ stage.label }}</span>
                </div>
              </div>
            </div>

            <el-empty v-if="!aiAnalysis && !analysisProgress.visible" description="暂无 AI 等级分析结果">
              <el-button type="primary" @click="handleReAnalyze">开始分析</el-button>
            </el-empty>

            <template v-if="aiAnalysis">
              <div class="analysis-grid">
                <el-card shadow="hover">
                  <template #header>综合评分</template>
                  <div class="score-panel">
                    <div class="score-panel__value">{{ aiAnalysis.aiScore ?? '-' }}</div>
                    <div class="score-panel__meta">
                      <el-tag size="large">{{ aiAnalysis.aiLevel || '-' }}级</el-tag>
                      <span v-if="currentLevelDays != null">当前等级已持续 {{ currentLevelDays }} 天</span>
                    </div>
                  </div>
                  <div v-if="getAiTags().length" class="chip-wrap"><el-tag v-for="(tag, idx) in getAiTags()" :key="idx" size="small">{{ tag }}</el-tag></div>
                </el-card>
                <el-card shadow="hover"><template #header>风险判断</template><div class="line-list"><div>风险等级：{{ getRiskText(aiAnalysis.riskLevel) }}</div><div>风险原因：{{ aiAnalysis.riskReason || '-' }}</div></div></el-card>
                <el-card shadow="hover"><template #header>AI建议</template><div class="long-text">{{ aiAnalysis.suggestion || '-' }}</div></el-card>
                <el-card v-if="getLevelFactors().length" shadow="hover"><template #header>等级变化因素</template><div class="line-list"><div v-for="(f, idx) in getLevelFactors()" :key="idx" class="factor-row"><span>{{ f.name }}</span><span :class="['factor-impact', f.direction]">{{ f.impact }}</span></div></div></el-card>
              </div>
              <div class="analysis-grid lower-grid">
                <el-card v-if="levelHistoryDisplay.length" shadow="hover">
                  <template #header>等级变化轨迹</template>
                  <el-table :data="levelHistoryDisplay" size="small">
                    <el-table-column label="等级" prop="aiLevel" width="80" />
                    <el-table-column label="评分" prop="aiScore" width="90" />
                    <el-table-column label="开始日期" prop="startDate" width="120" />
                    <el-table-column label="结束日期" prop="endDate" width="120" />
                    <el-table-column label="持续天数" prop="daysInLevel" width="120" />
                  </el-table>
                </el-card>
                <el-card shadow="hover">
                  <template #header><div class="chain-header"><span>产业链位置</span><div><el-button link type="primary" @click="openChainDialog">编辑</el-button><el-button link type="danger" @click="deleteChain">清空</el-button></div></div></template>
                  <div v-if="chainItems.length" class="chain-flow">
                    <div v-for="(node, idx) in chainItems" :key="node.key" class="chain-flow__item">
                      <div :class="['chain-flow__node', { active: node.isCurrent }]">
                        <span class="chain-flow__index">{{ idx + 1 }}</span>
                        <span>{{ node.text }}</span>
                        <el-tag v-if="node.isCurrent" size="small" type="success">当前客户</el-tag>
                      </div>
                      <div v-if="idx < chainItems.length - 1" class="chain-flow__arrow">→</div>
                    </div>
                  </div>
                  <el-empty v-else description="暂无产业链位置数据" />
                </el-card>
              </div>
            </template>
          </div>
        </el-tab-pane>

        <el-tab-pane label="通话洞察" name="calls">
          <div class="calls-toolbar">
            <el-select v-model="uploadAsrLanguage" class="asr-language-select" size="default" placeholder="识别语言">
              <el-option v-for="item in asrLanguageOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-upload :action="uploadUrl" :headers="uploadHeaders" :data="uploadData" :show-file-list="false" :on-success="handleUploadSuccess">
              <el-button type="primary">上传录音</el-button>
            </el-upload>
          </div>
          <div v-loading="callLoading">
            <el-empty v-if="callRecords.length === 0" description="暂无通话记录" />
            <div v-else class="panel-list">
              <el-card v-for="item in callRecords" :key="item.id" shadow="hover" class="panel-card">
                <div class="record-head">
                  <div><div class="record-time">{{ formatTime(item.createTime || item.callTime) }}</div><div class="record-sub">状态：{{ getStatusText(item.status) }}</div></div>
                  <div class="record-actions"><el-button link type="primary" :disabled="!canSync(item)" @click="handleSyncToFollow(item)">同步跟进</el-button><el-button link type="primary" @click="openEditDialog(item)">编辑内容</el-button><el-button link type="danger" @click="handleDeleteCall(item)">删除</el-button></div>
                </div>
                <el-progress v-if="item.status && item.status !== 'completed' && getCallProgressPercent(item) < 100" :percentage="getCallProgressPercent(item)" :status="getCallProgressStatus(item.status)" />
                <div class="record-content">{{ item.summary || item.transcriptText || '暂无通话摘要' }}</div>
                <template v-if="getCallAnalysis(item)">
                  <el-divider content-position="left">AI通话分析</el-divider>
                  <div class="metrics-grid">
                    <div class="metric-box"><span class="metric-label">评分</span><span class="metric-value">{{ getCallAnalysis(item).score ?? '-' }}</span></div>
                    <div class="metric-box"><span class="metric-label">阶段</span><span class="metric-value">{{ getCallAnalysis(item).stage || '-' }}</span></div>
                    <div class="metric-box"><span class="metric-label">情绪</span><span class="metric-value">{{ getCallAnalysis(item).emotion || '-' }}</span></div>
                  </div>
                  <div v-if="getCallAnalysis(item).key_info?.length" class="section-block"><div class="section-title">关键信息</div><div class="chip-wrap"><el-tag v-for="(k, idx) in getCallAnalysis(item).key_info" :key="idx" size="small">{{ k.label }}：{{ k.value }}</el-tag></div></div>
                  <div v-if="getCallAnalysis(item).next_action" class="section-block"><div class="section-title">下一步行动</div><div class="line-list"><div>动作：{{ getCallAnalysis(item).next_action.action || '-' }}</div><div>截止：{{ getCallAnalysis(item).next_action.deadline || '-' }}</div><div>优先级：{{ getCallPriorityText(getCallAnalysis(item).next_action.priority) }}</div></div></div>
                  <div v-if="getCallAnalysis(item).suggestion" class="section-block"><div class="section-title">AI建议</div><div class="long-text">{{ getCallAnalysis(item).suggestion }}</div></div>
                </template>
              </el-card>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <el-dialog v-model="chainDialogOpen" title="编辑产业链位置" width="760px" append-to-body>
      <div class="chain-editor-toolbar">
        <el-button size="small" @click="insertNodeBeforeCurrent">在当前客户前插入节点</el-button>
        <el-button size="small" @click="insertNodeAfterCurrent">在当前客户后插入节点</el-button>
        <el-button size="small" @click="appendNode">追加末端节点</el-button>
      </div>
      <div class="chain-editor-list">
        <div v-for="(node, idx) in chainNodes" :key="node.key" class="chain-editor-row">
          <el-tag v-if="node.isCurrent" type="success">当前客户</el-tag>
          <el-input v-model="node.text" :disabled="node.isCurrent" placeholder="请输入节点名称" />
          <el-button size="small" :disabled="!canMoveNode(idx, -1)" @click="moveNode(idx, -1)">上移</el-button>
          <el-button size="small" :disabled="!canMoveNode(idx, 1)" @click="moveNode(idx, 1)">下移</el-button>
          <el-button size="small" type="danger" :disabled="node.isCurrent" @click="removeNode(idx)">删除</el-button>
        </div>
      </div>
      <template #footer><el-button @click="chainDialogOpen = false">取消</el-button><el-button type="primary" :loading="chainSaving" @click="saveChain">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="editDialogOpen" title="编辑通话内容" width="620px" append-to-body>
      <el-input v-model="editContent" type="textarea" :rows="6" placeholder="请输入通话录音内容" />
      <template #footer><el-button @click="editDialogOpen = false">取消</el-button><el-button type="primary" :loading="editSaving" @click="saveEdit">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="syncPreviewDialogOpen" title="同步跟进预览" width="700px" append-to-body>
      <div class="sync-preview">
        <el-alert type="warning" show-icon :closable="false" title="确认后才会把该通话内容写入正式跟进记录，请先核对内容。" />
        <template v-if="syncPreviewRecord">
          <div class="draft-source">来源通话：{{ formatTime(syncPreviewRecord.createTime) }} ｜ 状态：{{ getStatusText(syncPreviewRecord.status) }}</div>
          <div class="section-block"><div class="section-title">将同步的跟进内容</div><div class="long-text draft-content">{{ getSyncPreviewContent(syncPreviewRecord) }}</div></div>
          <div v-if="getCallAnalysis(syncPreviewRecord)?.suggestion" class="section-block"><div class="section-title">AI建议</div><div class="long-text">{{ getCallAnalysis(syncPreviewRecord).suggestion }}</div></div>
        </template>
      </div>
      <template #footer>
        <el-button @click="syncPreviewDialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="syncPreviewLoading" @click="confirmSyncToFollow">确认同步为跟进</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, onMounted, onUnmounted, reactive, ref, toRefs, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getToken } from '@/utils/auth'
import { getCustomer, listCustomer } from '@/api/system/customer'
import { listCustomerFollow } from '@/api/system/follow'
import { getCustomerAiAnalysis, getCustomerAiProgress, getFollowAiList, getLevelHistory, reAnalyzeCustomer } from '@/api/system/customerAi'
import { getCustomerIndustryChain, saveCustomerIndustryChain } from '@/api/system/customerIndustryChain'
import { delAudioAnalysis, listAudioAnalysis, syncToFollow, updateAudioContent } from '@/api/system/audioAnalysis'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()
const { customer_status } = proxy.useDict('customer_status')
const showSearch = ref(true)
const loading = ref(false)
const total = ref(0)
const customerList = ref([])
const data = reactive({ queryParams: { pageNum: 1, pageSize: 10, customerName: null, customerStatus: null } })
const { queryParams } = toRefs(data)
const dialogTitle = ref('客户画像分析')
const aiDialogOpen = ref(false)
const activeTab = ref('portrait')
const currentCustomer = ref(null)
const followList = ref([])
const followAiMap = ref({})
const followLoading = ref(false)
const aiAnalysis = ref(null)
const analysisLoading = ref(false)
const analyzing = ref(false)
const levelHistory = ref([])
const industryChain = ref({})
const chainDialogOpen = ref(false)
const chainSaving = ref(false)
const chainNodes = ref([])
let chainNodeSeq = 0
const callRecords = ref([])
const callLoading = ref(false)
const CALL_POLL_INTERVAL = 4000
let callPollTimer = null
const editDialogOpen = ref(false)
const editContent = ref('')
const editRecordId = ref(null)
const editSaving = ref(false)
const syncPreviewDialogOpen = ref(false)
const syncPreviewLoading = ref(false)
const syncPreviewRecord = ref(null)
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + '/system/audioAnalysis/upload')
const uploadHeaders = ref({ Authorization: 'Bearer ' + getToken() })
const uploadAsrLanguage = ref('mandarin')
const asrLanguageOptions = [
  { label: '普通话/中文', value: 'mandarin' },
  { label: '方言/口音中文', value: 'dialect' },
  { label: '粤语', value: 'cantonese' },
  { label: '英语', value: 'english' }
]
const uploadData = computed(() => ({ customerId: currentCustomer.value?.id, asrLanguage: uploadAsrLanguage.value }))
const ANALYSIS_PROGRESS_STAGES = [
  { key: 'profile', label: '档案装载', cap: 24, message: '正在整理客户档案、基础画像与历史资料...' },
  { key: 'follow', label: '记录整理', cap: 48, message: '正在汇总跟进记录、通话摘要与关键线索...' },
  { key: 'llm', label: '模型推理', cap: 78, message: '正在调用大模型进行综合判断与等级推理...' },
  { key: 'result', label: '结论生成', cap: 92, message: '正在生成风险结论、等级建议与下一步动作...' }
]
const analysisProgress = reactive({ visible: false, percent: 0, message: '', status: '' })
let analysisProgressPollTimer = null
let analysisProgressHideTimer = null
const analysisBusy = computed(() => analysisLoading.value || analyzing.value || analysisProgress.visible)
const followTypeMap = { 0: '电话', 1: '微信', 2: '拜访', CALL: '电话', WECHAT: '微信', VISIT: '拜访' }
const levelHistoryDisplay = computed(() => {
  const list = (levelHistory.value || []).filter(item => item && item.analyzedAt)
  if (list.length === 0) return []
  const sorted = list.slice().sort((a, b) => new Date(a.analyzedAt) - new Date(b.analyzedAt))
  const segments = []
  sorted.forEach(item => {
    const dateOnly = toDateOnly(item.analyzedAt)
    const last = segments[segments.length - 1]
    if (!last || last.aiLevel !== item.aiLevel) {
      segments.push({ aiLevel: item.aiLevel, aiScore: item.aiScore, startDate: dateOnly, endDate: dateOnly, key: `${item.aiLevel}-${dateOnly}-${segments.length}` })
      return
    }
    last.endDate = dateOnly
    last.aiScore = item.aiScore
  })
  segments.forEach(seg => { seg.daysInLevel = calcDays(seg.startDate, seg.endDate) })
  return segments.reverse()
})
const chainItems = computed(() => getDisplayChainItems())
const portraitTags = computed(() => {
  const tags = [
    currentCustomer.value?.intention,
    currentCustomer.value?.industryType,
    aiAnalysis.value?.aiLevel ? `${aiAnalysis.value.aiLevel}级客户` : '',
    aiAnalysis.value?.riskLevel ? `${getRiskText(aiAnalysis.value.riskLevel)}风险` : '',
    ...getAiTags()
  ]
  return [...new Set(tags.filter(Boolean))].slice(0, 8)
})
const portraitMetricCards = computed(() => ([
  { label: 'AI等级', value: aiAnalysis.value?.aiLevel ? `${aiAnalysis.value.aiLevel}级` : '-', accent: getLevelTagType(aiAnalysis.value?.aiLevel) },
  { label: '风险等级', value: getRiskText(aiAnalysis.value?.riskLevel), accent: getRiskTagType(aiAnalysis.value?.riskLevel) },
  { label: '当前等级天数', value: currentLevelDays.value != null ? `${currentLevelDays.value}天` : '-', accent: 'primary' },
  { label: '跟进记录', value: `${followList.value.length || 0}`, accent: 'success' },
  { label: '通话记录', value: `${callRecords.value.length || 0}`, accent: 'warning' },
  { label: '最近分析', value: formatShortTime(aiAnalysis.value?.analyzedAt), accent: 'info' }
]))
const customerPortraitItems = computed(() => ([
  { label: '联系人', value: currentCustomer.value?.contactPerson || '-' },
  { label: '联系电话', value: currentCustomer.value?.contactPhone || '-' },
  { label: '客户状态', value: getCustomerStatusLabel(currentCustomer.value?.customerStatus) },
  { label: '意向等级', value: currentCustomer.value?.intention || '-' },
  { label: '所属区域', value: currentCustomer.value?.region || '-' },
  { label: '行业类型', value: currentCustomer.value?.industryType || '-' },
  { label: '主营产品', value: currentCustomer.value?.mainProducts || '-' },
  { label: '招商主管', value: currentCustomer.value?.createByRealName || currentCustomer.value?.createBy || '-' }
]))
const portraitSuggestionList = computed(() => splitSuggestionText(aiAnalysis.value?.suggestion))
const portraitSummaryText = computed(() => {
  if (!aiAnalysis.value) return '系统正在汇总客户基础资料、历史跟进和通话洞察，建议先查看跟进与通话记录补齐证据。'
  const levelText = aiAnalysis.value.aiLevel ? `${aiAnalysis.value.aiLevel}级` : '待判定'
  const riskText = getRiskText(aiAnalysis.value.riskLevel)
  const dayText = currentLevelDays.value != null ? `已连续保持 ${currentLevelDays.value} 天` : '持续时间待补充'
  return `当前客户处于 ${levelText}，风险等级为${riskText}，${dayText}。建议优先结合下方画像建议和产业链位置判断推进节奏。`
})
const currentLevelDays = computed(() => {
  const latest = levelHistoryDisplay.value[0]
  if (latest && latest.aiLevel === aiAnalysis.value?.aiLevel && latest.daysInLevel != null) {
    return latest.daysInLevel
  }
  return aiAnalysis.value?.currentLevelDays ?? null
})
const portraitLevelHistory = computed(() => levelHistoryDisplay.value.slice(0, 6))
watch(activeTab, value => {
  if (!aiDialogOpen.value || !currentCustomer.value?.id) return
  if (value === 'follows' && followList.value.length === 0) loadFollowData()
  if (['portrait', 'analysis'].includes(value)) {
    if (!aiAnalysis.value) loadAiAnalysis({ trackProgress: true })
    loadLevelHistoryData()
    loadIndustryChain()
  }
  if (value === 'calls' && callRecords.value.length === 0) loadCallRecords()
})
watch(aiDialogOpen, value => {
  if (!value) {
    stopAnalysisProgress({ reset: true })
    stopCallPolling()
    clearRouteCustomerId()
  }
})
watch(() => route.query.customerId, value => {
  if (!value) return
  openAiById(value)
}, { immediate: true })
onMounted(() => { getList() })
onUnmounted(() => {
  stopAnalysisProgress({ reset: true })
  stopCallPolling()
})
function getList() {
  loading.value = true
  return listCustomer(queryParams.value).then(response => {
    customerList.value = response.rows || []
    total.value = response.total || 0
  }).finally(() => { loading.value = false })
}
function handleQuery() { queryParams.value.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }
function openAiDialog(row) {
  currentCustomer.value = row
  dialogTitle.value = `${row.customerName || '客户'} - 客户画像`
  activeTab.value = 'portrait'
  aiDialogOpen.value = true
  followList.value = []
  followAiMap.value = {}
  aiAnalysis.value = null
  levelHistory.value = []
  callRecords.value = []
  loadFollowData()
  loadAiAnalysis({ trackProgress: true })
  loadLevelHistoryData()
  loadIndustryChain()
  loadCallRecords()
}
function openAiById(customerId) {
  const normalizedId = String(customerId || '').trim()
  if (!normalizedId) return Promise.resolve()
  if (aiDialogOpen.value && String(currentCustomer.value?.id || '') === normalizedId) return Promise.resolve()
  const matched = customerList.value.find(item => String(item.id) === normalizedId)
  if (matched) {
    openAiDialog(matched)
    return Promise.resolve()
  }
  return getCustomer(normalizedId).then(response => {
    if (response?.data) openAiDialog(response.data)
  }).catch(() => {})
}
function clearRouteCustomerId() {
  if (!route.query.customerId) return
  const nextQuery = { ...route.query }
  delete nextQuery.customerId
  router.replace({ path: route.path, query: nextQuery }).catch(() => {})
}
function loadFollowData() {
  if (!currentCustomer.value?.id) return Promise.resolve()
  followLoading.value = true
  return Promise.all([listCustomerFollow(currentCustomer.value.id), getFollowAiList(currentCustomer.value.id)]).then(([followRes, aiRes]) => {
    followList.value = followRes.rows || followRes.data || []
    const map = {}
    ;(aiRes.data || []).forEach(item => { map[item.followId] = item })
    followAiMap.value = map
  }).finally(() => { followLoading.value = false })
}
function loadAiAnalysis(options = {}) {
  if (!currentCustomer.value?.id) return Promise.resolve()
  const trackProgress = options.trackProgress === true
  if (trackProgress) { startAnalysisProgress(); startAnalysisProgressPolling() }
  analysisLoading.value = true
  return getCustomerAiAnalysis(currentCustomer.value.id).then(res => {
    if (res.code === 200) {
      aiAnalysis.value = res.data
      if (trackProgress) completeAnalysisProgress(buildAnalysisCompleteMessage(res.data, false))
    } else if (trackProgress) {
      failAnalysisProgress(res.msg || 'AI等级分析加载失败，请稍后重试')
    }
  }).catch(() => {
    if (trackProgress) failAnalysisProgress('AI等级分析加载失败，请稍后重试')
  }).finally(() => { analysisLoading.value = false })
}
function handleReAnalyze() {
  if (!currentCustomer.value?.id || analyzing.value) return
  analyzing.value = true
  startAnalysisProgress()
  startAnalysisProgressPolling()
  reAnalyzeCustomer(currentCustomer.value.id).then(res => {
    if (res.code === 200) {
      aiAnalysis.value = res.data
      completeAnalysisProgress(buildAnalysisCompleteMessage(res.data, true))
      loadLevelHistoryData()
    } else {
      failAnalysisProgress(res.msg || 'AI等级分析失败，请稍后重试')
    }
  }).catch(() => {
    failAnalysisProgress('AI等级分析失败，请稍后重试')
  }).finally(() => { analyzing.value = false })
}
function loadLevelHistoryData() {
  if (!currentCustomer.value?.id) return Promise.resolve()
  return getLevelHistory(currentCustomer.value.id).then(res => { levelHistory.value = res.data || [] })
}
function loadIndustryChain() {
  if (!currentCustomer.value?.id) return Promise.resolve()
  return getCustomerIndustryChain(currentCustomer.value.id).then(res => { industryChain.value = normalizeIndustryChainData(res.data || {}) })
}
function loadCallRecords(silent = false) {
  if (!currentCustomer.value?.id) return Promise.resolve()
  if (!silent) callLoading.value = true
  return listAudioAnalysis({ customerId: currentCustomer.value.id }).then(res => {
    callRecords.value = res.rows || []
    if (hasPendingCalls(callRecords.value)) ensureCallPolling()
    else stopCallPolling()
  }).finally(() => { if (!silent) callLoading.value = false })
}
function hasPendingCalls(list) {
  return (list || []).some(item => ['pending', 'converting', 'recognizing', 'analyzing'].includes(item.status))
}
function ensureCallPolling() {
  if (callPollTimer || !aiDialogOpen.value || activeTab.value !== 'calls') return
  callPollTimer = setInterval(() => {
    if (!aiDialogOpen.value || activeTab.value !== 'calls') { stopCallPolling(); return }
    if (!hasPendingCalls(callRecords.value)) { stopCallPolling(); return }
    loadCallRecords(true)
  }, CALL_POLL_INTERVAL)
}
function stopCallPolling() {
  if (callPollTimer) { clearInterval(callPollTimer); callPollTimer = null }
}
function handleUploadSuccess() { proxy.$modal.msgSuccess('上传成功，AI 已开始分析'); loadCallRecords() }
function handleDeleteCall(item) {
  proxy.$modal.confirm('确认删除这条通话记录吗？').then(() => delAudioAnalysis(item.id)).then(() => {
    proxy.$modal.msgSuccess('删除成功')
    loadCallRecords()
  })
}
function handleSyncToFollow(item) {
  syncPreviewRecord.value = item
  syncPreviewDialogOpen.value = true
}
function confirmSyncToFollow() {
  if (!syncPreviewRecord.value?.id || syncPreviewLoading.value) return
  syncPreviewLoading.value = true
  syncToFollow(syncPreviewRecord.value.id).then(() => {
    proxy.$modal.msgSuccess('同步成功')
    syncPreviewDialogOpen.value = false
    loadCallRecords()
    loadFollowData()
  }).finally(() => { syncPreviewLoading.value = false })
}
function openEditDialog(item) {
  editRecordId.value = item.id
  editContent.value = item.summary || item.transcriptText || ''
  editDialogOpen.value = true
}
function saveEdit() {
  if (!editRecordId.value || !editContent.value.trim()) {
    proxy.$modal.msgWarning('请输入通话录音内容')
    return
  }
  editSaving.value = true
  updateAudioContent(editRecordId.value, editContent.value.trim()).then(res => {
    if (res.code === 200) {
      proxy.$modal.msgSuccess('保存成功，AI 已重新分析')
      editDialogOpen.value = false
      loadCallRecords()
    }
  }).finally(() => { editSaving.value = false })
}
function resetAnalysisProgress() {
  analysisProgress.visible = false
  analysisProgress.percent = 0
  analysisProgress.message = ''
  analysisProgress.status = ''
}
function getAnalysisStageIndex() {
  const percent = Number(analysisProgress.percent || 0)
  if (percent >= 100) return ANALYSIS_PROGRESS_STAGES.length
  const index = ANALYSIS_PROGRESS_STAGES.findIndex(stage => percent <= stage.cap)
  return index === -1 ? ANALYSIS_PROGRESS_STAGES.length : index + 1
}
function syncAnalysisProgressMessage() {
  const stageIndex = Math.max(0, getAnalysisStageIndex() - 1)
  const stage = ANALYSIS_PROGRESS_STAGES[Math.min(stageIndex, ANALYSIS_PROGRESS_STAGES.length - 1)]
  analysisProgress.message = stage?.message || 'AI 正在生成分析结论...'
}
function clearAnalysisProgressTimers() {
  if (analysisProgressPollTimer) { clearInterval(analysisProgressPollTimer); analysisProgressPollTimer = null }
  if (analysisProgressHideTimer) { clearTimeout(analysisProgressHideTimer); analysisProgressHideTimer = null }
}
function stopAnalysisProgress({ reset = false } = {}) { clearAnalysisProgressTimers(); if (reset) resetAnalysisProgress() }
function startAnalysisProgress() { resetAnalysisProgress(); analysisProgress.visible = true; analysisProgress.percent = 6; analysisProgress.status = ''; syncAnalysisProgressMessage() }
function buildAnalysisCompleteMessage(data, updated = false) {
  const actionText = updated ? '已更新' : '已完成'
  const engineText = data?.fromLlm === true ? '（大模型）' : data?.fromLlm === false ? '（规则引擎）' : ''
  return `AI等级分析${actionText}${engineText}`
}
function completeAnalysisProgress(message) {
  clearAnalysisProgressTimers()
  analysisProgress.visible = true
  analysisProgress.percent = 100
  analysisProgress.message = message || 'AI等级分析已完成'
  analysisProgress.status = 'success'
  analysisProgressHideTimer = setTimeout(() => resetAnalysisProgress(), 1200)
}
function failAnalysisProgress(message) {
  clearAnalysisProgressTimers()
  analysisProgress.visible = true
  analysisProgress.percent = Math.max(Number(analysisProgress.percent || 0), 100)
  analysisProgress.message = message || 'AI等级分析失败，请稍后重试'
  analysisProgress.status = 'exception'
  analysisProgressHideTimer = setTimeout(() => resetAnalysisProgress(), 1800)
}
function applyAnalysisProgress(progress) {
  if (!progress) return
  analysisProgress.visible = true
  const nextPercent = Number(progress.progress || 0)
  if (!Number.isNaN(nextPercent)) analysisProgress.percent = Math.max(Number(analysisProgress.percent || 0), Math.min(100, nextPercent))
  analysisProgress.message = progress.message || analysisProgress.message
  if (!analysisProgress.message) syncAnalysisProgressMessage()
  if (progress.status === 'completed') { analysisProgress.status = 'success'; analysisProgress.percent = 100 }
  else if (progress.status === 'failed') { analysisProgress.status = 'exception'; analysisProgress.percent = Math.max(Number(analysisProgress.percent || 0), 100) }
  else analysisProgress.status = ''
}
function startAnalysisProgressPolling() {
  if (!currentCustomer.value?.id) return
  if (analysisProgressPollTimer) clearInterval(analysisProgressPollTimer)
  fetchAnalysisProgress()
  analysisProgressPollTimer = setInterval(fetchAnalysisProgress, 800)
}
function fetchAnalysisProgress() {
  if (!currentCustomer.value?.id) return
  getCustomerAiProgress(currentCustomer.value.id).then(res => {
    if (res.code === 200 && res.data) {
      applyAnalysisProgress(res.data)
      if (['completed', 'failed'].includes(res.data.status) && analysisProgressPollTimer) {
        clearInterval(analysisProgressPollTimer)
        analysisProgressPollTimer = null
      }
    }
  }).catch(() => {})
}
function parseJsonArray(value) {
  if (!value) return []
  if (Array.isArray(value)) return value
  if (typeof value === 'string') {
    try { const parsed = JSON.parse(value); return Array.isArray(parsed) ? parsed : [] } catch (error) { return [] }
  }
  return []
}
function parseJsonObject(value) {
  if (!value) return null
  if (typeof value === 'object') return value
  if (typeof value === 'string') {
    try { const parsed = JSON.parse(value); return parsed && typeof parsed === 'object' ? parsed : null } catch (error) { return null }
  }
  return null
}
function getFollowContent(item) { return item.customerSituation || item.followContent || '-' }
function getFollowTypeText(type) { return followTypeMap[type] || type || '-' }
function getFollowAnalysis(followId) {
  const raw = followAiMap.value[followId] || followAiMap.value[String(followId)]
  if (!raw) return null
  return { ...raw, key_info: parseJsonArray(raw.key_info ?? raw.keyInfo), next_action: parseJsonObject(raw.next_action ?? raw.nextAction) }
}
function getCallAnalysis(item) {
  if (!item) return null
  const raw = item.aiAnalysis ? parseJsonObject(item.aiAnalysis) : item.analysisResult ? parseJsonObject(item.analysisResult) : null
  if (!raw) return null
  return { ...raw, key_info: parseJsonArray(raw.key_info ?? raw.keyInfo), next_action: parseJsonObject(raw.next_action ?? raw.nextAction) }
}
function getAiTags() { return parseJsonArray(aiAnalysis.value?.tags) }
function getLevelFactors() { return parseJsonArray(aiAnalysis.value?.levelFactors) }
function getRiskText(level) { if (level === 'high') return '高'; if (level === 'medium') return '中'; if (level === 'low') return '低'; return '-' }
function getRiskTagType(level) { if (level === 'high') return 'danger'; if (level === 'medium') return 'warning'; if (level === 'low') return 'success'; return 'info' }
function getLevelTagType(level) { if (level === 'A') return 'success'; if (level === 'B') return 'primary'; if (level === 'C') return 'warning'; if (level === 'D') return 'danger'; return 'info' }
function getCustomerStatusLabel(value) {
  const matched = (customer_status.value || []).find(item => String(item.value) === String(value))
  return matched?.label || '-'
}
function splitSuggestionText(text) {
  if (!text) return []
  return String(text)
    .split(/[\n；;。]/)
    .map(item => item.trim())
    .filter(Boolean)
    .slice(0, 6)
}
function getStatusText(status) { const map = { pending: '排队中', converting: '音频转换中', recognizing: '语音识别中', analyzing: 'AI分析中', completed: '已完成', failed: '分析失败' }; return map[status] || '未知状态' }
function getCallProgressPercent(item) { const percent = Number(item?.progress ?? 0); if (Number.isNaN(percent)) return 0; return Math.max(0, Math.min(100, Math.round(percent))) }
function getCallProgressStatus(status) { if (status === 'completed') return 'success'; if (status === 'failed') return 'exception'; return '' }
function getFollowPriorityText(priority) { if (priority === 'high') return '高'; if (priority === 'medium') return '中'; if (priority === 'low') return '低'; return '-' }
function getCallPriorityText(priority) { return getFollowPriorityText(priority) }
function canSync(item) { const hasContent = !!(item.summary || item.transcriptText); const synced = item.syncedToFollow === true || item.syncedToFollow === 1; return hasContent && !synced }
function getSyncPreviewContent(item) { return item?.summary || item?.transcriptText || '暂无可同步内容' }
function formatTime(value) { if (!value) return '-'; return proxy.parseTime(value, '{y}-{m}-{d} {h}:{i}') }
function formatShortTime(value) { if (!value) return '-'; return proxy.parseTime(value, '{y}-{m}-{d}') }
function toDateOnly(value) { if (!value) return ''; if (typeof value === 'string') return value.slice(0, 10); return proxy.parseTime(value, '{y}-{m}-{d}') }
function calcDays(startDate, endDate) { if (!startDate || !endDate) return 0; const start = new Date(`${startDate}T00:00:00`); const end = new Date(`${endDate}T00:00:00`); const diff = Math.floor((end - start) / 86400000); return diff + 1 }
function getCurrentName() { return String(currentCustomer.value?.customerName || '').trim() }
function sanitizeChainNodeText(value) {
  return String(value || '')
    .replace(/^[-—–→>、,，;；\s]+/, '')
    .replace(/[-—–→>、,，;；\s]+$/, '')
    .replace(/\s+/g, ' ')
    .trim()
}
function normalizeChainText(value) {
  return String(value || '')
    .replace(/&amp;gt;/gi, '>')
    .replace(/&gt;/gi, '>')
    .replace(/&amp;#62;/gi, '>')
    .replace(/&#62;/gi, '>')
    .replace(/[‐‑‒–—]/g, '-')
    .replace(/\s*-\s*>\s*/g, ' -> ')
    .replace(/\s*→\s*/g, ' -> ')
    .replace(/\s+/g, ' ')
    .trim()
}
function parseChainTexts(chainText) {
  const value = normalizeChainText(chainText)
  if (!value) return []
  return value
    .split(/->|>/)
    .map(item => sanitizeChainNodeText(item))
    .filter(Boolean)
}
function normalizeChainTexts(texts, ensureCurrent = true) {
  const currentName = getCurrentName()
  const normalized = []
  const seen = new Set()
  ;(texts || []).forEach(text => {
    parseChainTexts(text).forEach(item => {
      if (!item || seen.has(item)) return
      seen.add(item)
      normalized.push(item)
    })
  })
  if (ensureCurrent && currentName && !seen.has(currentName)) {
    normalized.splice(normalized.length >= 1 ? 1 : 0, 0, currentName)
  }
  return normalized
}
function getFallbackChainTexts() {
  return normalizeChainTexts([industryChain.value?.upstreamNode, getCurrentName(), industryChain.value?.downstreamNode])
}
function getChainSourceTexts() {
  const parsed = normalizeChainTexts([industryChain.value?.chainText])
  return parsed.length ? parsed : getFallbackChainTexts()
}
function normalizeIndustryChainData(raw) {
  const sourceTexts = normalizeChainTexts([raw?.chainText])
  const texts = sourceTexts.length ? sourceTexts : normalizeChainTexts([raw?.upstreamNode, getCurrentName(), raw?.downstreamNode])
  const currentName = getCurrentName()
  const currentIndex = currentName ? texts.indexOf(currentName) : -1
  return {
    ...(raw || {}),
    chainText: texts.join(' -> '),
    upstreamNode: currentIndex > 0 ? texts[currentIndex - 1] : sanitizeChainNodeText(raw?.upstreamNode),
    downstreamNode: currentIndex >= 0 && currentIndex < texts.length - 1 ? texts[currentIndex + 1] : sanitizeChainNodeText(raw?.downstreamNode)
  }
}
function buildChainNodes() {
  const texts = getChainSourceTexts()
  const currentName = getCurrentName()
  if (texts.length === 0) {
    const fallbackName = currentName || '当前客户'
    return [{ key: `node-${++chainNodeSeq}`, text: fallbackName, isCurrent: true, position: 'current' }]
  }
  let marked = false
  return texts.map((text, index) => {
    const isCurrent = Boolean(currentName) && !marked && text === currentName
    if (isCurrent) marked = true
    let position = 'associated'
    if (isCurrent) position = 'current'
    else if (index === 0) position = 'upstream'
    else if (index === texts.length - 1) position = 'downstream'
    return { key: `node-${++chainNodeSeq}`, text, isCurrent, position }
  })
}
function getDisplayChainItems() {
  return buildChainNodes().map((item, index) => ({ ...item, key: `${index}-${item.text}-${item.position}` }))
}
function findCurrentIndex(nodes) { return nodes.findIndex(node => node.isCurrent) }
function openChainDialog() { chainNodes.value = buildChainNodes(); chainDialogOpen.value = true }
function insertNodeBeforeCurrent() { const idx = findCurrentIndex(chainNodes.value); chainNodes.value.splice(idx < 0 ? 0 : idx, 0, { key: `node-${++chainNodeSeq}`, text: '', isCurrent: false, position: 'associated' }) }
function insertNodeAfterCurrent() { const idx = findCurrentIndex(chainNodes.value); const insertAt = idx >= 0 ? idx + 1 : chainNodes.value.length; chainNodes.value.splice(insertAt, 0, { key: `node-${++chainNodeSeq}`, text: '', isCurrent: false }) }
function appendNode() { chainNodes.value.push({ key: `node-${++chainNodeSeq}`, text: '', isCurrent: false, position: 'downstream' }) }
function removeNode(index) { const node = chainNodes.value[index]; if (!node || node.isCurrent) return; chainNodes.value.splice(index, 1) }
function canMoveNode(index, direction) { const target = index + direction; if (index < 0 || target < 0 || target >= chainNodes.value.length) return false; if (chainNodes.value[index]?.isCurrent || chainNodes.value[target]?.isCurrent) return false; return true }
function moveNode(index, direction) { if (!canMoveNode(index, direction)) return; const list = chainNodes.value; const target = index + direction; const [item] = list.splice(index, 1); list.splice(target, 0, item) }
function buildChainPayloadFromNodes(nodes) {
  const texts = normalizeChainTexts(nodes.map(node => node.isCurrent ? getCurrentName() : node.text))
  const currentName = getCurrentName()
  const idx = texts.findIndex(text => text === currentName)
  return {
    customerId: currentCustomer.value?.id,
    chainText: texts.join(' -> '),
    upstreamNode: idx > 0 ? texts[idx - 1] : '',
    downstreamNode: idx >= 0 && idx < texts.length - 1 ? texts[idx + 1] : ''
  }
}
function buildEmptyChainPayload() { return { customerId: currentCustomer.value?.id, chainText: '', upstreamNode: '', downstreamNode: '' } }
function saveChain() { if (!currentCustomer.value?.id || chainSaving.value) return; chainSaving.value = true; saveCustomerIndustryChain(buildChainPayloadFromNodes(chainNodes.value)).then(res => { if (res.code === 200) { proxy.$modal.msgSuccess('保存成功'); chainDialogOpen.value = false; loadIndustryChain() } }).finally(() => { chainSaving.value = false }) }
function deleteChain() { if (!currentCustomer.value?.id) return; proxy.$modal.confirm('确认清空当前客户的产业链位置吗？').then(() => saveCustomerIndustryChain(buildEmptyChainPayload())).then(() => { proxy.$modal.msgSuccess('删除成功'); loadIndustryChain() }) }
</script>
<style scoped>
.customer-ai-page {
  padding-bottom: 24px;
}

.customer-summary {
  margin-bottom: 16px;
  padding: 24px;
  border-radius: 20px;
  background: linear-gradient(135deg, #111827 0%, #1d4ed8 45%, #3b82f6 100%);
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: 0 20px 40px rgba(37, 99, 235, 0.18);
  display: grid;
  grid-template-columns: minmax(0, 1fr) 220px;
  gap: 20px;
  color: #fff;
}

.customer-summary__main {
  min-width: 0;
}

.customer-summary__eyebrow {
  font-size: 13px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.72);
}

.customer-summary__title {
  margin-top: 10px;
  font-size: 28px;
  font-weight: 700;
  color: #fff;
}

.customer-summary__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 12px;
  color: rgba(255, 255, 255, 0.82);
}

.customer-summary__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.customer-summary__score {
  padding: 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(12px);
  display: grid;
  align-content: center;
  gap: 10px;
}

.customer-summary__score-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
}

.customer-summary__score-value {
  font-size: 56px;
  line-height: 1;
  font-weight: 800;
}

.customer-summary__score-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.portrait-kpis {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.portrait-kpi-card {
  border-radius: 16px;
}

.portrait-kpi-card__label {
  font-size: 13px;
  color: #6b7280;
}

.portrait-kpi-card__value {
  margin-top: 10px;
  font-size: 24px;
  font-weight: 700;
  color: #111827;
}

.portrait-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.portrait-pane,
.panel-list,
.analysis-grid {
  display: grid;
  gap: 16px;
}

.portrait-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.portrait-card {
  border-radius: 18px;
}

.portrait-card--hero {
  background: linear-gradient(135deg, #eff6ff 0%, #f5f3ff 100%);
}

.portrait-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.portrait-hero-copy {
  color: #1f2937;
  line-height: 1.9;
}

.portrait-factor-list,
.portrait-profile,
.portrait-suggestion-list,
.portrait-history {
  display: grid;
  gap: 12px;
}

.portrait-factor-item,
.portrait-history__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #f8fafc;
}

.portrait-profile {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.portrait-profile__item {
  padding: 12px 14px;
  border-radius: 14px;
  background: #f8fafc;
  display: grid;
  gap: 8px;
}

.portrait-profile__label {
  font-size: 13px;
  color: #6b7280;
}

.portrait-profile__value {
  color: #111827;
  font-weight: 600;
  word-break: break-word;
}

.portrait-suggestion-item {
  display: grid;
  grid-template-columns: 26px 1fr;
  gap: 12px;
  align-items: flex-start;
  padding: 12px 14px;
  border-radius: 14px;
  background: #f8fafc;
  color: #1f2937;
  line-height: 1.8;
}

.portrait-suggestion-item__index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: 999px;
  background: #2563eb;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
}

.portrait-history__main {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.portrait-history__days {
  color: #6b7280;
}

.analysis-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.lower-grid {
  margin-top: 16px;
}

.record-head,
.analysis-toolbar,
.chain-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.record-tags,
.record-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.record-time {
  font-weight: 600;
  color: #111827;
}

.record-sub {
  margin-top: 4px;
  color: #6b7280;
  font-size: 13px;
}

.record-content,
.long-text {
  margin-top: 12px;
  color: #1f2937;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.metric-box {
  padding: 12px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
}

.metric-label {
  display: block;
  font-size: 12px;
  color: #6b7280;
}

.metric-value {
  display: block;
  margin-top: 6px;
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}

.section-block {
  margin-top: 14px;
}

.section-title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 700;
  color: #374151;
}

.chip-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.line-list {
  display: grid;
  gap: 8px;
  color: #374151;
  line-height: 1.7;
}

.audio-draft-preview {
  min-height: 180px;
}

.draft-source {
  margin: 14px 0;
  color: #6b7280;
  font-size: 13px;
}

.draft-descriptions {
  margin-bottom: 14px;
}

.draft-content {
  padding: 12px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
}

.progress-card {
  margin-bottom: 16px;
  padding: 16px 18px;
  border-radius: 14px;
  background: linear-gradient(135deg, #f8fbff, #eef6ff);
  border: 1px solid #dbeafe;
}

.progress-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}

.progress-card__title {
  font-size: 16px;
  font-weight: 700;
  color: #111827;
}

.progress-card__hint {
  margin-top: 6px;
  color: #4b5563;
}

.progress-card__percent {
  font-size: 24px;
  font-weight: 800;
  color: #2563eb;
}

.stage-track {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
}

.stage-track__item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #6b7280;
}

.stage-track__item.active {
  color: #111827;
  font-weight: 600;
}

.stage-track__dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #cbd5e1;
}

.stage-track__item.active .stage-track__dot {
  background: #2563eb;
}

.score-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.score-panel__value {
  font-size: 48px;
  font-weight: 800;
  color: #111827;
}

.score-panel__meta {
  display: grid;
  gap: 8px;
  justify-items: end;
  color: #4b5563;
}

.factor-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.factor-impact {
  font-weight: 700;
}

.factor-impact.up {
  color: #059669;
}

.factor-impact.down {
  color: #dc2626;
}

.chain-flow {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.chain-flow__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.chain-flow__node {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
}

.chain-flow__node.active {
  background: #eff6ff;
  border-color: #93c5fd;
}

.chain-flow__index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: 999px;
  background: #e5e7eb;
  font-size: 12px;
  font-weight: 700;
}

.chain-flow__arrow {
  color: #6b7280;
}

.calls-toolbar,
.chain-editor-toolbar {
  margin-bottom: 16px;
}

.calls-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.asr-language-select {
  width: 160px;
}

.chain-editor-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chain-editor-list {
  display: grid;
  gap: 12px;
}

.chain-editor-row {
  display: grid;
  grid-template-columns: auto 1fr auto auto auto;
  gap: 8px;
  align-items: center;
}

.mb8 {
  margin-bottom: 8px;
}

@media (max-width: 900px) {
  .customer-summary,
  .portrait-grid,
  .portrait-profile,
  .portrait-kpis,
  .analysis-grid,
  .metrics-grid {
    grid-template-columns: 1fr;
  }

  .chain-editor-row {
    grid-template-columns: 1fr;
  }
}
</style>
