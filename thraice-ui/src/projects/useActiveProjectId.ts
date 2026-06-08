import {useProjects} from './projectContext'
import {useQuery} from '@tanstack/react-query'
import {listProjects} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'

/**
 * Convenience hook returning the active project and project id.
 * Domain pages use `projectId` to scope React Query keys and request headers.
 */
export function useActiveProject() {
  const { activeProjectId } = useProjects()
  const query = useQuery({
    queryKey: queryKeys.projects({ page: 0, size: 200 }),
    queryFn: () => listProjects({ page: 0, size: 200 }),
  })

  return query.data?.content.find((project) => project.projectId === activeProjectId) ?? null
}

export function useActiveProjectId(): string | null {
  return useProjects().activeProjectId
}

