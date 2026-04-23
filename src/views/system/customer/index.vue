<template>
  <div class="app-container">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="mb20">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.totalCount || 0 }}</div>
            <div class="stat-label">客户总数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.potentialCount || 0 }}</div>
            <div class="stat-label">潜在客户</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.intentionCount || 0 }}</div>
            <div class="stat-label">意向客户</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.dealCount || 0 }}</div>
            <div class="stat-label">成交客户</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 可视化图表区域 -->
    <el-row :gutter="20" class="mb20">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">客户区域分布</span>
          </template>
          <div ref="regionChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">客户面积分布</span>
          </template>
          <div ref="areaChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="mb20">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">行业类型分布</span>
          </template>
          <div ref="industryChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">主营产品分布</span>
          </template>
          <div ref="productChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索表单 -->
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="联系人" prop="contactPerson">
        <el-input v-model="queryParams.contactPerson" placeholder="请输入联系人" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="客户状态" prop="customerStatus">
        <el-select v-model="queryParams.customerStatus" placeholder="请选择客户状态" clearable>
          <el-option label="潜在客户" value="0" />
          <el-option label="意向客户" value="1" />
          <el-option label="成交客户" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向" prop="intention">
        <el-select v-model="queryParams.intention" placeholder="请选择意向" clearable>
          <el-option label="A类客户" value="A类客户" />
          <el-option label="B类客户" value="B类客户" />
          <el-option label="C类客户" value="C类客户" />
          <el-option label="D类客户" value="D类客户" />
        </el-select>
      </el-form-item>
      <el-form-item label="区域" prop="region">
        <el-input v-model="queryParams.region" placeholder="请输入区域" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="主营产品" prop="mainProducts">
        <el-input v-model="queryParams.mainProducts" placeholder="请输入主营产品" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="行业类型" prop="industryType">
        <el-input v-model="queryParams.industryType" placeholder="请输入行业类型" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="渠道" prop="visitChannel">
        <el-input v-model="queryParams.visitChannel" placeholder="请输入渠道" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="招商专员" prop="createBy">
        <el-select v-model="queryParams.createBy" placeholder="请选择招商专员" clearable>
          <el-option v-for="item in createByList" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['system:customer:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['system:customer:export']">导出</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="customerList">
      <el-table-column label="意向" align="center" prop="intention" width="100" />
      <el-table-column label="企业名称" align="center" width="150">
        <template #default="scope">
          <el-link type="primary" @click="handleShowDetail(scope.row)">{{ scope.row.customerName }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="招商专员" align="center" width="110">
        <template #default="scope">
          {{ scope.row.createByRealName || scope.row.createBy || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="联系人" align="center" prop="contactPerson" width="100" />

      <el-table-column label="区域" align="center" prop="region" width="100" />
      <el-table-column label="企业定位" align="center" prop="companyAddress" width="200" show-overflow-tooltip />
      <el-table-column label="厂房图片" align="center" width="120">
        <template #default="scope">
          <div v-if="scope.row.factoryImages" style="display: flex; gap: 4px; justify-content: center;">
            <el-image
              v-for="(img, idx) in scope.row.factoryImages.split(',').filter(p => p.trim()).slice(0, 3)"
              :key="idx"
              :src="baseUrl + img.trim()"
              style="width: 30px; height: 30px; border-radius: 4px; cursor: pointer;"
              fit="cover"
              @click="handlePreviewImages(scope.row.factoryImages, idx)"
            />
          </div>
          <span v-else style="color: #ccc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="供地/产业园" align="center" prop="landSupplyPark" width="120" />
      <el-table-column label="主营产品" align="center" prop="mainProducts" width="150" show-overflow-tooltip />
      <el-table-column label="产值/万" align="center" prop="outputValue" width="120" />
      <el-table-column label="税收/万" align="center" prop="taxRevenue" width="120" />
      <el-table-column label="面积/㎡" align="center" prop="area" width="100" />
      <el-table-column label="需求面积/㎡" align="center" prop="requiredArea" width="120" />
      <el-table-column label="场地性质" align="center" prop="siteNature" width="100" />
      <el-table-column label="租金/元" align="center" prop="rent" width="100" />
      <el-table-column label="土地类别" align="center" prop="landCategory" width="120" />
      <el-table-column label="企业痛点" align="center" prop="painPoints" width="150" show-overflow-tooltip />
      <el-table-column label="渠道" align="center" prop="visitChannel" width="100" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleOpenPortrait(scope.row)" v-hasPermi="['system:customer:list']">客户画像</el-button>
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:customer:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:customer:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" v-model="open" width="800px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="快速导入">
          <el-upload
            ref="uploadRef"
            :limit="1"
            accept=".xlsx, .xls"
            :auto-upload="false"
            :on-change="handleExcelImport"
            :show-file-list="false"
            :before-upload="() => false"
          >
            <el-button type="success" plain icon="Upload">从Excel导入</el-button>
          </el-upload>
          <span style="margin-left: 10px; color: #999; font-size: 12px;">上传Excel文件自动填充表单</span>
        </el-form-item>
        <el-divider />
        <el-form-item label="客户名称" prop="customerName">
          <el-input v-model="form.customerName" placeholder="请输入客户名称" />
        </el-form-item>
        <el-form-item label="联系人" prop="contactPerson">
          <el-input v-model="form.contactPerson" placeholder="请输入联系人" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="form.contactPhone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="出生年月" prop="birthDate">
          <el-input v-model="form.birthDate" placeholder="请输入出生年月，如：2003.5" />
        </el-form-item>
        <el-form-item label="星座" prop="constellation">
          <el-input v-model="form.constellation" placeholder="请输入星座，如：金牛座" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-select v-model="form.gender" placeholder="请选择性别">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>
        <el-form-item label="意向" prop="intention">
          <el-select v-model="form.intention" placeholder="请选择意向">
            <el-option label="A类客户" value="A类客户" />
            <el-option label="B类客户" value="B类客户" />
            <el-option label="C类客户" value="C类客户" />
            <el-option label="D类客户" value="D类客户" />
          </el-select>
        </el-form-item>
        <el-form-item label="区域" prop="region">
          <el-input v-model="form.region" placeholder="请输入区域" />
        </el-form-item>
        <el-form-item label="土地类别" prop="landCategory">
          <el-input v-model="form.landCategory" placeholder="请输入土地类别" />
        </el-form-item>
        <el-form-item label="供地/产业园" prop="landSupplyPark">
          <el-input v-model="form.landSupplyPark" placeholder="请输入供地/产业园" />
        </el-form-item>
        <el-form-item label="客户状态" prop="customerStatus">
          <el-select v-model="form.customerStatus" placeholder="请选择客户状态">
            <el-option label="潜在客户" :value="0" />
            <el-option label="意向客户" :value="1" />
            <el-option label="成交客户" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="企业地址" prop="companyAddress">
          <el-input v-model="form.companyAddress" placeholder="请输入企业地址" />
        </el-form-item>
        <el-form-item label="厂房图片" prop="factoryImages">
          <el-upload
            :action="uploadUrl"
            :headers="uploadHeaders"
            list-type="picture-card"
            :file-list="fileList"
            :on-success="handleUploadSuccess"
            :on-remove="handleRemove"
            :before-upload="beforeUpload"
            multiple
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="行业类型" prop="industryType">
          <el-input v-model="form.industryType" placeholder="请输入行业类型" />
        </el-form-item>
        <el-form-item label="主营产品" prop="mainProducts">
          <el-input v-model="form.mainProducts" type="textarea" placeholder="请输入主营产品" />
        </el-form-item>
        <el-form-item label="产值/万" prop="outputValue">
          <el-input-number v-model="form.outputValue" :precision="2" :min="0" placeholder="请输入产值（万元）" style="width: 100%" />
        </el-form-item>
        <el-form-item label="税收/万" prop="taxRevenue">
          <el-input-number v-model="form.taxRevenue" :precision="2" :min="0" placeholder="请输入税收（万元）" style="width: 100%" />
        </el-form-item>
        <el-form-item label="场地性质" prop="siteNature">
          <el-input v-model="form.siteNature" placeholder="请输入场地性质" />
        </el-form-item>
        <el-form-item label="租金/元" prop="rent">
          <el-input-number v-model="form.rent" :precision="2" :min="0" placeholder="请输入租金" style="width: 100%" />
        </el-form-item>
        <el-form-item label="面积/㎡" prop="area">
          <el-input-number v-model="form.area" :precision="2" :min="0" placeholder="请输入面积" style="width: 100%" />
        </el-form-item>
        <el-form-item label="企业痛点" prop="painPoints">
          <el-input v-model="form.painPoints" type="textarea" placeholder="请输入企业痛点" />
        </el-form-item>
        <el-form-item label="成交抗性" prop="dealResistance">
          <el-input v-model="form.dealResistance" type="textarea" placeholder="请输入成交抗性" />
        </el-form-item>
        <el-form-item label="客情概览" prop="customerSituation">
          <el-input v-model="form.customerSituation" type="textarea" placeholder="请输入客情概览" />
        </el-form-item>
        <el-form-item label="需求面积/㎡" prop="requiredArea">
          <el-input-number v-model="form.requiredArea" :precision="2" :min="0" placeholder="请输入需求面积" style="width: 100%" />
        </el-form-item>
        <el-form-item label="需求户型" prop="requiredLayout">
          <el-input v-model="form.requiredLayout" placeholder="请输入需求户型" />
        </el-form-item>
        <el-form-item label="宿舍数量" prop="dormitoryCount">
          <el-input-number v-model="form.dormitoryCount" :min="0" placeholder="请输入宿舍数量" style="width: 100%" />
        </el-form-item>
        <el-form-item label="车位" prop="parkingSpaces">
          <el-input-number v-model="form.parkingSpaces" :min="0" placeholder="请输入车位数量" style="width: 100%" />
        </el-form-item>
        <el-form-item label="到访日期" prop="visitDate">
          <el-date-picker v-model="form.visitDate" type="date" placeholder="请选择到访日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="渠道" prop="visitChannel">
          <el-input v-model="form.visitChannel" placeholder="请输入渠道" />
        </el-form-item>
        <el-form-item label="客户分类" prop="customerCategory">
          <el-input v-model="form.customerCategory" placeholder="请输入客户分类" />
        </el-form-item>
        <el-form-item label="跟单员" prop="follower">
          <el-input v-model="form.follower" placeholder="请输入跟单员" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="!form.id" type="primary" @click="submitForm" v-hasPermi="['system:customer:add']">确 定</el-button>
          <el-button v-if="form.id" type="primary" @click="submitForm" v-hasPermi="['system:customer:edit']">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 图片预览对话框 -->
    <el-dialog v-model="previewVisible" title="图片预览" width="900px" append-to-body>
      <div style="position: relative; height: 600px; display: flex; align-items: center; justify-content: center;">
        <el-image
          :src="previewImages[previewIndex]"
          :preview-src-list="previewImages"
          :initial-index="previewIndex"
          fit="contain"
          style="max-width: 100%; max-height: 100%;"
          hide-on-click-modal
        />
        <el-button
          v-if="previewIndex > 0"
          @click="previewIndex--"
          circle
          style="position: absolute; left: 20px; top: 50%; transform: translateY(-50%);"
        >
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <el-button
          v-if="previewIndex < previewImages.length - 1"
          @click="previewIndex++"
          circle
          style="position: absolute; right: 20px; top: 50%; transform: translateY(-50%);"
        >
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
      <div style="text-align: center; margin-top: 10px; color: #909399;">
        {{ previewIndex + 1 }} / {{ previewImages.length }}
      </div>
    </el-dialog>

    <!-- 客户详情对话框 -->
    <el-dialog v-model="detailVisible" title="客户详情" width="700px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="企业名称">{{ detailData.customerName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ detailData.contactPerson || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detailData.contactPhone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ detailData.gender || '-' }}</el-descriptions-item>
        <el-descriptions-item label="出生年月">{{ detailData.birthDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="星座">{{ detailData.constellation || '-' }}</el-descriptions-item>
        <el-descriptions-item label="意向">{{ detailData.intention || '-' }}</el-descriptions-item>
        <el-descriptions-item label="区域">{{ detailData.region || '-' }}</el-descriptions-item>
        <el-descriptions-item label="土地类别">{{ detailData.landCategory || '-' }}</el-descriptions-item>
        <el-descriptions-item label="供地/产业园">{{ detailData.landSupplyPark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="企业地址" :span="2">{{ detailData.companyAddress || '-' }}</el-descriptions-item>
        <el-descriptions-item label="行业类型">{{ detailData.industryType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="主营产品" :span="2">{{ detailData.mainProducts || '-' }}</el-descriptions-item>
        <el-descriptions-item label="产值/万">{{ detailData.outputValue || '-' }}</el-descriptions-item>
        <el-descriptions-item label="税收/万">{{ detailData.taxRevenue || '-' }}</el-descriptions-item>
        <el-descriptions-item label="场地性质">{{ detailData.siteNature || '-' }}</el-descriptions-item>
        <el-descriptions-item label="租金/元">{{ detailData.rent || '-' }}</el-descriptions-item>
        <el-descriptions-item label="面积/㎡">{{ detailData.area || '-' }}</el-descriptions-item>
        <el-descriptions-item label="需求面积/㎡">{{ detailData.requiredArea || '-' }}</el-descriptions-item>
        <el-descriptions-item label="需求户型">{{ detailData.requiredLayout || '-' }}</el-descriptions-item>
        <el-descriptions-item label="车位">{{ detailData.parkingSpaces || '-' }}</el-descriptions-item>
        <el-descriptions-item label="到访日期">{{ detailData.visitDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="到访渠道">{{ detailData.visitChannel || '-' }}</el-descriptions-item>
        <el-descriptions-item label="客户分类">{{ detailData.customerCategory || '-' }}</el-descriptions-item>
        <el-descriptions-item label="招商专员">{{ detailData.createByRealName || detailData.createBy || '-' }}</el-descriptions-item>
        <el-descriptions-item label="跟单员">{{ detailData.follower || '-' }}</el-descriptions-item>
        <el-descriptions-item label="企业痛点" :span="2">{{ detailData.painPoints || '-' }}</el-descriptions-item>
        <el-descriptions-item label="客情概览" :span="2">{{ parseFuzzyDate(detailData.customerSituation) || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="Customer">
import { listCustomer, getCustomer, addCustomer, updateCustomer, delCustomer, exportCustomer, getCustomerStatistics } from '@/api/system/customer'
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import { getToken } from '@/utils/auth'
import { getXlsx, getEcharts } from '@/utils/lazy-loaders'
import { parseFuzzyDate } from '@/utils/fuzzyDateParser'

const router = useRouter()

// 统计数据
const statistics = ref({})
// 遮罩层
const loading = ref(true)
// 总条数
const total = ref(0)
// 客户列表数据
const customerList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 上传组件引用
const uploadRef = ref(null)
// 图表引用
const regionChartRef = ref(null)
const areaChartRef = ref(null)
const industryChartRef = ref(null)
const productChartRef = ref(null)
let regionChart = null
let areaChart = null
let industryChart = null
let productChart = null
let echarts = null

async function ensureEcharts() {
  if (!echarts) {
    echarts = await getEcharts()
  }
}

// 图片上传相关
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + '/common/upload')
const uploadHeaders = ref({ Authorization: 'Bearer ' + getToken() })
const baseUrl = import.meta.env.VITE_APP_BASE_API
const fileList = ref([])
const previewVisible = ref(false)
const previewImages = ref([])
const previewIndex = ref(0)

// 客户详情相关
const detailVisible = ref(false)
const detailData = ref({})

// 招商专员列表
const createByList = ref([])

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  customerName: undefined,
  contactPerson: undefined,
  customerStatus: undefined,
  intention: undefined,
  region: undefined,
  mainProducts: undefined,
  industryType: undefined,
  visitChannel: undefined,
  createBy: undefined
})

// 表单参数
const form = ref({})
// 表单校验
const rules = {
  customerName: [{ required: true, message: '客户名称不能为空', trigger: 'blur' }],
  contactPerson: [{ required: true, message: '联系人不能为空', trigger: 'blur' }],
  contactPhone: [{ required: true, message: '联系电话不能为空', trigger: 'blur' }]
}

/** 查询客户列表 */
function getList() {
  loading.value = true
  listCustomer(queryParams).then(response => {
    customerList.value = response.rows
    total.value = response.total
    loading.value = false

    // 招商专员筛选项：按登录账号 createBy 去重，展示真实姓名
    const createByMap = new Map()
    response.rows.forEach(item => {
      if (item.createBy && !createByMap.has(item.createBy)) {
        createByMap.set(item.createBy, item.createByRealName || item.createBy)
      }
    })
    createByList.value = Array.from(createByMap.entries()).map(([value, label]) => ({ value, label }))

    // 统计行业类型和主营产品分布
    nextTick(() => {
      initIndustryChart(response.rows)
      initProductChart(response.rows)
    })
  })
}

/** 查询统计数据 */
function getStatistics() {
  getCustomerStatistics().then(response => {
    statistics.value = response.data
    nextTick(() => {
      initRegionChart()
      initAreaChart()
    })
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.customerName = undefined
  queryParams.contactPerson = undefined
  queryParams.customerStatus = undefined
  queryParams.intention = undefined
  queryParams.region = undefined
  queryParams.mainProducts = undefined
  queryParams.industryType = undefined
  queryParams.visitChannel = undefined
  queryParams.createBy = undefined
  handleQuery()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 图片上传成功 */
function handleUploadSuccess(response, file) {
  if (response.code === 200) {
    fileList.value.push({
      name: file.name,
      url: response.url,
      path: response.fileName
    })
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

/** 删除图片 */
function handleRemove(file) {
  const url = file.url
  const index = fileList.value.findIndex(f => f.url === url)
  if (index > -1) {
    fileList.value.splice(index, 1)
  }
}

/** 预览图片 */
function handlePreviewImages(factoryImages, index) {
  previewImages.value = factoryImages.split(',').filter(p => p.trim()).map(p => baseUrl + p.trim())
  previewIndex.value = index
  previewVisible.value = true
}

/** 显示客户详情 */
function handleShowDetail(row) {
  detailData.value = row
  detailVisible.value = true
}

/** 上传前校验 */
function beforeUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB!')
    return false
  }
  return true
}

/** 表单重置 */
function reset() {
  form.value = {
    id: undefined,
    customerName: undefined,
    contactPerson: undefined,
    contactPhone: undefined,
    customerStatus: 0,
    customerAddress: undefined,
    remark: undefined
  }
  fileList.value = []
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加客户'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id
  getCustomer(id).then(response => {
    form.value = response.data
    // 将factoryImages字符串转换为fileList数组
    if (form.value.factoryImages) {
      const baseUrl = import.meta.env.VITE_APP_BASE_API
      fileList.value = form.value.factoryImages.split(',').map((path, index) => ({
        name: `图片${index + 1}`,
        url: baseUrl + path,
        path: path
      }))
    }
    open.value = true
    title.value = '修改客户'
  })
}

function handleOpenPortrait(row) {
  if (!row?.id) return
  router.push({ path: '/system/customer/ai', query: { customerId: String(row.id) } })
}

/** 提交按钮 */
function submitForm() {
  // 将fileList转换为逗号分隔的相对路径字符串
  form.value.factoryImages = fileList.value.map(f => f.path).filter(Boolean).join(',')

  if (!form.value.id) {
    // 新增时,检查企业名称是否已存在
    const query = { customerName: form.value.customerName }
    listCustomer(query).then(response => {
      const existingCustomer = response.rows.find(c => c.customerName === form.value.customerName)
      if (existingCustomer) {
        // 企业名称已存在,更新现有客户
        form.value.id = existingCustomer.id
        updateCustomer(form.value).then(() => {
          ElMessage.success('该企业已存在,已更新客户信息')
          open.value = false
          getList()
          getStatistics()
        })
      } else {
        // 企业名称不存在,新增客户
        addCustomer(form.value).then(() => {
          ElMessage.success('新增成功')
          open.value = false
          getList()
          getStatistics()
        })
      }
    })
  } else {
    updateCustomer(form.value).then(() => {
      ElMessage.success('修改成功')
      open.value = false
      getList()
      getStatistics()
    })
  }
}

/** 删除按钮操作 */
function handleDelete(row) {
  ElMessageBox.confirm('是否确认删除客户名称为"' + row.customerName + '"的数据项?', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return delCustomer(row.id)
  }).then(() => {
    getList()
    getStatistics()
    ElMessage.success('删除成功')
  })
}

/** 导出按钮操作 */
function handleExport() {
  exportCustomer(queryParams)
}

/** 从Excel导入并填充表单 */
async function handleExcelImport(file) {
  const XLSX = await getXlsx()
  const reader = new FileReader()

  reader.onload = (e) => {
    try {
      const data = new Uint8Array(e.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const firstSheet = workbook.Sheets[workbook.SheetNames[0]]
      const jsonData = XLSX.utils.sheet_to_json(firstSheet, { header: 1 })

      if (jsonData.length < 2) {
        ElMessage.warning('Excel文件中没有数据')
        return
      }

      // 第一行是表头,第二行是数据
      const headers = jsonData[0]
      const values = jsonData[1]

      // 创建字段映射对象
      const dataMap = {}
      headers.forEach((header, index) => {
        dataMap[header] = values[index]
      })

      // 映射Excel列名到表单字段
      form.value.customerName = dataMap['企业名称'] || form.value.customerName
      form.value.contactPerson = dataMap['联系人'] || form.value.contactPerson
      form.value.birthDate = dataMap['出生年月'] || form.value.birthDate
      form.value.constellation = dataMap['星座'] || form.value.constellation
      form.value.gender = dataMap['性别'] || form.value.gender
      form.value.contactPhone = dataMap['联系电话'] || form.value.contactPhone
      form.value.intention = dataMap['意向(意向度ABCD)'] || dataMap['意向（意向度ABCD）'] || form.value.intention
      form.value.region = dataMap['区域'] || form.value.region
      form.value.landCategory = dataMap['土地类别'] || form.value.landCategory
      form.value.landSupplyPark = dataMap['供地/产业园'] || form.value.landSupplyPark
      form.value.companyAddress = dataMap['企业地址'] || form.value.companyAddress
      form.value.industryType = dataMap['行业代码/类别'] || form.value.industryType
      form.value.mainProducts = dataMap['主营产品'] || form.value.mainProducts
      form.value.outputValue = dataMap['产值/万'] || dataMap['上年产值/万'] || form.value.outputValue
      form.value.taxRevenue = dataMap['税收/万'] || dataMap['上年税收/万'] || form.value.taxRevenue
      form.value.siteNature = dataMap['场地性质'] || form.value.siteNature
      form.value.rent = dataMap['租金/元'] || form.value.rent
      form.value.area = dataMap['面积㎡'] || dataMap['面积/㎡'] || form.value.area
      form.value.painPoints = dataMap['企业痛点'] || form.value.painPoints
      form.value.dealResistance = dataMap['成交抗性'] || form.value.dealResistance
      form.value.requiredArea = dataMap['需求面积/㎡'] || form.value.requiredArea
      form.value.requiredLayout = dataMap['需求户型'] || form.value.requiredLayout
      form.value.dormitoryCount = dataMap['宿舍数量'] || form.value.dormitoryCount
      form.value.parkingSpaces = dataMap['车位'] || form.value.parkingSpaces
      form.value.visitChannel = dataMap['渠道'] || dataMap['到访渠道'] || form.value.visitChannel
      form.value.customerSituation = dataMap['客情'] || form.value.customerSituation
      form.value.customerCategory = dataMap['客户分类'] || form.value.customerCategory
      form.value.follower = dataMap['跟单员'] || form.value.follower

      ElMessage.success('Excel数据已导入到表单,请检查并修改')

      // 清空上传组件
      if (uploadRef.value) {
        uploadRef.value.clearFiles()
      }
    } catch (error) {
      ElMessage.error('Excel文件解析失败: ' + error.message)
    }
  }

  reader.readAsArrayBuffer(file.raw)
}

const PIE_COLORS = ['#2563EB', '#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#06B6D4', '#EC4899', '#F97316']

/** 初始化区域分布饼图 */
async function initRegionChart() {
  await ensureEcharts()
  if (!regionChartRef.value) return
  if (regionChart) regionChart.dispose()
  regionChart = echarts.init(regionChartRef.value)

  const data = (statistics.value.regionDistribution || []).map((item, i) => ({
    name: item.name,
    value: Number(item.value),
    itemStyle: { color: PIE_COLORS[i % PIE_COLORS.length] }
  }))

  regionChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}家 ({d}%)' },
    legend: { orient: 'vertical', right: '5%', top: 'center', itemWidth: 12, itemHeight: 12, itemGap: 14, textStyle: { fontSize: 13, color: '#64748B' } },
    series: [{
      type: 'pie', radius: ['42%', '68%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 12, lineHeight: 16 },
      emphasis: { label: { fontSize: 14, fontWeight: 'bold' }, itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.15)' } },
      data: data.length ? data : [{ value: 0, name: '暂无数据', itemStyle: { color: '#E2E8F0' } }]
    }]
  })
}

const AREA_COLORS = ['#06B6D4', '#2563EB', '#8B5CF6', '#F59E0B', '#EF4444', '#10B981']

/** 初始化面积分布饼图 */
async function initAreaChart() {
  await ensureEcharts()
  if (!areaChartRef.value) return
  if (areaChart) areaChart.dispose()
  areaChart = echarts.init(areaChartRef.value)

  const data = (statistics.value.areaDistribution || []).map((item, i) => ({
    name: item.name,
    value: Number(item.value),
    itemStyle: { color: AREA_COLORS[i % AREA_COLORS.length] }
  }))

  areaChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}家 ({d}%)' },
    legend: { orient: 'vertical', right: '5%', top: 'center', itemWidth: 12, itemHeight: 12, itemGap: 14, textStyle: { fontSize: 13, color: '#64748B' } },
    series: [{
      type: 'pie', radius: ['42%', '68%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 12, lineHeight: 16 },
      emphasis: { label: { fontSize: 14, fontWeight: 'bold' }, itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.15)' } },
      data: data.length ? data : [{ value: 0, name: '暂无数据', itemStyle: { color: '#E2E8F0' } }]
    }]
  })
}

const INDUSTRY_COLORS = ['#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#06B6D4', '#EC4899', '#F97316', '#2563EB']

/** 初始化行业类型分布饼图 */
async function initIndustryChart(rows) {
  await ensureEcharts()
  if (!industryChartRef.value) return
  if (industryChart) industryChart.dispose()
  industryChart = echarts.init(industryChartRef.value)

  const industryMap = {}
  rows.forEach(item => {
    if (item.industryType && item.industryType.trim()) {
      industryMap[item.industryType] = (industryMap[item.industryType] || 0) + 1
    }
  })

  const data = Object.entries(industryMap)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 8)
    .map(([name, value], i) => ({
      name, value, itemStyle: { color: INDUSTRY_COLORS[i % INDUSTRY_COLORS.length] }
    }))

  industryChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}家 ({d}%)' },
    legend: { orient: 'vertical', right: '5%', top: 'center', itemWidth: 12, itemHeight: 12, itemGap: 14, textStyle: { fontSize: 13, color: '#64748B' } },
    series: [{
      type: 'pie', radius: ['42%', '68%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 12, lineHeight: 16 },
      emphasis: { label: { fontSize: 14, fontWeight: 'bold' }, itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.15)' } },
      data: data.length ? data : [{ value: 0, name: '暂无数据', itemStyle: { color: '#E2E8F0' } }]
    }]
  })
}

const PRODUCT_COLORS = ['#EC4899', '#8B5CF6', '#06B6D4', '#10B981', '#F59E0B', '#EF4444', '#2563EB', '#F97316']

/** 初始化主营产品分布饼图 */
async function initProductChart(rows) {
  await ensureEcharts()
  if (!productChartRef.value) return
  if (productChart) productChart.dispose()
  productChart = echarts.init(productChartRef.value)

  const productMap = {}
  rows.forEach(item => {
    if (item.mainProducts && item.mainProducts.trim()) {
      productMap[item.mainProducts] = (productMap[item.mainProducts] || 0) + 1
    }
  })

  const data = Object.entries(productMap)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 8)
    .map(([name, value], i) => ({
      name, value, itemStyle: { color: PRODUCT_COLORS[i % PRODUCT_COLORS.length] }
    }))

  productChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c}家 ({d}%)' },
    legend: { orient: 'vertical', right: '5%', top: 'center', itemWidth: 12, itemHeight: 12, itemGap: 14, textStyle: { fontSize: 13, color: '#64748B' } },
    series: [{
      type: 'pie', radius: ['42%', '68%'], center: ['35%', '50%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: { show: true, formatter: '{b}\n{d}%', fontSize: 12, lineHeight: 16 },
      emphasis: { label: { fontSize: 14, fontWeight: 'bold' }, itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.15)' } },
      data: data.length ? data : [{ value: 0, name: '暂无数据', itemStyle: { color: '#E2E8F0' } }]
    }]
  })
}

// 页面加载时执行
const resizeHandler = () => {
  regionChart?.resize()
  areaChart?.resize()
  industryChart?.resize()
  productChart?.resize()
}
onMounted(() => {
  getList()
  getStatistics()
  window.addEventListener('resize', resizeHandler)
})
onUnmounted(() => {
  regionChart?.dispose()
  areaChart?.dispose()
  industryChart?.dispose()
  productChart?.dispose()
  window.removeEventListener('resize', resizeHandler)
})
</script>

<style scoped>
.mb20 {
  margin-bottom: 16px;
}
.stat-card {
  text-align: center;
  padding: 8px 0;
}
.stat-value {
  font-family: 'Poppins', sans-serif;
  font-size: 28px;
  font-weight: 700;
  color: var(--brand-primary, #2563EB);
}
.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #64748B);
  margin-top: 6px;
}
.chart-card {
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
}
.chart-title {
  font-family: 'Poppins', 'PingFang SC', sans-serif;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #0F172A);
}
.chart-container {
  width: 100%;
  height: 320px;
}

@media (max-width: 768px) {
  .stat-value { font-size: 22px; }
  .stat-label { font-size: 12px; }
  .chart-container { height: 240px; }
  .chart-card { border-radius: 10px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .stat-value { font-size: 24px; }
  .chart-container { height: 280px; }
}
</style>
