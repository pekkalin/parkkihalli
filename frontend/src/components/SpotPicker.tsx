import type { SpotStatus } from '../types'

interface SpotPickerProps {
  spots: SpotStatus[]
  selectedSpot: number | null
  onSelect: (spotNumber: number) => void
}

export function SpotPicker({ spots, selectedSpot, onSelect }: SpotPickerProps) {
  return (
    <div className="spot-grid">
      {spots.map((spot) => (
        <button
          type="button"
          key={spot.spotNumber}
          className={
            'spot' +
            (spot.free ? ' spot-free' : ' spot-occupied') +
            (selectedSpot === spot.spotNumber ? ' spot-selected' : '')
          }
          disabled={!spot.free}
          onClick={() => onSelect(spot.spotNumber)}
        >
          {spot.spotNumber}
        </button>
      ))}
    </div>
  )
}
