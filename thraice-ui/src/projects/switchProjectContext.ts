import {useCallback} from 'react'
import {useNavigate} from 'react-router-dom'
import {useProjects} from './projectContext'

/**
 * Returns a function that performs a full Keycloak-style realm switch:
 * resets cached server state (via context) and routes into the new project.
 */
export function useSwitchProject() {
  const { enterProject } = useProjects()
  const navigate = useNavigate()

  return useCallback(
    (projectId: string) => {
      enterProject(projectId)
      navigate(`/projects/${projectId}/overview`)
    },
    [enterProject, navigate],
  )
}

export function useExitProject() {
  const { exitProject } = useProjects()
  const navigate = useNavigate()

  return useCallback(() => {
    exitProject()
    navigate('/projects')
  }, [exitProject, navigate])
}

