import { api, apiOrigin } from './client'
import type { AuthResponse, CategoryOption, CityOption, LocationOption, PageResponse, ReportPayload, SearchReportsParams, UploadResponse, UserProfile } from './types'
import type { ItemReport, ReportKind, ReportStatus } from '../data'

export const authApi = {
  async register(name: string, email: string, password: string) {
    return (await api.post<AuthResponse>('/auth/register', { name, email, password })).data
  },
  async login(email: string, password: string) {
    return (await api.post<AuthResponse>('/auth/login', { email, password })).data
  },
  async me() { return (await api.get<UserProfile>('/users/me')).data },
  async updateProfile(profile: { name: string; email: string; phone?: string }) {
    return (await api.patch<UserProfile>('/users/me', profile)).data
  },
}

export const reportApi = {
  async search(params: SearchReportsParams = {}) {
    return (await api.get<PageResponse<ItemReport>>('/reports', { params })).data
  },
  async get(id: string) { return (await api.get<ItemReport>(`/reports/${id}`)).data },
  async my(kind: ReportKind) {
    return (await api.get<PageResponse<ItemReport>>(`/${kind}-items/mine`, { params: { size: 100, sort: 'date', direction: 'DESC' } })).data
  },
  async upload(imageDataUrl: string, fileName = 'item-photo.jpg') {
    const response = await fetch(imageDataUrl)
    const blob = await response.blob()
    const form = new FormData()
    form.append('file', new File([blob], fileName, { type: blob.type || 'image/jpeg' }))
    return (await api.post<UploadResponse>('/uploads', form, { headers: { 'Content-Type': 'multipart/form-data' } })).data
  },
  async create(kind: ReportKind, report: ReportPayload) {
    return (await api.post<ItemReport>(`/${kind}-items`, report)).data
  },
  async update(kind: ReportKind, id: string, report: ReportPayload) {
    return (await api.put<ItemReport>(`/${kind}-items/${id}`, report)).data
  },
  async setStatus(kind: ReportKind, id: string, status: ReportStatus) {
    return (await api.patch<ItemReport>(`/${kind}-items/${id}/status`, { status: status.toUpperCase() })).data
  },
  async remove(kind: ReportKind, id: string) {
    await api.delete(`/${kind}-items/${id}`)
  },
  async hideAsAdmin(id: string) {
    return (await api.patch<ItemReport>(`/admin/reports/${id}/status`, { status: 'HIDDEN' })).data
  },
  async setStatusAsAdmin(id: string, status: 'open' | 'recovered' | 'hidden') {
    return (await api.patch<ItemReport>(`/admin/reports/${id}/status`, { status: status.toUpperCase() })).data
  },
  async adminList(page = 0) {
    return (await api.get<PageResponse<ItemReport>>('/admin/reports', { params: { page, size: 50, includeHidden: true, sort: 'createdAt', direction: 'DESC' } })).data
  },
}

export const catalogApi = {
  async categories() { return (await api.get<CategoryOption[]>('/catalog/categories')).data },
  async cities() { return (await api.get<CityOption[]>('/catalog/cities')).data },
  async locations(cityId?: number) { return (await api.get<LocationOption[]>('/catalog/locations', { params: cityId ? { cityId } : undefined })).data },
}

export const imageUrl = (path: string) => path.startsWith('/') ? `${apiOrigin}${path}` : path
