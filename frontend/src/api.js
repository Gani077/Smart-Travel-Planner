import axios from 'axios'

export const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || import.meta.env.VITE_API_URL || '/api', timeout: 90000 })

export function setToken(token) {
  if (token) api.defaults.headers.common.Authorization = 'Bearer ' + token
  else delete api.defaults.headers.common.Authorization
}

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (
      error.response?.status === 401 &&
      error.config.headers.Authorization === api.defaults.headers.common.Authorization &&
      error.config.headers.Authorization
    )
      window.dispatchEvent(new Event('expired'))
    const data = error.response?.data
    const fields = Object.entries(data?.fields || {}).map(([name, issue]) => name + ' – ' + issue)
    return Promise.reject(
      new Error(fields.join('. ') || data?.message || 'Could not reach Spring Boot. Check the connection and retry.'),
    )
  },
)
