import {useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import {useParams} from 'react-router-dom'
import {toast} from 'sonner'
import type {PolicyEffect, Role} from '../api/thraice'
import {
  assignAgentRole,
  createRole,
  deleteRole,
  deleteRoleToolPolicy,
  listAgents,
  listRoles,
  listTools,
  removeAgentRole,
  setRoleStatus,
  updateRole,
  upsertRoleToolPolicy,
} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {StatusPill} from '../shared/ui'
import {EmptyState} from '../shared/ui/EmptyState'
import {Skeleton} from '../shared/ui/Skeleton'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'

type Effect = 'INHERIT' | PolicyEffect

function EffectPicker({ value, onChange, disabled }: { value: Effect; onChange: (v: Effect) => void; disabled?: boolean }) {
  return (
    <div className="Segmented" role="radiogroup">
      {(['INHERIT', 'ALLOW', 'DENY'] as const).map((opt) => {
        const active = value === opt
        const tone = opt === 'ALLOW' ? 'allow' : opt === 'DENY' ? 'deny' : 'inherit'
        return (
          <button
            key={opt}
            type="button"
            role="radio"
            aria-checked={active}
            disabled={disabled}
            className={active ? `Segmented__item Segmented__item--active Segmented__item--${tone}` : 'Segmented__item'}
            onClick={() => onChange(opt)}
          >
            <span className="mono">{opt}</span>
          </button>
        )
      })}
    </div>
  )
}

export function RolesPage() {
  const { projectId = '' } = useParams()
  const qc = useQueryClient()

  const rolesQ = useQuery({
    queryKey: queryKeys.roles(projectId, { page: 0, size: 200 }),
    queryFn: () => listRoles(projectId, { page: 0, size: 200 }),
  })
  const toolsQ = useQuery({
    queryKey: queryKeys.tools(projectId, { page: 0, size: 200 }),
    queryFn: () => listTools(projectId, { page: 0, size: 200 }),
  })
  const agentsQ = useQuery({
    queryKey: queryKeys.agents(projectId, { page: 0, size: 200 }),
    queryFn: () => listAgents(projectId, { page: 0, size: 200 }),
  })
  const [selectedId, setSelectedId] = useState<string>('')
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [creating, setCreating] = useState(false)
  // Session-local role→tool effects (not readable from the API).
  const [effects, setEffects] = useState<Record<string, Effect>>({})

  const roles = rolesQ.data?.content ?? []
  const tools = toolsQ.data?.content ?? []
  const agents = agentsQ.data?.content ?? []
  const selected = roles.find((r) => r.roleId === selectedId) ?? null

  const invalidate = () => qc.invalidateQueries({ queryKey: ['project', projectId, 'roles'] })

  const open = (r: Role) => {
    setCreating(false)
      setSelectedId(r.roleId)
    setName(r.name)
    setDescription(r.description ?? '')
    setEffects({})
  }

  const startCreate = () => {
    setCreating(true)
    setSelectedId('')
    setName('')
    setDescription('')
    setEffects({})
  }

  const createMut = useMutation({
    mutationFn: () => createRole(projectId, { name: name.trim(), description }),
    onSuccess: async (role) => {
      await invalidate()
      setCreating(false)
      open(role)
      toast.success(`Role "${role.name}" created successfully`)
    },
    onError: (error) => {
      toast.error(`Failed to create role: ${(error as Error).message}`)
    },
  })
  const updateMut = useMutation({
    mutationFn: () => updateRole(projectId, selected!.roleId, { name: name.trim(), description }),
    onSuccess: () => {
      invalidate()
      toast.success('Role updated successfully')
    },
    onError: (error) => {
      toast.error(`Failed to update role: ${(error as Error).message}`)
    },
  })
  const statusMut = useMutation({
    mutationFn: (input: { id: string; status: 'ACTIVE' | 'DISABLED' }) => setRoleStatus(projectId, input.id, input.status),
    onSuccess: (_, vars) => {
      invalidate()
      toast.success(`Role ${vars.status === 'ACTIVE' ? 'enabled' : 'disabled'} successfully`)
    },
    onError: (error) => {
      toast.error(`Failed to update role status: ${(error as Error).message}`)
    },
  })
  const deleteMut = useMutation({
    mutationFn: (id: string) => deleteRole(projectId, id),
    onSuccess: async () => {
      await invalidate()
      setSelectedId('')
      toast.success('Role deleted successfully')
    },
    onError: (error) => {
      toast.error(`Failed to delete role: ${(error as Error).message}`)
    },
  })
  const policyMut = useMutation({
    mutationFn: (input: { roleId: string; toolId: string; effect: Effect }) =>
      input.effect === 'INHERIT'
        ? deleteRoleToolPolicy(projectId, input.roleId, input.toolId)
        : upsertRoleToolPolicy({ projectId, roleId: input.roleId, toolId: input.toolId, effect: input.effect }),
    onSuccess: (_, vars) => {
      toast.success(vars.effect === 'INHERIT' ? 'Policy removed' : `Policy set to ${vars.effect}`)
    },
    onError: (error) => {
      toast.error(`Failed to update policy: ${(error as Error).message}`)
    },
  })
  const assignMut = useMutation({
    mutationFn: async (input: { subjectId: string; roleId: string; assign: boolean }) => {
      if (input.assign) await assignAgentRole(projectId, input.subjectId, input.roleId)
      else await removeAgentRole(projectId, input.subjectId, input.roleId)
    },
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: queryKeys.agents(projectId) })
    },
  })

  return (
    <div className="Page">
      <PageToolbar
        title="Roles"
        description={<>RBAC roles bundle tool access. Assign roles to agents from the Agents screen.</>}
        actions={
          <button type="button" className="Button" onClick={startCreate}>
            New role
          </button>
        }
      />

      <div className="Split section">
        <section className="Card">
          <div className="CardHeader">
            <h2>Roles</h2>
            <span className="Pill">{roles.length}</span>
          </div>
          {rolesQ.isLoading && (
            <div style={{ padding: '1rem' }}>
              {Array.from({ length: 3 }).map((_, i) => (
                <Skeleton key={i} style={{ height: '4rem', marginBottom: '0.5rem' }} />
              ))}
            </div>
          )}
          {rolesQ.isError && <DataState state="error" title="Failed to load roles" description={<span className="mono">{(rolesQ.error as Error).message}</span>} />}
          {rolesQ.data && roles.length === 0 && (
            <EmptyState
              icon={
                <svg style={{ width: '2rem', height: '2rem', color: '#6b7280' }} fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z" />
                </svg>
              }
              title="No roles yet"
              description="Create your first RBAC role to group tool permissions and assign to agents."
              action={{
                label: 'Create Role',
                onClick: startCreate
              }}
            />
          )}
          <div className="AgentList" style={{ marginTop: 8 }}>
            {roles.map((r) => (
              <button
                key={r.roleId}
                type="button"
                className={selectedId === r.roleId ? 'AgentList__item AgentList__item--active' : 'AgentList__item'}
                onClick={() => open(r)}
              >
                <div className="row-between">
                  <span style={{ fontWeight: 650 }}>{r.name}</span>
                  <StatusPill status={r.status} />
                </div>
                <div className="muted small">{r.description || 'No description'}</div>
              </button>
            ))}
          </div>
        </section>

        <section className="Card">
          {!selected && !creating ? (
            <div className="EmptyState">
              <div className="EmptyState__title">Select a role</div>
              <div className="EmptyState__desc muted">Pick a role to edit its details and tool access.</div>
            </div>
          ) : (
            <div className="stack">
              <h2>{creating ? 'Create role' : `Role · ${selected?.name}`}</h2>

              <div className="Field">
                <span className="Field__label">Name</span>
                <input value={name} onChange={(e) => setName(e.target.value)} />
              </div>
              <div className="Field">
                <span className="Field__label">Description</span>
                <input value={description} onChange={(e) => setDescription(e.target.value)} />
              </div>

              <div className="row" style={{ flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="Button"
                  disabled={name.trim().length === 0 || createMut.isPending || updateMut.isPending}
                  onClick={() => (creating ? createMut.mutate() : updateMut.mutate())}
                >
                  {creating ? 'Create role' : 'Save changes'}
                </button>
                {selected ? (
                  <>
                    <button
                      type="button"
                      className="Button Button--secondary"
                      disabled={statusMut.isPending}
                      onClick={() => statusMut.mutate({ id: selected.roleId, status: selected.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE' })}
                    >
                      {selected.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                    </button>
                    <button
                      type="button"
                      className="Button Button--secondary"
                      disabled={deleteMut.isPending}
                      onClick={() => {
                        if (window.confirm(`Delete role "${selected.name}"?`)) deleteMut.mutate(selected.roleId)
                      }}
                    >
                      Delete
                    </button>
                  </>
                ) : null}
              </div>

              {createMut.isError && <DataState state="error" title="Create failed" description={<span className="mono">{(createMut.error as Error).message}</span>} />}
              {updateMut.isError && <DataState state="error" title="Update failed" description={<span className="mono">{(updateMut.error as Error).message}</span>} />}

              {selected ? (
                <>
                  <div className="Divider" />
                  <div>
                    <div className="CardHeader">
                      <h2>Tool access</h2>
                      <span className="muted small">writes apply immediately</span>
                    </div>
                    <p className="muted small">
                      ALLOW / DENY per tool for this role. Current policy isn’t returned by the API, so this reflects
                      changes made in this session.
                    </p>
                    {tools.length === 0 ? (
                      <div className="muted small" style={{ marginTop: 8 }}>No tools defined yet.</div>
                    ) : (
                      <table className="Table" style={{ marginTop: 8 }}>
                        <thead>
                          <tr>
                            <th>Tool</th>
                            <th style={{ width: 360 }}>Access</th>
                          </tr>
                        </thead>
                        <tbody>
                          {tools.map((t) => {
                            const key = `${selected.roleId}::${t.toolId}`
                            const value = effects[key] ?? 'INHERIT'
                            return (
                              <tr key={t.toolId}>
                                <td>
                                  <div style={{ fontWeight: 650 }}>{t.name}</div>
                                  <div className="muted mono small">{t.toolId.slice(0, 8)}…</div>
                                </td>
                                <td>
                                  <EffectPicker
                                    value={value}
                                    disabled={policyMut.isPending}
                                    onChange={(next) => {
                                      setEffects((prev) => ({ ...prev, [key]: next }))
                                      policyMut.mutate({ roleId: selected.roleId, toolId: t.toolId, effect: next })
                                    }}
                                  />
                                </td>
                              </tr>
                            )
                          })}
                        </tbody>
                      </table>
                    )}
                    {policyMut.isError && (
                      <div style={{ marginTop: 8 }}>
                        <DataState state="error" title="Policy write failed" description={<span className="mono">{(policyMut.error as Error).message}</span>} />
                      </div>
                    )}
                  </div>

                  <div className="Divider" />
                  <div>
                    <h2>Assignments</h2>
                    <p className="muted small">Attach this role to identities in the same project.</p>
                    <div className="Row Row--wrap" style={{ marginTop: 8 }}>
                      <div className="Card" style={{ padding: 10 }}>
                        <div className="small muted" style={{ marginBottom: 8 }}>Agents</div>
                        <div className="stack-sm">
                          {agents.map((agent) => {
                            const checked = (agent.roles ?? []).includes(selected.roleId)
                            return (
                              <label key={agent.agentId} className="CheckRow">
                                <input
                                  type="checkbox"
                                  checked={checked}
                                  onChange={(e) =>
                                    assignMut.mutate({
                                      subjectId: agent.agentId,
                                      roleId: selected.roleId,
                                      assign: e.target.checked,
                                    })
                                  }
                                />
                                <span>{agent.name}</span>
                              </label>
                            )
                          })}
                        </div>
                      </div>
                    </div>
                  </div>
                </>
              ) : null}
            </div>
          )}
        </section>
      </div>
    </div>
  )
}



