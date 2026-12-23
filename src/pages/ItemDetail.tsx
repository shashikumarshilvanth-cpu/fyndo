import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowUpRight, Check, Clock3, Heart, LockKeyhole, MapPin, MessageCircle, ShieldCheck } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { formatDate, type ItemReport } from '../data'
import { useApp } from '../store'
import { EmptyState } from '../components/ItemCard'

interface ClaimFields { name: string; note: string }
export default function ItemDetail() {
  const { id = '' } = useParams()
  const { reports, claims, addClaim, user, source, fetchReport } = useApp()
  const existing = reports.find(report => report.id === id)
  const [fetchedItem, setFetchedItem] = useState<ItemReport | null>(null)
  const [lookupPending, setLookupPending] = useState(false)
  const [sent, setSent] = useState(false)
  const [copied, setCopied] = useState(false)
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<ClaimFields>({ defaultValues: { name: user || '', note: '' } })
  useEffect(() => {
    if (existing || source === 'loading' || source !== 'api') { setLookupPending(false); return }
    let active = true
    setLookupPending(true)
    void fetchReport(id).then(result => { if (active) setFetchedItem(result) }).finally(() => { if (active) setLookupPending(false) })
    return () => { active = false }
  }, [id, existing, source, fetchReport])
  const item = existing || fetchedItem
  if (!item) return <div className="page-width missing-page">{source === 'loading' || lookupPending ? <div className="browse-loading"><span className="live-dot" /> Loading report…</div> : <EmptyState title="We can’t find that report" detail="It may have been removed, or the link might be out of date." action={<Link to="/browse" className="button button-primary">Browse items</Link>} />}</div>
  const related = reports.filter(report => report.id !== id && report.category === item.category && report.status === 'open').slice(0, 3)
  const onClaim = handleSubmit(async values => { await new Promise(resolve => setTimeout(resolve, 450)); addClaim(item.id, values.name, values.note); setSent(true) })
  return <div className="page-width detail-page">
    <Link className="back-link" to="/browse"><ArrowLeft size={16} /> Back to browse</Link>
    <div className="detail-grid"><div className="detail-visual"><img src={item.image} alt={item.title} /><span className={`item-kind detail-kind ${item.kind}`}>{item.kind === 'lost' ? 'Lost item' : 'Found item'}</span><span className={`detail-status ${item.status}`}>{item.status === 'open' ? <><span className="live-dot" /> Still looking</> : <><Check size={13} /> Reunited</>}</span></div>
      <div className="detail-copy"><div className="item-card-top"><span className="item-category">{item.category}</span><span className="detail-id">REPORT #{item.id.slice(-3)}</span></div><h1>{item.title}</h1><p className="detail-lede">{item.description}</p><div className="detail-facts"><div><MapPin size={17} /><span><small>{item.kind === 'found' ? 'Found around' : 'Last seen around'}</small><strong>{item.location}, Bidar</strong></span></div><div><Clock3 size={17} /><span><small>Reported on</small><strong>{formatDate(item.date)}, 2026{item.time ? ` ? ${item.time}` : ''}</strong></span></div>{item.itemStatus && <div><ShieldCheck size={17} /><span><small>Current item status</small><strong>{item.itemStatus}</strong></span></div>}</div>
        <div className="reporter-card"><div className="reporter-avatar">{item.reporter.slice(0, 1)}</div><div><small>Shared by</small><strong>{item.reporter}</strong></div><span className="reporter-verified"><ShieldCheck size={14} /> Community member</span></div>
        {item.status === 'open' ? (item.kind === 'found' ? <div className="claim-box" id="claim"><div className="claim-title"><div className="claim-icon"><Heart size={17} /></div><div><h3>Could this be yours?</h3><p>Tell the finder how you can identify it.</p></div></div>{sent ? <div className="claim-success"><span><Check size={16} /></span><div><strong>Your claim is on its way.</strong><p>The finder can reply here without seeing your phone number.</p></div></div> : <form onSubmit={onClaim} className="claim-form"><label>Your name<input placeholder="How should the finder address you?" {...register('name', { required: 'Please enter your name.' })} />{errors.name && <small className="field-error">{errors.name.message}</small>}</label><label>How can you identify it?<textarea rows={3} placeholder="Share a detail that only the owner would know..." {...register('note', { required: 'Add a detail to help verify ownership.', minLength: { value: 12, message: 'Please share a little more detail.' } })} />{errors.note && <small className="field-error">{errors.note.message}</small>}</label><button disabled={isSubmitting} className="button button-primary claim-submit">{isSubmitting ? 'Sending…' : 'Send ownership claim'} <ArrowUpRight size={16} /></button><p className="privacy-note"><LockKeyhole size={13} /> Your contact details are never public.</p></form>}</div> : <div className="claim-box"><div className="claim-title"><div className="claim-icon"><MessageCircle size={17} /></div><div><h3>Have a helpful lead?</h3><p>Share this report with someone who might know more.</p></div></div><button className="button button-primary" onClick={async () => { try { await navigator.clipboard.writeText(window.location.href); setCopied(true) } catch { setCopied(false) } }}> {copied ? 'Link copied' : 'Copy report link'} {copied ? <Check size={15} /> : <ArrowUpRight size={15} />}</button></div>) : <div className="recovered-message"><Check size={18} /> This item has been marked as reunited. Thank you, Bidar!</div>}
        {user && claims.some(claim => claim.reportId === item.id && claim.name === user) && <p className="claim-already">You’ve already submitted a claim for this report.</p>}
      </div></div>
    {related.length > 0 && <section className="detail-related"><div className="section-heading"><div><span className="eyebrow">YOU MIGHT ALSO SPOT</span><h2>More in <em>{item.category.toLowerCase()}.</em></h2></div><Link className="text-link" to={`/browse?q=${encodeURIComponent(item.category)}`}>Browse similar items <ArrowUpRight size={16} /></Link></div><div className="item-grid">{related.map(report => <Link to={`/items/${report.id}`} className="related-item" key={report.id}><img src={report.image} alt="" /><span><small>{report.kind === 'lost' ? 'Lost' : 'Found'} · {report.location}</small><strong>{report.title}</strong></span><ArrowUpRight size={17} /></Link>)}</div></section>}
  </div>
}
