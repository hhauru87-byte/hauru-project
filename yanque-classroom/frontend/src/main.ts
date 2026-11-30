import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './styles/main.css'
import './styles/system.css'
import './styles/roomy.css'
import './styles/campus.css'
import './styles/course.css'
import './styles/class.css'
import './styles/homework.css'

createApp(App).use(router).mount('#app')
