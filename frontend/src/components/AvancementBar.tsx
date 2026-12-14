/** Barre d'avancement des tâches avec un repère « temps écoulé du stage » : on voit d'un coup d'œil si le stagiaire est en retard. */
export function AvancementBar({ pct, temps, showTick = true }: { pct: number; temps?: number; showTick?: boolean }) {
  return (
    <div className="bar-time" title={temps !== undefined ? `Avancement ${pct}% · temps écoulé ${temps}%` : `Avancement ${pct}%`}>
      <div className="bar moss"><i style={{ width: `${pct}%` }} /></div>
      {showTick && temps !== undefined && <span className="tick" style={{ left: `${Math.min(99, temps)}%` }} />}
    </div>
  )
}
