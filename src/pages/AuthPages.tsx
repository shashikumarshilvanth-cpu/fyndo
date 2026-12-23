import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { ArrowLeft, ArrowRight, Eye, EyeOff, HeartHandshake, LockKeyhole, Mail, ShieldCheck, Sparkles, UserRound } from 'lucide-react'
import { Brand } from '../components/SiteLayout'
import { useApp } from '../store'
import { errorMessage } from '../api/client'

interface AuthFields { name: string; email: string; password: string; confirm: string }

export default function AuthPages() {
  const path = useLocation().pathname
  const navigate = useNavigate()
  const { login, registerAccount, updateProfile, user, userEmail } = useApp()
  const [showPassword, setShowPassword] = useState(false)
  const [sent, setSent] = useState(false)
  const [authError, setAuthError] = useState('')
  const mode = path === '/register' ? 'register' : path === '/forgot-password' ? 'forgot' : path === '/profile-setup' ? 'setup' : 'login'
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<AuthFields>({ defaultValues: { name: mode === 'setup' ? user || '' : '', email: mode === 'setup' ? userEmail : '', password: '', confirm: '' }, mode: 'onTouched' })
  const onSubmit = handleSubmit(async values => {
    setAuthError('')
    if (mode === 'forgot') { await new Promise(resolve => setTimeout(resolve, 350)); setSent(true); return }
    try {
      if (mode === 'register') await registerAccount(values.name.trim(), values.email.trim(), values.password)
      else if (mode === 'setup') await updateProfile(values.name.trim(), userEmail)
      else await login(values.email.trim(), values.password)
      navigate('/dashboard', { state: { welcome: mode === 'register' } })
    } catch (error) {
      setAuthError(errorMessage(error, 'We couldn’t sign you in. Please try again.'))
    }
  })

  const titles = mode === 'register' ? ['A little neighbourly help.', 'Create your account'] : mode === 'forgot' ? ['Let’s get you back in.', 'Reset your password'] : mode === 'setup' ? ['Make yourself at home.', 'Your profile'] : ['Good to see you.', 'Welcome back']
  return <div className="auth-page">
    <div className="auth-brand-mobile"><Brand /></div>
    <div className="auth-panel"><Link to="/" className="auth-back"><ArrowLeft size={16} /> Back to Fyndo</Link><div className="auth-content"><div className="auth-emblem"><HeartHandshake size={22} /></div><span className="eyebrow">{mode === 'register' ? 'JOIN THE BIDAR COMMUNITY' : mode === 'forgot' ? 'WE’LL HELP YOU BACK IN' : mode === 'setup' ? 'JUST A FEW DETAILS' : 'GOOD TO HAVE YOU BACK'}</span><h1>{titles[0]}</h1><p className="auth-lede">{mode === 'register' ? 'A kinder way to find the things that matter.' : mode === 'forgot' ? 'Enter the email you signed up with and we’ll send you a reset link.' : mode === 'setup' ? 'A name and a photo help make this community feel a little friendlier.' : 'Let’s see what the neighbourhood can help with today.'}</p>
      {mode === 'forgot' && sent ? <div className="auth-success"><span><Mail size={20} /></span><h2>Check your inbox.</h2><p>If there’s an account for that email, you’ll find a reset link there shortly.</p><Link className="button button-primary" to="/login">Back to log in <ArrowRight size={16} /></Link></div> : <form className="auth-form" onSubmit={onSubmit} noValidate>
        {(mode === 'register' || mode === 'setup') && <label className="field-label">Your name <span>*</span><div className="field-with-icon"><UserRound size={17} /><input autoComplete="name" placeholder="What should we call you?" {...register('name', { required: 'Please enter your name.', minLength: { value: 2, message: 'Please enter at least 2 characters.' } })} /></div>{errors.name && <small className="field-error">{errors.name.message}</small>}</label>}
        {mode !== 'setup' && <label className="field-label">Email address <span>*</span><div className="field-with-icon"><Mail size={17} /><input type="email" autoComplete="email" placeholder="you@example.com" {...register('email', { required: 'Please enter your email.', pattern: { value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/, message: 'Enter a valid email address.' } })} /></div>{errors.email && <small className="field-error">{errors.email.message}</small>}</label>}
        {(mode === 'login' || mode === 'register') && <label className="field-label">Password <span>*</span><div className="field-with-icon password-field"><LockKeyhole size={17} /><input type={showPassword ? 'text' : 'password'} autoComplete={mode === 'register' ? 'new-password' : 'current-password'} placeholder={mode === 'register' ? 'At least 8 characters' : 'Your password'} {...register('password', { required: 'Please enter a password.', minLength: { value: 8, message: 'Use at least 8 characters.' } })} /><button type="button" onClick={() => setShowPassword(v => !v)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div>{errors.password && <small className="field-error">{errors.password.message}</small>}</label>}
        {mode === 'register' && <label className="field-label">Confirm password <span>*</span><div className="field-with-icon"><LockKeyhole size={17} /><input type="password" autoComplete="new-password" placeholder="Enter your password again" {...register('confirm', { required: 'Please confirm your password.', validate: (value, values) => value === values.password || 'Those passwords don’t match.' })} /></div>{errors.confirm && <small className="field-error">{errors.confirm.message}</small>}</label>}
        {mode === 'login' && <div className="auth-form-row"><label className="remember-box"><input type="checkbox" /> Remember me</label><Link to="/forgot-password">Forgot password?</Link></div>}
        {authError && <div className="auth-error">{authError}</div>}
        <button disabled={isSubmitting} className="button button-primary auth-submit">{isSubmitting ? 'One moment…' : mode === 'register' ? 'Create your account' : mode === 'forgot' ? 'Send reset link' : mode === 'setup' ? 'Save my profile' : 'Log in'} {!isSubmitting && <ArrowRight size={17} />}</button>
        <p className="auth-privacy"><ShieldCheck size={15} /> Your contact details are always private.</p>
      </form>}
      {mode === 'login' && <p className="auth-switch">New around here? <Link to="/register">Join the community <ArrowRight size={14} /></Link></p>}
      {mode === 'register' && <p className="auth-switch">Already part of Fyndo? <Link to="/login">Log in <ArrowRight size={14} /></Link></p>}
      {mode === 'setup' && <p className="auth-switch">You can always update this later in <Link to="/dashboard">your settings <ArrowRight size={14} /></Link></p>}
      <div className="auth-footer"><span>Good things come back around.</span><span>Made for Bidar <Sparkles size={13} /></span></div>
    </div></div>
    <div className="auth-art"><div className="auth-art-photo"><img src="https://images.unsplash.com/photo-1520975958225-5f61f44e1c50?auto=format&fit=crop&w=1200&q=85" onError={event => { event.currentTarget.src = 'https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&w=1200&q=85' }} alt="Soft evening light over a calm neighbourhood" /></div><div className="auth-art-overlay"><div className="auth-art-mark"><HeartHandshake size={25} /><span>fyndo<span className="brand-dot">.</span></span></div><div><span className="auth-art-quote">“The best part of<br />a small town? Someone<br />always knows someone.”</span><div className="auth-art-byline"><span className="live-dot" /> Neighbourly, by nature.</div></div><div className="auth-art-prompt"><span>✳</span><p>Little things<br />bring us together.</p></div></div></div>
  </div>
}
