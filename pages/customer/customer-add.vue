<template>
  <view class="container" :class="{'dark-mode': $isDark}">
    <!-- 背景光斑 -->
    <view class="ambient-blob"></view>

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
        <picker :range="genderOptions" @change="e => form.gender = genderOptions[e.detail.value]">
          <view class="picker-row">
            <text :class="form.gender ? 'picker-value' : 'picker-placeholder'">{{ form.gender || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>
      <view class="form-item">
        <text class="form-label">意向等级</text>
        <picker :range="intentionOptions" range-key="label" @change="e => form.intention = intentionOptions[e.detail.value].value">
          <view class="picker-row">
            <text :class="form.intention ? 'picker-value' : 'picker-placeholder'">{{ getIntentionLabel(form.intention) || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>
      <view class="form-item">
        <text class="form-label">客户状态</text>
        <picker :range="statusOptions" range-key="label" @change="e => form.customerStatus = statusOptions[e.detail.value].value">
          <view class="picker-row">
            <text :class="form.customerStatus != null ? 'picker-value' : 'picker-placeholder'">{{ getStatusLabel(form.customerStatus) || '请选择' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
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
      <view class="form-item">
        <text class="form-label">停车位</text>
        <input class="form-input" v-model="form.parkingSpaces" placeholder="0" type="number" />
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
        <text class="form-label">客情概览</text>
        <textarea class="form-textarea" v-model="form.customerSituation" placeholder="请描述客户整体情况..." :maxlength="1000" />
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
        <picker mode="date" :value="form.visitDate" @change="e => form.visitDate = e.detail.value">
          <view class="picker-row">
            <text :class="form.visitDate ? 'picker-value' : 'picker-placeholder'">{{ form.visitDate || '请选择日期' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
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
        <text class="form-label">客户类别</text>
        <input class="form-input" v-model="form.customerCategory" placeholder="如：园区招商/厂房租赁" />
      </view>
      <view class="form-item">
        <text class="form-label">下次跟进</text>
        <picker mode="date" :value="nextFollowDate" @change="e => nextFollowDate = e.detail.value">
          <view class="picker-row">
            <text :class="nextFollowDate ? 'picker-value' : 'picker-placeholder'">{{ nextFollowDate || '请选择日期' }}</text>
            <text class="picker-arrow">›</text>
          </view>
        </picker>
      </view>
    </view>

    <!-- 提交按钮 -->
    <view class="submit-area">
      <button class="submit-btn" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : (isEdit ? '保存修改' : '新增客户') }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { addCustomer, updateCustomer, getCustomer, listCustomer } from '@/api/customer'
import { getCustomerIndustryChain, saveCustomerIndustryChain } from '@/api/customerIndustryChain'
import { canCustomerAdd, canCustomerEdit } from '@/utils/customerPerms'

const { proxy } = getCurrentInstance()
const isEdit = ref(false)
const submitting = ref(false)
const nextFollowDate = ref('')

const genderOptions = ['男', '女']
const intentionOptions = [
  { label: 'A类客户（高意向）', value: 'A类客户' },
  { label: 'B类客户（中意向）', value: 'B类客户' },
  { label: 'C类客户（低意向）', value: 'C类客户' },
  { label: 'D类客户（待培育）', value: 'D类客户' }
]
const statusOptions = [
  { label: '潜在客户', value: 0 },
  { label: '意向客户', value: 1 },
  { label: '成交客户', value: 2 }
]

const form = ref({
  customerName: '',
  contactPerson: '',
  contactPhone: '',
  gender: '',
  intention: '',
  customerStatus: 0,
  companyAddress: '',
  region: '',
  industryType: '',
  mainProducts: '',
  outputValue: '',
  taxRevenue: '',
  siteNature: '',
  area: '',
  rent: '',
  requiredArea: '',
  requiredLayout: '',
  parkingSpaces: '',
  painPoints: '',
  customerSituation: '',
  visitDate: '',
  visitChannel: '',
  visitCount: '',
  customerCategory: ''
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

function getStatusLabel(val) {
  if (val == null) return ''
  const found = statusOptions.find(o => o.value === val)
  return found ? found.label : ''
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
      if (d.area != null) form.value.area = String(d.area)
      if (d.rent != null) form.value.rent = String(d.rent)
      if (d.requiredArea != null) form.value.requiredArea = String(d.requiredArea)
      if (d.parkingSpaces != null) form.value.parkingSpaces = String(d.parkingSpaces)
      if (d.visitCount != null) form.value.visitCount = String(d.visitCount)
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
  submitting.value = true
  try {
    // 构建提交数据
    const data = { ...form.value }
    // 数字字段转换（与后端 CustomerInfo：outputValue、taxRevenue 一致）
    if (data.outputValue !== '' && data.outputValue != null) data.outputValue = parseFloat(data.outputValue) || null
    if (data.taxRevenue !== '' && data.taxRevenue != null) data.taxRevenue = parseFloat(data.taxRevenue) || null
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
