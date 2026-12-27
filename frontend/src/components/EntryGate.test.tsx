import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { EntryGate } from './EntryGate'
import type { GarageStatus, SpotStatus } from '../types'

vi.mock('../api/parkingApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../api/parkingApi')>()),
  enterGarage: vi.fn(),
}))
const { enterGarage } = await import('../api/parkingApi')

const status: GarageStatus = { capacity: 5, occupied: 0, isFull: false }
const allFree: SpotStatus[] = [1, 2, 3].map((spotNumber) => ({ spotNumber, free: true }))

describe('EntryGate', () => {
  beforeEach(() => vi.mocked(enterGarage).mockReset())

  it('cannot be submitted before a spot is picked', async () => {
    render(<EntryGate status={status} spots={allFree} refresh={vi.fn()} />)

    await userEvent.type(screen.getByLabelText('Rekisterinumero'), 'ABC-123')

    expect(screen.getByRole('button', { name: 'Aja sisään' })).toBeDisabled()
  })

  it('drives the car in through the spot that was picked', async () => {
    vi.mocked(enterGarage).mockResolvedValue({
      licensePlate: 'ABC-123',
      spotNumber: 2,
      entryTime: '2026-01-01T10:00:00Z',
    })
    render(<EntryGate status={status} spots={allFree} refresh={vi.fn()} />)

    await userEvent.type(screen.getByLabelText('Rekisterinumero'), ' abc-123 ')
    await userEvent.click(screen.getByRole('button', { name: '2' }))
    await userEvent.click(screen.getByRole('button', { name: 'Aja sisään' }))

    // trimmed and upper-cased before it leaves the browser
    expect(enterGarage).toHaveBeenCalledWith('ABC-123', 2)
    expect(await screen.findByText(/Auto ABC-123 ajettu paikalle 2/)).toBeInTheDocument()
  })

  /**
   * The selection is derived from the spot list rather than kept as state, so a spot taken
   * by someone else between picking and submitting lapses instead of being sent to a
   * certain failure.
   */
  it('drops a selection that someone else took in the meantime', async () => {
    const { rerender } = render(<EntryGate status={status} spots={allFree} refresh={vi.fn()} />)

    await userEvent.type(screen.getByLabelText('Rekisterinumero'), 'ABC-123')
    await userEvent.click(screen.getByRole('button', { name: '2' }))
    expect(screen.getByRole('button', { name: 'Aja sisään' })).toBeEnabled()

    const spotTwoTaken = allFree.map((spot) => (spot.spotNumber === 2 ? { ...spot, free: false } : spot))
    rerender(<EntryGate status={status} spots={spotTwoTaken} refresh={vi.fn()} />)

    expect(screen.getByRole('button', { name: 'Aja sisään' })).toBeDisabled()
  })

  it('refuses entry while the garage is full', () => {
    render(<EntryGate status={{ capacity: 5, occupied: 5, isFull: true }} spots={[]} refresh={vi.fn()} />)

    expect(screen.getByText('Halli on täynnä')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Aja sisään' })).toBeDisabled()
  })
})
