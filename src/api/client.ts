import axios, { AxiosError } from 'axios'

export const tokenKey = 'fyndo-access-token'
const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'

export const api = axios.create({ baseURL, timeout: 12000, headers: { Accept: 'application/json' } })
export const apiOrigin = new URL(baseURL, window.location.origin).origin

api.interceptors.request.use(config => {
  const token = localStorage.getItem(tokenKey)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(response => response, (error: AxiosError<{ message?: string }>) => {
  if (error.response?.status === 401 && localStorage.getItem(tokenKey)) {
    localStorage.removeItem(tokenKey)
    window.dispatchEvent(new Event('fyndo-auth-expired'))
  }
  return Promise.reject(error)
})

export function errorMessage(error: unknown, fallback = 'Something went wrong. Please try again.') {
  if (axios.isAxiosError<{ message?: string; fieldErrors?: Record<string, string> }>(error)) {
    if (error.response?.data?.message) return error.response.data.message
    const fieldMessage = Object.values(error.response?.data?.fieldErrors || {})[0]
    if (fieldMessage) return fieldMessage
    if (error.response?.status === 401) return 'Your session expired. Please sign in again, then share your report.'
    if (error.response?.status === 403) return 'Your account is not allowed to do that. Please sign in again.'
    if (error.code === 'ECONNABORTED') return 'The server took too long to respond.'
    if (!error.response && error.code === 'ERR_NETWORK') return 'Could not reach the Fyndo API. Open the app at http://localhost:5173 and check that the backend is running.'
    return fallback
  }
  return error instanceof Error ? error.message : fallback
}
