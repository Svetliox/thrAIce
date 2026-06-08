import axios from 'axios'
import {readActiveProjectId} from '../projects/projectsStore'

export const ADMIN_TOKEN_STORAGE_KEY = 'thraice.adminToken'
export const AGENT_TOKEN_STORAGE_KEY = 'thraice.agentToken'

/**
 * Strict rule:
 * - Dev: default to Vite proxy (relative /api) for convenience.
 * - Non-dev: MUST use an explicit API base URL.
 */
export function getApiBaseUrl(): string {
  const raw = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? ''
  const trimmed = raw.trim()

  // Dev convenience: proxy to backend via Vite.
  if (!trimmed && import.meta.env.DEV) return ''

  // Everything else: enforce explicit configuration.
  if (!trimmed) {
    throw new Error('VITE_API_BASE_URL is required outside development')
  }

  return trimmed.replace(/\/$/, '')
}

function readSessionStorage(key: string) {
  if (typeof window === 'undefined') return null
  return window.sessionStorage.getItem(key)
}

function readLocalStorage(key: string) {
  if (typeof window === 'undefined') return null
  return window.localStorage.getItem(key)
}

function createHttpClient(getToken: () => string | null, withProjectHeader: boolean) {
  const client = axios.create({
    baseURL: getApiBaseUrl(),
    headers: {
      'Content-Type': 'application/json',
    },
  })

  client.interceptors.request.use((config) => {
    const token = getToken()?.trim()
    if (token) {
      config.headers = config.headers ?? {}
      config.headers.Authorization = `Bearer ${token}`
    }
    const path = config.url ?? ''
    const isAuthSessionEndpoint = path.includes('/api/v1/auth/me') || path.includes('/api/v1/auth/logout')
    if (withProjectHeader && !isAuthSessionEndpoint) {
      const projectId = readActiveProjectId()?.trim()
      if (projectId) {
        config.headers = config.headers ?? {}
        config.headers['X-ThrAIce-Project'] = projectId
      }
    }
    return config
  })

  client.interceptors.response.use(
    (response) => response,
    async (error) => {
      if (!withProjectHeader) {
        return Promise.reject(error)
      }


      return Promise.reject(error)
    },
  )

  return client
}

export const adminHttp = createHttpClient(() => readSessionStorage(ADMIN_TOKEN_STORAGE_KEY), true)
export const agentHttp = createHttpClient(() => readLocalStorage(AGENT_TOKEN_STORAGE_KEY), false)

