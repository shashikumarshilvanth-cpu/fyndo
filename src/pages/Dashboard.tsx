import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { ArrowRight, ArrowUpRight, Check, CircleHelp, ClipboardCheck, FileText, Heart, Home, Inbox, LockKeyhole, MapPin, MessageCircle, MoreHorizontal, Search, Settings2, ShieldCheck, Sparkles, UserRound, X } from 'lucide-react'
import { formatDate, type ItemReport } from '../data'
import { useApp } from '../store'
import { EmptyState } from '../components/ItemCard'
import { reportApi } from '../api/services'
import { errorMessage } from '../api/client'

type Tab = 'overview' | 'lost' | 'found' | 'matches' | 'claims' | 'messages' | 'settings' | 'review'
const tabs: { id: Tab; title: string; icon: ReactNode }[] = [
  { id: 'overview', title: 'Overview', icon: <Home size={17} /> }, { id: 'lost', title: 'My lost reports', icon: <Search size={17} /> },
  { id: 'found', title: 'My found reports', icon: <MapPin size={17} /> }, { id: 'matches', title: 'Possible matches', icon: <Sparkles size={17} /> },
  { id: 'claims', title: 'My claims', icon: <ClipboardCheck size={17} /> }, { id: 'messages', title: 'Messages', icon: <MessageCircle size={17} /> },
  { id: 'settings', title: 'Profile settings', icon: <Settings2 size={17} /> }, { id: 'review', title: 'Review queue', icon: <ShieldCheck size={17} /> },
]
interface ProfileFields { name: string; email: string; phone: string; city: string }

export default function Dashboard() {
  const [params, setParams] = useSearchParams()
  const { reports, claims, user, userEmail, userPhone, role, source, markRecovered, resolveClaim, removeReport, updateProfile } = useApp()
  const [apiOwnedReports, setApiOwnedReports] = useState<ItemReport[] | null>(null)
  const [myReportsLoading, setMyReportsLoading] = useState(false)
  const [myReportsError, setMyReportsError] = useState('')
  const [message, setMessage] = useState('')
  const [messages, setMessages] = useState<string[]>(['Hi! I saw your report and might have spotted something near Gandhi Gunj. Could you tell me when you last saw it?'])
  const [sent, setSent] = useState(false)
  const [actionError, setActionError] = useState('')
  const visibleTabs = tabs.filter(item => item.id !== 'review' || role === 'ADMIN' || source === 'demo')
  const tab = (visibleTabs.some(item => item.id === params.get('tab')) ? params.get('tab') : 'overview') as Tab
  useEffect(() => {
    if (source !== 'api' || !userEmail) {
      setApiOwnedReports(null)
      setMyReportsLoading(false)
      setMyReportsError('')
      return
    }
    let active = true
    setMyReportsLoading(true)
    setMyReportsError('')
    void Promise.all([reportApi.my('lost'), reportApi.my('found')])
      .then(([lost, found]) => {
        if (active) setApiOwnedReports([...lost.content, ...found.content].sort((a, b) => b.date.localeCompare(a.date)))
      })
      .catch(reason => { if (active) setMyReportsError(errorMessage(reason, 'Couldn’t load your reports.')) })
      .finally(() => { if (active) setMyReportsLoading(false) })
    return () => { active = false }
  }, [source, userEmail, reports])
  const owned = source === 'api'
    ? apiOwnedReports || []
    : reports.filter(item => item.reporter === user || item.reporter === 'You')
  const myLost = owned.filter(item => item.kind === 'lost')
  const myFound = owned.filter(item => item.kind === 'found')
  const myClaims = claims.filter(item => !user || item.name === user || item.name === 'You')
  const pending = claims.filter(item => item.status === 'pending')
  const matches = useMemo(() => {
    const candidates = owned.filter(item => item.kind === 'lost' && item.status === 'open').flatMap(missing => reports.filter(item => item.kind === 'found' && item.status === 'open' && item.category === missing.category).map(item => ({ lost: missing, found: item })))
    return candidates.length ? candidates : reports.filter(item => item.kind === 'found' && item.status === 'open').slice(0, 3).map(item => ({ lost: undefined, found: item }))
  }, [owned, reports])
  const { register, handleSubmit, formState: { errors } } = useForm<ProfileFields>({ defaultValues: { name: user || '', email: userEmail, phone: userPhone, city: 'Bidar, Karnataka' } })
  const setTab = (id: Tab) => { setParams(id === 'overview' ? {} : { tab: id }, { replace: true }); setSent(false) }
  const saveProfile = handleSubmit(async values => {
    setActionError('')
    try { await updateProfile(values.name.trim(), values.email.trim() || userEmail, values.phone); setSent(true) }
    catch (error) { setActionError(errorMessage(error, 'Couldn’t save your profile.')) }
  })
  const sendMessage = (event: FormEvent) => { event.preventDefault(); if (!message.trim()) return; setMessages(current => [...current, message.trim()]); setMessage(''); setSent(true) }
  const title = visibleTabs.find(item => item.id === tab)?.title || 'Overview'

  const reportRow = (item: typeof reports[number]) => <article className="dash-report" key={item.id}><Link to={`/items/${item.id}`} className="dash-report-photo"><img src={item.image} alt="" /><span className={`item-kind ${item.kind}`}>{item.kind}</span></Link><div className="dash-report-info"><span className="item-category">{item.category}</span><Link to={`/items/${item.id}`}><h3>{item.title}</h3></Link><p><MapPin size={13} /> {item.location} · {formatDate(item.date)}</p></div><span className={`dash-status ${item.status}`}>{item.status === 'open' ? <><span className="live-dot" /> Active</> : <><Check size={13} /> Reunited</>}</span><div className="dash-row-actions"><Link to={`/items/${item.id}`}>View report <ArrowUpRight size={14} /></Link>{item.status === 'open' && <button onClick={() => markRecovered(item.id)}><Check size={14} /> Mark reunited</button>}</div></article>

  return <div className="dashboard-page page-width"><div className="dashboard-welcome"><div><span className="eyebrow">YOUR LITTLE CORNER OF THE COMMUNITY</span><h1>{tab === 'overview' ? <>Good day, {user || 'neighbour'}<span className="wave">✳</span></> : title}</h1><p>{tab === 'overview' ? 'Here’s what’s happening with your Fyndo community.' : 'Keep an eye on the things you’ve shared and the people helping out.'}</p></div><Link to="/report/lost" className="button button-primary"><span>+</span> New report <ArrowUpRight size={15} /></Link></div>
    <div className="dashboard-grid"><aside className="dashboard-nav"><div className="dash-user"><div className="dash-avatar">{(user || 'N').slice(0, 1).toUpperCase()}</div><div><strong>{user || 'Neighbour'}</strong><small>Bidar community</small></div><MoreHorizontal size={17} /></div><span className="dash-nav-label">YOUR FYND0</span>{visibleTabs.map(item => <button key={item.id} onClick={() => setTab(item.id)} className={tab === item.id ? 'selected' : ''}>{item.icon}<span>{item.title}</span>{item.id === 'review' && pending.length > 0 && <b>{pending.length}</b>}</button>)}<div className="dash-nav-help"><CircleHelp size={17} /><span>Need a hand?<small>We’re happy to help.</small></span><ArrowUpRight size={14} /></div></aside>
      <div className="dashboard-content">
        {myReportsError && <div className="auth-error" role="alert">{myReportsError}</div>}
        {tab === 'overview' && <><div className="dash-stats"><div><span className="dash-stat-icon green"><FileText size={17} /></span><small>My reports</small><strong>{myLost.length + myFound.length}</strong><span>{myLost.length} lost · {myFound.length} found</span></div><div><span className="dash-stat-icon yellow"><Sparkles size={17} /></span><small>Possible matches</small><strong>{matches.length}</strong><span>Worth a closer look</span></div><div><span className="dash-stat-icon lilac"><Inbox size={17} /></span><small>My claims</small><strong>{myClaims.length}</strong><span>{myClaims.filter(item => item.status === 'pending').length} awaiting a reply</span></div></div><div className="dash-section-head"><div><span className="eyebrow">A GOOD PLACE TO START</span><h2>Possible <em>matches.</em></h2></div><button className="text-link" onClick={() => setTab('matches')}>See all <ArrowRight size={15} /></button></div><div className="dash-match-list">{matches.slice(0, 2).map(({ lost, found }) => <article className="dash-match" key={`${lost?.id || 'suggested'}-${found.id}`}><img src={found.image} alt="" /><div><span className="match-label"><Sparkles size={12} /> {lost ? 'CATEGORY MATCH' : 'COMMUNITY PICK'}</span><h3>{found.title}</h3><p><MapPin size={13} /> {found.location}</p>{lost && <small>Could match your “{lost.title}” report</small>}</div><Link to={`/items/${found.id}`} aria-label={`View ${found.title}`}><ArrowUpRight size={17} /></Link></article>)}</div><div className="dash-tip"><span><Heart size={18} /></span><p><strong>A small neighbourly tip</strong><br />If you’ve got an item back, mark it as reunited so everyone knows the good news.</p><Link to="/how-it-works">Learn more <ArrowRight size={14} /></Link></div></>}
        {tab === 'lost' && <><div className="dash-section-head"><div><span className="eyebrow">STILL OUT THERE?</span><h2>My lost <em>reports.</em></h2></div><Link to="/report/lost" className="button button-primary button-small">Add a lost report <ArrowUpRight size={14} /></Link></div>{myReportsLoading ? <p className="admin-review-empty">Loading your lost reports…</p> : myLost.length ? <div className="dash-report-list">{myLost.map(reportRow)}</div> : <EmptyState title="No lost reports yet" detail="Post what you’re looking for and give your neighbours a chance to help." action={<Link to="/report/lost" className="button button-primary">Report a lost item <ArrowUpRight size={15} /></Link>} />}</>}
        {tab === 'found' && <><div className="dash-section-head"><div><span className="eyebrow">A KIND THING TO DO</span><h2>My found <em>reports.</em></h2></div><Link to="/report/found" className="button button-primary button-small">Add a found report <ArrowUpRight size={14} /></Link></div>{myReportsLoading ? <p className="admin-review-empty">Loading your found reports…</p> : myFound.length ? <div className="dash-report-list">{myFound.map(reportRow)}</div> : <EmptyState title="No found reports yet" detail="If you’ve found something, a quick report could help it get home." action={<Link to="/report/found" className="button button-primary">Report a found item <ArrowUpRight size={15} /></Link>} />}</>}
        {tab === 'matches' && <><div className="dash-section-head"><div><span className="eyebrow">KEEP YOUR EYES OPEN</span><h2>Possible <em>matches.</em></h2><p>Reports with a few things in common. Take a closer look.</p></div></div>{matches.length ? <div className="dash-match-list large">{matches.map(({ lost, found }) => <article className="dash-match" key={`${lost?.id || 'suggested'}-${found.id}`}><img src={found.image} alt="" /><div><span className="match-label"><Sparkles size={12} /> {lost ? 'CATEGORY MATCH' : 'COMMUNITY PICK'}</span><h3>{found.title}</h3><p><MapPin size={13} /> {found.location} · {formatDate(found.date)}</p>{lost ? <small>Could match your “{lost.title}” report</small> : <small>Take a look at this community report</small>}</div><Link to={`/items/${found.id}`} className="button button-outline button-small">See details <ArrowUpRight size={14} /></Link></article>)}</div> : <EmptyState title="No matches just yet" detail="Add a lost item report and we’ll surface found items from the same category." action={<Link to="/report/lost" className="button button-primary">Add a report</Link>} />}</>}
        {tab === 'claims' && <><div className="dash-section-head"><div><span className="eyebrow">KEEPING THE LOOP GOING</span><h2>My <em>claims.</em></h2><p>Claims you’ve sent to a neighbour about a found item.</p></div></div>{myClaims.length ? <div className="claims-list">{myClaims.map(claim => { const item = reports.find(report => report.id === claim.reportId); return <article className="claim-row" key={claim.id}><div className="claim-row-icon"><ClipboardCheck size={18} /></div><div><span className={`claim-pill ${claim.status}`}>{claim.status === 'pending' ? 'Awaiting a reply' : 'Reviewed'}</span><h3>{item?.title || 'Report no longer available'}</h3><p>{claim.note}</p><small>Sent {formatDate(claim.date)} {item && <>· <Link to={`/items/${item.id}`}>View report <ArrowUpRight size={12} /></Link></>}</small></div></article> })}</div> : <EmptyState title="No claims to follow" detail="If you spot something familiar in the found reports, send the neighbour a private ownership claim." action={<Link to="/browse?type=found" className="button button-primary">Browse found items <ArrowRight size={15} /></Link>} />}</>}
        {tab === 'messages' && <><div className="dash-section-head"><div><span className="eyebrow">A PRIVATE CONVERSATION</span><h2>Your <em>messages.</em></h2></div></div><div className="messages-card"><div className="message-thread-list"><button className="thread-item selected"><span className="thread-avatar">G</span><span><strong>Gandhi Gunj neighbour</strong><small>Possible sighting · today</small><em>{messages[messages.length - 1]}</em></span><span className="thread-time">now</span></button><div className="thread-safety"><ShieldCheck size={16} /><span><strong>A safe space to connect</strong><small>Your number stays private here.</small></span></div></div><div className="message-thread"><div className="thread-head"><span className="thread-avatar">G</span><span><strong>Gandhi Gunj neighbour</strong><small><span className="live-dot" /> Active today</small></span><ShieldCheck size={16} /></div><div className="thread-history"><div className="message-received">Hi! I saw your report and might have spotted something near Gandhi Gunj. Could you tell me when you last saw it?<small>10:42 am</small></div>{messages.slice(1).map((item, index) => <div className="message-sent" key={`${item}-${index}`}>{item}<small>Just now</small></div>)}{sent && <div className="message-info"><LockKeyholeIcon /> Your message was sent privately.</div>}</div><form className="message-compose" onSubmit={sendMessage}><input value={message} onChange={e => setMessage(e.target.value)} placeholder="Write a kind, helpful reply…" aria-label="Message" /><button className="button button-primary" type="submit" disabled={!message.trim()}>Send <ArrowRight size={15} /></button></form></div></div></>}
        {tab === 'settings' && <><div className="dash-section-head"><div><span className="eyebrow">A FEW DETAILS ABOUT YOU</span><h2>Profile <em>settings.</em></h2><p>Keep your profile up to date. Your phone number is never public.</p></div></div><form className="settings-form" onSubmit={saveProfile}><div className="settings-avatar-row"><div className="settings-avatar">{(user || 'N').slice(0, 1).toUpperCase()}</div><div><strong>Your community profile</strong><small>Here in Bidar, Karnataka</small></div><span><ShieldCheck size={15} /> Private</span></div><label className="field-label">Display name <span>*</span><input {...register('name', { required: 'Your name helps neighbours know who they’re speaking with.', minLength: { value: 2, message: 'Please enter at least 2 characters.' } })} />{errors.name && <small className="field-error">{errors.name.message}</small>}</label><label className="field-label">Email address<input type="email" placeholder="Add an email address" {...register('email', { pattern: { value: /^$|^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address.' } })} />{errors.email && <small className="field-error">{errors.email.message}</small>}</label><label className="field-label">Phone number <span className="optional">PRIVATE</span><input type="tel" placeholder="Optional ? never shown publicly" {...register('phone', { pattern: { value: /^$|^[+0-9() .-]{7,30}$/, message: 'Enter a valid phone number.' } })} />{errors.phone && <small className="field-error">{errors.phone.message}</small>}</label><label className="field-label">City<input {...register('city', { required: 'Please add your city.' })} /></label><label className="settings-check"><input type="checkbox" defaultChecked /> Let me know when someone replies to a claim</label>{actionError && <div className="auth-error">{actionError}</div>}<button className="button button-primary">Save changes <Check size={16} /></button>{sent && <span className="settings-saved"><Check size={14} /> Your profile is up to date.</span>}</form></>}
        {tab === 'review' && <><div className="dash-section-head"><div><span className="eyebrow">COMMUNITY CARE, TOGETHER</span><h2>Review <em>queue.</em></h2><p>Look over ownership claims and reports that need a second look.</p></div><span className="review-total"><ShieldCheck size={15} /> {pending.length} to review</span></div><div className="review-notice"><ShieldCheck size={16} /><p><strong>A thoughtful review makes the whole community safer.</strong><br />Check for a clear identifying detail, and keep private information out of public reports.</p></div>{source === 'api' && role === 'ADMIN' && <AdminReportsPanel />}{pending.length ? <div className="claims-list">{pending.map(claim => { const item = reports.find(report => report.id === claim.reportId); return <article className="review-row" key={claim.id}><div className="review-claim-icon"><UserRound size={18} /></div><div className="review-main"><span className="claim-pill pending">NEW OWNERSHIP CLAIM</span><h3>{claim.name} says this is theirs</h3><p>“{claim.note}”</p><small>For <strong>{item?.title || 'a removed report'}</strong> · {formatDate(claim.date)}</small></div><div className="review-actions"><button className="button button-outline button-small" onClick={() => resolveClaim(claim.id)}><Check size={14} /> Mark reviewed</button>{item && <button className="review-remove" onClick={() => { if (window.confirm(`Remove “${item.title}” from the community board?`)) removeReport(item.id) }}><X size={14} /> Remove report</button>}</div></article> })}</div> : <EmptyState title="All caught up" detail="There are no ownership claims waiting for review right now." action={<span className="review-celebrate"><Heart size={15} /> Thanks for looking out.</span>} />}</>}
      </div></div></div>
}

function LockKeyholeIcon() { return <span className="message-lock"><LockKeyhole size={13} /></span> }

function AdminReportsPanel() {
  const [items, setItems] = useState<ItemReport[]>([])
  const [loading, setLoading] = useState(true)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    void reportApi.adminList().then(result => { if (active) setItems(result.content) })
      .catch(reason => { if (active) setError(errorMessage(reason, 'Couldn’t load the review queue.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const updateStatus = async (id: string, status: 'open' | 'recovered' | 'hidden') => {
    setNotice(''); setError('')
    try {
      const updated = await reportApi.setStatusAsAdmin(id, status)
      setItems(current => current.map(item => item.id === id ? updated : item))
      setNotice('Report status updated.')
    } catch (reason) { setError(errorMessage(reason, 'Couldn’t update that report.')) }
  }

  return <section className="admin-review-panel"><div className="admin-review-heading"><div><strong>Report moderation</strong><small>Admin tools · {items.length} recent reports</small></div><ShieldCheck size={18} /></div>
    {error && <p className="admin-review-error">{error}</p>}{notice && <p className="admin-review-success">{notice}</p>}
    {loading ? <p className="admin-review-empty">Loading reports…</p> : items.length ? <div className="admin-report-list">{items.map(item => { const status = String(item.status); return <article className="admin-report-row" key={item.id}><img src={item.image} alt="" /><div><span className={`admin-status ${status}`}>{status}</span><strong>{item.title}</strong><small>{item.kind} · {item.location} · {item.reporter}</small></div><div className="admin-report-actions">{status === 'hidden' ? <button onClick={() => void updateStatus(item.id, 'open')}><Check size={13} /> Restore</button> : <button onClick={() => void updateStatus(item.id, 'hidden')}><X size={13} /> Hide</button>}</div></article> })}</div> : <p className="admin-review-empty">No reports to review yet.</p>}
  </section>
}
