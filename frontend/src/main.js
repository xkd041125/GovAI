import { createApp } from 'vue';
import { createPinia } from 'pinia';
import ElementPlus from 'element-plus';
import 'element-plus/dist/index.css';
import zhCn from 'element-plus/dist/locale/zh-cn.mjs';
import * as ElementPlusIconsVue from '@element-plus/icons-vue';
import App from './App.vue';
import router from './router';
import './styles/variables.css';

const app = createApp(App);

// 全局错误处理 —— 捕获渲染错误防止页面空白
app.config.errorHandler = (err, instance, info) => {
  console.error('[GovAI Error]', err, info);
  // 在页面上显示错误信息
  const el = document.createElement('div');
  el.style.cssText = 'padding:20px;margin:20px;background:#fff3f3;border:1px solid #dc3545;border-radius:8px;color:#b42318;font-size:14px;';
  el.innerHTML = `<strong>页面渲染错误</strong><br><small>${err.message || err}</small><br><small style="color:#999">请刷新页面重试</small>`;
  if (instance?.$el) {
    instance.$el.innerHTML = '';
    instance.$el.appendChild(el);
  }
};

app.use(createPinia());
app.use(router);
app.use(ElementPlus, { locale: zhCn });
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component);
}
app.mount('#app');
