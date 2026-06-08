import {useEffect, useMemo, useState} from 'react'
import {useQuery} from '@tanstack/react-query'
import type {Tool} from '../../api/thraice'
import {gatewayExecute, listTools} from '../../api/thraice'
import {AGENT_TOKEN_STORAGE_KEY} from '../../api/http'
import {useAdminAuth} from '../../auth/useAdminAuth'
import {ExecutionTimeline} from '../components/ExecutionTimeline'
import {PageToolbar} from '../components/PageToolbar'

type ExecMeta = {
  decision?: string
  latencyMs?: number
  requestId?: string
}

function getErrorMessage(err: unknown) {
  return err instanceof Error ? err.message : String(err)
}

function parseJson<T = unknown>(raw: string): { ok: true; value: T } | { ok: false; error: string } {
  try {
    return { ok: true, value: JSON.parse(raw) as T }
  } catch (e) {
    return { ok: false, error: getErrorMessage(e) }
  }
}

export function PlaygroundPage() {
  const adminAuth = useAdminAuth()
  const toolsQ = useQuery({
    queryKey: ['tools', { page: 0, size: 500 }],
    queryFn: () => listTools({ page: 0, size: 500 }),
    enabled: adminAuth.isAuthenticated,
  })

  const tools: Tool[] = useMemo(() => toolsQ.data?.content ?? [], [toolsQ.data])

  const [token, setToken] = useState(localStorage.getItem(AGENT_TOKEN_STORAGE_KEY) ?? '')

  // Guided (default)
  const [toolId, setToolId] = useState<string>('')
  const [inputJson, setInputJson] = useState<string>(JSON.stringify({ hello: 'world' }, null, 2))

  // Advanced
  const [advanced, setAdvanced] = useState(false)
  const [rawRequestJson, setRawRequestJson] = useState(
    JSON.stringify(
      {
        toolId: '<tool-uuid>',
        input: { hello: 'world' },
      },
      null,
      2,
    ),
  )

  const [resp, setResp] = useState<string>('')
  const [err, setErr] = useState<string>('')
  const [busy, setBusy] = useState(false)
  const [lastMeta, setLastMeta] = useState<ExecMeta | null>(null)

  // Autosave token as the user types
  useEffect(() => {
    const t = token.trim()
    if (t) localStorage.setItem(AGENT_TOKEN_STORAGE_KEY, t)
    else localStorage.removeItem(AGENT_TOKEN_STORAGE_KEY)
  }, [token])

  // Auto-select first tool when tools load
  useEffect(() => {
    if (toolId) return
    if (tools.length === 0) return

    // Defer to avoid synchronous setState-in-effect lint rule.
    const handle = setTimeout(() => setToolId(tools[0].id), 0)
    return () => clearTimeout(handle)
  }, [tools, toolId])

  const guidedRequest = useMemo(() => {
    const parsed = parseJson(inputJson)
    if (!parsed.ok) return { ok: false as const, error: `Input JSON: ${parsed.error}` }

    if (!toolId) return { ok: false as const, error: 'Pick a tool.' }

    return {
      ok: true as const,
      request: {
        toolId,
        input: parsed.value as Record<string, unknown>,
      },
    }
  }, [inputJson, toolId])

  const effectiveRequest = useMemo(() => {
    if (!advanced) return guidedRequest

    const parsed = parseJson(rawRequestJson)
    if (!parsed.ok) return { ok: false as const, error: `Raw request JSON: ${parsed.error}` }

    return { ok: true as const, request: parsed.value as unknown }
  }, [advanced, guidedRequest, rawRequestJson])

  const requestPreview = useMemo(() => {
    if (!effectiveRequest.ok) return effectiveRequest.error
    return JSON.stringify(effectiveRequest.request, null, 2)
  }, [effectiveRequest])

  const decision = lastMeta?.decision
  const decisionTone = decision === 'ALLOW' ? 'ok' : decision === 'DENY' ? 'warn' : 'neutral'

  return (
    <div className="Page">
      <PageToolbar
        title="Execution Playground"
        description={
          <>
            Guided execute via Integration API (<span className="mono">/api/v1/integration/execute</span>). Token is saved to{' '}
            <span className="mono">localStorage</span> automatically. Control-plane admin auth is separate.
          </>
        }
        actions={
          <label className="row" style={{ gap: 8 }}>
            <input
              type="checkbox"
              checked={advanced}
              onChange={(e) => {
                const next = e.target.checked

                // When switching into advanced, seed raw JSON from guided fields if valid.
                if (next && guidedRequest.ok) {
                  setRawRequestJson(JSON.stringify(guidedRequest.request, null, 2))
                }

                // When switching back to guided, best-effort parse raw into fields.
                if (!next) {
                  const parsed = parseJson<{ toolId?: string; input?: unknown }>(rawRequestJson)
                  if (parsed.ok) {
                    if (typeof parsed.value.toolId === 'string') setToolId(parsed.value.toolId)
                    if (parsed.value.input !== undefined) setInputJson(JSON.stringify(parsed.value.input, null, 2))
                  }
                }

                setAdvanced(next)
              }}
            />
            <span className="muted small">Advanced raw JSON</span>
          </label>
        }
      />

      <div className="DecisionHero section" aria-label="Policy decision">
        <div className="DecisionHero__label">Decision</div>
        <div className={`DecisionHero__value DecisionHero__value--${decisionTone}`}>{decision ?? '—'}</div>
        <div className="DecisionHero__meta mono">
          {typeof lastMeta?.latencyMs === 'number' ? <span>{lastMeta.latencyMs}ms</span> : <span className="muted">latency —</span>}
          <span className="DecisionHero__dot" aria-hidden />
          {lastMeta?.requestId ? <span>{String(lastMeta.requestId).slice(0, 8)}…</span> : <span className="muted">request —</span>}
        </div>
      </div>

      <ExecutionTimeline
        steps={[
          {
            title: 'Authentication',
            description: 'Paste a Bearer token (agent API key or JWT). Stored automatically as you type.',
            tone: 'neutral',
            right: (
              <span className="Badge" title="Saved automatically">
                agent token
              </span>
            ),
            children: (
              <label className="Field" style={{ marginTop: 10 }}>
                <span className="Field__label">Bearer token</span>
                <input
                  className="mono"
                  value={token}
                  onChange={(e) => setToken(e.target.value)}
                  placeholder="ak_<id>.<secret> or JWT"
                  autoComplete="off"
                  inputMode="text"
                  aria-label="Bearer token"
                />
                <span className="muted">Stored as <span className="mono">{AGENT_TOKEN_STORAGE_KEY}</span>.</span>
              </label>
            ),
          },
          {
            title: 'Request',
            description: advanced
              ? 'Editing raw request JSON.'
              : 'Pick a tool and provide JSON input. Full request is previewed below.',
            tone: 'neutral',
            right: <span className="Pill">JSON</span>,
            children: (
              <>
                {!advanced && (
                  <div style={{ display: 'grid', gap: 10, marginTop: 10 }}>
                    {!adminAuth.isAuthenticated ? (
                      <div className="DataState">
                        <div className="DataState__title">Tool picker requires admin access</div>
                        <div className="DataState__desc muted">
                          Sign in via the top bar to load registered tools, or switch to advanced mode and paste a raw request manually.
                        </div>
                      </div>
                    ) : null}

                    <label className="Field">
                      <span className="Field__label">Tool</span>
                      <select value={toolId} onChange={(e) => setToolId(e.target.value)} aria-label="Tool" disabled={!adminAuth.isAuthenticated}>
                        <option value="">— Select a tool —</option>
                        {tools.map((t) => (
                          <option key={t.id} value={t.id}>
                            {t.name}
                          </option>
                        ))}
                      </select>
                    </label>

                    <label className="Field">
                      <span className="Field__label">Input (JSON only)</span>
                      <textarea
                        className="TextArea mono"
                        value={inputJson}
                        onChange={(e) => setInputJson(e.target.value)}
                        rows={10}
                        spellCheck={false}
                        aria-label="Tool input JSON"
                      />
                    </label>
                  </div>
                )}

                {advanced && (
                  <label className="Field" style={{ marginTop: 10 }}>
                    <span className="Field__label">Raw execute request (JSON)</span>
                    <textarea
                      className="TextArea mono"
                      value={rawRequestJson}
                      onChange={(e) => setRawRequestJson(e.target.value)}
                      rows={12}
                      spellCheck={false}
                      aria-label="Raw execute request JSON"
                    />
                  </label>
                )}

                <div className="muted small" style={{ marginTop: 10 }}>
                  Preview (full request)
                </div>
                <pre className="Console" style={{ marginTop: 6 }}>
                  {requestPreview}
                </pre>
              </>
            ),
          },
          {
            title: 'Execute',
            description: 'Runs auth → policy decision → tool execution → audit trace.',
            tone: decisionTone,
            right: (
              <div className="row">
                {decision && <span className={decision === 'ALLOW' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{decision}</span>}
                {typeof lastMeta?.latencyMs === 'number' && <span className="Pill">{lastMeta.latencyMs}ms</span>}
                {lastMeta?.requestId && <span className="Pill mono">{String(lastMeta.requestId).slice(0, 8)}…</span>}
              </div>
            ),
            children: (
              <>
                <div className="row" style={{ marginTop: 10 }}>
                  <button
                    className="Button"
                    type="button"
                    disabled={busy || !effectiveRequest.ok}
                    onClick={async () => {
                      if (!effectiveRequest.ok) return

                      setBusy(true)
                      setErr('')
                      setResp('')
                      setLastMeta(null)
                      try {
                        const t0 = performance.now()
                        const data = (await gatewayExecute(effectiveRequest.request)) as Record<string, unknown>
                        const t1 = performance.now()

                        const decisionMaybe = (data.authorizationDecision ?? data.decision) as string | undefined
                        const latencyMaybe = (data.durationMs ?? data.latencyMs) as number | undefined
                        const requestIdMaybe = data.requestId as string | undefined

                        setLastMeta({
                          decision: decisionMaybe,
                          latencyMs: typeof latencyMaybe === 'number' ? latencyMaybe : Math.round(t1 - t0),
                          requestId: requestIdMaybe,
                        })

                        setResp(JSON.stringify(data, null, 2))
                      } catch (e: unknown) {
                        setErr(getErrorMessage(e))
                      } finally {
                        setBusy(false)
                      }
                    }}
                  >
                    {busy ? 'Executing…' : effectiveRequest.ok ? 'Execute' : 'Fix request to execute'}
                  </button>
                  <span className="muted small">For the definitive timeline, open Audit and filter by request ID.</span>
                </div>

                {!effectiveRequest.ok && (
                  <pre className="Console Console--error" role="alert">
                    {effectiveRequest.error}
                  </pre>
                )}

                {err && (
                  <pre className="Console Console--error" role="alert">
                    {err}
                  </pre>
                )}
              </>
            ),
          },
          {
            title: 'Result',
            description: 'Response payload from execution endpoint.',
            tone: 'neutral',
            right: !resp ? <span className="muted small">No output yet</span> : <span className="Pill">JSON</span>,
            children: (
              <>
                {resp && <pre className="Console">{resp}</pre>}
                {!resp && (
                  <div className="EmptyState" style={{ marginTop: 10 }}>
                    <div className="EmptyState__title">Execute to see the response</div>
                    <div className="EmptyState__desc muted">This page shows the raw response plus the decision/latency/request ID above.</div>
                  </div>
                )}
              </>
            ),
          },
        ]}
      />
    </div>
  )
}
