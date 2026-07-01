<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="文件名称" prop="fileName">
        <el-input v-model="queryParams.fileName" placeholder="请输入文件名称" clearable />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="fileList">
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="文件夹ID" prop="folderId" width="100" />
      <el-table-column label="文件名称" prop="fileName" />
      <el-table-column label="文件类型" prop="fileType" width="100" />
      <el-table-column label="文件大小" prop="fileSize" width="100" />
      <el-table-column label="上传时间" prop="uploadTime" width="160" />
      <el-table-column label="操作" width="180">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" v-model="open" width="500px">
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-form-item label="文件夹ID" prop="folderId">
          <el-input v-model="form.folderId" placeholder="请输入文件夹ID" />
        </el-form-item>
        <el-form-item label="文件名称" prop="fileName">
          <el-input v-model="form.fileName" placeholder="请输入文件名称" />
        </el-form-item>
        <el-form-item label="文件类型" prop="fileType">
          <el-input v-model="form.fileType" placeholder="请输入文件类型" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { listFile, getFile, addFile, updateFile, delFile } from '@/api/system/file'

const { proxy } = getCurrentInstance()

const fileList = ref([])
const loading = ref(true)
const total = ref(0)
const open = ref(false)
const title = ref('')

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  fileName: null
})

const form = ref({})

function getList() {
  loading.value = true
  listFile(queryParams.value).then(response => {
    fileList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  handleQuery()
}

function handleAdd() {
  form.value = {}
  open.value = true
  title.value = '添加客户档案文件'
}

function handleUpdate(row) {
  getFile(row.id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改客户档案文件'
  })
}

function submitForm() {
  const api = form.value.id ? updateFile : addFile
  api(form.value).then(() => {
    proxy.$modal.msgSuccess(form.value.id ? '修改成功' : '新增成功')
    open.value = false
    getList()
  })
}

function handleDelete(row) {
  proxy.$modal.confirm('是否确认删除该文件？').then(() => {
    return delFile(row.id)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  })
}

getList()
</script>
