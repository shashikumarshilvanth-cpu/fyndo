import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { categories as defaultCategories, locations as defaultLocations, starterReports, type Claim, type ItemReport, type ReportStatus } from './data'
import { authApi, catalogApi, reportApi } from './api/services'
import { tokenKey } from './api/client'
import type { PageResponse, SearchReportsParams } from './api/types'

export type DataSource = 'loading' | 'api' | 'demo' | 'offline'

interface StoreValue {
  reports: ItemReport[]
  categoryOptions: string[]
  locationOptions: string[]
  cityOptions: string[]
  claims: Claim[]
  user: string | null
  userEmail: string
  userPhone: string
  role: 'USER' | 'ADMIN'
  source: DataSource
  connectionError: string
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  registerAccount: (name: string, email: string, password: string) => Promise<void>
  updateProfile: (name: string, email: string, phone?: string) => Promise<void>
  signOut: () => void
  addReport: (report: Omit<ItemReport, 'id' | 'status' | 'reporter'>) => Promise<string>
  fetchReport: (id: string) => Promise<ItemReport | null>
  searchReports: (params: SearchReportsParams) => Promise<PageResponse<ItemReport>>
  markRecovered: (id: string) => Promise<void>
  addClaim: (reportId: string, name: string, note: string) => void
  resolveClaim: (id: string) => void
  removeReport: (id: string) => Promise<void>
}

const read = <T,>(key: string, fallback: T): T => {
  try { const value = localStorage.getItem(key); return value ? JSON.parse(value) as T : fallback } catch { return fallback }
}
const persist = <T,>(key: string, value: T) => { try { localStorage.setItem(key, JSON.stringify(value)) } catch { /* storage may be disabled */ } }
const demoFallbackEnabled = import.meta.env.VITE_USE_DEMO_DATA === 'true'
  || (!import.meta.env.PROD && import.meta.env.VITE_USE_DEMO_DATA !== 'false')
const StoreContext = createContext<StoreValue | null>(null)

function localSearch(reports: ItemReport[], params: SearchReportsParams): PageResponse<ItemReport> {
  const query = params.q?.trim().toLowerCase() || ''
  const results = reports.filter(item => (params.kind == null || params.kind === 'all' || item.kind === params.kind)
    && (params.category == null || item.category === params.category)
    && (params.location == null || item.location === params.location)
    && (params.from == null || item.date >= params.from)
    && (params.to == null || item.date <= params.to)
    && (!params.status || item.status === params.status)
    && (params.includeRecovered || item.status === 'open')
    && (!query || `${item.title} ${item.category} ${item.location} ${item.description}`.toLowerCase().includes(query)))
  const sorted = [...results].sort((a, b) => params.direction === 'ASC' ? a.date.localeCompare(b.date) : b.date.localeCompare(a.date))
  const size = Math.max(1, Math.min(params.size || 12, 100))
  const page = Math.max(0, params.page || 0)
  const content = sorted.slice(page * size, page * size + size)
  return { content, page, size, totalElements: sorted.length, totalPages: Math.ceil(sorted.length / size), first: page === 0, last: (page + 1) * size >= sorted.length }
}

export function AppProvider({ children }: { children: ReactNode }) {
  const [reports, setReports] = useState<ItemReport[]>([])
  const [categoryOptions, setCategoryOptions] = useState(defaultCategories)
  const [locationOptions, setLocationOptions] = useState(defaultLocations)
  const [cityOptions, setCityOptions] = useState(['Bidar'])
  const [claims, setClaims] = useState<Claim[]>(() => read('fyndo-claims', []))
  const [user, setUser] = useState<string | null>(null)
  const [userEmail, setUserEmail] = useState('')
  const [userPhone, setUserPhone] = useState('')
  const [role, setRole] = useState<'USER' | 'ADMIN'>('USER')
  const [source, setSource] = useState<DataSource>('loading')
  const [connectionError, setConnectionError] = useState('')

  useEffect(() => {
    let active = true
    const boot = async () => {
      const [reportResult, profileResult, catalogResult] = await Promise.allSettled([
        reportApi.search({ page: 0, size: 100, includeRecovered: true }),
        localStorage.getItem(tokenKey) ? authApi.me() : Promise.resolve(null),
        Promise.all([catalogApi.categories(), catalogApi.cities(), catalogApi.locations()]),
      ])
      if (!active) return
      if (reportResult.status === 'fulfilled') {
        setReports(reportResult.value.content)
        setSource('api')
        setConnectionError('')
      } else {
        setReports(demoFallbackEnabled ? read('fyndo-reports', starterReports) : [])
        setSource(demoFallbackEnabled ? 'demo' : 'offline')
        setConnectionError('Fyndo API is unavailable. Showing local demo data.')
      }
      if (catalogResult.status === 'fulfilled') {
        setCategoryOptions(['All categories', ...catalogResult.value[0].map(item => item.name)])
        setCityOptions(catalogResult.value[1].map(item => item.name))
        setLocationOptions(['All locations', ...catalogResult.value[2].map(item => item.name)])
      }
      if (profileResult.status === 'fulfilled' && profileResult.value) {
        setUser(profileResult.value.name)
        setUserEmail(profileResult.value.email)
        setUserPhone(profileResult.value.phone || '')
        setRole(profileResult.value.role)
      } else if (localStorage.getItem(tokenKey)) {
        localStorage.removeItem(tokenKey)
      }
    }
    void boot()
    const expired = () => { setUser(null); setUserEmail(''); setUserPhone(''); setRole('USER') }
    window.addEventListener('fyndo-auth-expired', expired)
    return () => { active = false; window.removeEventListener('fyndo-auth-expired', expired) }
  }, [])

  const login = async (email: string, password: string) => {
    if (source === 'demo') {
      const name = email.split('@')[0].replace(/[._-]/g, ' ').replace(/\b\w/g, letter => letter.toUpperCase()) || 'Neighbour'
      setUser(name); setUserEmail(email); setUserPhone(''); setRole('USER'); return
    }
    const result = await authApi.login(email, password)
    localStorage.setItem(tokenKey, result.accessToken)
    setUser(result.user.name); setUserEmail(result.user.email); setUserPhone(result.user.phone || ''); setRole(result.user.role)
  }

  const registerAccount = async (name: string, email: string, password: string) => {
    if (source === 'demo') { setUser(name); setUserEmail(email); setUserPhone(''); setRole('USER'); return }
    const result = await authApi.register(name, email, password)
    localStorage.setItem(tokenKey, result.accessToken)
    setUser(result.user.name); setUserEmail(result.user.email); setUserPhone(result.user.phone || ''); setRole(result.user.role)
  }

  const updateProfile = async (name: string, email: string, phone?: string) => {
    if (source === 'api') {
      const result = await authApi.updateProfile({ name, email, phone })
      setUser(result.name); setUserEmail(result.email); setUserPhone(result.phone || ''); setRole(result.role)
    } else {
      setUser(name); setUserEmail(email); setUserPhone(phone || '')
    }
  }

  const signOut = () => {
    localStorage.removeItem(tokenKey)
    setUser(null); setUserEmail(''); setUserPhone(''); setRole('USER')
  }

  const addReport = async (report: Omit<ItemReport, 'id' | 'status' | 'reporter'>) => {
    if (source === 'api') {
      const upload = await reportApi.upload(report.image)
      const created = await reportApi.create(report.kind, {
        title: report.title, category: report.category, description: report.description, location: report.location,
        city: report.city || 'Bidar', date: report.date, time: report.time, image: upload.url,
        identifying: report.identifying, itemStatus: report.itemStatus,
      })
      setReports(current => [created, ...current.filter(item => item.id !== created.id)])
      return created.id
    }
    if (source === 'offline') throw new Error('Connect to the Fyndo API before posting a report.')
    const created: ItemReport = { ...report, id: `demo-${Date.now()}`, status: 'open', reporter: user || 'You' }
    setReports(current => { const next = [created, ...current]; persist('fyndo-reports', next); return next })
    return created.id
  }

  const fetchReport = async (id: string) => {
    const found = reports.find(item => item.id === id)
    if (found) return found
    if (source !== 'api') return null
    try {
      const result = await reportApi.get(id)
      setReports(current => [result, ...current.filter(item => item.id !== result.id)])
      return result
    } catch { return null }
  }

  const searchReports = async (params: SearchReportsParams) => source === 'api'
    ? reportApi.search({ ...params, city: params.city || 'Bidar' })
    : localSearch(reports, params)

  const markRecovered = async (id: string) => {
    const report = reports.find(item => item.id === id)
    if (!report) return
    if (source === 'api') {
      const updated = await reportApi.setStatus(report.kind, id, 'recovered')
      setReports(current => current.map(item => item.id === id ? updated : item))
      return
    }
    setReports(current => { const next = current.map(item => item.id === id ? { ...item, status: 'recovered' as ReportStatus } : item); persist('fyndo-reports', next); return next })
  }

  const addClaim = (reportId: string, name: string, note: string) => {
    const claim: Claim = { id: `claim-${Date.now()}`, reportId, name, note, date: new Date().toISOString().slice(0, 10), status: 'pending' }
    setClaims(current => { const next = [claim, ...current]; persist('fyndo-claims', next); return next })
  }
  const resolveClaim = (id: string) => setClaims(current => { const next = current.map(claim => claim.id === id ? { ...claim, status: 'reviewed' as const } : claim); persist('fyndo-claims', next); return next })
  const removeReport = async (id: string) => {
    const report = reports.find(item => item.id === id)
    if (!report) return
    if (source === 'api') {
      if (role === 'ADMIN') await reportApi.hideAsAdmin(id)
      else await reportApi.remove(report.kind, id)
    }
    setReports(current => { const next = current.filter(item => item.id !== id); if (source !== 'api') persist('fyndo-reports', next); return next })
  }

  const value = useMemo<StoreValue>(() => ({ reports, categoryOptions, locationOptions, cityOptions, claims, user, userEmail, userPhone, role, source, connectionError, loading: source === 'loading',
    login, registerAccount, updateProfile, signOut, addReport, fetchReport, searchReports, markRecovered, addClaim, resolveClaim, removeReport,
  }), [reports, categoryOptions, locationOptions, cityOptions, claims, user, userEmail, userPhone, role, source, connectionError])

  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>
}

export function useApp() {
  const context = useContext(StoreContext)
  if (!context) throw new Error('useApp must be used inside AppProvider')
  return context
}
