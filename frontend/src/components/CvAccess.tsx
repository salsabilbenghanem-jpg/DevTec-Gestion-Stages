import { Download, FileText } from 'lucide-react'
import { api, telecharger } from '../lib/api'
import { useFetch } from '../lib/hooks'
import { useUi } from './ui'

/** Affiche le CV déposé avec une candidature (RH ou mentor) : base = `/candidatures/{id}` ou `/mentor/stagiaires/{numero}`. */
export function CvAccess({ base }: { base: string }) {
  const info = useFetch(() => api.get<{ present: boolean; nom: string | null }>(`${base}/cv/info`), [base])
  const { toast } = useUi()
  if (!info.data) return <span className="muted">—</span>
  if (!info.data.present) return <span className="muted">Aucun CV fourni</span>
  const nom = info.data.nom ?? 'cv'
  return (
    <button type="button" className="btn btn-ghost btn-sm" title={nom}
      onClick={() => telecharger(`${base}/cv`, nom).catch(x => toast((x as Error).message, 'bad'))}>
      <FileText size={14} />{nom.length > 26 ? nom.slice(0, 23) + '…' : nom}<Download size={14} />
    </button>
  )
}
