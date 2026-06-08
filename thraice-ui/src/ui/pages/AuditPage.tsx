import {useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import {type AuditEvent, getRequestTrace, queryAuditEvents} from '../../api/thraice'
import {Drawer} from '../components/Drawer'
import {PageToolbar} from '../components/PageToolbar'
import {DataState} from '../components/DataState'

function iso(dt: Date) {
  return dt.toISOString()
}

type AuditStatus = 'ALLOW' | 'DENY' | ''

export function AuditPage() {
  // Default: last 24h (matches backend default behavior; we set explicitly for clarity)
  const [from, setFrom] = useState(() => iso(new Date(Date.now() - 24 * 60 * 60 * 1000)))
  const [to, setTo] = useState(() => iso(new Date()))
  const [status, setStatus] = useState<AuditStatus>('')
  const [agentId, setAgentId] = useState('')
  const [toolId, setToolId] = useState('')
  const [requestId, setRequestId] = useState('')
  const [traceRequestId, setTraceRequestId] = useState<string>('')

  const q = useQuery({
    queryKey: ['audit', { from, to, status, agentId, toolId, requestId }],
    queryFn: () =>
      queryAuditEvents({
        from,
        to,
        status: status || undefined,
        agentId: agentId || undefined,
        toolId: toolId || undefined,
        requestId: requestId || undefined,
        size: 50,
        sort: 'desc',
      }),
  })

  const traceQ = useQuery({
    queryKey: ['audit-trace', traceRequestId],
    enabled: Boolean(traceRequestId),
    queryFn: () => getRequestTrace(traceRequestId),
  })

  const [openThreads, setOpenThreads] = useState<Record<string, boolean>>({})

  return (
    <div className="Page">
      <PageToolbar
        title="Audit"
        description={<>System truth. Filtered query; default view is last 24 hours.</>}
      />

      <section className="Card">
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
            <span className="Field__label">Status</span>
            <select value={status} onChange={(e) => setStatus(e.target.value as AuditStatus)}>
              <option value="">Any</option>
              <option value="ALLOW">ALLOW</option>
              <option value="DENY">DENY</option>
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

        {q.isLoading && <DataState state="loading" title="Loading audit events…" description={<>Querying last 24 hours (or your current filters).</>} />}
        {q.isError && (
          <DataState state="error" title="Audit query failed" description={<span className="mono">{(q.error as Error).message}</span>} />
        )}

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
                <th>Type</th>
                <th>Decision</th>
                <th className="mono">agentId</th>
                <th className="mono">toolId</th>
                <th className="mono">requestId</th>
                <th>HTTP</th>
                <th>Latency</th>
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((e) => (
                <tr key={e.eventId}>
                  <td className="mono">{e.timestamp}</td>
                  <td className="mono">{e.eventType}</td>
                  <td>
                    <span className={e.decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>
                      {e.decision ?? '-'}
                    </span>
                  </td>
                  <td className="mono">{e.agentId ?? '-'}</td>
                  <td className="mono">{e.toolId ?? '-'}</td>
                  <td className="mono">
                    {e.requestId ? (
                      <button
                        className="Button Button--secondary"
                        style={{ height: 28, padding: '0 10px' }}
                        onClick={() => setTraceRequestId(String(e.requestId))}
                        title="Open request trace"
                      >
                        {String(e.requestId).slice(0, 8)}…
                      </button>
                    ) : (
                      '-'
                    )}
                  </td>
                  <td className="mono">{e.httpStatus ?? '-'}</td>
                  <td className="mono">{e.latencyMs ?? '-'}ms</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <Drawer
        title={traceRequestId ? `Request trace ${traceRequestId}` : 'Request trace'}
        isOpen={Boolean(traceRequestId)}
        onClose={() => setTraceRequestId('')}
      >
        {traceQ.isLoading && <div className="muted">Loading trace…</div>}
        {traceQ.isError && <div className="error">{(traceQ.error as Error).message}</div>}

        {traceQ.data && (
          <div>
            {/* MVP today returns a single requestId trace; still render as a "thread" for readability */}
            {(() => {
              const threads = new Map<string, AuditEvent[]>();
              for (const ev of traceQ.data) {
                const rid = String(ev.requestId ?? (traceRequestId || 'request'));
                const arr = threads.get(rid) ?? [];
                arr.push(ev);
                threads.set(rid, arr);
              }

              return Array.from(threads.entries()).map(([rid, events]) => {
                const isOpen = openThreads[rid] ?? true;
                const last = events[events.length - 1];
                const decision = last?.decision ?? '-';
                const latency = last?.latencyMs ?? '-';
                const http = last?.httpStatus ?? '-';

                return (
                  <div key={rid} className="TraceThread">
                    <div
                      className="TraceThread__header"
                      onClick={() => setOpenThreads((p) => ({ ...p, [rid]: !isOpen }))}
                      role="button"
                      tabIndex={0}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') {
                          e.preventDefault()
                          setOpenThreads((p) => ({ ...p, [rid]: !isOpen }))
                        }
                      }}
                      aria-expanded={isOpen}
                    >
                      <div className="TraceThread__meta">
                        <span className="mono">{rid}</span>
                        <span className={decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{decision}</span>
                        <span className="Pill">HTTP {http}</span>
                        <span className="Pill">{latency}ms</span>
                      </div>
                      <div className="row">
                        <span className="muted small">{events.length} events</span>
                        <span className="Kbd">Enter</span>
                      </div>
                    </div>

                    {isOpen && (
                      <div className="TraceThread__body">
                        <table className="Table">
                          <thead>
                            <tr>
                              <th>Time</th>
                              <th>Type</th>
                              <th>Decision</th>
                              <th>Reason</th>
                              <th>HTTP</th>
                              <th>Latency</th>
                            </tr>
                          </thead>
                          <tbody>
                            {events.map((ev) => (
                              <tr key={ev.eventId}>
                                <td className="mono">{ev.timestamp}</td>
                                <td className="mono">{ev.eventType}</td>
                                <td>
                                  <span className={ev.decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>
                                    {ev.decision ?? '-'}
                                  </span>
                                </td>
                                <td className="mono">{ev.reasonCode ?? '-'}</td>
                                <td className="mono">{ev.httpStatus ?? '-'}</td>
                                <td className="mono">{ev.latencyMs ?? '-'}ms</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>

                        <div style={{ marginTop: 10 }}>
                          <div className="muted">Metadata (selected: last event)</div>
                          <pre className="Console">{JSON.stringify(last?.metadata ?? {}, null, 2)}</pre>
                        </div>
                      </div>
                    )}
                  </div>
                )
              })
            })()}
          </div>
        )}
      </Drawer>
    </div>
  )
}
