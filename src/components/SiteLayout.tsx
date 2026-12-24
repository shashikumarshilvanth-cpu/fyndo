import { useState, type FormEvent } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { ArrowUpRight, HeartHandshake, Menu, Search, ShieldCheck, X } from 'lucide-react'
import { useApp } from '../store'
import { NotificationBell } from './NotificationBell'

export function Brand({ light = false }: { light?: boolean }) {
  return <Link to="/" className={`brand ${light ? 'brand-light' : ''}`} aria-label="Fyndo home">
    <span className="brand-mark"><HeartHandshake size={20} strokeWidth={2.3} /></span><span>fyndo<span className="brand-dot">.</span></span>
  </Link>
}

export function SiteLayout() {
  const [open, setOpen] = useState(false)
  const { user, signOut } = useApp()
  const navigate = useNavigate()
  const nav = [
    { label: 'Home', to: '/' }, { label: 'My reports', to: '/browse' },
    ...(user ? [{ label: 'Possible matches', to: '/matches' }] : []),
    { label: 'How it works', to: '/how-it-works' },
  ]
  const close = () => setOpen(false)
  return <>
    <header className="site-header">
      <div className="header-inner page-width">
        <Brand />
        <nav className={`main-nav ${open ? 'nav-open' : ''}`} aria-label="Main navigation">
          {nav.map(item => <NavLink key={item.to} to={item.to} onClick={close} className={({ isActive }) => isActive && item.to !== '/' ? 'active' : ''}>{item.label}</NavLink>)}
          <div className="nav-report-mobile"><Link to="/report/lost" onClick={close}>I lost something <span>↗</span></Link><Link to="/report/found" onClick={close}>I found something <span>↗</span></Link></div>
          <div className="mobile-auth">{user ? <Link to="/dashboard" onClick={close}>My dashboard</Link> : <><Link to="/login" onClick={close}>Log in</Link><Link to="/register" onClick={close}>Create account</Link></>}</div>
        </nav>
        <div className="header-actions">
          <NotificationBell />
          <Link className="nav-secondary" to="/report/lost">I lost something</Link>
          <Link className="button button-small button-primary" to="/report/found">I found something <ArrowUpRight size={15} /></Link>
          {user ? <div className="account-menu"><Link to="/dashboard" className="avatar-mini" title="Open dashboard">{user.slice(0, 1).toUpperCase()}</Link><button className="logout-button" onClick={() => { signOut(); navigate('/') }}>Sign out</button></div> : <Link className="signin-link" to="/login">Log in</Link>}
        </div>
        <button className="menu-button" onClick={() => setOpen(v => !v)} aria-label={open ? 'Close menu' : 'Open menu'}>{open ? <X /> : <Menu />}</button>
      </div>
    </header>
    <main><Outlet /></main>
    <Footer />
  </>
}

export function Footer() {
  return <footer className="site-footer">
    <div className="page-width footer-main">
      <div className="footer-brand"><Brand /><p>Good things find their way<br />back home.</p><span className="footer-city"><span className="live-dot" /> Made for Bidar, built for everywhere.</span></div>
      <div className="footer-links"><div><h4>Explore</h4><Link to="/browse">My reports</Link><Link to="/report/lost">Report something lost</Link><Link to="/report/found">Report something found</Link><Link to="/how-it-works">How Fyndo works</Link></div><div><h4>Community</h4><Link to="/dashboard">Your dashboard</Link><Link to="/register">Join the community</Link><a href="mailto:hello@fyndo.in">Contact us</a></div><div><h4>Good to know</h4><Link to="/privacy">Privacy policy</Link><Link to="/terms">Terms of use</Link><Link to="/safety">Safety guidelines</Link></div></div>
    </div>
    <div className="footer-bottom page-width"><span>© 2026 Fyndo. Neighbours looking out for neighbours.</span><span className="footer-safe"><ShieldCheck size={15} /> Your details stay private</span></div>
  </footer>
}

export function SearchBar({ initial = '', compact = false }: { initial?: string; compact?: boolean }) {
  const [query, setQuery] = useState(initial)
  const navigate = useNavigate()
  const submit = (event: FormEvent) => { event.preventDefault(); navigate(`/browse${query.trim() ? `?q=${encodeURIComponent(query.trim())}` : ''}`) }
  return <form className={`search-bar ${compact ? 'search-compact' : ''}`} onSubmit={submit} role="search">
    <Search size={19} className="search-icon" />
    <input aria-label="Search my private reports" placeholder="Search your reports by item or place" value={query} onChange={e => setQuery(e.target.value)} />
    <button className="button button-primary search-submit" type="submit">Search <ArrowUpRight size={16} /></button>
  </form>
}
