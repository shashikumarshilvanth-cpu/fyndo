import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, ArrowUpRight, BellOff, Check, MapPin, ShieldCheck, Sparkles, X } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { useApp } from '../store'
import { claimsApi, matchingApi } from '../api/services'
import { errorMessage } from '../api/client'
import type { MatchResponse } from '../api/types'
import { EmptyState } from '../components/ItemCard'

interface ClaimFields { uniqueMark: string; itemContents: string; additionalInformation: string }
const PAGE_SIZE = 12

export default function Matches() {
  const { user, source } = useApp()
  const [items, setItems] = useState<MatchResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [page, setPage] = useState(0)
  const [total, setTotal] = useState(0)
  const [retryKey, setRetryKey] = useState(0)
  const [claiming, setClaiming] = useState<string | null>(null)
  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } = useForm<ClaimFields>()

  useEffect(() => {
    let active = true
    if (!user || source !== 'api') {
      setLoading(false); setItems([]); setTotal(0)
      return () => { active = false }
    }
    setLoading(true); setError('')
    void matchingApi.list(page, PAGE_SIZE).then(result => {
      if (active) { setItems(result.content); setTotal(result.totalElements) }
    }).catch(reason => {
      if (active) { setItems([]); setTotal(0); setError(errorMessage(reason, 'Could not load possible matches. Try again.')) }
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [user, source, page, retryKey])

  const dismiss = async (matchId: string) => {
    setError(''); setNotice('')
    try {
      await matchingApi.dismiss(matchId)
      setItems(current => current.filter(item => item.id !== matchId))
      setTotal(value => Math.max(0, value - 1))
      setNotice('Suggestion dismissed.')
    } catch (reason) { setError(errorMessage(reason, 'Could not dismiss this suggestion.')) }
  }

  const submitClaim = (matchId: string) => handleSubmit(async values => {
    setError(''); setNotice('')
    try {
      await claimsApi.submit(matchId, {
        uniqueMark: values.uniqueMark.trim(),
        itemContents: values.itemContents.trim() || undefined,
        additionalInformation: values.additionalInformation.trim() || undefined,
      })
      setItems(current => current.map(match => match.id === matchId ? { ...match, status: 'CLAIM_SUBMITTED' } : match))
      setClaiming(null); reset()
      setNotice('Your private ownership claim was sent to the finder for review.')
      window.dispatchEvent(new Event('fyndo-notifications-refresh'))
    } catch (reason) { setError(errorMessage(reason, 'Could not submit the claim. Please try again.')) }
  })

  if (!user) return <div className="page-width matches-page"><EmptyState title="Sign in to see your matches" detail="Possible matches are private and visible only to the person who reported the lost item." action={<Link to="/login" className="button button-primary">Log in to continue <ArrowRight size={15} /></Link>} /></div>

  return <div className="page-width matches-page">
    <header className="matches-hero"><span className="eyebrow"><Sparkles size={14} /> PRIVATE TO YOUR LOST REPORTS</span><h1>Possible <em>matches.</em></h1><p>We compare item details, location and timing to find reports worth a closer look. Found item details remain private while the finder reviews a claim.</p><div className="matches-safety"><ShieldCheck size={17} /> A score is only a suggestion, never proof of ownership.</div></header>
    {error && <div className="matches-error" role="alert">{error} <button className="button button-outline button-small" onClick={() => setRetryKey(value => value + 1)}>Try again</button></div>}
    {notice && <div className="matches-notice" role="status"><Check size={15} /> {notice}</div>}
    {source !== 'api' && !loading ? <EmptyState title="Connect to Fyndo to view matches" detail="Possible matches use reports saved by the backend. Demo reports do not generate match suggestions." action={<Link to="/dashboard" className="button button-outline">Open your dashboard <ArrowRight size={15} /></Link>} /> : loading ? <div className="matches-loading"><span className="live-dot" /> Comparing reports privately…</div> : items.length ? <div className="matches-list">{items.map(match => <article className="match-card" key={match.id}>
      <div className="match-card-top"><span className="match-score"><span>{match.confidenceScore}%</span><small>possible match</small></span><div className="match-pair-heading"><span className="match-label"><Sparkles size={12} /> POSSIBLE MATCH FOR YOUR REPORT</span><h2>{match.lostReport.title}</h2><p><MapPin size={14} /> {match.approximateLocation} <span aria-hidden="true">·</span> {match.approximateDate}</p></div><button className="match-dismiss" onClick={() => void dismiss(match.id)} aria-label="Dismiss this match"><X size={17} /></button></div>
      <div className="match-private-summary"><span><ShieldCheck size={16} /></span><div><strong>Found item details are private</strong><p>A nearby report in <b>{match.category}</b> may match. The finder’s name, photo and exact item details appear only after they approve your claim.</p></div></div>
      <div className="match-reasons"><span>WHY IT MAY MATCH</span>{match.reasons.map(reason => <span className="match-reason" key={reason}><Check size={13} /> {reason}</span>)}</div>
      {claiming === match.id && match.status === 'POSSIBLE_MATCH' && <form className="match-claim-form" onSubmit={submitClaim(match.id)}>
        <div className="match-claim-intro"><strong>Help the finder verify ownership</strong><p>Your full report stays private. Share one identifying detail here for the finder to review with your possible match.</p></div>
        <label className="field-label">A detail that identifies your item <span>*</span><textarea rows={3} placeholder="Describe a unique mark, label, or feature only the owner would know" {...register('uniqueMark', { required: 'Share one identifying detail.', minLength: { value: 8, message: 'Please add at least 8 characters.' }, maxLength: { value: 1000, message: 'Please keep this under 1,000 characters.' } })} />{errors.uniqueMark && <small className="field-error">{errors.uniqueMark.message}</small>}</label>
        <label className="field-label">What was inside? <span className="optional">OPTIONAL</span><textarea rows={2} {...register('itemContents')} /></label>
        <label className="field-label">Anything else the finder should know? <span className="optional">OPTIONAL</span><textarea rows={2} {...register('additionalInformation')} /></label>
        <div className="match-claim-actions"><button type="button" className="button button-outline button-small" onClick={() => { setClaiming(null); reset() }}>Cancel</button><button type="submit" disabled={isSubmitting} className="button button-primary button-small">{isSubmitting ? 'Sending…' : 'Send private claim'} <ArrowUpRight size={14} /></button></div>
      </form>}
      <div className="match-card-bottom"><span>{match.status === 'POSSIBLE_MATCH' ? 'Only the finder can review your private identifying details.' : match.status === 'CLAIM_SUBMITTED' || match.status === 'UNDER_REVIEW' ? 'Your claim is waiting for the finder’s review.' : 'The finder approved this claim. Open your dashboard to continue privately.'}</span>{match.status === 'POSSIBLE_MATCH' ? <button className="button button-primary button-small" onClick={() => { setClaiming(claiming === match.id ? null : match.id); setError(''); reset() }}>{claiming === match.id ? 'Close claim form' : 'Submit ownership claim'} <ArrowRight size={14} /></button> : <Link className="button button-outline button-small" to="/dashboard?tab=claims">{match.status === 'APPROVED' ? 'View finder contact' : 'View claim status'} <ArrowRight size={14} /></Link>}</div>
    </article>)}</div> : error ? null : <EmptyState title="No possible matches yet" detail="When a nearby private found report shares enough details with one of your lost reports, it will appear here." action={<Link to="/report/lost" className="button button-outline">Add a lost report <ArrowRight size={15} /></Link>} />}
    {!loading && total > PAGE_SIZE && <div className="browse-pagination"><button className="button button-outline button-small" disabled={page === 0} onClick={() => setPage(value => value - 1)}>Previous</button><span>Page {page + 1} of {Math.ceil(total / PAGE_SIZE)}</span><button className="button button-outline button-small" disabled={(page + 1) * PAGE_SIZE >= total} onClick={() => setPage(value => value + 1)}>Next</button></div>}
    <div className="match-page-note"><BellOff size={16} /> Report details and photos stay private. Possible match summaries are visible only to the owner of the lost report.</div>
  </div>
}
