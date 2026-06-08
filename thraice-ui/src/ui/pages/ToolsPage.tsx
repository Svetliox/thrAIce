import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import type {Tool, ToolCreateRequest, ToolType, ToolUpdateRequest} from '../../api/thraice'
import {createTool, listTools, updateTool} from '../../api/thraice'
import {useMemo, useState} from 'react'
import {PageToolbar} from '../components/PageToolbar'
import {DataState} from '../components/DataState'

const HTTP_METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'] as const
const TOOL_TYPES: Array<{ value: ToolType; label: string }> = [
  { value: 'HTTP_API', label: 'HTTP API' },
  { value: 'MCP_TOOL', label: 'MCP tool' },
]

export function ToolsPage() {
  const qc = useQueryClient()

  const q = useQuery({
    queryKey: ['tools', { page: 0, size: 50 }],
    queryFn: () => listTools({ page: 0, size: 50 }),
  })

  const [selected, setSelected] = useState<Tool | null>(null)
  const isEditing = Boolean(selected)

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [type, setType] = useState<ToolType>('HTTP_API')
  const [baseUrl, setBaseUrl] = useState('')
  const [invokePathTemplate, setInvokePathTemplate] = useState('')
  const [httpMethod, setHttpMethod] = useState<string>('POST')
  const [timeoutMs, setTimeoutMs] = useState<number>(5000)

  const resetForm = () => {
    setSelected(null)
    setName('')
    setDescription('')
    setType('HTTP_API')
    setBaseUrl('')
    setInvokePathTemplate('')
    setHttpMethod('POST')
    setTimeoutMs(5000)
  }

  const openCreate = () => resetForm()

  const openEdit = (t: Tool) => {
    setSelected(t)
    setName(t.name)
    setDescription(t.description ?? '')
    setType(t.type ?? 'HTTP_API')
    setBaseUrl(t.baseUrl ?? '')
    setInvokePathTemplate(t.invokePathTemplate ?? '')
    setHttpMethod(t.httpMethod ?? 'POST')
    setTimeoutMs(t.timeoutMs ?? 5000)
  }

  const createMut = useMutation({
    mutationFn: createTool,
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['tools'] })
      resetForm()
    },
  })

  const updateMut = useMutation({
    mutationFn: (input: { id: string; body: ToolUpdateRequest }) => updateTool(input.id, input.body),
    onSuccess: async () => {
      await qc.invalidateQueries({ queryKey: ['tools'] })
      resetForm()
    },
  })

  const canSubmit = useMemo(() => name.trim().length > 0 && type.trim().length > 0, [name, type])

  return (
    <div className="Page">
      <PageToolbar
        title="Tools"
        description={<>Executable surfaces. Gateway enforces policy before execution.</>}
        actions={
          <button className="Button Button--secondary" type="button" onClick={openCreate}>
            New tool
          </button>
        }
      />

      <div className="Grid">
        <section className="Card">
          <div className="CardHeader">
            <h2>Registry</h2>
          </div>

          {q.isLoading && <DataState state="loading" title="Loading tools…" description={<>Fetching tool registry.</>} />}
          {q.isError && (
            <DataState
              state="error"
              title="Failed to load tools"
              description={<span className="mono">{(q.error as Error).message}</span>}
            />
          )}

          {q.data && q.data.content.length === 0 && (
            <DataState state="empty" title="No tools yet" description={<>Register a tool to begin controlled execution.</>} />
          )}

          {q.data && q.data.content.length > 0 && (
            <table className="Table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Status</th>
                  <th>Type</th>
                  <th className="mono">ID</th>
                </tr>
              </thead>
              <tbody>
                {q.data.content.map((t) => (
                  <tr
                    key={t.id}
                    data-clickable="true"
                    onClick={() => openEdit(t)}
                    tabIndex={0}
                    role="button"
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault()
                        openEdit(t)
                      }
                    }}
                    aria-label={`Edit tool ${t.name}`}
                  >
                    <td>{t.name}</td>
                    <td>
                      <span className={t.status === 'ACTIVE' ? 'Pill Pill--ok' : 'Pill'}>
                        {t.status}
                      </span>
                    </td>
                    <td className="mono">{t.type ?? '-'}</td>
                    <td className="mono">{t.id}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}

          <p className="muted small" style={{ marginTop: 10 }}>
            Tip: select a row to edit.
          </p>
        </section>

        <section className="Card">
          <h2>{isEditing ? 'Edit tool' : 'Create tool'}</h2>

          <div className="Field">
            <span className="Field__label">Name</span>
            <input value={name} onChange={(e) => setName(e.target.value)} />
          </div>

          <div className="Field" style={{ marginTop: 10 }}>
            <span className="Field__label">Description</span>
            <textarea className="TextArea" rows={5} value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>

          <div className="Row" style={{ marginTop: 10 }}>
            <label className="Field">
              <span className="Field__label">Type</span>
              <select value={type} onChange={(e) => setType(e.target.value as ToolType)}>
                {TOOL_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </label>

            <label className="Field">
              <span className="Field__label">HTTP method</span>
              <select value={httpMethod} onChange={(e) => setHttpMethod(e.target.value)}>
                {HTTP_METHODS.map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </select>
            </label>

            <label className="Field">
              <span className="Field__label">Timeout (ms)</span>
              <input
                className="mono"
                type="number"
                min={100}
                max={30000}
                value={timeoutMs}
                onChange={(e) => setTimeoutMs(parseInt(e.target.value || '0', 10))}
              />
            </label>

            <div className="Field Field--actions">
              <span className="Field__label">&nbsp;</span>
              <button className="Button Button--secondary" onClick={resetForm}>
                Clear
              </button>
            </div>
          </div>

          <div className="Field" style={{ marginTop: 10 }}>
            <span className="Field__label">Base URL</span>
            <input className="mono" value={baseUrl} onChange={(e) => setBaseUrl(e.target.value)} placeholder="https://api.example.com" />
          </div>

          <div className="Field" style={{ marginTop: 10 }}>
            <span className="Field__label">Invoke path template</span>
            <input className="mono" value={invokePathTemplate} onChange={(e) => setInvokePathTemplate(e.target.value)} placeholder="/v1/resource/{id}" />
          </div>

          <div style={{ display: 'flex', gap: 8, marginTop: 10 }}>
            <button
              className="Button"
              disabled={!canSubmit || createMut.isPending || updateMut.isPending}
              onClick={() => {
                const body: ToolCreateRequest = {
                  name: name.trim(),
                  description,
                  type,
                  baseUrl: baseUrl || null,
                  invokePathTemplate: invokePathTemplate || null,
                  httpMethod,
                  timeoutMs,
                }
                if (isEditing && selected) {
                  updateMut.mutate({ id: selected.id, body })
                } else {
                  createMut.mutate(body)
                }
              }}
            >
              {isEditing ? 'Save' : 'Create'}
            </button>
          </div>

          {createMut.isError && <div className="error">{(createMut.error as Error).message}</div>}
          {updateMut.isError && <div className="error">{(updateMut.error as Error).message}</div>}
        </section>
      </div>
    </div>
  )
}
