import { createSSRApp } from 'vue';
import { createPinia } from 'pinia';
import App from './App.vue';

export function createApp() {
  const app = createSSRApp(App);
  
  // 初始化全局状态管理 Pinia
  const pinia = createPinia();
  app.use(pinia);
  
  return {
    app,
    Pinia: pinia
  };
}
