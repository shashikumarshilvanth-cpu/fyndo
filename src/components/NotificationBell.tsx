import { useCallback, useEffect, useState } from 'react'
import { Bell, CheckCheck, X } from 'lucide-react'
import { Link } from 'react-router-dom'
import { notificationApi } from '../api/services'
import { errorMessage } from '../api/client'
import { useApp } from '../store'
import type { NotificationItem } from '../api/types'

export function NotificationBell() {
  const { user, source } = useApp()
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState<NotificationItem[]>([])
  const [unread, setUnread] = useState(0)
  const [error, setError] = useState('')
  const load = useCallback(async () => {
    if (!user || source !== 'api') return
    try { const feed = await notificationApi.list(); setItems(feed.content); setUnread(feed.unreadCount); setError('') }
    catch (reason) { setError(errorMessage(reason, 'Notifications are unavailable.')) }
  }, [user, source])

  useEffect(() => {
    if (!user || source !== 'api') return
    void load()
    const refresh = () => void load()
    window.addEventListener('fyndo-notifications-refresh', refresh)
    const interval = window.setInterval(load, 45000)
    return () => { window.removeEventListener('fyndo-notifications-refresh', refresh); window.clearInterval(interval) }
  }, [user, source, load])

  const markRead = async (item: NotificationItem) => {
    if (item.read) return
    try {
      await notificationApi.markRead(item.id)
      setItems(current => current.map(value => value.id === item.id ? { ...value, read: true } : value))
      setUnread(value => Math.max(0, value - 1))
    } catch (reason) { setError(errorMessage(reason, 'Could not update that notification.')) }
  }

  if (!user || source !== 'api') return null
  return <div className="notification-wrap">
    <button className={`notification-trigger ${open ? 'active' : ''}`} onClick={() => { setOpen(value => !value); if (!open) void load() }} aria-label={`Notifications${unread ? `, ${unread} unread` : ''}`} aria-expanded={open}>
      <Bell size={18} />{unread > 0 && <span className="notification-count">{unread > 9 ? '9+' : unread}</span>}
    </button>
    {open && <div className="notification-popover"><div className="notification-popover-head"><div><strong>Notifications</strong><small>{unread ? `${unread} new` : 'You’re all caught up'}</small></div><div>{unread > 0 && <button onClick={async () => { await notificationApi.markAllRead(); setItems(current => current.map(item => ({ ...item, read: true }))); setUnread(0) }} aria-label="Mark all read"><CheckCheck size={16} /></button>}<button onClick={() => setOpen(false)} aria-label="Close notifications"><X size={16} /></button></div></div>
      {error && <p className="notification-error">{error}</p>}{items.length ? <div className="notification-list">{items.map(item => <Link to={item.targetPath || '/dashboard'} key={item.id} className={`notification-item ${item.read ? '' : 'unread'}`} onClick={() => { void markRead(item); setOpen(false) }}><span className={`notification-dot ${item.type.toLowerCase()}`} /><span><strong>{item.title}</strong><small>{item.message}</small><em>{new Date(item.createdAt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })}</em></span></Link>)}</div> : !error && <p className="notification-empty">New report updates and possible matches will show here.</p>}
    </div>}
  </div>
}
