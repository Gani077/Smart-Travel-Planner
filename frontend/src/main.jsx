import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { HashRouter, Routes, Route, Link, Navigate } from 'react-router-dom'
import { LogOut, CheckCircle2 } from 'lucide-react'
import { setToken, api } from './api'
import { Brand } from './common'
import Auth from './Auth'
import Trips from './Trips'
import Detail from './Detail'
import './style.css'

function App() {
  const [session, setSession] = useState(null)
  const [expired, setExpired] = useState(false)
  const [notice, notify] = useState('')
  function login(data) {
    setToken(data.token)
    setExpired(false)
    setSession(data)
  }
  async function tryDemo() {
    const { session, tripId } = await api.post('/auth/demo')
    window.location.hash = '/trips/' + tripId + '/expenses'
    login({ ...session, demo: true, name: 'Goa demo' })
  }
  function logout(expired = false) {
    setToken(null)
    setSession(null)
    setExpired(expired)
    notify('')
    window.location.hash = '/'
  }
  useEffect(() => {
    if (!session) return
    const expire = () => logout(true)
    const timer = setTimeout(expire, session.expiresAt - Date.now())
    window.addEventListener('expired', expire)
    return () => {
      clearTimeout(timer)
      window.removeEventListener('expired', expire)
    }
  }, [session])
  useEffect(() => {
    if (!notice) return
    const timer = setTimeout(() => notify(''), 3200)
    return () => clearTimeout(timer)
  }, [notice])
  if (!session) return <Auth tryDemo={tryDemo} onLogin={login} expired={expired} />
  return (
    <>
      <header>
        <div className="wrap row">
          <Link to="/">
            <Brand />
          </Link>
          <div className="flex items-center gap-4">
            <span className="username">{session.name}</span>
            <button className="secondary" onClick={() => logout()}>
              <LogOut size={17} />
              {session.demo ? 'Exit demo' : 'Sign out'}
            </button>
          </div>
        </div>
      </header>
      <main className="wrap content">
        {session.demo && (
          <div className="demo-banner">
            <span>
              <b>Goa demo</b> · Changes reset when you leave.
            </span>
            <button className="link" onClick={() => logout()}>
              Sign in for private trips
            </button>
          </div>
        )}
        <Routes>
          <Route path="/" element={<Trips notify={notify} />} />
          <Route path="/trips/:id/*" element={<Detail notify={notify} />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      {notice && (
        <div className="toast" role="status">
          <CheckCircle2 size={18} />
          {notice}
        </div>
      )}
    </>
  )
}
createRoot(document.getElementById('root')).render(
  <HashRouter>
    <App />
  </HashRouter>,
)
