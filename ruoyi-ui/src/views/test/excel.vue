<template>
  <div class="excel-test-container">
    <el-card>
      <template #header>
        <span>Excel处理测试页面</span>
      </template>

      <el-space direction="vertical" :size="20" style="width: 100%">
        <!-- 导入测试 -->
        <el-card shadow="hover">
          <template #header>Excel导入测试</template>
          <el-upload
            :auto-upload="false"
            :on-change="handleImport"
            accept=".xlsx,.xls"
            :show-file-list="false"
          >
            <el-button type="primary">选择Excel文件</el-button>
          </el-upload>
          <el-table v-if="importData.length" :data="importData" style="margin-top: 20px" max-height="300">
            <el-table-column
              v-for="(value, key) in importData[0]"
              :key="key"
              :prop="key"
              :label="key"
            />
          </el-table>
        </el-card>

        <!-- 导出测试 -->
        <el-card shadow="hover">
          <template #header>Excel导出测试</template>
          <el-button type="success" @click="handleExport">导出示例数据</el-button>
        </el-card>

        <!-- 颜色识别测试 -->
        <el-card shadow="hover">
          <template #header>Excel颜色识别测试</template>
          <el-upload
            :auto-upload="false"
            :on-change="handleColorImport"
            accept=".xlsx,.xls"
            :show-file-list="false"
          >
            <el-button type="warning">选择带颜色的Excel</el-button>
          </el-upload>
          <div v-if="colorData.length" style="margin-top: 20px">
            <div v-for="(row, i) in colorData" :key="i" style="display: flex; gap: 5px; margin-bottom: 5px">
              <div
                v-for="(cell, j) in row"
                :key="j"
                :style="{ backgroundColor: cell.color ? `#${cell.color}` : '#fff', padding: '5px', border: '1px solid #ddd' }"
              >
                {{ cell.value }}
              </div>
            </div>
          </div>
        </el-card>
      </el-space>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import ExcelUtil from '@/utils/excel'
import { ElMessage } from 'element-plus'

const importData = ref([])
const colorData = ref([])

const handleImport = async (file) => {
  try {
    const data = await ExcelUtil.importExcel(file.raw)
    importData.value = data
    ElMessage.success('导入成功')
  } catch (error) {
    ElMessage.error('导入失败')
  }
}

const handleExport = () => {
  const data = [
    { 姓名: '张三', 年龄: 25, 部门: '技术部' },
    { 姓名: '李四', 年龄: 30, 部门: '市场部' },
    { 姓名: '王五', 年龄: 28, 部门: '人事部' }
  ]
  ExcelUtil.exportExcel(data, '示例数据.xlsx')
  ElMessage.success('导出成功')
}

const handleColorImport = async (file) => {
  try {
    const data = await ExcelUtil.importWithColors(file.raw)
    colorData.value = data
    ElMessage.success('颜色识别成功')
  } catch (error) {
    ElMessage.error('颜色识别失败')
  }
}
</script>

<style scoped>
.excel-test-container {
  padding: 20px;
}
</style>
