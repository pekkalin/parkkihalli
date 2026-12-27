import { useCallback, useEffect, useState } from 'react'
import { getSpots, getStatus } from '../api/parkingApi'
import type { GarageStatus, SpotStatus } from '../types'

export interface Garage {
  status: GarageStatus | null
  spots: SpotStatus[]
  error: string | null
  refresh: () => Promise<void>
}

export function useGarage(): Garage {
  const [status, setStatus] = useState<GarageStatus | null>(null)
  const [spots, setSpots] = useState<SpotStatus[]>([])
  const [error, setError] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    try {
      const [statusResult, spotsResult] = await Promise.all([getStatus(), getSpots()])
      setStatus(statusResult)
      setSpots(spotsResult)
      setError(null)
    } catch {
      setError('Tilan haku epäonnistui')
    }
  }, [])

  useEffect(() => {
    // State is set after the await, not during render, so the rule misfires here.
    // oxlint-disable-next-line react/set-state-in-effect
    void refresh()
  }, [refresh])

  return { status, spots, error, refresh }
}
