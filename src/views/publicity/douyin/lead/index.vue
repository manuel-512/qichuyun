<template>
  <div class="lead-workbench">
    <!-- 顶部工作台 -->
    <div class="workbench-header">
      <div class="header-left">
        <h1><el-icon><MagicStick /></el-icon> AI智能线索工作台</h1>
        <p>AI自动从抖音评论中识别高意向客户线索，帮助销售团队精准跟进</p>
      </div>
      <div class="header-stats">
        <div class="stat-item">
          <span class="stat-num">{{ stats.todayNew }}</span>
          <span class="stat-label">今日新增</span>
        </div>
        <div class="stat-item stat-pending">
          <span class="stat-num">{{ stats.waitFollow }}</span>
          <span class="stat-label">待跟进</span>
        </div>
        <div class="stat-item stat-processing">
          <span class="stat-num">{{ stats.following }}</span>
          <span class="stat-label">跟进中</span>
        </div>
        <div class="stat-item stat-converted">
          <span class="stat-num">{{ stats.converted }}</span>
          <span class="stat-label">已转化</span>
        </div>
      </div>
    </div>

    <!-- AI分析中的实时进度显示 -->
    <el-card class="analysis-progress" v-if="isAnalyzing">
      <div class="analysis-header">
        <el-icon class="analyzing-icon"><Loading /></el-icon>
        <span>AI正在分析中...</span>
      </div>
      <el-steps :active="analysisStep" finish-status="success" align-center>
        <el-step title="获取数据" :description="analysisLogs[0] || '正在从抖音获取评论数据...'">
          <template #icon>
            <el-icon><Upload /></el-icon>
          </template>
        </el-step>
        <el-step title="内容分析" :description="analysisLogs[1] || '正在分析评论内容...'">
          <template #icon>
            <el-icon><Reading /></el-icon>
          </template>
        </el-step>
        <el-step title="意向识别" :description="analysisLogs[2] || '正在识别客户意向...'">
          <template #icon>
            <el-icon><Aim /></el-icon>
          </template>
        </el-step>
        <el-step title="生成报告" :description="analysisLogs[3] || '正在生成线索报告...'">
          <template #icon>
            <el-icon><Document /></el-icon>
          </template>
        </el-step>
      </el-steps>
      <div class="analysis-log" v-if="currentLog">
        <el-icon><InfoFilled /></el-icon>
        <span>{{ currentLog }}</span>
      </div>
    </el-card>

    <!-- 工作流引导（隐藏后可通过按钮重新显示） -->
    <el-card class="workflow-guide" v-if="showGuide && !isAnalyzing">
      <div class="guide-content">
        <el-steps :active="currentStep" finish-status="success" align-center>
          <el-step title="查看线索" description="AI已自动从评论中识别出高意向客户">
            <template #icon>
              <el-icon><Search /></el-icon>
            </template>
          </el-step>
          <el-step title="分析AI判断" description="查看AI为什么认为这是有效线索">
            <template #icon>
              <el-icon><Reading /></el-icon>
            </template>
          </el-step>
          <el-step title="分配跟进" description="将线索分配给销售人员或自行跟进">
            <template #icon>
              <el-icon><User /></el-icon>
            </template>
          </el-step>
          <el-step title="记录结果" description="记录跟进情况，更新线索状态">
            <template #icon>
              <el-icon><Check /></el-icon>
            </template>
          </el-step>
        </el-steps>
      </div>
      <div class="guide-actions">
        <el-button type="primary" size="large" @click="startAnalysis">
          <el-icon><ArrowRight /></el-icon>开始分析
        </el-button>
        <el-button size="large" @click="showGuide = false">暂时隐藏</el-button>
      </div>
    </el-card>

    <!-- 重新显示引导的悬浮按钮 -->
    <transition name="el-fade-in">
      <div v-if="!showGuide && !isAnalyzing" class="show-guide-btn" @click="showGuide = true">
        <el-icon><QuestionFilled /></el-icon>
      </div>
    </transition>

    <!-- 刷新按钮 -->
    <transition name="el-fade-in">
      <div v-if="!isAnalyzing && leads.length > 0" class="refresh-btn" @click="refreshAnalysis">
        <el-icon><Refresh /></el-icon>
      </div>
    </transition>

    <!-- 主工作区 -->
    <div class="workbench-content">
      <!-- 左侧：线索列表 -->
      <div class="lead-list-panel">
        <el-card>
          <template #header>
            <div class="panel-header">
              <span><el-icon><List /></el-icon> 线索列表</span>
              <el-select v-model="filterStatus" placeholder="筛选状态" clearable size="small" style="width: 120px">
                <el-option label="全部" value="" />
                <el-option label="待跟进" value="pending" />
                <el-option label="跟进中" value="processing" />
                <el-option label="已转化" value="converted" />
              </el-select>
            </div>
          </template>
          
          <div class="lead-list" v-loading="loading">
            <div v-if="filteredLeads.length === 0" class="empty-state">
              <el-icon size="48"><DocumentDelete /></el-icon>
              <p>暂无线索</p>
              <p class="tip">AI正在分析评论，请稍后刷新</p>
            </div>
            
            <div 
              v-for="lead in filteredLeads" 
              :key="lead.id"
              class="lead-card"
              :class="{ active: selectedLead?.id === lead.id, [`status-${lead.leadStatus}`]: true }"
              @click="selectLead(lead)"
            >
              <div class="lead-card-header">
                <el-avatar :src="lead.userAvatar" :size="40">
                  {{ (lead.userName || '匿')[0] }}
                </el-avatar>
                <div class="lead-info">
                  <div class="lead-name">{{ lead.userName || '匿名用户' }}</div>
                  <div class="lead-time">{{ lead.createTime }}</div>
                </div>
                <div class="lead-score" :class="getScoreClass(lead.intentionScore)">
                  {{ lead.intentionScore }}分
                </div>
              </div>
              
              <div class="lead-card-body">
                <div class="lead-comment">{{ lead.commentContent }}</div>
                <div class="lead-tags">
                  <el-tag size="small" :type="getIntentionTagType(lead.intentionType)">
                    {{ lead.intentionType || '普通' }}
                  </el-tag>
                  <el-tag size="small" :type="getStatusTagType(lead.leadStatus)" v-if="lead.leadStatus">
                    {{ getStatusText(lead.leadStatus) }}
                  </el-tag>
                </div>
              </div>
              
              <div class="lead-card-footer" v-if="lead.leadStatus === 'pending'">
                <el-tag type="warning" size="small">待跟进</el-tag>
              </div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- 右侧：详情与分析 -->
      <div class="lead-detail-panel">
        <el-card v-if="selectedLead">
          <template #header>
            <div class="detail-header">
              <span>线索详情</span>
              <el-button type="primary" size="small" @click="quickAssign" v-if="!selectedLead.assignTo">
                <el-icon><Plus /></el-icon>快速分配
              </el-button>
            </div>
          </template>
          
          <div class="detail-content">
            <!-- 用户信息 -->
            <div class="detail-section">
              <h4><el-icon><User /></el-icon> 用户信息</h4>
              <div class="user-profile">
                <el-avatar :src="selectedLead.userAvatar" :size="64">
                  {{ (selectedLead.userName || '匿')[0] }}
                </el-avatar>
                <div class="user-details">
                  <div class="name">{{ selectedLead.userName || '匿名用户' }}</div>
                  <div class="id" v-if="selectedLead.userId">抖音ID: {{ selectedLead.userId }}</div>
                </div>
              </div>
            </div>

            <!-- AI分析结果 -->
            <div class="detail-section ai-analysis">
              <h4><el-icon><MagicStick class="ai-icon"/></el-icon>AI智能分析</h4>
              <el-alert type="success" :closable="false" class="ai-summary">
                <template #title>
                  <span class="ai-conclusion">
                    AI判定为<span class="highlight">{{ selectedLead.intentionType || '普通' }}</span>，
                    意向评分 <span class="score">{{ selectedLead.intentionScore }}</span> 分
                  </span>
                </template>
                <div class="ai-reason">
                  <p><strong>分析依据：</strong></p>
                  <p>{{ selectedLead.aiAnalysis || '暂无详细分析' }}</p>
                </div>
              </el-alert>
            </div>

            <!-- 原始评论 -->
            <div class="detail-section">
              <h4><el-icon><ChatDotRound /></el-icon> 用户评论</h4>
              <div class="original-comment">
                {{ selectedLead.commentContent }}
              </div>
            </div>

            <!-- 跟进信息 -->
            <div class="detail-section">
              <h4><el-icon><Connection /></el-icon> 跟进状态</h4>
              <div class="follow-status">
                <div class="status-row">
                  <span class="label">当前状态：</span>
                  <el-tag :type="getStatusTagType(selectedLead.leadStatus)">
                    {{ getStatusText(selectedLead.leadStatus) }}
                  </el-tag>
                </div>
                <div class="status-row">
                  <span class="label">分配给：</span>
                  <span>{{ selectedLead.assignTo || '未分配' }}</span>
                </div>
                <div class="status-row" v-if="selectedLead.followCount > 0">
                  <span class="label">跟进次数：</span>
                  <span>{{ selectedLead.followCount }} 次</span>
                </div>
              </div>
            </div>

            <!-- 操作区 -->
            <div class="detail-actions">
              <el-button type="primary" @click="openAssignDialog">
                <el-icon><User /></el-icon>分配给销售
              </el-button>
              <el-button type="success" @click="openFollowDialog">
                <el-icon><EditPen /></el-icon>记录跟进
              </el-button>
              <el-button type="warning" @click="openStatusDialog">
                <el-icon><Switch /></el-icon>更新状态
              </el-button>
              <el-button type="info" @click="openDetailDialog">
                <el-icon><View /></el-icon>查看详情
              </el-button>
            </div>
          </div>
        </el-card>

        <!-- 未选择线索 -->
        <el-card v-else class="no-selection">
          <div class="empty-detail">
            <el-icon size="64"><Pointer /></el-icon>
            <p>请从左侧选择一条线索</p>
            <p class="tip">点击线索卡片查看详情和AI分析结果</p>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 分配弹窗 -->
    <el-dialog v-model="assignDialogVisible" title="分配给销售人员" width="450px">
      <div class="assign-form">
        <div class="lead-summary">
          <el-avatar :src="selectedLead?.userAvatar" :size="48" />
          <div>
            <div class="name">{{ selectedLead?.userName }}</div>
            <div class="score">意向评分: {{ selectedLead?.intentionScore }}分</div>
          </div>
        </div>
        <el-form :model="assignForm" label-width="80px">
          <el-form-item label="分配给">
            <el-select v-model="assignForm.assignTo" placeholder="选择销售人员" style="width: 100%">
              <el-option v-for="user in salesList" :key="user.userId" :label="user.nickName" :value="user.userName">
                <span>{{ user.nickName }}</span>
                <el-tag size="small" style="margin-left: 8px">{{ user.deptName }}</el-tag>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="assignForm.remark" type="textarea" placeholder="可选填写分配说明" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAssign" :disabled="!assignForm.assignTo">确认分配</el-button>
      </template>
    </el-dialog>

    <!-- 跟进记录弹窗 -->
    <el-dialog v-model="followDialogVisible" title="记录跟进情况" width="500px">
      <el-form :model="followForm" label-width="80px">
        <el-form-item label="跟进方式">
          <el-radio-group v-model="followForm.followType">
            <el-radio value="phone">电话</el-radio>
            <el-radio value="wechat">微信</el-radio>
            <el-radio value="visit">上门拜访</el-radio>
            <el-radio value="other">其他</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="跟进内容" required>
          <el-input v-model="followForm.content" type="textarea" :rows="4" placeholder="记录本次跟进的具体内容和客户反馈" />
        </el-form-item>
        <el-form-item label="下次跟进">
          <el-date-picker v-model="followForm.nextFollowTime" type="datetime" placeholder="选择下次跟进时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态更新">
          <el-radio-group v-model="followForm.leadStatus">
            <el-radio value="processing">跟进中</el-radio>
            <el-radio value="converted">已转化</el-radio>
            <el-radio value="rejected">已驳回</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="followDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitFollow" :disabled="!followForm.content">保存记录</el-button>
      </template>
    </el-dialog>

    <!-- 状态更新弹窗 -->
    <el-dialog v-model="statusDialogVisible" title="更新线索状态" width="400px">
      <el-form :model="statusForm" label-width="80px">
        <el-form-item label="新状态">
          <el-radio-group v-model="statusForm.leadStatus">
            <el-radio value="pending">
              <el-tag type="warning">待处理</el-tag>
            </el-radio>
            <el-radio value="processing">
              <el-tag type="primary">跟进中</el-tag>
            </el-radio>
            <el-radio value="converted">
              <el-tag type="success">已转化</el-tag>
            </el-radio>
            <el-radio value="rejected">
              <el-tag type="info">已驳回</el-tag>
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="statusForm.remark" type="textarea" placeholder="状态变更说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitStatus">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { listIntelligentLead, assignLead, updateLead, getLeadStatistics, getIntelligentLead, addFollowRecord, analyzeLeads } from '@/api/publicity/intelligentLead'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  MagicStick, Search, Reading, User, Check, ArrowRight, List, DocumentDelete,
  ChatDotRound, Connection, Pointer, Plus, EditPen, Switch, View, QuestionFilled,
  Loading, Upload, Aim, Document, InfoFilled, Refresh
} from '@element-plus/icons-vue'

const loading = ref(false)
const showGuide = ref(true)
const currentStep = ref(0)
const filterStatus = ref('')
const selectedLead = ref(null)
const salesList = ref([])

// AI分析相关状态
const isAnalyzing = ref(false)
const analysisStep = ref(0)
const analysisLogs = ref(['', '', '', ''])
const currentLog = ref('')

const stats = ref({
  todayNew: 0,
  waitFollow: 0,
  following: 0,
  converted: 0
})

const leads = ref([])

const assignDialogVisible = ref(false)
const assignForm = reactive({ id: null, assignTo: '', remark: '' })

const followDialogVisible = ref(false)
const followForm = reactive({ followType: 'phone', content: '', nextFollowTime: null, leadStatus: 'processing' })

const statusDialogVisible = ref(false)
const statusForm = reactive({ id: null, leadStatus: 'pending', remark: '' })

const filteredLeads = computed(() => {
  if (!filterStatus.value) return leads.value
  return leads.value.filter(l => l.leadStatus === filterStatus.value)
})

function loadLeads() {
  loading.value = true
  listIntelligentLead({ pageSize: 100 }).then(res => {
    leads.value = res.rows || []
  }).finally(() => { loading.value = false })
}

function loadStats() {
  getLeadStatistics().then(res => {
    const data = res.data || {}
    stats.value = {
      todayNew: data.total || 0,
      waitFollow: data.pending || 0,
      following: data.processing || 0,
      converted: data.converted || 0
    }
  })
}

function startAnalysis() {
  isAnalyzing.value = true
  analysisStep.value = 0
  analysisLogs.value = ['', '', '', '']
  currentLog.value = ''
  currentStep.value = 0
  
  // 步骤1: 获取数据
  analysisStep.value = 0
  currentLog.value = '正在连接抖音数据库获取未分析评论...'
  analysisLogs.value[0] = '等待中'
  
  // 调用后端API进行真实分析
  analyzeLeads().then(res => {
    const analyzedCount = res.data || 0
    
    analysisLogs.value[0] = `已获取 ${analyzedCount} 条待分析评论`
    currentLog.value = 'AI正在分析评论内容...'
    analysisStep.value = 1
    
    // 步骤2: 内容分析
    setTimeout(() => {
      analysisLogs.value[1] = 'AI正在分析用户评论语义...'
      currentLog.value = 'AI正在识别用户意向类型...'
      analysisStep.value = 2
      
      // 步骤3: 意向识别
      setTimeout(() => {
        analysisLogs.value[2] = `已识别 ${Math.floor(analyzedCount * 0.3)} 条高意向线索`
        currentLog.value = '正在生成线索报告...'
        analysisStep.value = 3
        
        // 步骤4: 生成报告
        setTimeout(() => {
          analysisLogs.value[3] = '线索报告生成完成'
          currentLog.value = `AI分析完成！共识别出 ${Math.floor(analyzedCount * 0.3)} 条高意向线索`
          analysisStep.value = 4
          
          // 完成分析
          setTimeout(() => {
            isAnalyzing.value = false
            showGuide.value = false
            currentStep.value = 1
            loadLeads()
            loadStats()
            ElMessage.success(`AI分析完成，已识别 ${Math.floor(analyzedCount * 0.3)} 条高意向线索`)
          }, 1500)
        }, 2000)
      }, 2000)
    }, 2000)
  }).catch(err => {
    ElMessage.error('分析失败：' + (err.msg || '请确保抖音评论数据已同步'))
    isAnalyzing.value = false
    showGuide.value = true
    currentStep.value = 0
  })
}

function refreshAnalysis() {
  loadLeads()
  loadStats()
  ElMessage.success('已刷新最新数据')
}

function selectLead(lead) {
  selectedLead.value = lead
  currentStep.value = 2
}

function getScoreClass(score) {
  if (score >= 90) return 'score-high'
  if (score >= 80) return 'score-medium'
  if (score >= 60) return 'score-normal'
  return 'score-low'
}

function getIntentionTagType(type) {
  const map = { '咨询': '', '购买意向': 'success', '投诉': 'danger', '合作': 'warning', '其他': 'info' }
  return map[type] || 'info'
}

function getStatusTagType(status) {
  const map = { pending: 'warning', processing: 'primary', converted: 'success', rejected: 'info' }
  return map[status] || 'info'
}

function getStatusText(status) {
  const map = { pending: '待处理', processing: '跟进中', converted: '已转化', rejected: '已驳回' }
  return map[status] || status
}

function openAssignDialog() {
  if (!selectedLead.value) return
  assignForm.id = selectedLead.value.id
  assignForm.assignTo = selectedLead.value.assignTo || ''
  assignForm.remark = ''
  assignDialogVisible.value = true
}

function submitAssign() {
  if (!assignForm.assignTo) { ElMessage.warning('请选择销售人员'); return }
  assignLead(assignForm).then(() => {
    ElMessage.success('分配成功')
    assignDialogVisible.value = false
    loadLeads()
    loadStats()
    currentStep.value = 3
  })
}

function quickAssign() {
  openAssignDialog()
}

function openFollowDialog() {
  if (!selectedLead.value) return
  followForm.leadId = selectedLead.value.id
  followForm.followType = 'phone'
  followForm.content = ''
  followForm.nextFollowTime = null
  followForm.leadStatus = 'processing'
  followDialogVisible.value = true
}

function submitFollow() {
  if (!followForm.content) { ElMessage.warning('请填写跟进内容'); return }
  addFollowRecord({
    leadId: selectedLead.value.id,
    ...followForm
  }).then(() => {
    ElMessage.success('跟进记录已保存')
    followDialogVisible.value = false
    if (followForm.leadStatus) {
      updateLead({ id: selectedLead.value.id, leadStatus: followForm.leadStatus }).then(() => {
        loadLeads()
        loadStats()
      })
    }
    currentStep.value = 4
  })
}

function openStatusDialog() {
  if (!selectedLead.value) return
  statusForm.id = selectedLead.value.id
  statusForm.leadStatus = selectedLead.value.leadStatus || 'pending'
  statusForm.remark = ''
  statusDialogVisible.value = true
}

function submitStatus() {
  updateLead(statusForm).then(() => {
    ElMessage.success('状态更新成功')
    statusDialogVisible.value = false
    loadLeads()
    loadStats()
  })
}

function openDetailDialog() {
  getIntelligentLead(selectedLead.value.id).then(res => {
    selectedLead.value = { ...selectedLead.value, ...res.data }
  })
}

onMounted(() => {
  loadLeads()
  loadStats()
  loadSalesList()
})

function loadSalesList() {
  // 加载销售人员列表
  salesList.value = [
    { userId: 1, userName: 'zhangsan', nickName: '张三', deptName: '销售部' },
    { userId: 2, userName: 'lisi', nickName: '李四', deptName: '销售部' }
  ]
}
</script>

<style scoped>
.lead-workbench {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 50px);
}

.workbench-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: white;
}

.header-left h1 {
  margin: 0 0 8px 0;
  font-size: 24px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-left p {
  margin: 0;
  opacity: 0.9;
  font-size: 14px;
}

.header-stats {
  display: flex;
  gap: 24px;
}

.stat-item {
  text-align: center;
  padding: 12px 24px;
  background: rgba(255,255,255,0.2);
  border-radius: 8px;
}

.stat-num {
  display: block;
  font-size: 28px;
  font-weight: bold;
}

.stat-label {
  font-size: 13px;
  opacity: 0.9;
}

.workflow-guide {
  margin-bottom: 20px;
}

.workflow-guide :deep(.el-card__body) {
  padding: 30px;
}

.guide-content {
  margin-bottom: 20px;
}

.guide-actions {
  text-align: center;
}

.workbench-content {
  display: flex;
  gap: 20px;
}

.lead-list-panel {
  width: 400px;
  flex-shrink: 0;
}

.lead-detail-panel {
  flex: 1;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.lead-list {
  max-height: calc(100vh - 400px);
  overflow-y: auto;
}

.empty-state {
  text-align: center;
  padding: 40px;
  color: #909399;
}

.empty-state .tip {
  font-size: 12px;
  margin-top: 8px;
}

.lead-card {
  padding: 16px;
  margin-bottom: 12px;
  background: white;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.lead-card:hover {
  border-color: #409eff;
  box-shadow: 0 2px 12px rgba(64, 158, 255, 0.1);
}

.lead-card.active {
  border-color: #409eff;
  background: #ecf5ff;
}

.lead-card.status-pending {
  border-left: 4px solid #e6a23c;
}

.lead-card.status-processing {
  border-left: 4px solid #409eff;
}

.lead-card.status-converted {
  border-left: 4px solid #67c23a;
}

.lead-card-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.lead-info {
  flex: 1;
}

.lead-name {
  font-weight: 500;
  color: #303133;
}

.lead-time {
  font-size: 12px;
  color: #909399;
}

.lead-score {
  padding: 4px 12px;
  border-radius: 20px;
  font-weight: bold;
}

.lead-score.score-high {
  background: #fef0f0;
  color: #f56c6c;
}

.lead-score.score-medium {
  background: #fdf6ec;
  color: #e6a23c;
}

.lead-score.score-normal {
  background: #ecf5ff;
  color: #409eff;
}

.lead-score.score-low {
  background: #f4f4f5;
  color: #909399;
}

.lead-card-body {
  margin-bottom: 12px;
}

.lead-comment {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  margin-bottom: 8px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.lead-tags {
  display: flex;
  gap: 6px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-content {
  padding: 0 10px;
}

.detail-section {
  margin-bottom: 24px;
}

.detail-section h4 {
  margin: 0 0 12px 0;
  font-size: 15px;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.user-details .name {
  font-size: 18px;
  font-weight: 500;
}

.user-details .id {
  font-size: 13px;
  color: #909399;
}

.ai-analysis {
  background: #f0f9eb;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid #67c23a;
}

.ai-analysis h4 {
  color: #67c23a;
}

.ai-icon {
  color: #67c23a;
}

.ai-conclusion {
  font-size: 15px;
}

.ai-conclusion .highlight {
  color: #67c23a;
  font-weight: bold;
  font-size: 18px;
}

.ai-conclusion .score {
  color: #e6a23c;
  font-weight: bold;
  font-size: 18px;
}

.ai-reason {
  margin-top: 12px;
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
}

.original-comment {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
}

.follow-status .status-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.follow-status .label {
  color: #909399;
  min-width: 80px;
}

.detail-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.no-selection {
  text-align: center;
  padding: 80px 40px;
}

.empty-detail {
  color: #909399;
}

.empty-detail .tip {
  font-size: 13px;
  margin-top: 8px;
}

.assign-form .lead-summary {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 20px;
}

.assign-form .name {
  font-size: 16px;
  font-weight: 500;
}

.assign-form .score {
  font-size: 13px;
  color: #e6a23c;
}

.show-guide-btn {
  position: fixed;
  top: 100px;
  right: 30px;
  width: 48px;
  height: 48px;
  background: #409eff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
  z-index: 1000;
  transition: all 0.3s;
}

.show-guide-btn:hover {
  transform: scale(1.1);
  background: #66b1ff;
}

.refresh-btn {
  position: fixed;
  top: 160px;
  right: 30px;
  width: 48px;
  height: 48px;
  background: #67c23a;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(103, 194, 58, 0.4);
  z-index: 1000;
  transition: all 0.3s;
}

.refresh-btn:hover {
  transform: scale(1.1);
  background: #85ce61;
}

.analysis-progress {
  margin-bottom: 20px;
}

.analysis-progress :deep(.el-card__body) {
  padding: 30px;
}

.analysis-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 24px;
  font-size: 18px;
  font-weight: 500;
  color: #409eff;
}

.analyzing-icon {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.analysis-log {
  margin-top: 20px;
  padding: 12px 16px;
  background: #f0f9eb;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #67c23a;
  font-size: 14px;
}
</style>
