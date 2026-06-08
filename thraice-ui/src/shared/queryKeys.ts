/**
 * Centralized React Query keys.
 *
 * Server state is scoped under a `projectId` so that switching project context
 * (which calls queryClient.clear()) gives each project an isolated cache.
 */
export const queryKeys = {
  projects: (params?: unknown) =>
    ['global', 'projects', params ?? {}] as const,
  agents: (projectId: string, params?: unknown) =>
    ['project', projectId, 'agents', params ?? {}] as const,
  agent: (projectId: string, agentId: string) =>
    ['project', projectId, 'agent', agentId] as const,
  roles: (projectId: string, params?: unknown) =>
    ['project', projectId, 'roles', params ?? {}] as const,
  tools: (projectId: string, params?: unknown) =>
    ['project', projectId, 'tools', params ?? {}] as const,
  policies: (projectId: string, params?: unknown) =>
    ['project', projectId, 'policies', 'agents-tools', params ?? {}] as const,
  rolePolicies: (projectId: string, params?: unknown) =>
    ['project', projectId, 'policies', 'roles-tools', params ?? {}] as const,
  audit: (projectId: string, params?: unknown) =>
    ['project', projectId, 'audit', params ?? {}] as const,
  auditTrace: (projectId: string, requestId: string) =>
    ['project', projectId, 'audit-trace', requestId] as const,
}

