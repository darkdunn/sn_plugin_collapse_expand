
import { Platform, TurboModuleRegistry } from 'react-native';
import type { TurboModule } from 'react-native';

const MODULE_NAME = 'CollapseExpandModule';

interface CollapseExpandTurboModuleSpec extends TurboModule {
  collapseElement(): Promise<void>;
  expandElement(): Promise<void>;
}

const nativeCollapseExpandModule =
  Platform.OS === 'android'
    ? TurboModuleRegistry.get<CollapseExpandTurboModuleSpec>(MODULE_NAME)
    : null;

/**
 * 通过 TurboModule 调用 Android 侧的折叠接口骨架。
 */
export async function collapseElement() {
  console.log('[CollapseExpandModule] collapseElement called');

  if (!nativeCollapseExpandModule) {
    console.log('[CollapseExpandModule] native module is not available');
    return;
  }

    nativeCollapseExpandModule.collapseElement();
}

export async function expandElement() {
  console.log('[CollapseExpandModule] expandElement called');

  if (!nativeCollapseExpandModule) {
    console.log('[CollapseExpandModule] native module is not available');
    return;
  }

  nativeCollapseExpandModule.expandElement();
}
