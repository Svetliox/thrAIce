import {type FormEvent, useState} from 'react'
import type {Location} from 'react-router-dom'
import {Navigate, useLocation, useNavigate} from 'react-router-dom'
import {DataState} from '../components/DataState'
import {useAdminAuth} from '../../auth/useAdminAuth'

type LoginLocationState = {
  from?: Location
}

export function LoginPage() {
  const auth = useAdminAuth()
  const location = useLocation()
  const navigate = useNavigate()

  const from = (location.state as LoginLocationState | null)?.from?.pathname ?? '/'

  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    auth.clearError()
    setBusy(true)

    try {
      await auth.login({ username, password })
      navigate(from, { replace: true })
    } finally {
      setBusy(false)
    }
  }

  if (auth.isRestoring) {
    return <DataState state="loading" title="Restoring admin session" description="Checking your control-plane access token." />
  }

  if (auth.isAuthenticated) {
    return <Navigate to={from} replace />
  }

  return (
    <main className="LoginPage">
      <section className="LoginPage__card Card" aria-labelledby="login-title">
        <h1 id="login-title">Admin sign in</h1>
        <p className="muted">Use your admin credentials to access the control plane.</p>

        <form className="stack-sm" onSubmit={handleSubmit}>
          <div className="Field">
            <label className="Field__label" htmlFor="login-username">
              Username
            </label>
            <input
              id="login-username"
              name="username"
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              autoComplete="username"
              required
            />
          </div>

          <div className="Field">
            <label className="Field__label" htmlFor="login-password">
              Password
            </label>
            <input
              id="login-password"
              name="password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="current-password"
              required
            />
          </div>

          {auth.error ? (
            <div className="error" role="alert" aria-live="polite">
              {auth.error}
            </div>
          ) : null}

          <button type="submit" className="Button" disabled={busy}>
            {busy ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      </section>
    </main>
  )
}


