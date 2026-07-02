<template>
  <div class="app-container factory-leads-page">
    <section class="lead-filter-panel">
      <div class="panel-heading">
        <div>
          <h2>AI厂房获客 <el-tag class="ai-badge" size="small" effect="light">AI</el-tag></h2>
          <p>选择厂房地址、半径和所属行业后，按地图半径筛选周边企业。</p>
        </div>
        <div class="panel-actions">
          <el-tag type="success" effect="light">地图半径获客</el-tag>
          <el-button plain type="primary" @click="openMoreAddressSearch">使用指南</el-button>
        </div>
      </div>

      <div class="lead-radar-strip">
        <div>
          <span>覆盖企业</span>
          <strong>{{ leadRows.length }}</strong>
          <small>{{ hasFiltered ? '当前筛选结果' : '等待筛选' }}</small>
        </div>
        <div>
          <span>已识别行业</span>
          <strong>{{ selectedIndustryNames.length }}</strong>
          <small>关键词 {{ selectedKeywords.length }}</small>
        </div>
        <div>
          <span>高意向线索</span>
          <strong>{{ highPotentialCount }}</strong>
          <small>AI/距离综合判断</small>
        </div>
        <div>
          <span>待AI分析</span>
          <strong>{{ pendingAnalysisCount }}</strong>
          <small>{{ formatDistance(queryForm.radius) }} 半径</small>
        </div>
      </div>

      <el-row :gutter="12" class="filter-row">
        <el-col :xs="24" :sm="24" :md="9" :lg="8">
          <label class="field-label">厂房地址</label>
          <div class="address-box">
            <el-input
              v-model="queryForm.address"
              placeholder="请输入厂房、园区或区域名称"
              clearable
              @input="handleAddressInput"
              @focus="handleAddressInput"
            >
              <template #prefix>
                <el-icon><Location /></el-icon>
              </template>
            </el-input>
            <button class="locate-btn" type="button" title="定位地址" @click="locateAddress">
              <el-icon><Position /></el-icon>
            </button>
            <div v-if="addressSuggestions.length" class="address-suggestion-panel">
              <button
                v-for="item in addressSuggestions"
                :key="item.id"
                class="address-suggestion-item"
                type="button"
                @mousedown.prevent="selectAddress(item)"
              >
                <el-icon><Location /></el-icon>
                <span class="suggestion-main">
                  <strong>{{ item.name }}</strong>
                  <small>{{ item.address || item.district || '高德未返回详细地址' }}</small>
                </span>
                <span class="suggestion-distance">{{ formatDistance(item.distance) }}</span>
              </button>
              <button class="suggestion-more" type="button" @mousedown.prevent="openMoreAddressSearch">
                查看更多搜索结果
              </button>
            </div>
          </div>
        </el-col>

        <el-col :xs="12" :sm="8" :md="4" :lg="3">
          <label class="field-label">半径</label>
          <el-select v-model="queryForm.radius" class="full-width" @change="updateRadiusOverlay">
            <el-option label="3 公里" :value="3000" />
            <el-option label="5 公里" :value="5000" />
            <el-option label="10 公里" :value="10000" />
            <el-option label="20 公里" :value="20000" />
            <el-option label="50 公里" :value="50000" />
          </el-select>
        </el-col>

        <el-col :xs="24" :sm="16" :md="7" :lg="6">
          <label class="field-label">所属行业</label>
          <button class="industry-trigger" type="button" @click="openIndustryPicker">
            <span>{{ selectedIndustryText }}</span>
            <el-icon><ArrowDown /></el-icon>
          </button>
        </el-col>

        <el-col :xs="24" :sm="24" :md="4" :lg="7">
          <label class="field-label is-hidden">操作</label>
          <div class="filter-actions">
            <el-button class="filter-primary-action" type="primary" :loading="filterLoading || scanRunning" @click="startFilter">
              <el-icon v-if="!scanRunning"><VideoPlay /></el-icon>
              <span>{{ scanRunning ? '全量扫描中' : '开始全量筛选' }}</span>
            </el-button>
            <el-button class="filter-save-action" plain @click="saveFilterCondition">
              <el-icon><Star /></el-icon>
              <span>保存筛选条件</span>
            </el-button>
          </div>
        </el-col>
      </el-row>

      <div class="filter-body">
        <div class="lead-main-column">
          <div class="map-card">
            <div ref="mapRef" class="map-canvas">
              <div v-if="mapError" class="map-empty">
                <el-icon><MapLocation /></el-icon>
                <strong>地图暂未加载</strong>
                <span>{{ mapError }}</span>
              </div>
            </div>
            <div class="map-status">
              <span>{{ selectedAddressText }}</span>
              <span>{{ formatDistance(queryForm.radius) }} 半径</span>
            </div>
          </div>

          <section ref="resultPanelRef" class="result-panel">
            <div class="result-toolbar">
              <div>
                <h3>筛选企业 <span>共 {{ leadRows.length }} 条企业结果</span></h3>
                <p>{{ resultTip }}</p>
              </div>
              <div class="result-actions">
                <el-button type="primary" plain :disabled="!leadRows.length" @click="analyzeFirstLead">AI 批量分析</el-button>
                <el-button :disabled="!leadRows.length" @click="exportCsv">导出名单</el-button>
              </div>
            </div>

            <el-table v-loading="filterLoading && !leadRows.length" :data="pagedLeadRows" border height="328" empty-text="点击开始筛选后显示企业">
              <el-table-column label="企业名称" min-width="220">
                <template #default="{ row }">
                  <div class="company-cell">
                    <strong>{{ row.companyName }}</strong>
                    <span>{{ row.poiType || '企业/机构' }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="address" label="地址" min-width="260" show-overflow-tooltip />
              <el-table-column label="距离" width="100" align="center">
                <template #default="{ row }">{{ formatDistance(row.distanceMeters) }}</template>
              </el-table-column>
              <el-table-column prop="keyword" label="命中关键词" width="130" />
              <el-table-column label="电话" width="150">
                <template #default="{ row }">{{ row.tel || '高德未返回' }}</template>
              </el-table-column>
              <el-table-column label="AI分析" min-width="260">
                <template #default="{ row }">
                  <div class="ai-cell">
                    <el-button size="small" type="primary" plain :loading="row.aiLoading" @click="analyzeLead(row)">
                      AI分析
                    </el-button>
                    <span>{{ row.aiSummary || '未分析，点击后再调用AI' }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="190" align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="focusLead(row)">定位</el-button>
                  <el-button link type="primary" @click="openProfileDrawer(row)">画像</el-button>
                  <el-dropdown trigger="click" @command="openExternalSearch(row, $event)">
                    <el-button link type="primary">外查</el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="aiqicha">爱企查</el-dropdown-item>
                        <el-dropdown-item command="qichacha">企查查</el-dropdown-item>
                        <el-dropdown-item command="tianyancha">天眼查</el-dropdown-item>
                        <el-dropdown-item command="baidu">百度</el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </template>
              </el-table-column>
            </el-table>
            <div class="result-pagination">
              <span>共 {{ leadRows.length }} 条</span>
              <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                small
                background
                layout="sizes, prev, pager, next, jumper"
                :page-sizes="[10, 20, 50, 100]"
                :total="leadRows.length"
              />
            </div>
          </section>
        </div>

        <aside class="scan-summary">
          <div class="summary-item summary-item--hero">
            <span>筛选结果</span>
            <strong>{{ hasFiltered ? `筛选到 ${leadRows.length} 个企业` : '等待筛选' }}</strong>
          </div>
          <div class="summary-item summary-status-card">
            <div class="summary-row-head">
              <span>筛选状态</span>
              <el-button link type="primary" :loading="filterLoading || scanRunning" @click="startFilter">刷新</el-button>
            </div>
            <strong>{{ scanStatusText }}</strong>
            <div class="scan-progress">
              <i :style="{ width: scanProgress + '%' }"></i>
            </div>
            <p>数据来源：工商数据 / 招投标 / 企业官网 / 行业平台</p>
          </div>
          <div class="summary-item">
            <span>AI 推荐行业</span>
            <div class="keyword-list industry-chip-list">
              <el-tag
                v-for="name in selectedIndustryNames.slice(0, 6)"
                :key="name"
                size="small"
                effect="plain"
                type="danger"
              >
                {{ name }}
              </el-tag>
              <el-tag v-if="selectedIndustryNames.length > 6" size="small" type="info" effect="plain">
                +{{ selectedIndustryNames.length - 6 }}
              </el-tag>
            </div>
          </div>
          <div class="summary-item">
            <div class="summary-row-head">
              <span>关键词包</span>
              <el-button link type="primary" @click="openIndustryPicker">编辑</el-button>
            </div>
            <div class="keyword-list">
              <el-tag v-for="keyword in selectedKeywords.slice(0, 10)" :key="keyword" size="small" effect="plain">
                {{ keyword }}
              </el-tag>
              <el-tag v-if="selectedKeywords.length > 10" size="small" type="info" effect="plain">
                +{{ selectedKeywords.length - 10 }}
              </el-tag>
            </div>
          </div>
          <div class="summary-item next-action-card">
            <span>下一步建议</span>
            <button type="button" @click="startFilter">
              <strong>{{ hasFiltered ? '重新全量筛选' : '开始筛选线索' }}</strong>
              <small>按地址、半径和行业重新发现企业</small>
            </button>
            <button type="button" :disabled="!leadRows.length" @click="scrollToResults">
              <strong>查看筛选企业</strong>
              <small>当前 {{ leadRows.length }} 条结果</small>
            </button>
            <button type="button" :disabled="!leadRows.length" @click="exportCsv">
              <strong>导出企业名单</strong>
              <small>用于团队跟进</small>
            </button>
          </div>
        </aside>
      </div>
    </section>

    <el-dialog v-model="industryDialogVisible" title="所属行业" width="820px" class="industry-dialog" append-to-body>
      <div class="industry-cascade">
        <div class="industry-parent-list">
          <button
            v-for="parent in industryTree"
            :key="parent.id"
            class="industry-parent"
            :class="{ active: activeIndustryParentId === parent.id }"
            type="button"
            @click="activeIndustryParentId = parent.id"
          >
            <el-checkbox
              :model-value="isParentChecked(parent)"
              :indeterminate="isParentIndeterminate(parent)"
              @click.stop
              @change="toggleParent(parent, $event)"
            />
            <span>
              <strong>{{ parent.name }}</strong>
              <small>{{ parent.code }} 类 · 已选 {{ selectedChildCount(parent) }}</small>
            </span>
            <el-icon><ArrowRight /></el-icon>
          </button>
        </div>
        <div class="industry-child-list">
          <label v-for="child in activeIndustryChildren" :key="child.id" class="industry-child">
            <el-checkbox :model-value="draftIndustryIds.includes(child.id)" @change="toggleChild(child.id, $event)" />
            <span>
              <strong>{{ child.name }}</strong>
              <small>{{ child.code }} · {{ child.keywords.slice(0, 5).join('、') }}</small>
            </span>
          </label>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <div class="selected-keywords">
            <el-tag v-for="keyword in draftKeywords.slice(0, 12)" :key="keyword" size="small" effect="plain">{{ keyword }}</el-tag>
            <el-tag v-if="draftKeywords.length > 12" size="small" type="info" effect="plain">+{{ draftKeywords.length - 12 }}</el-tag>
          </div>
          <div>
            <el-button @click="resetIndustry">重置选项</el-button>
            <el-button type="primary" @click="confirmIndustry">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-drawer v-model="aiDrawerVisible" title="AI分析结果" size="420px">
      <div v-if="activeAiLead" class="ai-drawer-body">
        <h3>{{ activeAiLead.companyName }}</h3>
        <p>{{ activeAiLead.address }}</p>
        <el-alert
          title="AI分析为手动触发"
          description="只有点击企业行里的 AI分析 按钮才会调用后端 Agent/DeepSeek，不会在筛选时自动消耗模型额度。"
          type="info"
          show-icon
          :closable="false"
        />
        <div class="ai-result-text">{{ activeAiLead.aiResult || '暂无分析结果' }}</div>
      </div>
    </el-drawer>

    <el-drawer v-model="profileDrawerVisible" title="企业画像确认" size="620px" append-to-body>
      <div v-if="activeProfileLead" v-loading="profileLoading" class="profile-drawer-body">
        <div class="profile-head">
            <div>
              <h3>{{ activeProfileLead.companyName }}</h3>
              <el-tag size="small" effect="plain">线索ID：{{ activeProfileLead.id }}</el-tag>
              <p>{{ activeProfileLead.address }}</p>
            </div>
          <el-button-group>
            <el-button size="small" @click="openExternalSearch(activeProfileLead, 'aiqicha')">爱企查</el-button>
            <el-button size="small" @click="openExternalSearch(activeProfileLead, 'qichacha')">企查查</el-button>
            <el-button size="small" @click="openExternalSearch(activeProfileLead, 'tianyancha')">天眼查</el-button>
          </el-button-group>
        </div>

        <el-alert
          title="可用浏览器助手读取当前页面，也可以把页面内容复制到下方后点击 AI解析。系统只保存你确认过的信息。"
          type="info"
          show-icon
          :closable="false"
        />

        <el-form class="profile-form" label-width="108px">
          <el-form-item label="来源链接">
            <el-input v-model="profileForm.sourceUrl" placeholder="爱企查/企查查/官网/百度搜索结果链接" />
          </el-form-item>
          <el-form-item label="页面原文">
            <el-input
              v-model="profileForm.rawText"
              type="textarea"
              :rows="5"
              placeholder="从企业详情页复制文本，或用浏览器助手读取当前页面后粘贴"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="profileParsing" @click="parseProfile">AI解析并填入</el-button>
            <el-button :loading="profileSaving" @click="saveProfile">保存确认</el-button>
          </el-form-item>
          <el-row :gutter="10">
            <el-col :span="12"><el-form-item label="企业名称"><el-input v-model="profileForm.companyName" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="信用代码"><el-input v-model="profileForm.unifiedCreditCode" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="法人"><el-input v-model="profileForm.legalPerson" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="注册资本"><el-input v-model="profileForm.registeredCapital" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="成立日期"><el-input v-model="profileForm.establishedDate" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="经营状态"><el-input v-model="profileForm.businessStatus" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="所属行业"><el-input v-model="profileForm.confirmedIndustry" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="企业类型"><el-input v-model="profileForm.companyType" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="联系人"><el-input v-model="profileForm.contactPerson" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="profileForm.contactPhone" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="官网"><el-input v-model="profileForm.website" /></el-form-item></el-col>
            <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="profileForm.email" /></el-form-item></el-col>
            <el-col :span="24"><el-form-item label="注册地址"><el-input v-model="profileForm.registeredAddress" /></el-form-item></el-col>
            <el-col :span="24"><el-form-item label="经营范围"><el-input v-model="profileForm.businessScope" type="textarea" :rows="4" /></el-form-item></el-col>
          </el-row>
        </el-form>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import AMapLoader from '@amap/amap-jsapi-loader'
import { ElMessage } from 'element-plus'
import { ArrowDown, ArrowRight, Location, MapLocation, Position, Star, VideoPlay } from '@element-plus/icons-vue'
import {
  analyzeFactoryLead,
  getFactoryLeadProfile,
  getFactoryLeadTask,
  listFactoryLeads,
  parseFactoryLeadProfile,
  saveFactoryLeadProfile,
  searchFactoryLeadAddressTips,
  scanFactoryLeads
} from '@/api/system/factoryLead'
import { defaultIndustryIds, industryTree } from './industryTree'

const defaultCenter = [119.141473, 28.074649]
const queryForm = reactive({
  city: '全国',
  address: '',
  radius: 20000
})

const mapRef = ref()
const mapError = ref('')
const selectedLocation = ref([...defaultCenter])
const selectedIndustryIds = ref([...defaultIndustryIds])
const draftIndustryIds = ref([...defaultIndustryIds])
const activeIndustryParentId = ref('c-manufacturing')
const industryDialogVisible = ref(false)
const addressSuggestions = ref([])
const addressLocated = ref(false)
const resultPanelRef = ref()
const leadRows = ref([])
const currentPage = ref(1)
const pageSize = ref(20)
const filterLoading = ref(false)
const hasFiltered = ref(false)
const scanRunning = ref(false)
const activeTask = ref(null)
const aiDrawerVisible = ref(false)
const activeAiLead = ref(null)
const profileDrawerVisible = ref(false)
const activeProfileLead = ref(null)
const profileLoading = ref(false)
const profileParsing = ref(false)
const profileSaving = ref(false)
const profileForm = reactive({
  leadId: null,
  companyName: '',
  unifiedCreditCode: '',
  legalPerson: '',
  registeredCapital: '',
  establishedDate: '',
  businessStatus: '',
  registeredAddress: '',
  businessScope: '',
  confirmedIndustry: '',
  companyType: '',
  contactPerson: '',
  contactPhone: '',
  website: '',
  email: '',
  sourceUrl: '',
  rawText: '',
  confirmed: 0
})

let AMapClass = null
let map = null
let geocoder = null
let autoComplete = null
let centerMarker = null
let radiusCircle = null
let leadMarkers = []
let addressTimer = null
let addressRequestSeq = 0
let taskTimer = null

const allIndustryNodes = computed(() => industryTree.flatMap(parent => [parent, ...(parent.children || [])]))
const activeIndustry = computed(() => industryTree.find(item => item.id === activeIndustryParentId.value) || industryTree[0])
const activeIndustryChildren = computed(() => activeIndustry.value?.children || [])
const selectedKeywords = computed(() => collectKeywords(selectedIndustryIds.value))
const draftKeywords = computed(() => collectKeywords(draftIndustryIds.value))
const selectedIndustryNames = computed(() => selectedIndustryIds.value.map(id => findIndustry(id)?.name).filter(Boolean))
const selectedIndustryText = computed(() => selectedIndustryNames.value.length ? selectedIndustryNames.value.join('、') : '请选择所属行业')
const selectedAddressText = computed(() => {
  const address = queryForm.address?.trim() || '请选择厂房地址'
  return `${address} · ${selectedLocation.value.join(',')}`
})
const scanStatusText = computed(() => {
  if (!activeTask.value) return '未开始'
  if (activeTask.value.status === 'running') return `运行中，已入库 ${activeTask.value.leadCount || leadRows.value.length} 家`
  if (activeTask.value.status === 'completed') return `已完成，共 ${activeTask.value.leadCount || leadRows.value.length} 家`
  if (activeTask.value.status === 'failed') return '失败'
  return activeTask.value.status || '未知'
})
const resultTip = computed(() => {
  if (scanRunning.value) return `后台全量扫描中，已发现 ${leadRows.value.length} 个企业，可以先查看已入库结果。`
  if (activeTask.value?.status === 'failed') return activeTask.value.errorMessage || '扫描失败，请稍后重试。'
  if (hasFiltered.value) return `全量扫描完成，筛选到 ${leadRows.value.length} 个企业，可按需点击 AI分析。`
  return '筛选不会自动调用 DeepSeek，只有点击 AI分析 才会分析单个企业。'
})
const pagedLeadRows = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return leadRows.value.slice(start, start + pageSize.value)
})
const highPotentialCount = computed(() => leadRows.value.filter(row => {
  const summary = `${row.aiSummary || ''}${row.aiLevel || ''}${row.intentionLevel || ''}`
  const distance = Number(row.distanceMeters || 0)
  return summary.includes('高') || (distance > 0 && distance <= queryForm.radius)
}).length)
const pendingAnalysisCount = computed(() => leadRows.value.filter(row => !row.aiSummary).length)
const scanProgress = computed(() => {
  if (activeTask.value?.status === 'completed') return 100
  if (activeTask.value?.status === 'failed') return 100
  if (scanRunning.value) return Math.min(92, Math.max(18, leadRows.value.length ? 68 : 36))
  return hasFiltered.value ? 100 : 0
})

onMounted(async () => {
  await initMap()
})

onBeforeUnmount(() => {
  clearTimeout(addressTimer)
  clearTaskPolling()
  map?.destroy?.()
})

function findIndustry(id) {
  return allIndustryNodes.value.find(item => item.id === id)
}

function collectKeywords(ids) {
  const keywords = []
  ids.forEach(id => {
    const industry = findIndustry(id)
    if (industry?.keywords?.length) keywords.push(...industry.keywords)
  })
  return [...new Set(keywords)]
}

function formatDistance(value) {
  const distance = Number(value || 0)
  if (!distance) return '-'
  return distance >= 1000 ? `${(distance / 1000).toFixed(1)}公里` : `${Math.round(distance)}米`
}

function normalizeLocation(location) {
  if (!location) return null
  if (Array.isArray(location)) return location
  if (typeof location === 'string') return location.split(',').map(Number)
  if (typeof location.lng === 'number') return [location.lng, location.lat]
  return null
}

function distanceBetween(from, to) {
  const point = normalizeLocation(to)
  if (!point) return 0
  const rad = Math.PI / 180
  const dLat = (point[1] - from[1]) * rad
  const dLng = (point[0] - from[0]) * rad
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(from[1] * rad) * Math.cos(point[1] * rad) * Math.sin(dLng / 2) ** 2
  return 6371000 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

async function initMap() {
  const key = import.meta.env.VITE_APP_AMAP_KEY
  if (!key) {
    mapError.value = '未配置高德 Web端(JS API) Key'
    return
  }
  const securityCode = import.meta.env.VITE_APP_AMAP_SECURITY_CODE
  if (securityCode) window._AMapSecurityConfig = { securityJsCode: securityCode }

  try {
    AMapClass = await AMapLoader.load({
      key,
      version: '2.0',
      plugins: ['AMap.AutoComplete', 'AMap.Geocoder', 'AMap.Marker', 'AMap.Circle', 'AMap.Scale', 'AMap.ToolBar']
    })
    map = new AMapClass.Map(mapRef.value, {
      center: selectedLocation.value,
      zoom: 10,
      resizeEnable: true,
      mapStyle: 'amap://styles/normal'
    })
    map.addControl(new AMapClass.Scale())
    map.addControl(new AMapClass.ToolBar({ position: 'RB' }))
    geocoder = new AMapClass.Geocoder({ city: queryForm.city })
    autoComplete = new AMapClass.AutoComplete({ city: queryForm.city, citylimit: false })
    updateRadiusOverlay()
  } catch (error) {
    mapError.value = error?.message || '地图加载失败'
  }
}

function updateRadiusOverlay() {
  if (!AMapClass || !map) return
  const center = selectedLocation.value
  if (!centerMarker) {
    centerMarker = new AMapClass.Marker({ position: center, anchor: 'bottom-center', title: '筛选中心点' })
    map.add(centerMarker)
  } else {
    centerMarker.setPosition(center)
  }
  if (!radiusCircle) {
    radiusCircle = new AMapClass.Circle({
      center,
      radius: queryForm.radius,
      fillColor: '#2f88ff',
      fillOpacity: 0.12,
      strokeColor: '#2f88ff',
      strokeWeight: 2
    })
    map.add(radiusCircle)
  } else {
    radiusCircle.setCenter(center)
    radiusCircle.setRadius(queryForm.radius)
  }
  const zoom = queryForm.radius <= 3000 ? 13 : queryForm.radius <= 5000 ? 12 : queryForm.radius <= 10000 ? 11 : queryForm.radius <= 20000 ? 10 : 9
  map.setZoomAndCenter(zoom, center)
}

function handleAddressInput() {
  addressLocated.value = false
  clearTimeout(addressTimer)
  addressTimer = setTimeout(searchAddressSuggestions, 260)
}

async function searchAddressSuggestions() {
  const keyword = queryForm.address.trim()
  if (!keyword || keyword.length < 2) {
    addressSuggestions.value = []
    return
  }
  const seq = ++addressRequestSeq
  try {
    const res = await searchFactoryLeadAddressTips({ keyword })
    if (seq !== addressRequestSeq) return
    addressSuggestions.value = (res?.data || [])
      .filter(item => item.name)
      .map((item, index) => {
        const location = normalizeLocation(item.location)
        return {
          id: item.id || `${item.name}-${index}`,
          name: item.name,
          address: item.address || '',
          district: item.district || '',
          location,
          distance: location ? distanceBetween(selectedLocation.value, location) : null
        }
      })
  } catch (error) {
    if (seq === addressRequestSeq) addressSuggestions.value = []
  }
}

async function selectAddress(item) {
  const fullAddress = [item.district, item.address, item.name]
    .filter(Boolean)
    .filter((value, index, arr) => arr.indexOf(value) === index)
    .join(' ')
  queryForm.address = fullAddress || item.name
  if (item.location) {
    selectedLocation.value = item.location
    addressLocated.value = true
  } else {
    addressLocated.value = await locateAddress(false)
  }
  addressSuggestions.value = []
  updateRadiusOverlay()
}

function locateAddress(showSuccess = true) {
  const keyword = queryForm.address.trim()
  if (!geocoder || !keyword) {
    if (showSuccess) ElMessage.warning('请先输入或选择厂房地址')
    return Promise.resolve(false)
  }
  return new Promise(resolve => {
    geocoder.getLocation(keyword, (status, result) => {
      const geocode = result?.geocodes?.[0]
      const location = normalizeLocation(geocode?.location)
      if (status === 'complete' && location) {
        selectedLocation.value = location
        addressLocated.value = true
        queryForm.address = geocode.formattedAddress || queryForm.address
        addressSuggestions.value = []
        updateRadiusOverlay()
        if (showSuccess) ElMessage.success('已定位到地图中心')
        resolve(true)
      } else {
        if (showSuccess) ElMessage.warning('地址定位失败，请选择联想结果或输入更精确地址')
        resolve(false)
      }
    })
  })
}

function openMoreAddressSearch() {
  const keyword = encodeURIComponent(queryForm.address.trim())
  window.open(`https://ditu.amap.com/search?query=${keyword}`, '_blank')
}

function saveFilterCondition() {
  const condition = {
    address: queryForm.address,
    radius: queryForm.radius,
    centerLocation: selectedLocation.value.join(','),
    industryIds: selectedIndustryIds.value,
    industryNames: selectedIndustryNames.value,
    keywords: selectedKeywords.value,
    savedAt: Date.now()
  }
  try {
    localStorage.setItem('factoryLead:lastFilterCondition', JSON.stringify(condition))
    ElMessage.success('已保存当前筛选条件')
  } catch (error) {
    ElMessage.warning('浏览器暂时无法保存筛选条件')
  }
}

function openIndustryPicker() {
  draftIndustryIds.value = [...selectedIndustryIds.value]
  industryDialogVisible.value = true
}

function selectedChildCount(parent) {
  return (parent.children || []).filter(child => draftIndustryIds.value.includes(child.id)).length
}

function isParentChecked(parent) {
  const children = parent.children || []
  return children.length > 0 && children.every(child => draftIndustryIds.value.includes(child.id))
}

function isParentIndeterminate(parent) {
  const count = selectedChildCount(parent)
  return count > 0 && count < (parent.children || []).length
}

function toggleParent(parent, checked) {
  const ids = new Set(draftIndustryIds.value)
  ;(parent.children || []).forEach(child => {
    if (checked) ids.add(child.id)
    else ids.delete(child.id)
  })
  draftIndustryIds.value = [...ids]
}

function toggleChild(id, checked) {
  const ids = new Set(draftIndustryIds.value)
  if (checked) ids.add(id)
  else ids.delete(id)
  draftIndustryIds.value = [...ids]
}

function resetIndustry() {
  draftIndustryIds.value = []
}

function confirmIndustry() {
  selectedIndustryIds.value = [...draftIndustryIds.value]
  industryDialogVisible.value = false
}

async function startFilter() {
  if (scanRunning.value) {
    ElMessage.info('全量扫描正在运行，请等待当前任务完成')
    return
  }
  if (!map) {
    ElMessage.warning('地图组件尚未就绪')
    return
  }
  if (!queryForm.address.trim()) {
    ElMessage.warning('请先输入并选择厂房地址')
    return
  }
  if (!selectedKeywords.value.length) {
    ElMessage.warning('请至少选择一个行业')
    return
  }

  if (!addressLocated.value) {
    addressLocated.value = await locateAddress(false)
  }
  if (!addressLocated.value) {
    ElMessage.warning('没有定位到有效地址，请选择联想结果或输入更精确地址')
    return
  }

  clearTaskPolling()
  filterLoading.value = true
  scanRunning.value = true
  hasFiltered.value = true
  activeTask.value = null
  leadRows.value = []
  currentPage.value = 1
  renderLeadMarkers()
  try {
    const response = await scanFactoryLeads({
      address: queryForm.address,
      centerLocation: selectedLocation.value.join(','),
      radiusMeters: queryForm.radius,
      industryIds: selectedIndustryIds.value,
      industryNames: selectedIndustryNames.value,
      keywords: selectedKeywords.value,
      pagesPerKeyword: 20
    })
    activeTask.value = response?.data?.task || null
    if (activeTask.value?.id) {
      ElMessage.success('全量扫描任务已启动，系统会慢速扫描并持续入库')
      await refreshScanTask(activeTask.value.id)
      taskTimer = setInterval(() => {
        refreshScanTask(activeTask.value.id).catch(() => {})
      }, 3000)
    } else {
      scanRunning.value = false
      ElMessage.warning('扫描任务启动失败，请稍后重试')
    }
  } catch (error) {
    scanRunning.value = false
  } finally {
    filterLoading.value = false
  }
}

async function refreshScanTask(taskId) {
  if (!taskId) return
  const [taskRes, leadRes] = await Promise.all([
    getFactoryLeadTask(taskId),
    listFactoryLeads({ taskId, pageNum: 1, pageSize: 5000 })
  ])
  activeTask.value = taskRes?.data || activeTask.value
  leadRows.value = leadRes?.rows || []
  renderLeadMarkers()
  if (activeTask.value?.status === 'completed') {
    clearTaskPolling()
    scanRunning.value = false
    ElMessage.success(`全量扫描完成，筛选到 ${leadRows.value.length} 个企业`)
  } else if (activeTask.value?.status === 'failed') {
    clearTaskPolling()
    scanRunning.value = false
    ElMessage.error(activeTask.value.errorMessage || '全量扫描失败')
  }
}

function clearTaskPolling() {
  if (taskTimer) {
    clearInterval(taskTimer)
    taskTimer = null
  }
}

function renderLeadMarkers() {
  leadMarkers.forEach(marker => map.remove(marker))
  leadMarkers = []
  leadRows.value.slice(0, 120).forEach(row => {
    const location = normalizeLocation(row.location)
    if (!location) return
    const marker = new AMapClass.Marker({ position: location, title: row.companyName })
    marker.on('click', () => focusLead(row))
    map.add(marker)
    leadMarkers.push(marker)
  })
}

function focusLead(row) {
  const location = normalizeLocation(row.location)
  if (!map || !location) return
  map.setZoomAndCenter(15, location)
}

async function analyzeLead(row) {
  row.aiLoading = true
  activeAiLead.value = row
  aiDrawerVisible.value = true
  try {
    const res = await analyzeFactoryLead(row.id)
    Object.assign(row, res?.data || {})
    activeAiLead.value = row
  } catch (error) {
    row.aiResult = buildLocalAnalysis(row)
    row.aiSummary = '后端AI不可用，已生成本地预判'
    ElMessage.warning('AI接口暂不可用，已展示本地预判')
  } finally {
    row.aiLoading = false
  }
}

function analyzeFirstLead() {
  const target = leadRows.value.find(row => !row.aiSummary) || leadRows.value[0]
  if (!target) {
    ElMessage.warning('暂无可分析企业')
    return
  }
  analyzeLead(target)
}

function scrollToResults() {
  resultPanelRef.value?.scrollIntoView?.({ behavior: 'smooth', block: 'start' })
}

function buildLocalAnalysis(row) {
  const distanceScore = row.distanceMeters <= 5000 ? '较高' : row.distanceMeters <= 20000 ? '中等' : '偏低'
  return `本地预判：${row.companyName} 位于 ${formatDistance(row.distanceMeters)} 范围内，命中「${row.keyword}」，地图分类为「${row.poiType || '未返回'}」。厂房需求可能性：${distanceScore}。建议电话先确认是否存在生产扩张、仓储周转、设备增加、搬迁或租赁需求。`
}

function externalSearchUrl(row, source) {
  const keyword = encodeURIComponent(row.companyName || '')
  const urls = {
    aiqicha: `https://aiqicha.baidu.com/s?q=${keyword}`,
    qichacha: `https://www.qcc.com/web/search?key=${keyword}`,
    tianyancha: `https://www.tianyancha.com/search?key=${keyword}`,
    baidu: `https://www.baidu.com/s?wd=${keyword}`
  }
  return urls[source] || urls.baidu
}

function appendLeadContext(url, context) {
  const separator = url.includes('#') ? '&' : '#'
  const payload = encodeURIComponent(JSON.stringify(context))
  return `${url}${separator}factoryLeadContext=${payload}&factoryLeadId=${encodeURIComponent(context.factoryLeadId || '')}`
}

function openExternalSearch(row, source) {
  const apiBaseUrl = new URL(import.meta.env.VITE_APP_BASE_API || '/prod-api', window.location.origin).href.replace(/\/$/, '')
  const context = {
    factoryLeadId: row.id,
    companyName: row.companyName,
    apiBaseUrl,
    systemOrigin: window.location.origin,
    source
  }
  const url = appendLeadContext(externalSearchUrl(row, source), context)
  try {
    localStorage.setItem('factoryLeadAssistant:lastContext', JSON.stringify({ ...context, updatedAt: Date.now() }))
  } catch (error) {
    console.warn('Failed to persist factory lead context', error)
  }
  const win = window.open('about:blank', '_blank')
  if (!win) {
    window.open(url, '_blank')
    return
  }
  win.name = `factoryLeadContext:${encodeURIComponent(JSON.stringify(context))}`
  win.location.href = url
}

function fillProfileForm(data = {}, row = activeProfileLead.value) {
  const defaults = {
    leadId: row?.id || null,
    companyName: row?.companyName || '',
    unifiedCreditCode: '',
    legalPerson: '',
    registeredCapital: '',
    establishedDate: '',
    businessStatus: '',
    registeredAddress: row?.address || '',
    businessScope: '',
    confirmedIndustry: row?.poiType || '',
    companyType: '',
    contactPerson: '',
    contactPhone: row?.tel || '',
    website: '',
    email: '',
    sourceUrl: '',
    rawText: '',
    confirmed: 0
  }
  Object.assign(profileForm, defaults, data || {})
}

async function openProfileDrawer(row) {
  activeProfileLead.value = row
  profileDrawerVisible.value = true
  fillProfileForm({}, row)
  profileLoading.value = true
  try {
    const res = await getFactoryLeadProfile(row.id)
    if (res?.data) fillProfileForm(res.data, row)
  } finally {
    profileLoading.value = false
  }
}

async function parseProfile() {
  if (!profileForm.leadId) return
  if (!profileForm.rawText?.trim()) {
    ElMessage.warning('请先粘贴企业页面文本，或使用浏览器助手读取当前页面')
    return
  }
  profileParsing.value = true
  try {
    const res = await parseFactoryLeadProfile({
      leadId: profileForm.leadId,
      sourceUrl: profileForm.sourceUrl,
      rawText: profileForm.rawText
    })
    fillProfileForm(res?.data || {}, activeProfileLead.value)
    ElMessage.success('企业画像已解析并填入，请确认后保存')
  } finally {
    profileParsing.value = false
  }
}

async function saveProfile() {
  if (!profileForm.leadId) return
  profileSaving.value = true
  try {
    const res = await saveFactoryLeadProfile({ ...profileForm, confirmed: 1 })
    fillProfileForm(res?.data || profileForm, activeProfileLead.value)
    ElMessage.success('企业画像已保存')
  } finally {
    profileSaving.value = false
  }
}

function exportCsv() {
  const headers = ['企业名称', '地址', '距离', '命中关键词', '电话', '分类', 'AI分析摘要']
  const rows = leadRows.value.map(row => [row.companyName, row.address, formatDistance(row.distanceMeters), row.keyword, row.tel, row.poiType, row.aiSummary])
  const csv = [headers, ...rows].map(cols => cols.map(col => `"${String(col || '').replace(/"/g, '""')}"`).join(',')).join('\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'AI厂房获客筛选企业.csv'
  link.click()
  URL.revokeObjectURL(url)
}
</script>

<style scoped lang="scss">
.factory-leads-page {
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.lead-filter-panel,
.result-panel {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 18px;
  margin-bottom: 14px;
}

.panel-heading,
.result-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;

  h2,
  h3 {
    margin: 0;
    color: #1f2937;
  }

  p {
    margin: 6px 0 0;
    color: #6b7280;
    font-size: 13px;
  }
}

.field-label {
  display: block;
  margin-bottom: 6px;
  color: #606266;
  font-size: 13px;
}

.field-label.is-hidden {
  color: transparent;
}

.full-width {
  width: 100%;
}

.address-box {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 40px;
  gap: 8px;
}

.locate-btn {
  width: 40px;
  height: 32px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  color: #409eff;
}

.address-suggestion-panel {
  position: absolute;
  z-index: 20;
  top: 40px;
  left: 0;
  right: 48px;
  max-height: 430px;
  overflow-y: auto;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 14px 36px rgba(31, 41, 55, 0.16);
}

.address-suggestion-item {
  width: 100%;
  min-height: 58px;
  display: grid;
  grid-template-columns: 28px minmax(0, 1fr) 72px;
  gap: 10px;
  align-items: center;
  padding: 10px 14px;
  border: 0;
  border-bottom: 1px solid #f0f2f5;
  background: #fff;
  text-align: left;
}

.address-suggestion-item:hover {
  background: #f5f9ff;
}

.suggestion-main {
  min-width: 0;

  strong {
    display: block;
    color: #1f2937;
    line-height: 1.35;

    :deep(b) {
      color: #2f6bff;
      font-weight: 700;
    }
  }

  small {
    display: block;
    margin-top: 3px;
    color: #6b7280;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.suggestion-distance {
  color: #909399;
  font-size: 12px;
  text-align: right;
}

.suggestion-more {
  width: 100%;
  height: 42px;
  border: 0;
  background: #fff;
  color: #606266;
}

.industry-trigger {
  width: 100%;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 0 11px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  color: #606266;
  text-align: left;

  span {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.filter-body {
  display: grid;
  grid-template-columns: minmax(420px, 1.35fr) minmax(280px, 0.65fr);
  gap: 12px;
  margin-top: 14px;
}

.map-card {
  min-width: 0;
}

.map-canvas {
  position: relative;
  height: 360px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  overflow: hidden;
  background: #eef3f8;
}

.map-empty {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 8px;
  color: #6b7280;
  text-align: center;
}

.map-status {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 8px;
  color: #6b7280;
  font-size: 12px;
}

.scan-summary {
  display: grid;
  gap: 10px;
  align-content: start;
}

.summary-item {
  padding: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fbfdff;

  span {
    display: block;
    color: #909399;
    font-size: 12px;
    margin-bottom: 6px;
  }

  strong {
    display: block;
    color: #1f2937;
    line-height: 1.45;
  }
}

.keyword-list,
.selected-keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.company-cell {
  strong,
  span {
    display: block;
  }

  span {
    margin-top: 4px;
    color: #909399;
    font-size: 12px;
  }
}

.ai-cell {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 8px;
  align-items: center;

  span {
    color: #606266;
    font-size: 12px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.industry-cascade {
  height: 460px;
  display: grid;
  grid-template-columns: 310px minmax(0, 1fr);
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  overflow: hidden;
}

.industry-parent-list,
.industry-child-list {
  overflow-y: auto;
}

.industry-parent-list {
  background: #f8fafc;
  border-right: 1px solid #e5e7eb;
}

.industry-parent,
.industry-child {
  width: 100%;
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr) 18px;
  gap: 10px;
  align-items: center;
  min-height: 52px;
  padding: 8px 12px;
  border: 0;
  border-bottom: 1px solid #edf0f5;
  background: transparent;
  text-align: left;
}

.industry-parent.active {
  background: #e8efff;
}

.industry-parent:hover,
.industry-child:hover {
  background: #eef6ff;
}

.industry-child {
  grid-template-columns: 22px minmax(0, 1fr);
  border-bottom: 0;
  border-radius: 6px;
  margin-bottom: 4px;
}

.industry-parent strong,
.industry-child strong {
  display: block;
  color: #1f2937;
  line-height: 1.35;
}

.industry-parent small,
.industry-child small {
  display: block;
  margin-top: 3px;
  color: #909399;
  font-size: 12px;
  line-height: 1.35;
}

.industry-child-list {
  padding: 8px;
}

.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
}

.ai-drawer-body {
  h3 {
    margin: 0 0 6px;
  }

  p {
    margin: 0 0 14px;
    color: #6b7280;
  }
}

.ai-result-text {
  margin-top: 14px;
  padding: 14px;
  border-radius: 8px;
  background: #f8fafc;
  color: #1f2937;
  line-height: 1.7;
  white-space: pre-wrap;
}

.profile-drawer-body {
  .profile-head {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;

    h3 {
      margin: 0 0 6px;
      color: #1f2937;
    }

    p {
      margin: 0;
      color: #6b7280;
      line-height: 1.5;
    }
  }

  .profile-form {
    margin-top: 14px;
  }
}

@media (max-width: 1100px) {
  .filter-body {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .lead-filter-panel,
  .result-panel {
    padding: 12px;
  }

  .panel-heading,
  .result-toolbar,
  .dialog-footer {
    flex-direction: column;
    align-items: stretch;
  }

  .filter-body,
  .industry-cascade {
    grid-template-columns: 1fr;
  }

  .industry-cascade {
    height: 560px;
  }

  .industry-parent-list {
    display: flex;
    overflow-x: auto;
    overflow-y: hidden;
    border-right: 0;
    border-bottom: 1px solid #e5e7eb;
  }

  .industry-parent {
    min-width: 240px;
    border-bottom: 0;
    border-right: 1px solid #edf0f5;
  }

  .address-suggestion-panel {
    right: 0;
  }
}
.lead-radar-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 16px 0 18px;
}

.lead-radar-strip div {
  min-height: 78px;
  padding: 14px 16px;
  border: 1px solid rgba(118, 86, 232, 0.13);
  border-radius: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #faf9ff 100%);
  box-shadow: 0 8px 20px rgba(49, 39, 83, 0.045);
}

.lead-radar-strip span {
  display: block;
  color: #81788d;
  font-size: 12px;
}

.lead-radar-strip strong {
  display: block;
  margin-top: 10px;
  overflow: hidden;
  color: #2f2451;
  font-size: 20px;
  line-height: 1.25;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.factory-leads-page {
  background:
    radial-gradient(circle at 8% 0%, rgba(118, 86, 232, 0.08), transparent 32%),
    linear-gradient(180deg, #f7f6fb 0%, #f5f5f8 100%);
}

.lead-filter-panel,
.result-panel {
  border-color: #e8e5f1;
  border-radius: 18px;
  box-shadow: 0 12px 32px rgba(49, 39, 83, 0.055);
}

.panel-heading h2,
.result-toolbar h3 {
  color: #262033;
}

.panel-heading p,
.result-toolbar p,
.field-label {
  color: #746d80;
}

.map-card,
.scan-summary .summary-item {
  border-color: #ece8f5;
  border-radius: 16px;
  background: #fff;
}

.scan-summary {
  position: sticky;
  top: 12px;
}

.scan-summary .summary-item {
  box-shadow: 0 8px 22px rgba(49, 39, 83, 0.045);
}

.scan-summary .summary-item:first-child {
  border-color: rgba(118, 86, 232, 0.2);
  background: linear-gradient(135deg, #ffffff 0%, #f8f5ff 100%);
}

.scan-summary .summary-item:first-child strong {
  color: #7656e8;
  font-size: 22px;
}

.filter-body {
  align-items: start;
}

.summary-item strong {
  color: #2f2451;
}

.industry-trigger,
.address-box :deep(.el-input__wrapper) {
  border-radius: 14px;
}

.result-panel :deep(.el-table) {
  border-radius: 14px;
  overflow: hidden;
}

@media (max-width: 960px) {
  .scan-summary {
    position: static;
  }

  .lead-radar-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .lead-radar-strip {
    grid-template-columns: 1fr;
  }
}

.factory-leads-page {
  padding: 22px;
  background:
    radial-gradient(circle at 18% -6%, rgba(118, 86, 232, 0.12), transparent 34%),
    linear-gradient(180deg, #f8f7fd 0%, #f3f2f8 100%);
  color: #252033;
}

.lead-filter-panel,
.result-panel {
  padding: 20px 22px;
  border: 1px solid rgba(137, 115, 205, 0.14);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 18px 44px rgba(52, 43, 88, 0.07);
}

.lead-filter-panel {
  display: flex;
  flex-direction: column;
}

.panel-heading {
  order: 1;
  align-items: center;
  margin-bottom: 14px;
}

.panel-heading h2 {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #20203d;
  font-size: 28px;
  letter-spacing: -0.02em;
}

.ai-badge {
  border-color: rgba(118, 86, 232, 0.16);
  background: #eee9ff;
  color: #7656e8;
}

.panel-heading p {
  margin-top: 8px;
  color: #817892;
  font-size: 14px;
}

.panel-actions,
.result-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-row {
  order: 2;
  align-items: end;
  padding: 14px;
  border: 1px solid rgba(137, 115, 205, 0.12);
  border-radius: 16px;
  background: #fff;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.field-label {
  color: #4f4863;
  font-weight: 700;
}

.address-box :deep(.el-input__wrapper),
.full-width :deep(.el-input__wrapper),
.full-width :deep(.el-select__wrapper),
.industry-trigger {
  height: 40px;
  border-radius: 12px;
  box-shadow: none;
}

.locate-btn {
  width: 42px;
  height: 40px;
  border-color: #e5def8;
  border-radius: 12px;
  color: #7656e8;
}

.lead-radar-strip {
  order: 3;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin: 12px 0 12px;
}

.lead-radar-strip div {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr);
  column-gap: 12px;
  min-height: 74px;
  padding: 12px 14px;
  border-color: rgba(137, 115, 205, 0.12);
  border-radius: 16px;
  background: linear-gradient(180deg, #ffffff 0%, #fbfaff 100%);
}

.lead-radar-strip div::before {
  content: '';
  grid-row: 1 / span 3;
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: linear-gradient(135deg, rgba(118, 86, 232, 0.16), rgba(51, 199, 161, 0.12));
}

.lead-radar-strip span {
  color: #81788d;
}

.lead-radar-strip strong {
  margin-top: 2px;
  color: #24203a;
  font-size: 22px;
}

.lead-radar-strip small {
  color: #33a883;
  font-size: 12px;
}

.filter-body {
  order: 4;
  grid-template-columns: minmax(0, 1.55fr) minmax(330px, 0.75fr);
  gap: 16px;
  margin-top: 0;
}

.map-card {
  padding: 0;
  overflow: hidden;
  border: 1px solid rgba(137, 115, 205, 0.12);
  border-radius: 18px;
  background: #fff;
}

.map-canvas {
  height: 292px;
  border: 0;
  border-radius: 18px 18px 0 0;
}

.map-status {
  padding: 10px 14px 12px;
  margin: 0;
  color: #81788d;
}

.scan-summary {
  gap: 10px;
}

.scan-summary .summary-item {
  padding: 10px 14px;
  border-color: rgba(137, 115, 205, 0.12);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 10px 28px rgba(52, 43, 88, 0.05);
}

.summary-item--hero {
  min-height: 64px;
  background: linear-gradient(135deg, #ffffff 0%, #f6f2ff 100%) !important;
}

.summary-row-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.scan-progress {
  height: 7px;
  margin: 8px 0 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #ece8f5;
}

.scan-progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #7656e8 0%, #33c7a1 100%);
}

.summary-status-card p {
  display: none;
  margin: 0;
  color: #81788d;
  font-size: 12px;
  line-height: 1.6;
}

.industry-chip-list :deep(.el-tag) {
  color: #7656e8;
}

.keyword-list {
  max-height: 60px;
  overflow: hidden;
}

.next-action-card {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
}

.next-action-card > span {
  grid-column: 1 / -1;
  margin-bottom: 2px;
}

.next-action-card button {
  display: block;
  width: 100%;
  min-height: 58px;
  padding: 7px 8px;
  border: 1px solid #eee9fb;
  border-radius: 12px;
  background: #fbfaff;
  color: #2d2740;
  text-align: left;
  cursor: pointer;
}

.next-action-card button::after {
  content: none;
}

.next-action-card button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.next-action-card small {
  display: block;
  margin-top: 4px;
  overflow: hidden;
  color: #81788d;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.next-action-card strong {
  display: block;
  overflow: hidden;
  color: #2d2740;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.result-panel {
  padding: 18px 22px 20px;
}

.result-toolbar {
  align-items: center;
  padding-bottom: 14px;
  margin-bottom: 0;
}

.result-toolbar h3 {
  display: flex;
  align-items: baseline;
  gap: 10px;
  color: #24203a;
  font-size: 20px;
}

.result-toolbar h3 span {
  color: #81788d;
  font-size: 13px;
  font-weight: 500;
}

.result-panel :deep(.el-table) {
  border: 1px solid #eeeaf7;
  border-radius: 16px;
}

.result-panel :deep(.el-table th.el-table__cell) {
  background: #f7f5fb;
  color: #5f5770;
  font-weight: 700;
}

.result-panel :deep(.el-table .el-table__cell) {
  border-bottom-color: #f0edf7;
}

@media (max-width: 1200px) {
  .lead-radar-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-body {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .factory-leads-page {
    padding: 12px;
  }

  .panel-heading,
  .panel-actions,
  .result-toolbar,
  .result-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .lead-radar-strip {
    grid-template-columns: 1fr;
  }
}

/* Design-target pass: match the supplied AI厂房获客 mockup more closely. */
.factory-leads-page.factory-leads-page {
  padding: 22px 28px 26px;
  background:
    radial-gradient(circle at 78% 2%, rgba(118, 86, 232, 0.08), transparent 26%),
    linear-gradient(180deg, #fbfaff 0%, #f4f3f9 100%);
  color: #182344;
}

.lead-filter-panel.lead-filter-panel {
  padding: 0;
  margin: 0 0 16px;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.panel-heading.panel-heading {
  order: 1;
  min-height: 58px;
  align-items: flex-start;
  padding: 0 4px;
  margin-bottom: 14px;
}

.panel-heading h2 {
  gap: 8px;
  color: #19264a;
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.panel-heading p {
  margin-top: 7px;
  color: #7c849c;
  font-size: 14px;
}

.panel-actions {
  padding-top: 2px;
}

.panel-actions :deep(.el-tag) {
  height: 28px;
  border-color: #d7f2d2;
  border-radius: 8px;
  background: #eefcea;
  color: #28b653;
  font-weight: 700;
}

.panel-actions :deep(.el-button) {
  height: 40px;
  border-color: #d9ccff;
  border-radius: 8px;
  background: #f5f0ff;
  color: #7656e8;
  font-weight: 700;
}

.filter-row.filter-row {
  order: 2;
  min-height: 100px;
  align-items: end;
  padding: 18px 22px 20px;
  margin: 0 0 14px !important;
  border: 1px solid #e7e2f2;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(39, 32, 68, 0.045);
}

.field-label {
  margin-bottom: 8px;
  color: #263654;
  font-size: 13px;
  font-weight: 800;
}

.field-label.is-hidden {
  color: transparent;
}

.address-box {
  grid-template-columns: minmax(0, 1fr) 44px;
  gap: 8px;
}

.address-box :deep(.el-input__wrapper),
.full-width :deep(.el-input__wrapper),
.full-width :deep(.el-select__wrapper),
.industry-trigger {
  height: 42px;
  border: 1px solid #dfe4f2;
  border-radius: 8px;
  background: #fff;
  box-shadow: none;
}

.address-box :deep(.el-input__wrapper.is-focus) {
  border-color: #8b5cf6;
  box-shadow: 0 0 0 2px rgba(139, 92, 246, 0.12);
}

.locate-btn {
  width: 44px;
  height: 42px;
  border-color: #dfe4f2;
  border-radius: 8px;
  color: #7656e8;
}

.filter-actions {
  display: grid;
  grid-template-columns: minmax(160px, 1fr) minmax(146px, 0.95fr);
  gap: 10px;
}

.filter-actions :deep(.el-button) {
  width: 100%;
  height: 42px;
  margin-left: 0;
  border-radius: 8px;
  font-weight: 800;
}

.filter-primary-action {
  border: 0;
  background: linear-gradient(135deg, #7a4df3 0%, #6c3ee8 100%);
  box-shadow: 0 8px 20px rgba(111, 66, 232, 0.24);
}

.filter-save-action.filter-save-action {
  border-color: #e4e7f1;
  background: #fff;
  color: #5f6881;
}

.lead-radar-strip.lead-radar-strip {
  order: 3;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 0 0 14px;
}

.lead-radar-strip div {
  position: relative;
  min-height: 88px;
  grid-template-columns: 54px minmax(0, 1fr);
  column-gap: 14px;
  align-items: center;
  padding: 16px 20px;
  border: 1px solid #e9e5f1;
  border-radius: 10px;
  background: linear-gradient(180deg, #ffffff 0%, #fffefe 100%);
  box-shadow: 0 10px 24px rgba(39, 32, 68, 0.042);
}

.lead-radar-strip div::before {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background:
    linear-gradient(135deg, rgba(122, 77, 243, 0.18), rgba(122, 77, 243, 0.06));
}

.lead-radar-strip div:nth-child(2)::before {
  background: linear-gradient(135deg, rgba(55, 128, 255, 0.18), rgba(55, 128, 255, 0.06));
}

.lead-radar-strip div:nth-child(3)::before {
  background: linear-gradient(135deg, rgba(42, 197, 127, 0.2), rgba(42, 197, 127, 0.06));
}

.lead-radar-strip div:nth-child(4)::before {
  background: linear-gradient(135deg, rgba(255, 172, 56, 0.22), rgba(255, 172, 56, 0.06));
}

.lead-radar-strip span {
  color: #7d859c;
  font-size: 13px;
}

.lead-radar-strip strong {
  margin-top: 3px;
  color: #19264a;
  font-size: 25px;
  font-weight: 800;
}

.lead-radar-strip small {
  color: #2bbf7d;
  font-weight: 700;
}

.filter-body.filter-body {
  order: 4;
  grid-template-columns: minmax(0, 1.68fr) minmax(360px, 0.72fr);
  gap: 18px;
  margin-top: 0;
  align-items: stretch;
}

.map-card.map-card {
  display: flex;
  min-height: 316px;
  overflow: hidden;
  flex-direction: column;
  border: 1px solid #e6e2ef;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 24px rgba(39, 32, 68, 0.04);
}

.map-canvas.map-canvas {
  height: 276px;
  flex: 1 1 auto;
  border: 0;
  border-radius: 10px 10px 0 0;
}

.map-status {
  min-height: 40px;
  align-items: center;
  padding: 0 16px;
  margin: 0;
  border-top: 1px solid #eef0f6;
  color: #7d859c;
  font-size: 12px;
}

.scan-summary.scan-summary {
  position: static;
  display: grid;
  gap: 12px;
  align-content: stretch;
}

.scan-summary .summary-item {
  padding: 16px 18px;
  border: 1px solid #e8e4f0;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 10px 24px rgba(39, 32, 68, 0.04);
}

.scan-summary .summary-item span {
  color: #7d859c;
  font-size: 13px;
}

.scan-summary .summary-item strong {
  color: #172044;
  font-size: 17px;
  font-weight: 800;
}

.summary-item--hero.summary-item--hero {
  min-height: 86px;
  border-color: #dfd4ff;
  background: linear-gradient(135deg, #fff 0%, #f8f4ff 100%) !important;
}

.summary-item--hero strong {
  color: #7a4df3 !important;
  font-size: 25px !important;
}

.summary-status-card.summary-status-card {
  min-height: 110px;
}

.summary-status-card p {
  display: block;
  color: #7d859c;
}

.scan-progress {
  height: 7px;
  margin: 13px 0 8px;
  background: #e7e5ee;
}

.keyword-list {
  max-height: none;
  gap: 8px;
}

.keyword-list :deep(.el-tag) {
  height: 28px;
  border-color: #ddd8fa;
  border-radius: 8px;
  background: #fff;
  color: #7656e8;
  font-weight: 700;
}

.next-action-card.next-action-card {
  grid-template-columns: 1fr;
  gap: 10px;
}

.next-action-card button {
  position: relative;
  min-height: 42px;
  padding: 0 68px 0 30px;
  border: 0;
  background: transparent;
}

.next-action-card button::before {
  content: '';
  position: absolute;
  top: 9px;
  left: 2px;
  width: 10px;
  height: 10px;
  border: 5px solid #efeaf9;
  border-radius: 50%;
  background: #7656e8;
}

.next-action-card button::after {
  content: '查看';
  position: absolute;
  top: 5px;
  right: 0;
  min-width: 54px;
  height: 32px;
  padding: 0 12px;
  border: 1px solid #ddd5fb;
  border-radius: 7px;
  color: #7656e8;
  font-size: 13px;
  font-weight: 800;
  line-height: 30px;
  text-align: center;
}

.next-action-card button:nth-of-type(2)::after {
  content: '立即分析';
}

.next-action-card button:nth-of-type(3)::after {
  content: '导出';
}

.next-action-card strong {
  color: #263654;
  font-size: 14px;
}

.next-action-card small {
  margin-top: 3px;
  color: #7d859c;
  font-size: 12px;
}

.result-panel.result-panel {
  padding: 18px 20px 14px;
  margin: 0 0 16px;
  border: 1px solid #e7e2f1;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(39, 32, 68, 0.045);
}

.result-toolbar.result-toolbar {
  padding-bottom: 14px;
  margin-bottom: 0;
}

.result-toolbar h3 {
  color: #19264a;
  font-size: 21px;
  font-weight: 800;
}

.result-toolbar h3 span {
  color: #7d859c;
  font-size: 13px;
}

.result-toolbar p {
  margin-top: 8px;
  color: #7d859c;
}

.result-actions :deep(.el-button) {
  height: 38px;
  border-radius: 8px;
  font-weight: 800;
}

.result-panel :deep(.el-table) {
  border-color: #eef0f6;
  border-radius: 10px;
}

.result-panel :deep(.el-table th.el-table__cell) {
  height: 48px;
  background: #f7f7fb;
  color: #60677c;
}

.result-panel :deep(.el-table .el-table__cell) {
  padding: 7px 0;
}

.result-pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 18px;
  min-height: 46px;
  color: #66708a;
  font-size: 13px;
}

.result-pagination :deep(.el-pagination.is-background .el-pager li.is-active) {
  background: #7656e8;
}

@media (max-width: 1280px) {
  .filter-actions {
    grid-template-columns: 1fr;
  }

  .filter-body.filter-body {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .factory-leads-page.factory-leads-page {
    padding: 14px;
  }

  .filter-row.filter-row {
    padding: 14px;
  }

  .lead-radar-strip.lead-radar-strip {
    grid-template-columns: 1fr;
  }
}

.lead-main-column {
  display: grid;
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  gap: 14px;
}

.filter-body.filter-body {
  align-items: start;
}

.map-card.map-card {
  min-height: 0;
  width: 100%;
  max-width: 100%;
  min-width: 0 !important;
  justify-self: stretch;
  box-sizing: border-box;
}

.map-canvas.map-canvas {
  height: 304px;
  flex: 0 0 auto;
}

.result-panel.result-panel {
  margin-top: 0;
  width: 100%;
  max-width: 100%;
  min-width: 0 !important;
  justify-self: stretch;
  box-sizing: border-box;
  overflow: hidden;
}

.result-panel :deep(.el-table) {
  width: 100% !important;
}

.result-panel :deep(.el-table__body-wrapper),
.result-panel :deep(.el-table__header-wrapper),
.result-panel :deep(.el-table__inner-wrapper) {
  max-width: 100%;
}

.scan-summary.scan-summary {
  align-content: start;
}

@media (max-width: 1280px) {
  .lead-main-column {
    gap: 12px;
  }
}
</style>
