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
  image?: string
  identifying?: string
  itemStatus?: string
  color?: string
  brand?: string
  landmark?: string
  characteristics?: string
  latitude?: number
  longitude?: number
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

export interface MatchResponse {
  id: string
  confidenceScore: number
  reasons: string[]
  category: string
  approximateLocation: string
  approximateDate: string
  status: 'POSSIBLE_MATCH' | 'CLAIM_SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'COMPLETED'
  lostReport: ItemReport
  createdAt: string
}

export interface MatchPageResponse {
  content: MatchResponse[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface NotificationItem {
  id: string
  type: 'REPORT_CREATED' | 'MATCH_FOUND' | 'ITEM_STATUS_CHANGED' | 'CLAIM_SUBMITTED' | 'CLAIM_APPROVED' | 'CLAIM_REJECTED' | 'CLAIM_COMPLETED'
  title: string
  message: string
  targetPath: string | null
  read: boolean
  createdAt: string
}

export interface NotificationFeed {
  content: NotificationItem[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  unreadCount: number
}

export type ClaimStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED' | 'COMPLETED'
export interface ClaimResponse {
  id: string
  matchId: string
  lostItemTitle: string
  category: string
  approximateLocation: string
  approximateDate: string
  matchScore: number
  claimantName: string | null
  uniqueMark: string | null
  itemContents: string | null
  additionalInformation: string | null
  status: ClaimStatus
  reviewNote: string | null
  createdAt: string
}
export interface RecoveryDetailsResponse {
  claimId: string
  foundItem: ItemReport
  finderName: string
  finderPhone: string | null
  ownerName: string
}
export interface ClaimMessage {
  id: string
  senderId: string
  senderName: string
  body: string
  createdAt: string
}
