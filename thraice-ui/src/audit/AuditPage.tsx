import {useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import {useParams} from 'react-router-dom'
import {type AuditEvent, getRequestTrace, queryAuditEvents} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {Drawer} from '../ui/components/Drawer'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'

const STAGE_ORDER = ['AUTHENTICATION', 'AUTHORIZATION', 'POLICY', 'EXECUTION', 'RESPONSE', 'ERROR']

function stageKicker(eventType: string): string {
  const t = eventType.toUpperCase()
  if (t.includes('AUTHN') || t.includes('AUTHENTICAT')) return 'Authentication'
  if (t.includes('POLICY')) return 'Policy evaluation'
  if (t.includes('AUTHZ') || t.includes('AUTHORIZ')) return 'Authorization'
  if (t.includes('EXEC')) return 'Tool execution'
  if (t.includes('RESPONSE') || t.includes('RESULT')) return 'Response'
  if (t.includes('ERROR') || t.includes('FAIL')) return 'Error'
  return 'Event'
}

function railTone(ev: AuditEvent): string {
  if (ev.httpStatus && ev.httpStatus >= 500) return 'danger'
  if (ev.decision === 'DENY') return 'warn'
  if (ev.decision === 'ALLOW') return 'ok'
  return ''
}

function iso(dt: Date) {
  return dt.toISOString()
}

type AuditStatus = 'ALLOW' | 'DENY' | ''
type ActorType = 'ADMIN' | 'AGENT' | 'SYSTEM' | ''

export function AuditPage() {
  const { projectId = '' } = useParams()
  const [from, setFrom] = useState(() => iso(new Date(Date.now() - 24 * 60 * 60 * 1000)))
  const [to, setTo] = useState(() => iso(new Date()))
  const [status, setStatus] = useState<AuditStatus>('')
  const [actorType, setActorType] = useState<ActorType>('')
  const [agentId, setAgentId] = useState('')
  const [toolId, setToolId] = useState('')
  const [requestId, setRequestId] = useState('')
  const [traceRequestId, setTraceRequestId] = useState<string>('')

  const q = useQuery({
    queryKey: queryKeys.audit(projectId, { from, to, status, actorType, agentId, toolId, requestId }),
    queryFn: () =>
      queryAuditEvents({
        projectId,
        from,
        to,
        decision: status || undefined,
        actorType: actorType || undefined,
        agentId: agentId || undefined,
        toolId: toolId || undefined,
        requestId: requestId || undefined,
        size: 50,
        sort: 'desc',
      }),
  })

  const traceQ = useQuery({
    queryKey: queryKeys.auditTrace(projectId, traceRequestId),
    enabled: Boolean(traceRequestId),
    queryFn: () => getRequestTrace(projectId, traceRequestId),
  })

  function sortedTrace(events: AuditEvent[]): AuditEvent[] {
    return [...events].sort((a, b) => {
      const ta = new Date(a.timestamp).getTime()
      const tb = new Date(b.timestamp).getTime()
      if (ta !== tb) return ta - tb
      const ia = STAGE_ORDER.indexOf(stageKicker(a.eventType).toUpperCase())
      const ib = STAGE_ORDER.indexOf(stageKicker(b.eventType).toUpperCase())
      return ia - ib
    })
  }

  return (
    <div className="Page">
      <PageToolbar title="Audit events" description={<>System truth. Filtered query; default view is the last 24 hours.</>} />

      <section className="Card section">
        <div className="Row Row--wrap">
          <label className="Field">
            <span className="Field__label">From (ISO)</span>
            <input value={from} onChange={(e) => setFrom(e.target.value)} className="mono" />
          </label>
          <label className="Field">
            <span className="Field__label">To (ISO)</span>
            <input value={to} onChange={(e) => setTo(e.target.value)} className="mono" />
          </label>
          <label className="Field">
            <span className="Field__label">Decision</span>
            <select value={status} onChange={(e) => setStatus(e.target.value as AuditStatus)}>
              <option value="">Any</option>
              <option value="ALLOW">ALLOW</option>
              <option value="DENY">DENY</option>
            </select>
          </label>
          <label className="Field">
            <span className="Field__label">Actor type</span>
            <select value={actorType} onChange={(e) => setActorType(e.target.value as ActorType)}>
              <option value="">Any</option>
              <option value="ADMIN">ADMIN</option>
              <option value="AGENT">AGENT</option>
              <option value="SYSTEM">SYSTEM</option>
            </select>
          </label>
          <label className="Field">
            <span className="Field__label">agentId</span>
            <input value={agentId} onChange={(e) => setAgentId(e.target.value)} className="mono" />
          </label>
          <label className="Field">
            <span className="Field__label">toolId</span>
            <input value={toolId} onChange={(e) => setToolId(e.target.value)} className="mono" />
          </label>
          <label className="Field">
            <span className="Field__label">requestId</span>
            <input value={requestId} onChange={(e) => setRequestId(e.target.value)} className="mono" />
          </label>
        </div>

        {q.isLoading && <DataState state="loading" title="Loading audit events…" />}
        {q.isError && <DataState state="error" title="Audit query failed" description={<span className="mono">{(q.error as Error).message}</span>} />}
        {q.data && q.data.content.length === 0 && (
          <div style={{ marginTop: 12 }}>
            <DataState state="empty" title="No events for this filter" description={<>Try widening the time range or clearing filters.</>} />
          </div>
        )}

        {q.data && q.data.content.length > 0 && (
          <table className="Table" style={{ marginTop: 12 }}>
            <thead>
              <tr>
                <th>Time</th>
                <th>Actor</th>
                <th>Actor type</th>
                <th className="mono">Tool</th>
                <th>Decision</th>
                <th>Latency</th>
                <th className="mono">Request</th>
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((e) => (
                <tr key={e.eventId}>
                  <td className="mono small">{e.timestamp}</td>
                  <td className="mono small">{e.actorId ?? '—'}</td>
                  <td className="mono small">{e.actorType ?? '—'}</td>
                  <td className="mono small">{e.toolId ?? '—'}</td>
                  <td>
                    <span className={e.decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{e.decision ?? '—'}</span>
                  </td>
                  <td className="mono small">{e.latencyMs ?? '—'}ms</td>
                  <td className="mono">
                    {e.requestId ? (
                      <button
                        type="button"
                        className="Button Button--secondary"
                        style={{ height: 28, padding: '0 10px' }}
                        onClick={() => setTraceRequestId(String(e.requestId))}
                      >
                        {String(e.requestId).slice(0, 8)}… trace
                      </button>
                    ) : (
                      '—'
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <Drawer title={traceRequestId ? `Execution trace · ${traceRequestId.slice(0, 8)}…` : 'Execution trace'} isOpen={Boolean(traceRequestId)} onClose={() => setTraceRequestId('')}>
        {traceQ.isLoading && <DataState state="loading" title="Loading trace…" />}
        {traceQ.isError && <DataState state="error" title="Trace failed" description={<span className="mono">{(traceQ.error as Error).message}</span>} />}

        {traceQ.data && (
          <ol className="ExecTimeline">
            {sortedTrace(traceQ.data).map((ev) => {
              const tone = railTone(ev)
              return (
                <li key={ev.eventId} className="ExecTimeline__item">
                  <div className={`ExecTimeline__rail ${tone ? `ExecTimeline__rail--${tone}` : ''}`} />
                  <div className="ExecTimeline__body">
                    <div className="ExecTimeline__head">
                      <div>
                        <div className="ExecTimeline__kicker">{stageKicker(ev.eventType)}</div>
                        <div className="ExecTimeline__title mono">{ev.eventType}</div>
                      </div>
                      <div className="ExecTimeline__right">
                        {ev.decision ? <span className={ev.decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{ev.decision}</span> : null}
                        {ev.httpStatus ? <span className="Pill">HTTP {ev.httpStatus}</span> : null}
                        {ev.latencyMs != null ? <span className="Pill">{ev.latencyMs}ms</span> : null}
                      </div>
                    </div>
                    {ev.reasonCode ? <div className="ExecTimeline__desc muted">reason: <span className="mono">{ev.reasonCode}</span></div> : null}
                    {ev.metadata && Object.keys(ev.metadata).length > 0 ? (
                      <div className="ExecTimeline__content">
                        <pre className="Console">{JSON.stringify(ev.metadata, null, 2)}</pre>
                      </div>
                    ) : null}
                  </div>
                </li>
              )
            })}
          </ol>
        )}
      </Drawer>
    </div>
  )
}

