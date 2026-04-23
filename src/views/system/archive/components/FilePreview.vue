<template>
  <el-dialog
    v-model="dialogVisible"
    :title="'预览 - ' + fileName"
    width="80%"
    top="5vh"
    destroy-on-close
    class="preview-dialog"
  >
    <!-- 缩放工具栏 -->
    <div class="zoom-toolbar" v-if="fileCategory !== 'unknown' && !loading">
      <button @click="zoomOut" class="zoom-btn" title="缩小">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35M8 11h6"/></svg>
      </button>
      <span class="zoom-text">{{ Math.round(scale * 100) }}%</span>
      <button @click="zoomIn" class="zoom-btn" title="放大">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35M11 8v6M8 11h6"/></svg>
      </button>
      <button @click="resetZoom" class="zoom-btn" title="重置">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/><path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"/><path d="M3 21v-5h5"/></svg>
      </button>
    </div>
    <div class="preview-body" v-loading="loading" element-loading-text="加载中...">
      <!-- PDF 预览 -->
      <div v-if="fileCategory === 'pdf' && fileData" class="preview-container">
        <vue-office-pdf
          :src="fileData"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <!-- Word 预览 -->
      <div v-else-if="fileCategory === 'word' && fileUrl" class="preview-container">
        <vue-office-docx
          :src="fileUrl"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <!-- Excel 预览 -->
      <div v-else-if="fileCategory === 'excel' && fileUrl" class="preview-container">
        <vue-office-excel
          :src="fileUrl"
          :style="{ zoom: scale }"
          @rendered="loading = false"
          @error="handleError"
        />
      </div>

      <!-- 图片预览 -->
      <div v-else-if="fileCategory === 'image'" class="preview-container">
        <el-image
          :src="fileUrl"
          fit="contain"
          :preview-src-list="[fileUrl]"
          @load="loading = false"
          @error="handleError"
          :style="{ zoom: scale }"
        />
      </div>

      <!-- 不支持的格式 -->
      <div v-else class="unsupported-preview">
        <svg viewBox="0 0 24 24" width="48" height="48" fill="none" stroke="#94a3b8" stroke-width="1.5"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/></svg>
        <p style="margin-top:16px;color:#64748b;">暂不支持预览该文件格式</p>
        <p style="color:#94a3b8;font-size:13px;">支持格式：PDF、Word(.docx)、Excel(.xlsx/.xls/.csv)、图片(.jpg/.png/.gif/.bmp)</p>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { downloadArchive } from '@/api/system/archive'
import { ElMessage } from 'element-plus'
import VueOfficePdf from '@vue-office/pdf'
import VueOfficeDocx from '@vue-office/docx'
import VueOfficeExcel from '@vue-office/excel'
import '@vue-office/docx/lib/index.css'
import '@vue-office/excel/lib/index.css'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  fileId: { type: [Number, String], default: null },
  fileName: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const loading = ref(false)
const fileUrl = ref(null)
const fileData = ref(null)
const scale = ref(1)

const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

/** 根据文件名判断类型 */
const fileCategory = computed(() => {
  const name = (props.fileName || '').toLowerCase()
  if (name.endsWith('.pdf')) return 'pdf'
  if (name.endsWith('.docx') || name.endsWith('.doc')) return 'word'
  if (/\.(jpg|jpeg|png|gif|bmp|webp|svg)$/.test(name)) return 'image'
  if (/\.(xlsx|xls|csv)$/.test(name)) return 'excel'
  return 'unknown'
})

const imageMimeMap = {
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
  gif: 'image/gif',
  bmp: 'image/bmp',
  webp: 'image/webp',
  svg: 'image/svg+xml'
}

function getMimeByName(name) {
  const match = (name || '').toLowerCase().match(/\.([a-z0-9]+)$/)
  if (!match) return ''
  return imageMimeMap[match[1]] || ''
}

/** 清理资源 */
function cleanup() {
  if (fileUrl.value) {
    URL.revokeObjectURL(fileUrl.value)
    fileUrl.value = null
  }
  fileData.value = null
  scale.value = 1
}

/** 放大 */
function zoomIn() {
  if (scale.value < 3) {
    scale.value += 0.25
    console.log('放大到:', scale.value)
  }
}

/** 缩小 */
function zoomOut() {
  if (scale.value > 0.5) {
    scale.value -= 0.25
    console.log('缩小到:', scale.value)
  }
}

/** 重置缩放 */
function resetZoom() {
  scale.value = 1
  console.log('重置缩放:', scale.value)
}

/** 加载文件 */
async function loadPreview() {
  if (!props.fileId) return
  cleanup()
  loading.value = true
  try {
    const res = await downloadArchive(props.fileId)
    const baseBlob = res instanceof Blob ? res : new Blob([res])
    const mime = getMimeByName(props.fileName) || baseBlob.type
    const blob = mime ? new Blob([baseBlob], { type: mime }) : baseBlob

    // PDF 使用 ArrayBuffer
    if (fileCategory.value === 'pdf') {
      fileData.value = await blob.arrayBuffer()
    } else {
      fileUrl.value = URL.createObjectURL(blob)
    }
  } catch (e) {
    console.error('预览加载失败', e)
    ElMessage.error('文件加载失败')
    loading.value = false
  }
}

/** 错误处理 */
function handleError(error) {
  console.error('预览渲染失败', error)
  ElMessage.error('文件预览失败')
  loading.value = false
}

watch(dialogVisible, (val) => {
  if (val) {
    loadPreview()
  } else {
    cleanup()
  }
})
</script>

<style scoped>
.zoom-toolbar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 12px;
  background: #f8fafc;
  border-bottom: 1px solid #e2e8f0;
  margin-bottom: 16px;
}
.zoom-btn {
  padding: 6px 10px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  transition: all 0.2s;
}
.zoom-btn:hover {
  background: #f1f5f9;
  border-color: #94a3b8;
}
.zoom-text {
  font-size: 13px;
  font-weight: 500;
  color: #475569;
  min-width: 50px;
  text-align: center;
}
.preview-body {
  min-height: 400px;
  max-height: 75vh;
  overflow: auto;
}
.preview-container {
  width: 100%;
  height: 70vh;
  overflow: auto;
}
.unsupported-preview {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 300px;
}
</style>
