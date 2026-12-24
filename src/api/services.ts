import { api, apiOrigin } from './client'
import type { AuthResponse, CategoryOption, ClaimMessage, ClaimResponse, CityOption, LocationOption, MatchPageResponse, NotificationFeed, NotificationItem, PageResponse, RecoveryDetailsResponse, ReportPayload, SearchReportsParams, UploadResponse, UserProfile } from './types'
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
  async getFound(id: string) { return (await api.get<ItemReport>(`/found-items/${id}`)).data },
  async my(kind: ReportKind) {
    return (await api.get<PageResponse<ItemReport>>(`/${kind}-items/mine`, { params: { size: 100, sort: 'date', direction: 'DESC' } })).data
  },
  async upload(imageDataUrl: string, fileName = 'item-photo.jpg') {
    const response = await fetch(imageDataUrl)
    const blob = await response.blob()
    const form = new FormData()
    form.append('file', new File([blob], fileName, { type: blob.type || 'image/jpeg' }))
    // Let the browser attach the multipart boundary. Setting this header manually can omit it.
    return (await api.post<UploadResponse>('/uploads', form)).data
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

export const matchingApi = {
  async list(page = 0, size = 20) {
    return (await api.get<MatchPageResponse>('/matches', { params: { page, size } })).data
  },
  async dismiss(matchId: string) {
    await api.delete(`/matches/${matchId}`)
  },
}

export const claimsApi = {
  async mine(page = 0, size = 50) {
    return (await api.get<ClaimResponse[]>('/claims/mine', { params: { page, size } })).data
  },
  async incoming(page = 0, size = 50) {
    return (await api.get<ClaimResponse[]>('/claims/incoming', { params: { page, size } })).data
  },
  async submit(matchId: string, input: { uniqueMark: string; itemContents?: string; additionalInformation?: string }) {
    return (await api.post<ClaimResponse>(`/matches/${matchId}/claims`, input)).data
  },
  async decide(claimId: string, decision: 'APPROVE' | 'REJECT', note?: string) {
    return (await api.patch<ClaimResponse>(`/claims/${claimId}/decision`, { decision, note })).data
  },
  async recoveryDetails(claimId: string) {
    return (await api.get<RecoveryDetailsResponse>(`/claims/${claimId}/recovery-details`)).data
  },
  async complete(claimId: string) {
    return (await api.patch<ClaimResponse>(`/claims/${claimId}/complete`)).data
  },
  async messages(claimId: string) {
    return (await api.get<ClaimMessage[]>(`/claims/${claimId}/messages`)).data
  },
  async sendMessage(claimId: string, body: string) {
    return (await api.post<ClaimMessage>(`/claims/${claimId}/messages`, { body })).data
  },
}

export const notificationApi = {
  async list(page = 0, size = 10) {
    return (await api.get<NotificationFeed>('/notifications', { params: { page, size } })).data
  },
  async markRead(id: string) {
    return (await api.patch<NotificationItem>(`/notifications/${id}/read`)).data
  },
  async markAllRead() {
    await api.patch('/notifications/read-all')
  },
}

export const imageUrl = (path: string) => path.startsWith('/') ? `${apiOrigin}${path}` : path
