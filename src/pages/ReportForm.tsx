import { useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { ArrowLeft, ArrowRight, Check, ImagePlus, Info, MapPin, ShieldCheck, Trash2, UploadCloud } from 'lucide-react'
import { useApp } from '../store'
import { errorMessage } from '../api/client'
import { EmptyState } from '../components/ItemCard'

interface ReportFields { title: string; category: string; description: string; color: string; brand: string; characteristics: string; location: string; landmark: string; city: string; date: string; time: string; identifying: string; itemStatus: string }
const today = new Date().toISOString().slice(0, 10)

function prepareImage(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onerror = () => reject(new Error('Could not read that image.'))
    reader.onload = () => {
      const image = new Image()
      image.onerror = () => reject(new Error('That file is not a readable image.'))
      image.onload = () => {
        const scale = Math.min(1, 1000 / Math.max(image.width, image.height))
        const canvas = document.createElement('canvas')
        canvas.width = Math.round(image.width * scale); canvas.height = Math.round(image.height * scale)
        canvas.getContext('2d')?.drawImage(image, 0, 0, canvas.width, canvas.height)
        resolve(canvas.toDataURL('image/jpeg', 0.76))
      }
      image.src = String(reader.result)
    }
    reader.readAsDataURL(file)
  })
}

export default function ReportForm() {
  const { type = 'lost' } = useParams()
  const kind = type === 'found' ? 'found' : 'lost'
  const found = kind === 'found'
  const { addReport, categoryOptions, cityOptions, source, user } = useApp()
  const navigate = useNavigate()
  const [step, setStep] = useState(1)
  const [image, setImage] = useState('')
  const [imageName, setImageName] = useState('')
  const [imageError, setImageError] = useState('')
  const [submitError, setSubmitError] = useState('')
  const [uploading, setUploading] = useState(false)
  const fileInput = useRef<HTMLInputElement>(null)
  const { register, handleSubmit, trigger, formState: { errors, isSubmitting } } = useForm<ReportFields>({ defaultValues: { category: '', city: 'Bidar', date: today, time: '', itemStatus: 'Safe with me' }, mode: 'onTouched' })

  const onFile = async (file?: File) => {
    if (!file) return
    if (!file.type.startsWith('image/')) { setImageError('Please choose an image file.'); return }
    if (file.size > 8 * 1024 * 1024) { setImageError('Choose an image under 8 MB.'); return }
    setUploading(true); setImageError('')
    try { setImage(await prepareImage(file)); setImageName(file.name) } catch { setImageError('We couldn’t prepare that image. Try another file.') }
    finally { setUploading(false) }
  }

  const goNext = async () => {
    const fields: (keyof ReportFields)[][] = [['title', 'category', 'description'], [], ['location', 'date']]
    const valid = await trigger(fields[step - 1])
    if (valid && (step !== 2 || !found || image)) { setStep(s => Math.min(3, s + 1)); window.scrollTo({ top: 0, behavior: 'smooth' }) }
    else if (step === 2 && found && !image) setImageError('Add a photo so the finder can keep the item safe for its owner.')
  }

  const onSubmit = handleSubmit(async values => {
    if (found && !image) { setStep(2); setImageError('Add a photo so the finder can keep the item safe for its owner.'); return }
    setSubmitError('')
    try {
      const id = await addReport({ kind, title: values.title.trim(), category: values.category, description: values.description.trim(), location: values.location.trim(), city: values.city, date: values.date, time: values.time || undefined, image, identifying: values.identifying?.trim() || undefined, color: values.color?.trim() || undefined, brand: values.brand?.trim() || undefined, landmark: values.landmark?.trim() || undefined, characteristics: values.characteristics?.trim() || undefined, itemStatus: found ? values.itemStatus : undefined })
      navigate(`/items/${id}`, { state: { created: true } })
    } catch (error) {
      setSubmitError(errorMessage(error, 'We couldn’t share your report. Please try again.'))
    }
  })

  const headings = found ? ['What did you find?', 'Add a photo and details', 'Where and when?'] : ['What are you missing?', 'Add a photo and details', 'Where and when?']
  const handleFormSubmit = (event: FormEvent<HTMLFormElement>) => { if (step < 3) { event.preventDefault(); void goNext() } else void onSubmit(event) }
  if (source === 'loading') return <div className="page-width report-page"><EmptyState title="Checking your sign-in" detail="Just a moment while we prepare your report form." /></div>
  if (source === 'offline') return <div className="page-width report-page"><EmptyState title="The Fyndo API is unavailable" detail="Reconnect to the API, then reload this page to share your report." action={<Link to="/" className="button button-outline">Back to home</Link>} /></div>
  if (!user) return <div className="page-width report-page"><EmptyState title="Sign in to share a report" detail="A Fyndo account keeps your report and possible matches connected to you." action={<><Link to="/login" className="button button-primary">Log in</Link><Link to="/register" className="button button-outline">Create account</Link></>} /></div>
  return <div className="report-page page-width">
    <button className="back-link report-back" onClick={() => step > 1 ? setStep(s => s - 1) : navigate(-1)}><ArrowLeft size={16} /> {step > 1 ? 'Previous step' : 'Back'}</button>
    <div className="report-layout"><aside className="report-sidebar"><span className="eyebrow">LET’S GET IT BACK</span><h1>{found ? <>A good find<br /><em>deserves a return.</em></> : <>Let’s find your<br /><em>missing something.</em></>}</h1><p>{found ? 'A few details can help a neighbour get a much loved item back where it belongs.' : 'Share the details privately with Fyndo. We’ll look for a possible match without publishing your report.'}</p><div className="report-help"><ShieldCheck size={19} /><span><strong>Your details stay private.</strong><br />Your reports are private to you. Fyndo only shares a safe possible-match summary with you.</span></div><div className="report-sidebar-art"><span>{found ? 'little acts<br />go a long way' : 'good things<br />come back'}</span><div className="report-art-mark">✳</div></div></aside>
      <div className="form-panel"><div className="form-progress"><div className="progress-label"><span>REPORT {found ? 'FOUND' : 'LOST'}</span><span>STEP {step} OF 3</span></div><div className="progress-track">{[1, 2, 3].map(n => <span key={n} className={step >= n ? 'complete' : ''} />)}</div><h2>{headings[step - 1]}</h2><p className="form-intro">{step === 1 ? 'Start with the basics. The more specific, the better.' : step === 2 ? 'Help the right person recognise it at a glance.' : 'The last details help narrow down the search.'}</p></div>
        <form onSubmit={handleFormSubmit} noValidate>
          {step === 1 && <div className="form-step">
            <label className="field-label">Item name <span>*</span><input autoFocus placeholder={found ? 'e.g. Silver wristwatch' : 'e.g. Blue canvas backpack'} {...register('title', { required: 'Please give the item a name.', minLength: { value: 3, message: 'Add a little more detail.' }, maxLength: { value: 70, message: 'Keep the name under 70 characters.' } })} />{errors.title && <small className="field-error">{errors.title.message}</small>}</label>
            <label className="field-label">Category <span>*</span><select {...register('category', { required: 'Choose the closest category.' })}><option value="" disabled>Select a category</option>{categoryOptions.slice(1).map(option => <option key={option}>{option}</option>)}</select>{errors.category && <small className="field-error">{errors.category.message}</small>}</label>
            <div className="two-fields"><label className="field-label">Colour <span className="optional">OPTIONAL</span><input placeholder="e.g. Black" {...register('color')} /></label><label className="field-label">Brand <span className="optional">OPTIONAL</span><input placeholder="If known" {...register('brand')} /></label></div>
            <label className="field-label">A short description <span>*</span><textarea rows={4} placeholder={found ? 'Describe the item without sharing its private identifying details.' : 'What does it look like? Is there anything distinctive?'} {...register('description', { required: 'Add a short description.', minLength: { value: 15, message: 'Please share a little more detail (at least 15 characters).' }, maxLength: { value: 500, message: 'Please keep the description under 500 characters.' } })} />{errors.description && <small className="field-error">{errors.description.message}</small>}<small className="field-hint">Leave one private detail out so an owner can use it to verify a claim.</small></label>
          </div>}
          {step === 2 && <div className="form-step"><div className="field-label">Item photo <span className="optional">{found ? 'REQUIRED' : 'OPTIONAL'}</span></div><input ref={fileInput} className="visually-hidden" type="file" accept="image/*" onChange={e => void onFile(e.target.files?.[0])} />{image ? <div className="upload-preview"><img src={image} alt="Preview of uploaded item" /><div className="upload-file-info"><ImagePlus size={17} /><span><strong>{imageName || 'Item photo'}</strong><small>{found ? 'Stored privately for matching' : 'Ready to include in your report'}</small></span><button type="button" onClick={() => { setImage(''); setImageName('') }} aria-label="Remove photo"><Trash2 size={16} /></button></div><button className="replace-photo" type="button" onClick={() => fileInput.current?.click()}>Choose a different photo</button></div> : <button type="button" className={`upload-zone ${uploading ? 'uploading' : ''}`} onClick={() => fileInput.current?.click()} onDragOver={e => e.preventDefault()} onDrop={e => { e.preventDefault(); void onFile(e.dataTransfer.files[0]) }}><span className="upload-icon"><UploadCloud size={22} /></span><strong>{uploading ? 'Preparing your photo…' : 'Drop a photo here, or choose one'}</strong><small>JPG, PNG or WEBP · Up to 8 MB</small></button>}{imageError && <small className="field-error">{imageError}</small>}<div className="photo-tip"><Info size={16} /><p>{found ? 'Your found-item photo stays private. A matched owner can access it after you approve their claim.' : 'Adding a photo to a lost report is optional. Avoid showing private details like a full address or card number.'}</p></div><label className="field-label">Distinctive characteristics <span className="optional">OPTIONAL</span><textarea rows={3} placeholder="Shape, wear, marks or other physical details" {...register('characteristics')} /></label><label className="field-label">Private identifying details <span className="optional">OPTIONAL</span><textarea rows={3} placeholder="Keep a detail back to verify the rightful owner" {...register('identifying')} /></label></div>}
          {step === 3 && <div className="form-step"><label className="field-label">{found ? 'Where did you find it?' : 'Where did you last see it?'} <span>*</span><div className="field-with-icon"><MapPin size={17} /><input placeholder="Area, landmark or nearby street" {...register('location', { required: 'Add a nearby place to help narrow the search.', minLength: { value: 3, message: 'Please add a little location detail.' } })} /></div>{errors.location && <small className="field-error">{errors.location.message}</small>}<small className="field-hint">A nearby landmark is enough. Skip a home address.</small></label><label className="field-label">Nearby landmark <span className="optional">OPTIONAL</span><input placeholder="e.g. Main gate or bus stop entrance" {...register('landmark')} /></label>{cityOptions.length > 1 && <label className="field-label">City<select {...register('city')}>{cityOptions.map(city => <option key={city}>{city}</option>)}</select></label>}<div className="two-fields"><label className="field-label">Date <span>*</span><input type="date" max={today} {...register('date', { required: 'Select a date.', max: { value: today, message: 'The date can’t be in the future.' } })} />{errors.date && <small className="field-error">{errors.date.message}</small>}</label><label className="field-label">Approx. time <span className="optional">OPTIONAL</span><input type="time" {...register('time')} /></label></div>{found && <label className="field-label">Current item status<select {...register("itemStatus")}><option>Safe with me</option><option>Left with a trusted place</option><option>Waiting to be collected</option></select></label>}<div className="location-reminder"><MapPin size={16} /><p><strong>Keep it approximate.</strong><br />Found locations and item details stay private until an owner claim is approved.</p></div></div>}
          {submitError && <div className="report-submit-error">{submitError}{submitError.toLowerCase().includes('sign in') || submitError.toLowerCase().includes('authentication') ? <> <Link to="/login">Log in to continue.</Link></> : null}</div>}
          <div className="form-actions">{step < 3 ? <button type="button" className="button button-primary form-next" onClick={() => void goNext()}>Continue <ArrowRight size={17} /></button> : <button type="submit" disabled={isSubmitting} className="button button-primary form-next">{isSubmitting ? 'Sharing report…' : `Share ${found ? 'found' : 'lost'} report`} {!isSubmitting && <ArrowRight size={17} />}</button>}<span><Check size={14} /> Free to post. Always.</span></div>
        </form>
      </div></div>
  </div>
}
