import {createBrowserRouter, Navigate} from 'react-router-dom'
import {LoginPage} from './ui/pages/LoginPage'
import {RequireAdminAuth} from './ui/auth/RequireAdminAuth'
import {GlobalShell} from './app/GlobalShell'
import {ProjectShell} from './app/ProjectShell'
import {RequireProject} from './app/RequireProject'
import {GlobalProjectsDashboardPage} from './projects/GlobalProjectsDashboardPage'
import {ProjectHomeDashboardPage} from './projects/ProjectHomeDashboardPage'
import {AgentsPage} from './agents/AgentsPage'
import {RolesPage} from './roles/RolesPage'
import {PoliciesPage} from './policies/PoliciesPage'
import {ToolsPage} from './tools/ToolsPage'
import {AuditPage} from './audit/AuditPage'
import {NotFoundPage} from './app/pages/NotFoundPage'

export const router = createBrowserRouter([
  {
    path: '/login',
    element: <LoginPage />,
  },
  {
    element: <RequireAdminAuth />,
    children: [
      {
        element: <GlobalShell />,
        children: [
          { path: '/', element: <Navigate to="/projects" replace /> },
          { path: '/projects', element: <GlobalProjectsDashboardPage /> },
        ],
      },
      {
        path: '/projects/:projectId',
        element: <RequireProject />,
        children: [
          {
            element: <ProjectShell />,
            children: [
              { index: true, element: <Navigate to="overview" replace /> },
              { path: 'overview', element: <ProjectHomeDashboardPage /> },
              { path: 'agents', element: <AgentsPage /> },
              { path: 'roles', element: <RolesPage /> },
              { path: 'policies', element: <PoliciesPage /> },
              { path: 'tools', element: <ToolsPage /> },
              { path: 'audit', element: <AuditPage /> },
            ],
          },
        ],
      },
    ],
  },
  {
    path: '*',
    element: <NotFoundPage />,
  },
])
