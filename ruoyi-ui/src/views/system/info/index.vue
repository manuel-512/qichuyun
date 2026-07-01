<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="客户名称" prop="customerName">
        <el-input
          v-model="queryParams.customerName"
          placeholder="请输入客户名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="联系人 - 第4列" prop="contactPerson">
        <el-input
          v-model="queryParams.contactPerson"
          placeholder="请输入联系人 - 第4列"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="联系电话 - 第6列" prop="contactPhone">
        <el-input
          v-model="queryParams.contactPhone"
          placeholder="请输入联系电话 - 第6列"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="customerStatus">
        <el-select v-model="queryParams.customerStatus" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in customer_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="区域 - 第8列" prop="region">
        <el-input
          v-model="queryParams.region"
          placeholder="请输入区域 - 第8列"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['system:info:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:info:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:info:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:info:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="infoList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" />
      <el-table-column label="客户名称" align="center" prop="customerName" />
      <el-table-column label="联系人 - 第4列" align="center" prop="contactPerson" />
      <el-table-column label="联系电话 - 第6列" align="center" prop="contactPhone" />
      <el-table-column label="状态" align="center" prop="customerStatus">
        <template #default="scope">
          <dict-tag :options="customer_status" :value="scope.row.customerStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="负责人ID" align="center" prop="ownerId" />
      <el-table-column label="最后跟进时间" align="center" prop="lastFollowTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.lastFollowTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="区域 - 第8列" align="center" prop="region" />
      <el-table-column label="到访次数 - 第2列" align="center" prop="visitCount" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:info:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:info:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改客户信息对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="infoRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="客户名称" prop="customerName">
          <el-input v-model="form.customerName" placeholder="请输入客户名称" />
        </el-form-item>
        <el-form-item label="联系人 - 第4列" prop="contactPerson">
          <el-input v-model="form.contactPerson" placeholder="请输入联系人 - 第4列" />
        </el-form-item>
        <el-form-item label="联系电话 - 第6列" prop="contactPhone">
          <el-input v-model="form.contactPhone" placeholder="请输入联系电话 - 第6列" />
        </el-form-item>
        <el-form-item label="状态" prop="customerStatus">
          <el-select v-model="form.customerStatus" placeholder="请选择状态">
            <el-option
              v-for="dict in customer_status"
              :key="dict.value"
              :label="dict.label"
              :value="parseInt(dict.value)"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="最后跟进时间" prop="lastFollowTime">
          <el-date-picker clearable
            v-model="form.lastFollowTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择最后跟进时间">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="性别 - 第5列" prop="gender">
          <el-select v-model="form.gender" placeholder="请选择性别 - 第5列">
            <el-option
              v-for="dict in sys_user_sex"
              :key="dict.value"
              :label="dict.label"
              :value="dict.value"
            ></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="意向 - 第7列" prop="intention">
          <el-input v-model="form.intention" placeholder="请输入意向 - 第7列" />
        </el-form-item>
        <el-form-item label="区域 - 第8列" prop="region">
          <el-input v-model="form.region" placeholder="请输入区域 - 第8列" />
        </el-form-item>
        <el-form-item label="企业地址 - 第9列" prop="companyAddress">
          <el-input v-model="form.companyAddress" placeholder="请输入企业地址 - 第9列" />
        </el-form-item>
        <el-form-item label="到访次数 - 第2列" prop="visitCount">
          <el-input v-model="form.visitCount" placeholder="请输入到访次数 - 第2列" />
        </el-form-item>
        <el-form-item label="到访日期 - 第23列" prop="visitDate">
          <el-date-picker clearable
            v-model="form.visitDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择到访日期 - 第23列">
          </el-date-picker>
        </el-form-item>
        <el-form-item label="到访渠道 - 第24列" prop="visitChannel">
          <el-input v-model="form.visitChannel" placeholder="请输入到访渠道 - 第24列" />
        </el-form-item>
        <el-form-item label="客户分类 - 第26列" prop="customerCategory">
          <el-input v-model="form.customerCategory" placeholder="请输入客户分类 - 第26列" />
        </el-form-item>
        <el-form-item label="行业代码/类别 - 第10列" prop="industryType">
          <el-input v-model="form.industryType" placeholder="请输入行业代码/类别 - 第10列" />
        </el-form-item>
        <el-form-item label="主营产品 - 第11列" prop="mainProducts">
          <el-input v-model="form.mainProducts" placeholder="请输入主营产品 - 第11列" />
        </el-form-item>
        <el-form-item label="上年产值/万 - 第12列" prop="lastYearOutput">
          <el-input v-model="form.lastYearOutput" placeholder="请输入上年产值/万 - 第12列" />
        </el-form-item>
        <el-form-item label="上年税收/万 - 第13列" prop="lastYearTax">
          <el-input v-model="form.lastYearTax" placeholder="请输入上年税收/万 - 第13列" />
        </el-form-item>
        <el-form-item label="场地性质 - 第14列" prop="siteNature">
          <el-input v-model="form.siteNature" placeholder="请输入场地性质 - 第14列" />
        </el-form-item>
        <el-form-item label="租金/元 - 第15列" prop="rent">
          <el-input v-model="form.rent" placeholder="请输入租金/元 - 第15列" />
        </el-form-item>
        <el-form-item label="面积㎡ - 第16列" prop="area">
          <el-input v-model="form.area" placeholder="请输入面积㎡ - 第16列" />
        </el-form-item>
        <el-form-item label="企业痛点 - 第17列" prop="painPoints">
          <el-input v-model="form.painPoints" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="成交抗性 - 第18列" prop="dealResistance">
          <el-input v-model="form.dealResistance" type="textarea" placeholder="请输入内容" />
        </el-form-item>
        <el-form-item label="需求面积/㎡ - 第19列" prop="requiredArea">
          <el-input v-model="form.requiredArea" placeholder="请输入需求面积/㎡ - 第19列" />
        </el-form-item>
        <el-form-item label="需求户型 - 第20列" prop="requiredLayout">
          <el-input v-model="form.requiredLayout" placeholder="请输入需求户型 - 第20列" />
        </el-form-item>
        <el-form-item label="宿舍数量 - 第21列" prop="dormitoryCount">
          <el-input v-model="form.dormitoryCount" placeholder="请输入宿舍数量 - 第21列" />
        </el-form-item>
        <el-form-item label="车位 - 第22列" prop="parkingSpaces">
          <el-input v-model="form.parkingSpaces" placeholder="请输入车位 - 第22列" />
        </el-form-item>
        <el-form-item label="下次跟进时间" prop="nextFollowTime">
          <el-date-picker clearable
            v-model="form.nextFollowTime"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择下次跟进时间">
          </el-date-picker>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Info">
import { listInfo, getInfo, delInfo, addInfo, updateInfo } from "@/api/system/info"

const { proxy } = getCurrentInstance()
const { sys_user_sex, customer_status } = proxy.useDict('sys_user_sex', 'customer_status')

const infoList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    customerName: null,
    contactPerson: null,
    contactPhone: null,
    customerStatus: null,
    ownerId: null,
    region: null,
  },
  rules: {
    customerName: [
      { required: true, message: "客户名称不能为空", trigger: "blur" }
    ],
    contactPerson: [
      { required: true, message: "联系人 - 第4列不能为空", trigger: "blur" }
    ],
    contactPhone: [
      { required: true, message: "联系电话 - 第6列不能为空", trigger: "blur" }
    ],
    customerStatus: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ],
    ownerId: [
      { required: true, message: "负责人ID不能为空", trigger: "change" }
    ],
    lastFollowTime: [
      { required: true, message: "最后跟进时间不能为空", trigger: "blur" }
    ],
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询客户信息列表 */
function getList() {
  loading.value = true
  listInfo(queryParams.value).then(response => {
    infoList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    id: null,
    customerName: null,
    contactPerson: null,
    contactPhone: null,
    customerStatus: null,
    ownerId: null,
    lastFollowTime: null,
    gender: null,
    intention: null,
    region: null,
    companyAddress: null,
    visitCount: null,
    visitDate: null,
    visitChannel: null,
    customerCategory: null,
    industryType: null,
    mainProducts: null,
    lastYearOutput: null,
    lastYearTax: null,
    siteNature: null,
    rent: null,
    area: null,
    painPoints: null,
    dealResistance: null,
    requiredArea: null,
    requiredLayout: null,
    dormitoryCount: null,
    parkingSpaces: null,
    nextFollowTime: null,
    isInPool: null,
    poolTime: null,
    createTime: null,
    updateTime: null
  }
  proxy.resetForm("infoRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加客户信息"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getInfo(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改客户信息"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["infoRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateInfo(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addInfo(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _ids = row.id || ids.value
  proxy.$modal.confirm('是否确认删除客户信息编号为"' + _ids + '"的数据项？').then(function() {
    return delInfo(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/info/export', {
    ...queryParams.value
  }, `info_${new Date().getTime()}.xlsx`)
}

getList()
</script>
