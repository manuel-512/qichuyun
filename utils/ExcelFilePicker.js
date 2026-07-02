// #ifdef APP-PLUS
import { chooseFile as chooseNativeFileAppPlus } from '@/uni_modules/dh-choose-file'
// #endif

function normalizePathName(path = '') {
  const cleanPath = String(path).split('?')[0].split('#')[0]
  const segments = cleanPath.split('/')
  try {
    return decodeURIComponent(segments[segments.length - 1] || '')
  } catch (error) {
    return segments[segments.length - 1] || ''
  }
}

export function isCancelError(error) {
  const message = String(error?.errMsg || error?.message || error || '').toLowerCase()
  return Boolean(error?.cancelled)
    || Number(error?.errCode) === 8020001
    || message.includes('cancel')
    || message.includes('取消')
}

export function getFileExt(nameOrPath = '') {
  const match = String(nameOrPath).toLowerCase().match(/\.([a-z0-9]+)(?:\?|#|$)/)
  return match ? match[1] : ''
}

function isExcelMimeType(type = '') {
  const value = String(type).toLowerCase()
  return value.includes('excel')
    || value.includes('spreadsheet')
    || value.includes('ms-excel')
    || value.includes('officedocument')
}

function normalizeFile(raw = {}) {
  const path = raw.path || raw.tempFilePath || raw.url || ''
  const name = raw.name || raw.fileName || normalizePathName(path) || 'Excel文件'
  const type = raw.mimeType || raw.type || ''
  const extension = String(raw.extension || getFileExt(name) || getFileExt(path)).replace(/^\./, '').toLowerCase()
  return { path, name, type, extension, size: raw.size || 0 }
}

export function ensureExcelFile(file) {
  const ext = String(file?.extension || getFileExt(file?.name) || getFileExt(file?.path)).toLowerCase()
  if (!file?.path || (!['xls', 'xlsx'].includes(ext) && !isExcelMimeType(file?.type))) {
    throw new Error('请选择 xls 或 xlsx 格式的 Excel 文件')
  }
}

function chooseWithNativePicker() {
  return new Promise((resolve, reject) => {
    let chooseNativeFile = null
    // #ifdef APP-PLUS
    chooseNativeFile = chooseNativeFileAppPlus
    // #endif
    if (typeof chooseNativeFile !== 'function') {
      reject(new Error('原生文件选择器不可用'))
      return
    }
    chooseNativeFile({
      count: 1,
      fileTypes: ['doc'],
      extensions: ['xls', 'xlsx'],
      success: (res) => {
        const file = normalizeFile(res?.files?.[0] || {})
        if (!file.path) {
          reject(new Error('未获取到文件路径'))
          return
        }
        resolve(file)
      },
      fail: (error) => {
        if (isCancelError(error)) {
          const cancelError = new Error('cancel')
          cancelError.cancelled = true
          reject(cancelError)
          return
        }
        reject(new Error(error?.errMsg || error?.message || '选择 Excel 文件失败'))
      }
    })
  })
}

function chooseWithUniFileApi() {
  return new Promise((resolve, reject) => {
    if (typeof uni.chooseFile !== 'function') {
      reject(new Error('当前环境不支持选择 Excel 文件'))
      return
    }
    uni.chooseFile({
      count: 1,
      type: 'all',
      extension: ['.xlsx', '.xls', 'xlsx', 'xls'],
      success: (res) => {
        const file = normalizeFile((res.tempFiles && res.tempFiles[0]) || {})
        if (!file.path) {
          reject(new Error('未获取到文件路径'))
          return
        }
        resolve(file)
      },
      fail: reject
    })
  })
}

export async function chooseExcelFile() {
  try {
    const file = await chooseWithNativePicker()
    ensureExcelFile(file)
    return file
  } catch (error) {
    if (isCancelError(error)) throw error
    const file = await chooseWithUniFileApi()
    ensureExcelFile(file)
    return file
  }
}
