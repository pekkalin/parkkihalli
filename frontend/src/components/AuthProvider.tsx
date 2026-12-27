import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { getCurrentUser, login as loginRequest, logout as logoutRequest } from '../api/parkingApi'
import { AuthContext } from '../hooks/authContext'
import type { CurrentUser } from '../types'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null)
  const [resolving, setResolving] = useState(true)

  useEffect(() => {
    // A 401 here is the ordinary answer for a visitor who is not signed in, not an error.
    // oxlint-disable-next-line react/set-state-in-effect
    getCurrentUser()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setResolving(false))
  }, [])

  const login = useCallback(async (username: string, password: string) => {
    setUser(await loginRequest(username, password))
  }, [])

  const logout = useCallback(async () => {
    await logoutRequest()
    setUser(null)
  }, [])

  return (
    <AuthContext.Provider value={{ user, resolving, login, logout }}>{children}</AuthContext.Provider>
  )
}
