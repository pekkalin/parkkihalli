import { useState } from 'react'
import { cancelParking, changeLicensePlate, forceExit, ParkingApiError } from '../api/parkingApi'
import { useActiveParkings } from '../hooks/useActiveParkings'
import type { ActiveParking } from '../types'

function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60)
  const remainingMinutes = minutes % 60
  return hours === 0 ? `${remainingMinutes} min` : `${hours} h ${remainingMinutes} min`
}

function formatEntryTime(isoTime: string): string {
  return new Date(isoTime).toLocaleString('fi-FI', { dateStyle: 'short', timeStyle: 'short' })
}

export function AdminView() {
  const { status, parkings, error, refresh } = useActiveParkings()
  const [notice, setNotice] = useState<{ text: string; kind: 'success' | 'error' } | null>(null)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [plateDraft, setPlateDraft] = useState('')
  const [busyId, setBusyId] = useState<number | null>(null)

  // The action reports its own success text, because some of them only know it once the
  // server has answered (the price a forced exit produced, for instance).
  const run = async (id: number, action: () => Promise<string>) => {
    setBusyId(id)
    setNotice(null)
    try {
      setNotice({ text: await action(), kind: 'success' })
    } catch (err) {
      const text = err instanceof ParkingApiError ? err.message : 'Toiminto epäonnistui'
      setNotice({ text, kind: 'error' })
    } finally {
      await refresh()
      setBusyId(null)
    }
  }

  const handleForceExit = (parking: ActiveParking) =>
    run(parking.id, async () => {
      const result = await forceExit(parking.id)
      return `Auto ${result.licensePlate} kirjattu ulos, hinta ${result.priceEuros.toFixed(2)} €.`
    })

  const handleCancel = (parking: ActiveParking) => {
    if (!window.confirm(`Poistetaanko paikan ${parking.spotNumber} pysäköinti kokonaan?`)) {
      return
    }
    return run(parking.id, async () => {
      await cancelParking(parking.id)
      return `Paikan ${parking.spotNumber} pysäköinti poistettu.`
    })
  }

  const startEditing = (parking: ActiveParking) => {
    setEditingId(parking.id)
    setPlateDraft(parking.licensePlate)
    setNotice(null)
  }

  const handleSavePlate = (parking: ActiveParking) => {
    if (!plateDraft.trim()) {
      return
    }
    return run(parking.id, async () => {
      const updated = await changeLicensePlate(parking.id, plateDraft.trim())
      setEditingId(null)
      return `Rekisterinumero korjattu: ${updated.licensePlate}.`
    })
  }

  return (
    <section className="admin">
      <h2>Hallinta</h2>

      {status && (
        <p className={status.isFull ? 'status-full' : 'status-open'}>
          {status.isFull
            ? 'Halli on täynnä'
            : `Vapaita paikkoja: ${status.capacity - status.occupied} / ${status.capacity}`}
        </p>
      )}

      {error && <p className="message-error">{error}</p>}
      {notice && (
        <p className={notice.kind === 'error' ? 'message-error' : 'message-success'}>{notice.text}</p>
      )}

      {parkings.length === 0 ? (
        <p>Hallissa ei ole autoja.</p>
      ) : (
        <table className="parking-table">
          <thead>
            <tr>
              <th>Paikka</th>
              <th>Rekisterinumero</th>
              <th>Saapui</th>
              <th>Pysäköintiaika</th>
              <th>Hinta tähän asti</th>
              <th>Toiminnot</th>
            </tr>
          </thead>
          <tbody>
            {parkings.map((parking) => (
              <tr key={parking.id}>
                <td>{parking.spotNumber}</td>
                <td>
                  {editingId === parking.id ? (
                    <input
                      aria-label="Rekisterinumero"
                      value={plateDraft}
                      onChange={(event) => setPlateDraft(event.target.value)}
                    />
                  ) : (
                    parking.licensePlate
                  )}
                </td>
                <td>{formatEntryTime(parking.entryTime)}</td>
                <td>{formatDuration(parking.parkedMinutes)}</td>
                <td>{parking.runningPriceEuros.toFixed(2)} €</td>
                <td className="row-actions">
                  {editingId === parking.id ? (
                    <>
                      <button type="button" disabled={busyId === parking.id} onClick={() => handleSavePlate(parking)}>
                        Tallenna
                      </button>
                      <button type="button" onClick={() => setEditingId(null)}>
                        Peruuta
                      </button>
                    </>
                  ) : (
                    <>
                      <button type="button" onClick={() => startEditing(parking)}>
                        Korjaa
                      </button>
                      <button type="button" disabled={busyId === parking.id} onClick={() => handleForceExit(parking)}>
                        Kirjaa ulos
                      </button>
                      <button
                        type="button"
                        className="danger"
                        disabled={busyId === parking.id}
                        onClick={() => handleCancel(parking)}
                      >
                        Poista
                      </button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
