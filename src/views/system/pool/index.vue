<template>
  <div class="app-container">
    <!-- 公海池规则说明 -->
    <el-alert
      title="公海池规则"
      type="info"
      :closable="false"
      class="mb20"
    >
      <template #default>
        <p>1. 公海池列表与认领范围与客户数据权限一致（超管/总经理/行政看全部，其余仅可见范围内客户）</p>
        <p>2. 认领后的客户将分配给认领人负责跟进</p>
        <p>3. 销售人员也可以将自己的客户释放到公海池</p>
      </template>
    </el-alert>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="mb20">
      <el-col :span="8">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ poolCount }}</div>
            <div class="stat-label">公海池客户数</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="联系人" prop="contactPerson">
        <el-input v-model="queryParams.contactPerson" placeholder="请输入联系人" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="customerList">
      <el-table-column label="客户名称" align="center" prop="customerName" />
      <el-table-column label="联系人" align="center" prop="contactPerson" />
      <el-table-column label="联系电话" align="center" prop="contactPhone" />
      <el-table-column label="客户状态" align="center" prop="customerStatus">
        <template #default="scope">
          <el-tag v-if="scope.row.customerStatus === 0" type="info">潜在客户</el-tag>
          <el-tag v-else-if="scope.row.customerStatus === 1" type="warning">意向客户</el-tag>
          <el-tag v-else-if="scope.row.customerStatus === 2" type="success">成交客户</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="进入公海池时间" align="center" prop="poolTime" width="180" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Check" @click="handleClaim(scope.row)">认领</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup name="Pool">
import { listCustomer, claimCustomer, getCustomerStatistics } from '@/api/system/customer'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 遮罩层
const loading = ref(true)
// 总条数
const total = ref(0)
// 公海池客户数
const poolCount = ref(0)
// 客户列表数据
const customerList = ref([])

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  customerName: undefined,
  contactPerson: undefined,
  isInPool: 1  // 只查询公海池中的客户
})

/** 查询公海池客户列表 */
function getList() {
  loading.value = true
  listCustomer(queryParams).then(response => {
    customerList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 查询统计数据 */
function getStatistics() {
  getCustomerStatistics().then(response => {
    poolCount.value = response.data.poolCount || 0
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.customerName = undefined
  queryParams.contactPerson = undefined
  handleQuery()
}

/** 认领客户操作 */
function handleClaim(row) {
  ElMessageBox.confirm('是否确认认领客户"' + row.customerName + '"?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(() => {
    return claimCustomer(row.id)
  }).then(() => {
    getList()
    getStatistics()
    ElMessage.success('认领成功')
  })
}

// 页面加载时执行
onMounted(() => {
  getList()
  getStatistics()
})
</script>

<style scoped>
.mb20 {
  margin-bottom: 16px;
}
.stat-card {
  text-align: center;
  padding: 8px 0;
}
.stat-value {
  font-family: 'Poppins', sans-serif;
  font-size: 28px;
  font-weight: 700;
  color: #10B981;
}
.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #64748B);
  margin-top: 6px;
}

@media (max-width: 768px) {
  .stat-value { font-size: 22px; }
  .stat-label { font-size: 12px; }
}
</style>
