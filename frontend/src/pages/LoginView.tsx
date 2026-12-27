import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { ParkingApiError } from '../api/parkingApi'
import { useAuth } from '../hooks/authContext'

export function LoginView() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  // Where the visitor was heading before the guard sent them here.
  const destination = (location.state as { from?: string } | null)?.from ?? '/admin'

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await login(username, password)
      navigate(destination, { replace: true })
    } catch (err) {
      setError(err instanceof ParkingApiError ? err.message : 'Kirjautuminen epäonnistui')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="gate login">
      <h2>Kirjaudu sisään</h2>
      <form onSubmit={handleSubmit}>
        <label htmlFor="username">Käyttäjätunnus</label>
        <input
          id="username"
          autoComplete="username"
          value={username}
          onChange={(event) => setUsername(event.target.value)}
          required
        />

        <label htmlFor="password">Salasana</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          required
        />

        <button type="submit" className="submit-button" disabled={submitting}>
          Kirjaudu
        </button>
      </form>

      {error && <p className="message-error">{error}</p>}
    </section>
  )
}
