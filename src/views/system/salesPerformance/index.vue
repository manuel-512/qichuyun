<template>
  <div class="app-container">
    <!-- 顶部工具栏 -->
    <el-row :gutter="16" class="toolbar">
      <el-col :span="4">
        <el-select v-model="selectedYear" placeholder="选择年份" @change="loadData">
          <el-option v-for="y in years" :key="y" :label="y + '年'" :value="y" />
        </el-select>
      </el-col>
      <el-col :span="20" style="text-align:right">
        <el-button type="primary" @click="handleEdit">设置目标</el-button>
      </el-col>
    </el-row>

    <!-- Tab切换 -->
    <el-tabs v-model="activeTab" @tab-click="loadData">
      <el-tab-pane label="成交面积" name="area"></el-tab-pane>
      <el-tab-pane label="成交金额" name="amount"></el-tab-pane>
    </el-tabs>

    <!-- 数据表格 -->
    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="userName" label="员工姓名" width="120" fixed />
      <el-table-column label="一季度" align="center">
        <el-table-column prop="q1Target" label="目标" width="100" />
        <el-table-column prop="q1Actual" label="完成" width="100" />
        <el-table-column label="完成率" width="100">
          <template #default="{ row }">{{ row.q1Rate }}%</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="二季度" align="center">
        <el-table-column prop="q2Target" label="目标" width="100" />
        <el-table-column prop="q2Actual" label="完成" width="100" />
        <el-table-column label="完成率" width="100">
          <template #default="{ row }">{{ row.q2Rate }}%</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="三季度" align="center">
        <el-table-column prop="q3Target" label="目标" width="100" />
        <el-table-column prop="q3Actual" label="完成" width="100" />
        <el-table-column label="完成率" width="100">
          <template #default="{ row }">{{ row.q3Rate }}%</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="四季度" align="center">
        <el-table-column prop="q4Target" label="目标" width="100" />
        <el-table-column prop="q4Actual" label="完成" width="100" />
        <el-table-column label="完成率" width="100">
          <template #default="{ row }">{{ row.q4Rate }}%</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="年度总计" align="center">
        <el-table-column prop="annualTarget" label="目标" width="120" />
        <el-table-column prop="annualActual" label="完成" width="120" />
        <el-table-column label="完成率" width="100">
          <template #default="{ row }">{{ row.annualRate }}%</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button type="text" size="small" @click="handleEditRow(row)">编辑</el-button>
          <el-button type="text" size="small" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="form.targetId ? '编辑目标' : '新增员工目标'" width="700px">
      <el-form :model="form" label-width="120px">
        <el-form-item label="员工" required>
          <el-select v-model="form.userId" placeholder="选择员工" :disabled="!!form.targetId" @change="handleUserChange" style="width:100%">
            <el-option v-for="u in userList" :key="u.userId" :label="u.userName" :value="u.userId" />
          </el-select>
        </el-form-item>

        <el-divider content-position="left">一季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q1AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q1AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">二季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q2AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q2AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">三季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q3AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q3AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">四季度目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.q4AreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.q4AmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">年度总目标</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="面积(㎡)">
              <el-input-number v-model="form.annualAreaTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额(万元)">
              <el-input-number v-model="form.annualAmountTarget" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { getSalesPerformanceData, getMarketingUsers, saveSalesTarget, deleteSalesTarget } from '@/api/system/salesPerformance'

export default {
  name: 'SalesPerformance',
  data() {
    return {
      loading: false,
      selectedYear: new Date().getFullYear(),
      years: [2024, 2025, 2026, 2027],
      activeTab: 'area',
      tableData: [],
      userList: [],
      dialogVisible: false,
      form: {}
    }
  },

  mounted() {
    this.loadUsers()
    this.loadData()
  },

  methods: {
    async loadUsers() {
      try {
        const res = await getMarketingUsers()
        this.userList = res.data || []
      } catch (error) {
        this.$message.error('加载员工列表失败')
      }
    },

    async loadData() {
      this.loading = true
      try {
        const res = await getSalesPerformanceData(this.selectedYear, this.activeTab)
        this.tableData = res.data || []
      } catch (error) {
        this.$message.error('加载数据失败')
      } finally {
        this.loading = false
      }
    },

    handleEdit() {
      this.form = {
        year: this.selectedYear,
        q1AreaTarget: 0,
        q2AreaTarget: 0,
        q3AreaTarget: 0,
        q4AreaTarget: 0,
        annualAreaTarget: 0,
        q1AmountTarget: 0,
        q2AmountTarget: 0,
        q3AmountTarget: 0,
        q4AmountTarget: 0,
        annualAmountTarget: 0
      }
      this.dialogVisible = true
    },

    handleEditRow(row) {
      this.form = { ...row, year: this.selectedYear }
      this.dialogVisible = true
    },

    handleUserChange(userId) {
      const user = this.userList.find(u => u.userId === userId)
      if (user) {
        this.form.userName = user.userName
      }
    },

    async handleSave() {
      if (!this.form.userId) {
        this.$message.warning('请选择员工')
        return
      }
      try {
        await saveSalesTarget(this.form)
        this.$message.success('保存成功')
        this.dialogVisible = false
        this.loadData()
      } catch (error) {
        console.error('保存失败:', error)
        this.$message.error(error.msg || error.message || '保存失败')
      }
    },

    handleDelete(row) {
      this.$confirm('确定删除该员工的销售目标吗?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          await deleteSalesTarget(row.targetId)
          this.$message.success('删除成功')
          this.loadData()
        } catch (error) {
          this.$message.error('删除失败')
        }
      })
    }
  }
}
</script>

<style scoped>
.toolbar {
  margin-bottom: 20px;
}
</style>
