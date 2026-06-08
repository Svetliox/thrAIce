import {useMemo, useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import {useParams} from 'react-router-dom'
import type {Agent, PolicyEffect, SubjectToolPolicy, Tool} from '../api/thraice'
import {
  deleteAgentToolPolicy,
  deleteRoleToolPolicy,
  listAgents,
  listAgentToolPolicies,
  listRoles,
  listRoleToolPolicies,
  listTools,
  upsertAgentToolPolicy,
  upsertRoleToolPolicy,
} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'

type SubjectType = 'AGENT' | 'ROLE'
type ConfiguredEffect = PolicyEffect | 'DEFAULT_DENY'
type MatrixRow = { subjectType: SubjectType; subjectId: string; name: string; status?: string }

function includesCI(haystack: string, needle: string) {
  return haystack.toLowerCase().includes(needle.trim().toLowerCase())
}

function keyFor(subjectType: SubjectType, subjectId: string, toolId: string) {
  return `${subjectType}::${subjectId}::${toolId}`
}

const EMPTY_PAGE = { content: [] as SubjectToolPolicy[], totalElements: 0, totalPages: 0, size: 0, number: 0 }

function effectForCell(map: Map<string, PolicyEffect>, row: MatrixRow, toolId: string): ConfiguredEffect {
  return map.get(keyFor(row.subjectType, row.subjectId, toolId)) ?? 'DEFAULT_DENY'
}

export function PoliciesPage() {
  const { projectId = '' } = useParams()
  const qc = useQueryClient()
  const [search, setSearch] = useState('')

  const agentsQ = useQuery({ queryKey: queryKeys.agents(projectId, { page: 0, size: 500 }), queryFn: () => listAgents(projectId, { page: 0, size: 500 }) })
  const toolsQ = useQuery({ queryKey: queryKeys.tools(projectId, { page: 0, size: 500 }), queryFn: () => listTools(projectId, { page: 0, size: 500 }) })
  const policiesQ = useQuery({ queryKey: queryKeys.policies(projectId, { page: 0, size: 10_000 }), queryFn: () => listAgentToolPolicies(projectId, { page: 0, size: 10_000 }) })
  const rolesQ = useQuery({ queryKey: queryKeys.roles(projectId, { page: 0, size: 500 }), queryFn: () => listRoles(projectId, { page: 0, size: 500 }) })
  const rolePoliciesQ = useQuery({
    queryKey: queryKeys.rolePolicies(projectId, { page: 0, size: 10_000 }),
    queryFn: async () => {
      try {
        return await listRoleToolPolicies(projectId, { page: 0, size: 10_000 })
      } catch {
        return EMPTY_PAGE
      }
    },
  })
  const refreshPolicies = async () => {
    await qc.invalidateQueries({ queryKey: ['project', projectId, 'policies'] })
  }

  const upsertMut = useMutation({
    mutationFn: async (input: { subjectType: SubjectType; subjectId: string; toolId: string; effect: PolicyEffect }) => {
      if (input.subjectType === 'AGENT') return upsertAgentToolPolicy({ projectId, agentId: input.subjectId, toolId: input.toolId, effect: input.effect })
      return upsertRoleToolPolicy({ projectId, roleId: input.subjectId, toolId: input.toolId, effect: input.effect })
    },
    onSuccess: refreshPolicies,
  })
  const deleteMut = useMutation({
    mutationFn: async (input: { subjectType: SubjectType; subjectId: string; toolId: string }) => {
      if (input.subjectType === 'AGENT') return deleteAgentToolPolicy(projectId, input.subjectId, input.toolId)
      return deleteRoleToolPolicy(projectId, input.subjectId, input.toolId)
    },
    onSuccess: refreshPolicies,
  })

  const agents: Agent[] = useMemo(() => agentsQ.data?.content ?? [], [agentsQ.data])
  const tools: Tool[] = useMemo(() => toolsQ.data?.content ?? [], [toolsQ.data])
  const roles = useMemo(() => rolesQ.data?.content ?? [], [rolesQ.data])
  const agentPolicies = useMemo(() => policiesQ.data?.content ?? [], [policiesQ.data])
  const rolePolicies: SubjectToolPolicy[] = useMemo(() => rolePoliciesQ.data?.content ?? [], [rolePoliciesQ.data])

  const configuredMap = useMemo(() => {
    const m = new Map<string, PolicyEffect>()
    for (const p of agentPolicies) m.set(keyFor('AGENT', p.agentId, p.toolId), p.effect)
    for (const p of rolePolicies) m.set(keyFor('ROLE', p.subjectId, p.toolId), p.effect)
    return m
  }, [agentPolicies, rolePolicies])

  const rows = useMemo<MatrixRow[]>(() => {
    const agentRows = agents.map((a) => ({ subjectType: 'AGENT' as const, subjectId: a.agentId, name: a.name || a.agentId, status: a.status }))
    const roleRows = roles.map((r) => ({ subjectType: 'ROLE' as const, subjectId: r.roleId, name: r.name || r.roleId, status: r.status }))
    const all = [...agentRows, ...roleRows]
    if (!search.trim()) return all
    return all.filter((r) => includesCI(r.name, search) || includesCI(r.subjectId, search) || includesCI(r.subjectType, search))
  }, [agents, roles, search])

  const setConfigured = (row: MatrixRow, toolId: string, next: ConfiguredEffect) => {
    if (effectForCell(configuredMap, row, toolId) === next) return
    if (next === 'DEFAULT_DENY') {
      deleteMut.mutate({ subjectType: row.subjectType, subjectId: row.subjectId, toolId })
      return
    }
    upsertMut.mutate({ subjectType: row.subjectType, subjectId: row.subjectId, toolId, effect: next })
  }

  const cycle = (current: ConfiguredEffect): ConfiguredEffect => (current === 'DEFAULT_DENY' ? 'ALLOW' : current === 'ALLOW' ? 'DENY' : 'DEFAULT_DENY')
  const busy = upsertMut.isPending || deleteMut.isPending
  const isLoading = agentsQ.isLoading || toolsQ.isLoading || policiesQ.isLoading || rolesQ.isLoading
  const isError = agentsQ.isError || toolsQ.isError || policiesQ.isError || rolesQ.isError

  return (
    <div className="Page">
      <PageToolbar title="Policies" description={<>Security matrix for agents and roles. Every empty cell is <span className="mono">DEFAULT_DENY</span>.</>} />

      {isLoading && <section className="Card section"><DataState state="loading" title="Loading policies…" description={<>Fetching identities, tools, and configured policy cells.</>} /></section>}
      {isError && <section className="Card section"><DataState state="error" title="Failed to load policy data" description={<>Check API connectivity and try again.</>} /></section>}

      {!isLoading && !isError && (
        <section className="Card section">
          <div className="CardHeader"><div><div style={{ fontSize: 14, fontWeight: 700 }}>Policy matrix</div><div className="muted small">Rows: agents and roles. Click cycles <span className="mono">DEFAULT_DENY → ALLOW → DENY</span>.</div></div><span className="Pill">rows {rows.length}</span></div>
          <label className="Field" style={{ marginTop: 10, marginBottom: 10 }}><span className="Field__label">Search row entities</span><input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Agent, role, or id" /></label>
          <div style={{ overflow: 'auto' }}>
            <table className="Matrix">
              <thead><tr><th className="Matrix__corner">Subject \ Tool</th>{tools.map((t) => <th key={t.toolId} className="mono" title={t.toolId}>{t.name}</th>)}</tr></thead>
              <tbody>
                {rows.map((row) => (
                  <tr key={`${row.subjectType}:${row.subjectId}`}>
                    <td className="Matrix__rowHeader" title={row.subjectId}>
                      <div className="mono small muted" style={{ marginBottom: 2 }}>{row.subjectType}</div>
                      <div style={{ fontWeight: 650 }}>{row.name}</div>
                    </td>
                    {tools.map((t) => {
                      const current = effectForCell(configuredMap, row, t.toolId)
                      const cls = current === 'ALLOW' ? 'Matrix__cellButton Matrix__cellButton--allow' : 'Matrix__cellButton Matrix__cellButton--deny'
                      return (
                        <td key={t.toolId}>
                          <button type="button" className={cls} disabled={busy} onClick={() => setConfigured(row, t.toolId, cycle(current))} aria-label={`Policy for ${row.subjectType} ${row.name} and tool ${t.name}: ${current}`}>
                            <span className="mono">{current}</span>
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

