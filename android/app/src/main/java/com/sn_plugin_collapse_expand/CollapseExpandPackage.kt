package com.sn_plugin_collapse_expand

import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider

class CollapseExpandPackage : BaseReactPackage() {

  override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? {
    return if (name == CollapseExpandModule.NAME) {
      CollapseExpandModule(reactContext)
    } else {
      null
    }
  }

  /**
   * 提供 TurboModule 注册信息，供 React Native 在 Android 端发现该模块。
   */
  override fun getReactModuleInfoProvider(): ReactModuleInfoProvider {
    val moduleInfoMap =
        mapOf(
            CollapseExpandModule.NAME to
                ReactModuleInfo(
                    CollapseExpandModule.NAME,
                    CollapseExpandModule::class.java.name,
                    false,
                    false,
                    false,
                    ReactModuleInfo.classIsTurboModule(CollapseExpandModule::class.java),
                ),
        )

    return ReactModuleInfoProvider { moduleInfoMap }
  }
}
