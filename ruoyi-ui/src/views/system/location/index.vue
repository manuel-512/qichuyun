<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="位置名称" prop="locationName">
        <el-input
          v-model="queryParams.locationName"
          placeholder="请输入位置名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="详细地址" prop="address">
        <el-input
          v-model="queryParams.address"
          placeholder="请输入详细地址"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="是否启用(0否/1是)" prop="isActive">
        <el-input
          v-model="queryParams.isActive"
          placeholder="请输入是否启用(0否/1是)"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="创建时间" style="width: 308px">
        <el-date-picker
          v-model="daterangeCreateTime"
          value-format="YYYY-MM-DD"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
        ></el-date-picker>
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
          v-hasPermi="['system:location:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['system:location:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['system:location:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="Download"
          @click="handleExport"
          v-hasPermi="['system:location:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="locationList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="主键ID" align="center" prop="id" />
      <el-table-column label="位置名称" align="center" prop="locationName" />
      <el-table-column label="纬度" align="center" prop="gpsLat" />
      <el-table-column label="经度" align="center" prop="gpsLng" />
      <el-table-column label="详细地址" align="center" prop="address" />
      <el-table-column label="打卡有效半径(米)" align="center" prop="checkRadius" />
      <el-table-column label="是否启用(0否/1是)" align="center" prop="isActive" />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:location:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:location:remove']">删除</el-button>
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

    <!-- 添加或修改公司位置对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="locationRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="位置名称" prop="locationName">
          <el-input v-model="form.locationName" placeholder="请输入位置名称" />
        </el-form-item>
        <el-form-item label="GPS坐标">
          <el-button type="primary" @click="syncLocation" :loading="syncLoading">同步公司位置</el-button>
        </el-form-item>
        <el-form-item label="纬度" prop="gpsLat">
          <el-input v-model="form.gpsLat" placeholder="请输入纬度" />
        </el-form-item>
        <el-form-item label="经度" prop="gpsLng">
          <el-input v-model="form.gpsLng" placeholder="请输入经度" />
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入详细地址" />
        </el-form-item>
        <el-form-item label="打卡有效半径(米)" prop="checkRadius">
          <el-input v-model="form.checkRadius" placeholder="请输入打卡有效半径(米)" />
        </el-form-item>
        <el-form-item label="是否启用(0否/1是)" prop="isActive">
          <el-input v-model="form.isActive" placeholder="请输入是否启用(0否/1是)" />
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

<script setup name="Location">
import { listLocation, getLocation, delLocation, addLocation, updateLocation } from "@/api/system/location"

const { proxy } = getCurrentInstance()

const locationList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const daterangeCreateTime = ref([])
const syncLoading = ref(false)

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    locationName: null,
    address: null,
    isActive: null,
    createTime: null,
  },
  rules: {
    locationName: [
      { required: true, message: "位置名称不能为空", trigger: "blur" }
    ],
    gpsLat: [
      { required: true, message: "纬度不能为空", trigger: "blur" }
    ],
    gpsLng: [
      { required: true, message: "经度不能为空", trigger: "blur" }
    ],
    address: [
      { required: true, message: "详细地址不能为空", trigger: "blur" }
    ],
    checkRadius: [
      { required: true, message: "打卡有效半径(米)不能为空", trigger: "blur" }
    ],
    isActive: [
      { required: true, message: "是否启用(0否/1是)不能为空", trigger: "blur" }
    ],
    createTime: [
      { required: true, message: "创建时间不能为空", trigger: "blur" }
    ],
    updateTime: [
      { required: true, message: "更新时间不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

function outOfChina(lat, lng) {
  return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271
}

function transformLat(x, y) {
  let ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
  ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
  ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0
  return ret
}

function transformLng(x, y) {
  let ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
  ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
  ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
  return ret
}

function wgs84ToGcj02(lat, lng) {
  if (outOfChina(lat, lng)) {
    return { lat, lng }
  }
  const a = 6378245.0
  const ee = 0.00669342162296594323
  let dLat = transformLat(lng - 105.0, lat - 35.0)
  let dLng = transformLng(lng - 105.0, lat - 35.0)
  const radLat = lat / 180.0 * Math.PI
  let magic = Math.sin(radLat)
  magic = 1 - ee * magic * magic
  const sqrtMagic = Math.sqrt(magic)
  dLat = (dLat * 180.0) / ((a * (1 - ee)) / (magic * sqrtMagic) * Math.PI)
  dLng = (dLng * 180.0) / (a / sqrtMagic * Math.cos(radLat) * Math.PI)
  return {
    lat: lat + dLat,
    lng: lng + dLng
  }
}

/** 查询公司位置列表 */
function getList() {
  loading.value = true
  queryParams.value.params = {}
  if (null != daterangeCreateTime.value && '' != daterangeCreateTime.value) {
    queryParams.value.params["beginCreateTime"] = daterangeCreateTime.value[0]
    queryParams.value.params["endCreateTime"] = daterangeCreateTime.value[1]
  }
  listLocation(queryParams.value).then(response => {
    locationList.value = response.rows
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
    locationName: null,
    gpsLat: null,
    gpsLng: null,
    address: null,
    checkRadius: null,
    isActive: null,
    createTime: null,
    updateTime: null
  }
  proxy.resetForm("locationRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  daterangeCreateTime.value = []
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
  title.value = "添加公司位置"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id || ids.value
  getLocation(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改公司位置"
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["locationRef"].validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateLocation(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addLocation(form.value).then(response => {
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
  proxy.$modal.confirm('是否确认删除公司位置编号为"' + _ids + '"的数据项？').then(function() {
    return delLocation(_ids)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('system/location/export', {
    ...queryParams.value
  }, `location_${new Date().getTime()}.xlsx`)
}

/** 同步公司位置 */
function syncLocation() {
  if (!navigator.geolocation) {
    proxy.$modal.msgError('浏览器不支持GPS定位')
    return
  }
  syncLoading.value = true
  navigator.geolocation.getCurrentPosition(
    async (position) => {
      const rawLat = Number(position.coords.latitude)
      const rawLng = Number(position.coords.longitude)
      const gcjLocation = wgs84ToGcj02(rawLat, rawLng)
      const lat = gcjLocation.lat.toFixed(6)
      const lng = gcjLocation.lng.toFixed(6)
      const accuracy = position.coords.accuracy // 精度（米）

      form.value.gpsLat = lat
      form.value.gpsLng = lng

      // 检查定位精度
      if (accuracy > 100) {
        proxy.$modal.msgWarning(`定位精度较低（误差约${Math.round(accuracy)}米），建议在手机上使用或到室外重新定位`)
      }

      // 逆地理编码获取详细地址
      try {
        const key = import.meta.env.VITE_APP_AMAP_WEB_KEY
        const response = await fetch(`https://restapi.amap.com/v3/geocode/regeo?key=${key}&location=${lng},${lat}`)
        const data = await response.json()
        if (data.status === '1' && data.regeocode) {
          form.value.address = data.regeocode.formatted_address
          proxy.$modal.msgSuccess('公司位置已按高德坐标系同步成功')
        } else {
          proxy.$modal.msgSuccess('GPS位置同步成功，地址获取失败，请手动输入')
        }
      } catch (error) {
        proxy.$modal.msgSuccess('GPS位置同步成功，地址获取失败，请手动输入')
      }
      syncLoading.value = false
    },
    () => {
      proxy.$modal.msgError('无法获取GPS位置，请检查浏览器定位权限')
      syncLoading.value = false
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
  )
}

getList()
</script>
