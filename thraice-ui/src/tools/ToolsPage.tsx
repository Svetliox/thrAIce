import {useMemo, useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import {useParams} from 'react-router-dom'
import {toast} from 'sonner'
import type {Tool, ToolCreateRequest, ToolType} from '../api/thraice'
import {createTool, deleteTool as deleteToolApi, listTools, setToolStatus, updateTool,} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {StatusPill} from '../shared/ui'
import {EmptyState} from '../shared/ui/EmptyState'
import {TableSkeleton} from '../shared/ui/Skeleton'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'
import {Drawer} from '../ui/components/Drawer'

const HTTP_METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'] as const
const TOOL_TYPES: Array<{ value: ToolType; label: string }> = [
  { value: 'HTTP', label: 'HTTP' },
  { value: 'MCP', label: 'MCP' },
]

function typeBadge(type?: ToolType) {
  const label = type === 'MCP' ? 'MCP' : 'HTTP'
  return <span className="Pill">{label}</span>
}

function samplePayload(schemaJson?: string | null): string {
  if (!schemaJson) return '{\n  "input": {}\n}'
  try {
    const schema = JSON.parse(schemaJson) as { properties?: Record<string, { type?: string }> }
    const props = schema.properties ?? {}
    const sample: Record<string, unknown> = {}
    for (const [key, def] of Object.entries(props)) {
      sample[key] =
        def.type === 'number' || def.type === 'integer'
          ? 0
          : def.type === 'boolean'
            ? false
            : def.type === 'array'
              ? []
              : def.type === 'object'
                ? {}
                : 'string'
    }
    return JSON.stringify({ input: sample }, null, 2)
  } catch {
    return '{\n  "input": {}\n}'
  }
}

export function ToolsPage() {
  const { projectId = '' } = useParams()
  const qc = useQueryClient()

  const q = useQuery({
    queryKey: queryKeys.tools(projectId, { page: 0, size: 100 }),
    queryFn: () => listTools(projectId, { page: 0, size: 100 }),
  })

  const [drawerOpen, setDrawerOpen] = useState(false)
  const [selected, setSelected] = useState<Tool | null>(null)
  const [showSchemaInTable, setShowSchemaInTable] = useState(false)
  const isEditing = Boolean(selected)

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [type, setType] = useState<ToolType>('HTTP')
  const [baseUrl, setBaseUrl] = useState('')
  const [invokePathTemplate, setInvokePathTemplate] = useState('')
  const [httpMethod, setHttpMethod] = useState<string>('POST')
  const [timeoutMs, setTimeoutMs] = useState<number>(5000)
  const [inputSchemaJson, setInputSchemaJson] = useState('')

  const invalidate = () => qc.invalidateQueries({ queryKey: ['project', projectId, 'tools'] })

  const reset = () => {
    setSelected(null)
    setName('')
    setDescription('')
    setType('HTTP')
    setBaseUrl('')
    setInvokePathTemplate('')
    setHttpMethod('POST')
    setTimeoutMs(5000)
    setInputSchemaJson('')
  }

  const openCreate = () => {
    reset()
    setDrawerOpen(true)
  }

  const openEdit = (t: Tool) => {
    setSelected(t)
    setName(t.name)
    setDescription(t.description ?? '')
    setType(t.type ?? 'HTTP')
    setBaseUrl(t.baseUrl ?? '')
    setInvokePathTemplate(t.invokePathTemplate ?? '')
    setHttpMethod(t.httpMethod ?? 'POST')
    setTimeoutMs(t.timeoutMs ?? 5000)
    setInputSchemaJson(t.inputSchemaJson ?? '')
    setDrawerOpen(true)
  }

  const createMut = useMutation({
    mutationFn: (body: ToolCreateRequest) => createTool(projectId, body),
    onSuccess: async () => {
      await invalidate()
      setDrawerOpen(false)
      toast.success('Tool created successfully')
    },
    onError: (error) => {
      toast.error(`Failed to create tool: ${(error as Error).message}`)
    },
  })
  const updateMut = useMutation({
    mutationFn: (input: { id: string; body: ToolCreateRequest }) => updateTool(projectId, input.id, input.body),
    onSuccess: async () => {
      await invalidate()
      setDrawerOpen(false)
      toast.success('Tool updated successfully')
    },
    onError: (error) => {
      toast.error(`Failed to update tool: ${(error as Error).message}`)
    },
  })
  const statusMut = useMutation({
    mutationFn: (input: { id: string; status: 'ACTIVE' | 'DISABLED' }) => setToolStatus(projectId, input.id, input.status),
    onSuccess: (_, vars) => {
      invalidate()
      toast.success(`Tool ${vars.status === 'ACTIVE' ? 'enabled' : 'disabled'} successfully`)
    },
    onError: (error) => {
      toast.error(`Failed to update tool status: ${(error as Error).message}`)
    },
  })
  const deleteMut = useMutation({
    mutationFn: (id: string) => deleteToolApi(projectId, id),
    onSuccess: async () => {
      await invalidate()
      setDrawerOpen(false)
      toast.success('Tool deleted successfully')
    },
    onError: (error) => {
      toast.error(`Failed to delete tool: ${(error as Error).message}`)
    },
  })

  const schemaValid = useMemo(() => {
    if (!inputSchemaJson.trim()) return true
    try {
      JSON.parse(inputSchemaJson)
      return true
    } catch {
      return false
    }
  }, [inputSchemaJson])

  const canSubmit = name.trim().length > 0 && schemaValid

  const submit = () => {
    const body: ToolCreateRequest = {
      name: name.trim(),
      description,
      type,
      baseUrl: baseUrl || null,
      invokePathTemplate: invokePathTemplate || null,
      httpMethod,
      timeoutMs,
      inputSchemaJson: inputSchemaJson.trim() || null,
    }
    if (isEditing && selected) updateMut.mutate({ id: selected.toolId, body })
    else createMut.mutate(body)
  }

  return (
    <div className="Page">
      <PageToolbar
        title="Tools"
        description={<>Executable surfaces (HTTP &amp; MCP). The gateway enforces policy before execution.</>}
        actions={
          <>
            <button type="button" className="Button Button--secondary" onClick={() => setShowSchemaInTable((prev) => !prev)}>
              {showSchemaInTable ? 'Hide schema' : 'Show schema'}
            </button>
            <button type="button" className="Button" onClick={openCreate}>
              New tool
            </button>
          </>
        }
      />

      <section className="Card section">
        {q.isLoading && <TableSkeleton rows={5} cols={5} />}
        {q.isError && <DataState state="error" title="Failed to load tools" description={<span className="mono">{(q.error as Error).message}</span>} />}
        {q.data && q.data.content.length === 0 && (
          <EmptyState
            icon={
              <svg style={{ width: '2rem', height: '2rem', color: '#6b7280' }} fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.065 2.572c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.572 1.065c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.065-2.572c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z" />
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
              </svg>
            }
            title="No tools yet"
            description="Register your first tool to enable AI agents to execute operations securely through the thrAIce gateway."
            action={{
              label: 'Create Tool',
              onClick: openCreate
            }}
          />
        )}

        {q.data && q.data.content.length > 0 && (
          <table className="Table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Type</th>
                <th>Status</th>
                <th>Endpoint</th>
                {showSchemaInTable ? <th>Input schema</th> : null}
                <th aria-label="actions" />
              </tr>
            </thead>
            <tbody>
              {q.data.content.map((t) => (
                <tr key={t.toolId} data-clickable="true" tabIndex={0} role="button" aria-label={`Edit tool ${t.name}`} onClick={() => openEdit(t)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault()
                      openEdit(t)
                    }
                  }}
                >
                  <td>
                    <div style={{ fontWeight: 650 }}>{t.name}</div>
                    <div className="muted mono small">{t.toolId.slice(0, 8)}…</div>
                  </td>
                  <td>{typeBadge(t.type)}</td>
                  <td><StatusPill status={t.status} /></td>
                  <td className="mono small">{t.baseUrl ? `${t.httpMethod ?? ''} ${t.baseUrl}` : '—'}</td>
                  {showSchemaInTable ? <td className="mono small">{t.inputSchemaJson ? 'Defined' : '—'}</td> : null}
                  <td onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      className="Button Button--secondary"
                      style={{ height: 30, padding: '0 10px' }}
                      disabled={statusMut.isPending}
                      onClick={() => statusMut.mutate({ id: t.toolId, status: t.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE' })}
                    >
                      {t.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <Drawer title={isEditing ? `Tool · ${selected?.name}` : 'New tool'} isOpen={drawerOpen} onClose={() => setDrawerOpen(false)}>
        <div className="stack">
          <div className="Field">
            <span className="Field__label">Name</span>
            <input value={name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div className="Field">
            <span className="Field__label">Description</span>
            <textarea className="TextArea" rows={3} value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>

          <div className="Row Row--wrap">
            <label className="Field">
              <span className="Field__label">Type</span>
              <select value={type} onChange={(e) => setType(e.target.value as ToolType)}>
                {TOOL_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>{t.label}</option>
                ))}
              </select>
            </label>
            <label className="Field">
              <span className="Field__label">HTTP method</span>
              <select value={httpMethod} onChange={(e) => setHttpMethod(e.target.value)}>
                {HTTP_METHODS.map((m) => (
                  <option key={m} value={m}>{m}</option>
                ))}
              </select>
            </label>
            <label className="Field">
              <span className="Field__label">Timeout (ms)</span>
              <input className="mono" type="number" min={100} max={60000} value={timeoutMs} onChange={(e) => setTimeoutMs(parseInt(e.target.value || '0', 10))} />
            </label>
          </div>

          <div className="Field">
            <span className="Field__label">Base URL</span>
            <input className="mono" value={baseUrl} onChange={(e) => setBaseUrl(e.target.value)} placeholder="https://api.example.com" />
          </div>
          <div className="Field">
            <span className="Field__label">Invoke path template</span>
            <input className="mono" value={invokePathTemplate} onChange={(e) => setInvokePathTemplate(e.target.value)} placeholder="/v1/resource/{id}" />
          </div>

          <div className="Field">
            <span className="Field__label">Input schema (JSON)</span>
            <textarea
              className="TextArea mono"
              rows={8}
              value={inputSchemaJson}
              onChange={(e) => setInputSchemaJson(e.target.value)}
              placeholder='{ "type": "object", "properties": { "query": { "type": "string" } } }'
            />
            {!schemaValid ? <span className="error small">Invalid JSON</span> : null}
          </div>

          <div className="Field">
            <span className="Field__label">Test payload preview (read-only)</span>
            <pre className="Console">{samplePayload(inputSchemaJson)}</pre>
          </div>

          <div className="row" style={{ flexWrap: 'wrap' }}>
            <button type="button" className="Button" disabled={!canSubmit || createMut.isPending || updateMut.isPending} onClick={submit}>
              {isEditing ? 'Save changes' : 'Create tool'}
            </button>
            {isEditing && selected ? (
              <button
                type="button"
                className="Button Button--secondary"
                disabled={deleteMut.isPending}
                onClick={() => {
                  if (window.confirm(`Delete tool "${selected.name}"?`)) deleteMut.mutate(selected.toolId)
                }}
              >
                Delete
              </button>
            ) : null}
          </div>

          {isEditing && selected && showSchemaInTable ? (
            <div className="Field">
              <span className="Field__label">Stored schema (read-only)</span>
              <pre className="Console">{selected.inputSchemaJson ?? 'No schema'}</pre>
            </div>
          ) : null}

          {createMut.isError && <DataState state="error" title="Create failed" description={<span className="mono">{(createMut.error as Error).message}</span>} />}
          {updateMut.isError && <DataState state="error" title="Update failed" description={<span className="mono">{(updateMut.error as Error).message}</span>} />}
        </div>
      </Drawer>
    </div>
  )
}

