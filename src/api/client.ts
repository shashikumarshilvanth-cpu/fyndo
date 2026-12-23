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
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || (error.code === 'ECONNABORTED' ? 'The server took too long to respond.' : fallback)
  }
  return error instanceof Error ? error.message : fallback
}
