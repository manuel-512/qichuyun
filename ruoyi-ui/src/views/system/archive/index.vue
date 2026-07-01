<template>
  <div class="archive-container">
    <!-- 左侧树形导航 -->
    <div class="archive-sidebar">
      <div class="sidebar-header">
        <div class="sidebar-logo">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="white" stroke-width="2"><path d="M7 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0"/><path d="M17 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0"/><path d="M5 17h-2v-6l2 -5h9l4 5h1a2 2 0 0 1 2 2v4h-2m-4 0h-6m-6 -6h15m-6 0v-5"/></svg>
        </div>
        <div>
          <div class="sidebar-title">起初云</div>
          <div class="sidebar-subtitle">客户电子档案</div>
        </div>
      </div>
      <div class="sidebar-actions">
        <button class="btn-upload-sidebar" @click="openUploadDialog" v-hasPermi="['system:archive:add']">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
          上传档案
        </button>
      </div>
      <div class="sidebar-tree" v-loading="treeLoading">
        <!-- 根节点 -->
        <div class="tree-node root-node" @click="selectedFileId = null">
          <div class="node-toggle"></div>
          <div class="node-icon">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#4f46e5" stroke-width="2"><path d="M3 21V5a2 2 0 0 1 2-2h6.5l1 1H19a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg>
          </div>
          <span class="node-label root-label">起初云 客户电子档案</span>
        </div>
        <!-- 客户节点 -->
        <div v-for="customer in treeData" :key="customer.customerId" class="customer-group">
          <div class="tree-node customer-node" @click="toggleCustomer(customer.customerId)">
            <div class="node-toggle">
              <svg v-if="expandedCustomers.includes(customer.customerId)" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="#94a3b8" stroke-width="2"><path d="M6 9l6 6 6-6"/></svg>
              <svg v-else viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="#94a3b8" stroke-width="2"><path d="M9 6l6 6-6 6"/></svg>
            </div>
            <div class="node-icon">
              <svg viewBox="0 0 24 24" width="16" height="16" :fill="expandedCustomers.includes(customer.customerId) ? 'rgba(59,130,246,0.2)' : 'none'" :stroke="expandedCustomers.includes(customer.customerId) ? '#3b82f6' : '#94a3b8'" stroke-width="2"><path d="M5 4h4l3 3h7a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"/></svg>
            </div>
            <span class="node-label">{{ customer.customerName }}</span>
            <button
              v-if="expandedCustomers.includes(customer.customerId)"
              class="btn-manage"
              @click.stop="toggleEditMode(customer.customerId)"
              v-hasPermi="['system:archive:remove']"
            >
              <svg v-if="editingCustomerId === customer.customerId" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 18L18 6M6 6l12 12"/></svg>
              <svg v-else viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            </button>
          </div>
          <!-- 文件节点 -->
          <div v-show="expandedCustomers.includes(customer.customerId)" class="file-list">
            <div
              v-for="file in customer.files"
              :key="file.id"
              class="tree-node file-node"
              :class="{ 'file-selected': selectedFileId === file.id }"
              @click="editingCustomerId === customer.customerId ? toggleFileSelection(file.id) : selectFile(file)"
            >
              <div class="node-toggle">
                <input
                  v-if="editingCustomerId === customer.customerId"
                  type="checkbox"
                  :checked="selectedFileIds.includes(file.id)"
                  @click.stop="toggleFileSelection(file.id)"
                  class="file-checkbox"
                />
              </div>
              <div class="node-icon">
                <svg v-if="getFileCategory(file.fileName) === 'contract'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#10b981" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/><path d="M16 13H8"/><path d="M16 17H8"/><path d="M10 9H8"/></svg>
                <svg v-else-if="getFileCategory(file.fileName) === 'blueprint'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#3b82f6" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/><path d="M10 12l2 2 4-4"/></svg>
                <svg v-else-if="getFileCategory(file.fileName) === 'record'" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#f59e0b" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/></svg>
                <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#94a3b8" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/></svg>
              </div>
              <span class="node-label" :title="file.fileName">{{ file.fileName }}</span>
            </div>
          </div>
          <!-- 批量操作栏 -->
          <div v-if="editingCustomerId === customer.customerId && expandedCustomers.includes(customer.customerId)" class="batch-actions">
            <button class="btn-select-all" @click="selectAllFiles(customer.files)">
              {{ selectedFileIds.length === customer.files.length ? '取消全选' : '全选' }}
            </button>
            <button class="btn-batch-delete" @click="handleBatchDelete" :disabled="selectedFileIds.length === 0">
              删除选中 ({{ selectedFileIds.length }})
            </button>
          </div>
        </div>
        <!-- 空状态 -->
        <div v-if="!treeLoading && treeData.length === 0" class="tree-empty">
          暂无档案数据
        </div>
      </div>
    </div>

    <!-- 右侧内容区 -->
    <main class="archive-main">
      <!-- 选中文件时显示编辑器 -->
      <template v-if="selectedFile">
        <!-- 文件头部 -->
        <div class="file-header">
          <div class="file-header-left">
            <div class="file-header-title">
              <div class="file-icon-box">
                <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="#2563eb" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/><path d="M16 13H8"/><path d="M16 17H8"/><path d="M10 9H8"/></svg>
              </div>
              <h2 class="file-name">{{ selectedFile.fileName }}</h2>
              <span v-if="selectedFile.status" class="status-badge" :class="'status-' + selectedFile.status">
                {{ getStatusText(selectedFile.status) }}
              </span>
            </div>
            <div class="file-meta">
              <div class="meta-item">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                <span>负责人: {{ selectedFile.author || selectedFile.uploadBy || '未知' }}</span>
              </div>
              <div class="meta-item">
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
                <span>最后修改: {{ selectedFile.uploadTime || '未知' }}</span>
              </div>
            </div>
          </div>
          <div class="file-header-right">
            <template>
              <button class="btn-preview" @click="previewVisible = true" v-if="selectedFile.filePath" v-hasPermi="['system:archive:query']">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                预览
              </button>
              <button class="btn-download" @click="handleDownload" v-if="selectedFile.filePath" v-hasPermi="['system:archive:query']">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                下载
              </button>
              <button class="btn-delete" @click="handleDelete" v-hasPermi="['system:archive:remove']">
                <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                删除
              </button>
            </template>
          </div>
        </div>

        <!-- 文件内容区 -->
        <div class="file-content-area">
          <div class="file-content-card">
            <div v-if="selectedFile.filePath && !selectedFile.content" class="content-viewer file-placeholder">
              <div class="file-placeholder-inner">
                <div class="file-placeholder-icon">
                  <svg viewBox="0 0 24 24" width="48" height="48" fill="none" stroke="#94a3b8" stroke-width="1.5"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/></svg>
                </div>
                <p class="file-placeholder-name">{{ selectedFile.fileName }}</p>
                <p class="file-placeholder-info">{{ formatFileSize(selectedFile.fileSize) }} · {{ selectedFile.fileType || '未知类型' }}</p>
                <div class="file-placeholder-actions">
                  <button class="btn-preview" @click="previewVisible = true" v-hasPermi="['system:archive:query']">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                    预览文件
                  </button>
                  <button class="btn-download" @click="handleDownload" v-hasPermi="['system:archive:query']">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
                    下载文件
                  </button>
                </div>
              </div>
            </div>
            <div v-else class="content-viewer">
              <div class="prose-content" v-html="renderMarkdown(selectedFile.content)"></div>
            </div>
          </div>
        </div>
      </template>

      <!-- 未选中文件时显示空状态 -->
      <div v-else class="empty-state">
        <div class="empty-icon">
          <svg viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="#cbd5e1" stroke-width="1.5"><path d="M3 21V5a2 2 0 0 1 2-2h6.5l1 1H19a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg>
        </div>
        <h2 class="empty-title">起初云 客户电子档案</h2>
        <p class="empty-desc">请在左侧目录选择一个文件进行查看或编辑</p>
      </div>
    </main>

    <!-- 上传对话框 -->
    <el-dialog v-model="uploadDialogVisible" title="上传客户档案" width="520px" :close-on-click-modal="false">
      <el-form :model="uploadForm" label-width="80px">
        <el-form-item label="所属客户" required>
          <el-select v-model="uploadForm.customerId" placeholder="请选择客户" style="width: 100%">
            <el-option
              v-for="customer in dealCustomers"
              :key="customer.id"
              :label="customer.customerName"
              :value="customer.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="上传方式">
          <el-radio-group v-model="uploadMode" size="small">
            <el-radio-button label="file">选择文件</el-radio-button>
            <el-radio-button label="folder">选择文件夹</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="uploadMode === 'file' ? '选择文件' : '选择文件夹'" required>
          <!-- 文件模式 -->
          <el-upload
            v-if="uploadMode === 'file'"
            ref="uploadRef"
            :auto-upload="false"
            :on-change="handleFileChange"
            :file-list="uploadFileList"
            multiple
            drag
          >
            <div class="upload-drag-area">
              <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="#94a3b8" stroke-width="1.5"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
              <p style="margin:8px 0 4px;color:#475569;font-size:14px;">点击或拖拽文件到此处</p>
              <p style="margin:0;color:#94a3b8;font-size:12px;">支持 PDF、Word、图片等多种格式</p>
            </div>
          </el-upload>
          <!-- 文件夹模式 -->
          <div v-else class="folder-upload-area" @click="triggerFolderInput">
            <input
              ref="folderInputRef"
              type="file"
              webkitdirectory
              multiple
              style="display:none"
              @change="handleFolderSelect"
            />
            <div class="upload-drag-area">
              <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="#94a3b8" stroke-width="1.5"><path d="M5 4h4l3 3h7a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z"/></svg>
              <p style="margin:8px 0 4px;color:#475569;font-size:14px;">点击选择文件夹</p>
              <p style="margin:0;color:#94a3b8;font-size:12px;">将自动上传文件夹内所有文件并保留目录结构</p>
            </div>
            <div v-if="folderFiles.length > 0" class="folder-file-list">
              <p style="margin:8px 0;color:#475569;font-size:13px;font-weight:500;">
                已选择 {{ folderFiles.length }} 个文件（来自文件夹: {{ folderName }}）
              </p>
              <div v-for="(f, idx) in folderFiles.slice(0, 10)" :key="idx" class="folder-file-item">
                <span style="color:#64748b;font-size:12px;">{{ f.relativePath }}</span>
              </div>
              <p v-if="folderFiles.length > 10" style="color:#94a3b8;font-size:12px;margin:4px 0 0;">
                ... 还有 {{ folderFiles.length - 10 }} 个文件
              </p>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="btn-cancel" @click="uploadDialogVisible = false">取消</button>
        <button class="btn-save" @click="handleUpload" :disabled="isUploading">
          {{ isUploading ? '上传中...' : '确认上传' }}
        </button>
      </template>
    </el-dialog>

    <!-- 预览对话框 -->
    <FilePreview
      v-model="previewVisible"
      :file-id="selectedFile?.id"
      :file-name="selectedFile?.fileName || ''"
    />
  </div>
</template>

<script setup name="Archive">
import { getArchiveTree, uploadArchive, delArchive, downloadArchive } from '@/api/system/archive'
import { listCustomer } from '@/api/system/customer'
import { ref, onMounted, defineAsyncComponent } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const FilePreview = defineAsyncComponent(() => import('./components/FilePreview.vue'))

const treeLoading = ref(false)
const treeData = ref([])
const expandedCustomers = ref([])
const selectedFileId = ref(null)
const selectedFile = ref(null)
const uploadDialogVisible = ref(false)
const uploadForm = ref({ customerId: null })
const uploadFileList = ref([])
const uploadRef = ref(null)
const isUploading = ref(false)
const previewVisible = ref(false)
const uploadMode = ref('file')
const folderInputRef = ref(null)
const folderFiles = ref([])
const folderName = ref('')
const editingCustomerId = ref(null)
const selectedFileIds = ref([])
const dealCustomers = ref([])

/** 加载树数据 */
function loadTree() {
  treeLoading.value = true
  getArchiveTree().then(response => {
    treeData.value = response.data || []
    expandedCustomers.value = treeData.value.map(c => c.customerId)
    treeLoading.value = false
  }).catch(() => {
    treeLoading.value = false
  })
}

/** 切换客户展开/折叠 */
function toggleCustomer(customerId) {
  const idx = expandedCustomers.value.indexOf(customerId)
  if (idx >= 0) {
    expandedCustomers.value.splice(idx, 1)
  } else {
    expandedCustomers.value.push(customerId)
  }
}

/** 选中文件 */
function selectFile(file) {
  selectedFileId.value = file.id
  selectedFile.value = { ...file }
}

/** 根据文件名判断文件类别 */
function getFileCategory(fileName) {
  if (!fileName) return 'document'
  if (fileName.includes('合同') || fileName.includes('contract')) return 'contract'
  if (fileName.includes('规格') || fileName.includes('技术') || fileName.includes('blueprint')) return 'blueprint'
  if (fileName.includes('报告') || fileName.includes('测试') || fileName.includes('record')) return 'record'
  return 'document'
}

/** 状态文本 */
function getStatusText(status) {
  const map = { active: '生效中', draft: '草稿', archived: '已归档' }
  return map[status] || '未知'
}

/** 格式化文件大小 */
function formatFileSize(size) {
  if (!size) return '未知大小'
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB'
  return (size / (1024 * 1024)).toFixed(1) + ' MB'
}

/** 简易 Markdown 渲染 */
function renderMarkdown(content) {
  if (!content) return '<p style="color:#94a3b8;">暂无内容</p>'
  return content.split('\n').map(line => {
    if (line.startsWith('# ')) return `<h1>${line.substring(2)}</h1>`
    if (line.startsWith('## ')) return `<h2>${line.substring(3)}</h2>`
    if (line.startsWith('### ')) return `<h3>${line.substring(4)}</h3>`
    if (line.match(/^\*\*.*\*\*：/)) {
      const parts = line.split('**：')
      const label = parts[0].replaceAll('**', '')
      return `<p><strong>${label}</strong>：${parts[1] || ''}</p>`
    }
    if (line.trim() === '') return '<div class="md-spacer"></div>'
    return `<p>${line}</p>`
  }).join('')
}

/** 打开上传对话框 */
function openUploadDialog() {
  uploadForm.value = { customerId: null }
  uploadFileList.value = []
  uploadMode.value = 'file'
  folderFiles.value = []
  folderName.value = ''
  loadDealCustomers()
  uploadDialogVisible.value = true
}

/** 加载成交客户列表 */
function loadDealCustomers() {
  listCustomer({ customerStatus: 2 }).then(response => {
    dealCustomers.value = response.rows || []
  })
}

/** 文件选择变化 */
function handleFileChange(file, fileList) {
  uploadFileList.value = fileList
}

/** 触发文件夹选择 */
function triggerFolderInput() {
  folderInputRef.value?.click()
}

/** 文件夹选择处理 */
function handleFolderSelect(e) {
  const files = Array.from(e.target.files || [])
  if (files.length === 0) return
  // 提取文件夹名（取第一个文件的相对路径的第一段）
  const firstPath = files[0].webkitRelativePath || ''
  folderName.value = firstPath.split('/')[0] || '未知文件夹'
  folderFiles.value = files.map(f => ({
    raw: f,
    relativePath: f.webkitRelativePath || f.name
  }))
}

/** 执行上传 */
async function handleUpload() {
  if (!uploadForm.value.customerId) {
    ElMessage.warning('请选择所属客户')
    return
  }
  const fileItems = uploadMode.value === 'folder' ? folderFiles.value : uploadFileList.value
  if (fileItems.length === 0) {
    ElMessage.warning(uploadMode.value === 'folder' ? '请选择要上传的文件夹' : '请选择要上传的文件')
    return
  }
  isUploading.value = true
  try {
    const customerId = uploadForm.value.customerId
    for (const item of fileItems) {
      const formData = new FormData()
      formData.append('file', item.raw)
      formData.append('customerId', customerId)
      if (uploadMode.value === 'folder' && item.relativePath) {
        const parts = item.relativePath.split('/')
        parts.pop()
        formData.append('folderPath', parts.join('/'))
      }
      await uploadArchive(formData)
    }
    ElMessage.success(`成功上传 ${fileItems.length} 个文件`)
    uploadDialogVisible.value = false
    loadTree()
  } catch (e) {
    ElMessage.error('上传失败: ' + (e.message || '未知错误'))
  } finally {
    isUploading.value = false
  }
}

/** 下载文件 */
function handleDownload() {
  downloadArchive(selectedFile.value.id).then(res => {
    const blob = new Blob([res])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = selectedFile.value.fileName || '下载文件'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  }).catch(() => {
    ElMessage.error('下载失败')
  })
}

/** 删除档案 */
function handleDelete() {
  ElMessageBox.confirm('确定要删除该档案吗？删除后不可恢复。', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    delArchive(selectedFile.value.id).then(() => {
      ElMessage.success('删除成功')
      selectedFileId.value = null
      selectedFile.value = null
      loadTree()
    })
  }).catch(() => {})
}

/** 切换编辑模式 */
function toggleEditMode(customerId) {
  if (editingCustomerId.value === customerId) {
    editingCustomerId.value = null
    selectedFileIds.value = []
  } else {
    editingCustomerId.value = customerId
    selectedFileIds.value = []
  }
}

/** 切换文件选择 */
function toggleFileSelection(fileId) {
  const idx = selectedFileIds.value.indexOf(fileId)
  if (idx >= 0) {
    selectedFileIds.value.splice(idx, 1)
  } else {
    selectedFileIds.value.push(fileId)
  }
}

/** 全选/取消全选 */
function selectAllFiles(files) {
  if (selectedFileIds.value.length === files.length) {
    selectedFileIds.value = []
  } else {
    selectedFileIds.value = files.map(f => f.id)
  }
}

/** 批量删除 */
function handleBatchDelete() {
  if (selectedFileIds.value.length === 0) {
    ElMessage.warning('请选择要删除的文件')
    return
  }
  ElMessageBox.confirm(`确定要删除选中的 ${selectedFileIds.value.length} 个文件吗？删除后不可恢复。`, '批量删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    delArchive(selectedFileIds.value.join(',')).then(() => {
      ElMessage.success('删除成功')
      editingCustomerId.value = null
      selectedFileIds.value = []
      selectedFileId.value = null
      selectedFile.value = null
      loadTree()
    })
  }).catch(() => {})
}

onMounted(() => {
  loadTree()
})
</script>

<style scoped>
/* 整体布局 */
.archive-container {
  display: flex;
  height: calc(100vh - 84px);
  background: #f8fafc;
  overflow: hidden;
}

/* 左侧侧边栏 */
.archive-sidebar {
  width: 320px;
  min-width: 320px;
  height: 100%;
  background: rgba(248, 250, 252, 0.8);
  border-right: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
}
.sidebar-header {
  padding: 24px;
  border-bottom: 1px solid rgba(226, 232, 240, 0.6);
  display: flex;
  align-items: center;
  gap: 12px;
}
.sidebar-logo {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: #2563eb;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.2);
}
.sidebar-title {
  font-weight: 600;
  color: #0f172a;
  font-size: 15px;
  letter-spacing: -0.01em;
}
.sidebar-subtitle {
  font-size: 11px;
  color: #64748b;
  font-weight: 500;
  text-transform: uppercase;
  letter-spacing: 0.08em;
}
.sidebar-actions {
  padding: 16px 24px 0;
}
.btn-upload-sidebar {
  width: 100%;
  padding: 10px 0;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #fff;
  background: #2563eb;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.2);
  transition: background 0.2s;
}
.btn-upload-sidebar:hover { background: #1d4ed8; }
.sidebar-tree {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

/* 树节点 */
.tree-node {
  display: flex;
  align-items: center;
  padding: 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  color: #334155;
}
.tree-node:hover {
  background: rgba(241, 245, 249, 0.8);
}
.node-toggle {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 4px;
  flex-shrink: 0;
}
.node-icon {
  margin-right: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.node-label {
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.root-label {
  font-weight: 600;
}
.customer-node {
  padding-left: 24px;
  position: relative;
}
.btn-manage {
  position: absolute;
  right: 8px;
  padding: 4px 8px;
  border-radius: 6px;
  font-size: 12px;
  color: #64748b;
  background: transparent;
  border: 1px solid transparent;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: all 0.2s;
  opacity: 0;
}
.customer-node:hover .btn-manage {
  opacity: 1;
}
.btn-manage:hover {
  background: #f1f5f9;
  border-color: #e2e8f0;
  color: #2563eb;
}
.file-checkbox {
  width: 16px;
  height: 16px;
  cursor: pointer;
  accent-color: #2563eb;
}
.batch-actions {
  display: flex;
  gap: 8px;
  padding: 8px 16px 8px 48px;
  background: #f8fafc;
  border-radius: 8px;
  margin: 8px 0 8px 24px;
}
.btn-select-all {
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  color: #475569;
  background: #fff;
  border: 1px solid #e2e8f0;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-select-all:hover {
  background: #f1f5f9;
  border-color: #cbd5e1;
}
.btn-batch-delete {
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  color: #fff;
  background: #dc2626;
  border: 1px solid #dc2626;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-batch-delete:hover:not(:disabled) {
  background: #b91c1c;
  border-color: #b91c1c;
}
.btn-batch-delete:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.file-node {
  padding-left: 48px;
}
.file-selected {
  background: #eff6ff !important;
  color: #1d4ed8;
}
.file-selected .node-label {
  font-weight: 500;
}
.tree-empty {
  text-align: center;
  color: #94a3b8;
  padding: 32px 0;
  font-size: 14px;
}

/* 右侧主内容区 */
.archive-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background: #fff;
  box-shadow: -4px 0 24px rgba(0, 0, 0, 0.02);
  position: relative;
  z-index: 10;
}

/* 文件头部 */
.file-header {
  padding: 24px 32px;
  border-bottom: 1px solid #f1f5f9;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  background: #fff;
}
.file-header-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}
.file-icon-box {
  padding: 8px;
  background: #eff6ff;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.file-name {
  font-size: 22px;
  font-weight: 600;
  color: #0f172a;
  letter-spacing: -0.02em;
  margin: 0;
}

/* 状态徽章 */
.status-badge {
  padding: 2px 10px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 500;
  border: 1px solid;
  margin-left: 8px;
}
.status-active {
  background: #ecfdf5;
  color: #047857;
  border-color: #a7f3d0;
}
.status-draft {
  background: #fffbeb;
  color: #b45309;
  border-color: #fde68a;
}
.status-archived {
  background: #f1f5f9;
  color: #334155;
  border-color: #e2e8f0;
}

/* 文件元信息 */
.file-meta {
  display: flex;
  align-items: center;
  gap: 24px;
  font-size: 13px;
  color: #64748b;
  margin-top: 16px;
}
.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 按钮样式 */
.file-header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.btn-preview {
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #7c3aed;
  background: #f5f3ff;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: background 0.2s;
}
.btn-preview:hover { background: #ede9fe; }
.btn-download {
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #059669;
  background: #ecfdf5;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: background 0.2s;
}
.btn-download:hover { background: #d1fae5; }
.btn-delete {
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #dc2626;
  background: #fef2f2;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: background 0.2s;
}
.btn-delete:hover { background: #fee2e2; }
.btn-cancel {
  padding: 8px 20px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.2s;
}
.btn-cancel:hover { background: #e2e8f0; color: #334155; }
.btn-save {
  margin-left: 12px;
  padding: 8px 20px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #fff;
  background: #2563eb;
  border: 1px solid #2563eb;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.18);
  transition: all 0.2s;
}
.btn-save:hover { background: #1d4ed8; border-color: #1d4ed8; }
.btn-save:disabled { opacity: 0.6; cursor: not-allowed; }

/* 文件内容区 */
.file-content-area {
  flex: 1;
  overflow: hidden;
  background: rgba(248, 250, 252, 0.5);
  padding: 32px;
}
.file-content-card {
  max-width: 900px;
  margin: 0 auto;
  height: 100%;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba(226, 232, 240, 0.6);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.content-viewer {
  flex: 1;
  overflow-y: auto;
  padding: 32px;
}

/* 文件占位卡片 */
.file-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
}
.file-placeholder-inner {
  text-align: center;
  padding: 48px 0;
}
.file-placeholder-icon {
  margin-bottom: 16px;
}
.file-placeholder-name {
  font-size: 18px;
  font-weight: 600;
  color: #1e293b;
  margin: 0 0 8px;
}
.file-placeholder-info {
  font-size: 13px;
  color: #94a3b8;
  margin: 0 0 24px;
}
.file-placeholder-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

/* Markdown 渲染样式 */
.prose-content :deep(h1) {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 24px;
  color: #0f172a;
}
.prose-content :deep(h2) {
  font-size: 22px;
  font-weight: 600;
  margin-top: 32px;
  margin-bottom: 16px;
  color: #1e293b;
}
.prose-content :deep(h3) {
  font-size: 18px;
  font-weight: 600;
  margin-top: 24px;
  margin-bottom: 12px;
  color: #1e293b;
}
.prose-content :deep(p) {
  margin-bottom: 16px;
  color: #475569;
  line-height: 1.8;
  font-size: 14px;
}
.prose-content :deep(strong) {
  color: #0f172a;
}
.prose-content :deep(.md-spacer) {
  height: 16px;
}

/* 空状态 */
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
}
.empty-icon {
  width: 96px;
  height: 96px;
  margin-bottom: 24px;
  border-radius: 50%;
  background: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
}
.empty-title {
  font-size: 20px;
  font-weight: 500;
  color: #475569;
  margin: 0 0 8px 0;
}
.empty-desc {
  font-size: 14px;
  color: #94a3b8;
  margin: 0;
}

.upload-drag-area {
  padding: 24px;
  text-align: center;
}
.folder-upload-area {
  width: 100%;
  cursor: pointer;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  transition: border-color 0.2s;
}
.folder-upload-area:hover {
  border-color: #2563eb;
}
.folder-file-list {
  padding: 8px 16px 12px;
  border-top: 1px solid #f1f5f9;
}
.folder-file-item {
  padding: 2px 0;
}

/* 自定义滚动条 */
.sidebar-tree::-webkit-scrollbar,
.content-viewer::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
.sidebar-tree::-webkit-scrollbar-track,
.content-viewer::-webkit-scrollbar-track {
  background: transparent;
}
.sidebar-tree::-webkit-scrollbar-thumb,
.content-viewer::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 10px;
}
.sidebar-tree::-webkit-scrollbar-thumb:hover,
.content-viewer::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}

/* ---- 响应式适配 ---- */
@media (max-width: 768px) {
  .archive-container {
    flex-direction: column;
    height: auto;
    min-height: calc(100vh - 84px);
  }
  .archive-sidebar {
    width: 100%;
    min-width: unset;
    max-height: 220px;
    border-right: none;
    border-bottom: 1px solid #e2e8f0;
  }
  .sidebar-header { padding: 14px 16px; gap: 10px; }
  .sidebar-logo { width: 32px; height: 32px; border-radius: 8px; }
  .sidebar-title { font-size: 14px; }
  .sidebar-actions { padding: 10px 16px 0; }
  .btn-upload-sidebar { padding: 8px 0; font-size: 12px; }
  .sidebar-tree { padding: 10px 12px; }
  .tree-node { padding: 6px; }
  .node-label { font-size: 13px; }
  .customer-node { padding-left: 16px; }
  .file-node { padding-left: 32px; }

  .file-header {
    padding: 16px;
    flex-direction: column;
    gap: 12px;
  }
  .file-name { font-size: 17px; }
  .file-meta { gap: 12px; flex-wrap: wrap; margin-top: 10px; font-size: 12px; }
  .file-header-right { flex-wrap: wrap; gap: 8px; }
  .btn-preview, .btn-download, .btn-delete, .btn-office-edit {
    padding: 6px 12px; font-size: 12px;
  }

  .file-content-area { padding: 12px; }
  .file-content-card { border-radius: 10px; }
  .content-viewer { padding: 16px; }

  .prose-content :deep(h1) { font-size: 22px; }
  .prose-content :deep(h2) { font-size: 18px; }
  .prose-content :deep(h3) { font-size: 15px; }

  .empty-icon { width: 64px; height: 64px; }
  .empty-title { font-size: 16px; }
  .empty-desc { font-size: 13px; }
  .file-placeholder-inner { padding: 24px 0; }
  .file-placeholder-name { font-size: 15px; }
  .file-placeholder-actions { flex-direction: column; gap: 8px; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .archive-sidebar { width: 260px; min-width: 260px; }
  .sidebar-header { padding: 18px 20px; }
  .sidebar-logo { width: 36px; height: 36px; }
  .file-header { padding: 20px 24px; }
  .file-name { font-size: 20px; }
  .file-content-area { padding: 20px; }
  .content-viewer { padding: 24px; }
}
</style>
