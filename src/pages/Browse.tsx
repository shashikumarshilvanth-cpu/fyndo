import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { ArrowDownWideNarrow, Grid2X2, List, MapPin, Search, SlidersHorizontal, X } from 'lucide-react'
import { EmptyState, ItemCard } from '../components/ItemCard'
import { useApp } from '../store'

export default function Browse() {
  const [params, setParams] = useSearchParams()
  const { reports, categoryOptions, locationOptions } = useApp()
  const [query, setQuery] = useState(params.get('q') || '')
  const [kind, setKind] = useState(params.get('type') || 'all')
  const [category, setCategory] = useState('All categories')
  const [location, setLocation] = useState('All locations')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [sort, setSort] = useState('newest')
  const [layout, setLayout] = useState<'grid' | 'list'>('grid')
  const [filtersOpen, setFiltersOpen] = useState(false)
  const [showRecovered, setShowRecovered] = useState(false)
  const [results, setResults] = useState<typeof reports>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [retryKey, setRetryKey] = useState(0)
  const { searchReports, source } = useApp()

  useEffect(() => {
    if (source === 'loading') return
    let active = true
    const timer = window.setTimeout(() => {
      setLoading(true)
      setLoadError('')
      void searchReports({
        q: query.trim() || undefined,
        kind: kind as 'all' | 'lost' | 'found',
        category: category === 'All categories' ? undefined : category,
        location: location === 'All locations' ? undefined : location,
        from: from || undefined,
        to: to || undefined,
        includeRecovered: showRecovered,
        page,
        size: 12,
        sort: 'date',
        direction: sort === 'oldest' ? 'ASC' : 'DESC',
      }).then(response => {
        if (!active) return
        setResults(response.content)
        setTotal(response.totalElements)
      }).catch(() => {
        if (active) { setResults([]); setTotal(0); setLoadError('We couldn’t load reports right now. Please try again.') }
      }).finally(() => { if (active) setLoading(false) })
    }, 180)
    return () => { active = false; window.clearTimeout(timer) }
  }, [source, searchReports, query, kind, category, location, from, to, sort, showRecovered, page, retryKey])

  const updateKind = (value: string) => { setKind(value); setPage(0); const next = new URLSearchParams(params); value === 'all' ? next.delete('type') : next.set('type', value); setParams(next, { replace: true }) }
  const clear = () => { setQuery(''); setCategory('All categories'); setLocation('All locations'); setFrom(''); setTo(''); setKind('all'); setPage(0); setParams({}) }
  const activeFilters = [category !== 'All categories', location !== 'All locations', !!from, !!to].filter(Boolean).length

  return <div className="browse-page page-width">
    <div className="browse-intro"><div className="eyebrow"><span className="eyebrow-dot" /> THE BIDAR COMMUNITY BOARD</div><h1>Everyday things.<br /><em>Worth finding.</em></h1><p>Browse what’s lost, what’s found, and the neighbours making a difference.</p></div>
    <form className="browse-search" onSubmit={e => { e.preventDefault(); setPage(0); const next = new URLSearchParams(params); query ? next.set('q', query) : next.delete('q'); setParams(next, { replace: true }) }}><Search size={19} /><input placeholder="Search by name, category or place..." value={query} onChange={e => { setQuery(e.target.value); setPage(0) }} /><button type="submit" className="button button-primary">Search</button></form>
    <div className="browse-toolbar"><div className="filter-tabs"><button className={kind === 'all' ? 'selected' : ''} onClick={() => updateKind('all')}>Everything <span>{reports.filter(i => showRecovered || i.status === 'open').length}</span></button><button className={kind === 'lost' ? 'selected' : ''} onClick={() => updateKind('lost')}>Lost <span>{reports.filter(i => i.kind === 'lost' && (showRecovered || i.status === 'open')).length}</span></button><button className={kind === 'found' ? 'selected' : ''} onClick={() => updateKind('found')}>Found <span>{reports.filter(i => i.kind === 'found' && (showRecovered || i.status === 'open')).length}</span></button></div>
      <div className="browse-tools"><button className={`filter-toggle ${filtersOpen ? 'active' : ''}`} onClick={() => setFiltersOpen(v => !v)}><SlidersHorizontal size={16} /> Filters {activeFilters > 0 && <b>{activeFilters}</b>}</button><label className="sort-control"><ArrowDownWideNarrow size={16} /><select aria-label="Sort items" value={sort} onChange={e => { setSort(e.target.value); setPage(0) }}><option value="newest">Newest first</option><option value="oldest">Oldest first</option></select></label><div className="view-toggle"><button aria-label="Grid view" className={layout === 'grid' ? 'active' : ''} onClick={() => setLayout('grid')}><Grid2X2 size={16} /></button><button aria-label="List view" className={layout === 'list' ? 'active' : ''} onClick={() => setLayout('list')}><List size={17} /></button></div></div>
    </div>
    {filtersOpen && <div className="filter-panel"><label>Category<select value={category} onChange={e => { setCategory(e.target.value); setPage(0) }}>{categoryOptions.map(item => <option key={item}>{item}</option>)}</select></label><label>Location<select value={location} onChange={e => { setLocation(e.target.value); setPage(0) }}>{locationOptions.map(item => <option key={item}>{item}</option>)}</select></label><label>From date<input type="date" value={from} onChange={e => { setFrom(e.target.value); setPage(0) }} /></label><label>To date<input type="date" value={to} onChange={e => { setTo(e.target.value); setPage(0) }} /></label><label className="checkbox-label"><input type="checkbox" checked={showRecovered} onChange={e => { setShowRecovered(e.target.checked); setPage(0) }} /> Include recovered items</label><button className="clear-filters" onClick={clear}><X size={14} /> Clear all</button></div>}
    <div className="results-meta"><p><strong>{total}</strong> {total === 1 ? 'item' : 'items'} to explore {location !== 'All locations' && <span><MapPin size={13} /> {location}</span>}</p><span className="results-local"><span className="live-dot" /> Near Bidar, Karnataka</span></div>
    {loading ? <div className="browse-loading"><span className="live-dot" /> Searching the community…</div> : loadError ? <EmptyState title="Couldn’t load reports" detail={loadError} action={<button onClick={() => setRetryKey(value => value + 1)} className="button button-outline">Try again</button>} /> : results.length ? <div className={`item-grid ${layout === 'list' ? 'list-layout' : ''}`}>{results.map(item => <ItemCard item={item} key={item.id} />)}</div> : <EmptyState title="Nothing here just yet" detail="Try a different search or clear a filter to see more community reports." action={<button onClick={clear} className="button button-outline">Clear search & filters</button>} />}
    {!loading && total > 12 && <div className="browse-pagination"><button className="button button-outline button-small" disabled={page === 0} onClick={() => setPage(current => Math.max(0, current - 1))}>Previous</button><span>Page {page + 1} of {Math.ceil(total / 12)}</span><button className="button button-outline button-small" disabled={(page + 1) * 12 >= total} onClick={() => setPage(current => current + 1)}>Next</button></div>}
    <div className="browse-note"><span className="browse-note-icon"><MapPin size={17} /></span><p><strong>Looking around Bidar?</strong> New community reports show up here as soon as they’re shared.</p></div>
  </div>
}
