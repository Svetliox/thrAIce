import axios, {type AxiosResponse} from 'axios'
import {adminHttp, agentHttp} from './http'
import {readActiveProjectId} from '../projects/projectsStore'

// Minimal, purpose-built client for MVP screens.
// We will progressively type this using src/api/openapi.ts once generated.

export type Page<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

export type AgentStatus = 'ACTIVE' | 'DISABLED'
export type ToolStatus = 'ACTIVE' | 'DISABLED'

export type ToolType = 'HTTP' | 'MCP' | 'HTTP_API' | 'MCP_TOOL'

export type ProjectStatus = 'ACTIVE' | 'DISABLED'
export type Project = {
  projectId: string
  name: string
  description?: string | null
  status: ProjectStatus
  createdAt: string
  updatedAt: string
}

export type Agent = {
  id?: string
  agentId: string
  projectId: string
  name: string
  description?: string | null
  status: AgentStatus
  roles?: string[]
  clientId?: string | null
  tokenExpirationSeconds?: number | null
  clientSecretLastRotatedAt?: string | null
  createdAt?: string
  updatedAt?: string
  lastActiveAt?: string | null
}

export type Tool = {
  id?: string
  toolId: string
  projectId: string
  name: string
  description?: string | null
  status: ToolStatus
  type?: ToolType
  baseUrl?: string | null
  invokePathTemplate?: string | null
  httpMethod?: string | null
  timeoutMs?: number | null
  inputSchemaJson?: string | null
  createdAt?: string
  updatedAt?: string
}

export type RoleStatus = 'ACTIVE' | 'DISABLED'

export type Role = {
  id?: string
  roleId: string
  projectId: string
  name: string
  description?: string | null
  status: RoleStatus
  createdAt?: string
  updatedAt?: string
}

export type RoleCreateRequest = {
  name: string
  description?: string | null
}

export type RoleUpdateRequest = RoleCreateRequest

export type PolicyEffect = 'ALLOW' | 'DENY'

// Backend DTO shape for policies is { subjectId }, where subjectId is agentId for agent-tool policies.
export type PolicyResponse = {
  policyId: string
  subjectId: string
  toolId: string
  effect: PolicyEffect
  createdAt?: string
}

// Frontend-friendly alias (agentId instead of subjectId)
export type AgentToolPolicy = {
  policyId: string
  agentId: string
  toolId: string
  effect: PolicyEffect
  createdAt?: string
}

export type SubjectToolPolicy = {
  policyId: string
  subjectId: string
  toolId: string
  effect: PolicyEffect
  createdAt?: string
}

export type AuditEvent = {
  eventId: string
  timestamp: string
  eventType: string
  projectId?: string | null
  actorType?: string | null
  actorId?: string | null
  agentId?: string | null
  toolId?: string | null
  requestId?: string | null
  decision?: string | null
  reasonCode?: string | null
  latencyMs?: number | null
  httpStatus?: number | null
  metadata?: Record<string, unknown>
}

export type AdminPrincipal = {
  id: string
  username: string
  displayName: string
  roles: string[]
  mock: boolean
}

export type AdminSession = {
  token?: string | null
  tokenType?: string | null
  expiresAt?: string | null
  principal: AdminPrincipal
}

export type AdminLoginRequest = {
  username: string
  password: string
}

export type ProjectCreateRequest = {
  name: string
  description?: string
}

async function unwrap<T>(req: Promise<AxiosResponse<T>>): Promise<T> {
  const res = await req
  return res.data
}

async function tryWithFallback<T>(
  primary: () => Promise<AxiosResponse<T>>,
  legacy?: () => Promise<AxiosResponse<T>>,
): Promise<T> {
  try {
    return await unwrap(primary())
  } catch (error) {
    if (
      legacy &&
      axios.isAxiosError(error) &&
      (error.response?.status === 404 || error.response?.status === 405)
    ) {
      return await unwrap(legacy())
    }
    throw error
  }
}

const projectPath = (projectId: string, suffix: string) => `/api/v1/projects/${projectId}${suffix}`

function requireProjectId(projectId?: string) {
  const resolved = projectId ?? readActiveProjectId() ?? ''
  if (!resolved) {
    throw new Error('Project context missing. Select a project and retry.')
  }
  return resolved
}

function normalizeAgent(a: any): Agent {
  return {
    agentId: a.agentId ?? a.id,
    id: a.agentId ?? a.id,
    projectId: a.projectId,
    name: a.name,
    description: a.description,
    status: a.status,
    roles: a.roles ?? [],
    clientId: a.clientId,
    tokenExpirationSeconds: a.tokenExpirationSeconds,
    clientSecretLastRotatedAt: a.clientSecretLastRotatedAt,
    createdAt: a.createdAt,
    updatedAt: a.updatedAt,
    lastActiveAt: a.lastActiveAt,
  }
}

function normalizeRole(r: any): Role {
  return {
    roleId: r.roleId ?? r.id,
    id: r.roleId ?? r.id,
    projectId: r.projectId,
    name: r.name,
    description: r.description,
    status: r.status,
    createdAt: r.createdAt,
    updatedAt: r.updatedAt,
  }
}

function normalizeTool(t: any): Tool {
  const normalizedType: ToolType | undefined = t.type === 'HTTP_API' ? 'HTTP' : t.type === 'MCP_TOOL' ? 'MCP' : t.type
  return {
    toolId: t.toolId ?? t.id,
    id: t.toolId ?? t.id,
    projectId: t.projectId,
    name: t.name,
    description: t.description,
    status: t.status,
    type: normalizedType,
    baseUrl: t.baseUrl,
    invokePathTemplate: t.invokePathTemplate,
    httpMethod: t.httpMethod,
    timeoutMs: t.timeoutMs,
    inputSchemaJson: t.inputSchemaJson,
    createdAt: t.createdAt,
    updatedAt: t.updatedAt,
  }
}

function normalizePage<T, U>(page: Page<T>, mapper: (input: T) => U): Page<U> {
  return {
    ...page,
    content: (page.content ?? []).map(mapper),
  }
}

export async function listProjects(params?: { page?: number; size?: number; status?: ProjectStatus }) {
  return await tryWithFallback(
    () => adminHttp.get<Page<Project>>('/api/v1/admin/projects', { params }),
    () => adminHttp.get<Page<Project>>('/api/v1/projects', { params }),
  )
}

export async function createProject(body: ProjectCreateRequest) {
  return await tryWithFallback(
    () => adminHttp.post<Project>('/api/v1/admin/projects', body),
    () => adminHttp.post<Project>('/api/v1/projects', body),
  )
}

export async function listAgents(projectOrParams?: string | { page?: number; size?: number; status?: string }, params?: { page?: number; size?: number; status?: string }) {
  const projectId = requireProjectId(typeof projectOrParams === 'string' ? projectOrParams : undefined)
  const query = typeof projectOrParams === 'string' ? params : projectOrParams
  const page = await tryWithFallback(
    () => adminHttp.get<Page<any>>(projectPath(projectId, '/agents'), { params: query }),
    () => adminHttp.get<Page<any>>('/api/v1/agents', { params: query }),
  )
  return normalizePage(page, normalizeAgent)
}

export async function listTools(projectOrParams?: string | { page?: number; size?: number; status?: string }, params?: { page?: number; size?: number; status?: string }) {
  const projectId = requireProjectId(typeof projectOrParams === 'string' ? projectOrParams : undefined)
  const query = typeof projectOrParams === 'string' ? params : projectOrParams
  const page = await tryWithFallback(
    () => adminHttp.get<Page<any>>(projectPath(projectId, '/tools'), { params: query }),
    () => adminHttp.get<Page<any>>('/api/v1/tools', { params: query }),
  )
  return normalizePage(page, normalizeTool)
}

export async function upsertAgentToolPolicy(input: {
  projectId?: string
  agentId: string
  toolId: string
  effect: PolicyEffect
}) {
  const { projectId, agentId, toolId, ...body } = input
  const resolvedProjectId = requireProjectId(projectId)
  return await tryWithFallback(
    () => adminHttp.put(projectPath(resolvedProjectId, `/policies/agents/${agentId}/tools/${toolId}`), body),
    () => adminHttp.put(`/api/v1/policies/agents/${agentId}/tools/${toolId}`, body),
  )
}

export async function deleteAgentToolPolicy(projectOrAgentId: string, agentIdOrToolId: string, maybeToolId?: string) {
  const projectId = requireProjectId(maybeToolId ? projectOrAgentId : undefined)
  const agentId = maybeToolId ? agentIdOrToolId : projectOrAgentId
  const toolId = maybeToolId ?? agentIdOrToolId
  return await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/policies/agents/${agentId}/tools/${toolId}`)),
    () => adminHttp.delete(`/api/v1/policies/agents/${agentId}/tools/${toolId}`),
  )
}

export async function listAgentToolPolicies(projectOrParams?: string | {
  page?: number
  size?: number
  agentId?: string
  toolId?: string
}, params?: {
  page?: number
  size?: number
  agentId?: string
  toolId?: string
}) {
  const projectId = requireProjectId(typeof projectOrParams === 'string' ? projectOrParams : undefined)
  const query = typeof projectOrParams === 'string' ? params : projectOrParams
  const page = await tryWithFallback(
    () => adminHttp.get<Page<PolicyResponse>>(projectPath(projectId, '/policies/agents/tools'), { params: query }),
    () => adminHttp.get<Page<PolicyResponse>>('/api/v1/policies/agents/tools', { params: query }),
  )

  return {
    ...page,
    content: (page.content ?? []).map(
      (p): AgentToolPolicy => ({
        policyId: p.policyId,
        agentId: p.subjectId,
        toolId: p.toolId,
        effect: p.effect,
        createdAt: p.createdAt,
      }),
    ),
  } satisfies Page<AgentToolPolicy>
}

export async function listRoleToolPolicies(projectOrParams?: string | {
  page?: number
  size?: number
  roleId?: string
  toolId?: string
}, params?: {
  page?: number
  size?: number
  roleId?: string
  toolId?: string
}) {
  const projectId = requireProjectId(typeof projectOrParams === 'string' ? projectOrParams : undefined)
  const query = typeof projectOrParams === 'string' ? params : projectOrParams
  const page = await tryWithFallback(
    () => adminHttp.get<Page<PolicyResponse>>(projectPath(projectId, '/policies/roles/tools'), { params: query }),
    () => adminHttp.get<Page<PolicyResponse>>('/api/v1/policies/roles/tools', { params: query }),
  )

  return {
    ...page,
    content: (page.content ?? []).map(
      (p): SubjectToolPolicy => ({
        policyId: p.policyId,
        subjectId: p.subjectId,
        toolId: p.toolId,
        effect: p.effect,
        createdAt: p.createdAt,
      }),
    ),
  } satisfies Page<SubjectToolPolicy>
}

export async function queryAuditEvents(params: {
  projectId?: string
  from?: string
  to?: string
  agentId?: string
  toolId?: string
  actorType?: 'ADMIN' | 'AGENT' | 'SYSTEM'
  eventType?: string
  requestId?: string
  decision?: 'ALLOW' | 'DENY'
  status?: 'ALLOW' | 'DENY'
  page?: number
  size?: number
  sort?: 'asc' | 'desc'
}) {
  const { projectId, ...query } = params
  const resolvedProjectId = requireProjectId(projectId)
  const res = await tryWithFallback(
    () => adminHttp.get<Page<AuditEvent>>(projectPath(resolvedProjectId, '/audit/events'), { params: { ...query, decision: query.decision ?? query.status } }),
    () => adminHttp.get<Page<AuditEvent>>('/api/v1/audit/events', { params: query }),
  )
  return {
    ...res,
    content: (res.content ?? []).map((e) => ({
      ...e,
      agentId: e.agentId ?? e.actorId ?? null,
    })),
  }
}

export async function getRequestTrace(projectOrRequestId: string, maybeRequestId?: string) {
  const projectId = requireProjectId(maybeRequestId ? projectOrRequestId : undefined)
  const requestId = maybeRequestId ?? projectOrRequestId
  const list = await tryWithFallback(
    () => adminHttp.get<AuditEvent[]>(projectPath(projectId, `/audit/requests/${requestId}/trace`)),
    () => adminHttp.get<AuditEvent[]>(`/api/v1/audit/requests/${requestId}/trace`),
  )
  return (list ?? []).map((e) => ({
    ...e,
    agentId: e.agentId ?? e.actorId ?? null,
  }))
}

export async function gatewayExecute(body: unknown) {
  const res = await agentHttp.post('/api/v1/gateway/execute', body)
  return res.data
}

export async function loginAdmin(body: AdminLoginRequest) {
  const res = await adminHttp.post<AdminSession>('/api/v1/auth/login', body)
  return res.data
}

export async function getCurrentAdmin() {
  const res = await adminHttp.get<AdminSession>('/api/v1/auth/me')
  return res.data
}

export async function logoutAdmin() {
  await adminHttp.post('/api/v1/auth/logout')
}

export type AgentCreateRequest = {
  name: string
  description?: string | null
  tokenExpirationSeconds?: number | null
}

export type AgentUpdateRequest = {
  name: string
  description?: string | null
  tokenExpirationSeconds?: number | null
}

export type CreateAgentResponse = {
  id: string
  name: string
  description?: string | null
  clientId: string
  clientSecret: string
  tokenExpirationSeconds: number
  status: AgentStatus
  createdAt: string
}

export type RotateClientSecretResponse = {
  agentId: string
  clientId: string
  clientSecret: string
  rotatedAt: string
}

export type ToolCreateRequest = {
  name: string
  description?: string | null
  type: ToolType
  baseUrl?: string | null
  invokePathTemplate?: string | null
  httpMethod?: string | null
  timeoutMs?: number | null
  inputSchemaJson?: string | null
}

export type ToolUpdateRequest = ToolCreateRequest

export async function createAgent(projectOrBody: string | AgentCreateRequest, maybeBody?: AgentCreateRequest) {
  const projectId = requireProjectId(typeof projectOrBody === 'string' ? projectOrBody : undefined)
  const body = (typeof projectOrBody === 'string' ? maybeBody : projectOrBody) as AgentCreateRequest
  return await tryWithFallback(
    () => adminHttp.post<any>(projectPath(projectId, '/agents'), body),
    () => adminHttp.post<any>('/api/v1/agents', body),
  )
}

export async function getAgent(projectId: string, agentId: string) {
  const agent = await tryWithFallback(
    () => adminHttp.get<any>(projectPath(projectId, `/agents/${agentId}`)),
    () => adminHttp.get<any>(`/api/v1/agents/${agentId}`),
  )
  return normalizeAgent(agent)
}

export async function updateAgent(projectOrAgentId: string, agentIdOrBody: string | AgentUpdateRequest, maybeBody?: AgentUpdateRequest) {
  const hasProjectId = typeof agentIdOrBody === 'string'
  const projectId = requireProjectId(hasProjectId ? projectOrAgentId : undefined)
  const agentId = hasProjectId ? (agentIdOrBody as string) : projectOrAgentId
  const body = (hasProjectId ? maybeBody : agentIdOrBody) as AgentUpdateRequest
  const agent = await tryWithFallback(
    () => adminHttp.put<any>(projectPath(projectId, `/agents/${agentId}`), body),
    () => adminHttp.put<any>(`/api/v1/agents/${agentId}`, body),
  )
  return normalizeAgent(agent)
}

export async function rotateClientSecret(projectOrAgentId: string, maybeAgentId?: string) {
  const projectId = requireProjectId(maybeAgentId ? projectOrAgentId : undefined)
  const agentId = maybeAgentId ?? projectOrAgentId
  return await tryWithFallback(
    () => adminHttp.post<RotateClientSecretResponse>(projectPath(projectId, `/agents/${agentId}/rotate-secret`)),
    () => adminHttp.post<RotateClientSecretResponse>(`/api/v1/agents/${agentId}/rotate-secret`),
  )
}

export async function createTool(projectOrBody: string | ToolCreateRequest, maybeBody?: ToolCreateRequest) {
  const projectId = requireProjectId(typeof projectOrBody === 'string' ? projectOrBody : undefined)
  const body = (typeof projectOrBody === 'string' ? maybeBody : projectOrBody) as ToolCreateRequest
  const normalizedBody = {
    ...body,
    type: body.type === 'HTTP_API' ? 'HTTP' : body.type === 'MCP_TOOL' ? 'MCP' : body.type,
  }
  const tool = await tryWithFallback(
    () => adminHttp.post<any>(projectPath(projectId, '/tools'), normalizedBody),
    () => adminHttp.post<any>('/api/v1/tools', normalizedBody),
  )
  return normalizeTool(tool)
}

export async function getTool(projectId: string, toolId: string) {
  const tool = await tryWithFallback(
    () => adminHttp.get<any>(projectPath(projectId, `/tools/${toolId}`)),
    () => adminHttp.get<any>(`/api/v1/tools/${toolId}`),
  )
  return normalizeTool(tool)
}

export async function updateTool(projectOrToolId: string, toolIdOrBody: string | ToolUpdateRequest, maybeBody?: ToolUpdateRequest) {
  const hasProjectId = typeof toolIdOrBody === 'string'
  const projectId = requireProjectId(hasProjectId ? projectOrToolId : undefined)
  const toolId = hasProjectId ? (toolIdOrBody as string) : projectOrToolId
  const body = (hasProjectId ? maybeBody : toolIdOrBody) as ToolUpdateRequest
  const normalizedBody = {
    ...body,
    type: body.type === 'HTTP_API' ? 'HTTP' : body.type === 'MCP_TOOL' ? 'MCP' : body.type,
  }
  const tool = await tryWithFallback(
    () => adminHttp.put<any>(projectPath(projectId, `/tools/${toolId}`), normalizedBody),
    () => adminHttp.put<any>(`/api/v1/tools/${toolId}`, normalizedBody),
  )
  return normalizeTool(tool)
}

export async function setToolStatus(projectOrToolId: string, toolIdOrStatus: string | ToolStatus, maybeStatus?: ToolStatus) {
  const hasProjectId = typeof maybeStatus === 'string'
  const projectId = requireProjectId(hasProjectId ? projectOrToolId : undefined)
  const toolId = hasProjectId ? (toolIdOrStatus as string) : projectOrToolId
  const status = (hasProjectId ? maybeStatus : toolIdOrStatus) as ToolStatus
  const tool = await tryWithFallback(
    () => adminHttp.patch<any>(projectPath(projectId, `/tools/${toolId}/status`), { status }),
    () => adminHttp.patch<any>(`/api/v1/tools/${toolId}/status`, { status }),
  )
  return normalizeTool(tool)
}

export async function deleteTool(projectOrToolId: string, maybeToolId?: string) {
  const projectId = requireProjectId(maybeToolId ? projectOrToolId : undefined)
  const toolId = maybeToolId ?? projectOrToolId
  return await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/tools/${toolId}`)),
    () => adminHttp.delete(`/api/v1/tools/${toolId}`),
  )
}

// ---------------------------------------------------------------------------
// Agent lifecycle (status + delete) and role assignment
// ---------------------------------------------------------------------------

export async function setAgentStatus(projectOrAgentId: string, agentIdOrStatus: string | AgentStatus, maybeStatus?: AgentStatus) {
  const hasProjectId = typeof maybeStatus === 'string'
  const projectId = requireProjectId(hasProjectId ? projectOrAgentId : undefined)
  const agentId = hasProjectId ? (agentIdOrStatus as string) : projectOrAgentId
  const status = (hasProjectId ? maybeStatus : agentIdOrStatus) as AgentStatus
  const agent = await tryWithFallback(
    () => adminHttp.patch<any>(projectPath(projectId, `/agents/${agentId}/status`), { status }),
    () => adminHttp.patch<any>(`/api/v1/agents/${agentId}/status`, { status }),
  )
  return normalizeAgent(agent)
}

export async function deleteAgent(projectOrAgentId: string, maybeAgentId?: string) {
  const projectId = requireProjectId(maybeAgentId ? projectOrAgentId : undefined)
  const agentId = maybeAgentId ?? projectOrAgentId
  return await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/agents/${agentId}`)),
    () => adminHttp.delete(`/api/v1/agents/${agentId}`),
  )
}

export async function assignAgentRole(projectId: string, agentId: string, roleId: string) {
  await tryWithFallback(
    () => adminHttp.post(projectPath(projectId, `/roles/${roleId}/agents/${agentId}`)),
    () => adminHttp.post(`/api/v1/agents/${agentId}/roles`, { roleId }),
  )
}

export async function removeAgentRole(projectId: string, agentId: string, roleId: string) {
  await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/roles/${roleId}/agents/${agentId}`)),
    () => adminHttp.delete(`/api/v1/agents/${agentId}/roles/${roleId}`),
  )
}

// ---------------------------------------------------------------------------
// Roles (RBAC)
// ---------------------------------------------------------------------------

export async function listRoles(projectOrParams?: string | { page?: number; size?: number; status?: string }, params?: { page?: number; size?: number; status?: string }) {
  const projectId = requireProjectId(typeof projectOrParams === 'string' ? projectOrParams : undefined)
  const query = typeof projectOrParams === 'string' ? params : projectOrParams
  const page = await tryWithFallback(
    () => adminHttp.get<Page<any>>(projectPath(projectId, '/roles'), { params: query }),
    () => adminHttp.get<Page<any>>('/api/v1/roles', { params: query }),
  )
  return normalizePage(page, normalizeRole)
}

export async function getRole(projectId: string, roleId: string) {
  const role = await tryWithFallback(
    () => adminHttp.get<any>(projectPath(projectId, `/roles/${roleId}`)),
    () => adminHttp.get<any>(`/api/v1/roles/${roleId}`),
  )
  return normalizeRole(role)
}

export async function createRole(projectId: string, body: RoleCreateRequest) {
  const role = await tryWithFallback(
    () => adminHttp.post<any>(projectPath(projectId, '/roles'), body),
    () => adminHttp.post<any>('/api/v1/roles', body),
  )
  return normalizeRole(role)
}

export async function updateRole(projectId: string, roleId: string, body: RoleUpdateRequest) {
  const role = await tryWithFallback(
    () => adminHttp.put<any>(projectPath(projectId, `/roles/${roleId}`), body),
    () => adminHttp.put<any>(`/api/v1/roles/${roleId}`, body),
  )
  return normalizeRole(role)
}

export async function setRoleStatus(projectId: string, roleId: string, status: RoleStatus) {
  const role = await tryWithFallback(
    () => adminHttp.patch<any>(projectPath(projectId, `/roles/${roleId}/status`), { status }),
    () => adminHttp.patch<any>(`/api/v1/roles/${roleId}/status`, { status }),
  )
  return normalizeRole(role)
}

export async function deleteRole(projectId: string, roleId: string) {
  return await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/roles/${roleId}`)),
    () => adminHttp.delete(`/api/v1/roles/${roleId}`),
  )
}

// ---------------------------------------------------------------------------
// Role -> Tool policies (subject = role)
// ---------------------------------------------------------------------------

export async function upsertRoleToolPolicy(input: {
  projectId: string
  roleId: string
  toolId: string
  effect: PolicyEffect
}) {
  const { projectId, roleId, toolId, ...body } = input
  return await tryWithFallback(
    () => adminHttp.put(projectPath(projectId, `/policies/roles/${roleId}/tools/${toolId}`), body),
    () => adminHttp.put(`/api/v1/policies/roles/${roleId}/tools/${toolId}`, body),
  )
}

export async function deleteRoleToolPolicy(projectId: string, roleId: string, toolId: string) {
  return await tryWithFallback(
    () => adminHttp.delete(projectPath(projectId, `/policies/roles/${roleId}/tools/${toolId}`)),
    () => adminHttp.delete(`/api/v1/policies/roles/${roleId}/tools/${toolId}`),
  )
}


