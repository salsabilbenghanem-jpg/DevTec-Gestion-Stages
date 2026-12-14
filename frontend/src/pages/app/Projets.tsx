import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Projet } from '../../lib/types'
import { fmtRange, fmtShort, sessionLabel } from '../../lib/utils'
import { Avatar, DataState, Empty, PageHead, StampLabel, useUi } from '../../components/ui'

type Filtre = 'tous' | 'ouverts' | 'clos' | 'brouillons'

export default function Projets() {
  useTitle('Projets de stage')
  const nav = useNavigate()
  const { toast } = useUi()
  const s = useFetch(() => api.get<Projet[]>('/projets'))
  const [q, setQ] = useState('')
  const [filtre, setFiltre] = useState<Filtre>('tous')

  const liste = useMemo(() => (s.data ?? []).filter(p => {
    if (filtre === 'ouverts' && !p.ouvert) return false
    if (filtre === 'clos' && !(p.publie && !p.ouvert)) return false
    if (filtre === 'brouillons' && p.publie) return false
    const m = q.trim().toLowerCase()
    return !m || (p.titre + ' ' + p.mentor.nom + ' ' + p.mentor.prenom).toLowerCase().includes(m)
  }), [s.data, q, filtre])

  const toggle = async (e: React.MouseEvent, p: Projet) => {
    e.stopPropagation()
    try {
      await api.patch(`/projets/${p.id}/publication`, { publie: !p.publie })
      toast(p.publie ? 'Projet retiré du catalogue' : 'Projet publié dans le catalogue'); s.reload()
    } catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <>
      <PageHead title="Projets de stage" sub="Les mentors proposent les projets ; le service RH fixe le délai et gère la publication du catalogue." />
      <div className="toolbar">
        <div className="search"><Search size={17} /><input className="input" placeholder="Titre, mentor…" value={q} onChange={e => setQ(e.target.value)} /></div>
        <div className="row-wrap">{(['tous', 'ouverts', 'clos', 'brouillons'] as Filtre[]).map(f => (
          <button key={f} className={`chip ${filtre === f ? 'on' : ''}`} onClick={() => setFiltre(f)}>{f[0].toUpperCase() + f.slice(1)}</button>))}</div>
      </div>
      <DataState s={s}>{() => liste.length === 0 ? <Empty title="Aucun projet">Modifie les filtres : les nouveaux projets sont proposés par les mentors.</Empty> : (
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Projet</th><th>Session</th><th>Période</th><th>Mentor</th><th>Niveaux</th><th>Candidatures</th><th>Délai</th><th>Catalogue</th></tr></thead>
          <tbody>{liste.map(p => (
            <tr key={p.id} className="click" onClick={() => nav(`/app/projets/${p.id}`)}>
              <td><b>{p.titre}</b><div className="small muted">{p.dureeMois} mois</div></td>
              <td><span className="tag tag-signal">{sessionLabel(p.moisRecrutement, p.anneeRecrutement)}</span></td>
              <td className="small">{fmtRange(p.dateDebut, p.dateFin)}</td>
              <td><div className="row" style={{ gap: 8 }}><Avatar prenom={p.mentor.prenom} nom={p.mentor.nom} /><span className="small">{p.mentor.prenom}</span></div></td>
              <td><div className="row-wrap">{p.niveaux.map(n => <span key={n.id} className="tag">{n.niveau}</span>)}</div></td>
              <td className="num"><b>{p.nbCandidatures}</b> <span className="muted small">· {p.nbRetenues} retenues</span></td>
              <td>{p.publie ? (p.ouvert ? <StampLabel label={fmtShort(p.dateLimiteCandidature)} tone="moss" /> : <StampLabel label="Clos" tone="ink" />) : <span className="small muted">{fmtShort(p.dateLimiteCandidature)}</span>}</td>
              <td><button className={`switch ${p.publie ? 'on' : ''}`} onClick={e => toggle(e, p)} aria-label="Publier" title={p.publie ? 'Publié — cliquer pour retirer' : 'Brouillon — cliquer pour publier'} /></td>
            </tr>))}</tbody>
        </table></div>
      )}</DataState>
    </>
  )
}
