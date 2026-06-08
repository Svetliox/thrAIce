import {createContext} from 'react'
import type {AdminPrincipal} from '../api/thraice'

export type LoginInput = {
  username: string
  password: string
}

export type AdminAuthContextValue = {
  token: string | null
  principal: AdminPrincipal | null
  isAuthenticated: boolean
  isRestoring: boolean
  error: string | null
  login: (input: LoginInput) => Promise<void>
  logout: () => Promise<void>
  clearError: () => void
}

export const AdminAuthContext = createContext<AdminAuthContextValue | null>(null)

