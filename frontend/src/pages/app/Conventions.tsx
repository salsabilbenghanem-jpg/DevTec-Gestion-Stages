import { useNavigate } from 'react-router-dom'
import { FilePlus2 } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Candidature, Convention } from '../../lib/types'
import { fmtDate } from '../../lib/utils'
import { Avatar, Button, ConvStamp, DataState, Empty, PageHead, useUi } from '../../components/ui'

export default function Conventions() {
  useTitle('Conventions')
  const nav = useNavigate()
  const { toast } = useUi()
  const s = useFetch(() => api.get<Convention[]>('/conventions'))
  const retenus = useFetch(() => api.get<Candidature[]>('/candidatures?statut=RETENUE'))
  const sans = (retenus.data ?? []).filter(c => !c.numeroConvention)

  const creer = async (c: Candidature) => {
    try { const r = await api.post<Convention>('/conventions', { idCandidature: c.id }); toast(`Convention ${r.numero} créée`); nav(`/app/conventions/${r.numero}`) }
    catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <>
      <PageHead title="Conventions de stage" sub="Numéro unique : séquence – mois de recrutement – année (ex. 03-6-2026). Deux exemplaires, signés par le directeur général puis par le mentor et le stagiaire le premier jour." />

      {sans.length > 0 && (
        <div className="card" style={{ marginBottom: 24, borderColor: 'var(--signal)', background: 'var(--signal-soft)' }}>
          <h3>Candidats retenus sans convention ({sans.length})</h3>
          <div className="col list-sep" style={{ gap: 0 }}>{sans.map(c => (
            <div key={c.id} className="row" style={{ padding: '10px 0' }}>
              <Avatar prenom={c.prenom} nom={c.nom} /><div className="grow"><b>{c.prenom} {c.nom}</b><div className="small muted">{c.titreProjet}</div></div>
              <Button sm onClick={() => creer(c)}><FilePlus2 size={14} />Générer</Button></div>))}</div>
        </div>
      )}

      <DataState s={s}>{d => d.length === 0 ? <Empty title="Aucune convention">Retiens un candidat puis génère sa convention.</Empty> : (
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Numéro</th><th>Stagiaire</th><th>Projet</th><th>Mentor</th><th>Créée le</th><th>Avancement</th><th>Statut</th></tr></thead>
          <tbody>{d.map(c => (
            <tr key={c.numero} className="click" onClick={() => nav(`/app/conventions/${c.numero}`)}>
              <td><span className="ticket">{c.numero}</span></td>
              <td><div className="row"><Avatar prenom={c.stagiaire.prenom} nom={c.stagiaire.nom} /><b>{c.stagiaire.prenom} {c.stagiaire.nom}</b></div></td>
              <td>{c.projet.titre}</td><td>{c.mentor.prenom} {c.mentor.nom}</td><td className="small">{fmtDate(c.dateCreation)}</td>
              <td style={{ minWidth: 120 }}><div className="row" style={{ gap: 8 }}><div className="bar moss grow"><i style={{ width: `${c.pourcentage}%` }} /></div><span className="num small">{c.pourcentage}%</span></div></td>
              <td><ConvStamp statut={c.statut} /></td>
            </tr>))}</tbody>
        </table></div>
      )}</DataState>
    </>
  )
}
