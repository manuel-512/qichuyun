import { isHarmonyTestMode } from '../runtime.js'
import { featureSupported, featureUnsupported } from '../result.js'

class HarmonyTrustedDeviceProvider {
  getDeviceId() {
    if (isHarmonyTestMode()) {
      return Promise.resolve(featureSupported({
        deviceId: 'mock-harmony-device',
        provider: 'mock-trusted-device'
      }))
    }
    return Promise.reject(featureUnsupported(
      'trustedDevice.deviceId',
      '鸿蒙可信设备标识 provider 尚未接入'
    ))
  }

  generateKeyPair() {
    if (isHarmonyTestMode()) {
      return Promise.resolve(featureSupported({
        publicKey: 'mock-harmony-public-key',
        provider: 'mock-trusted-device'
      }))
    }
    return Promise.reject(featureUnsupported(
      'trustedDevice.generateKeyPair',
      '鸿蒙可信设备密钥 provider 尚未接入'
    ))
  }

  signNonce(nonce) {
    if (isHarmonyTestMode()) {
      return Promise.resolve(featureSupported({
        nonce,
        signature: `mock-signature:${nonce || ''}`,
        provider: 'mock-trusted-device'
      }))
    }
    return Promise.reject(featureUnsupported(
      'trustedDevice.signNonce',
      '鸿蒙可信设备签名 provider 尚未接入'
    ))
  }
}

export default new HarmonyTrustedDeviceProvider()
