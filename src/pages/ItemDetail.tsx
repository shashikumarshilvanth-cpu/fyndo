import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowUpRight, Check, Clock3, LockKeyhole, MapPin, ShieldCheck } from 'lucide-react'
import { formatDate, type ItemReport } from '../data'
import { useApp } from '../store'
import { EmptyState } from '../components/ItemCard'
import { ReportImage } from '../components/ReportImage'

export default function ItemDetail() {
  const { id = '' } = useParams()
  const { reports, user, role, source, fetchReport } = useApp()
  const existing = reports.find(report => report.id === id)
  const [fetchedItem, setFetchedItem] = useState<ItemReport | null>(null)
  const [lookupPending, setLookupPending] = useState(false)

  useEffect(() => {
    if (existing || source === 'loading' || source !== 'api') { setLookupPending(false); return }
    let active = true
    setLookupPending(true)
    void fetchReport(id).then(result => { if (active) setFetchedItem(result) }).finally(() => { if (active) setLookupPending(false) })
    return () => { active = false }
  }, [id, existing, source, fetchReport])

  const item = existing || fetchedItem
  const canSeeReport = !!item && (role === 'ADMIN' || item.reporter === user)
  if (!item || !canSeeReport) return <div className="page-width missing-page">
    {source === 'loading' || lookupPending
      ? <div className="browse-loading"><span className="live-dot" /> Loading report...</div>
      : <EmptyState title="This report is private" detail="Lost and found reports can only be opened by the person who shared them. Possible matches are visible only to the owner of the lost report." action={user ? <Link to="/matches" className="button button-primary">View my possible matches</Link> : <Link to="/login" className="button button-primary">Sign in</Link>} />}
  </div>

  return <div className="page-width detail-page">
    <Link className="back-link" to={item.kind === 'found' ? '/dashboard?tab=found' : '/browse'}><ArrowLeft size={16} /> Back to your reports</Link>
    <div className="detail-grid">
      <div className="detail-visual">
        <ReportImage src={item.image} alt={item.title} placeholderClassName="detail-image-placeholder" iconSize={48} />
        <span className={`item-kind detail-kind ${item.kind}`}>{item.kind === 'lost' ? 'Lost item' : 'Private found item'}</span>
        <span className={`detail-status ${item.status}`}>{item.status === 'open' ? <><span className="live-dot" /> Still looking</> : <><Check size={13} /> Reunited</>}</span>
      </div>
      <div className="detail-copy">
        <div className="item-card-top"><span className="item-category">{item.category}</span><span className="detail-id">PRIVATE REPORT</span></div>
        <h1>{item.title}</h1>
        <p className="detail-lede">{item.description}</p>
        <div className="detail-facts">
          <div><MapPin size={17} /><span><small>{item.kind === 'found' ? 'Found around' : 'Last seen around'}</small><strong>{item.location}{item.city ? `, ${item.city}` : ', Bidar'}</strong></span></div>
          <div><Clock3 size={17} /><span><small>Reported on</small><strong>{formatDate(item.date)}{item.time ? ` · ${item.time}` : ''}</strong></span></div>
          {item.itemStatus && <div><ShieldCheck size={17} /><span><small>Current item status</small><strong>{item.itemStatus}</strong></span></div>}
        </div>
        {item.kind === 'found'
          ? <div className="claim-box private-owner-note"><div className="claim-title"><div className="claim-icon"><LockKeyhole size={17} /></div><div><h3>Your found report is private</h3><p>It does not appear in public search or browse.</p></div></div><p>Possible owners receive a safe summary. The photo and identifying details stay private until you approve an ownership claim.</p><Link to="/dashboard?tab=review" className="button button-primary">Review ownership claims <ArrowUpRight size={15} /></Link></div>
          : <div className="claim-box"><div className="claim-title"><div className="claim-icon"><ShieldCheck size={17} /></div><div><h3>Your lost report is private</h3><p>Only you can review its details and possible matches.</p></div></div><Link className="button button-primary" to="/matches">Check possible matches <ArrowUpRight size={15} /></Link></div>}
      </div>
    </div>
  </div>
}
