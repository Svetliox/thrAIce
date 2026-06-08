import {Navigate, Outlet, useLocation} from 'react-router-dom'
import {useAdminAuth} from '../../auth/useAdminAuth'
import {DataState} from '../components/DataState'

export function RequireAdminAuth() {
  const auth = useAdminAuth()
  const location = useLocation()

  if (auth.isRestoring) {
    return <DataState state="loading" title="Restoring admin session" description="Checking your control-plane access token." />
  }

  if (!auth.isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  return <Outlet />
}


