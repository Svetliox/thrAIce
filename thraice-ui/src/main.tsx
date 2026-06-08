import React from 'react'
import ReactDOM from 'react-dom/client'
import {QueryClient, QueryClientProvider} from '@tanstack/react-query'
import {RouterProvider} from 'react-router-dom'
import {Toaster} from 'sonner'
import {router} from './router'
import {AdminAuthProvider} from './auth/adminAuth'
import {ProjectProvider} from './projects/projectContext'
import {ErrorBoundary} from './shared/ui/ErrorBoundary'
import './index.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 0,
      refetchOnWindowFocus: false,
    },
    mutations: {
      retry: 0,
    },
  },
})

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <ErrorBoundary>
      <QueryClientProvider client={queryClient}>
        <AdminAuthProvider>
          <ProjectProvider>
            <RouterProvider router={router} />
            <Toaster position="top-right" richColors />
          </ProjectProvider>
        </AdminAuthProvider>
      </QueryClientProvider>
    </ErrorBoundary>
  </React.StrictMode>,
)
