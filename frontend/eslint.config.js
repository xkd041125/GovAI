import pluginVue from 'eslint-plugin-vue';

export default [
  // Vue 推荐规则
  ...pluginVue.configs['flat/recommended'],

  {
    rules: {
      // 允许 App.vue 等单字组件名
      'vue/multi-word-component-names': 'off',

      // Props 默认值建议（警告提示）
      'vue/require-default-prop': 'warn',

      // 禁止 v-html（防止 XSS）
      'vue/no-v-html': 'error',

      // 模板中 v-for key 必需
      'vue/require-v-for-key': 'error',

      // 无未使用的变量（警告）
      'no-unused-vars': ['warn', { argsIgnorePattern: '^_' }],

      // console.log 提示
      'no-console': ['warn', { allow: ['warn', 'error'] }],
    },
  },

  // 忽略文件
  {
    ignores: [
      'dist/**',
      'node_modules/**',
      '*.config.js',
    ],
  },
];
