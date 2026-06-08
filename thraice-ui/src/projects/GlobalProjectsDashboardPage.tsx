import {useState} from 'react'
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query'
import {createProject, listProjects} from '../api/thraice'
import {queryKeys} from '../shared/queryKeys'
import {PageToolbar} from '../ui/components/PageToolbar'
import {DataState} from '../ui/components/DataState'
import {Drawer} from '../ui/components/Drawer'
import {useSwitchProject} from './switchProjectContext'

function CreateProjectForm({ onClose }: { onClose: () => void }) {
  const qc = useQueryClient()
  const switchProject = useSwitchProject()
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')

  const createMut = useMutation({
    mutationFn: () => createProject({ name: name.trim(), description: description.trim() }),
    onSuccess: async (project) => {
      await qc.invalidateQueries({ queryKey: queryKeys.projects() })
      onClose()
      switchProject(project.projectId)
    },
  })

  return (
    <section className="Card">
      <h2>Create project</h2>
      <p className="muted">
        A project is an isolation boundary (realm). Agents, roles, policies, tools, service accounts
        and audit are scoped inside it.
      </p>

      <div className="Field" style={{ marginTop: 10 }}>
        <span className="Field__label">Name</span>
        <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Production" autoFocus />
      </div>

      <div className="Field" style={{ marginTop: 10 }}>
        <span className="Field__label">Description</span>
        <input value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Optional summary" />
      </div>

      <div className="row" style={{ marginTop: 12 }}>
        <button
          type="button"
          className="Button"
          disabled={name.trim().length === 0 || createMut.isPending}
          onClick={() => createMut.mutate()}
        >
          Create &amp; open
        </button>
        <button type="button" className="Button Button--secondary" onClick={onClose}>
          Cancel
        </button>
      </div>
      {createMut.isError ? (
        <div className="error small" style={{ marginTop: 8 }}>
          {(createMut.error as Error).message}
        </div>
      ) : null}
    </section>
  )
}

export function GlobalProjectsDashboardPage() {
  const switchProject = useSwitchProject()
  const [creating, setCreating] = useState(false)
  const projectsQ = useQuery({
    queryKey: queryKeys.projects({ page: 0, size: 200 }),
    queryFn: () => listProjects({ page: 0, size: 200 }),
  })

  const projects = projectsQ.data?.content ?? []

  return (
    <div className="Page">
      <PageToolbar
        title="Projects"
        description={<>Select a project to manage its identities, policies, tools and audit trail.</>}
        actions={
          !creating ? (
            <button type="button" className="Button" onClick={() => setCreating(true)}>
              New project
            </button>
          ) : null
        }
      />

      <Drawer title="Create project" isOpen={creating} onClose={() => setCreating(false)}>
        <CreateProjectForm onClose={() => setCreating(false)} />
      </Drawer>

      {projectsQ.isLoading ? (
        <section className="Card section">
          <DataState state="loading" title="Loading projects…" />
        </section>
      ) : null}

      {projectsQ.isError ? (
        <section className="Card section">
          <DataState state="error" title="Projects unavailable" description={<span className="mono">{(projectsQ.error as Error).message}</span>} />
        </section>
      ) : null}

      {projects.length === 0 && !creating ? (
        <section className="Card section">
          <DataState
            state="empty"
            title="No projects yet"
            description={<>Create your first project to begin configuring agents and access control.</>}
          />
        </section>
      ) : null}

      {projects.length > 0 ? (
        <div className="ProjectGrid section">
          {projects.map((p) => (
            <button
              key={p.projectId}
              type="button"
              className="ProjectCard"
              onClick={() => switchProject(p.projectId)}
              aria-label={`Open project ${p.name}`}
            >
              <div className="ProjectCard__head">
                <div className="ProjectCard__name">{p.name}</div>
                <span className={p.status === 'ACTIVE' ? 'Pill Pill--ok' : 'Pill Pill--warn'}>{p.status}</span>
              </div>
              <div className="ProjectCard__desc muted">{p.description || 'No description'}</div>
              <div className="ProjectCard__meta">
                <span className="muted small">project</span>
                  <span className="mono small">{p.projectId.slice(0, 12)}…</span>
              </div>
            </button>
          ))}
        </div>
      ) : null}
    </div>
  )
}

