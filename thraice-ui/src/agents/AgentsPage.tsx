import {useMemo, useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import {useParams} from 'react-router-dom'
import type {Agent} from '../api/thraice'
import {
  assignAgentRole,
  createAgent,
  deleteAgent,
  listAgents,
  listRoles,
  removeAgentRole,
  rotateClientSecret,
  setAgentStatus,
  updateAgent,
} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {StatusPill} from '../shared/ui'
import {EmptyState} from '../shared/ui/EmptyState'
import {TableSkeleton} from '../shared/ui/Skeleton'
import {QuickStartGuide} from '../shared/ui/QuickStartGuide'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'
import {Drawer} from '../ui/components/Drawer'
import {CredentialsModal} from './CredentialsModal'

function timeAgo(iso?: string) {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return '—'
  return d.toISOString().replace('T', ' ').slice(0, 16)
}

export function AgentsPage() {
  const { projectId = '' } = useParams()
  const qc = useQueryClient()

  const q = useQuery({
    queryKey: queryKeys.agents(projectId, { page: 0, size: 100 }),
    queryFn: () => listAgents(projectId, { page: 0, size: 100 }),
  })

  const rolesQ = useQuery({
    queryKey: queryKeys.roles(projectId, { page: 0, size: 200 }),
    queryFn: () => listRoles(projectId, { page: 0, size: 200 }),
  })

  const [drawerOpen, setDrawerOpen] = useState(false)
  const [selected, setSelected] = useState<Agent | null>(null)
  const isEditing = Boolean(selected)
  const [newAgentCredentials, setNewAgentCredentials] = useState<{ clientId: string; clientSecret: string } | null>(null)
  const [quickStartOpen, setQuickStartOpen] = useState(false)

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [tokenExpirationSeconds, setTokenExpirationSeconds] = useState('3600')
  // Session-local role membership (the API does not return current assignments).
  const [assignedRoles, setAssignedRoles] = useState<Set<string>>(new Set())

  const invalidate = () => qc.invalidateQueries({ queryKey: ['project', projectId, 'agents'] })

  const openCreate = () => {
    setSelected(null)
    setName('')
    setDescription('')
    setTokenExpirationSeconds('3600')
    setAssignedRoles(new Set())
    setDrawerOpen(true)
  }

  const openEdit = (a: Agent) => {
    setSelected(a)
    setName(a.name)
    setDescription(a.description ?? '')
    setTokenExpirationSeconds(String(a.tokenExpirationSeconds ?? 3600))
    setAssignedRoles(new Set(a.roles ?? []))
    setDrawerOpen(true)
  }

  const createMut = useMutation({
    mutationFn: async () => {
      const agent = await createAgent(projectId, { name: name.trim(), description, tokenExpirationSeconds: Number(tokenExpirationSeconds) })
      for (const roleId of assignedRoles) await assignAgentRole(projectId, agent.agentId, roleId)
      return agent
    },
    onSuccess: async (response) => {
      await invalidate()
      setDrawerOpen(false)
      setNewAgentCredentials({ clientId: response.clientId, clientSecret: response.clientSecret })
    },
  })

  const updateMut = useMutation({
    mutationFn: () => updateAgent(projectId, selected!.agentId, { name: name.trim(), description, tokenExpirationSeconds: Number(tokenExpirationSeconds) }),
    onSuccess: async () => {
      await invalidate()
      setDrawerOpen(false)
    },
  })

  const statusMut = useMutation({
    mutationFn: (input: { id: string; status: 'ACTIVE' | 'DISABLED' }) => setAgentStatus(projectId, input.id, input.status),
    onSuccess: invalidate,
  })

  const deleteMut = useMutation({
    mutationFn: (id: string) => deleteAgent(projectId, id),
    onSuccess: async () => {
      await invalidate()
      setDrawerOpen(false)
    },
  })

  const rotateMut = useMutation({
    mutationFn: (id: string) => rotateClientSecret(projectId, id),
    onSuccess: (response) => setNewAgentCredentials({ clientId: response.clientId, clientSecret: response.clientSecret }),
  })

  const roleToggleMut = useMutation({
    mutationFn: (input: { agentId: string; roleId: string; assign: boolean }) =>
      input.assign ? assignAgentRole(projectId, input.agentId, input.roleId) : removeAgentRole(projectId, input.agentId, input.roleId),
  })

  const canSubmit = useMemo(() => name.trim().length > 0, [name])
  const roles = rolesQ.data?.content ?? []

  return (
    <div className="Page">
      <PageToolbar
        title="Agents"
        description={<>Agent identities for execution. Assign roles and manage credentials.</>}
        actions={
          <div style={{ display: 'flex', gap: '0.5rem' }}>
            <button type="button" className="Button Button--secondary" onClick={() => setQuickStartOpen(true)}>
              Quick Start
            </button>
            <button type="button" className="Button" onClick={openCreate}>
              New agent
            </button>
          </div>
        }
      />

      <section className="Card section">
        {q.isLoading && <TableSkeleton rows={5} cols={5} />}
        {q.isError && (
          <DataState state="error" title="Failed to load agents" description={<span className="mono">{(q.error as Error).message}</span>} />
        )}
        {q.data && q.data.content.length === 0 && (
          <EmptyState
            icon={
              <svg style={{ width: '2rem', height: '2rem', color: '#6b7280' }} fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9.75 17L9 20l-1 1h8l-1-1-.75-3M3 13h18M5 17h14a2 2 0 002-2V5a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
              </svg>
            }
            title="No agents yet"
            description="Create your first AI agent to start executing tools securely through thrAIce gateway."
            action={{
              label: 'Create Agent',
              onClick: openCreate
            }}
          />
        )}

        {q.data && q.data.content.length > 0 && (
          <table className="Table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Status</th>
                <th className="mono">Client ID</th>
                <th>Last activity</th>
                <th aria-label="actions" />
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((a) => (
                <tr key={a.agentId} data-clickable="true" onClick={() => openEdit(a)} tabIndex={0} role="button" aria-label={`Edit agent ${a.name}`}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault()
                      openEdit(a)
                    }
                  }}
                >
                  <td>
                    <div style={{ fontWeight: 650 }}>{a.name}</div>
                    <div className="muted mono small">{a.agentId.slice(0, 8)}…</div>
                  </td>
                  <td><StatusPill status={a.status} /></td>
                  <td className="mono">{a.clientId ?? '—'}</td>
                  <td className="mono small">{timeAgo(a.updatedAt ?? a.createdAt)}</td>
                  <td onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      className="Button Button--secondary"
                      style={{ height: 30, padding: '0 10px' }}
                      disabled={statusMut.isPending}
                      onClick={() => statusMut.mutate({ id: a.agentId, status: a.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE' })}
                    >
                      {a.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <Drawer
        title={isEditing ? `Agent · ${selected?.name}` : 'New agent'}
        isOpen={drawerOpen}
        onClose={() => setDrawerOpen(false)}
      >
        <div className="stack">
          <div className="Field">
            <span className="Field__label">Name</span>
            <input value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div className="Field">
            <span className="Field__label">Description</span>
            <textarea className="TextArea" rows={4} value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>
          <div className="Field">
            <span className="Field__label">Token expiration (seconds)</span>
            <input className="mono" value={tokenExpirationSeconds} onChange={(e) => setTokenExpirationSeconds(e.target.value)} />
          </div>

          <div className="row" style={{ flexWrap: 'wrap' }}>
            <button
              type="button"
              className="Button"
              disabled={!canSubmit || createMut.isPending || updateMut.isPending}
              onClick={() => (isEditing ? updateMut.mutate() : createMut.mutate())}
            >
              {isEditing ? 'Save changes' : 'Create agent'}
            </button>
            {isEditing && selected ? (
              <button
                type="button"
                className="Button Button--secondary"
                disabled={deleteMut.isPending}
                onClick={() => {
                  if (window.confirm(`Delete agent "${selected.name}"? This cannot be undone.`)) deleteMut.mutate(selected.agentId)
                }}
              >
                Delete
              </button>
            ) : null}
          </div>

          {createMut.isError && <DataState state="error" title="Create failed" description={<span className="mono">{(createMut.error as Error).message}</span>} />}
          {updateMut.isError && <DataState state="error" title="Update failed" description={<span className="mono">{(updateMut.error as Error).message}</span>} />}

          <div className="Divider" />

          <div>
            <h2>Roles</h2>
            <p className="muted small">
              Assign RBAC roles. Assignments apply immediately; current membership isn’t returned by the API, so this
              reflects changes made in this session.
            </p>
            <div className="stack-sm" style={{ marginTop: 8 }}>
              {roles.length === 0 ? (
                <div className="muted small">No roles defined yet.</div>
              ) : (
                roles.map((r) => {
                  const checked = assignedRoles.has(r.roleId)
                  return (
                    <label key={r.roleId} className="CheckRow">
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={(e) => {
                          const assign = e.target.checked
                          setAssignedRoles((prev) => {
                            const next = new Set(prev)
                            if (assign) next.add(r.roleId)
                            else next.delete(r.roleId)
                            return next
                          })
                          if (isEditing && selected) {
                            roleToggleMut.mutate({ agentId: selected.agentId, roleId: r.roleId, assign })
                          }
                        }}
                      />
                      <span>{r.name}</span>
                      <span className="muted small mono">{r.roleId.slice(0, 8)}…</span>
                    </label>
                  )
                })
              )}
            </div>
          </div>

          {isEditing && selected ? (
            <>
              <div className="Divider" />
              <div>
                <h2>Credentials</h2>
                <p className="muted small">Client secrets are shown once. Store them immediately.</p>
                <button
                  type="button"
                  className="Button"
                  disabled={rotateMut.isPending}
                  onClick={() => {
                    rotateMut.reset()
                    rotateMut.mutate(selected.agentId)
                  }}
                >
                  Rotate client secret
                </button>
                {rotateMut.isError && (
                  <div style={{ marginTop: 8 }}>
                    <DataState state="error" title="Rotation failed" description={<span className="mono">{(rotateMut.error as Error).message}</span>} />
                  </div>
                )}
              </div>
            </>
          ) : null}
        </div>
      </Drawer>

      {newAgentCredentials ? (
        <CredentialsModal
          title="Agent credentials"
          message="Save these credentials now. The client secret will not be shown again."
          clientId={newAgentCredentials.clientId}
          clientSecret={newAgentCredentials.clientSecret}
          onClose={() => setNewAgentCredentials(null)}
        />
      ) : null}

      {quickStartOpen && <QuickStartGuide onClose={() => setQuickStartOpen(false)} />}
    </div>
  )
}




