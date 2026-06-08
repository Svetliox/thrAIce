import {useState} from 'react'
import {useNavigate, useParams} from 'react-router-dom'
import {getApiBaseUrl} from '../api/http'
import {useAdminAuth} from '../auth/useAdminAuth'
import {useProjects} from '../projects/projectContext'
import {PageToolbar} from '../ui/components/PageToolbar'

function ReadOnlyRow({ label, value }: { label: string; value: React.ReactNode }) {
  return (
    <div className="row-between" style={{ padding: '8px 0', borderBottom: '1px solid var(--border)' }}>
      <span className="muted small">{label}</span>
      <span className="mono small">{value}</span>
    </div>
  )
}

export function SettingsPage() {
  const { projectId = '' } = useParams()
  const navigate = useNavigate()
  const auth = useAdminAuth()
  const { activeProject, updateProject, deleteProject } = useProjects()

  const [name, setName] = useState(activeProject?.name ?? '')
  const [description, setDescription] = useState(activeProject?.description ?? '')

  const apiBase = (() => {
    try {
      return getApiBaseUrl() || '(dev proxy)'
    } catch {
      return '(unset)'
    }
  })()

  return (
    <div className="Page">
      <PageToolbar title="Settings" description={<>Project configuration, admin access and system overview.</>} />

      <div className="Grid section" style={{ display: 'grid', gap: 'var(--s4)', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))' }}>
        <section className="Card">
          <h2>Project</h2>
          <div className="Field" style={{ marginTop: 10 }}>
            <span className="Field__label">Name</span>
            <input value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div className="Field" style={{ marginTop: 10 }}>
            <span className="Field__label">Description</span>
            <input value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>
          <div className="row" style={{ marginTop: 12, flexWrap: 'wrap' }}>
            <button type="button" className="Button" disabled={name.trim().length === 0} onClick={() => updateProject(projectId, { name: name.trim(), description })}>
              Save
            </button>
            <button
              type="button"
              className="Button Button--secondary"
              onClick={() => updateProject(projectId, { status: activeProject?.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE' })}
            >
              {activeProject?.status === 'ACTIVE' ? 'Archive' : 'Reactivate'}
            </button>
            <button
              type="button"
              className="Button Button--secondary"
              onClick={() => {
                if (window.confirm(`Delete project "${activeProject?.name}"? This removes it from this console only.`)) {
                  deleteProject(projectId)
                  navigate('/projects')
                }
              }}
            >
              Delete project
            </button>
          </div>
        </section>

        <section className="Card">
          <h2>Admin users</h2>
          <p className="muted small">Admin identities are managed by the control plane. The current session is shown below.</p>
          <ReadOnlyRow label="username" value={auth.principal?.username ?? '—'} />
          <ReadOnlyRow label="display name" value={auth.principal?.displayName ?? '—'} />
          <ReadOnlyRow label="roles" value={auth.principal?.roles?.join(', ') || '—'} />
          <ReadOnlyRow label="id" value={auth.principal?.id ?? '—'} />
          {auth.principal?.mock ? <span className="WarnNote" style={{ marginTop: 8 }}>Mock admin principal — development mode.</span> : null}
        </section>

        <section className="Card">
          <h2>System configuration</h2>
          <ReadOnlyRow label="API base URL" value={apiBase} />
          <ReadOnlyRow label="project id" value={projectId} />
        </section>

        <section className="Card">
          <h2>Security &amp; JWT</h2>
          <p className="muted small">Read-only summary of the authentication model.</p>
          <ReadOnlyRow label="admin token type" value="Bearer" />
          <ReadOnlyRow label="admin session" value={auth.isAuthenticated ? 'active' : 'none'} />
          <ReadOnlyRow label="service credentials" value="per service-account (rotate to view)" />
          <ReadOnlyRow label="transport" value="HTTPS bearer" />
        </section>
      </div>
    </div>
  )
}

