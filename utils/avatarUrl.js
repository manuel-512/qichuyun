import config from '@/config'
import { isEmpty, isHttp } from '@/utils/validate'

function normalizeSchemelessUrl(s) {
  const t = String(s).trim()
  if (/^\/\//.test(t)) {
    const m = String(config.baseUrl || '').match(/^(https?:)/i)
    const scheme = m ? m[1].toLowerCase() : 'http:'
    return scheme + t
  }
  return t
}

/**
 * 库里若误带 Web 开发代理前缀 /dev-api，拼到真机 API 域名上会 404，需去掉。
 */
function stripDevApiPrefixForAbsoluteApi(path) {
  let p = path.startsWith('/') ? path : '/' + path
  const base = String(config.baseUrl || '').trim()
  if (/^https?:\/\//i.test(base) && p.startsWith('/dev-api/')) {
    return p.slice('/dev-api'.length)
  }
  return p
}

function joinApiBase(path) {
  const base = String(config.baseUrl || '').trim()
  const p = stripDevApiPrefixForAbsoluteApi(path.startsWith('/') ? path : '/' + path)
  if (!base) {
    return p
  }
  if (base.startsWith('/')) {
    return base.replace(/\/$/, '') + p
  }
  return base.replace(/\/$/, '') + p
}

/**
 * 后端或历史数据若存 http://localhost/... 或 127.0.0.1，APP 真机无法访问本机环回地址。
 * 替换为当前 config.baseUrl 对应源（与接口同源），路径不变。
 */
function rewriteLoopbackAbsoluteUrl(absUrl) {
  try {
    const u = new URL(absUrl)
    const pathText = u.pathname + u.search + u.hash
    
    // 如果 URL 中包含后端标识 '/profile/'，则无论之前是什么 IP，全部提取并与最新的 baseUrl 拼接
    const profileIdx = pathText.indexOf('/profile/')
    if (profileIdx !== -1) {
      return joinApiBase(pathText.substring(profileIdx))
    }

    const h = (u.hostname || '').toLowerCase()
    if (h !== 'localhost' && h !== '127.0.0.1' && h !== '0.0.0.0') {
      return absUrl
    }
    return joinApiBase(pathText)
  } catch {
    return absUrl
  }
}

/**
 * 与 ruoyi-ui 中「相对路径 + VITE_APP_BASE_API」语义对齐：
 * - 空 → 默认静态图
 * - 已是 http(s) → 使用；若为环回地址则改写为当前 API 基址
 * - 相对路径（常见 /profile/...）→ baseUrl + path
 */
export function resolveAvatarUrl(path) {
  const raw = path == null ? '' : String(path).trim()
  // 空头像不指向不存在的静态文件，交由界面显示首字母占位
  if (isEmpty(raw)) return ''
  const normalized = normalizeSchemelessUrl(raw)
  // 包内静态资源，不能拼到后端 baseUrl 上
  if (normalized.startsWith('/static/')) {
    return normalized
  }
  if (isHttp(normalized)) {
    return rewriteLoopbackAbsoluteUrl(normalized)
  }
  return joinApiBase(normalized)
}
