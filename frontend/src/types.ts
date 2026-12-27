export interface GarageStatus {
  capacity: number
  occupied: number
  isFull: boolean
}

export interface SpotStatus {
  spotNumber: number
  free: boolean
}

export interface EntryResult {
  licensePlate: string
  spotNumber: number
  entryTime: string
}

export interface ExitResult {
  licensePlate: string
  spotNumber: number
  entryTime: string
  exitTime: string
  durationMinutes: number
  priceEuros: number
}

export interface ActiveParking {
  id: number
  spotNumber: number
  licensePlate: string
  entryTime: string
  parkedMinutes: number
  runningPriceEuros: number
}

export interface CurrentUser {
  username: string
}

export interface ApiError {
  error: string
  message: string
}
