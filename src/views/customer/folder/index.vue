<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true">
      <el-form-item label="文件夹名称" prop="folderName">
        <el-input v-model="queryParams.folderName" placeholder="请输入文件夹名称" clearable />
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

    <el-table v-loading="loading" :data="folderList">
      <el-table-column label="ID" prop="id" width="80" />
      <el-table-column label="文件夹名称" prop="folderName" />
      <el-table-column label="父文件夹ID" prop="parentId" width="120" />
      <el-table-column label="创建时间" prop="createTime" width="160" />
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
        <el-form-item label="文件夹名称" prop="folderName">
          <el-input v-model="form.folderName" placeholder="请输入文件夹名称" />
        </el-form-item>
        <el-form-item label="父文件夹ID" prop="parentId">
          <el-input v-model="form.parentId" placeholder="请输入父文件夹ID" />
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
import { listFolder, getFolder, addFolder, updateFolder, delFolder } from '@/api/system/folder'

const { proxy } = getCurrentInstance()

const folderList = ref([])
const loading = ref(true)
const total = ref(0)
const open = ref(false)
const title = ref('')

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  folderName: null
})

const form = ref({})

function getList() {
  loading.value = true
  listFolder(queryParams.value).then(response => {
    folderList.value = response.rows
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
  title.value = '添加客户档案文件夹'
}

function handleUpdate(row) {
  getFolder(row.id).then(response => {
    form.value = response.data
    open.value = true
    title.value = '修改客户档案文件夹'
  })
}

function submitForm() {
  const api = form.value.id ? updateFolder : addFolder
  api(form.value).then(() => {
    proxy.$modal.msgSuccess(form.value.id ? '修改成功' : '新增成功')
    open.value = false
    getList()
  })
}

function handleDelete(row) {
  proxy.$modal.confirm('是否确认删除该文件夹？').then(() => {
    return delFolder(row.id)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess('删除成功')
  })
}

getList()
</script>
