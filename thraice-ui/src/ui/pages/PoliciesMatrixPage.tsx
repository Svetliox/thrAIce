import {useMemo, useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import type {Agent, AgentToolPolicy, PolicyEffect, Tool} from '../../api/thraice'
import {
  deleteAgentToolPolicy,
  listAgents,
  listAgentToolPolicies,
  listTools,
  queryAuditEvents,
  upsertAgentToolPolicy,
} from '../../api/thraice'
import {PageToolbar} from '../components/PageToolbar'
import {DataState} from '../components/DataState'

type ConfiguredEffect = 'INHERIT' | PolicyEffect
type ViewMode = 'BY_AGENT' | 'MATRIX'

function includesCI(haystack: string, needle: string) {
  return haystack.toLowerCase().includes(needle.trim().toLowerCase())
}

function effectLabelShort(effect: ConfiguredEffect) {
  if (effect === 'INHERIT') return 'INH'
  return effect
}

function effectTone(effect: ConfiguredEffect) {
  if (effect === 'ALLOW') return 'allow'
  if (effect === 'DENY') return 'deny'
  return 'inherit'
}

function ObservedPill({ observed }: { observed: PolicyEffect | null }) {
  if (!observed) return <span className="Pill">—</span>
  return <span className={observed === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{observed}</span>
}

function ViewTabs(props: { value: ViewMode; onChange: (v: ViewMode) => void }) {
  return (
    <div className="ViewTabs" role="tablist" aria-label="Policy views">
      <button
        type="button"
        role="tab"
        aria-selected={props.value === 'BY_AGENT'}
        className={props.value === 'BY_AGENT' ? 'ViewTabs__tab ViewTabs__tab--active' : 'ViewTabs__tab'}
        onClick={() => props.onChange('BY_AGENT')}
      >
        Edit by agent
      </button>
      <button
        type="button"
        role="tab"
        aria-selected={props.value === 'MATRIX'}
        className={props.value === 'MATRIX' ? 'ViewTabs__tab ViewTabs__tab--active' : 'ViewTabs__tab'}
        onClick={() => props.onChange('MATRIX')}
      >
        Matrix overview
      </button>
    </div>
  )
}

function PolicyEffectPicker(props: {
  value: ConfiguredEffect
  onChange: (next: ConfiguredEffect) => void
  disabled?: boolean
  ariaLabel: string
}) {
  const { value } = props

  return (
    <div className="Segmented" role="radiogroup" aria-label={props.ariaLabel}>
      {(['INHERIT', 'ALLOW', 'DENY'] as const).map((opt) => {
        const active = value === opt
        const cls = active
          ? `Segmented__item Segmented__item--active Segmented__item--${effectTone(opt)}`
          : 'Segmented__item'
        return (
          <button
            key={opt}
            type="button"
            role="radio"
            aria-checked={active}
            className={cls}
            onClick={() => props.onChange(opt)}
            disabled={props.disabled}
            title={opt === 'INHERIT' ? 'INHERIT (no direct agent→tool policy)' : opt}
          >
            <span className="mono">{opt}</span>
          </button>
        )
      })}
    </div>
  )
}

export function PoliciesMatrixPage() {
  const qc = useQueryClient()

  const [view, setView] = useState<ViewMode>('BY_AGENT')

  const agentsQ = useQuery({
    queryKey: ['agents', { page: 0, size: 500 }],
    queryFn: () => listAgents({ page: 0, size: 500 }),
  })

  const toolsQ = useQuery({
    queryKey: ['tools', { page: 0, size: 500 }],
    queryFn: () => listTools({ page: 0, size: 500 }),
  })

  // Configured policies (authoritative)
  const policiesQ = useQuery({
    queryKey: ['policies', 'agents-tools', { page: 0, size: 10_000 }],
    queryFn: () => listAgentToolPolicies({ page: 0, size: 10_000 }),
  })

  // Observed decisions (last 24h) - hint only.
  // IMPORTANT: keep the window stable; otherwise the queryKey changes every render and triggers a refetch loop.
  const [auditWindow, setAuditWindow] = useState(() => {
    const now = new Date()
    return {
      fromIso: new Date(now.getTime() - 24 * 60 * 60 * 1000).toISOString(),
      toIso: now.toISOString(),
    }
  })

  const auditQ = useQuery({
    queryKey: ['audit', { ...auditWindow, size: 2000 }],
    queryFn: () => queryAuditEvents({ from: auditWindow.fromIso, to: auditWindow.toIso, size: 2000, sort: 'desc' }),
  })

  const upsertMut = useMutation({
    mutationFn: upsertAgentToolPolicy,
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['policies', 'agents-tools'] })
      await qc.invalidateQueries({ queryKey: ['audit'] })
    },
  })

  const deleteMut = useMutation({
    mutationFn: (input: { agentId: string; toolId: string }) => deleteAgentToolPolicy(input.agentId, input.toolId),
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['policies', 'agents-tools'] })
      await qc.invalidateQueries({ queryKey: ['audit'] })
    },
  })

  const agents: Agent[] = useMemo(() => agentsQ.data?.content ?? [], [agentsQ.data])
  const tools: Tool[] = useMemo(() => toolsQ.data?.content ?? [], [toolsQ.data])
  const configuredPolicies: AgentToolPolicy[] = useMemo(() => policiesQ.data?.content ?? [], [policiesQ.data])

  const configuredMap = useMemo(() => {
    const m = new Map<string, PolicyEffect>()
    for (const p of configuredPolicies) {
      m.set(`${p.agentId}::${p.toolId}`, p.effect)
    }
    return m
  }, [configuredPolicies])

  const observedMap = useMemo(() => {
    // last decision in the 24h window per agent+tool
    const m = new Map<string, PolicyEffect>()
    const events = auditQ.data?.content ?? []
    for (const e of events) {
      if (!e.agentId || !e.toolId) continue
      if (e.decision !== 'ALLOW' && e.decision !== 'DENY') continue
      const key = `${e.agentId}::${e.toolId}`
      if (!m.has(key)) m.set(key, e.decision)
    }
    return m
  }, [auditQ.data])

  const [agentFilter, setAgentFilter] = useState('')
  const [toolFilter, setToolFilter] = useState('')
  const [selectedAgentId, setSelectedAgentId] = useState<string>('')

  const filteredAgents = useMemo(() => {
    if (!agentFilter.trim()) return agents
    return agents.filter((a) => includesCI(a.name ?? a.id, agentFilter) || includesCI(a.id, agentFilter))
  }, [agents, agentFilter])

  const filteredTools = useMemo(() => {
    if (!toolFilter.trim()) return tools
    return tools.filter((t) => includesCI(t.name ?? t.id, toolFilter) || includesCI(t.id, toolFilter))
  }, [tools, toolFilter])

  const selectedAgent = useMemo(() => agents.find((a) => a.id === selectedAgentId) ?? null, [agents, selectedAgentId])

  const getConfigured = (agentId: string, toolId: string): ConfiguredEffect => {
    return configuredMap.get(`${agentId}::${toolId}`) ?? 'INHERIT'
  }

  const getObserved = (agentId: string, toolId: string): PolicyEffect | null => {
    return observedMap.get(`${agentId}::${toolId}`) ?? null
  }

  const setConfigured = (agentId: string, toolId: string, next: ConfiguredEffect) => {
    const current = getConfigured(agentId, toolId)
    if (current === next) return

    if (next === 'INHERIT') {
      deleteMut.mutate({ agentId, toolId })
      return
    }

    upsertMut.mutate({ agentId, toolId, effect: next })
  }

  const cycle = (current: ConfiguredEffect): ConfiguredEffect => {
    if (current === 'INHERIT') return 'ALLOW'
    if (current === 'ALLOW') return 'DENY'
    return 'INHERIT'
  }

  const busy = upsertMut.isPending || deleteMut.isPending

  const isLoading = agentsQ.isLoading || toolsQ.isLoading || policiesQ.isLoading || auditQ.isLoading
  const isError = agentsQ.isError || toolsQ.isError || policiesQ.isError || auditQ.isError

  return (
    <div className="Page">
      <PageToolbar
        title="Policies"
        description={
          <>
            Primary view edits <span className="mono">configured</span> agent→tool policies (INHERIT/ALLOW/DENY). The audit column is an{' '}
            <span className="mono">observed (24h)</span> hint only.
          </>
        }
        actions={
          <div className="row" style={{ flexWrap: 'wrap' }}>
            <button
              type="button"
              className="Button Button--secondary"
              onClick={() => {
                const now = new Date()
                setAuditWindow({
                  fromIso: new Date(now.getTime() - 24 * 60 * 60 * 1000).toISOString(),
                  toIso: now.toISOString(),
                })
              }}
              title="Refresh observed (24h) hint"
            >
              Refresh hint
            </button>
            <ViewTabs value={view} onChange={setView} />
          </div>
        }
      />

      {isLoading && (
        <section className="Card section">
          <DataState
            state="loading"
            title="Loading policies…"
            description={<>Fetching agents, tools, configured policies, and 24h audit hint.</>}
          />
        </section>
      )}

      {isError && (
        <section className="Card section">
          <DataState state="error" title="Failed to load policy data" description={<>Check API connectivity and try again.</>} />
        </section>
      )}

      {(upsertMut.isError || deleteMut.isError) && (
        <section className="Card section">
          <DataState
            state="error"
            title="Policy write failed"
            description={<span className="mono">{String(((upsertMut.error ?? deleteMut.error) as Error)?.message ?? 'Unknown error')}</span>}
          />
        </section>
      )}

      {!isLoading && !isError && view === 'BY_AGENT' && (
        <div className="Split section" aria-label="Edit policies by agent">
          <section className="Card">
            <div className="CardHeader">
              <div>
                <div className="mono" style={{ fontSize: 12, color: 'rgba(255,255,255,0.72)' }}>
                  Agents
                </div>
                <div className="muted" style={{ marginTop: 4, fontSize: 12.5 }}>
                  Select an agent, then configure tool access.
                </div>
              </div>
              <span className="Pill">{filteredAgents.length}</span>
            </div>

            <label className="Field">
              <span className="Field__label">Search agents</span>
              <input value={agentFilter} onChange={(e) => setAgentFilter(e.target.value)} placeholder="Name or UUID…" />
            </label>

            <div className="AgentList" role="listbox" aria-label="Agents list" style={{ marginTop: 10 }}>
              {filteredAgents.map((a) => (
                <button
                  key={a.id}
                  type="button"
                  role="option"
                  aria-selected={selectedAgentId === a.id}
                  className={selectedAgentId === a.id ? 'AgentList__item AgentList__item--active' : 'AgentList__item'}
                  onClick={() => setSelectedAgentId(a.id)}
                  title={a.id}
                >
                  <div style={{ fontWeight: 650 }}>{a.name}</div>
                  <div className="muted mono" style={{ fontSize: 12, marginTop: 4 }}>
                    {a.id.slice(0, 8)}…
                  </div>
                </button>
              ))}
              {filteredAgents.length === 0 && (
                <div className="EmptyState" style={{ marginTop: 10 }}>
                  <div className="EmptyState__title">No agents match your search</div>
                  <div className="EmptyState__desc muted">Try a different name or paste a UUID fragment.</div>
                </div>
              )}
            </div>
          </section>

          <section className="Card" aria-label="Agent tool permissions">
            {!selectedAgent ? (
              <div className="EmptyState">
                <div className="EmptyState__title">Select an agent</div>
                <div className="EmptyState__desc muted">Pick an agent on the left to edit tool access.</div>
              </div>
            ) : (
              <>
                <div className="CardHeader">
                  <div>
                    <div style={{ fontSize: 14, fontWeight: 700 }}>{selectedAgent.name}</div>
                    <div className="muted mono" style={{ marginTop: 4, fontSize: 12 }}>
                      {selectedAgent.id}
                    </div>
                  </div>
                  <div className="row">
                    <span className="Pill">Configured: {configuredPolicies.filter((p) => p.agentId === selectedAgent.id).length}</span>
                    <span className="Pill">Audit: 24h</span>
                  </div>
                </div>

                <div className="Row Row--wrap" style={{ marginBottom: 10 }}>
                  <label className="Field">
                    <span className="Field__label">Search tools</span>
                    <input value={toolFilter} onChange={(e) => setToolFilter(e.target.value)} placeholder="Tool name or UUID…" />
                  </label>
                  <div className="Field">
                    <span className="Field__label">Writes</span>
                    <div className="muted small">Immediate (no “Save” step)</div>
                  </div>
                  <div className="Field">
                    <span className="Field__label">Tip</span>
                    <div className="muted small">If execution is still DENY, check roles and Audit reason codes.</div>
                  </div>
                </div>

                <div style={{ overflow: 'auto' }}>
                  <table className="Table" aria-label="Tools policy table">
                    <thead>
                      <tr>
                        <th>Tool</th>
                        <th style={{ width: 420 }}>Configured policy</th>
                        <th style={{ width: 140 }}>Observed (24h)</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredTools.map((t) => {
                        const configured = getConfigured(selectedAgent.id, t.id)
                        const observed = getObserved(selectedAgent.id, t.id)
                        return (
                          <tr key={t.id}>
                            <td>
                              <div style={{ fontWeight: 650 }}>{t.name}</div>
                              <div className="muted mono" style={{ fontSize: 12, marginTop: 4 }}>
                                {t.id}
                              </div>
                            </td>
                            <td>
                              <PolicyEffectPicker
                                value={configured}
                                disabled={busy}
                                ariaLabel={`Configured policy for tool ${t.name}`}
                                onChange={(next) => setConfigured(selectedAgent.id, t.id, next)}
                              />
                            </td>
                            <td>
                              <div style={{ display: 'grid', gap: 6 }}>
                                <ObservedPill observed={observed} />
                                <div className="muted" style={{ fontSize: 12 }}>
                                  hint only
                                </div>
                              </div>
                            </td>
                          </tr>
                        )
                      })}
                      {filteredTools.length === 0 && (
                        <tr>
                          <td colSpan={3}>
                            <div className="EmptyState">
                              <div className="EmptyState__title">No tools match your search</div>
                              <div className="EmptyState__desc muted">Try a different tool name.</div>
                            </div>
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </>
            )}
          </section>
        </div>
      )}

      {!isLoading && !isError && view === 'MATRIX' && (
        <section className="Card section" aria-label="Policies matrix overview">
          <div className="CardHeader">
            <div>
              <div style={{ fontSize: 14, fontWeight: 700 }}>Configured policy matrix</div>
              <div className="muted" style={{ marginTop: 4, fontSize: 12.5 }}>
                Uses configured policy only. Click cycles <span className="mono">INH → ALLOW → DENY → INH</span>. Press{' '}
                <span className="Kbd">Delete</span> to clear to INHERIT.
              </div>
            </div>
            <div className="row" style={{ flexWrap: 'wrap' }}>
              <span className="Pill">Agents: {filteredAgents.length}</span>
              <span className="Pill">Tools: {filteredTools.length}</span>
            </div>
          </div>

          <div className="Row Row--wrap" style={{ marginBottom: 10 }}>
            <label className="Field">
              <span className="Field__label">Filter agents</span>
              <input value={agentFilter} onChange={(e) => setAgentFilter(e.target.value)} placeholder="Name or UUID…" />
            </label>
            <label className="Field">
              <span className="Field__label">Filter tools</span>
              <input value={toolFilter} onChange={(e) => setToolFilter(e.target.value)} placeholder="Name or UUID…" />
            </label>
            <div className="Field">
              <span className="Field__label">Legend</span>
              <div className="row" style={{ flexWrap: 'wrap' }}>
                <span className="Pill">INH</span>
                <span className="Pill Pill--ok">ALLOW</span>
                <span className="Pill Pill--warn">DENY</span>
              </div>
            </div>
          </div>

          <div style={{ overflow: 'auto' }}>
            <table className="Matrix">
              <thead>
                <tr>
                  <th className="Matrix__corner">Agent \\ Tool</th>
                  {filteredTools.map((t) => (
                    <th key={t.id} className="mono" title={t.id}>
                      {t.name}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {filteredAgents.map((a) => (
                  <tr key={a.id}>
                    <td className="mono Matrix__rowHeader" title={a.id}>
                      {a.name}
                    </td>
                    {filteredTools.map((t) => {
                      const current = getConfigured(a.id, t.id)
                      const next = cycle(current)

                      const cls =
                        current === 'ALLOW'
                          ? 'Matrix__cellButton Matrix__cellButton--allow'
                          : current === 'DENY'
                            ? 'Matrix__cellButton Matrix__cellButton--deny'
                            : 'Matrix__cellButton'

                      return (
                        <td key={t.id}>
                          <button
                            type="button"
                            className={cls}
                            disabled={busy}
                            onClick={() => setConfigured(a.id, t.id, next)}
                            onKeyDown={(e) => {
                              if (e.key === 'Delete' || e.key === 'Backspace') {
                                e.preventDefault()
                                setConfigured(a.id, t.id, 'INHERIT')
                              }
                            }}
                            title={
                              current === 'INHERIT'
                                ? 'INHERIT (click to set ALLOW)'
                                : current === 'ALLOW'
                                  ? 'ALLOW (click to set DENY)'
                                  : 'DENY (click to set INHERIT)'
                            }
                            aria-label={`Policy for agent ${a.name} and tool ${t.name}: ${current}`}
                          >
                            <span className="mono">{effectLabelShort(current)}</span>
                          </button>
                        </td>
                      )
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </div>
  )
}
