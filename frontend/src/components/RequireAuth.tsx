import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../hooks/authContext'
import type { ReactNode } from 'react'

/**
 * Keeps the attendant view out of reach until the session is known. The server enforces this
 * independently — this only spares the visitor a screen full of failed requests.
 */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { user, resolving } = useAuth()
  const location = useLocation()

  if (resolving) {
    return <p>Tarkistetaan kirjautumista…</p>
  }

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }

  return <>{children}</>
}
