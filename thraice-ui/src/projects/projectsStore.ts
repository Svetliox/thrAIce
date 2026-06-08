/** Persisted active project pointer for project-scoped requests and route restore. */
const ACTIVE_PROJECT_KEY = 'thraice.activeProjectId'


export function readActiveProjectId(): string | null {
  if (typeof window === 'undefined') return null
  return window.localStorage.getItem(ACTIVE_PROJECT_KEY)
}

export function writeActiveProjectId(id: string) {
  if (typeof window === 'undefined') return
  window.localStorage.setItem(ACTIVE_PROJECT_KEY, id)
}

export function clearActiveProjectId() {
  if (typeof window === 'undefined') return
  window.localStorage.removeItem(ACTIVE_PROJECT_KEY)
}

