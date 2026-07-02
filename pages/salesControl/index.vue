<template>
  <view class="sales-control-page">
    <view class="page-header">
      <view>
        <text class="page-title">销控看板</text>
        <text class="page-subtitle">{{ sourceText }} · 厂房{{ summary.factoryCount || 0 }}幢 · 宿舍{{ summary.dormCount || 0 }}幢</text>
      </view>
    </view>

    <view class="board-toolbar-actions">
      <button class="action-btn primary" :disabled="loading || importing" @click="chooseAndPreview">{{ importing ? '导入中' : '导入' }}</button>
      <button class="action-btn" :disabled="exporting" @click="handleExport">{{ exporting ? '导出中' : '导出' }}</button>
      <button class="action-btn" :disabled="changesLoading" @click="openChanges">变更记录</button>
      <button class="action-btn" :disabled="loading" @click="loadBoard">{{ loading ? '刷新中' : '刷新' }}</button>
    </view>

    <view class="summary-grid">
      <view v-for="item in metrics" :key="item.label" class="metric-item">
        <text class="metric-label">{{ item.label }}</text>
        <text class="metric-value">{{ item.value }}</text>
      </view>
    </view>

    <view class="import-rule-notice">
      <text class="notice-title">导入规则</text>
      <text class="notice-desc">导入前请确认 ▼、‖、⚡ 等标记通过左对齐/右对齐对应相邻厂房；说明性文字会进入备注，可点房号查看。</text>
    </view>

    <view class="filter-bar">
      <input v-model="keyword" class="search-input" placeholder="搜索幢号、房号、备注" confirm-type="search" />
      <view class="tabs">
        <text :class="['tab-item', activeTab === 'factory' ? 'active' : '']" @click="activeTab = 'factory'">厂房/展厅</text>
        <text :class="['tab-item', activeTab === 'dorm' ? 'active' : '']" @click="activeTab = 'dorm'">宿舍</text>
      </view>
      <scroll-view scroll-x class="status-scroll" show-scrollbar="false">
        <view class="status-filter-row">
          <text
            v-for="item in statusFilters"
            :key="item.value || 'all'"
            :class="['status-filter', statusFilter === item.value ? 'active' : '']"
            @click="statusFilter = item.value"
          >{{ item.label }}</text>
        </view>
      </scroll-view>
      <view class="legend-row">
        <view class="legend-item"><text class="legend-swatch enterprise"></text><text>企业颜色：不同企业</text></view>
        <view class="legend-item"><text class="legend-swatch available"></text><text>白色：空置</text></view>
        <text class="legend-note">颜色不代表出售、出租等状态</text>
      </view>
    </view>

    <view v-if="loading && !buildings.length" class="state-block">正在加载销控数据...</view>
    <view v-else-if="!visibleBuildings.length" class="state-block">暂无匹配房源</view>

    <view v-else class="building-list">
      <view v-for="building in visibleBuildings" :key="building.buildingId" class="building-item">
        <view class="building-head" @click="toggleBuilding(building)">
          <view class="building-main">
            <text class="building-name">{{ building.buildingName }}</text>
            <text class="building-meta">{{ formatArea(building.totalArea) }}㎡ · {{ building.spaces?.length || 0 }} 个房号</text>
            <view v-if="buildingBadges(building).length" class="building-badges">
              <text v-for="badge in buildingBadges(building)" :key="badge" class="building-badge">{{ badge }}</text>
            </view>
            <text v-if="buildingDescription(building)" class="building-desc">{{ buildingDescription(building) }}</text>
          </view>
          <view class="building-status">
            <text class="status-pill">{{ occupiedCount(building) }}/{{ building.spaces?.length || 0 }}</text>
            <text class="chevron">{{ activeBuildingId === building.buildingId ? '收起' : '详情' }}</text>
          </view>
        </view>

        <view class="space-preview">
          <view
            v-for="row in previewSpaceRows(building)"
            :key="row.level"
            class="space-row-line"
            :style="{ '--unit-count': row.spaces.length }"
          >
            <view
              v-for="space in row.spaces"
              :key="space.spaceId || `${row.level}-${space.unitName}`"
              :class="['space-chip', space.status || 'unknown']"
              :style="spaceColorStyle(space)"
              @click.stop="openSpaceEditor(building, space)"
            >
              <text>{{ displayRoom(building, space) }}</text>
            </view>
          </view>
        </view>

        <view class="building-footer">
          <text>空置 {{ countStatus(building, 'available') }}</text>
          <text>已售 {{ countStatus(building, 'sold') }}</text>
          <text>出租 {{ countStatus(building, 'rented') }}</text>
          <text>预留 {{ countStatus(building, 'reserved') }}</text>
        </view>

        <view v-if="activeBuildingId === building.buildingId" class="space-detail-list">
          <view class="detail-kpis">
            <view><text>面积</text><text>{{ formatArea(building.totalArea) }}㎡</text></view>
            <view><text>房源</text><text>{{ building.spaces?.length || 0 }}</text></view>
            <view><text>已售</text><text>{{ countStatus(building, 'sold') }}</text></view>
            <view><text>空置</text><text>{{ countStatus(building, 'available') }}</text></view>
          </view>
          <view class="detail-action-row">
            <button class="mini-btn" :disabled="isLegacySource" @click.stop="openBuildingEditor(building)">编辑楼栋</button>
            <text v-if="isLegacySource" class="legacy-tip">旧销控数据需先导入到销控 v2 后再编辑</text>
          </view>
          <view class="detail-unit-grid">
            <view
              v-for="row in spaceRows(building)"
              :key="row.level"
              class="space-row-line"
              :style="{ '--unit-count': row.spaces.length }"
            >
              <view
                v-for="space in row.spaces"
                :key="space.spaceId || `${row.level}-${space.unitName}`"
                :class="['space-chip', space.status || 'unknown']"
                :style="spaceColorStyle(space)"
                @click.stop="openSpaceEditor(building, space)"
              >
                <text>{{ displayRoom(building, space) }}</text>
              </view>
            </view>
          </view>
          <view v-for="space in displaySpaces(building)" :key="space.spaceId || space.unitName" class="space-row" @click.stop="openSpaceEditor(building, space)">
            <view>
              <text class="space-room">{{ displayRoom(building, space) }}</text>
              <text class="space-area">{{ formatArea(space.area) }}㎡</text>
            </view>
            <view class="space-side">
              <text :class="['status-text', space.status || 'unknown']">{{ statusLabel(space.status) }}</text>
              <text v-if="space.buyerName" class="buyer">{{ space.buyerName }}</text>
              <text v-if="space.statusText" class="remark">{{ space.statusText }}</text>
            </view>
          </view>
        </view>
      </view>
    </view>

    <view v-if="editorVisible" class="modal-mask" @click="closeEditor">
      <view class="modal-panel" @click.stop>
        <view class="modal-head">
          <text class="modal-title">{{ editorType === 'building' ? '编辑楼栋' : '编辑房源' }}</text>
          <text class="modal-close" @click="closeEditor">关闭</text>
        </view>

        <view v-if="editorType === 'building'" class="form-list">
          <text class="form-label">楼栋</text>
          <input class="form-input" :value="activeBuilding?.buildingName || ''" disabled />
          <text class="form-label">面积</text>
          <input v-model="buildingForm.totalArea" class="form-input" type="digit" placeholder="请输入楼栋面积" />
        </view>

        <view v-else class="form-list">
          <text class="form-label">房号</text>
          <input v-model="spaceForm.unitName" class="form-input" placeholder="请输入房号" />
          <text class="form-label">状态</text>
          <AppPickerField
            v-model="spaceForm.status"
            :options="statusOptions"
            title="选择房源状态"
            @change="handleStatusChange"
          >
            <view class="form-input picker-input">{{ statusLabel(spaceForm.status) }}</view>
          </AppPickerField>
          <text class="form-label">企业/客户</text>
          <input v-model="spaceForm.buyerName" class="form-input" placeholder="请输入企业或客户" />
          <text class="form-label">颜色</text>
          <AppPickerField
            v-model="spaceForm.fillColor"
            :options="colorPickerOptions"
            title="选择企业颜色"
          >
            <view class="form-input color-picker-input">
              <view class="color-picker-left">
                <text class="color-swatch" :style="selectedColorStyle"></text>
                <text>{{ selectedColorOption.label }}</text>
              </view>
              <text class="picker-arrow">›</text>
            </view>
          </AppPickerField>
          <text class="form-label">备注</text>
          <textarea v-model="spaceForm.statusText" class="form-textarea" placeholder="请输入状态备注" />
        </view>

        <button class="save-btn" :disabled="saving || isLegacySource" @click="saveEditor">{{ saving ? '保存中' : '保存' }}</button>
      </view>
    </view>

    <view v-if="previewVisible" class="modal-mask" @click="previewVisible = false">
      <view class="modal-panel" @click.stop>
        <view class="modal-head">
          <text class="modal-title">导入预览</text>
          <text class="modal-close" @click="previewVisible = false">关闭</text>
        </view>
        <view class="preview-grid">
          <view><text>{{ preview?.summary?.importType === 'area_detail' ? '面积更新' : '销控图' }}</text><text>类型</text></view>
          <view><text>{{ preview?.summary?.factoryCount || 0 }}</text><text>厂房</text></view>
          <view><text>{{ preview?.summary?.dormCount || 0 }}</text><text>宿舍</text></view>
          <view><text>{{ preview?.summary?.spaceCount || 0 }}</text><text>房源</text></view>
          <view><text>{{ preview?.issues?.length || 0 }}</text><text>问题</text></view>
        </view>
        <view v-if="previewIssues.length" class="change-list compact">
          <view v-for="(item, index) in previewIssues" :key="index" class="change-item">
            <text class="change-title">{{ item.severity || 'warning' }} · {{ item.sourceCell || '-' }}</text>
            <text class="change-desc">{{ item.message || item.rawText || '-' }}</text>
          </view>
        </view>
        <button class="save-btn" :disabled="committing" @click="commitImport">{{ committing ? '导入中' : '确认入库' }}</button>
      </view>
    </view>

    <view v-if="changesVisible" class="modal-mask" @click="changesVisible = false">
      <view class="modal-panel large" @click.stop>
        <view class="modal-head">
          <text class="modal-title">最近变更</text>
          <text class="modal-close" @click="changesVisible = false">关闭</text>
        </view>
        <view class="change-toolbar">
          <text>展示最近的导入、楼栋和房源字段变更</text>
          <button class="mini-btn" :disabled="changesLoading" @click="loadChanges">{{ changesLoading ? '刷新中' : '刷新' }}</button>
        </view>
        <view v-if="!changeLogs.length" class="state-block">暂无变更记录</view>
        <scroll-view v-else scroll-y class="change-scroll">
          <view v-for="item in changeLogs" :key="item.logId" class="change-item">
            <text class="change-title">{{ item.operatorName || '未知人员' }} · {{ item.fieldLabel || '销控' }}</text>
            <text class="change-target">{{ changeTarget(item) }}</text>
            <text class="change-desc">{{ displayChangeValue(item.oldValue) }} → {{ displayChangeValue(item.newValue) }}</text>
            <text class="change-time">{{ formatTime(item.createTime) }}</text>
          </view>
        </scroll-view>
        <view v-if="changePage.total > changePage.pageSize" class="change-pager">
          <button class="mini-btn" :disabled="changePage.pageNum <= 1 || changesLoading" @click="changePrev">上一页</button>
          <text>{{ changePage.pageNum }} / {{ changePageCount }}</text>
          <button class="mini-btn" :disabled="changePage.pageNum >= changePageCount || changesLoading" @click="changeNext">下一页</button>
        </view>
      </view>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'
import { chooseExcelFile, isCancelError } from '@/utils/ExcelFilePicker'
import {
  commitSalesControlImport,
  downloadSalesControlBoard,
  getSalesControlBoard,
  listSalesControlChanges,
  previewSalesControlImport,
  updateSalesControlBuilding,
  updateSalesControlSpace
} from '@/api/salesControl'

const RENT_SALE_MARKER = '可出租出售'

const loading = ref(false)
const boardSource = ref('')
const summary = ref({})
const buildings = ref([])
const keyword = ref('')
const activeTab = ref('factory')
const activeBuildingId = ref(null)
const statusFilter = ref('')
const importing = ref(false)
const exporting = ref(false)
const committing = ref(false)
const saving = ref(false)
const previewVisible = ref(false)
const changesVisible = ref(false)
const changesLoading = ref(false)
const preview = ref(null)
const changeLogs = ref([])
const changePage = ref({ pageNum: 1, pageSize: 20, total: 0 })
const editorVisible = ref(false)
const editorType = ref('space')
const activeBuilding = ref(null)
const buildingForm = ref({ buildingId: null, totalArea: '' })
const spaceForm = ref({ spaceId: null, unitName: '', status: 'available', buyerName: '', statusText: '', fillColor: '' })

const factories = computed(() => buildings.value.filter(item => Number(item.buildingType) === 0))
const dormitories = computed(() => buildings.value.filter(item => Number(item.buildingType) === 1))
const sourceText = computed(() => boardSource.value === 'legacy_building' ? '旧销控数据' : '销控数据')
const isLegacySource = computed(() => boardSource.value === 'legacy_building')
const previewIssues = computed(() => (preview.value?.issues || []).slice(0, 8))
const changePageCount = computed(() => Math.max(1, Math.ceil(Number(changePage.value.total || 0) / changePage.value.pageSize)))

const metrics = computed(() => [
  { label: '总面积', value: `${formatArea(summary.value.totalArea)}㎡` },
  { label: '厂房', value: summary.value.factoryCount || 0 },
  { label: '宿舍', value: summary.value.dormCount || 0 },
  { label: '已售', value: summary.value.soldCount || 0 },
  { label: '出租', value: summary.value.rentedCount || 0 },
  { label: '预留', value: summary.value.reservedCount || 0 },
  { label: '配电房', value: summary.value.powerRoomCount || 0 },
  { label: '地下室', value: summary.value.basementCount || 0 },
  { label: '可分割', value: summary.value.splittableCount || 0 }
])

const statusFilters = [
  { value: '', label: '全部' },
  { value: 'available', label: '空置' },
  { value: 'sold', label: '已售' },
  { value: 'rented', label: '出租' },
  { value: 'reserved', label: '预留' },
  { value: 'government_buyback', label: '回购' },
  { value: 'unknown', label: '未知' }
]

const statusOptions = [
  { value: 'available', label: '空置' },
  { value: 'sold', label: '已售' },
  { value: 'rented', label: '已出租' },
  { value: 'reserved', label: '预留' },
  { value: 'government_buyback', label: '政府回购' },
  { value: 'unknown', label: '未知' }
]

const baseColorOptions = [
  { value: '', label: '无颜色（白色）' },
  { value: '#EF4444', label: '红色' },
  { value: '#F97316', label: '橙色' },
  { value: '#F59E0B', label: '黄色' },
  { value: '#22C55E', label: '绿色' },
  { value: '#06B6D4', label: '青色' },
  { value: '#3B82F6', label: '蓝色' },
  { value: '#8B5CF6', label: '紫色' },
  { value: '#EC4899', label: '粉色' },
  { value: '#64748B', label: '灰色' }
]

const statusPickerIndex = computed(() => {
  const index = statusOptions.findIndex(item => item.value === spaceForm.value.status)
  return index >= 0 ? index : 0
})

const colorPickerOptions = computed(() => {
  const color = normalizeColor(spaceForm.value.fillColor)
  if (!color || baseColorOptions.some(item => item.value.toLowerCase() === color.toLowerCase())) {
    return baseColorOptions
  }
  return [{ value: color, label: `当前颜色 ${color}` }, ...baseColorOptions]
})

const selectedColorOption = computed(() => {
  const color = normalizeColor(spaceForm.value.fillColor)
  return colorPickerOptions.value.find(item => item.value.toLowerCase() === color.toLowerCase())
    || baseColorOptions[0]
})

const selectedColorStyle = computed(() => {
  const color = normalizeColor(spaceForm.value.fillColor)
  return color ? { backgroundColor: color } : {}
})

const currentBuildings = computed(() => activeTab.value === 'dorm' ? dormitories.value : factories.value)
const visibleBuildings = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  return currentBuildings.value.filter(building => {
    const spaces = building.spaces || []
    const matchStatus = !statusFilter.value || spaces.some(space => space.status === statusFilter.value)
    const matchKeyword = !key
      || String(building.buildingName || '').toLowerCase().includes(key)
      || String(building.description || '').toLowerCase().includes(key)
      || spaces.some(space => {
        return String(space.unitName || '').toLowerCase().includes(key)
          || String(space.statusText || '').toLowerCase().includes(key)
          || String(space.buyerName || '').toLowerCase().includes(key)
      })
    return matchStatus && matchKeyword
  })
})

async function loadBoard() {
  loading.value = true
  try {
    const res = await getSalesControlBoard()
    const data = res.data || {}
    summary.value = data.summary || {}
    buildings.value = data.buildings || []
    boardSource.value = data.source || ''
  } finally {
    loading.value = false
    uni.stopPullDownRefresh()
  }
}

function toggleBuilding(building) {
  activeBuildingId.value = activeBuildingId.value === building.buildingId ? null : building.buildingId
}

function openBuildingEditor(building) {
  if (isLegacySource.value) return
  activeBuilding.value = building
  editorType.value = 'building'
  buildingForm.value = {
    buildingId: building.buildingId,
    totalArea: String(building.totalArea || '')
  }
  editorVisible.value = true
}

function openSpaceEditor(building, space) {
  if (isLegacySource.value) return
  activeBuilding.value = building
  editorType.value = 'space'
  spaceForm.value = {
    spaceId: space.spaceId,
    unitName: space.unitName || '',
    status: space.status || 'available',
    buyerName: space.buyerName || '',
    statusText: space.statusText || '',
    fillColor: normalizeColor(space.fillColor)
  }
  editorVisible.value = true
}

function closeEditor() {
  editorVisible.value = false
}

function handleStatusChange(e) {
  const index = Number(e.detail.value || 0)
  spaceForm.value.status = statusOptions[index]?.value || 'available'
}

async function saveEditor() {
  saving.value = true
  try {
    if (editorType.value === 'building') {
      await updateSalesControlBuilding({
        buildingId: buildingForm.value.buildingId,
        totalArea: Number(buildingForm.value.totalArea || 0)
      })
    } else {
      await updateSalesControlSpace({
        ...spaceForm.value,
        fillColor: denormalizeColor(spaceForm.value.fillColor)
      })
    }
    uni.showToast({ title: '已保存', icon: 'success' })
    editorVisible.value = false
    await loadBoard()
    await loadChanges(true)
  } finally {
    saving.value = false
  }
}

function displaySpaces(building) {
  const spaces = building.spaces || []
  if (Number(building.buildingType) !== 1) return spaces
  return spaces.filter(space => !!normalizeColor(space.fillColor))
}

function spaceRows(building, limit = 0) {
  const sourceSpaces = displaySpaces(building)
  const spaces = limit > 0 ? sourceSpaces.slice(0, limit) : sourceSpaces
  const rows = new Map()
  spaces.forEach(space => {
    const unit = String(space.unitName || '')
    const level = /^\d{3}$/.test(unit) ? unit.slice(0, 1) : String(space.floorNo || 'other')
    if (!rows.has(level)) {
      rows.set(level, [])
    }
    rows.get(level).push(space)
  })
  return [...rows.entries()]
    .sort(([a], [b]) => sortValue(a) - sortValue(b))
    .map(([level, rowSpaces]) => ({
      level,
      spaces: rowSpaces.sort((a, b) => sortValue(a.unitName) - sortValue(b.unitName))
    }))
}

function previewSpaceRows(building) {
  return spaceRows(building, 16)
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

function buildingBadges(building) {
  const badges = []
  if (Number(building.hasPowerRoom) === 1) badges.push('配电房')
  if (Number(building.hasBasement) === 1) badges.push('地下室')
  if (Number(building.splittable) === 1) badges.push('可分割')
  if (hasRentSaleTag(building)) badges.push(RENT_SALE_MARKER)
  return badges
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

function displayRoom(building, space) {
  const code = String(building.buildingCode || '')
  if (code.startsWith('D')) {
    return `${code.replace('D', '')}-${space.unitName}`
  }
  return space.unitName
}

function statusLabel(status) {
  return statusOptions.find(item => item.value === status)?.label || (status === 'mixed' ? '混合' : '未知')
}

async function chooseAndPreview() {
  importing.value = true
  try {
    const file = await chooseExcelFile()
    const res = await previewSalesControlImport(file.path)
    preview.value = res.data
    previewVisible.value = true
  } catch (e) {
    if (!isCancelError(e)) {
      uni.showToast({ title: e?.message || '导入预览失败', icon: 'none' })
    }
  } finally {
    importing.value = false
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
    uni.showToast({ title: '导入完成', icon: 'success' })
    previewVisible.value = false
    preview.value = null
    await loadBoard()
    await loadChanges(true)
  } finally {
    committing.value = false
  }
}

async function handleExport() {
  exporting.value = true
  try {
    const filePath = await downloadSalesControlBoard()
    if (!filePath) return
    uni.openDocument({
      filePath,
      fileType: 'xlsx',
      showMenu: true,
      fail: () => uni.showToast({ title: '文件已导出，打开失败', icon: 'none' })
    })
  } finally {
    exporting.value = false
  }
}

async function openChanges() {
  changesVisible.value = true
  changePage.value.pageNum = 1
  await loadChanges()
}

async function loadChanges(silent = false) {
  if (!silent) changesLoading.value = true
  try {
    const res = await listSalesControlChanges({
      pageNum: changePage.value.pageNum,
      pageSize: changePage.value.pageSize
    })
    changeLogs.value = res.rows || res.data || []
    changePage.value.total = Number(res.total || changeLogs.value.length || 0)
  } finally {
    if (!silent) changesLoading.value = false
  }
}

async function changePrev() {
  if (changePage.value.pageNum <= 1) return
  changePage.value.pageNum -= 1
  await loadChanges()
}

async function changeNext() {
  if (changePage.value.pageNum >= changePageCount.value) return
  changePage.value.pageNum += 1
  await loadChanges()
}

function changeTarget(row) {
  if (row.spaceName) return `${row.buildingName || row.targetName || '-'} ${row.spaceName}`
  return row.buildingName || row.targetName || '-'
}

function displayChangeValue(value) {
  return value === null || value === undefined || value === '' ? '空' : value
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
  const text = String(color).trim()
  if (/^#[0-9a-fA-F]{6}$/.test(text)) return `FF${text.slice(1).toUpperCase()}`
  if (/^[0-9a-fA-F]{8}$/.test(text)) return text.toUpperCase()
  return text
}

function spaceColorStyle(space) {
  const color = normalizeColor(space.fillColor)
  return color ? { backgroundColor: color } : {}
}

function formatArea(value) {
  const num = Number(value || 0)
  return num.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

onLoad(loadBoard)
onShow(() => {
  if (buildings.value.length) loadBoard()
})
onPullDownRefresh(loadBoard)
</script>

<style lang="scss" scoped>
.sales-control-page {
  min-height: 100vh;
  padding: 28rpx;
  background: #f5f7fb;
  color: #172033;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20rpx;
  margin-bottom: 16rpx;
}

.page-title {
  display: block;
  font-size: 42rpx;
  font-weight: 800;
  line-height: 1.25;
}

.page-subtitle {
  display: block;
  margin-top: 8rpx;
  color: #667085;
  font-size: 24rpx;
}

.refresh-btn {
  margin: 0;
  height: 64rpx;
  line-height: 64rpx;
  padding: 0 24rpx;
  border-radius: 12rpx;
  background: #111827;
  color: #fff;
  font-size: 24rpx;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 10rpx;
  max-width: 420rpx;
}

.board-toolbar-actions {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10rpx;
  margin-bottom: 22rpx;
}

.action-btn,
.mini-btn {
  margin: 0;
  height: 58rpx;
  line-height: 58rpx;
  padding: 0 18rpx;
  border-radius: 12rpx;
  background: #fff;
  color: #334155;
  border: 1rpx solid #d0d5dd;
  font-size: 22rpx;
  font-weight: 800;
}

.board-toolbar-actions .action-btn {
  width: 100%;
  padding: 0 8rpx;
  font-size: 22rpx;
}

.action-btn.primary {
  background: #2563eb;
  color: #fff;
  border-color: #2563eb;
}

.action-btn.dark {
  background: #111827;
  color: #fff;
  border-color: #111827;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14rpx;
  margin-bottom: 22rpx;
}

.metric-item {
  padding: 18rpx;
  border: 1px solid #e5e7eb;
  border-radius: 12rpx;
  background: #fff;
}

.metric-label {
  display: block;
  color: #667085;
  font-size: 22rpx;
}

.metric-value {
  display: block;
  margin-top: 8rpx;
  font-size: 30rpx;
  font-weight: 800;
}

.import-rule-notice {
  display: flex;
  gap: 14rpx;
  padding: 18rpx 20rpx;
  margin-bottom: 22rpx;
  border: 1rpx solid #fed7aa;
  border-radius: 12rpx;
  background: #fff7ed;
}

.notice-title {
  flex-shrink: 0;
  color: #9a3412;
  font-size: 23rpx;
  font-weight: 900;
}

.notice-desc {
  color: #9a3412;
  font-size: 22rpx;
  line-height: 1.45;
}

.filter-bar {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-bottom: 20rpx;
}

.search-input {
  height: 72rpx;
  padding: 0 24rpx;
  border: 1px solid #d0d5dd;
  border-radius: 12rpx;
  background: #fff;
  font-size: 26rpx;
}

.tabs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  height: 72rpx;
  padding: 6rpx;
  border-radius: 14rpx;
  background: #e9eef5;
}

.tab-item {
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10rpx;
  color: #667085;
  font-size: 26rpx;
  font-weight: 700;
}

.tab-item.active {
  background: #fff;
  color: #111827;
  box-shadow: 0 4rpx 12rpx rgba(15, 23, 42, 0.08);
}

.status-scroll {
  width: 100%;
  white-space: nowrap;
}

.status-filter-row {
  display: inline-flex;
  gap: 12rpx;
  padding-bottom: 2rpx;
}

.status-filter {
  flex-shrink: 0;
  padding: 12rpx 20rpx;
  border: 1rpx solid #d0d5dd;
  border-radius: 999rpx;
  background: #fff;
  color: #475467;
  font-size: 24rpx;
  font-weight: 700;
}

.status-filter.active {
  border-color: #111827;
  background: #111827;
  color: #fff;
}

.legend-row {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx 22rpx;
  color: #667085;
  font-size: 22rpx;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.legend-swatch {
  width: 20rpx;
  height: 20rpx;
  border-radius: 6rpx;
  border: 1rpx solid #cbd5e1;
}

.legend-swatch.enterprise {
  background: linear-gradient(135deg, #93c5fd 0%, #93c5fd 48%, #fbbf24 50%, #fbbf24 100%);
  border-color: #94a3b8;
}

.legend-swatch.available { background: #fff; }

.legend-note {
  color: #98a2b3;
}

.state-block {
  padding: 80rpx 20rpx;
  color: #667085;
  text-align: center;
  font-size: 26rpx;
}

.building-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.building-item {
  border: 1px solid #e5e7eb;
  border-radius: 14rpx;
  background: #fff;
  overflow: hidden;
}

.building-head {
  display: flex;
  justify-content: space-between;
  gap: 16rpx;
  padding: 22rpx;
}

.building-main {
  min-width: 0;
}

.building-name {
  display: block;
  font-size: 30rpx;
  font-weight: 800;
}

.building-meta {
  display: block;
  margin-top: 8rpx;
  color: #667085;
  font-size: 23rpx;
}

.building-desc {
  display: block;
  margin-top: 10rpx;
  color: #475467;
  font-size: 22rpx;
  line-height: 1.4;
}

.building-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 12rpx;
}

.building-badge {
  padding: 4rpx 10rpx;
  border: 1rpx solid #fed7aa;
  border-radius: 8rpx;
  background: #fff7ed;
  color: #9a3412;
  font-size: 20rpx;
  font-weight: 700;
  line-height: 1.3;
}

.building-status {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8rpx;
  flex-shrink: 0;
}

.status-pill {
  padding: 6rpx 14rpx;
  border-radius: 999rpx;
  background: #eef2ff;
  color: #3730a3;
  font-size: 22rpx;
  font-weight: 700;
}

.chevron {
  color: #2563eb;
  font-size: 22rpx;
}

.space-preview {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 0 22rpx 22rpx;
}

.space-row-line {
  display: grid;
  grid-template-columns: repeat(var(--unit-count), minmax(0, 1fr));
  gap: 10rpx;
  min-width: 0;
}

.space-chip {
  height: 48rpx;
  border: 1px solid #cbd5e1;
  border-radius: 8rpx;
  background: #f8fafc;
  color: #111827;
  font-size: 22rpx;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  overflow: hidden;
}

.space-chip text {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.space-chip.available {
  background: #fff;
  box-shadow: inset 0 0 0 1rpx #f2f4f7;
}

.space-chip.sold,
.space-chip.rented,
.space-chip.reserved,
.space-chip.government_buyback,
.space-chip.unknown {
  border-color: #cbd5e1;
}

.building-footer {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx 18rpx;
  padding: 0 22rpx 20rpx;
  color: #667085;
  font-size: 21rpx;
}

.space-detail-list {
  border-top: 1px solid #eef2f7;
}

.detail-kpis {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10rpx;
  padding: 18rpx 22rpx 0;
}

.detail-kpis > view {
  padding: 14rpx 8rpx;
  border-radius: 12rpx;
  background: #f8fafc;
  text-align: center;
}

.detail-kpis text:first-child {
  display: block;
  color: #667085;
  font-size: 20rpx;
  font-weight: 800;
}

.detail-kpis text:last-child {
  display: block;
  margin-top: 6rpx;
  color: #111827;
  font-size: 24rpx;
  font-weight: 900;
}

.detail-action-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14rpx;
  padding: 18rpx 22rpx;
  background: #f8fafc;
}

.detail-unit-grid {
  display: flex;
  flex-direction: column;
  gap: 10rpx;
  padding: 18rpx 22rpx;
  border-top: 1rpx solid #eef2f7;
}

.legacy-tip {
  color: #b45309;
  font-size: 21rpx;
  line-height: 1.35;
  text-align: right;
}

.space-row {
  display: flex;
  justify-content: space-between;
  gap: 18rpx;
  padding: 20rpx 22rpx;
  border-top: 1px solid #f1f5f9;
}

.space-room {
  display: block;
  font-size: 27rpx;
  font-weight: 800;
}

.space-area {
  display: block;
  margin-top: 6rpx;
  color: #667085;
  font-size: 22rpx;
}

.space-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6rpx;
  max-width: 56%;
}

.status-text {
  font-size: 23rpx;
  font-weight: 800;
}

.status-text.available { color: #16a34a; }
.status-text.sold { color: #dc2626; }
.status-text.rented { color: #d97706; }
.status-text.reserved { color: #2563eb; }

.buyer {
  color: #0f172a;
  font-size: 22rpx;
  font-weight: 700;
  line-height: 1.35;
  text-align: right;
}

.remark {
  color: #667085;
  font-size: 22rpx;
  line-height: 1.35;
  text-align: right;
}

.modal-mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: flex-end;
  background: rgba(15, 23, 42, 0.42);
}

.modal-panel {
  width: 100%;
  max-height: 82vh;
  padding: 28rpx;
  border-radius: 28rpx 28rpx 0 0;
  background: #fff;
  box-sizing: border-box;
  overflow-y: auto;
}

.modal-panel.large {
  max-height: 88vh;
}

.modal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18rpx;
  margin-bottom: 24rpx;
}

.modal-title {
  font-size: 32rpx;
  color: #111827;
  font-weight: 900;
}

.modal-close {
  color: #2563eb;
  font-size: 24rpx;
  font-weight: 800;
}

.form-list {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.form-label {
  color: #475467;
  font-size: 23rpx;
  font-weight: 800;
}

.form-input,
.form-textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1rpx solid #d0d5dd;
  border-radius: 14rpx;
  background: #f8fafc;
  color: #111827;
  font-size: 26rpx;
}

.form-input {
  height: 76rpx;
  padding: 0 22rpx;
}

.picker-input {
  display: flex;
  align-items: center;
}

.color-picker-input {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.color-picker-left {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 14rpx;
}

.color-picker-left text:last-child {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.color-swatch {
  width: 34rpx;
  height: 34rpx;
  flex-shrink: 0;
  border: 1rpx solid #cbd5e1;
  border-radius: 10rpx;
  background: #fff;
  box-shadow: inset 0 0 0 1rpx #f1f5f9;
}

.picker-arrow {
  flex-shrink: 0;
  color: #94a3b8;
  font-size: 36rpx;
  line-height: 1;
}

.form-textarea {
  min-height: 150rpx;
  padding: 20rpx 22rpx;
}

.save-btn {
  margin-top: 28rpx;
  height: 78rpx;
  line-height: 78rpx;
  border-radius: 16rpx;
  background: #111827;
  color: #fff;
  font-size: 27rpx;
  font-weight: 900;
}

.preview-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12rpx;
  margin-bottom: 20rpx;
}

.preview-grid > view {
  padding: 18rpx 8rpx;
  border-radius: 14rpx;
  background: #f8fafc;
  text-align: center;
}

.preview-grid text:first-child {
  display: block;
  color: #111827;
  font-size: 30rpx;
  font-weight: 900;
}

.preview-grid text:last-child {
  display: block;
  margin-top: 6rpx;
  color: #667085;
  font-size: 21rpx;
  font-weight: 800;
}

.change-scroll {
  max-height: 66vh;
}

.change-toolbar,
.change-pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 12rpx;
}

.change-toolbar text,
.change-pager text {
  color: #667085;
  font-size: 22rpx;
  line-height: 1.4;
}

.change-pager {
  margin-top: 18rpx;
  margin-bottom: 0;
}

.change-list.compact {
  max-height: 360rpx;
  overflow: hidden;
}

.change-item {
  padding: 18rpx 0;
  border-bottom: 1rpx solid #eef2f7;
}

.change-title {
  display: block;
  color: #111827;
  font-size: 25rpx;
  font-weight: 900;
}

.change-target,
.change-desc,
.change-time {
  display: block;
  margin-top: 7rpx;
  color: #667085;
  font-size: 22rpx;
  line-height: 1.35;
}

.change-desc {
  color: #334155;
}
</style>
