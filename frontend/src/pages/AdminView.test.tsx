import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AdminView } from './AdminView'
import type { ActiveParking } from '../types'

vi.mock('../api/parkingApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../api/parkingApi')>()),
  getStatus: vi.fn(),
  getActiveParkings: vi.fn(),
  forceExit: vi.fn(),
  changeLicensePlate: vi.fn(),
  cancelParking: vi.fn(),
}))
const api = await import('../api/parkingApi')

const parking: ActiveParking = {
  id: 7,
  spotNumber: 2,
  licensePlate: 'ABC-123',
  entryTime: '2026-01-01T10:00:00Z',
  parkedMinutes: 95,
  runningPriceEuros: 5,
}

describe('AdminView', () => {
  beforeEach(() => {
    vi.mocked(api.getStatus).mockResolvedValue({ capacity: 5, occupied: 1, isFull: false })
    vi.mocked(api.getActiveParkings).mockResolvedValue([parking])
    vi.mocked(api.forceExit).mockReset()
    vi.mocked(api.changeLicensePlate).mockReset()
    vi.mocked(api.cancelParking).mockReset()
  })

  it('lists the cars in the garage with the free count', async () => {
    render(<AdminView />)

    expect(await screen.findByText('Vapaita paikkoja: 4 / 5')).toBeInTheDocument()
    const row = screen.getByRole('row', { name: /ABC-123/ })
    expect(within(row).getByText('1 h 35 min')).toBeInTheDocument()
    expect(within(row).getByText('5.00 €')).toBeInTheDocument()
  })

  it('says nothing is parked when the garage is empty', async () => {
    vi.mocked(api.getActiveParkings).mockResolvedValue([])
    render(<AdminView />)

    expect(await screen.findByText('Hallissa ei ole autoja.')).toBeInTheDocument()
  })

  /** The success message has to carry the price the server calculated, not a fixed string. */
  it('reports the price a forced check-out produced', async () => {
    vi.mocked(api.forceExit).mockResolvedValue({
      licensePlate: 'ABC-123',
      spotNumber: 2,
      entryTime: '2026-01-01T10:00:00Z',
      exitTime: '2026-01-01T11:35:00Z',
      durationMinutes: 95,
      priceEuros: 5,
    })
    render(<AdminView />)
    await screen.findByText(/ABC-123/)

    await userEvent.click(screen.getByRole('button', { name: 'Kirjaa ulos' }))

    expect(api.forceExit).toHaveBeenCalledWith(7)
    expect(await screen.findByText('Auto ABC-123 kirjattu ulos, hinta 5.00 €.')).toBeInTheDocument()
  })

  it('shows the server error when a correction collides with another car', async () => {
    const { ParkingApiError } = await vi.importActual<typeof import('../api/parkingApi')>(
      '../api/parkingApi',
    )
    vi.mocked(api.changeLicensePlate).mockRejectedValue(
      new ParkingApiError({ error: 'ALREADY_PARKED', message: 'Rekisterinumero on jo hallissa' }),
    )
    render(<AdminView />)
    await screen.findByText(/ABC-123/)

    await userEvent.click(screen.getByRole('button', { name: 'Korjaa' }))
    await userEvent.clear(screen.getByLabelText('Rekisterinumero'))
    await userEvent.type(screen.getByLabelText('Rekisterinumero'), 'XYZ-789')
    await userEvent.click(screen.getByRole('button', { name: 'Tallenna' }))

    expect(await screen.findByText('Rekisterinumero on jo hallissa')).toBeInTheDocument()
  })

  it('reloads the listing after every action', async () => {
    vi.mocked(api.cancelParking).mockResolvedValue(undefined)
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    render(<AdminView />)
    await screen.findByText(/ABC-123/)
    expect(api.getActiveParkings).toHaveBeenCalledTimes(1)

    await userEvent.click(screen.getByRole('button', { name: 'Poista' }))

    expect(api.cancelParking).toHaveBeenCalledWith(7)
    await waitFor(() => expect(api.getActiveParkings).toHaveBeenCalledTimes(2))
  })
})
