import config from '@/config'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { toast, tansParams } from '@/utils/common'
import { redirectToLogin, refreshAccessTokenIfNeeded } from '@/utils/request'

let timeout = 10000
const baseUrl = config.baseUrl

function getUploadRetryFilePath(filePath) {
  const path = String(filePath || '')
  if (path.startsWith('file://')) {
    return path.replace(/^file:\/\//, '')
  }
  if (path.startsWith('/') && !path.startsWith('//')) {
    return 'file://' + path
  }
  return ''
}

export default function upload(config) {
  const uploadConfig = config.header ? { ...config, header: { ...config.header } } : { ...config }
  const isToken = (uploadConfig.headers || {}).isToken === false
  uploadConfig.header = uploadConfig.header || {}
  if (getToken() && !isToken) {
    uploadConfig.header['Authorization'] = 'Bearer ' + getToken()
  }
  if (uploadConfig.params) {
    let url = uploadConfig.url + '?' + tansParams(uploadConfig.params)
    url = url.slice(0, -1)
    uploadConfig.url = url
  }
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      timeout: uploadConfig.timeout || timeout,
      url: baseUrl + uploadConfig.url,
      filePath: uploadConfig.filePath,
      name: uploadConfig.name || 'file',
      header: uploadConfig.header,
      formData: uploadConfig.formData,
      success: async (res) => {
        let result = null
        try {
          result = JSON.parse(res.data)
        } catch (e) {
          const status = res.statusCode || 0
          let message = '上传失败，服务端响应异常'
          if (status === 413) {
            message = '文件过大，超过服务器限制'
          } else if (status >= 400) {
            message = `上传失败（${status}）`
          }
          toast(message)
          reject({ message, statusCode: status })
          return
        }
        const code = result.code || 200
        const msg = errorCode[code] || result.msg || errorCode['default']
        if (code === 200) {
          resolve(result)
        } else if (code == 401) {
          if (uploadConfig.skipAuthRefresh || uploadConfig.__isRetryRequest) {
            await redirectToLogin()
            reject('无效的会话，或者会话已过期，请重新登录。')
            return
          }
          try {
            await refreshAccessTokenIfNeeded()
            const retryConfig = {
              ...config,
              ...(config.header ? { header: { ...config.header } } : {}),
              __isRetryRequest: true
            }
            resolve(await upload(retryConfig))
          } catch (error) {
            await redirectToLogin()
            reject(error)
          }
        } else if (code === 500) {
          toast(msg)
          reject(new Error(msg))
        } else if (code !== 200) {
          toast(msg)
          reject(new Error(msg))
        }
      },
      fail: async (error) => {
        const retryFilePath = getUploadRetryFilePath(uploadConfig.filePath)
        if (!uploadConfig.__filePathRetry && retryFilePath) {
          try {
            resolve(await upload({
              ...config,
              filePath: retryFilePath,
              __filePathRetry: true
            }))
          } catch (retryError) {
            reject(retryError)
          }
          return
        }
        let message = String(error?.message || error?.errMsg || '')
        if (message == 'Network Error') {
          message = '后端接口连接异常'
        } else if (message.includes('timeout')) {
          message = '系统接口请求超时'
        } else if (message.includes('Request failed with status code')) {
          message = '系统接口' + message.substr(message.length - 3) + '异常'
        } else if (!message) {
          message = '上传失败'
        }
        toast(message)
        reject(error)
      }
    })
  })
}
