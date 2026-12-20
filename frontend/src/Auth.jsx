import { useState } from 'react'
import {
  ArrowRight,
  ArrowLeft,
  Eye,
  EyeOff,
  Mail,
  LockKeyhole,
  UserRound,
  MapPin,
  Luggage,
} from 'lucide-react'
import { api } from './api'
import { Brand, Field, Form, blank, useForm } from './common'

const views = [
  ['goa', 'Goa, India'],
  ['manarola', 'Manarola, Italy'],
  ['moraine', 'Moraine Lake, Canada'],
]

function Destination() {
  const [index, show] = useState(0)
  const [photo, place] = views[index]
  return (
    <section className="destination" style={{ backgroundImage: 'url(/' + photo + '.jpg)' }}>
      <Brand />
      <div className="caption">
        <h1>Smart Travel Planner and Budget Management System</h1>
        <p>Plan your days, track expenses and split bills with friends.</p>
      </div>
      <div className="row photo-controls">
        <span aria-live="polite" className="flex items-center gap-2">
          <MapPin size={18} />
          {place}
        </span>
        <div className="flex gap-3">
          <button
            aria-label="Previous destination"
            onClick={() => show((index + views.length - 1) % views.length)}
          >
            <ArrowLeft size={18} />
          </button>
          <button aria-label="Next destination" onClick={() => show((index + 1) % views.length)}>
            <ArrowRight size={18} />
          </button>
        </div>
      </div>
    </section>
  )
}

export function Credentials({ register, onLogin }) {
  const [confirmation, setConfirmation] = useState('')
  const [checked, setChecked] = useState(false)
  const [show, toggle] = useState(false)
  const [form, bind] = useForm({ email: '', password: '', ...(register ? { name: '' } : {}) })
  const mismatch = register && confirmation !== form.password
  async function submit() {
    if (register && blank(form.name)) throw new Error('Enter your name.')
    if (blank(form.password) || new TextEncoder().encode(form.password).length > 72)
      throw new Error('Use a nonblank password of at most 72 bytes.')
    if (mismatch) {
      setChecked(true)
      return
    }
    const session = await api.post(register ? '/auth/register' : '/auth/login', form)
    onLogin(session)
  }
  return (
    <Form label={register ? 'Create account' : 'Sign in'} submit={submit} icon={ArrowRight}>
      {register && (
        <Field
          label="Full name"
          icon={UserRound}
          autoComplete="name"
          maxLength={80}
          placeholder="Your name"
          {...bind('name')}
        />
      )}
      <Field
        label="Email address"
        icon={Mail}
        type="email"
        autoComplete="email"
        maxLength={254}
        placeholder="you@example.com"
        {...bind('email')}
      />
      <div className="password">
        <Field
          label="Password"
          icon={LockKeyhole}
          type={show ? 'text' : 'password'}
          minLength={register ? 8 : 1}
          maxLength={72}
          autoComplete={register ? 'new-password' : 'current-password'}
          placeholder={register ? 'At least 8 characters' : 'Enter your password'}
          {...bind('password')}
        />
        <button
          className="icon"
          type="button"
          aria-label={show ? 'Hide password' : 'Show password'}
          onClick={() => toggle(!show)}
        >
          {show ? <EyeOff size={19} /> : <Eye size={19} />}
        </button>
      </div>
      {register && (
        <div>
          <Field
            label="Confirm password"
            icon={LockKeyhole}
            type="password"
            maxLength={72}
            autoComplete="new-password"
            placeholder="Re-enter your password"
            value={confirmation}
            set={setConfirmation}
            onBlur={() => setChecked(true)}
            aria-invalid={checked && mismatch}
            aria-describedby={checked && mismatch ? 'password-error' : undefined}
          />
          {checked && mismatch && (
            <p id="password-error" className="error" role="alert">
              Passwords do not match. Please re-enter your password.
            </p>
          )}
        </div>
      )}
    </Form>
  )
}

export default function Auth({ onLogin, expired, tryDemo }) {
  const guest = import.meta.env.VITE_GUEST_ONLY === 'true'
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState('')
  async function start() {
    setBusy(true)
    fail('')
    try {
      await tryDemo()
    } catch (err) {
      fail(err.message)
    } finally {
      setBusy(false)
    }
  }
  const [register, setMode] = useState(false)
  return (
    <main className="auth">
      <Destination />
      <section className="access">
        <div className="auth-form">
          <h2>{guest ? 'Goa demo' : register ? 'Create your account' : 'Welcome back'}</h2>
          <p>
            {guest ? 'Explore the planner with sample data. Changes are temporary. Use sample details only.' : register ? 'Start planning your first trip.' : 'Sign in to manage your trips and expenses.'}
          </p>
          {expired && !register && (
            <p role="alert" className="error">
              Your session expired. Please sign in again.
            </p>
          )}
          {!guest && <>
          <Credentials key={String(register)} register={register} onLogin={onLogin} />
          <div className="switch">
            {register ? 'Already have an account?' : 'New to Smart Travel?'}{' '}
            <button className="link" onClick={() => setMode(!register)}>
              {register ? 'Sign in' : 'Create account'}
            </button>
          </div>
          </>}
          {!register && (
            <>
              {!guest && <div className="divider">or</div>}
              <button className="secondary w-full" onClick={start} disabled={busy}>
                <Luggage size={19} />
                Try the Goa demo
              </button>
              {error && <p className="error" role="alert">{error}</p>}
              <p className="sub">{guest ? 'Java Spring Boot · MySQL 8.4' : 'No sign-in needed. Demo changes are temporary.'}</p>
            </>
          )}
        </div>
      </section>
    </main>
  )
}
