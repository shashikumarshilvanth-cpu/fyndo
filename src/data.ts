export type ReportKind = 'lost' | 'found'
export type ReportStatus = 'open' | 'recovered' | 'hidden'

export interface ItemReport {
  id: string
  kind: ReportKind
  title: string
  category: string
  location: string
  city?: string
  date: string
  time?: string
  description: string
  image: string
  status: ReportStatus
  reporter: string
  identifying?: string
  itemStatus?: string
  color?: string
  brand?: string
  landmark?: string
  characteristics?: string
}

// Report content is user-owned and must come from the authenticated API or account-local drafts.
export const starterReports: ItemReport[] = []

export const categories = ['All categories', 'Accessories', 'Bags & luggage', 'Electronics', 'Jewellery', 'Keys', 'Personal items', 'Wallets & cards', 'Clothing']
export const locations = ['All locations', 'Nanak Jhira Road', 'Gandhi Gunj Market', 'Bidar Bus Stand', 'Karnataka College gate', 'Nehru Stadium', 'Old City, near Papnash', 'Udgir Road', 'Shivaji Chowk', 'Basaveshwar Circle']

export const formatDate = (value: string) => new Date(`${value}T12:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })
