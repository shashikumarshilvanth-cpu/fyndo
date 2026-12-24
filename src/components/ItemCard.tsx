import { ArrowUpRight, MapPin } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { ItemReport } from '../data'
import { formatDate } from '../data'
import { ReportImage } from './ReportImage'

export function ItemCard({ item }: { item: ItemReport }) {
  return <Link to={`/items/${item.id}`} className="item-card">
    <div className="item-image-wrap">
      <ReportImage className="item-image" placeholderClassName="item-image-placeholder" iconSize={34} src={item.image} alt={item.title} />
      <span className={`item-kind ${item.kind}`}>{item.kind === 'lost' ? 'Lost item' : 'Found item'}</span>
      <span className="item-open-icon"><ArrowUpRight size={17} /></span>
    </div>
    <div className="item-copy">
      <div className="item-card-top"><span className="item-category">{item.category}</span><span className="item-date">{formatDate(item.date)}</span></div>
      <h3>{item.title}</h3>
      <p className="item-place"><MapPin size={14} />{item.location}, Bidar</p>
    </div>
  </Link>
}

export function EmptyState({ title, detail, action }: { title: string; detail: string; action?: ReactNode }) {
  return <div className="empty-state"><div className="empty-icon"><MapPin size={22} /></div><h3>{title}</h3><p>{detail}</p>{action}</div>
}
import type { ReactNode } from 'react'
