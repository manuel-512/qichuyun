import { getHarmonyTrustedDeviceNativeModule } from '@/platform-native/trustedDevice'
import { getIOSTrustedDeviceNativeModule } from '@/platform-native/trustedDevice'

const KEY_ALIAS = 'qichuyun_clock_trusted_device_key_v1'
const IOS_WEBCRYPTO_PRIVATE_JWK = 'trusted_device_ios_webcrypto_private_jwk_v1'
const IOS_WEBCRYPTO_DEVICE_ID = 'trusted_device_ios_webcrypto_device_id_v1'
const HARMONY_WEBCRYPTO_PRIVATE_JWK = 'trusted_device_harmony_webcrypto_private_jwk_v1'
const HARMONY_WEBCRYPTO_DEVICE_ID = 'trusted_device_harmony_webcrypto_device_id_v1'
const BASE64_CHARS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/'

let iosWebCryptoLastError = ''
let iosNativeLastError = ''
let harmonyWebCryptoLastError = ''
let harmonyNativeLastError = ''

function getIOSTrustedDeviceModule() {
  try {
    // #ifdef APP-PLUS
    // #ifndef APP-HARMONY
    return getIOSTrustedDeviceNativeModule()
    // #endif
    // #endif
  } catch (error) {
    iosNativeLastError = describeJsError(error, 'ios_native_module_load_failed')
  }
  return null
}

function getHarmonyTrustedDeviceModule() {
  try {
    // #ifdef APP-HARMONY
    return getHarmonyTrustedDeviceNativeModule()
    // #endif
  } catch (error) {
    harmonyNativeLastError = describeJsError(error, 'harmony_native_module_load_failed')
  }
  return null
}

function callIOSTrustedDevice(method, args = [], fallback) {
  const mod = getIOSTrustedDeviceModule()
  const fn = mod && mod[method]
  if (typeof fn !== 'function') return fallback
  try {
    return fn(...args)
  } catch (error) {
    iosNativeLastError = describeJsError(error, `ios_native_${method}_failed`)
    return fallback
  }
}

function callHarmonyTrustedDevice(method, args = [], fallback) {
  const mod = getHarmonyTrustedDeviceModule()
  const fn = mod && mod[method]
  if (typeof fn !== 'function') return fallback
  try {
    return fn(...args)
  } catch (error) {
    harmonyNativeLastError = describeJsError(error, `harmony_${method}_failed`)
    return fallback
  }
}

function ensureIOSTrustedDeviceKeyPair() {
  return callIOSTrustedDevice('ensureKeyPair', [], false)
}

function ensureHarmonyTrustedDeviceKeyPair() {
  return callHarmonyTrustedDevice('ensureKeyPair', [], false)
}

function getIOSTrustedDeviceIdentifier() {
  return callIOSTrustedDevice('getDeviceIdentifier', [], '')
}

function getHarmonyTrustedDeviceIdentifier() {
  return callHarmonyTrustedDevice('getDeviceIdentifier', [], '')
}

function getIOSTrustedDeviceLastError() {
  return callIOSTrustedDevice('getLastError', [], '')
}

function getHarmonyTrustedDeviceLastError() {
  return callHarmonyTrustedDevice('getLastError', [], '')
}

function getIOSTrustedDevicePublicKey() {
  return callIOSTrustedDevice('getPublicKey', [], '')
}

function getHarmonyTrustedDevicePublicKey() {
  return callHarmonyTrustedDevice('getPublicKey', [], '')
}

function isIOSTrustedDeviceSupported() {
  const mod = getIOSTrustedDeviceModule()
  if (!mod) {
    iosNativeLastError = 'ios_native_module_missing'
    return false
  }
  if (typeof mod.isSupported === 'function') {
    try {
      if (mod.isSupported()) {
        iosNativeLastError = ''
        return true
      }
      iosNativeLastError = 'ios_native_isSupported_false'
    } catch (error) {
      iosNativeLastError = describeJsError(error, 'ios_native_isSupported_failed')
    }
  }
  return typeof mod.ensureKeyPair === 'function'
    && typeof mod.getPublicKey === 'function'
    && typeof mod.sign === 'function'
}

function isHarmonyTrustedDeviceSupported() {
  return !!callHarmonyTrustedDevice('isSupported', [], false)
}

function signIOSTrustedDeviceChallenge(challenge) {
  return callIOSTrustedDevice('sign', [challenge], '')
}

function signHarmonyTrustedDeviceChallenge(challenge) {
  return callHarmonyTrustedDevice('sign', [challenge], '')
}

function isAndroidApp() {
  // #ifdef APP-PLUS
  try {
    return uni.getSystemInfoSync().platform === 'android' && typeof plus !== 'undefined'
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function isIosApp() {
  // #ifdef APP-PLUS
  try {
    return uni.getSystemInfoSync().platform === 'ios' && typeof plus !== 'undefined'
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function isHarmonyApp() {
  try {
    const info = uni.getSystemInfoSync() || {}
    const platform = String(info.platform || '').toLowerCase()
    if (platform === 'harmony' || platform === 'harmonyos' || platform === 'ohos') {
      return true
    }
  } catch (e) {}
  return false
}

function describeJsError(error, fallback = 'unknown_error') {
  if (!error) return fallback
  const message = error.errMsg || error.msg || error.message || String(error)
  return String(message || fallback).replace(/\s+/g, ' ').slice(0, 160)
}

function getGlobalCrypto() {
  if (typeof globalThis !== 'undefined' && globalThis.crypto) {
    return globalThis.crypto
  }
  if (typeof window !== 'undefined' && window.crypto) {
    return window.crypto
  }
  return null
}

function bytesToBase64(bytes) {
  let output = ''
  for (let i = 0; i < bytes.length; i += 3) {
    const a = bytes[i]
    const b = i + 1 < bytes.length ? bytes[i + 1] : 0
    const c = i + 2 < bytes.length ? bytes[i + 2] : 0
    const triplet = (a << 16) | (b << 8) | c
    output += BASE64_CHARS[(triplet >> 18) & 63]
    output += BASE64_CHARS[(triplet >> 12) & 63]
    output += i + 1 < bytes.length ? BASE64_CHARS[(triplet >> 6) & 63] : '='
    output += i + 2 < bytes.length ? BASE64_CHARS[triplet & 63] : '='
  }
  return output
}

function textToUtf8Bytes(text) {
  if (typeof TextEncoder !== 'undefined') {
    return new TextEncoder().encode(String(text))
  }
  const encoded = unescape(encodeURIComponent(String(text)))
  const bytes = new Uint8Array(encoded.length)
  for (let i = 0; i < encoded.length; i += 1) {
    bytes[i] = encoded.charCodeAt(i)
  }
  return bytes
}

function derLength(length) {
  if (length < 128) return [length]
  const bytes = []
  let value = length
  while (value > 0) {
    bytes.unshift(value & 0xff)
    value >>= 8
  }
  return [0x80 | bytes.length, ...bytes]
}

function derInteger(bytes) {
  let offset = 0
  while (offset < bytes.length - 1 && bytes[offset] === 0) {
    offset += 1
  }
  let value = Array.from(bytes.slice(offset))
  if (value.length === 0) value = [0]
  if ((value[0] & 0x80) !== 0) {
    value.unshift(0)
  }
  return [0x02, ...derLength(value.length), ...value]
}

function ecdsaRawSignatureToDer(signatureBuffer) {
  const signature = new Uint8Array(signatureBuffer)
  if (signature[0] === 0x30) {
    return signature
  }
  if (signature.length % 2 !== 0 || signature.length === 0) {
    throw new Error('TRUSTED_DEVICE_IOS_WEBCRYPTO_SIGNATURE_INVALID')
  }
  const size = signature.length / 2
  const r = derInteger(signature.slice(0, size))
  const s = derInteger(signature.slice(size))
  const body = [...r, ...s]
  return new Uint8Array([0x30, ...derLength(body.length), ...body])
}

function hasIOSWebCryptoSupport() {
  try {
    const cryptoApi = getGlobalCrypto()
    return isIosApp()
      && !!cryptoApi
      && !!cryptoApi.subtle
      && typeof cryptoApi.subtle.generateKey === 'function'
      && typeof cryptoApi.subtle.importKey === 'function'
      && typeof cryptoApi.subtle.exportKey === 'function'
      && typeof cryptoApi.subtle.sign === 'function'
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_probe_failed')
    return false
  }
}

function hasHarmonyWebCryptoSupport() {
  try {
    const cryptoApi = getGlobalCrypto()
    return isHarmonyApp()
      && !!cryptoApi
      && !!cryptoApi.subtle
      && typeof cryptoApi.subtle.generateKey === 'function'
      && typeof cryptoApi.subtle.importKey === 'function'
      && typeof cryptoApi.subtle.exportKey === 'function'
      && typeof cryptoApi.subtle.sign === 'function'
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_probe_failed')
    return false
  }
}

function readIOSWebCryptoDeviceIdentifier() {
  if (!isIosApp()) return ''
  try {
    let deviceId = uni.getStorageSync(IOS_WEBCRYPTO_DEVICE_ID)
    if (!deviceId) {
      const random = Math.random().toString(36).slice(2, 14)
      deviceId = `ios-webcrypto-${Date.now()}-${random}`
      uni.setStorageSync(IOS_WEBCRYPTO_DEVICE_ID, deviceId)
    }
    return deviceId
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_device_id_failed')
    return ''
  }
}

function readHarmonyWebCryptoDeviceIdentifier() {
  if (!isHarmonyApp()) return ''
  try {
    let deviceId = uni.getStorageSync(HARMONY_WEBCRYPTO_DEVICE_ID)
    if (!deviceId) {
      const random = Math.random().toString(36).slice(2, 14)
      deviceId = `harmony-webcrypto-${Date.now()}-${random}`
      uni.setStorageSync(HARMONY_WEBCRYPTO_DEVICE_ID, deviceId)
    }
    return deviceId
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_device_id_failed')
    return ''
  }
}

function readIOSWebCryptoPrivateJwk() {
  const raw = uni.getStorageSync(IOS_WEBCRYPTO_PRIVATE_JWK)
  if (!raw) return null
  if (typeof raw === 'object') return raw
  try {
    return JSON.parse(String(raw))
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_jwk_parse_failed')
    return null
  }
}

function readHarmonyWebCryptoPrivateJwk() {
  const raw = uni.getStorageSync(HARMONY_WEBCRYPTO_PRIVATE_JWK)
  if (!raw) return null
  if (typeof raw === 'object') return raw
  try {
    return JSON.parse(String(raw))
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_jwk_parse_failed')
    return null
  }
}

function writeIOSWebCryptoPrivateJwk(jwk) {
  uni.setStorageSync(IOS_WEBCRYPTO_PRIVATE_JWK, JSON.stringify(jwk))
}

function writeHarmonyWebCryptoPrivateJwk(jwk) {
  uni.setStorageSync(HARMONY_WEBCRYPTO_PRIVATE_JWK, JSON.stringify(jwk))
}

function toIOSWebCryptoPublicJwk(privateJwk) {
  return {
    kty: privateJwk.kty,
    crv: privateJwk.crv,
    x: privateJwk.x,
    y: privateJwk.y,
    ext: true,
    key_ops: ['verify']
  }
}

function toHarmonyWebCryptoPublicJwk(privateJwk) {
  return {
    kty: privateJwk.kty,
    crv: privateJwk.crv,
    x: privateJwk.x,
    y: privateJwk.y,
    ext: true,
    key_ops: ['verify']
  }
}

async function ensureIOSWebCryptoJwk() {
  const cryptoApi = getGlobalCrypto()
  if (!cryptoApi || !cryptoApi.subtle) {
    iosWebCryptoLastError = 'webcrypto_unavailable'
    throw new Error('TRUSTED_DEVICE_IOS_WEBCRYPTO_UNSUPPORTED')
  }
  const existing = readIOSWebCryptoPrivateJwk()
  if (existing && existing.d && existing.x && existing.y) {
    iosWebCryptoLastError = ''
    return existing
  }
  try {
    const keyPair = await cryptoApi.subtle.generateKey(
      { name: 'ECDSA', namedCurve: 'P-256' },
      true,
      ['sign', 'verify']
    )
    const privateJwk = await cryptoApi.subtle.exportKey('jwk', keyPair.privateKey)
    writeIOSWebCryptoPrivateJwk(privateJwk)
    iosWebCryptoLastError = ''
    return privateJwk
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_generate_failed')
    throw e
  }
}

async function ensureHarmonyWebCryptoJwk() {
  const cryptoApi = getGlobalCrypto()
  if (!cryptoApi || !cryptoApi.subtle) {
    harmonyWebCryptoLastError = 'harmony_webcrypto_unavailable'
    throw new Error('TRUSTED_DEVICE_HARMONY_WEBCRYPTO_UNSUPPORTED')
  }
  const existing = readHarmonyWebCryptoPrivateJwk()
  if (existing && existing.d && existing.x && existing.y) {
    harmonyWebCryptoLastError = ''
    return existing
  }
  try {
    const keyPair = await cryptoApi.subtle.generateKey(
      { name: 'ECDSA', namedCurve: 'P-256' },
      true,
      ['sign', 'verify']
    )
    const privateJwk = await cryptoApi.subtle.exportKey('jwk', keyPair.privateKey)
    writeHarmonyWebCryptoPrivateJwk(privateJwk)
    harmonyWebCryptoLastError = ''
    return privateJwk
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_generate_failed')
    throw e
  }
}

async function ensureIOSWebCryptoKeyPair() {
  await ensureIOSWebCryptoJwk()
  return true
}

async function ensureHarmonyWebCryptoKeyPair() {
  await ensureHarmonyWebCryptoJwk()
  return true
}

async function getIOSWebCryptoPublicKey() {
  const cryptoApi = getGlobalCrypto()
  const privateJwk = await ensureIOSWebCryptoJwk()
  try {
    const publicKey = await cryptoApi.subtle.importKey(
      'jwk',
      toIOSWebCryptoPublicJwk(privateJwk),
      { name: 'ECDSA', namedCurve: 'P-256' },
      true,
      ['verify']
    )
    const spki = await cryptoApi.subtle.exportKey('spki', publicKey)
    iosWebCryptoLastError = ''
    return bytesToBase64(new Uint8Array(spki))
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_public_key_failed')
    throw e
  }
}

async function getHarmonyWebCryptoPublicKey() {
  const cryptoApi = getGlobalCrypto()
  const privateJwk = await ensureHarmonyWebCryptoJwk()
  try {
    const publicKey = await cryptoApi.subtle.importKey(
      'jwk',
      toHarmonyWebCryptoPublicJwk(privateJwk),
      { name: 'ECDSA', namedCurve: 'P-256' },
      true,
      ['verify']
    )
    const spki = await cryptoApi.subtle.exportKey('spki', publicKey)
    harmonyWebCryptoLastError = ''
    return bytesToBase64(new Uint8Array(spki))
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_public_key_failed')
    throw e
  }
}

async function signIOSWebCryptoChallenge(challenge) {
  const cryptoApi = getGlobalCrypto()
  const privateJwk = await ensureIOSWebCryptoJwk()
  try {
    const privateKey = await cryptoApi.subtle.importKey(
      'jwk',
      { ...privateJwk, ext: true, key_ops: ['sign'] },
      { name: 'ECDSA', namedCurve: 'P-256' },
      false,
      ['sign']
    )
    const rawSignature = await cryptoApi.subtle.sign(
      { name: 'ECDSA', hash: { name: 'SHA-256' } },
      privateKey,
      textToUtf8Bytes(challenge)
    )
    const derSignature = ecdsaRawSignatureToDer(rawSignature)
    iosWebCryptoLastError = ''
    return bytesToBase64(derSignature)
  } catch (e) {
    iosWebCryptoLastError = describeJsError(e, 'webcrypto_sign_failed')
    throw e
  }
}

async function signHarmonyWebCryptoChallenge(challenge) {
  const cryptoApi = getGlobalCrypto()
  const privateJwk = await ensureHarmonyWebCryptoJwk()
  try {
    const privateKey = await cryptoApi.subtle.importKey(
      'jwk',
      { ...privateJwk, ext: true, key_ops: ['sign'] },
      { name: 'ECDSA', namedCurve: 'P-256' },
      false,
      ['sign']
    )
    const rawSignature = await cryptoApi.subtle.sign(
      { name: 'ECDSA', hash: { name: 'SHA-256' } },
      privateKey,
      textToUtf8Bytes(challenge)
    )
    const derSignature = ecdsaRawSignatureToDer(rawSignature)
    harmonyWebCryptoLastError = ''
    return bytesToBase64(derSignature)
  } catch (e) {
    harmonyWebCryptoLastError = describeJsError(e, 'harmony_webcrypto_sign_failed')
    throw e
  }
}

function androidBase64Encode(bytes) {
  const Base64 = plus.android.importClass('android.util.Base64')
  return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

function androidInvoke(target, method, ...args) {
  if (target && typeof target[method] === 'function') {
    return target[method](...args)
  }
  return plus.android.invoke(target, method, ...args)
}

function androidUtf8Bytes(text) {
  const StringClass = plus.android.importClass('java.lang.String')
  return androidInvoke(new StringClass(String(text)), 'getBytes', 'UTF-8')
}

function getAndroidKeyStore() {
  const KeyStore = plus.android.importClass('java.security.KeyStore')
  const keyStore = KeyStore.getInstance('AndroidKeyStore')
  keyStore.load(null)
  return keyStore
}

function hasAndroidKeyPair() {
  const keyStore = getAndroidKeyStore()
  return !!androidInvoke(keyStore, 'containsAlias', KEY_ALIAS)
}

function generateAndroidKeyPair() {
  const KeyPairGenerator = plus.android.importClass('java.security.KeyPairGenerator')
  const KeyProperties = plus.android.importClass('android.security.keystore.KeyProperties')
  const KeyGenParameterSpecBuilder = plus.android.importClass('android.security.keystore.KeyGenParameterSpec$Builder')
  const ECGenParameterSpec = plus.android.importClass('java.security.spec.ECGenParameterSpec')

  const purposes = KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY
  const builder = new KeyGenParameterSpecBuilder(KEY_ALIAS, purposes)
  builder.setDigests([KeyProperties.DIGEST_SHA256])
  builder.setAlgorithmParameterSpec(new ECGenParameterSpec('secp256r1'))
  builder.setUserAuthenticationRequired(false)

  const generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, 'AndroidKeyStore')
  generator.initialize(builder.build())
  generator.generateKeyPair()
}

function getAndroidPublicKey() {
  if (!hasAndroidKeyPair()) {
    generateAndroidKeyPair()
  }
  const keyStore = getAndroidKeyStore()
  const certificate = androidInvoke(keyStore, 'getCertificate', KEY_ALIAS)
  if (!certificate) {
    throw new Error('TRUSTED_DEVICE_CERT_MISSING')
  }
  const publicKey = androidInvoke(certificate, 'getPublicKey')
  const encoded = androidInvoke(publicKey, 'getEncoded')
  return androidBase64Encode(encoded)
}

function signAndroidChallenge(challenge) {
  if (!hasAndroidKeyPair()) {
    generateAndroidKeyPair()
  }
  const keyStore = getAndroidKeyStore()
  const privateKey = androidInvoke(keyStore, 'getKey', KEY_ALIAS, null)
  if (!privateKey) {
    throw new Error('TRUSTED_DEVICE_PRIVATE_KEY_MISSING')
  }
  const Signature = plus.android.importClass('java.security.Signature')
  const signer = Signature.getInstance('SHA256withECDSA')
  signer.initSign(privateKey)
  signer.update(androidUtf8Bytes(challenge))
  return androidBase64Encode(androidInvoke(signer, 'sign'))
}

function hasIOSKeyPairSupport() {
  // #ifdef APP-PLUS
  try {
    return isIosApp() && isIOSTrustedDeviceSupported()
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function hasHarmonyKeyPairSupport() {
  // #ifdef APP-HARMONY
  try {
    return isHarmonyApp() && isHarmonyTrustedDeviceSupported()
  } catch (e) {
    return false
  }
  // #endif
  return false
}

function readIOSTrustedDeviceIdentifier() {
  // #ifdef APP-PLUS
  try {
    return isIosApp() ? (getIOSTrustedDeviceIdentifier() || '') : ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

function readHarmonyTrustedDeviceIdentifier() {
  // #ifdef APP-HARMONY
  try {
    return isHarmonyApp() ? (getHarmonyTrustedDeviceIdentifier() || '') : ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

function readIOSTrustedDeviceLastError() {
  // #ifdef APP-PLUS
  try {
    return isIosApp() ? (getIOSTrustedDeviceLastError() || '') : ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

function readHarmonyTrustedDeviceLastError() {
  // #ifdef APP-HARMONY
  try {
    return isHarmonyApp() ? (getHarmonyTrustedDeviceLastError() || '') : ''
  } catch (e) {
    return ''
  }
  // #endif
  return ''
}

export function isTrustedDeviceCryptoSupported() {
  return isAndroidApp() || hasIOSKeyPairSupport() || hasIOSWebCryptoSupport() || hasHarmonyKeyPairSupport() || hasHarmonyWebCryptoSupport()
}

export function getTrustedDeviceNativeIdentifier() {
  return readIOSTrustedDeviceIdentifier() || readHarmonyTrustedDeviceIdentifier() || readIOSWebCryptoDeviceIdentifier() || readHarmonyWebCryptoDeviceIdentifier()
}

export function getTrustedDeviceLastError() {
  return readIOSTrustedDeviceLastError() || readHarmonyTrustedDeviceLastError() || iosNativeLastError || iosWebCryptoLastError || harmonyNativeLastError || harmonyWebCryptoLastError
}

export function getTrustedDeviceDiagnostics() {
  let info = {}
  try {
    info = uni.getSystemInfoSync() || {}
  } catch (e) {}
  const platform = info.platform || ''
  const appPlus = typeof plus !== 'undefined'
  const ios = isIosApp()
  const harmony = isHarmonyApp()
  let iosNativeSupported = false
  let iosNativeModuleLoaded = false
  let iosNativeMethods = ''
  let harmonyNativeSupported = false
  let iosWebCryptoSupported = false
  let harmonyWebCryptoSupported = false
  let iosLastError = ''
  let harmonyLastError = ''
  // #ifdef APP-PLUS
  if (ios) {
    const iosNativeModule = getIOSTrustedDeviceModule()
    iosNativeModuleLoaded = !!iosNativeModule
    if (iosNativeModule) {
      iosNativeMethods = ['isSupported', 'ensureKeyPair', 'getPublicKey', 'sign', 'getDeviceIdentifier']
        .filter(method => typeof iosNativeModule[method] === 'function')
        .join(',')
    }
    try {
      iosNativeSupported = isIOSTrustedDeviceSupported()
    } catch (e) {
      iosNativeSupported = false
      iosLastError = e?.message || String(e)
    }
    iosWebCryptoSupported = hasIOSWebCryptoSupport()
    iosLastError = iosLastError || readIOSTrustedDeviceLastError()
  }
  // #endif
  if (harmony) {
    harmonyNativeSupported = hasHarmonyKeyPairSupport()
    harmonyWebCryptoSupported = hasHarmonyWebCryptoSupport()
    harmonyLastError = readHarmonyTrustedDeviceLastError() || harmonyNativeLastError || harmonyWebCryptoLastError
  }
  iosLastError = iosLastError || iosWebCryptoLastError
  return {
    platform,
    appPlus,
    android: isAndroidApp(),
    ios,
    harmony,
    iosSupported: iosNativeSupported || iosWebCryptoSupported,
    iosNativeSupported,
    iosNativeModuleLoaded,
    iosNativeMethods,
    iosWebCryptoSupported,
    harmonySupported: harmonyNativeSupported || harmonyWebCryptoSupported,
    harmonyNativeSupported,
    harmonyWebCryptoSupported,
    iosCryptoMode: iosNativeSupported ? 'native' : (iosWebCryptoSupported ? 'webcrypto' : ''),
    harmonyCryptoMode: harmonyNativeSupported ? 'native' : (harmonyWebCryptoSupported ? 'webcrypto' : ''),
    supported: isAndroidApp() || (ios && (iosNativeSupported || iosWebCryptoSupported)) || (harmony && (harmonyNativeSupported || harmonyWebCryptoSupported)),
    iosDeviceIdentifier: readIOSTrustedDeviceIdentifier() ? 'present' : '',
    harmonyDeviceIdentifier: readHarmonyTrustedDeviceIdentifier() ? 'present' : '',
    iosFallbackDeviceIdentifier: readIOSWebCryptoDeviceIdentifier() ? 'present' : '',
    harmonyFallbackDeviceIdentifier: readHarmonyWebCryptoDeviceIdentifier() ? 'present' : '',
    iosLastError,
    harmonyLastError
  }
}

export async function ensureTrustedDeviceKeyPair() {
  if (!isTrustedDeviceCryptoSupported()) {
    throw new Error('TRUSTED_DEVICE_CRYPTO_UNSUPPORTED')
  }
  if (isIosApp()) {
    if (hasIOSKeyPairSupport()) {
      try {
        const ok = ensureIOSTrustedDeviceKeyPair()
        if (ok) {
          return true
        }
      } catch (e) {
        iosWebCryptoLastError = describeJsError(e, 'ios_native_keypair_failed')
      }
    }
    if (hasIOSWebCryptoSupport()) {
      return ensureIOSWebCryptoKeyPair()
    }
    throw new Error('TRUSTED_DEVICE_IOS_KEYPAIR_FAILED')
  }
  if (isHarmonyApp()) {
    if (hasHarmonyKeyPairSupport()) {
      try {
        const ok = ensureHarmonyTrustedDeviceKeyPair()
        if (ok) {
          return true
        }
      } catch (e) {
        harmonyNativeLastError = describeJsError(e, 'harmony_native_keypair_failed')
      }
    }
    if (hasHarmonyWebCryptoSupport()) {
      return ensureHarmonyWebCryptoKeyPair()
    }
    throw new Error('TRUSTED_DEVICE_HARMONY_KEYPAIR_FAILED')
  }
  if (!hasAndroidKeyPair()) {
    generateAndroidKeyPair()
  }
  return true
}

export async function getTrustedDevicePublicKey() {
  if (!isTrustedDeviceCryptoSupported()) {
    throw new Error('TRUSTED_DEVICE_CRYPTO_UNSUPPORTED')
  }
  if (isIosApp()) {
    if (hasIOSKeyPairSupport()) {
      try {
        const publicKey = getIOSTrustedDevicePublicKey()
        if (publicKey) {
          return publicKey
        }
      } catch (e) {
        iosWebCryptoLastError = describeJsError(e, 'ios_native_public_key_failed')
      }
    }
    if (hasIOSWebCryptoSupport()) {
      return getIOSWebCryptoPublicKey()
    }
    throw new Error('TRUSTED_DEVICE_IOS_PUBLIC_KEY_MISSING')
  }
  if (isHarmonyApp()) {
    if (hasHarmonyKeyPairSupport()) {
      try {
        const publicKey = getHarmonyTrustedDevicePublicKey()
        if (publicKey) {
          return publicKey
        }
      } catch (e) {
        harmonyNativeLastError = describeJsError(e, 'harmony_native_public_key_failed')
      }
    }
    if (hasHarmonyWebCryptoSupport()) {
      return getHarmonyWebCryptoPublicKey()
    }
    throw new Error('TRUSTED_DEVICE_HARMONY_PUBLIC_KEY_MISSING')
  }
  return getAndroidPublicKey()
}

export async function signTrustedDeviceChallenge(challenge) {
  if (!isTrustedDeviceCryptoSupported()) {
    throw new Error('TRUSTED_DEVICE_CRYPTO_UNSUPPORTED')
  }
  if (isIosApp()) {
    if (hasIOSKeyPairSupport()) {
      try {
        const signature = signIOSTrustedDeviceChallenge(String(challenge))
        if (signature) {
          return signature
        }
      } catch (e) {
        iosWebCryptoLastError = describeJsError(e, 'ios_native_sign_failed')
      }
    }
    if (hasIOSWebCryptoSupport()) {
      return signIOSWebCryptoChallenge(challenge)
    }
    throw new Error('TRUSTED_DEVICE_IOS_SIGNATURE_FAILED')
  }
  if (isHarmonyApp()) {
    if (hasHarmonyKeyPairSupport()) {
      try {
        const signature = signHarmonyTrustedDeviceChallenge(String(challenge))
        if (signature) {
          return signature
        }
      } catch (e) {
        harmonyNativeLastError = describeJsError(e, 'harmony_native_sign_failed')
      }
    }
    if (hasHarmonyWebCryptoSupport()) {
      return signHarmonyWebCryptoChallenge(challenge)
    }
    throw new Error('TRUSTED_DEVICE_HARMONY_SIGNATURE_FAILED')
  }
  return signAndroidChallenge(challenge)
}

export function getTrustedDeviceKeyAlgorithm() {
  return 'EC'
}
