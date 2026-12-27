import { EntryGate } from '../components/EntryGate'
import { ExitGate } from '../components/ExitGate'
import { useGarage } from '../hooks/useGarage'

export function GateView() {
  const { status, spots, error, refresh } = useGarage()

  return (
    <>
      {error && <p className="message-error">{error}</p>}
      <div className="gates">
        <EntryGate status={status} spots={spots} refresh={refresh} />
        <ExitGate onExitSuccess={refresh} />
      </div>
    </>
  )
}
