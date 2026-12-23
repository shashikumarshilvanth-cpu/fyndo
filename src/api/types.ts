import type { ItemReport, ReportKind, ReportStatus } from '../data'

export interface UserProfile {
  id: string
  name: string
  email: string
  phone: string | null
  role: 'USER' | 'ADMIN'
  city: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresIn: number
  user: UserProfile
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface SearchReportsParams {
  q?: string
  kind?: ReportKind | 'all'
  category?: string
  location?: string
  city?: string
  from?: string
  to?: string
  status?: ReportStatus
  includeRecovered?: boolean
  page?: number
  size?: number
  sort?: 'date' | 'createdAt' | 'title'
  direction?: 'ASC' | 'DESC'
}

export interface ReportPayload {
  title: string
  category: string
  description: string
  location: string
  city?: string
  date: string
  time?: string
  image: string
  identifying?: string
  itemStatus?: string
}

export interface UploadResponse {
  url: string
  fileName: string
  size: number
}

export interface CategoryOption { id: number; name: string; slug: string }
export interface CityOption { id: number; name: string; state: string; country: string; slug: string }
export interface LocationOption { id: number; name: string; cityId: number; city: string }

export type ApiItem = ItemReport & { city?: string }
