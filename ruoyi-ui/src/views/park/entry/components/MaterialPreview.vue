<template>
  <el-dialog
    v-model="dialogVisible"
    :title="previewTitle"
    width="82%"
    top="5vh"
    destroy-on-close
    class="material-preview-dialog"
  >
    <div v-if="canPreview && !loading" class="preview-toolbar">
      <el-button size="small" :icon="ZoomOut" :disabled="scale <= 0.5" @click="zoomOut">缩小</el-button>
      <span>{{ Math.round(scale * 100) }}%</span>
      <el-button size="small" :icon="ZoomIn" :disabled="scale >= 3" @click="zoomIn">放大</el-button>
      <el-button size="small" :icon="RefreshLeft" @click="resetZoom">重置</el-button>
    </div>

    <div class="preview-body" v-loading="loading" element-loading-text="文件加载中...">
      <div v-if="fileCategory === 'pdf' && fileData" class="preview-container">
        <vue-office-pdf
          :src="fileData"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <div v-else-if="fileCategory === 'word' && objectUrl" class="preview-container">
        <vue-office-docx
          :src="objectUrl"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <div v-else-if="fileCategory === 'excel' && objectUrl" class="preview-container">
        <vue-office-excel
          :src="objectUrl"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <div v-else-if="fileCategory === 'image' && objectUrl" class="image-preview-container">
        <el-image
          :src="objectUrl"
          fit="contain"
          :preview-src-list="[objectUrl]"
          :style="{ zoom: scale }"
          @load="loading = false"
          @error="handleError"
        />
      </div>

      <div v-else class="unsupported-preview">
        <el-icon><Document /></el-icon>
        <strong>暂不支持预览该文件格式</strong>
        <span>支持 PDF、图片、Word、Excel 文件；其他格式请使用下载按钮查看。</span>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, RefreshLeft, ZoomIn, ZoomOut } from '@element-plus/icons-vue'
import { getToken } from '@/utils/auth'
import VueOfficePdf from '@vue-office/pdf'
import VueOfficeDocx from '@vue-office/docx'
import VueOfficeExcel from '@vue-office/excel'
import '@vue-office/docx/lib/index.css'
import '@vue-office/excel/lib/index.css'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  fileUrl: { type: String, default: '' },
  fileName: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue'])

const loading = ref(false)
const objectUrl = ref('')
const fileData = ref(null)
const scale = ref(1)

const dialogVisible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const displayFileName = computed(() => props.fileName || getNameFromUrl(props.fileUrl) || '文件')
const previewTitle = computed(() => `文件预览 - ${displayFileName.value}`)

const fileCategory = computed(() => {
  const name = displayFileName.value.toLowerCase()
  if (name.endsWith('.pdf')) return 'pdf'
  if (/\.(jpg|jpeg|png|gif|bmp|webp|svg)$/.test(name)) return 'image'
  if (/\.(docx|doc)$/.test(name)) return 'word'
  if (/\.(xlsx|xls|csv)$/.test(name)) return 'excel'
  return 'unknown'
})

const canPreview = computed(() => fileCategory.value !== 'unknown')

const mimeMap = {
  pdf: 'application/pdf',
  doc: 'application/msword',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  xls: 'application/vnd.ms-excel',
  xlsx: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  csv: 'text/csv',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  gif: 'image/gif',
  bmp: 'image/bmp',
  webp: 'image/webp',
  svg: 'image/svg+xml'
}

function getNameFromUrl(url) {
  if (!url) return ''
  const cleanUrl = String(url).split('?')[0]
  const name = cleanUrl.substring(cleanUrl.lastIndexOf('/') + 1)
  try {
    return decodeURIComponent(name)
  } catch {
    return name
  }
}

function getMimeByName(name) {
  const match = String(name || '').toLowerCase().match(/\.([a-z0-9]+)$/)
  return match ? mimeMap[match[1]] || '' : ''
}

function cleanup() {
  if (objectUrl.value) {
    URL.revokeObjectURL(objectUrl.value)
  }
  objectUrl.value = ''
  fileData.value = null
  scale.value = 1
  loading.value = false
}

async function loadPreview() {
  cleanup()
  if (!props.fileUrl || !canPreview.value) {
    return
  }
  loading.value = true
  try {
    const headers = {}
    const token = getToken()
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }
    const response = await fetch(props.fileUrl, { headers })
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`)
    }
    const baseBlob = await response.blob()
    const mime = getMimeByName(displayFileName.value) || baseBlob.type
    const blob = mime ? new Blob([baseBlob], { type: mime }) : baseBlob

    if (fileCategory.value === 'pdf') {
      fileData.value = await blob.arrayBuffer()
    } else {
      objectUrl.value = URL.createObjectURL(blob)
    }
  } catch (error) {
    console.error('材料预览加载失败', error)
    ElMessage.error('文件预览加载失败，请下载后查看')
    loading.value = false
  }
}

function handleError(error) {
  console.error('材料预览渲染失败', error)
  ElMessage.error('文件预览失败，请下载后查看')
  loading.value = false
}

function zoomIn() {
  scale.value = Math.min(3, scale.value + 0.25)
}

function zoomOut() {
  scale.value = Math.max(0.5, scale.value - 0.25)
}

function resetZoom() {
  scale.value = 1
}

watch(dialogVisible, value => {
  if (value) {
    loadPreview()
  } else {
    cleanup()
  }
})

watch(() => props.fileUrl, () => {
  if (dialogVisible.value) {
    loadPreview()
  }
})
</script>

<style scoped lang="scss">
.preview-toolbar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 10px 0 14px;
  border-bottom: 1px solid #e6eaf0;

  span {
    min-width: 48px;
    color: #475569;
    font-size: 13px;
    text-align: center;
  }
}

.preview-body {
  min-height: 420px;
  max-height: 74vh;
  overflow: auto;
  padding-top: 14px;
}

.preview-container,
.image-preview-container {
  width: 100%;
  height: 68vh;
  overflow: auto;
}

.image-preview-container {
  display: flex;
  align-items: center;
  justify-content: center;

  :deep(.el-image) {
    max-width: 100%;
    max-height: 100%;
  }
}

.unsupported-preview {
  min-height: 320px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #64748b;
  text-align: center;

  .el-icon {
    color: #94a3b8;
    font-size: 46px;
  }

  strong {
    color: #334155;
    font-size: 15px;
  }

  span {
    font-size: 13px;
  }
}
</style>
