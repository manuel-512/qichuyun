import request from '@/utils/request'
import upload from '@/utils/upload'
import config from '@/config'
import { getToken } from '@/utils/auth'

const SALES_CONTROL_EXPORT_FILE = 'sales-control-export.xlsx'

export function getSalesControlBoard() {
  return request({
    url: '/system/sales-control/board',
    method: 'get'
  })
}

export function previewSalesControlImport(filePath) {
  return upload({
    url: '/system/sales-control/import/preview',
    filePath,
    name: 'file'
  })
}

export function commitSalesControlImport(data) {
  return request({
    url: '/system/sales-control/import/commit',
    method: 'post',
    data
  })
}

export function listSalesControlImportHistory(query) {
  return request({
    url: '/system/sales-control/import/history',
    method: 'get',
    params: query
  })
}

export function listSalesControlChanges(query) {
  return request({
    url: '/system/sales-control/changes',
    method: 'get',
    params: query
  })
}

export function updateSalesControlBuilding(data) {
  return request({
    url: '/system/sales-control/building',
    method: 'put',
    data
  })
}

export function updateSalesControlSpace(data) {
  return request({
    url: '/system/sales-control/space',
    method: 'put',
    data
  })
}

export function downloadSalesControlBoard() {
  return new Promise((resolve, reject) => {
    uni.request({
      url: config.baseUrl + '/system/sales-control/export',
      method: 'POST',
      header: getToken() ? { Authorization: 'Bearer ' + getToken() } : {},
      responseType: 'arraybuffer',
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300 && res.data) {
          saveArrayBufferAsFile(res.data, SALES_CONTROL_EXPORT_FILE).then(resolve).catch(reject)
          return
        }
        reject(new Error(readExportError(res.data) || 'Export failed'))
      },
      fail: reject
    })
  })
}

function saveArrayBufferAsFile(data, fileName) {
  return new Promise((resolve, reject) => {
    // #ifdef H5
    const blob = new Blob([data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    link.click()
    URL.revokeObjectURL(url)
    resolve('')
    return
    // #endif

    // #ifndef H5
    const fs = typeof uni.getFileSystemManager === 'function' ? uni.getFileSystemManager() : null
    const userDataPath = uni.env && uni.env.USER_DATA_PATH
    if (fs && userDataPath) {
      const filePath = userDataPath + '/' + fileName
      fs.writeFile({
        filePath,
        data,
        success: () => resolve(filePath),
        fail: reject
      })
      return
    }
    if (typeof plus !== 'undefined' && plus.io) {
      saveArrayBufferWithPlus(data, fileName).then(resolve).catch(reject)
      return
    }
    reject(new Error('File system is not available'))
    // #endif
  })
}

function saveArrayBufferWithPlus(data, fileName) {
  return new Promise((resolve, reject) => {
    plus.io.requestFileSystem(plus.io.PRIVATE_DOC, (fileSystem) => {
      fileSystem.root.getFile(fileName, { create: true }, (fileEntry) => {
        fileEntry.createWriter((writer) => {
          const blob = new Blob([data], {
            type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
          })
          writer.onerror = reject
          writer.onwriteend = () => {
            writer.onwriteend = () => resolve(fileEntry.toLocalURL())
            writer.write(blob)
          }
          writer.truncate(0)
        }, reject)
      }, reject)
    }, reject)
  })
}

function readExportError(data) {
  if (!data) return ''
  try {
    const text = arrayBufferToString(data)
    if (!text) return ''
    const parsed = JSON.parse(text)
    return parsed.msg || ''
  } catch (error) {
    return ''
  }
}

function arrayBufferToString(buffer) {
  if (typeof TextDecoder !== 'undefined') {
    return new TextDecoder('utf-8').decode(new Uint8Array(buffer))
  }
  const bytes = new Uint8Array(buffer)
  let result = ''
  for (let i = 0; i < bytes.length; i += 1) {
    result += String.fromCharCode(bytes[i])
  }
  try {
    return decodeURIComponent(escape(result))
  } catch (error) {
    return result
  }
}
