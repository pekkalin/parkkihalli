import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { RequireAuth } from './RequireAuth'
import { AuthContext, type AuthState } from '../hooks/authContext'

function renderAt(path: string, auth: Partial<AuthState>) {
  const value: AuthState = {
    user: null,
    resolving: false,
    login: async () => {},
    logout: async () => {},
    ...auth,
  }
  return render(
    <AuthContext.Provider value={value}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/login" element={<p>Kirjautumissivu</p>} />
          <Route
            path="/admin"
            element={
              <RequireAuth>
                <p>Salainen sisältö</p>
              </RequireAuth>
            }
          />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('RequireAuth', () => {
  it('sends a visitor without a session to the login page', () => {
    renderAt('/admin', { user: null })

    expect(screen.getByText('Kirjautumissivu')).toBeInTheDocument()
    expect(screen.queryByText('Salainen sisältö')).not.toBeInTheDocument()
  })

  it('lets a signed-in attendant through', () => {
    renderAt('/admin', { user: { username: 'vahtimestari' } })

    expect(screen.getByText('Salainen sisältö')).toBeInTheDocument()
  })

  /** Redirecting before the session is known would bounce a signed-in user on every reload. */
  it('waits instead of redirecting while the session is still being resolved', () => {
    renderAt('/admin', { user: null, resolving: true })

    expect(screen.queryByText('Kirjautumissivu')).not.toBeInTheDocument()
    expect(screen.queryByText('Salainen sisältö')).not.toBeInTheDocument()
  })
})
