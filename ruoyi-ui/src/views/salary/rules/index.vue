<template>
  <div class="app-container">
    <!-- 操作栏 -->
    <div class="action-bar">
      <el-button type="primary" @click="handleAdd">新增规则</el-button>
    </div>

    <!-- 规则列表 -->
    <div class="table-card">
      <el-table v-loading="loading" :data="rulesList" size="small" stripe>
        <el-table-column label="规则名称" prop="ruleName" min-width="140" />
        <el-table-column label="默认底薪" prop="baseSalary" width="100" align="right">
          <template #default="{ row }">{{ formatMoney(row.baseSalary) }}</template>
        </el-table-column>
        <el-table-column label="出勤天数" prop="requiredDays" width="80" align="center" />
        <el-table-column label="迟到扣款" prop="lateDeduction" width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.lateDeduction) }}</template>
        </el-table-column>
        <el-table-column label="早退扣款" prop="earlyLeaveDeduction" width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.earlyLeaveDeduction) }}</template>
        </el-table-column>
        <el-table-column label="缺卡扣款" prop="missedPunchDeduction" width="80" align="right">
          <template #default="{ row }">{{ formatMoney(row.missedPunchDeduction) }}</template>
        </el-table-column>
        <el-table-column label="加班倍率" width="140" align="center">
          <template #default="{ row }">
            {{ row.workdayOvertimeRate }}x / {{ row.weekendOvertimeRate }}x / {{ row.holidayOvertimeRate }}x
          </template>
        </el-table-column>
        <el-table-column label="默认" width="60" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault === '1'" type="success" size="small">是</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">
              {{ row.status === '0' ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="handleSetDefault(row)" :disabled="row.isDefault === '1'">设为默认</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="110px" size="default">
        <div class="section-title">基本配置</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="form.ruleName" placeholder="请输入规则名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="0">正常</el-radio>
                <el-radio value="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="默认底薪" prop="baseSalary">
              <el-input-number v-model="form.baseSalary" :min="0" :precision="2" :step="100" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="应出勤天数" prop="requiredDays">
              <el-input-number v-model="form.requiredDays" :min="1" :max="31" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="每日工时" prop="hoursPerDay">
              <el-input-number v-model="form.hoursPerDay" :min="1" :max="24" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设为默认">
              <el-switch v-model="form.isDefault" active-value="1" inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="section-title">考勤扣款</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="迟到扣款" prop="lateDeduction">
              <el-input-number v-model="form.lateDeduction" :min="0" :precision="2" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="早退扣款" prop="earlyLeaveDeduction">
              <el-input-number v-model="form.earlyLeaveDeduction" :min="0" :precision="2" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="缺卡扣款" prop="missedPunchDeduction">
              <el-input-number v-model="form.missedPunchDeduction" :min="0" :precision="2" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="section-title">加班倍率</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="工作日" prop="workdayOvertimeRate">
              <el-input-number v-model="form.workdayOvertimeRate" :min="1" :max="10" :precision="1" :step="0.5" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="周末" prop="weekendOvertimeRate">
              <el-input-number v-model="form.weekendOvertimeRate" :min="1" :max="10" :precision="1" :step="0.5" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="法定节假日" prop="holidayOvertimeRate">
              <el-input-number v-model="form.holidayOvertimeRate" :min="1" :max="10" :precision="1" :step="0.5" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="section-title">社保与个税</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="社保" prop="socialInsurance">
              <el-input-number v-model="form.socialInsurance" :min="0" :precision="2" :step="50" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公积金" prop="housingFund">
              <el-input-number v-model="form.housingFund" :min="0" :precision="2" :step="50" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="个税起征点" prop="taxThreshold">
              <el-input-number v-model="form.taxThreshold" :min="0" :precision="2" :step="1000" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="SalaryRules">
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import { listRules, addRules, updateRules, delRules } from '@/api/salary/rules'
import { ElMessage, ElMessageBox } from 'element-plus'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const rulesList = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formRef = ref(null)

const defaultForm = {
  id: undefined,
  ruleName: '',
  baseSalary: 6600,
  requiredDays: 22,
  hoursPerDay: 8,
  lateDeduction: 50,
  earlyLeaveDeduction: 50,
  missedPunchDeduction: 100,
  workdayOvertimeRate: 1.5,
  weekendOvertimeRate: 2.0,
  holidayOvertimeRate: 3.0,
  socialInsurance: 0,
  housingFund: 0,
  taxThreshold: 5000,
  status: '0',
  isDefault: '0',
  remark: ''
}

const form = reactive({ ...defaultForm })

const formRules = {
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  baseSalary: [{ required: true, message: '请输入默认底薪', trigger: 'blur' }],
  requiredDays: [{ required: true, message: '请输入应出勤天数', trigger: 'blur' }],
  hoursPerDay: [{ required: true, message: '请输入每日工时', trigger: 'blur' }]
}

function formatMoney(val) {
  return val != null ? `¥${Number(val).toFixed(2)}` : '-'
}

function resetForm() {
  Object.assign(form, { ...defaultForm, id: undefined })
}

function getList() {
  loading.value = true
  listRules().then(res => {
    rulesList.value = res.rows || []
  }).finally(() => {
    loading.value = false
  })
}

function handleAdd() {
  resetForm()
  dialogTitle.value = '新增规则'
  dialogVisible.value = true
}

function handleEdit(row) {
  resetForm()
  Object.assign(form, row)
  dialogTitle.value = '编辑规则'
  dialogVisible.value = true
}

function handleSetDefault(row) {
  ElMessageBox.confirm(`确认将「${row.ruleName}」设为默认规则？`, '提示', { type: 'warning' }).then(() => {
    return updateRules({ ...row, isDefault: '1' })
  }).then(() => {
    ElMessage.success('设置成功')
    getList()
  }).catch(() => {})
}

function handleDelete(row) {
  ElMessageBox.confirm(`确认删除规则「${row.ruleName}」？`, '提示', { type: 'warning' }).then(() => {
    return delRules(row.id)
  }).then(() => {
    ElMessage.success('删除成功')
    getList()
  }).catch(() => {})
}

function handleSubmit() {
  formRef.value.validate(valid => {
    if (valid) {
      const action = form.id ? updateRules(form) : addRules(form)
      action.then(() => {
        ElMessage.success(form.id ? '修改成功' : '新增成功')
        dialogVisible.value = false
        getList()
      })
    }
  })
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.action-bar {
  margin-bottom: 16px;
}
.table-card {
  background: #fff;
  padding: 16px;
  border-radius: 4px;
}
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin: 12px 0 8px;
  padding-left: 8px;
  border-left: 3px solid #409eff;
}
</style>
