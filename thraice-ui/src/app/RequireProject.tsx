import {useEffect} from 'react'
import {Navigate, Outlet, useParams} from 'react-router-dom'
import {useProjects} from '../projects/projectContext'

/**
 * Guards project-context routes. Ensures the `:projectId` exists in the registry
 * and is the active project (handles deep links + cache reset on entry).
 */
export function RequireProject() {
  const { projectId } = useParams()
  const { activeProjectId, enterProject } = useProjects()

  useEffect(() => {
    if (projectId && activeProjectId !== projectId) {
      enterProject(projectId)
    }
  }, [projectId, activeProjectId, enterProject])

  if (!projectId) {
    return <Navigate to="/projects" replace />
  }

  return <Outlet />
}

