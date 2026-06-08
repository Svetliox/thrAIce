/* eslint-disable react-refresh/only-export-components */
import {createContext, type ReactNode, useCallback, useContext, useMemo, useState} from 'react'
import {useQueryClient} from '@tanstack/react-query'
import {clearActiveProjectId, readActiveProjectId, writeActiveProjectId} from './projectsStore'

type ProjectContextValue = {
  activeProjectId: string | null
  activeProject: { id: string; name: string; description?: string; status?: string } | null
  updateProject: (id: string, patch: Record<string, unknown>) => void
  deleteProject: (id: string) => void
  /** Enters a project context. Resets all cached server state (realm switch). */
  enterProject: (id: string) => void
  /** Leaves the active project and returns to the global dashboard. */
  exitProject: () => void
}

const ProjectContext = createContext<ProjectContextValue | null>(null)

export function ProjectProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [activeProjectId, setActiveProjectId] = useState<string | null>(() => readActiveProjectId())

  const enterProject = useCallback(
    (id: string) => {
      if (id === activeProjectId) return
      // Realm-switch semantics: drop every cached query so the new project
      // loads from scratch with no cross-project bleed.
      queryClient.clear()
      writeActiveProjectId(id)
      setActiveProjectId(id)
    },
    [activeProjectId, queryClient],
  )

  const exitProject = useCallback(() => {
    queryClient.clear()
    clearActiveProjectId()
    setActiveProjectId(null)
  }, [queryClient])

  const value = useMemo<ProjectContextValue>(
    () => ({
      activeProjectId,
      activeProject: null,
      updateProject: () => {},
      deleteProject: () => {},
      enterProject,
      exitProject,
    }),
    [activeProjectId, enterProject, exitProject],
  )

  return <ProjectContext.Provider value={value}>{children}</ProjectContext.Provider>
}

export function useProjects() {
  const ctx = useContext(ProjectContext)
  if (!ctx) throw new Error('useProjects must be used within ProjectProvider')
  return ctx
}


