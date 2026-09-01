import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'

import 'bootstrap/dist/css/bootstrap.min.css'
import 'element-plus/dist/index.css'
import './styles/theme.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'

const app = createApp(App)
app.use(createPinia())
app.use(router)
// register Element Plus components
import ElementPlus from 'element-plus'
app.use(ElementPlus)
app.mount('#app')
