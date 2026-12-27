import { createContext, useContext } from 'react'
import type { CurrentUser } from '../types'

export interface AuthState {
  user: CurrentUser | null
  /** True until the session cookie held by the browser has been checked against the server. */
  resolving: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthState | null>(null)

export function useAuth(): AuthState {
  const state = useContext(AuthContext)
  if (!state) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return state
}
