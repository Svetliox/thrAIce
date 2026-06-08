import {useState} from 'react'
import {Outlet} from 'react-router-dom'
import {useAdminAuth} from '../auth/useAdminAuth'

/** Minimal chrome for global (non-project) routes such as the projects dashboard. */
export function GlobalShell() {
  const auth = useAdminAuth()
  const [busy, setBusy] = useState(false)

  return (
    <div className="AppShell">
      <header className="TopBar">
        <div className="TopBar__brand">
          <div className="TopBar__logo" aria-hidden>
            T
          </div>
          <div className="TopBar__title">
            <div className="TopBar__product">ThrAIce</div>
            <div className="TopBar__subtitle">Control Plane</div>
          </div>
        </div>
        <div className="TopBar__meta">
          <div className="AdminAccess">
            <span className={`Badge ${auth.isAuthenticated ? 'Badge--ok' : 'Badge--warn'}`}>
              {auth.principal?.displayName ?? 'Admin'}
            </span>
            {auth.isAuthenticated ? (
              <button
                type="button"
                className="Button Button--secondary"
                disabled={busy}
                onClick={async () => {
                  setBusy(true)
                  try {
                    await auth.logout()
                  } finally {
                    setBusy(false)
                  }
                }}
              >
                Logout
              </button>
            ) : null}
          </div>
        </div>
      </header>
      <main className="AppShell__content">
        <Outlet />
      </main>
    </div>
  )
}

