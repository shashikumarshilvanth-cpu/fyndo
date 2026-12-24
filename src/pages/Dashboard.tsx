import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { ArrowRight, ArrowUpRight, Check, CircleHelp, ClipboardCheck, FileText, Heart, Home, LockKeyhole, MapPin, MessageCircle, MoreHorizontal, Phone, Search, Settings2, ShieldCheck, Sparkles, UserRound, X } from 'lucide-react'
import { formatDate, type ItemReport } from '../data'
import { useApp } from '../store'
import { EmptyState } from '../components/ItemCard'
import { ReportImage } from '../components/ReportImage'
import { claimsApi, matchingApi, reportApi } from '../api/services'
import { errorMessage } from '../api/client'
import type { ClaimMessage, ClaimResponse, MatchResponse, RecoveryDetailsResponse } from '../api/types'

type Tab = 'overview' | 'lost' | 'found' | 'matches' | 'claims' | 'messages' | 'settings' | 'review'
const tabs: { id: Tab; title: string; icon: ReactNode }[] = [
  { id: 'overview', title: 'Overview', icon: <Home size={17} /> }, { id: 'lost', title: 'My lost reports', icon: <Search size={17} /> },
  { id: 'found', title: 'My found reports', icon: <MapPin size={17} /> }, { id: 'matches', title: 'Possible matches', icon: <Sparkles size={17} /> },
  { id: 'claims', title: 'My claims', icon: <ClipboardCheck size={17} /> }, { id: 'messages', title: 'Messages', icon: <MessageCircle size={17} /> },
  { id: 'settings', title: 'Profile settings', icon: <Settings2 size={17} /> }, { id: 'review', title: 'Review claims', icon: <ShieldCheck size={17} /> },
]
interface ProfileFields { name: string; email: string; phone: string; city: string }

export default function Dashboard() {
  const [params, setParams] = useSearchParams()
  const { reports, user, userEmail, userPhone, role, source, markRecovered, updateProfile } = useApp()
  const [owned, setOwned] = useState<ItemReport[]>([])
  const [matches, setMatches] = useState<MatchResponse[]>([])
  const [myClaims, setMyClaims] = useState<ClaimResponse[]>([])
  const [incomingClaims, setIncomingClaims] = useState<ClaimResponse[]>([])
  const [recoveryDetails, setRecoveryDetails] = useState<Record<string, RecoveryDetailsResponse>>({})
  const [openDetailsId, setOpenDetailsId] = useState('')
  const [detailsLoadingId, setDetailsLoadingId] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [actionError, setActionError] = useState('')
  const [actionNotice, setActionNotice] = useState('')
  const [message, setMessage] = useState('')
  const [selectedClaimId, setSelectedClaimId] = useState('')
  const [thread, setThread] = useState<ClaimMessage[]>([])
  const [threadLoading, setThreadLoading] = useState(false)
  const [threadError, setThreadError] = useState('')
  const [sending, setSending] = useState(false)
  const [sent, setSent] = useState(false)
  const [reviewBusy, setReviewBusy] = useState<string | null>(null)
  const [adminReportsRefresh, setAdminReportsRefresh] = useState(0)
  const [retryKey, setRetryKey] = useState(0)
  const visibleTabs = tabs.filter(item => item.id !== 'review' || role === 'ADMIN' || source === 'api' && owned.some(report => report.kind === 'found'))
  const tab = (visibleTabs.some(item => item.id === params.get('tab')) ? params.get('tab') : 'overview') as Tab

  useEffect(() => {
    if (source !== 'api' || !userEmail) {
      setOwned(reports.filter(item => item.reporter === user || item.reporter === 'You'))
      setMatches([]); setMyClaims([]); setIncomingClaims([]); setLoading(false); setLoadError('')
      return
    }
    let active = true
    setLoading(true); setLoadError('')
    void Promise.all([reportApi.my('lost'), reportApi.my('found'), matchingApi.list(0, 50), claimsApi.mine(), claimsApi.incoming()])
      .then(([lost, found, matchPage, mine, incoming]) => {
        if (!active) return
        setOwned([...lost.content, ...found.content].sort((a, b) => b.date.localeCompare(a.date)))
        setMatches(matchPage.content); setMyClaims(mine); setIncomingClaims(incoming)
      }).catch(reason => { if (active) setLoadError(errorMessage(reason, 'Could not load your dashboard. Please retry.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [source, userEmail, user, reports, retryKey])

  const approvedClaims = [...myClaims, ...incomingClaims].filter(claim => claim.status === 'APPROVED' || claim.status === 'COMPLETED')
  const selectedClaim = approvedClaims.find(claim => claim.id === selectedClaimId) || approvedClaims[0]
  useEffect(() => {
    if (!selectedClaimId && approvedClaims[0]) setSelectedClaimId(approvedClaims[0].id)
  }, [selectedClaimId, approvedClaims])
  useEffect(() => {
    if (tab !== 'messages' || !selectedClaim) { setThread([]); return }
    let active = true
    setThreadLoading(true); setThreadError('')
    void claimsApi.messages(selectedClaim.id).then(items => { if (active) setThread(items) })
      .catch(reason => { if (active) { setThread([]); setThreadError(errorMessage(reason, 'Could not load this conversation.')) } })
      .finally(() => { if (active) setThreadLoading(false) })
    return () => { active = false }
  }, [tab, selectedClaim?.id])

  const myLost = owned.filter(item => item.kind === 'lost')
  const myFound = owned.filter(item => item.kind === 'found')
  const recovered = owned.filter(item => item.status === 'recovered')
  const pendingIncoming = incomingClaims.filter(claim => claim.status === 'SUBMITTED')
  const { register, handleSubmit, formState: { errors } } = useForm<ProfileFields>({ defaultValues: { name: user || '', email: userEmail, phone: userPhone, city: 'Bidar, Karnataka' } })
  const setTab = (id: Tab) => { setParams(id === 'overview' ? {} : { tab: id }, { replace: true }); setSent(false); setActionNotice(''); setActionError('') }
  const saveProfile = handleSubmit(async values => {
    setActionError(''); setActionNotice('')
    try { await updateProfile(values.name.trim(), values.email.trim() || userEmail, values.phone); setSent(true) }
    catch (error) { setActionError(errorMessage(error, 'Could not save your profile.')) }
  })
  const reportRow = (item: ItemReport) => <article className="dash-report" key={item.id}><Link to={`/items/${item.id}`} className="dash-report-photo"><ReportImage src={item.image} alt="" placeholderClassName="dash-report-placeholder" iconSize={22} /><span className={`item-kind ${item.kind}`}>{item.kind === 'lost' ? 'Lost' : 'Private'}</span></Link><div className="dash-report-info"><span className="item-category">{item.category}</span><Link to={`/items/${item.id}`}><h3>{item.title}</h3></Link><p><MapPin size={13} /> {item.location} · {formatDate(item.date)}</p></div><span className={`dash-status ${item.status}`}>{item.status === 'open' ? <><span className="live-dot" /> Active</> : <><Check size={13} /> Reunited</>}</span><div className="dash-row-actions"><Link to={`/items/${item.id}`}>View report <ArrowUpRight size={14} /></Link>{item.kind === 'lost' && item.status === 'open' && <button onClick={() => void markRecovered(item.id)}>Mark reunited <Check size={14} /></button>}{item.kind === 'found' && <button onClick={() => setTab('review')}>Review claims <ArrowUpRight size={14} /></button>}</div></article>

  const decide = async (claim: ClaimResponse, decision: 'APPROVE' | 'REJECT') => {
    setReviewBusy(claim.id); setActionError(''); setActionNotice('')
    try {
      const updated = await claimsApi.decide(claim.id, decision)
      setIncomingClaims(current => current.map(item => item.id === claim.id ? updated : item))
      setActionNotice(decision === 'APPROVE' ? 'Claim approved. Private recovery details and messaging are now available.' : 'Claim rejected. Found report details remain private.')
      window.dispatchEvent(new Event('fyndo-notifications-refresh'))
    } catch (reason) { setActionError(errorMessage(reason, 'Could not update this claim.')) }
    finally { setReviewBusy(null) }
  }

  const completeClaim = async (claim: ClaimResponse) => {
    setReviewBusy(claim.id); setActionError(''); setActionNotice('')
    try {
      const updated = await claimsApi.complete(claim.id)
      setMyClaims(current => current.map(item => item.id === claim.id ? updated : item))
      setIncomingClaims(current => current.map(item => item.id === claim.id ? updated : item))
      const [lost, found] = await Promise.all([reportApi.my('lost'), reportApi.my('found')])
      setOwned([...lost.content, ...found.content].sort((a, b) => b.date.localeCompare(a.date)))
      setActionNotice('Recovery marked complete. Thank you for helping the item get home.')
      window.dispatchEvent(new Event('fyndo-notifications-refresh'))
    } catch (reason) { setActionError(errorMessage(reason, 'Could not complete this recovery.')) }
    finally { setReviewBusy(null) }
  }

  const showRecoveryDetails = async (claim: ClaimResponse) => {
    if (recoveryDetails[claim.id]) { setOpenDetailsId(openDetailsId === claim.id ? '' : claim.id); return }
    setDetailsLoadingId(claim.id); setActionError('')
    try {
      const details = await claimsApi.recoveryDetails(claim.id)
      setRecoveryDetails(current => ({ ...current, [claim.id]: details })); setOpenDetailsId(claim.id)
    } catch (reason) { setActionError(errorMessage(reason, 'Recovery details are unavailable.')) }
    finally { setDetailsLoadingId(null) }
  }

  const sendMessage = async (event: FormEvent) => {
    event.preventDefault()
    if (!selectedClaim || !message.trim()) return
    setSending(true); setThreadError('')
    try {
      const result = await claimsApi.sendMessage(selectedClaim.id, message.trim())
      setThread(current => [...current, result]); setMessage('')
    } catch (reason) { setThreadError(errorMessage(reason, 'Could not send this message.')) }
    finally { setSending(false) }
  }
  const title = visibleTabs.find(item => item.id === tab)?.title || 'Overview'
  const adminReportsChanged = () => setAdminReportsRefresh(value => value + 1)

  return <div className="dashboard-page page-width"><div className="dashboard-welcome"><div><span className="eyebrow">YOUR LITTLE CORNER OF THE COMMUNITY</span><h1>{tab === 'overview' ? <>Good day, {user || 'neighbour'}<span className="wave">✳</span></> : title}</h1><p>{tab === 'overview' ? 'Here’s what’s happening with your Fyndo community.' : 'Your reports, private matches, claims and conversations.'}</p></div><Link to="/report/lost" className="button button-primary"><span>+</span> New report <ArrowUpRight size={15} /></Link></div>
    <div className="dashboard-grid"><aside className="dashboard-nav"><div className="dash-user"><div className="dash-avatar">{(user || 'N').slice(0, 1).toUpperCase()}</div><div><strong>{user || 'Neighbour'}</strong><small>Bidar community</small></div><MoreHorizontal size={17} /></div><span className="dash-nav-label">YOUR FYND0</span>{visibleTabs.map(item => <button key={item.id} onClick={() => setTab(item.id)} className={tab === item.id ? 'selected' : ''}>{item.icon}<span>{item.title}</span>{item.id === 'review' && pendingIncoming.length > 0 && <b>{pendingIncoming.length}</b>}</button>)}<div className="dash-nav-help"><CircleHelp size={17} /><span>Need a hand?<small>We’re happy to help.</small></span><ArrowUpRight size={14} /></div></aside>
      <div className="dashboard-content">
        {loadError && <div className="auth-error" role="alert">{loadError} <button className="button button-outline button-small" onClick={() => setRetryKey(value => value + 1)}>Try again</button></div>}{actionError && <div className="auth-error" role="alert">{actionError}</div>}{actionNotice && <div className="dash-action-notice" role="status"><Check size={15} /> {actionNotice}</div>}
        {loading && <p className="admin-review-empty">Loading your private dashboard…</p>}
        {!loading && tab === 'overview' && <><div className="dash-stats dash-stats-four"><div><span className="dash-stat-icon green"><FileText size={17} /></span><small>Lost reports</small><strong>{myLost.length}</strong><span>Still looking for them</span></div><div><span className="dash-stat-icon blue"><MapPin size={17} /></span><small>Found reports</small><strong>{myFound.length}</strong><span>Private to you</span></div><div><span className="dash-stat-icon yellow"><Sparkles size={17} /></span><small>Possible matches</small><strong>{matches.length}</strong><span>Worth a closer look</span></div><div><span className="dash-stat-icon lilac"><Check size={17} /></span><small>Recovered</small><strong>{recovered.length}</strong><span>Items reunited</span></div></div><div className="dash-section-head"><div><span className="eyebrow">YOUR LATEST ACTIVITY</span><h2>Recently <em>shared.</em></h2></div><Link className="text-link" to="/browse">View my private reports <ArrowRight size={15} /></Link></div>{owned.length ? <div className="dash-report-list dashboard-recent">{owned.slice(0, 3).map(reportRow)}</div> : <EmptyState title="Your first report starts here" detail="Share what you lost or found and Fyndo will keep it in your dashboard." action={<Link to="/report/lost" className="button button-primary">Create a report</Link>} />}<div className="dash-section-head"><div><span className="eyebrow">PRIVATE SUGGESTIONS</span><h2>Possible <em>matches.</em></h2></div><Link className="text-link" to="/matches">See all <ArrowRight size={15} /></Link></div>{matches.length ? <div className="dash-match-list">{matches.slice(0, 2).map(match => <article className="dash-match dash-match-private" key={match.id}><span className="dash-private-icon"><LockKeyhole size={17} /></span><div><span className="match-label"><Sparkles size={12} /> {match.confidenceScore}% POSSIBLE MATCH</span><h3>{match.category} report near {match.approximateLocation}</h3><p>Reported {match.approximateDate}. Found item details stay private.</p><small>Could match your “{match.lostReport.title}” report.</small></div><Link to="/matches" aria-label="Review possible match"><ArrowUpRight size={17} /></Link></article>)}</div> : <div className="dash-tip"><span><Heart size={18} /></span><p><strong>No private matches yet</strong><br />When a report may match one of your lost items, only you will see it here.</p><Link to="/report/lost">Report an item <ArrowRight size={14} /></Link></div>}</>}
        {!loading && tab === 'lost' && <><div className="dash-section-head"><div><span className="eyebrow">STILL OUT THERE?</span><h2>My lost <em>reports.</em></h2></div><Link to="/report/lost" className="button button-primary button-small">Add a lost report <ArrowUpRight size={14} /></Link></div>{myLost.length ? <div className="dash-report-list">{myLost.map(reportRow)}</div> : <EmptyState title="No lost reports yet" detail="Post what you’re looking for and give your neighbours a chance to help." action={<Link to="/report/lost" className="button button-primary">Report a lost item <ArrowUpRight size={15} /></Link>} />}</>}
        {!loading && tab === 'found' && <><div className="dash-section-head"><div><span className="eyebrow">PRIVATE TO YOU</span><h2>My found <em>reports.</em></h2><p>Lost and found reports are visible only to you and Fyndo moderators.</p></div><Link to="/report/found" className="button button-primary button-small">Add a found report <ArrowUpRight size={14} /></Link></div>{myFound.length ? <div className="dash-report-list">{myFound.map(reportRow)}</div> : <EmptyState title="No found reports yet" detail="If you’ve found something, a private report can help it get home." action={<Link to="/report/found" className="button button-primary">Privately report a found item <ArrowUpRight size={15} /></Link>} />}</>}
        {!loading && tab === 'matches' && <><div className="dash-section-head"><div><span className="eyebrow">PRIVATE SUGGESTIONS</span><h2>Possible <em>matches.</em></h2><p>Only safe summaries appear before the finder approves a claim.</p></div><Link to="/matches" className="button button-outline button-small">Open match page <ArrowUpRight size={14} /></Link></div>{matches.length ? <div className="dash-match-list large">{matches.map(match => <article className="dash-match dash-match-private" key={match.id}><span className="dash-private-icon"><LockKeyhole size={17} /></span><div><span className="match-label"><Sparkles size={12} /> {match.confidenceScore}% POSSIBLE MATCH</span><h3>{match.category} report near {match.approximateLocation}</h3><p>Reported {match.approximateDate}. {match.reasons.join(' · ')}</p><small>Could match your “{match.lostReport.title}” report.</small></div><Link to="/matches" className="button button-outline button-small">Review claim <ArrowUpRight size={14} /></Link></article>)}</div> : <EmptyState title="No matches just yet" detail="When a private found report shares enough details with one of your lost reports, it will appear here." action={<Link to="/report/lost" className="button button-primary">Add a lost report</Link>} />}</>}
        {!loading && tab === 'claims' && <>
          <div className="dash-section-head"><div><span className="eyebrow">YOUR OWNERSHIP REQUESTS</span><h2>My <em>claims.</em></h2><p>Your identifying details are only visible to the finder reviewing a claim.</p></div></div>
          {myClaims.length ? <div className="claims-list">
            {myClaims.map(claim => <article className="claim-row" key={claim.id}>
              <div className="claim-row-icon"><ClipboardCheck size={18} /></div>
              <div>
                <span className={`claim-pill ${claim.status.toLowerCase()}`}>{claimStatusLabel(claim.status)}</span>
                <h3>{claim.lostItemTitle}</h3>
                <p>{claim.approximateLocation} · {claim.approximateDate} · {claim.matchScore}% possible match</p>
                {claim.reviewNote && <small>{claim.reviewNote}</small>}
                {claim.status === 'APPROVED' && <div className="claim-row-actions">
                  <button className="button button-outline button-small" onClick={() => { setSelectedClaimId(claim.id); setTab('messages') }}>Message finder <MessageCircle size={14} /></button>
                  <button className="button button-primary button-small" disabled={reviewBusy === claim.id} onClick={() => void completeClaim(claim)}>Mark item returned <Check size={14} /></button>
                </div>}
                {claim.status === 'COMPLETED' && <small>Marked as returned. Thank you for closing the loop.</small>}
                {(claim.status === 'APPROVED' || claim.status === 'COMPLETED') && <button className="button button-outline button-small recovery-toggle" disabled={detailsLoadingId === claim.id} onClick={() => void showRecoveryDetails(claim)}>{detailsLoadingId === claim.id ? 'Loading details…' : openDetailsId === claim.id ? 'Hide recovery details' : 'View recovery details'} <ArrowUpRight size={14} /></button>}
                {openDetailsId === claim.id && recoveryDetails[claim.id] && <div className="recovery-details"><div><ReportImage src={recoveryDetails[claim.id].foundItem.image} alt="Found item" className="recovery-item-photo" placeholderClassName="recovery-item-placeholder" iconSize={20} /><div><span className="eyebrow">PRIVATE RECOVERY DETAILS</span><h4>{recoveryDetails[claim.id].foundItem.title}</h4><p><MapPin size={13} /> {recoveryDetails[claim.id].foundItem.location}, {recoveryDetails[claim.id].foundItem.city || 'Bidar'}</p><p>{recoveryDetails[claim.id].foundItem.description}</p><small>Finder: {recoveryDetails[claim.id].finderName} · Reported {formatDate(recoveryDetails[claim.id].foundItem.date)}</small>{recoveryDetails[claim.id].finderPhone ? <p className="recovery-finder-contact"><Phone size={13} /><a href={'tel:' + recoveryDetails[claim.id].finderPhone}>Call finder: {recoveryDetails[claim.id].finderPhone}</a></p> : <p className="recovery-finder-contact">No phone number shared. Use the private messages to arrange the return.</p>}</div></div></div>}
              </div>
            </article>)}
          </div> : <EmptyState title="No claims to follow" detail="If a private possible match looks familiar, send the finder an ownership claim from the Matches page." action={<Link to="/matches" className="button button-primary">Review possible matches <ArrowRight size={15} /></Link>} />}
        </>}
        {!loading && tab === 'review' && <><div className="dash-section-head"><div><span className="eyebrow">YOUR PRIVATE FOUND REPORTS</span><h2>Review <em>claims.</em></h2><p>Check identifying details privately before approving a connection.</p></div><span className="review-total"><ShieldCheck size={15} /> {pendingIncoming.length} to review</span></div><div className="review-notice"><ShieldCheck size={16} /><p><strong>Keep found details private while reviewing.</strong><br />Approve only if the claimant gives a convincing identifying detail. Phone numbers are never shown on reports.</p></div>{incomingClaims.length ? <div className="claims-list">{incomingClaims.map(claim => <article className="review-row" key={claim.id}><div className="review-claim-icon"><UserRound size={18} /></div><div className="review-main"><span className={`claim-pill ${claim.status.toLowerCase()}`}>{claimStatusLabel(claim.status)}</span><h3>{claim.claimantName || 'A community member'} submitted a claim</h3>{claim.uniqueMark && <p><strong>Identifying detail:</strong> “{claim.uniqueMark}”</p>}{claim.itemContents && <p><strong>Contents:</strong> {claim.itemContents}</p>}{claim.additionalInformation && <p>{claim.additionalInformation}</p>}<small>For your private {claim.category.toLowerCase()} report · {claim.approximateLocation} · {claim.approximateDate}</small>{claim.reviewNote && <small>Review note: {claim.reviewNote}</small>}</div>{claim.status === 'SUBMITTED' && <div className="review-actions"><button className="button button-primary button-small" disabled={reviewBusy === claim.id} onClick={() => void decide(claim, 'APPROVE')}><Check size={14} /> Approve</button><button className="button button-outline button-small" disabled={reviewBusy === claim.id} onClick={() => void decide(claim, 'REJECT')}><X size={14} /> Reject</button></div>}{claim.status === 'APPROVED' && <div className="review-actions"><Link to={`/dashboard?tab=messages`} onClick={() => setSelectedClaimId(claim.id)} className="button button-outline button-small">Message claimant <MessageCircle size={14} /></Link><button className="button button-primary button-small" disabled={reviewBusy === claim.id} onClick={() => void completeClaim(claim)}>Mark returned <Check size={14} /></button></div>}</article>)}</div> : <EmptyState title="No claims to review" detail="A private claim will appear here when someone submits identifying details for one of your found reports." />}{source === 'api' && role === 'ADMIN' && <AdminReportsPanel refreshKey={adminReportsRefresh} onChanged={adminReportsChanged} />}</>}
        {!loading && tab === 'messages' && <><div className="dash-section-head"><div><span className="eyebrow">APPROVED CLAIMS ONLY</span><h2>Your <em>messages.</em></h2><p>Messaging opens only after the finder approves an ownership claim.</p></div></div>{approvedClaims.length ? <div className="messages-card"><div className="message-thread-list">{approvedClaims.map(claim => <button key={claim.id} className={`thread-item ${selectedClaim?.id === claim.id ? 'selected' : ''}`} onClick={() => setSelectedClaimId(claim.id)}><span className="thread-avatar"><LockKeyhole size={16} /></span><span><strong>{claim.lostItemTitle}</strong><small>{claimStatusLabel(claim.status)} · {claim.approximateLocation}</small><em>Private recovery conversation</em></span></button>)}<div className="thread-safety"><ShieldCheck size={16} /><span><strong>A private conversation</strong><small>Your phone number is not displayed.</small></span></div></div><div className="message-thread"><div className="thread-head"><span className="thread-avatar"><LockKeyhole size={16} /></span><span><strong>{selectedClaim?.lostItemTitle || 'Claim conversation'}</strong><small>{selectedClaim?.approximateLocation}</small></span><ShieldCheck size={16} /></div><div className="thread-history">{threadLoading ? <p className="thread-empty">Loading conversation…</p> : thread.length ? thread.map(item => <div className={item.senderName === user ? 'message-sent' : 'message-received'} key={item.id}>{item.body}<small>{new Date(item.createdAt).toLocaleString()}</small></div>) : <p className="thread-empty">This conversation is ready. Share only what is needed to arrange a safe return.</p>}{threadError && <p className="admin-review-error">{threadError}</p>}</div><form className="message-compose" onSubmit={event => void sendMessage(event)}><input value={message} onChange={event => setMessage(event.target.value)} placeholder="Write a private message…" aria-label="Message" /><button className="button button-primary" type="submit" disabled={!message.trim() || sending}>{sending ? 'Sending…' : 'Send'} <ArrowRight size={15} /></button></form></div></div> : <EmptyState title="No approved conversations yet" detail="When a finder approves a claim, both people can message here without sharing phone numbers publicly." />}</>}
        {!loading && tab === 'settings' && <><div className="dash-section-head"><div><span className="eyebrow">A FEW DETAILS ABOUT YOU</span><h2>Profile <em>settings.</em></h2><p>Keep your profile up to date. If you add a phone number, it is shared only with a claimant after you approve their claim.</p></div></div><form className="settings-form" onSubmit={saveProfile}><div className="settings-avatar-row"><div className="settings-avatar">{(user || 'N').slice(0, 1).toUpperCase()}</div><div><strong>Your community profile</strong><small>Here in Bidar, Karnataka</small></div><span><ShieldCheck size={15} /> Private</span></div><label className="field-label">Display name <span>*</span><input {...register('name', { required: 'Your name helps neighbours know who they’re speaking with.', minLength: { value: 2, message: 'Please enter at least 2 characters.' } })} />{errors.name && <small className="field-error">{errors.name.message}</small>}</label><label className="field-label">Email address<input type="email" placeholder="Add an email address" {...register('email', { pattern: { value: /^$|^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address.' } })} />{errors.email && <small className="field-error">{errors.email.message}</small>}</label><label className="field-label">Phone number <span className="optional">SHARED AFTER APPROVAL</span><input type="tel" placeholder="Optional · shared after you approve a claim" {...register('phone', { pattern: { value: /^$|^[+0-9() .-]{7,30}$/, message: 'Enter a valid phone number.' } })} />{errors.phone && <small className="field-error">{errors.phone.message}</small>}</label><label className="field-label">City<input {...register('city', { required: 'Please add your city.' })} /></label><label className="settings-check"><input type="checkbox" defaultChecked /> Let me know when someone replies to a claim</label><button className="button button-primary">Save changes <Check size={16} /></button>{sent && <span className="settings-saved"><Check size={14} /> Your profile is up to date.</span>}</form></>}
      </div></div></div>
}

function claimStatusLabel(status: ClaimResponse['status']) {
  return status === 'SUBMITTED' ? 'Awaiting finder review' : status === 'APPROVED' ? 'Approved · private chat open' : status === 'REJECTED' ? 'Not approved' : 'Item returned'
}

function AdminReportsPanel({ refreshKey, onChanged }: { refreshKey: number; onChanged: () => void }) {
  const [items, setItems] = useState<ItemReport[]>([])
  const [loading, setLoading] = useState(true)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    void reportApi.adminList().then(result => { if (active) setItems(result.content) })
      .catch(reason => { if (active) setError(errorMessage(reason, 'Could not load the moderation queue.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [refreshKey])
  const updateStatus = async (id: string, status: 'open' | 'recovered' | 'hidden') => {
    setNotice(''); setError('')
    try {
      const updated = await reportApi.setStatusAsAdmin(id, status)
      setItems(current => current.map(item => item.id === id ? updated : item))
      setNotice('Report status updated.'); onChanged()
    } catch (reason) { setError(errorMessage(reason, 'Could not update that report.')) }
  }
  return <section className="admin-review-panel"><div className="admin-review-heading"><div><strong>Report moderation</strong><small>Admin tools · {items.length} recent reports</small></div><ShieldCheck size={18} /></div>{error && <p className="admin-review-error">{error}</p>}{notice && <p className="admin-review-success">{notice}</p>}{loading ? <p className="admin-review-empty">Loading reports…</p> : items.length ? <div className="admin-report-list">{items.map(item => { const status = String(item.status); return <article className="admin-report-row" key={item.id}><ReportImage src={item.image} alt="" className="admin-report-photo-image" placeholderClassName="admin-report-image-placeholder" iconSize={18} /><div><span className={`admin-status ${status}`}>{status}</span><strong>{item.kind === 'found' ? 'Private found report' : item.title}</strong><small>{item.kind} · {item.location} · {item.reporter}</small></div><div className="admin-report-actions">{status === 'hidden' ? <button onClick={() => void updateStatus(item.id, 'open')}><Check size={13} /> Restore</button> : <button onClick={() => void updateStatus(item.id, 'hidden')}><X size={13} /> Hide</button>}</div></article> })}</div> : <p className="admin-review-empty">No reports to review yet.</p>}</section>
}
