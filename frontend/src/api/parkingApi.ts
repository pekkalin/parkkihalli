import type {
  ActiveParking,
  ApiError,
  CurrentUser,
  EntryResult,
  ExitResult,
  GarageStatus,
  SpotStatus,
} from '../types'

const BASE_URL = '/api/parking'
const ADMIN_URL = '/api/admin/parkings'
const AUTH_URL = '/api/auth'

/**
 * The session rides in a cookie, so the server also demands a CSRF token it publishes in a
 * readable cookie. Echoing it back in this header is what proves the request came from our
 * own page rather than from someone else's.
 */
function csrfHeader(): Record<string, string> {
  const token = document.cookie
    .split('; ')
    .find((entry) => entry.startsWith('XSRF-TOKEN='))
    ?.slice('XSRF-TOKEN='.length)
  return token ? { 'X-XSRF-TOKEN': decodeURIComponent(token) } : {}
}

class ParkingApiError extends Error {
  code: string

  constructor(apiError: ApiError) {
    super(apiError.message)
    this.code = apiError.error
  }
}

async function send<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...csrfHeader(), ...options?.headers },
  })

  if (!response.ok) {
    const apiError = (await response.json()) as ApiError
    throw new ParkingApiError(apiError)
  }

  // 204 No Content has no body to parse.
  return response.status === 204 ? (undefined as T) : (response.json() as Promise<T>)
}

function request<T>(path: string, options?: RequestInit): Promise<T> {
  return send<T>(`${BASE_URL}${path}`, options)
}

export function getStatus(): Promise<GarageStatus> {
  return request<GarageStatus>('/status')
}

export function getSpots(): Promise<SpotStatus[]> {
  return request<SpotStatus[]>('/spots')
}

export function enterGarage(licensePlate: string, spotNumber: number): Promise<EntryResult> {
  return request<EntryResult>('/entry', {
    method: 'POST',
    body: JSON.stringify({ licensePlate, spotNumber }),
  })
}

export function exitGarage(licensePlate: string): Promise<ExitResult> {
  return request<ExitResult>('/exit', {
    method: 'POST',
    body: JSON.stringify({ licensePlate }),
  })
}

export function getActiveParkings(): Promise<ActiveParking[]> {
  return send<ActiveParking[]>(ADMIN_URL)
}

export function forceExit(id: number): Promise<ExitResult> {
  return send<ExitResult>(`${ADMIN_URL}/${id}/exit`, { method: 'POST' })
}

export function changeLicensePlate(id: number, licensePlate: string): Promise<ActiveParking> {
  return send<ActiveParking>(`${ADMIN_URL}/${id}`, {
    method: 'PATCH',
    body: JSON.stringify({ licensePlate }),
  })
}

export function cancelParking(id: number): Promise<void> {
  return send<void>(`${ADMIN_URL}/${id}`, { method: 'DELETE' })
}

export function login(username: string, password: string): Promise<CurrentUser> {
  return send<CurrentUser>(`${AUTH_URL}/login`, {
    method: 'POST',
    body: JSON.stringify({ username, password }),
  })
}

export function logout(): Promise<void> {
  return send<void>(`${AUTH_URL}/logout`, { method: 'POST' })
}

export function getCurrentUser(): Promise<CurrentUser> {
  return send<CurrentUser>(`${AUTH_URL}/me`)
}

export { ParkingApiError }
