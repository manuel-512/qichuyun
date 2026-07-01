<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="mb16">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value" style="color: #E6A23C;">{{ poolCount }}</div>
            <div class="stat-label">公海池客户数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value" style="color: #409EFF;">{{ monthClaimCount }}</div>
            <div class="stat-label">本月已认领</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="所在区域" prop="region">
        <el-input v-model="queryParams.region" placeholder="请输入区域" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleClaimSelected" :disabled="single" v-hasPermi="['system:customer:edit']">认领选中</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="poolList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="客户名称" align="center" prop="customerName" min-width="150">
        <template #default="scope">
          <el-button link type="primary" @click="handleViewDetail(scope.row)">{{ scope.row.customerName }}</el-button>
        </template>
      </el-table-column>
      <el-table-column label="联系人" align="center" prop="contactPerson" min-width="100" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" min-width="130" />
      <el-table-column label="所在区域" align="center" prop="region" min-width="100" />
      <el-table-column label="意向" align="center" prop="intention" min-width="90">
        <template #default="scope">
          <span v-if="scope.row.intention">{{ scope.row.intention }}</span>
          <span v-else style="color: #c0c4cc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="原负责人" align="center" prop="ownerName" min-width="100" />
      <el-table-column label="进入公海池时间" align="center" prop="poolTime" min-width="160">
        <template #default="scope">
          <span>{{ parseTime(scope.row.poolTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="距上次跟进" align="center" min-width="110">
        <template #default="scope">
          <el-tag v-if="scope.row.daysSinceLastFollow > 30" type="danger">{{ scope.row.daysSinceLastFollow }}天</el-tag>
          <el-tag v-else-if="scope.row.daysSinceLastFollow > 15" type="warning">{{ scope.row.daysSinceLastFollow }}天</el-tag>
          <el-tag v-else type="info">{{ scope.row.daysSinceLastFollow || 0 }}天</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" min-width="200">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)">详情</el-button>
          <el-button link type="primary" icon="Check" @click="handleClaim(scope.row)" v-hasPermi="['system:customer:edit']">认领</el-button>
          <el-button link type="primary" icon="User" @click="handleAssign(scope.row)" v-hasRole="['admin']">分配</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 客户详情弹窗 -->
    <el-dialog :title="detailTitle" v-model="detailOpen" width="650px" append-to-body>
      <el-descriptions :column="2" border v-if="detailData">
        <el-descriptions-item label="客户名称">{{ detailData.customerName }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detailData.contactPerson }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detailData.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="所在区域">{{ detailData.region || '-' }}</el-descriptions-item>
        <el-descriptions-item label="意向">{{ detailData.intention || '-' }}</el-descriptions-item>
        <el-descriptions-item label="客户状态">
          <el-tag v-if="detailData.customerStatus === 0" type="info">潜在客户</el-tag>
          <el-tag v-else-if="detailData.customerStatus === 1" type="warning">意向客户</el-tag>
          <el-tag v-else-if="detailData.customerStatus === 2" type="success">成交客户</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="行业类型">{{ detailData.industryType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="主营产品">{{ detailData.mainProducts || '-' }}</el-descriptions-item>
        <el-descriptions-item label="企业地址" :span="2">{{ detailData.companyAddress || '-' }}</el-descriptions-item>
        <el-descriptions-item label="企业痛点" :span="2">{{ detailData.painPoints || '-' }}</el-descriptions-item>
        <el-descriptions-item label="原负责人">{{ detailData.ownerName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="进入公海池时间">{{ parseTime(detailData.poolTime) }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="handleClaim(detailData)">认领该客户</el-button>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>

    <!-- 管理员分配弹窗 -->
    <el-dialog title="分配客户" v-model="assignOpen" width="400px" append-to-body>
      <el-form :model="assignForm" label-width="100px">
        <el-form-item label="目标用户ID">
          <el-input v-model="assignForm.targetUserId" placeholder="请输入目标用户ID" />
        </el-form-item>
        <el-form-item label="目标用户姓名">
          <el-input v-model="assignForm.targetUserName" placeholder="请输入目标用户姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitAssign">确 定</el-button>
        <el-button @click="assignOpen = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="CustomerPool">
import { listCustomer, getCustomer, getCustomerStatistics } from "@/api/system/customer"
import { claimCustomer, adminAssignCustomer } from "@/api/customer/pool"

const { proxy } = getCurrentInstance()
const { parseTime } = proxy

const poolList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const total = ref(0)
const poolCount = ref(0)
const monthClaimCount = ref(0)

// 详情弹窗
const detailOpen = ref(false)
const detailTitle = ref('')
const detailData = ref(null)

// 分配弹窗
const assignOpen = ref(false)
const assignForm = ref({ customerId: null, targetUserId: '', targetUserName: '' })

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    customerName: null,
    region: null,
    isInPool: 1
  }
})
const { queryParams } = toRefs(data)

/** 查询公海池列表 */
function getList() {
  loading.value = true
  listCustomer(queryParams.value).then(response => {
    poolList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 查询统计 */
function getStatistics() {
  getCustomerStatistics().then(response => {
    poolCount.value = response.data.poolCount || 0
    monthClaimCount.value = response.data.monthClaimCount || 0
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm("queryRef")
  queryParams.value.isInPool = 1
  handleQuery()
}

function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
}

/** 查看详情 */
function handleViewDetail(row) {
  getCustomer(row.id).then(response => {
    detailData.value = response.data
    detailTitle.value = row.customerName + ' - 客户详情'
    detailOpen.value = true
  })
}

/** 认领客户 */
function handleClaim(row) {
  const customerId = row.id
  proxy.$modal.confirm('确认认领客户「' + row.customerName + '」吗？').then(() => {
    return claimCustomer(customerId)
  }).then(() => {
    detailOpen.value = false
    getList()
    getStatistics()
    proxy.$modal.msgSuccess("认领成功")
  }).catch(() => {})
}

/** 认领选中 */
function handleClaimSelected() {
  const customerId = ids.value[0]
  const row = poolList.value.find(item => item.id === customerId)
  if (row) handleClaim(row)
}

/** 打开分配弹窗 */
function handleAssign(row) {
  assignForm.value = { customerId: row.id, targetUserId: '', targetUserName: '' }
  assignOpen.value = true
}

/** 提交分配 */
function submitAssign() {
  if (!assignForm.value.targetUserId || !assignForm.value.targetUserName) {
    proxy.$modal.msgWarning("请填写完整的目标用户信息")
    return
  }
  adminAssignCustomer(assignForm.value.customerId, assignForm.value.targetUserId, assignForm.value.targetUserName).then(() => {
    assignOpen.value = false
    getList()
    getStatistics()
    proxy.$modal.msgSuccess("分配成功")
  })
}

// 页面加载
getList()
getStatistics()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.stat-card { text-align: center; padding: 8px 0; }
.stat-value { font-size: 28px; font-weight: 700; }
.stat-label { font-size: 13px; color: #909399; margin-top: 6px; }

@media (max-width: 768px) {
  .stat-value { font-size: 22px; }
  .stat-label { font-size: 12px; }
}
</style>
