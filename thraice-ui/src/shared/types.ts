/**
 * Shared domain types.
 *
 * Server DTO types live alongside the API client in `src/api/thraice.ts`.
 * Re-exported here so domain modules can import from a single `shared` surface.
 */
export type {
  Page,
  Agent,
  AgentStatus,
  AgentCreateRequest,
  AgentUpdateRequest,
  CreateAgentResponse,
  RotateClientSecretResponse,
  Role,
  RoleStatus,
  RoleCreateRequest,
  RoleUpdateRequest,
  Tool,
  ToolStatus,
  ToolType,
  ToolCreateRequest,
  ToolUpdateRequest,
  PolicyEffect,
  AgentToolPolicy,
  AuditEvent,
  AdminPrincipal,
  AdminSession,
} from '../api/thraice'

