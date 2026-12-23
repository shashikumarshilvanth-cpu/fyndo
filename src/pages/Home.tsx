import { ArrowDownRight, ArrowRight, ArrowUpRight, Heart, MapPin, ShieldCheck, Sparkles, Users, Zap } from 'lucide-react'
import { Link } from 'react-router-dom'
import { ItemCard } from '../components/ItemCard'
import { SearchBar } from '../components/SiteLayout'
import { useApp } from '../store'

export default function Home() {
  const { reports } = useApp()
  const lost = reports.filter(item => item.kind === 'lost' && item.status === 'open').slice(0, 4)
  const found = reports.filter(item => item.kind === 'found' && item.status === 'open').slice(0, 4)
  return <>
    <section className="hero-section">
      <div className="page-width hero-grid">
        <div className="hero-copy">
          <div className="eyebrow"><span className="eyebrow-dot" /> GOOD THINGS FIND THEIR WAY BACK</div>
          <h1>Lost something?<br /><em>Let’s bring it back.</em></h1>
          <p className="hero-lede">A little help from your neighbours can make a big difference. Find lost things, return found ones, and make Bidar feel even more like home.</p>
          <div className="hero-actions"><Link to="/report/lost" className="button button-primary button-large">Report lost item <ArrowUpRight size={17} /></Link><Link to="/report/found" className="button button-outline button-large">Report found item <ArrowUpRight size={17} /></Link></div>
          <div className="hero-search"><SearchBar /></div>
          <div className="hero-proof"><div className="avatar-stack"><span>AS</span><span>MK</span><span>RT</span><span>+</span></div><p><strong>Neighbours helping neighbours</strong><br />A kinder way to find what’s missing.</p></div>
        </div>
        <div className="hero-art">
          <div className="hero-image-frame"><img src="https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=1200&q=88" alt="A backpack waiting to be found" /><div className="image-wash" /></div>
          <div className="hero-image-note"><span className="note-mark"><Heart size={17} fill="currentColor" /></span><div><strong>Found & back home</strong><span>A neighbour made someone’s day</span></div><span className="note-check">✓</span></div>
          <div className="hero-float-pin"><MapPin size={15} fill="currentColor" /><span>Bidar, Karnataka</span></div>
          <div className="hero-sketch">here<br />for each<br />other <ArrowDownRight size={20} /></div>
          <span className="hero-decoration decor-one" /><span className="hero-decoration decor-two" />
        </div>
      </div>
    </section>

    <section className="section section-lost page-width">
      <div className="section-heading"><div><span className="eyebrow">A FEW THINGS LOOKING FOR HOME</span><h2>Recently <em>lost</em></h2></div><Link className="text-link" to="/browse?type=lost">See all lost items <ArrowRight size={17} /></Link></div>
      {lost.length ? <div className="item-grid">{lost.map(item => <ItemCard item={item} key={item.id} />)}</div> : <p className="muted">No open lost reports just now.</p>}
    </section>
    <section className="section section-found">
      <div className="page-width"><div className="section-heading"><div><span className="eyebrow">GOOD PEOPLE, GOOD FINDS</span><h2>Recently <em>found</em></h2></div><Link className="text-link" to="/browse?type=found">See all found items <ArrowRight size={17} /></Link></div>
        {found.length ? <div className="item-grid">{found.map(item => <ItemCard item={item} key={item.id} />)}</div> : <p className="muted">No open found reports just now.</p>}
      </div>
    </section>

    <section className="section how-section page-width"><div className="section-heading centered"><div><span className="eyebrow">SMALL STEPS. HAPPY ENDINGS.</span><h2>Three steps to <em>back together.</em></h2><p className="section-subtitle">A missing thing is easier to find when we all look out for each other.</p></div></div>
      <div className="steps-grid"><div className="step-card"><span className="step-number">01</span><div className="step-icon icon-green"><Sparkles size={22} /></div><h3>Share what’s missing</h3><p>Post a few details and a photo. It takes a minute, and gives your neighbours a chance to help.</p><Link to="/report/lost">Report an item <ArrowUpRight size={14} /></Link></div><div className="step-connector">············· <ArrowRight size={17} /></div><div className="step-card"><span className="step-number">02</span><div className="step-icon icon-yellow"><Zap size={22} /></div><h3>Find a possible match</h3><p>Browse nearby reports or let a helpful lead catch your eye. Keep personal details private.</p><Link to="/browse">Browse the community <ArrowUpRight size={14} /></Link></div><div className="step-connector">············· <ArrowRight size={17} /></div><div className="step-card"><span className="step-number">03</span><div className="step-icon icon-blue"><Heart size={22} /></div><h3>Make the happy return</h3><p>Connect securely, confirm it’s yours with a few details, and close the loop together.</p><Link to="/how-it-works">See how it works <ArrowUpRight size={14} /></Link></div></div>
    </section>

    <section className="community-band"><div className="page-width community-inner"><div><span className="eyebrow">A COMMUNITY THAT CARES</span><h2>It’s more than a lost item.<br /><em>It’s someone’s everyday.</em></h2><p>From a house key to a favourite keepsake, every return is a little reminder that people are good.</p><Link to="/register" className="button button-paper">Be part of it <ArrowUpRight size={16} /></Link></div><div className="community-stats"><div><Users size={19} /><strong>2,480<span>+</span></strong><small>kind neighbours</small></div><div><Heart size={19} /><strong>1,306</strong><small>items back home</small></div><div><MapPin size={19} /><strong>1 city</strong><small>many helping hands</small></div><div className="community-sticker"><ShieldCheck size={22} /><span>Here to help,<br />always with care.</span></div></div></div></section>

    <section className="trust-section page-width"><div className="trust-illustration"><div className="trust-circle"><ShieldCheck size={61} strokeWidth={1.35} /></div><span className="trust-spark spark-a">✳</span><span className="trust-spark spark-b">✳</span><span className="trust-tag">good people<br />good neighbours</span></div><div className="trust-copy"><span className="eyebrow">PEACE OF MIND, BUILT IN</span><h2>A little trust goes<br />a <em>long way.</em></h2><p>Fyndo gives our community a safer way to help. Your phone number stays private, and a few thoughtful questions help make sure things get back to the right person.</p><div className="trust-points"><span><ShieldCheck size={17} /> Private by default</span><span><Heart size={17} /> Respectful connections</span></div><Link to="/how-it-works#safety" className="text-link">Our safety promise <ArrowRight size={17} /></Link></div></section>

    <section className="final-cta page-width"><div className="cta-inner"><span className="cta-flower">✳</span><span className="eyebrow">IT TAKES A VILLAGE. OR A REALLY GOOD NEIGHBOUR.</span><h2>Let’s help good things<br /><em>find their way home.</em></h2><div className="cta-actions"><Link to="/report/lost" className="button button-primary button-large">I lost something <ArrowUpRight size={17} /></Link><Link to="/report/found" className="button button-outline button-large">I found something <ArrowUpRight size={17} /></Link></div></div></section>
  </>
}
