import { useEffect, useState } from 'react'
import { PackageOpen } from 'lucide-react'
import { api, apiOrigin } from '../api/client'

interface ReportImageProps {
  src?: string | null
  alt: string
  className?: string
  placeholderClassName?: string
  iconSize?: number
}

function mediaRequestPath(source: string) {
  try {
    const image = new URL(source, apiOrigin)
    const apiBase = new URL(import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1', window.location.origin)
    const mediaPrefix = `${apiBase.pathname.replace(/\/$/, '')}/media/`
    if (image.origin !== apiBase.origin || !image.pathname.startsWith(mediaPrefix)) return null
    const fileName = image.pathname.slice(mediaPrefix.length)
    return fileName && !fileName.includes('/') ? `/media/${encodeURIComponent(decodeURIComponent(fileName))}` : null
  } catch { return null }
}

export function ReportImage({ src, alt, className, placeholderClassName, iconSize = 24 }: ReportImageProps) {
  const [resolved, setResolved] = useState<string | null>(() => src && !mediaRequestPath(src) ? src : null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let active = true
    let objectUrl: string | null = null
    setFailed(false)
    if (!src) { setResolved(null); return () => { active = false } }
    const requestPath = mediaRequestPath(src)
    if (!requestPath) { setResolved(src); return () => { active = false } }
    setResolved(null)
    void api.get<Blob>(requestPath, { responseType: 'blob' }).then(response => {
      objectUrl = URL.createObjectURL(response.data)
      if (active) setResolved(objectUrl)
      else URL.revokeObjectURL(objectUrl)
    }).catch(() => { if (active) setFailed(true) })
    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [src])

  if (!src || failed || !resolved) return <span className={placeholderClassName || 'report-image-placeholder'} aria-label={failed ? 'Photo unavailable' : alt}><PackageOpen size={iconSize} /></span>
  return <img src={resolved} alt={alt} className={className} onError={() => setFailed(true)} />
}
