import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cancelParking, enterGarage, forceExit, getStatus, ParkingApiError } from './parkingApi'

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

function lastRequestInit(): RequestInit {
  return vi.mocked(fetch).mock.calls[0][1] as RequestInit
}

describe('parkingApi', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn())
    document.cookie = 'XSRF-TOKEN=token%2Bvalue'
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
  })

  it('echoes the CSRF cookie back in the header, decoded', async () => {
    vi.mocked(fetch).mockResolvedValue(jsonResponse({}))

    await forceExit(7)

    const headers = lastRequestInit().headers as Record<string, string>
    expect(headers['X-XSRF-TOKEN']).toBe('token+value')
  })

  it('does not invent a header when there is no token', async () => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
    vi.mocked(fetch).mockResolvedValue(jsonResponse({ capacity: 5, occupied: 0, isFull: false }))

    await getStatus()

    expect(lastRequestInit().headers).not.toHaveProperty('X-XSRF-TOKEN')
  })

  /** A 204 has no body, so parsing it as JSON would throw on an otherwise successful call. */
  it('accepts an empty 204 response', async () => {
    vi.mocked(fetch).mockResolvedValue(new Response(null, { status: 204 }))

    await expect(cancelParking(7)).resolves.toBeUndefined()
  })

  it('turns an error body into a ParkingApiError carrying the code', async () => {
    // a fresh Response per call: a body can only be read once
    vi.mocked(fetch).mockImplementation(async () =>
      jsonResponse({ error: 'SPOT_OCCUPIED', message: 'Paikka 1 on jo varattu' }, 409),
    )

    const error = await enterGarage('ABC-123', 1).catch((err: unknown) => err)

    expect(error).toBeInstanceOf(ParkingApiError)
    expect(error).toMatchObject({ code: 'SPOT_OCCUPIED', message: 'Paikka 1 on jo varattu' })
  })
})
