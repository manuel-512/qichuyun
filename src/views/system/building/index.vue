<template>
  <div class="sales-board">
    <section class="board-toolbar">
      <div>
        <h2>项目销控看板</h2>
        <p>{{ sourceLabel }} · {{ summary.factoryCount || 0 }} 幢厂房 · {{ summary.dormCount || 0 }} 幢宿舍</p>
      </div>
      <div class="toolbar-actions">
        <el-input v-model="query.keyword" clearable placeholder="搜索幢号、房号、企业" class="search-input" :prefix-icon="Search" />
        <el-select v-model="query.status" clearable placeholder="状态" class="status-select">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button :icon="Upload" type="primary" @click="fileInput?.click()">导入</el-button>
        <el-button :icon="Download" @click="handleExport">导出</el-button>
        <el-button :icon="Clock" @click="openChangeDrawer">变更记录</el-button>
        <el-button :icon="Refresh" @click="loadBoard">刷新</el-button>
        <input ref="fileInput" type="file" accept=".xlsx,.xls" class="hidden-file" @change="handleFileChange" />
      </div>
    </section>

    <el-alert
      class="import-rule-alert"
      type="warning"
      show-icon
      title="导入前请确认标记对齐规则：▼、‖、⚡ 等标记必须通过左对齐/右对齐来对应相邻厂房；部分说明性信息会进入备注，可点击厂房内对应房号查看。"
    />

    <section class="metric-strip">
      <div v-for="item in metrics" :key="item.label" class="metric-item">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
      </div>
    </section>

    <section v-if="false" class="board-focus-panel">
      <div>
        <span>当前视图</span>
        <strong>{{ filteredFactories.length }} 幢厂房 · {{ dormitories.length }} 幢宿舍</strong>
      </div>
      <div>
        <span>数据来源</span>
        <strong>{{ sourceLabel }}</strong>
      </div>
      <div>
        <span>状态筛选</span>
        <strong>{{ query.status || '全部状态' }}</strong>
      </div>
    </section>

    <section class="legend-bar">
      <span class="legend-item">
        <i class="legend-swatch enterprise"></i>企业颜色：不同企业
      </span>
      <span class="legend-item">
        <i class="legend-swatch available"></i>白色：空置
      </span>
      <span class="legend-note">颜色不代表出售、出租等状态</span>
    </section>

    <main v-loading="loading" class="board-main">
      <section class="factory-grid">
        <article
          v-for="building in filteredFactories"
          :key="building.buildingId"
          class="building-tile"
          :class="dominantStatus(building)"
          @click="openBuilding(building)"
        >
          <header>
            <div>
              <strong>{{ building.buildingName }}</strong>
              <span>{{ formatArea(building.totalArea) }}㎡</span>
            </div>
            <el-tag size="small" effect="plain">{{ occupiedCount(building) }}/{{ building.spaces?.length || 0 }}</el-tag>
          </header>

          <div class="flag-row">
            <el-tooltip content="有地下室" placement="top" v-if="building.hasBasement === 1">
              <el-icon><OfficeBuilding /></el-icon>
            </el-tooltip>
            <el-tooltip content="可分割" placement="top" v-if="building.splittable === 1">
              <el-icon><Grid /></el-icon>
            </el-tooltip>
            <el-tooltip content="配电房" placement="top" v-if="building.hasPowerRoom === 1">
              <el-icon><Lightning /></el-icon>
            </el-tooltip>
            <el-tag
              v-if="hasRentSaleTag(building)"
              class="building-flag-tag"
              size="small"
              type="success"
              effect="plain"
            >可出租出售</el-tag>
          </div>

          <div class="unit-grid" :style="{ '--unit-rows': visibleSpaceRows(building).length || 1 }">
            <div
              v-for="row in visibleSpaceRows(building)"
              :key="row.level"
              class="unit-row"
              :style="{ '--unit-count': row.spaces.length }"
            >
              <button
                v-for="space in row.spaces"
                :key="space.spaceId || `${space.floorNo}-${space.unitName}`"
                class="unit-chip"
                :class="space.status"
                :style="buyerColorStyle(space)"
                @click.stop="openSpace(building, space)"
              >
                <span>{{ space.unitName }}</span>
              </button>
            </div>
          </div>

          <footer>
            <span>空置 {{ countStatus(building, 'available') }}</span>
            <span>已售 {{ countStatus(building, 'sold') }}</span>
            <span>出租 {{ countStatus(building, 'rented') }}</span>
            <span>预留 {{ countStatus(building, 'reserved') }}</span>
          </footer>
        </article>
      </section>

      <section class="dorm-section">
        <h3>宿舍楼</h3>
        <div class="dorm-list">
          <article v-for="building in dormitories" :key="building.buildingId" class="dorm-item" @click="openBuilding(building)">
            <div class="dorm-head">
              <strong>{{ building.buildingName }}</strong>
              <el-tag size="small" :type="statusTag(dominantStatus(building))">{{ statusLabel(dominantStatus(building)) }}</el-tag>
            </div>
            <span>{{ buildingDescription(building) || '暂无描述' }}</span>
          </article>
        </div>
      </section>
    </main>

    <el-drawer v-model="detailVisible" :title="activeBuilding?.buildingName || '楼栋详情'" size="560px">
      <template v-if="activeBuilding">
        <div class="detail-kpis">
          <div><span>面积</span><strong>{{ formatArea(activeBuilding.totalArea) }}㎡</strong></div>
          <div><span>房源</span><strong>{{ activeBuilding.spaces?.length || 0 }}</strong></div>
          <div><span>已售</span><strong>{{ countStatus(activeBuilding, 'sold') }}</strong></div>
          <div><span>空置</span><strong>{{ countStatus(activeBuilding, 'available') }}</strong></div>
        </div>

        <div class="detail-actions">
          <el-button size="small" type="primary" plain :disabled="isLegacySource" @click="openBuildingAreaEditor(activeBuilding)">编辑面积</el-button>
        </div>

        <div class="detail-flags">
          <el-tag v-if="activeBuilding.hasBasement === 1">有地下室</el-tag>
          <el-tag v-if="activeBuilding.splittable === 1" type="success">可分割</el-tag>
          <el-tag v-if="activeBuilding.hasPowerRoom === 1" type="warning">配电房</el-tag>
          <el-tag v-if="hasRentSaleTag(activeBuilding)" type="success" effect="plain">可出租出售</el-tag>
          <el-tag v-if="activeBuilding.buildingType === 1" type="info">宿舍</el-tag>
        </div>

        <p v-if="buildingDescription(activeBuilding)" class="building-desc">{{ buildingDescription(activeBuilding) }}</p>

        <el-table :data="activeBuilding.spaces || []" border height="540" @row-click="row => openSpace(activeBuilding, row)">
          <el-table-column prop="floorNo" label="楼层" width="70" align="center" />
          <el-table-column prop="unitName" label="房号/单元" width="100" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusTag(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="buyerName" label="企业/批次" min-width="120" show-overflow-tooltip />
          <el-table-column prop="statusText" label="备注" min-width="180" show-overflow-tooltip />
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="buildingVisible" title="编辑楼栋面积" width="420px">
      <el-form :model="buildingForm" label-width="88px">
        <el-form-item label="楼栋">
          <el-input :model-value="activeBuilding?.buildingName" disabled />
        </el-form-item>
        <el-form-item label="面积">
          <el-input-number
            v-model="buildingForm.totalArea"
            :min="0"
            :precision="2"
            :step="1"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-alert v-if="isLegacySource" type="warning" show-icon :closable="false" title="当前为旧表数据，请先导入到销控 v2 后再编辑。" />
        <el-button @click="buildingVisible = false">关闭</el-button>
        <el-button type="primary" :disabled="isLegacySource" @click="saveBuildingArea">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="spaceVisible" title="房源状态" width="560px">
      <el-form :model="spaceForm" label-width="92px">
        <el-form-item label="楼栋">
          <el-input :model-value="activeBuilding?.buildingName" disabled />
        </el-form-item>
        <el-form-item label="房号">
          <el-input v-model="spaceForm.unitName" :disabled="isLegacySource" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="spaceForm.status" :disabled="isLegacySource" style="width: 100%">
            <el-option v-for="item in editableStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="企业/批次">
          <el-input v-model="spaceForm.buyerName" :disabled="isLegacySource" />
        </el-form-item>
        <el-form-item label="颜色">
          <div class="color-editor">
            <el-color-picker v-model="spaceForm.fillColor" :disabled="isLegacySource" />
            <el-button size="small" :disabled="isLegacySource || !spaceForm.fillColor" @click="spaceForm.fillColor = ''">清除颜色</el-button>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="spaceForm.statusText" type="textarea" :rows="3" :disabled="isLegacySource" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-alert v-if="isLegacySource" type="warning" show-icon :closable="false" title="当前为旧表数据，请先导入到销控 v2 后再编辑。" />
        <el-button @click="spaceVisible = false">关闭</el-button>
        <el-button type="primary" :disabled="isLegacySource" @click="saveSpace">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewVisible" title="导入预览" width="900px">
      <div v-if="preview" class="preview-summary">
        <div><span>类型</span><strong>{{ preview.summary?.importType === 'area_detail' ? '面积更新' : '销控图' }}</strong></div>
        <div><span>厂房</span><strong>{{ preview.summary?.factoryCount || 0 }}</strong></div>
        <div><span>宿舍</span><strong>{{ preview.summary?.dormCount || 0 }}</strong></div>
        <div><span>房源</span><strong>{{ preview.summary?.spaceCount || 0 }}</strong></div>
        <div><span>问题</span><strong>{{ preview.issues?.length || 0 }}</strong></div>
      </div>
      <el-table :data="preview?.issues || []" border height="260" empty-text="未发现导入问题">
        <el-table-column prop="severity" label="级别" width="90" />
        <el-table-column prop="sourceCell" label="单元格" width="100" />
        <el-table-column prop="message" label="说明" min-width="360" show-overflow-tooltip />
        <el-table-column prop="rawText" label="原文" min-width="180" show-overflow-tooltip />
      </el-table>
      <template #footer>
        <el-button @click="previewVisible = false">取消</el-button>
        <el-button type="primary" :loading="committing" @click="commitImport">确认入库</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="changeVisible" title="销控变更记录" size="680px" @open="loadChanges">
      <div class="change-toolbar">
        <span>展示最近的导入、楼栋和房源字段变更</span>
        <el-button :icon="Refresh" :loading="changeLoading" size="small" @click="loadChanges">刷新</el-button>
      </div>
      <el-table v-loading="changeLoading" :data="changeLogs" border height="calc(100vh - 230px)" empty-text="暂无变更记录">
        <el-table-column label="操作人" prop="operatorName" width="110" show-overflow-tooltip />
        <el-table-column label="对象" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">
            {{ changeTarget(row) }}
          </template>
        </el-table-column>
        <el-table-column label="字段" prop="fieldLabel" width="110" show-overflow-tooltip />
        <el-table-column label="变更内容" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="old-value">{{ displayChangeValue(row.oldValue) }}</span>
            <span class="arrow">→</span>
            <span class="new-value">{{ displayChangeValue(row.newValue) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" prop="createTime" width="160" />
      </el-table>
      <div class="change-footer">
        <el-pagination
          v-model:current-page="changePage.pageNum"
          :page-size="changePage.pageSize"
          :total="changePage.total"
          layout="prev, pager, next"
          small
          @current-change="loadChanges"
        />
      </div>
    </el-drawer>
  </div>
</template>

<script setup name="SalesControlBoard">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { saveAs } from 'file-saver'
import { Clock, Download, Grid, Lightning, OfficeBuilding, Refresh, Search, Upload } from '@element-plus/icons-vue'
import {
  commitSalesControlImport,
  exportSalesControlBoard,
  getSalesControlBoard,
  listSalesControlChanges,
  previewSalesControlImport,
  updateSalesControlBuilding,
  updateSalesControlSpace
} from '@/api/system/salesControl'

const loading = ref(false)
const committing = ref(false)
const RENT_SALE_MARKER = '可出租出售'
const boardSource = ref('')
const summary = ref({})
const buildings = ref([])
const fileInput = ref(null)
const detailVisible = ref(false)
const buildingVisible = ref(false)
const spaceVisible = ref(false)
const previewVisible = ref(false)
const changeVisible = ref(false)
const changeLoading = ref(false)
const activeBuilding = ref(null)
const preview = ref(null)
const changeLogs = ref([])
let refreshTimer = null
const query = reactive({ keyword: '', status: '' })
const changePage = reactive({ pageNum: 1, pageSize: 20, total: 0 })
const buildingForm = reactive({
  buildingId: null,
  totalArea: 0
})
const spaceForm = reactive({
  spaceId: null,
  unitName: '',
  status: '',
  buyerName: '',
  statusText: '',
  fillColor: ''
})

const editableStatusOptions = [
  { value: 'available', label: '空置' },
  { value: 'sold', label: '已售' },
  { value: 'rented', label: '已出租' },
  { value: 'reserved', label: '预留' },
  { value: 'government_buyback', label: '政府回购' },
  { value: 'unknown', label: '未知' }
]

const statusOptions = [
  ...editableStatusOptions,
  { value: 'mixed', label: '混合' }
]

const factories = computed(() => buildings.value.filter(item => Number(item.buildingType) === 0))
const dormitories = computed(() => buildings.value.filter(item => Number(item.buildingType) === 1))
const isLegacySource = computed(() => boardSource.value === 'legacy_building')
const sourceLabel = computed(() => isLegacySource.value ? '旧销控表数据' : '销控 v2 数据')

const metrics = computed(() => [
  { label: '总面积', value: `${formatArea(summary.value.totalArea)}㎡` },
  { label: '房源数', value: summary.value.spaceCount || 0 },
  { label: '已售', value: summary.value.soldCount || 0 },
  { label: '空置', value: summary.value.availableCount || 0 },
  { label: '出租', value: summary.value.rentedCount || 0 },
  { label: '预留', value: summary.value.reservedCount || 0 },
  { label: '地下室', value: summary.value.basementCount || 0 },
  { label: '可分割', value: summary.value.splittableCount || 0 },
  { label: '配电房', value: summary.value.powerRoomCount || 0 }
])

const filteredFactories = computed(() => {
  const keyword = query.keyword.trim().toLowerCase()
  return factories.value.filter(building => {
    const spaces = building.spaces || []
    const matchStatus = !query.status || dominantStatus(building) === query.status || spaces.some(space => space.status === query.status)
    const matchKeyword = !keyword
      || String(building.buildingName || '').toLowerCase().includes(keyword)
      || String(building.description || '').toLowerCase().includes(keyword)
      || spaces.some(space => {
        return String(space.unitName || '').toLowerCase().includes(keyword)
          || String(space.buyerName || '').toLowerCase().includes(keyword)
          || String(space.statusText || '').toLowerCase().includes(keyword)
      })
    return matchStatus && matchKeyword
  })
})

async function loadBoard(silent = false) {
  if (!silent) loading.value = true
  try {
    const res = await getSalesControlBoard()
    summary.value = res.data?.summary || {}
    buildings.value = res.data?.buildings || []
    boardSource.value = res.data?.source || ''
  } finally {
    if (!silent) loading.value = false
  }
}

async function showBoardNotice() {
  await ElMessageBox.alert(
    '<div class="sales-board-notice">' +
      '<p>为保证销控看板识别准确，请先确认以下导入规则：</p>' +
      '<p>1. Excel 中的 ▼、‖、⚡ 等标记会按单元格对齐方式和相邻厂房识别；左对齐归左侧厂房，右对齐归右侧厂房，默认对齐优先归左侧邻近厂房。</p>' +
      '<p>2. 配电房等符号可以放在厂房区域旁边的分隔列，系统会按最近厂房归属识别。</p>' +
      '<p>3. 表格中的部分说明性信息会在备注中体现，例如出租给、销售备注、宿舍说明等。用户可点击对应厂房的对应房号查看详情。</p>' +
    '</div>',
    '销控看板导入规则确认',
    {
      confirmButtonText: '我已知晓',
      dangerouslyUseHTMLString: true,
      closeOnClickModal: false,
      closeOnPressEscape: false,
      showClose: false,
      customClass: 'sales-board-rule-box'
    }
  )
}

function openBuilding(building) {
  activeBuilding.value = building
  detailVisible.value = true
}

function openBuildingAreaEditor(building) {
  activeBuilding.value = building
  Object.assign(buildingForm, {
    buildingId: building.buildingId,
    totalArea: Number(building.totalArea || 0)
  })
  buildingVisible.value = true
}

function openSpace(building, space) {
  activeBuilding.value = building
  Object.assign(spaceForm, {
    spaceId: space.spaceId,
    unitName: space.unitName,
    status: space.status,
    buyerName: space.buyerName,
    statusText: space.statusText,
    fillColor: normalizeColor(space.fillColor)
  })
  spaceVisible.value = true
}

async function saveSpace() {
  await updateSalesControlSpace({
    ...spaceForm,
    fillColor: denormalizeColor(spaceForm.fillColor)
  })
  ElMessage.success('已保存')
  spaceVisible.value = false
  await loadBoard()
  if (changeVisible.value) {
    await loadChanges()
  }
}

async function saveBuildingArea() {
  await updateSalesControlBuilding({
    buildingId: buildingForm.buildingId,
    totalArea: buildingForm.totalArea
  })
  ElMessage.success('面积已保存')
  buildingVisible.value = false
  await loadBoard()
  const latest = buildings.value.find(item => item.buildingId === buildingForm.buildingId)
  if (latest) {
    activeBuilding.value = latest
  }
  if (changeVisible.value) {
    await loadChanges()
  }
}

async function handleFileChange(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  loading.value = true
  try {
    const res = await previewSalesControlImport(file)
    preview.value = res.data
    previewVisible.value = true
  } finally {
    loading.value = false
  }
}

async function commitImport() {
  if (!preview.value?.summary?.token) return
  committing.value = true
  try {
    await commitSalesControlImport({
      token: preview.value.summary.token,
      fileName: preview.value.fileName
    })
    ElMessage.success('导入完成')
    previewVisible.value = false
    await loadBoard()
    if (changeVisible.value) {
      await loadChanges()
    }
  } finally {
    committing.value = false
  }
}

async function handleExport() {
  const res = await exportSalesControlBoard()
  const blob = new Blob([res], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  saveAs(blob, '项目销控导出.xlsx')
}

function openChangeDrawer() {
  changeVisible.value = true
  changePage.pageNum = 1
}

async function loadChanges() {
  changeLoading.value = true
  try {
    const res = await listSalesControlChanges({
      pageNum: changePage.pageNum,
      pageSize: changePage.pageSize
    })
    changeLogs.value = res.rows || []
    changePage.total = Number(res.total || 0)
  } finally {
    changeLoading.value = false
  }
}

function visibleSpaces(building) {
  return (building.spaces || []).slice(0, 12)
}

function visibleSpaceRows(building) {
  const rows = new Map()
  visibleSpaces(building).forEach(space => {
    const unit = String(space.unitName || '')
    const level = /^\d{3}$/.test(unit) ? unit.slice(0, 1) : String(space.floorNo || 'other')
    if (!rows.has(level)) {
      rows.set(level, [])
    }
    rows.get(level).push(space)
  })
  return [...rows.entries()]
    .sort(([a], [b]) => sortValue(a) - sortValue(b))
    .map(([level, spaces]) => ({
      level,
      spaces: spaces.sort((a, b) => sortValue(a.unitName) - sortValue(b.unitName))
    }))
}

function sortValue(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : 999
}

function countStatus(building, status) {
  return (building.spaces || []).filter(space => space.status === status).length
}

function occupiedCount(building) {
  return countStatus(building, 'sold') + countStatus(building, 'rented') + countStatus(building, 'government_buyback')
}

function dominantStatus(building) {
  const spaces = building.spaces || []
  if (!spaces.length) return 'unknown'
  const statuses = new Set(spaces.map(space => space.status))
  if (statuses.size === 1) return [...statuses][0]
  if ([...statuses].every(status => ['sold', 'rented'].includes(status))) return 'sold'
  if (statuses.has('government_buyback')) return 'government_buyback'
  if (statuses.has('reserved')) return 'reserved'
  return 'mixed'
}

function buyerColorStyle(space) {
  const color = normalizeColor(space.fillColor)
  if (!color) return {}
  return { background: color }
}

function hasRentSaleTag(building) {
  return String(building?.description || '').includes(RENT_SALE_MARKER)
}

function buildingDescription(building) {
  return String(building?.description || '')
    .split(RENT_SALE_MARKER)
    .join('')
    .replace(/\s+/g, ' ')
    .trim()
}

function normalizeColor(color) {
  if (!color) return ''
  const text = String(color)
  if (text.startsWith('#')) return text
  if (text.length < 8) return ''
  return `#${text.slice(-6)}`
}

function denormalizeColor(color) {
  if (!color) return ''
  const text = String(color)
  if (/^#[0-9a-fA-F]{6}$/.test(text)) return `FF${text.slice(1).toUpperCase()}`
  if (/^[0-9a-fA-F]{8}$/.test(text)) return text.toUpperCase()
  return text
}

function statusLabel(status) {
  return statusOptions.find(item => item.value === status)?.label || '未知'
}

function statusTag(status) {
  const map = {
    available: 'success',
    sold: 'danger',
    rented: 'warning',
    reserved: 'info',
    government_buyback: 'info',
    mixed: ''
  }
  return map[status] || ''
}

function formatArea(value) {
  const num = Number(value || 0)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function changeTarget(row) {
  if (row.spaceName) return `${row.buildingName || row.targetName || '-'} ${row.spaceName}`
  return row.buildingName || row.targetName || '-'
}

function displayChangeValue(value) {
  return value === null || value === undefined || value === '' ? '空' : value
}

onMounted(async () => {
  await loadBoard()
  refreshTimer = window.setInterval(() => {
    loadBoard(true)
  }, 45000)
})

onBeforeUnmount(() => {
  if (refreshTimer) {
    window.clearInterval(refreshTimer)
  }
})
</script>

<style scoped>
.sales-board {
  min-height: calc(100vh - 84px);
  padding: 20px;
  background: #f4f6f8;
  color: #1f2937;
}

.board-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.board-toolbar h2 {
  margin: 0;
  font-size: 22px;
  line-height: 1.3;
}

.board-toolbar p {
  margin: 4px 0 0;
  color: #667085;
  font-size: 13px;
}

.import-rule-alert {
  margin-bottom: 14px;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.search-input { width: 240px; }
.status-select { width: 132px; }
.hidden-file { display: none; }

.metric-strip {
  display: grid;
  grid-template-columns: repeat(9, minmax(96px, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}

.metric-item {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px 14px;
}

.metric-item span {
  display: block;
  color: #667085;
  font-size: 12px;
  margin-bottom: 6px;
}

.metric-item strong {
  font-size: 19px;
  line-height: 1.2;
}

.legend-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  min-height: 38px;
  margin-bottom: 14px;
  color: #475467;
  font-size: 13px;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend-swatch {
  width: 18px;
  height: 12px;
  border-radius: 4px;
  display: inline-block;
  border: 1px solid #d0d5dd;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.48);
}

.legend-swatch.enterprise {
  background: linear-gradient(90deg, #dbeafe 0 33%, #fde68a 33% 66%, #bbf7d0 66% 100%);
}

.legend-swatch.available {
  background: #fff;
  border-color: #98a2b3;
}

.legend-note { color: #98a2b3; }

.board-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 16px;
}

.factory-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  grid-auto-rows: 294px;
  gap: 12px;
  align-content: start;
  align-items: stretch;
}

.building-tile {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-left: 5px solid #94a3b8;
  border-radius: 8px;
  padding: 12px;
  height: 100%;
  cursor: pointer;
  transition: box-shadow 0.18s ease, transform 0.18s ease;
  display: grid;
  grid-template-rows: auto 24px minmax(0, 1fr) auto;
  gap: 8px;
  overflow: hidden;
}

.building-tile:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
}

.building-tile.available,
.building-tile.sold,
.building-tile.rented,
.building-tile.reserved,
.building-tile.government_buyback,
.building-tile.unknown,
.building-tile.mixed {
  border-left-color: #d0d5dd;
}

.building-tile header,
.building-tile footer {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.building-tile header strong {
  display: block;
  font-size: 18px;
}

.building-tile header span,
.building-tile footer {
  color: #667085;
  font-size: 12px;
}

.building-tile footer {
  flex-wrap: wrap;
}

.flag-row {
  height: 24px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #475467;
}

.building-flag-tag {
  border-color: #75c79d;
  background: #f6fef9;
  color: #067647;
}

.unit-grid {
  display: grid;
  grid-template-rows: repeat(var(--unit-rows), minmax(0, 1fr));
  align-content: start;
  gap: 6px;
  margin: 0 0 4px;
  min-height: 0;
  overflow: hidden;
}

.unit-row {
  display: grid;
  grid-template-columns: repeat(var(--unit-count), minmax(0, 1fr));
  gap: 6px;
  min-width: 0;
}

.unit-chip {
  width: 100%;
  height: 100%;
  min-height: 28px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #f8fafc;
  color: #111827;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  overflow: hidden;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
}

.unit-chip span {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unit-chip.available {
  border-color: #d0d5dd;
  background: #fff;
  box-shadow: inset 0 0 0 1px #f2f4f7;
}
.unit-chip.sold,
.unit-chip.rented,
.unit-chip.reserved,
.unit-chip.government_buyback,
.unit-chip.unknown {
  border-color: #cbd5e1;
}

.dorm-section {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 14px;
  align-self: start;
}

.dorm-section h3 {
  margin: 0 0 10px;
  font-size: 16px;
}

.dorm-list {
  display: grid;
  gap: 10px;
}

.dorm-item {
  border: 1px solid #d9ead3;
  background: #f1f8ee;
  border-radius: 8px;
  padding: 10px;
  cursor: pointer;
}

.dorm-head {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}

.dorm-item strong,
.dorm-item span {
  display: block;
}

.dorm-item span {
  color: #4b5563;
  font-size: 12px;
  margin-top: 6px;
  line-height: 1.5;
}

.detail-kpis,
.preview-summary {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin-bottom: 14px;
}

.detail-kpis div,
.preview-summary div {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 10px;
}

.detail-kpis span,
.preview-summary span {
  display: block;
  color: #667085;
  font-size: 12px;
}

.detail-kpis strong,
.preview-summary strong {
  display: block;
  margin-top: 4px;
  font-size: 18px;
}

.detail-actions {
  display: flex;
  justify-content: flex-end;
  margin: -6px 0 12px;
}

.color-editor {
  display: flex;
  align-items: center;
  gap: 10px;
}

.detail-flags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.building-desc {
  color: #475467;
  line-height: 1.6;
  margin: 0 0 14px;
}

.change-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  color: #667085;
  font-size: 13px;
}

.old-value {
  color: #667085;
}

.new-value {
  color: #111827;
  font-weight: 600;
}

.arrow {
  padding: 0 8px;
  color: #98a2b3;
}

.change-footer {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}

@media (max-width: 1280px) {
  .metric-strip {
    grid-template-columns: repeat(3, 1fr);
  }
  .board-main {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .board-toolbar {
    align-items: stretch;
    flex-direction: column;
  }
  .toolbar-actions {
    justify-content: flex-start;
  }
  .search-input,
  .status-select {
    width: 100%;
  }
  .metric-strip {
    grid-template-columns: repeat(2, 1fr);
  }
}
.board-focus-panel {
  display: grid;
  grid-template-columns: 1.2fr 1fr 1fr;
  gap: 12px;
  margin: 0 0 12px;
}

.board-focus-panel div {
  padding: 14px 16px;
  border: 1px solid rgba(118, 86, 232, 0.12);
  border-radius: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfaff 100%);
  box-shadow: 0 8px 22px rgba(49, 39, 83, 0.045);
}

.board-focus-panel span {
  display: block;
  color: #81788d;
  font-size: 12px;
}

.board-focus-panel strong {
  display: block;
  margin-top: 8px;
  overflow: hidden;
  color: #2f2451;
  font-size: 17px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sales-board {
  background:
    radial-gradient(circle at 10% 0%, rgba(118, 86, 232, 0.08), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f4f3f8 100%);
}

.board-toolbar,
.import-rule-alert,
.metric-item,
.legend-bar,
.building-tile,
.dorm-section {
  border-color: #e8e5f1;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(49, 39, 83, 0.045);
}

.board-toolbar {
  background: linear-gradient(135deg, #ffffff 0%, #fbfaff 58%, #f4f0ff 100%);
}

.board-toolbar h2,
.metric-item strong,
.building-tile header strong,
.dorm-section h3 {
  color: #262033;
}

.board-toolbar p,
.metric-item span,
.legend-note,
.building-tile header span,
.building-tile footer,
.dorm-item span {
  color: #746d80;
}

.metric-strip {
  gap: 10px;
}

.metric-item {
  min-height: 78px;
  background: #fff;
}

.building-tile {
  background: linear-gradient(180deg, #ffffff 0%, #fffefe 100%);
  transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;
}

.building-tile:hover {
  border-color: rgba(118, 86, 232, 0.26);
  box-shadow: 0 14px 34px rgba(49, 39, 83, 0.08);
}

.unit-chip {
  border-radius: 8px;
  transition: transform .16s ease, box-shadow .16s ease;
}

.unit-chip:hover {
  transform: translateY(-1px);
  box-shadow: 0 5px 12px rgba(49, 39, 83, 0.12);
}

.dorm-item {
  border-radius: 14px;
  background: linear-gradient(180deg, #ffffff 0%, #f9f7ff 100%);
}

@media (max-width: 960px) {
  .board-focus-panel,
  .board-main {
    grid-template-columns: 1fr;
  }
}
</style>
