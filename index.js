/**
 * @format
 */

import { AppRegistry, Image } from 'react-native';
import App from './App';
import { name as appName } from './app.json';

import { PluginManager } from 'sn-plugin-lib';
import { collapseElement,expandElement } from './src/index';

AppRegistry.registerComponent(appName, () => App);

PluginManager.init();

PluginManager.registerButton(1, ['NOTE', 'DOC'], {
  id: 100,
  name: 'Collapse Expand',
  icon: Image.resolveAssetSource(
    require('./assets/icon.png'),
  ).uri,
  showType: 1,
});

PluginManager.registerButton(2, ['NOTE', 'DOC'], {
  id: 200,
  name: 'Collapse',
  icon: Image.resolveAssetSource(
    require('./assets/icon.png'),
  ).uri,
  editDataTypes: [0, 1, 2, 3, 4],
  showType: 0,
});

PluginManager.registerButton(3, ['NOTE', 'DOC'], {
  id: 300,
  name: 'Selection Button',
  icon: Image.resolveAssetSource(
    require('./assets/icon.png'),
  ).uri,
  showType: 1,
});

PluginManager.registerButtonListener({
  onButtonPress: event => {
    console.log("buttonListener event:", event);

    if(event.id === 200) {
      collapseElement();

    }
  }
});


PluginManager.registerMotionListener(1, {
  onMsg : m=>{
    const a = m?.action;
    console.log("motionListener event:", m);
    if(m?.toolType ===2) {
      return
    }
    if(a === 1) {
      expandElement();
    }
  }
});
