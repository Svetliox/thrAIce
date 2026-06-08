import {type ReactNode, useCallback, useEffect, useMemo, useState} from 'react'
import {useQueryClient} from '@tanstack/react-query'
import axios from 'axios'
import {type AdminPrincipal, getCurrentAdmin, loginAdmin, logoutAdmin} from '../api/thraice'
import {AdminAuthContext, type AdminAuthContextValue, type LoginInput} from './adminAuthContext'
import {clearAdminToken, readAdminToken, writeAdminToken} from './adminTokenStore'

function getErrorMessage(error: unknown) {
  if (axios.isAxiosError(error)) {
    return error.response?.data?.message ?? error.message
  }
  return error instanceof Error ? error.message : 'Authentication failed'
}

export function AdminAuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState<string | null>(() => readAdminToken())
  const [principal, setPrincipal] = useState<AdminPrincipal | null>(null)
  const [isRestoring, setIsRestoring] = useState<boolean>(() => !!readAdminToken())
  const [error, setError] = useState<string | null>(null)

  const applyLogoutState = useCallback(() => {
    clearAdminToken()
    setToken(null)
    setPrincipal(null)
    setError(null)
    queryClient.clear()
  }, [queryClient])

  const login = useCallback(async (input: LoginInput) => {
    setError(null)
    const session = await loginAdmin(input)
    if (session.token) {
      writeAdminToken(session.token)
      setToken(session.token)
    }
    setPrincipal(session.principal)
    await queryClient.invalidateQueries()
  }, [queryClient])

  const logout = useCallback(async () => {
    try {
      if (readAdminToken()) {
        await logoutAdmin()
      }
    } catch {
      // Stateless logout: client token removal is authoritative for the UI.
    } finally {
      applyLogoutState()
    }
  }, [applyLogoutState])

  const clearError = useCallback(() => setError(null), [])

  useEffect(() => {
    let cancelled = false

    async function restoreSession() {
      if (!token) {
        setIsRestoring(false)
        return
      }

      try {
        const session = await getCurrentAdmin()
        if (!cancelled) {
          setPrincipal(session.principal)
          setError(null)
        }
      } catch (err) {
        if (!cancelled) {
          applyLogoutState()
          setError(getErrorMessage(err))
        }
      } finally {
        if (!cancelled) {
          setIsRestoring(false)
        }
      }
    }

    void restoreSession()
    return () => {
      cancelled = true
    }
  }, [applyLogoutState, token])

  const value = useMemo<AdminAuthContextValue>(() => ({
    token,
    principal,
    isAuthenticated: !!token && !!principal,
    isRestoring,
    error,
    login: async (input) => {
      try {
        await login(input)
      } catch (err) {
        setError(getErrorMessage(err))
        throw err
      }
    },
    logout,
    clearError,
  }), [clearError, error, isRestoring, login, logout, principal, token])

  return <AdminAuthContext.Provider value={value}>{children}</AdminAuthContext.Provider>
}



