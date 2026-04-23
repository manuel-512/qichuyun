<template>
  <div class="app-container">
    <!-- 顶部统计 -->
    <el-row :gutter="16" class="stats-row">
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <i class="el-icon-office-building stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">总楼栋</div>
              <div class="stat-value">{{ summary.totalBuildings || 0 }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <i class="el-icon-data-board stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">总面积</div>
              <div class="stat-value">{{ formatNumber(summary.totalArea) }}<small>㎡</small></div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card sold">
          <div class="stat-content">
            <i class="el-icon-sold-out stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">已售</div>
              <div class="stat-value">{{ summary.soldCount || 0 }}<small>间</small></div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card rented">
          <div class="stat-content">
            <i class="el-icon-user stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">已出租</div>
              <div class="stat-value">{{ summary.rentedCount || 0 }}<small>间</small></div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card empty">
          <div class="stat-content">
            <i class="el-icon-house stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">空置</div>
              <div class="stat-value">{{ summary.emptyCount || 0 }}<small>间</small></div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card gov">
          <div class="stat-content">
            <i class="el-icon-medal stat-icon"></i>
            <div class="stat-info">
              <div class="stat-label">政府回购</div>
              <div class="stat-value">{{ summary.govCount || 0 }}<small>间</small></div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选工具栏 -->
    <el-row :gutter="16" class="toolbar">
      <el-col :span="5">
        <el-input v-model="searchText" placeholder="搜索房源号/企业名称" clearable prefix-icon="Search" />
      </el-col>
      <el-col :span="4">
        <el-select v-model="filterBuilding" placeholder="楼栋筛选" clearable style="width:100%">
          <el-option v-for="b in buildings" :key="b.buildingId" :label="b.buildingName" :value="b.buildingId" />
        </el-select>
      </el-col>
      <el-col :span="4">
        <el-select v-model="filterFloor" placeholder="楼层筛选" clearable style="width:100%">
          <el-option v-for="f in allFloors" :key="f" :label="f + 'F'" :value="f" />
        </el-select>
      </el-col>
      <el-col :span="4">
        <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width:100%">
          <el-option label="空置" :value="0" />
          <el-option label="已售" :value="1" />
          <el-option label="已出租" :value="2" />
          <el-option label="政府回购" :value="3" />
        </el-select>
      </el-col>
      <el-col :span="7" style="text-align:right">
        <el-button @click="handleReset">重置</el-button>
        <el-button type="primary" :icon="Download" @click="handleExport">导出</el-button>
      </el-col>
    </el-row>

    <!-- 房源列表 -->
    <el-table :data="filteredUnits" v-loading="loading" stripe border>
      <el-table-column prop="unitName" label="房源号" width="120" />
      <el-table-column prop="buildingName" label="楼栋" width="120" />
      <el-table-column prop="floor" label="楼层" width="80">
        <template #default="{ row }">{{ row.floor }}F</template>
      </el-table-column>
      <el-table-column prop="area" label="面积(㎡)" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getStatusTagType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="buyerName" label="企业名称" min-width="200" show-overflow-tooltip />
      <el-table-column prop="statusDetail" label="备注" min-width="150" show-overflow-tooltip />
    </el-table>
  </div>
</template>

<script>
import { getBoardData } from '@/api/system/building'
import { Download } from '@element-plus/icons-vue'

export default {
  name: 'BuildingBoard',
  components: { Download },
  data() {
    return {
      loading: true,
      summary: {},
      buildings: [],
      searchText: '',
      filterBuilding: null,
      filterFloor: null,
      filterStatus: null
    }
  },

  computed: {
    allFloors() {
      const floors = new Set()
      this.buildings.forEach(b => {
        if (b.units) {
          b.units.forEach(u => floors.add(u.floor))
        }
      })
      return Array.from(floors).sort((a, b) => a - b)
    },

    filteredUnits() {
      let units = []

      // 扁平化所有房源
      this.buildings.forEach(building => {
        if (building.units) {
          building.units.forEach(unit => {
            units.push({
              ...unit,
              buildingName: building.buildingName
            })
          })
        }
      })

      // 楼栋筛选
      if (this.filterBuilding) {
        const building = this.buildings.find(b => b.buildingId === this.filterBuilding)
        if (building) {
          units = units.filter(u => u.buildingName === building.buildingName)
        }
      }

      // 楼层筛选
      if (this.filterFloor !== null && this.filterFloor !== '') {
        units = units.filter(u => u.floor === this.filterFloor)
      }

      // 状态筛选
      if (this.filterStatus !== null && this.filterStatus !== '') {
        units = units.filter(u => u.status === this.filterStatus)
      }

      // 搜索筛选
      if (this.searchText) {
        const keyword = this.searchText.toLowerCase()
        units = units.filter(u =>
          u.unitName?.toLowerCase().includes(keyword) ||
          u.buyerName?.toLowerCase().includes(keyword)
        )
      }

      return units
    }
  },

  mounted() {
    this.loadData()
  },

  methods: {
    async loadData() {
      this.loading = true
      try {
        const res = await getBoardData()
        if (res.data) {
          this.summary = res.data.summary || {}
          this.buildings = res.data.buildings || []
        }
      } catch (error) {
        console.error('加载数据失败:', error)
        this.$message.error('加载数据失败')
      } finally {
        this.loading = false
      }
    },

    handleReset() {
      this.searchText = ''
      this.filterBuilding = null
      this.filterFloor = null
      this.filterStatus = null
    },

    formatNumber(num) {
      if (!num) return '0'
      return Number(num).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
    },

    getStatusLabel(status) {
      const map = { 0: '空置', 1: '已售', 2: '已出租', 3: '政府回购', 4: '预留' }
      return map[status] || '未知'
    },

    getStatusTagType(status) {
      const map = { 0: 'success', 1: 'danger', 2: 'primary', 3: 'warning', 4: 'info' }
      return map[status] || ''
    },

    handleExport() {
      this.$message.info('导出功能开发中...')
    }
  }
}
</script>

<style scoped>
.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  cursor: pointer;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  font-size: 32px;
  color: #409eff;
}

.stat-card.sold .stat-icon {
  color: #f56c6c;
}

.stat-card.rented .stat-icon {
  color: #409eff;
}

.stat-card.empty .stat-icon {
  color: #67c23a;
}

.stat-card.gov .stat-icon {
  color: #e6a23c;
}

.stat-info {
  flex: 1;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.stat-value small {
  font-size: 14px;
  margin-left: 4px;
  font-weight: normal;
}

.toolbar {
  margin-bottom: 20px;
}
</style>
