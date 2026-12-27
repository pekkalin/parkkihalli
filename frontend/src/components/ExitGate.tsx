import { useState } from 'react'
import { exitGarage, ParkingApiError } from '../api/parkingApi'
import type { ExitResult } from '../types'

interface ExitGateProps {
  onExitSuccess: () => Promise<void>
}

function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60)
  const remainingMinutes = minutes % 60
  if (hours === 0) {
    return `${remainingMinutes} min`
  }
  return `${hours} h ${remainingMinutes} min`
}

export function ExitGate({ onExitSuccess }: ExitGateProps) {
  const [licensePlate, setLicensePlate] = useState('')
  const [result, setResult] = useState<ExitResult | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!licensePlate.trim()) {
      return
    }

    setSubmitting(true)
    setError(null)
    setResult(null)
    try {
      const exitResult = await exitGarage(licensePlate.trim().toUpperCase())
      setResult(exitResult)
      setLicensePlate('')
      await onExitSuccess()
    } catch (err) {
      setError(err instanceof ParkingApiError ? err.message : 'Uloskirjautuminen epäonnistui')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="gate">
      <h2>Uloskirjautumisportti</h2>

      <form onSubmit={handleSubmit}>
        <label htmlFor="exit-plate">Rekisterinumero</label>
        <input
          id="exit-plate"
          value={licensePlate}
          onChange={(event) => setLicensePlate(event.target.value)}
          placeholder="ABC-123"
          required
        />
        <button type="submit" className="submit-button" disabled={submitting}>
          Aja ulos
        </button>
      </form>

      {error && <p className="message-error">{error}</p>}

      {result && (
        <div className="receipt">
          <p>
            Auto <strong>{result.licensePlate}</strong> ajoi ulos paikalta {result.spotNumber}.
          </p>
          <p>Pysäköinnin kesto: {formatDuration(result.durationMinutes)}</p>
          <p className="price">Hinta: {result.priceEuros.toFixed(2)} €</p>
        </div>
      )}
    </section>
  )
}
