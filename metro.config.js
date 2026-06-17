const {getDefaultConfig, mergeConfig} = require('@react-native/metro-config');
const path = require('path');

const projectRoot = __dirname;
const localLibPath = path.resolve(projectRoot, '../../rtn-supernote-plugin-core');

// **新增**：创建一个黑名单，明确阻止 Metro 加载库中的 React 和 React Native
// 注意：这里的路径分隔符需要为正则表达式进行转义
const blockList = [
  new RegExp(
    `${path.resolve(localLibPath, 'node_modules', 'react').replace(/\\/g, '\\\\')}.*`,
  ),
  new RegExp(
    `${path.resolve(localLibPath, 'node_modules', 'react-native').replace(/\\/g, '\\\\')}.*`,
  ),
];

const config = {
  watchFolders: [
    localLibPath,
  ],

  resolver: {
    // **新增**：应用我们的黑名单
    blockList: blockList,
    
    // 保留：extraNodeModules 仍然是核心机制，它为正确的模块创建别名
    extraNodeModules: {
      'react': path.resolve(projectRoot, 'node_modules/react'),
      'react-native': path.resolve(projectRoot, 'node_modules/react-native'),
    },

    // 保留：明确指定只在主项目的 node_modules 中寻找模块
    nodeModulesPaths: [path.resolve(projectRoot, 'node_modules')],
  },
};

module.exports = mergeConfig(getDefaultConfig(projectRoot), config);
