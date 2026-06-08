import {useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import {NavLink, Outlet, useParams} from 'react-router-dom'
import {useAdminAuth} from '../auth/useAdminAuth'
import {listProjects} from '../api/thraice'
import {useProjects} from '../projects/projectContext'
import {useExitProject, useSwitchProject} from '../projects/switchProjectContext'
import {queryKeys} from '../shared/queryKeys'

const NAV_ITEMS: Array<{ to: string; label: string; end?: boolean; group: string }> = [
  { to: 'overview', label: 'Overview', group: 'Overview' },
  { to: 'agents', label: 'Agents', group: 'Identity & Access' },
  { to: 'roles', label: 'Roles', group: 'Identity & Access' },
  { to: 'policies', label: 'Policies', group: 'Identity & Access' },
  { to: 'tools', label: 'Tools', group: 'Resources' },
  { to: 'audit', label: 'Audit Events', group: 'Observability' },
]

function ProjectSwitcher() {
  const { activeProjectId } = useProjects()
  const switchProject = useSwitchProject()
  const exitProject = useExitProject()
  const [open, setOpen] = useState(false)
  const projectsQ = useQuery({
    queryKey: queryKeys.projects({ page: 0, size: 200 }),
    queryFn: () => listProjects({ page: 0, size: 200 }),
  })

  const projects = projectsQ.data?.content ?? []
  const activeProject = projects.find((p) => p.projectId === activeProjectId) ?? null

  return (
    <div className="ProjectSwitcher">
      <button
        type="button"
        className="ProjectSwitcher__trigger"
        onClick={() => setOpen((v) => !v)}
        aria-haspopup="listbox"
        aria-expanded={open}
      >
        <span className="ProjectSwitcher__kicker">Project</span>
        <span className="ProjectSwitcher__name">{activeProject?.name ?? 'Select project'}</span>
        <span aria-hidden>▾</span>
      </button>

      {open ? (
        <>
          <div className="ProjectSwitcher__overlay" onClick={() => setOpen(false)} />
          <div className="ProjectSwitcher__menu" role="listbox" aria-label="Switch project">
            <div className="ProjectSwitcher__menuTitle">Switch project</div>
            {projects.map((p) => (
              <button
                key={p.projectId}
                type="button"
                role="option"
                aria-selected={p.projectId === activeProject?.projectId}
                className={
                  p.projectId === activeProject?.projectId
                    ? 'ProjectSwitcher__item ProjectSwitcher__item--active'
                    : 'ProjectSwitcher__item'
                }
                onClick={() => {
                  setOpen(false)
                  switchProject(p.projectId)
                }}
              >
                <span>{p.name}</span>
                {p.status !== 'ACTIVE' ? <span className="Pill Pill--warn">{p.status}</span> : null}
              </button>
            ))}
            <button
              type="button"
              className="ProjectSwitcher__item ProjectSwitcher__item--exit"
              onClick={() => {
                setOpen(false)
                exitProject()
              }}
            >
              All projects…
            </button>
          </div>
        </>
      ) : null}
    </div>
  )
}

function AdminStatus() {
  const auth = useAdminAuth()
  const [busy, setBusy] = useState(false)

  return (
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
  )
}

function SideNav() {
  const { projectId } = useParams()
  const base = `/projects/${projectId}`

  const groups = NAV_ITEMS.reduce<Record<string, typeof NAV_ITEMS>>((acc, item) => {
    ;(acc[item.group] ??= []).push(item)
    return acc
  }, {})

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    isActive ? 'SideNav__link SideNav__link--active' : 'SideNav__link'

  return (
    <nav className="SideNav" aria-label="Project">
      {Object.entries(groups).map(([group, items]) => (
        <div className="SideNav__group" key={group} aria-label={group}>
          <div className="SideNav__groupTitle">{group}</div>
          {items.map((item) => (
            <NavLink key={item.to} to={`${base}/${item.to}`} end={item.end} className={linkClass}>
              {item.label}
            </NavLink>
          ))}
        </div>
      ))}
    </nav>
  )
}

export function ProjectShell() {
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
          <ProjectSwitcher />
        </div>
        <div className="TopBar__meta">
          <AdminStatus />
        </div>
      </header>
      <div className="AppShell__main">
        <SideNav />
        <main className="AppShell__content">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

