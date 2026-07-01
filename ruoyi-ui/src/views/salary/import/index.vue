<template>
  <div class="app-container">
    <!-- 上传区域 -->
    <div class="upload-card">
      <div class="upload-header">
        <el-icon :size="20" color="#2563EB"><Upload /></el-icon>
        <span>导入考勤表</span>
      </div>
      <div class="upload-body">
        <el-upload
          ref="uploadRef"
          class="upload-area"
          drag
          action=""
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="handleFileChange"
          :on-exceed="handleExceed"
        >
          <el-icon class="el-icon--upload" :size="40"><UploadFilled /></el-icon>
          <div class="el-upload__text">将Excel文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx / .xls 格式，文件大小不超过10MB</div>
          </template>
        </el-upload>
        <el-button type="primary" :loading="uploading" :disabled="!selectedFile" @click="handleImport" style="margin-top: 16px;">
          开始导入
        </el-button>
      </div>
    </div>

    <!-- 导入结果 -->
    <div v-if="importResult" class="result-card">
      <div class="result-header">导入结果</div>
      <div class="result-body">
        <div class="result-stats">
          <div class="stat-item stat-total">
            <span class="stat-num">{{ importResult.totalCount }}</span>
            <span class="stat-label">总人数</span>
          </div>
          <div class="stat-item stat-success">
            <span class="stat-num">{{ importResult.successCount }}</span>
            <span class="stat-label">成功</span>
          </div>
          <div class="stat-item stat-fail">
            <span class="stat-num">{{ importResult.failCount }}</span>
            <span class="stat-label">失败</span>
          </div>
        </div>
        <div v-if="importResult.failDetail" class="fail-detail">
          <div class="fail-title">失败明细：</div>
          <div class="fail-text">{{ importResult.failDetail }}</div>
        </div>
      </div>
    </div>

    <!-- 导入记录列表 -->
    <div class="log-card">
      <div class="log-header">导入记录</div>
      <el-table v-loading="logLoading" :data="logList" size="small">
        <el-table-column label="文件名" prop="fileName" show-overflow-tooltip />
        <el-table-column label="导入月份" prop="importMonth" width="100" />
        <el-table-column label="总人数" prop="totalCount" width="80" align="center" />
        <el-table-column label="成功" prop="successCount" width="70" align="center">
          <template #default="scope">
            <span style="color: #10B981;">{{ scope.row.successCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="失败" prop="failCount" width="70" align="center">
          <template #default="scope">
            <span :style="{ color: scope.row.failCount > 0 ? '#EF4444' : '#64748B' }">{{ scope.row.failCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作人" prop="operatorName" width="100" />
        <el-table-column label="导入时间" prop="createTime" width="170" />
      </el-table>
      <pagination
        v-show="logTotal > 0"
        :total="logTotal"
        v-model:page="logQuery.pageNum"
        v-model:limit="logQuery.pageSize"
        @pagination="getLogList"
      />
    </div>
  </div>
</template>

<script setup name="AttendanceImport">
import { importAttendanceExcel, listImportLog } from '@/api/salary/attendanceImport'
import { Upload, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const { proxy } = getCurrentInstance()

const uploadRef = ref()
const selectedFile = ref(null)
const uploading = ref(false)
const importResult = ref(null)

const logLoading = ref(false)
const logList = ref([])
const logTotal = ref(0)
const logQuery = reactive({
  pageNum: 1,
  pageSize: 10
})

/** 文件选择 */
function handleFileChange(file) {
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('文件大小不能超过10MB')
    uploadRef.value.clearFiles()
    selectedFile.value = null
    return
  }
  selectedFile.value = file.raw
}

/** 超出限制 */
function handleExceed(files) {
  uploadRef.value.clearFiles()
  const file = files[0]
  selectedFile.value = file
  uploadRef.value.handleStart(file)
}

/** 开始导入 */
function handleImport() {
  if (!selectedFile.value) return
  const formData = new FormData()
  formData.append('file', selectedFile.value)
  uploading.value = true
  importResult.value = null
  importAttendanceExcel(formData).then(res => {
    importResult.value = res.data
    proxy.$modal.msgSuccess('导入完成')
    uploadRef.value.clearFiles()
    selectedFile.value = null
    getLogList()
  }).catch(() => {
    proxy.$modal.msgError('导入失败，请检查文件格式')
  }).finally(() => {
    uploading.value = false
  })
}

/** 查询导入记录 */
function getLogList() {
  logLoading.value = true
  listImportLog(logQuery).then(res => {
    logList.value = res.rows
    logTotal.value = res.total
    logLoading.value = false
  })
}

getLogList()
</script>

<style scoped>
.upload-card, .result-card, .log-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.upload-header, .result-header, .log-header {
  font-size: 16px;
  font-weight: 600;
  color: #1E293B;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.upload-area {
  width: 100%;
}
.result-stats {
  display: flex;
  gap: 24px;
  margin-bottom: 16px;
}
.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 32px;
  border-radius: 8px;
  min-width: 100px;
}
.stat-num {
  font-size: 28px;
  font-weight: 700;
}
.stat-label {
  font-size: 13px;
  color: #64748B;
  margin-top: 4px;
}
.stat-total { background: #F1F5F9; }
.stat-total .stat-num { color: #334155; }
.stat-success { background: #ECFDF5; }
.stat-success .stat-num { color: #10B981; }
.stat-fail { background: #FEF2F2; }
.stat-fail .stat-num { color: #EF4444; }
.fail-detail {
  background: #FFFBEB;
  border: 1px solid #FDE68A;
  border-radius: 6px;
  padding: 12px 16px;
}
.fail-title {
  font-weight: 600;
  color: #92400E;
  margin-bottom: 4px;
}
.fail-text {
  color: #78350F;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .upload-card, .result-card, .log-card { padding: 14px; }
  .upload-header, .result-header, .log-header { font-size: 14px; }
  .result-stats { flex-direction: column; gap: 10px; }
  .stat-item { padding: 12px 16px; flex-direction: row; gap: 10px; min-width: unset; }
  .stat-num { font-size: 22px; }
  .stat-label { font-size: 12px; margin-top: 0; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .stat-item { padding: 14px 24px; }
  .stat-num { font-size: 24px; }
}
</style>
