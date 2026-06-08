import {useState} from 'react'
import {NavLink, Outlet} from 'react-router-dom'
import {useAdminAuth} from '../../auth/useAdminAuth'

function AdminStatusPanel() {
  const auth = useAdminAuth()
  const [busy, setBusy] = useState(false)

  async function handleLogout() {
    setBusy(true)
    try {
      await auth.logout()
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="AdminAccess">
      <span className={`Badge ${auth.isAuthenticated ? 'Badge--ok' : 'Badge--warn'}`}>
        {auth.isAuthenticated ? `Admin: ${auth.principal?.displayName ?? 'connected'}` : 'Admin: missing'}
      </span>

      {auth.isAuthenticated ? (
        <button type="button" className="Button Button--secondary" disabled={busy} onClick={handleLogout}>
          Logout
        </button>
      ) : null}
    </div>
  )
}

function TopBar() {
  return (
    <header className="TopBar">
      <div className="TopBar__brand">
        <div className="TopBar__logo" aria-hidden>
          T
        </div>
        <div className="TopBar__title">
          <div className="TopBar__product">Thraice</div>
          <div className="TopBar__subtitle">Control Plane</div>
        </div>
      </div>

      <div className="TopBar__meta">
        <AdminStatusPanel />
      </div>
    </header>
  )
}

function SideNav() {
  const linkClass = ({ isActive }: { isActive: boolean }) =>
    isActive ? 'SideNav__link SideNav__link--active' : 'SideNav__link'

  return (
    <nav className="SideNav" aria-label="Primary">
      <div className="SideNav__group" aria-label="Control">
        <div className="SideNav__groupTitle">Control</div>
        <NavLink to="/agents" className={linkClass}>
          Agents
        </NavLink>
        <NavLink to="/tools" className={linkClass}>
          Tools
        </NavLink>
        <NavLink to="/policies" className={linkClass}>
          Policies
        </NavLink>
      </div>

      <div className="SideNav__group" aria-label="Execution">
        <div className="SideNav__groupTitle">Execution</div>
        <NavLink to="/playground" className={linkClass}>
          Playground
        </NavLink>
      </div>

      <div className="SideNav__group" aria-label="Observability">
        <div className="SideNav__groupTitle">Observability</div>
        <NavLink to="/audit" className={linkClass}>
          Audit
        </NavLink>
        <NavLink to="/" end className={linkClass}>
          Overview
        </NavLink>
      </div>
    </nav>
  )
}

export function AppShell() {
  return (
    <div className="AppShell">
      <TopBar />
      <div className="AppShell__main">
        <SideNav />
        <main className="AppShell__content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
