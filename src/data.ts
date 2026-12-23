export type ReportKind = 'lost' | 'found'
export type ReportStatus = 'open' | 'recovered'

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
}

export interface Claim {
  id: string
  reportId: string
  name: string
  note: string
  date: string
  status: 'pending' | 'reviewed'
}

const photo = (id: string, w = 900) => `https://images.unsplash.com/${id}?auto=format&fit=crop&w=${w}&q=82`

export const starterReports: ItemReport[] = [
  { id: 'fb-101', kind: 'lost', title: 'Blue Jansport backpack', category: 'Bags & luggage', location: 'Nanak Jhira Road', date: '2026-12-21', description: 'Navy blue backpack with a small astronomy keychain. I may have left it near the temple entrance.', image: photo('photo-1553062407-98eeb64c6a62'), status: 'open', reporter: 'Aarav M.' },
  { id: 'fb-102', kind: 'found', title: 'Silver analog wristwatch', category: 'Accessories', location: 'Gandhi Gunj Market', date: '2026-12-22', description: 'Found on the pavement by the fruit stalls. A silver watch with a dark blue face.', image: photo('photo-1524592094714-0f0654e20314'), status: 'open', reporter: 'Meera K.' },
  { id: 'fb-103', kind: 'lost', title: 'Tan leather wallet', category: 'Wallets & cards', location: 'Bidar Bus Stand', date: '2026-12-19', description: 'Slim tan wallet with a few cards inside. It has a stitched initials tag on the inside.', image: photo('photo-1627123424574-724758594e93'), status: 'open', reporter: 'Rohan P.' },
  { id: 'fb-104', kind: 'found', title: 'Wireless earbuds case', category: 'Electronics', location: 'Karnataka College gate', date: '2026-12-21', description: 'White earbuds and case found beside the main gate. Please describe the case sticker to claim.', image: photo('photo-1606220945770-b5b6c2c55bf1'), status: 'open', reporter: 'Nisha S.' },
  { id: 'fb-105', kind: 'lost', title: 'Green water bottle', category: 'Personal items', location: 'Nehru Stadium', date: '2026-12-18', description: 'Matte green steel bottle with a tiny dent near the base, left in the stands after practice.', image: photo('photo-1602143407151-7111542de6e8'), status: 'open', reporter: 'Dev A.' },
  { id: 'fb-106', kind: 'found', title: 'Brown reading glasses', category: 'Accessories', location: 'Old City, near Papnash', date: '2026-12-20', description: 'Brown frame reading glasses found on a bench. They are safe with me.', image: photo('photo-1511499767150-a48a237f0083'), status: 'open', reporter: 'Farah R.' },
  { id: 'fb-107', kind: 'lost', title: 'OnePlus phone, black case', category: 'Electronics', location: 'Udgir Road', date: '2026-12-17', description: 'Black OnePlus phone in a clear case with a family photo insert. Last seen in an auto.', image: photo('photo-1511707171634-5f897ff02aa9'), status: 'open', reporter: 'Ishaan D.' },
  { id: 'fb-108', kind: 'found', title: 'Blue school lunch bag', category: 'Bags & luggage', location: 'Shivaji Chowk', date: '2026-12-16', description: 'A small blue insulated lunch bag found near the bus stop this afternoon.', image: photo('photo-1553531384-411a247ccd73'), status: 'open', reporter: 'Sana H.' },
  { id: 'fb-109', kind: 'lost', title: 'House keys on brass ring', category: 'Keys', location: 'Basaveshwar Circle', date: '2026-12-15', description: 'Three keys on a brass ring with a red thread tied to it. Lost around the circle.', image: photo('photo-1582139329536-e7284fece509'), status: 'open', reporter: 'Vikram J.' },
  { id: 'fb-110', kind: 'found', title: 'Prescription sunglasses', category: 'Accessories', location: 'Nehru Stadium', date: '2026-12-14', description: 'Dark prescription sunglasses found on the walking track before sunset.', image: photo('photo-1511499767150-a48a237f0083'), status: 'open', reporter: 'Kavya T.' },
  { id: 'fb-111', kind: 'lost', title: 'Small silver pendant', category: 'Jewellery', location: 'Gandhi Gunj Market', date: '2026-12-13', description: 'A tiny silver leaf pendant on a fine chain. It has great sentimental value.', image: photo('photo-1617038220319-276d3cfab638'), status: 'open', reporter: 'Ananya B.' },
  { id: 'fb-112', kind: 'found', title: 'Child’s red baseball cap', category: 'Clothing', location: 'Nanak Jhira Road', date: '2026-12-12', description: 'Red cap with a small dinosaur patch, found near the parking area.', image: photo('photo-1588850561407-ed78c282e89b'), status: 'open', reporter: 'Harish N.' },
]

export const categories = ['All categories', 'Accessories', 'Bags & luggage', 'Electronics', 'Jewellery', 'Keys', 'Personal items', 'Wallets & cards', 'Clothing']
export const locations = ['All locations', 'Nanak Jhira Road', 'Gandhi Gunj Market', 'Bidar Bus Stand', 'Karnataka College gate', 'Nehru Stadium', 'Old City, near Papnash', 'Udgir Road', 'Shivaji Chowk', 'Basaveshwar Circle']

export const formatDate = (value: string) => new Date(`${value}T12:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })
