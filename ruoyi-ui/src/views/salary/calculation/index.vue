<template>
  <div class="app-container">
    <!-- 操作栏 -->
    <div class="action-bar">
      <el-date-picker
        v-model="queryMonth"
        type="month"
        placeholder="选择月份"
        format="YYYY-MM"
        value-format="YYYY-MM"
        style="width: 160px;"
      />
      <el-tag class="realtime-tag" :type="realtimeConnected ? 'success' : 'info'" effect="plain">
        {{ realtimeConnected ? '实时同步中' : '实时同步重连中' }}
      </el-tag>
      <el-button type="primary" @click="handleQuery">查询</el-button>
      <el-button type="success" @click="handleBatchCalculate">批量计算工资</el-button>
      <el-button type="danger" plain :disabled="!selectedIds.length" @click="handleDelete">删除</el-button>
      <el-button type="warning" plain @click="handleExport">导出</el-button>
    </div>

    <!-- 工资列表 -->
    <div class="table-card">
      <el-table v-loading="loading" :data="salaryList" size="small" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="员工姓名" prop="employeeName" min-width="100" />
        <el-table-column label="部门" prop="deptName" min-width="120" show-overflow-tooltip />
        <el-table-column label="月份" prop="month" min-width="90" />
        <el-table-column label="底薪" prop="baseSalary" min-width="90" align="right">
          <template #default="{ row }">{{ formatMoney(row.baseSalary) }}</template>
        </el-table-column>
        <el-table-column label="出勤" min-width="70" align="center">
          <template #default="{ row }">{{ row.actualDays }}/{{ row.requiredDays }}</template>
        </el-table-column>
        <el-table-column label="扣款" min-width="80" align="right">
          <template #default="{ row }">
            <span v-if="row.attendanceDeduction > 0" style="color:#EF4444;">-{{ formatMoney(row.attendanceDeduction) }}</span>
            <span v-else>0.00</span>
          </template>
        </el-table-column>
        <el-table-column label="加班费" prop="overtimePay" min-width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.overtimePay) }}</template>
        </el-table-column>
        <el-table-column label="个税" prop="tax" min-width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.tax) }}</template>
        </el-table-column>
        <el-table-column label="实发工资" prop="netSalary" min-width="100" align="right">
          <template #default="{ row }">
            <span style="font-weight:600;color:#2563EB;">{{ formatMoney(row.netSalary) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleRecalculate(row)">重算</el-button>
            <el-button link type="danger" @click="handleDelete([row.id])">删除</el-button>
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
  </div>
</template>

<script setup name="SalaryCalculation">
import { listSalary, batchCalculate, recalculateSalary, delSalary } from '@/api/salary/calculation'
import { createSseClient } from '@/utils/sse'
import { ElMessage, ElMessageBox } from 'element-plus'

const { proxy } = getCurrentInstance()

const queryMonth = ref('')
const loading = ref(false)
const salaryList = ref([])
const total = ref(0)
const selectedIds = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 20 })
const realtimeConnected = ref(false)
let realtimeClient = null
let realtimeRefreshTimer = null

/** 初始化默认月份 */
function initMonth() {
  const now = new Date()
  queryMonth.value = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
}

/** 格式化金额 */
function formatMoney(val) {
  if (val == null || val === '') return '0.00'
  return Number(val).toFixed(2).replaceAll(/\B(?=(\d{3})+(?!\d))/g, ',')
}

/** 查询 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
  connectSalaryRealtime()
}

/** 获取列表 */
function getList() {
  loading.value = true
  listSalary({ month: queryMonth.value, ...queryParams }).then(res => {
    salaryList.value = res.rows
    total.value = res.total
  }).finally(() => {
    loading.value = false
  })
}

function scheduleRealtimeRefresh(payload) {
  if (payload?.month && payload.month !== queryMonth.value) {
    return
  }
  if (realtimeRefreshTimer) {
    window.clearTimeout(realtimeRefreshTimer)
  }
  realtimeRefreshTimer = window.setTimeout(() => {
    getList()
    ElMessage.success('工资数据已根据最新考勤自动更新')
  }, 300)
}

function connectSalaryRealtime() {
  if (realtimeClient) {
    realtimeClient.close()
    realtimeClient = null
  }
  realtimeConnected.value = false
  realtimeClient = createSseClient('/salary/calculation/events', {
    params: { month: queryMonth.value },
    onOpen: () => {
      realtimeConnected.value = true
    },
    onEvent: ({ event, data }) => {
      if (event === 'salary-updated') {
        scheduleRealtimeRefresh(data)
      }
    },
    onError: () => {
      realtimeConnected.value = false
    }
  })
}

/** 多选 */
function handleSelectionChange(selection) {
  selectedIds.value = selection.map(i => i.id)
}

/** 批量计算 */
function handleBatchCalculate() {
  if (!queryMonth.value) {
    proxy.$modal.msgWarning('请先选择月份')
    return
  }
  ElMessageBox.confirm(`确认批量计算 ${queryMonth.value} 全公司工资？`, '提示', { type: 'warning' }).then(() => {
    batchCalculate(queryMonth.value).then(res => {
      proxy.$modal.msgSuccess(res.msg)
      getList()
    })
  }).catch(() => {})
}

/** 重新计算 */
function handleRecalculate(row) {
  ElMessageBox.confirm(`确认重新计算 ${row.employeeName} 的工资？`, '提示', { type: 'warning' }).then(() => {
    recalculateSalary(row.id).then(() => {
      proxy.$modal.msgSuccess('重新计算成功')
      getList()
    })
  }).catch(() => {})
}

/** 删除 */
function handleDelete(ids) {
  const deleteIds = ids || selectedIds.value
  ElMessageBox.confirm('确认删除选中的工资记录？', '提示', { type: 'warning' }).then(() => {
    delSalary(deleteIds.join(',')).then(() => {
      proxy.$modal.msgSuccess('删除成功')
      getList()
    })
  }).catch(() => {})
}

/** 导出 */
function handleExport() {
  proxy.download('salary/calculation/export', { month: queryMonth.value }, `工资数据_${queryMonth.value}.xlsx`)
}

onMounted(() => {
  initMonth()
  getList()
  connectSalaryRealtime()
})

onBeforeUnmount(() => {
  if (realtimeRefreshTimer) {
    window.clearTimeout(realtimeRefreshTimer)
  }
  if (realtimeClient) {
    realtimeClient.close()
  }
})
</script>

<style scoped>
.action-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.table-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.realtime-tag {
  flex-shrink: 0;
}
</style>
