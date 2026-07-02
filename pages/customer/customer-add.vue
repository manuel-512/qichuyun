<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

    <!-- 快速导入 -->
    <view class="form-card import-card" v-if="!isEdit">
      <view class="import-main">
        <view>
          <view class="card-title import-title">快速导入</view>
          <text class="import-desc">选择Excel文件，自动识别字段并填充下方表单</text>
        </view>
        <button class="import-btn" @click="handleExcelImport" :disabled="importing">
          {{ importing ? '识别中...' : '从Excel导入' }}
        </button>
      </view>
      <view class="import-tip" v-if="importFileName">已识别：{{ importFileName }}</view>
    </view>

    <!-- 基本信息 -->
    <view class="form-card">
      <view class="card-title">基本信息</view>
      <view class="form-item">
        <text class="form-label required">客户名称</text>
        <input class="form-input" v-model="form.customerName" placeholder="请输入客户/企业名称" />
      </view>
      <view class="form-item">
        <text class="form-label required">联系人</text>
        <input class="form-input" v-model="form.contactPerson" placeholder="请输入联系人姓名" />
      </view>
      <view class="form-item">
        <text class="form-label required">联系电话</text>
        <input class="form-input" v-model="form.contactPhone" placeholder="请输入联系电话" type="tel" />
      </view>
      <view class="form-item">
        <text class="form-label">性别</text>
        <AppPickerField v-model="form.gender" :options="genderOptions" title="选择性别">
          <view class="picker-row">
            <text :class="form.gender ? 'picker-value' : 'picker-placeholder'">{{ form.gender || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">出生日期</text>
          <AppPickerField v-model="form.birthDate" type="date" title="选择出生日期" @change="handleBirthDateChange">
            <view class="picker-row">
              <text :class="form.birthDate ? 'picker-value' : 'picker-placeholder'">{{ form.birthDate || '请选择' }}</text>
              <text class="picker-arrow">›</text>
            </view>
          </AppPickerField>
        </view>
        <view class="half-item">
          <text class="form-label">星座</text>
          <input class="form-input" v-model="form.constellation" placeholder="自动生成" disabled />
        </view>
      </view>
      <view class="form-item">
        <text class="form-label">意向</text>
        <AppPickerField v-model="form.intention" :options="intentionOptions" title="选择意向">
          <view class="picker-row">
            <text :class="form.intention ? 'picker-value' : 'picker-placeholder'">{{ getIntentionLabel(form.intention) || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
      <view class="form-item">
        <text class="form-label">客户分类</text>
        <AppPickerField v-model="form.customerCategory" :options="categoryOptions" title="选择客户分类">
          <view class="picker-row">
            <text :class="form.customerCategory ? 'picker-value' : 'picker-placeholder'">{{ getCategoryLabel(form.customerCategory) || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
      <view class="form-item">
        <text class="form-label">客户状态</text>
        <AppPickerField v-model="form.customerStatus" :options="statusOptions" title="选择客户状态">
          <view class="picker-row">
            <text :class="form.customerStatus != null ? 'picker-value' : 'picker-placeholder'">{{ getStatusLabel(form.customerStatus) || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
      <view class="form-item">
        <text class="form-label">状态</text>
        <AppPickerField v-model="form.visitStatus" :options="visitStatusOptions" title="选择到访状态">
          <view class="picker-row">
            <text :class="form.visitStatus ? 'picker-value' : 'picker-placeholder'">{{ form.visitStatus || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
    </view>

    <!-- 公司信息 -->
    <view class="form-card">
      <view class="card-title">公司信息</view>
      <view class="form-item">
        <text class="form-label">企业地址</text>
        <input class="form-input" v-model="form.companyAddress" placeholder="请输入企业地址" />
      </view>
      <view class="form-item">
        <text class="form-label">所在区域</text>
        <input class="form-input" v-model="form.region" placeholder="请输入所在区域" />
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">土地类别</text>
          <input class="form-input" v-model="form.landCategory" placeholder="请输入土地类别" />
        </view>
        <view class="half-item">
          <text class="form-label">供地/产业园</text>
          <input class="form-input" v-model="form.landSupplyPark" placeholder="请输入产业园" />
        </view>
      </view>
      <view class="form-item">
        <text class="form-label">行业类型</text>
        <input class="form-input" v-model="form.industryType" placeholder="请输入行业类型" />
      </view>
      <view class="form-item">
        <text class="form-label">主营产品</text>
        <input class="form-input" v-model="form.mainProducts" placeholder="请输入主营产品" />
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">产值(万)</text>
          <input class="form-input" v-model="form.outputValue" placeholder="0" type="digit" />
        </view>
        <view class="half-item">
          <text class="form-label">税收(万)</text>
          <input class="form-input" v-model="form.taxRevenue" placeholder="0" type="digit" />
        </view>
      </view>
      <view class="form-item">
        <text class="form-label">注册金(万)</text>
        <input class="form-input" v-model="form.registeredCapital" placeholder="请输入注册资本" type="digit" />
      </view>
    </view>

    <!-- 场地信息 -->
    <view class="form-card">
      <view class="card-title">场地信息</view>
      <view class="form-item">
        <text class="form-label">场地性质</text>
        <input class="form-input" v-model="form.siteNature" placeholder="如：自有/租赁" />
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">面积(㎡)</text>
          <input class="form-input" v-model="form.area" placeholder="0" type="digit" />
        </view>
        <view class="half-item">
          <text class="form-label">租金(元)</text>
          <input class="form-input" v-model="form.rent" placeholder="0" type="digit" />
        </view>
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">需求面积(㎡)</text>
          <input class="form-input" v-model="form.requiredArea" placeholder="0" type="digit" />
        </view>
        <view class="half-item">
          <text class="form-label">需求布局</text>
          <input class="form-input" v-model="form.requiredLayout" placeholder="如：独栋" />
        </view>
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">需求楼层</text>
          <input class="form-input" v-model="form.requiredFloor" placeholder="如：1-3层" />
        </view>
        <view class="half-item">
          <text class="form-label">宿舍间数</text>
          <input class="form-input" v-model="form.dormitoryCount" placeholder="0" type="number" />
        </view>
      </view>
      <view class="form-item half-row">
        <view class="half-item">
          <text class="form-label">停车位</text>
          <input class="form-input" v-model="form.parkingSpaces" placeholder="0" type="number" />
        </view>
        <view class="half-item">
          <text class="form-label">需求说明</text>
          <input class="form-input" v-model="form.requiredSpaceNote" placeholder="如：整栋/连层" />
        </view>
      </view>
    </view>

    <!-- 客户分析 -->
    <view class="form-card">
      <view class="card-title">客户分析</view>
      <view class="form-item">
        <text class="form-label">企业痛点</text>
        <textarea class="form-textarea" v-model="form.painPoints" placeholder="请描述客户当前痛点..." :maxlength="500" />
      </view>
      <view class="form-item">
        <text class="form-label">成交抗性</text>
        <textarea class="form-textarea" v-model="form.dealResistance" placeholder="请记录影响成交的阻力..." :maxlength="500" />
      </view>
      <view class="form-item">
        <text class="form-label">客情概览</text>
        <textarea class="form-textarea" v-model="form.customerSituation" placeholder="请描述客户整体情况..." :maxlength="1000" />
      </view>
      <view class="form-item">
        <text class="form-label">备注</text>
        <textarea class="form-textarea" v-model="form.remark" placeholder="请输入备注..." :maxlength="500" />
      </view>
    </view>

    <!-- 产业链位置 -->
    <view class="form-card">
      <view class="card-title">产业链位置</view>
      <view class="form-item">
        <text class="form-label">产业链描述</text>
        <textarea class="form-textarea" v-model="chainForm.chainText" placeholder="如：上游原材料 → 关键部件 → 整车厂" :maxlength="500" />
      </view>
      <view class="form-item">
        <text class="form-label">上游节点</text>
        <input class="form-input" v-model="chainForm.upstreamNode" placeholder="如：原材料供应商" />
      </view>
      <view class="form-item">
        <text class="form-label">下游节点</text>
        <input class="form-input" v-model="chainForm.downstreamNode" placeholder="如：整车厂/主机厂" />
      </view>
    </view>

    <!-- 跟进信息 -->
    <view class="form-card">
      <view class="card-title">跟进信息</view>
      <view class="form-item">
        <text class="form-label">到访日期</text>
        <AppPickerField v-model="form.visitDate" type="date" title="选择到访日期">
          <view class="picker-row">
            <text :class="form.visitDate ? 'picker-value' : 'picker-placeholder'">{{ form.visitDate || '请选择日期' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
      <view class="form-item">
        <text class="form-label">到访渠道</text>
        <input class="form-input" v-model="form.visitChannel" placeholder="如：自主来访/电话邀约" />
      </view>
      <view class="form-item">
        <text class="form-label">到访次数</text>
        <input class="form-input" v-model="form.visitCount" placeholder="0" type="number" />
      </view>
      <view class="form-item">
        <text class="form-label">跟单员</text>
        <input class="form-input" v-model="form.follower" placeholder="请输入跟单员" />
      </view>
      <view class="form-item">
        <text class="form-label">下次跟进</text>
        <AppPickerField v-model="nextFollowDate" type="date" title="选择下次跟进日期">
          <view class="picker-row">
            <text :class="nextFollowDate ? 'picker-value' : 'picker-placeholder'">{{ nextFollowDate || '请选择日期' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </AppPickerField>
      </view>
    </view>

    <!-- 提交按钮 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : (isEdit ? '保存修改' : '新增客户') }}
      </button>
    </view>
    <AppOverlayHost />
  </view>
</template>

<script setup>
import { ref, getCurrentInstance, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { addCustomer, updateCustomer, getCustomer, listCustomer, importCustomerPreview } from '@/api/customer'
import { getCustomerIndustryChain, saveCustomerIndustryChain } from '@/api/customerIndustryChain'
import { canCustomerAdd, canCustomerEdit } from '@/utils/customerPerms'
import { getConstellation } from '@/utils/constellation'
import { chooseExcelFile, isCancelError } from '@/utils/ExcelFilePicker'
import AppPickerField from '@/components/AppPickerField.vue'
import AppOverlayHost from '@/components/AppOverlayHost.vue'

const { proxy } = getCurrentInstance()
const isEdit = ref(false)
const submitting = ref(false)
const importing = ref(false)
const importFileName = ref('')
const nextFollowDate = ref('')

const genderOptions = ['男', '女']
const intentionOptions = [
  { label: '高', value: '高' },
  { label: '一般', value: '一般' },
  { label: '无', value: '无' },
  { label: '非本案客户', value: '非本案客户' }
]
const categoryOptions = [
  { label: 'A类客户', value: 'A' },
  { label: 'B类客户', value: 'B' },
  { label: 'C类客户', value: 'C' },
  { label: 'D类客户', value: 'D' }
]
const statusOptions = [
  { label: '潜在客户', value: 0 },
  { label: '意向客户', value: 1 },
  { label: '成交客户', value: 2 }
]
const visitStatusOptions = ['到访', '非到访', '交付', '签约'].map(v => ({ label: v, value: v }))

const form = ref({
  customerName: '',
  contactPerson: '',
  contactPhone: '',
  gender: '',
  birthDate: '',
  constellation: '',
  intention: '',
  customerCategory: '',
  customerStatus: 0,
  visitStatus: '',
  companyAddress: '',
  region: '',
  landCategory: '',
  landSupplyPark: '',
  industryType: '',
  mainProducts: '',
  outputValue: '',
  taxRevenue: '',
  registeredCapital: '',
  siteNature: '',
  area: '',
  rent: '',
  requiredArea: '',
  requiredFloor: '',
  requiredSpaceNote: '',
  requiredLayout: '',
  dormitoryCount: '',
  parkingSpaces: '',
  painPoints: '',
  dealResistance: '',
  customerSituation: '',
  visitDate: '',
  visitChannel: '',
  visitCount: '',
  follower: '',
  remark: ''
})

const chainForm = ref({
  chainText: '',
  upstreamNode: '',
  downstreamNode: ''
})

function getIntentionLabel(val) {
  if (!val) return ''
  const found = intentionOptions.find(o => o.value === val)
  return found ? found.label : val
}

function getCategoryLabel(val) {
  if (!val) return ''
  const normalized = normalizeCategoryValue(val)
  const found = categoryOptions.find(o => o.value === normalized)
  return found ? found.label : val
}

function getStatusLabel(val) {
  if (val == null) return ''
  const found = statusOptions.find(o => o.value === val)
  return found ? found.label : ''
}

function migrateLegacyCategory() {
  const raw = String(form.value.intention || '').trim()
  const match = raw.match(/^([A-D])类客户$/)
  if (match) {
    if (!form.value.customerCategory) form.value.customerCategory = match[1]
    form.value.intention = ''
  }
  form.value.customerCategory = normalizeCategoryValue(form.value.customerCategory)
}

function normalizeCategoryValue(value) {
  if (!value) return ''
  const match = String(value).trim().match(/^([A-D])/i)
  return match ? match[1].toUpperCase() : String(value).trim()
}

function syncConstellation() {
  const constellation = getConstellation(form.value.birthDate)
  if (constellation) {
    form.value.constellation = constellation
  } else if (!form.value.birthDate) {
    form.value.constellation = ''
  }
}

function handleBirthDateChange(e) {
  form.value.birthDate = e.detail.value
  syncConstellation()
}

watch(() => form.value.birthDate, syncConstellation)

function normalizePreviewDate(value) {
  if (!value) return ''
  if (typeof value === 'string') return value.slice(0, 10)
  return ''
}

function applyImportedCustomer(data) {
  if (!data || typeof data !== 'object') return 0
  let count = 0
  Object.keys(form.value).forEach(key => {
    if (data[key] !== undefined && data[key] !== null && data[key] !== '') {
      form.value[key] = String(data[key])
      count++
    }
  })
  if (data.customerStatus !== undefined && data.customerStatus !== null) {
    form.value.customerStatus = Number(data.customerStatus)
  }
  migrateLegacyCategory()
  if (data.visitDate) {
    form.value.visitDate = normalizePreviewDate(data.visitDate)
  }
  if (data.nextFollowTime) {
    nextFollowDate.value = normalizePreviewDate(data.nextFollowTime)
  }
  syncConstellation()
  return count
}

async function handleExcelImport() {
  if (importing.value) return
  importing.value = true
  try {
    const file = await chooseExcelFile()
    const res = await importCustomerPreview(file.path)
    if (res.code === 200 && res.data) {
      const count = applyImportedCustomer(res.data)
      importFileName.value = file.name
      proxy.$modal.msgSuccess(count ? 'Excel数据已识别，请检查后提交' : '未识别到可填充字段')
    } else {
      proxy.$modal.msgError((res && res.msg) || 'Excel识别失败')
    }
  } catch (e) {
    const message = typeof e === 'string' ? e : (e && (e.message || e.msg)) || 'Excel识别失败'
    if (!isCancelError(e) && !String(message).includes('cancel')) {
      proxy.$modal.msgError(message)
    }
  } finally {
    importing.value = false
  }
}

async function loadForEdit(id) {
  try {
    const res = await getCustomer(id)
    if (res.code === 200 && res.data) {
      const d = res.data
      // 填充表单
      Object.keys(form.value).forEach(key => {
        if (d[key] != null) form.value[key] = d[key]
      })
      form.value.id = d.id
      // 处理日期
      if (d.visitDate) form.value.visitDate = d.visitDate.substring(0, 10)
      if (d.nextFollowTime) nextFollowDate.value = d.nextFollowTime.substring(0, 10)
      // 数字转字符串给input显示
      if (d.outputValue != null) form.value.outputValue = String(d.outputValue)
      if (d.taxRevenue != null) form.value.taxRevenue = String(d.taxRevenue)
      if (d.registeredCapital != null) form.value.registeredCapital = String(d.registeredCapital)
      if (d.area != null) form.value.area = String(d.area)
      if (d.rent != null) form.value.rent = String(d.rent)
      if (d.requiredArea != null) form.value.requiredArea = String(d.requiredArea)
      if (d.dormitoryCount != null) form.value.dormitoryCount = String(d.dormitoryCount)
      if (d.parkingSpaces != null) form.value.parkingSpaces = String(d.parkingSpaces)
      if (d.visitCount != null) form.value.visitCount = String(d.visitCount)
      migrateLegacyCategory()
      syncConstellation()
    }
    await loadIndustryChain(id)
  } catch (e) { proxy.$modal.msgError('加载客户信息失败') }
}

async function loadIndustryChain(id) {
  try {
    const res = await getCustomerIndustryChain(id)
    if (res.code === 200 && res.data) {
      chainForm.value.chainText = res.data.chainText || ''
      chainForm.value.upstreamNode = res.data.upstreamNode || ''
      chainForm.value.downstreamNode = res.data.downstreamNode || ''
      return
    }
  } catch (e) {}
  chainForm.value.chainText = ''
  chainForm.value.upstreamNode = ''
  chainForm.value.downstreamNode = ''
}

function validate() {
  if (!form.value.customerName || !form.value.customerName.trim()) {
    proxy.$modal.msgError('请输入客户名称'); return false
  }
  if (!form.value.contactPerson || !form.value.contactPerson.trim()) {
    proxy.$modal.msgError('请输入联系人'); return false
  }
  if (!form.value.contactPhone || !form.value.contactPhone.trim()) {
    proxy.$modal.msgError('请输入联系电话'); return false
  }
  return true
}

async function saveIndustryChain(customerId) {
  if (!customerId) return
  const payload = {
    customerId,
    chainText: chainForm.value.chainText || null,
    upstreamNode: chainForm.value.upstreamNode || null,
    downstreamNode: chainForm.value.downstreamNode || null
  }
  try {
    await saveCustomerIndustryChain(payload)
  } catch (e) {
    console.warn('[customer/add] saveIndustryChain failed', e)
  }
}

async function handleSubmit() {
  if (!validate()) return
  syncConstellation()
  migrateLegacyCategory()
  submitting.value = true
  try {
    // 构建提交数据
    const data = { ...form.value }
    // 数字字段转换（与后端 CustomerInfo：outputValue、taxRevenue 一致）
    if (data.outputValue !== '' && data.outputValue != null) data.outputValue = parseFloat(data.outputValue) || null
    if (data.taxRevenue !== '' && data.taxRevenue != null) data.taxRevenue = parseFloat(data.taxRevenue) || null
    if (data.registeredCapital !== '' && data.registeredCapital != null) data.registeredCapital = parseFloat(data.registeredCapital) || null
    if (data.area) data.area = parseFloat(data.area) || null
    if (data.rent) data.rent = parseFloat(data.rent) || null
    if (data.requiredArea) data.requiredArea = parseFloat(data.requiredArea) || null
    if (data.dormitoryCount) data.dormitoryCount = parseInt(data.dormitoryCount, 10) || null
    if (data.parkingSpaces) data.parkingSpaces = parseInt(data.parkingSpaces, 10) || null
    if (data.visitCount) data.visitCount = parseInt(data.visitCount, 10) || null
    // 下次跟进时间
    if (nextFollowDate.value) data.nextFollowTime = nextFollowDate.value + ' 09:00:00'
    // 清理空字符串
    Object.keys(data).forEach(k => { if (data[k] === '') data[k] = null })

    let res
    let savedId = null
    if (isEdit.value) {
      res = await updateCustomer(data)
      savedId = data.id
    } else {
      // 与 Web 一致：同名企业已存在则改为更新
      const listRes = await listCustomer({ customerName: data.customerName, pageNum: 1, pageSize: 20 })
      const rows = listRes.rows || []
      const existing = rows.find(c => c.customerName === data.customerName)
      if (existing) {
        data.id = existing.id
        res = await updateCustomer(data)
        if (res.code === 200) {
          await saveIndustryChain(data.id)
          proxy.$modal.msgSuccess('该企业已存在，已更新客户信息')
          setTimeout(() => uni.navigateBack(), 1500)
          return
        }
      } else {
        res = await addCustomer(data)
        if (res.code === 200) savedId = res.data
      }
    }
    if (res.code === 200) {
      await saveIndustryChain(savedId || data.id)
      proxy.$modal.msgSuccess(isEdit.value ? '修改成功' : '新增成功')
      setTimeout(() => uni.navigateBack(), 1500)
    } else {
      proxy.$modal.msgError(res.msg || '操作失败')
    }
  } catch (e) {
    proxy.$modal.msgError('提交失败')
  } finally {
    submitting.value = false
  }
}

onLoad((options) => {
  if (options.id) {
    if (!canCustomerEdit()) {
      proxy.$modal.msgError('无编辑客户权限（system:customer:edit）')
      setTimeout(() => uni.navigateBack(), 1200)
      return
    }
    isEdit.value = true
    uni.setNavigationBarTitle({ title: '编辑客户' })
    loadForEdit(options.id)
  } else if (!canCustomerAdd()) {
    proxy.$modal.msgError('无新增客户权限（system:customer:add）')
    setTimeout(() => uni.navigateBack(), 1200)
  }
})
</script>



<style lang="scss" scoped>
.container {
  min-height: 100vh;
  background: var(--bg-base);
  padding: 32rpx;
  position: relative;
  overflow: hidden;
}

/* 光斑背景 */
.ambient-blob {
  position: absolute; top: -10vh; right: -20vw;
  width: 70vw; height: 70vw; border-radius: 50%;
  background: rgba(191, 162, 219, 0.4); filter: blur(80px);
  z-index: 0; pointer-events: none;
}

.form-card {
  position: relative; z-index: 1;
  background: rgba(255,255,255,0.7); backdrop-filter: blur(24px); -webkit-backdrop-filter: blur(24px);
  border-radius: 36rpx;
  padding: 40rpx 32rpx;
  margin-bottom: 24rpx;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(255,255,255,0.8);
  animation: slideInUp 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) both;

  .card-title {
    font-size: 34rpx;
    font-weight: 800;
    color: var(--text-title);
    margin-bottom: 32rpx;
    padding-bottom: 24rpx;
    border-bottom: 1px solid rgba(191,162,219,0.2);
  }
}

.import-card {
  padding: 32rpx;
}

.import-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24rpx;
}

.import-title {
  margin-bottom: 10rpx !important;
  padding-bottom: 0 !important;
  border-bottom: none !important;
}

.import-desc {
  display: block;
  font-size: 24rpx;
  line-height: 34rpx;
  color: var(--text-muted);
}

.import-btn {
  flex-shrink: 0;
  min-width: 200rpx;
  height: 76rpx;
  line-height: 76rpx;
  border-radius: 24rpx;
  background: var(--brand);
  color: #fff;
  font-size: 26rpx;
  font-weight: 800;
  padding: 0 24rpx;
  box-shadow: 0 12rpx 28rpx rgba(191,162,219,0.35);
}

.import-btn[disabled] {
  opacity: 0.65;
}

.import-tip {
  margin-top: 20rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
  word-break: break-all;
}

@keyframes slideInUp { from { opacity: 0; transform: translateY(30rpx); } to { opacity: 1; transform: translateY(0); } }

.form-item {
  margin-bottom: 32rpx;

  &.half-row {
    display: flex;
    gap: 24rpx;
    .half-item { flex: 1; }
  }

  .form-label {
    font-size: 26rpx;
    color: var(--text-title);
    margin-bottom: 16rpx;
    display: block;
    font-weight: 800;
    letter-spacing: 0.02em;

    &.required::before {
      content: '* ';
      color: var(--error);
    }
  }

  .form-input {
    width: 100%; height: 100rpx;
    background: rgba(255,255,255,0.6);
    border: 1px solid rgba(191,162,219,0.3);
    border-radius: 28rpx; padding: 0 32rpx;
    font-size: 30rpx; color: var(--text-title);
    box-sizing: border-box; transition: all 0.3s ease;
    box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02);
    
    &:focus { background: #fff; border-color: var(--brand); box-shadow: 0 0 0 4rpx rgba(191,162,219,0.2); }
  }

  .form-textarea {
    width: 100%; height: 240rpx;
    background: rgba(255,255,255,0.6);
    border: 1px solid rgba(191,162,219,0.3);
    border-radius: 28rpx; padding: 28rpx 32rpx;
    font-size: 30rpx; color: var(--text-title);
    box-sizing: border-box; transition: all 0.3s ease;
    box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02);
    
    &:focus { background: #fff; border-color: var(--brand); box-shadow: 0 0 0 4rpx rgba(191,162,219,0.2); }
  }
}

.picker-row {
  display: flex; justify-content: space-between; align-items: center; height: 100rpx;
  background: rgba(255,255,255,0.6); border: 1px solid rgba(191,162,219,0.3);
  border-radius: 28rpx; padding: 0 32rpx;
  box-shadow: inset 0 2rpx 8rpx rgba(0,0,0,0.02); transition: all 0.3s;

  &:active { background: #fff; }

  .picker-value { font-size: 30rpx; color: var(--brand); font-weight: 700; flex: 1; }
  .picker-placeholder { font-size: 30rpx; color: var(--text-secondary); font-weight: 600; flex: 1; text-align: left; }
  .picker-arrow { font-size: 36rpx; color: var(--text-muted); }
}

.submit-area {
  padding: 40rpx 0 80rpx; position: relative; z-index: 1;

  .submit-btn {
    background: linear-gradient(135deg, var(--brand), var(--brand-light));
    color: #fff; border-radius: 36rpx;
    height: 112rpx; line-height: 112rpx;
    font-size: 34rpx; font-weight: 800; border: none;
    box-shadow: 0 12rpx 32rpx rgba(191,162,219,0.4), inset 0 2rpx 4rpx rgba(255,255,255,0.4);
    border: 1px solid rgba(255,255,255,0.5);
    transition: all 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);

    &[disabled] { opacity: 0.6; }
    &:active { transform: scale(0.95); box-shadow: 0 4rpx 16rpx rgba(191,162,219,0.2); }
  }
}
</style>
