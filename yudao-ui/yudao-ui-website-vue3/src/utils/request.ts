import axios from 'axios'

const instance = axios.create({
  // use relative path so Vite dev proxy can forward to backend
  baseURL: '/app-api',
  timeout: 20000
})

instance.interceptors.request.use((config) => {
  // future: attach auth token if available
  const token = localStorage.getItem('WEBSITE_TOKEN')
  if (token) {
    config.headers = config.headers || {}
    config.headers['Authorization'] = `Bearer ${token}`
  }
  // multi-tenant: inject tenant-id header for backend resolution (dev default to '1')
  const tenantId = localStorage.getItem('WEBSITE_TENANT_ID') || '1'
  config.headers = config.headers || {}
  if (!config.headers['tenant-id']) {
    config.headers['tenant-id'] = tenantId
  }
  return config
})

instance.interceptors.response.use(
  (res) => res,
  (error) => {
    // basic error passthrough; enhance later
    return Promise.reject(error)
  }
)

export default instance
