import {useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import {Link, useParams} from 'react-router-dom'
import {listAgents, listAgentToolPolicies, listRoles, listTools, queryAuditEvents,} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {StatCard} from '../shared/ui'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'
import {useActiveProject} from './useActiveProjectId'

export function ProjectHomeDashboardPage() {
  const { projectId = '' } = useParams()
  const project = useActiveProject()
  const base = `/projects/${projectId}`

  const [since] = useState(() => new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString())
  const [now] = useState(() => new Date().toISOString())

  const agentsQ = useQuery({
    queryKey: queryKeys.agents(projectId, { page: 0, size: 200 }),
    queryFn: () => listAgents(projectId, { page: 0, size: 200 }),
  })
  const rolesQ = useQuery({
    queryKey: queryKeys.roles(projectId, { page: 0, size: 1 }),
    queryFn: () => listRoles(projectId, { page: 0, size: 1 }),
  })
  const toolsQ = useQuery({
    queryKey: queryKeys.tools(projectId, { page: 0, size: 1 }),
    queryFn: () => listTools(projectId, { page: 0, size: 1 }),
  })
  const policiesQ = useQuery({
    queryKey: queryKeys.policies(projectId, { page: 0, size: 1 }),
    queryFn: () => listAgentToolPolicies(projectId, { page: 0, size: 1 }),
  })
  const auditQ = useQuery({
    queryKey: queryKeys.audit(projectId, { from: since, to: now, size: 10 }),
    queryFn: () => queryAuditEvents({ projectId, from: since, to: now, size: 10, sort: 'desc' }),
  })

  return (
    <div className="Page">
      <PageToolbar
        title={project?.name ?? 'Dashboard'}
        description={
          <>
            Project home for <span className="mono">{project?.projectId ?? projectId}</span>. Counts and
            recent activity across this control-plane realm.
          </>
        }
      />

      <div className="StatGrid section">
        <Link to={`${base}/agents`} className="StatCardLink">
          <StatCard label="Agents" value={agentsQ.data?.totalElements ?? '—'} hint="identities" />
        </Link>
        <Link to={`${base}/roles`} className="StatCardLink">
          <StatCard label="Roles" value={rolesQ.data?.totalElements ?? '—'} hint="RBAC" />
        </Link>
        <Link to={`${base}/policies`} className="StatCardLink">
          <StatCard label="Policies" value={policiesQ.data?.totalElements ?? '—'} hint="agent → tool" />
        </Link>
        <Link to={`${base}/tools`} className="StatCardLink">
          <StatCard label="Tools" value={toolsQ.data?.totalElements ?? '—'} hint="HTTP / MCP" />
        </Link>
        <Link to={`${base}/audit`} className="StatCardLink">
          <StatCard label="Audit (24h)" value={auditQ.data?.totalElements ?? '—'} hint="events" />
        </Link>
      </div>

      <section className="Card section">
        <div className="CardHeader">
          <h2>Recent activity</h2>
          <Link to={`${base}/audit`} className="Button Button--secondary" style={{ height: 32, padding: '0 12px' }}>
            View all
          </Link>
        </div>

        {auditQ.isLoading && <DataState state="loading" title="Loading activity…" description={<>Last 24 hours.</>} />}
        {auditQ.isError && (
          <DataState state="error" title="Failed to load activity" description={<span className="mono">{(auditQ.error as Error).message}</span>} />
        )}
        {auditQ.data && auditQ.data.content.length === 0 && (
          <DataState state="empty" title="No activity yet" description={<>Execute via the gateway to populate the audit trail.</>} />
        )}

        {auditQ.data && auditQ.data.content.length > 0 && (
          <table className="Table" style={{ marginTop: 8 }}>
            <thead>
              <tr>
                <th>Time</th>
                <th>Type</th>
                <th>Decision</th>
                <th className="mono">actorId</th>
                <th className="mono">toolId</th>
              </tr>
            </thead>
            <tbody>
              {auditQ.data.content.map((e) => (
                <tr key={e.eventId}>
                  <td className="mono">{e.timestamp}</td>
                  <td className="mono">{e.eventType}</td>
                  <td>
                    <span className={e.decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{e.decision ?? '—'}</span>
                  </td>
                  <td className="mono">{e.actorId ?? '—'}</td>
                  <td className="mono">{e.toolId ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}






