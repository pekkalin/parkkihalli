import { useCallback, useEffect, useState } from 'react'
import { getActiveParkings, getStatus } from '../api/parkingApi'
import type { ActiveParking, GarageStatus } from '../types'

export interface AdminData {
  status: GarageStatus | null
  parkings: ActiveParking[]
  error: string | null
  refresh: () => Promise<void>
}

export function useActiveParkings(): AdminData {
  const [status, setStatus] = useState<GarageStatus | null>(null)
  const [parkings, setParkings] = useState<ActiveParking[]>([])
  const [error, setError] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    try {
      const [statusResult, parkingsResult] = await Promise.all([getStatus(), getActiveParkings()])
      setStatus(statusResult)
      setParkings(parkingsResult)
      setError(null)
    } catch {
      setError('Tietojen haku epäonnistui')
    }
  }, [])

  useEffect(() => {
    // State is set after the await, not during render, so the rule misfires here.
    // oxlint-disable-next-line react/set-state-in-effect
    void refresh()
  }, [refresh])

  return { status, parkings, error, refresh }
}
