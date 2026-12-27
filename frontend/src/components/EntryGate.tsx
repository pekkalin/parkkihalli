import { useState } from 'react'
import { enterGarage, ParkingApiError } from '../api/parkingApi'
import type { GarageStatus, SpotStatus } from '../types'
import { SpotPicker } from './SpotPicker'

interface EntryGateProps {
  status: GarageStatus | null
  spots: SpotStatus[]
  refresh: () => Promise<void>
}

export function EntryGate({ status, spots, refresh }: EntryGateProps) {
  const [licensePlate, setLicensePlate] = useState('')
  const [pickedSpot, setPickedSpot] = useState<number | null>(null)
  const [message, setMessage] = useState<{ text: string; kind: 'success' | 'error' } | null>(null)
  const [submitting, setSubmitting] = useState(false)

  // Derived from the freshest spot list rather than kept as state: if someone else took the
  // picked spot, the selection lapses by itself and the form cannot be submitted into a
  // certain failure.
  const selectedSpot = spots.some((spot) => spot.spotNumber === pickedSpot && spot.free)
    ? pickedSpot
    : null

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!licensePlate.trim() || selectedSpot === null) {
      return
    }

    setSubmitting(true)
    setMessage(null)
    try {
      const result = await enterGarage(licensePlate.trim().toUpperCase(), selectedSpot)
      setMessage({
        text: `Auto ${result.licensePlate} ajettu paikalle ${result.spotNumber}.`,
        kind: 'success',
      })
      setLicensePlate('')
      setPickedSpot(null)
    } catch (err) {
      const text = err instanceof ParkingApiError ? err.message : 'Sisääntulo epäonnistui'
      setMessage({ text, kind: 'error' })
    } finally {
      // Also after a failure: the usual cause is that the spot situation changed.
      await refresh()
      setSubmitting(false)
    }
  }

  return (
    <section className="gate">
      <h2>Sisääntuloportti</h2>

      {status && (
        <p className={status.isFull ? 'status-full' : 'status-open'}>
          {status.isFull
            ? 'Halli on täynnä'
            : `Vapaita paikkoja: ${status.capacity - status.occupied} / ${status.capacity}`}
        </p>
      )}

      <form onSubmit={handleSubmit}>
        <label htmlFor="entry-plate">Rekisterinumero</label>
        <input
          id="entry-plate"
          value={licensePlate}
          onChange={(event) => setLicensePlate(event.target.value)}
          placeholder="ABC-123"
          disabled={status?.isFull}
          required
        />

        <p>Valitse pysäköintipaikka</p>
        <SpotPicker spots={spots} selectedSpot={selectedSpot} onSelect={setPickedSpot} />

        <button
          type="submit"
          className="submit-button"
          disabled={submitting || status?.isFull || selectedSpot === null}
        >
          Aja sisään
        </button>
      </form>

      {message && <p className={message.kind === 'error' ? 'message-error' : 'message-success'}>{message.text}</p>}
    </section>
  )
}
