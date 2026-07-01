import { AbilityConstant, Want } from '@kit.AbilityKit'
import { UniEntryAbility } from '@dcloudio/uni-app-runtime'
import { initUniModules } from '../uni_modules/index.generated'
import window from '@ohos.window'

initUniModules()

const UNI_APPID = '__UNI__7A8E33D'

export default class EntryAbility extends UniEntryAbility {
  constructor() {
    super(UNI_APPID)
  }

  onCreate(want: Want, launchParam: AbilityConstant.LaunchParam): void {
    super.onCreate(want, launchParam)
  }

  onNewWant(want: Want, launchParam: AbilityConstant.LaunchParam): void {
    super.onNewWant(want, launchParam)
  }

  onWindowStageCreate(windowStage: window.WindowStage) {
    super.onWindowStageCreate(windowStage)
  }
}
