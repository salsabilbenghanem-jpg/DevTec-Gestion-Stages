import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Search, Timer, UserRound } from 'lucide-react'
import { api, qs } from '../lib/api'
import { useFetch, useTitle } from '../lib/hooks'
import type { Niveau, Projet } from '../lib/types'
import { daysLeft, fmtRange, sessionLabel } from '../lib/utils'
import { DataState, Dots, Empty, StampLabel } from '../components/ui'

export function deadlineLabel(p: Pick<Projet, 'ouvert' | 'dateLimiteCandidature'>) {
  if (!p.ouvert) return { text: 'Candidatures closes', tone: 'ink' }
  const d = daysLeft(p.dateLimiteCandidature)
  if (d === 0) return { text: 'Dernier jour !', tone: 'brick' }
  if (d <= 7) return { text: `Plus que ${d} j`, tone: 'brick' }
  return { text: `Clôture dans ${d} j`, tone: 'moss' }
}

export function ProjetCard({ p }: { p: Projet }) {
  const dl = deadlineLabel(p)
  return (
    <Link to={`/catalogue/${p.id}`} className={`dossier ${p.ouvert ? '' : 'closed'}`} data-tab={`Session ${sessionLabel(p.moisRecrutement, p.anneeRecrutement)}`}>
      <div className="row between"><h3>{p.titre}</h3></div>
      <p className="muted small" style={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{p.objectifs}</p>
      <div className="row-wrap">{p.niveaux.map(n => <span key={n.id} className="tag tag-sky">{n.niveau}</span>)}</div>
      <div className="col" style={{ gap: 6 }}>
        {p.competences.slice(0, 4).map(c => (
          <div key={c.id} className="row between small"><span>{c.libelle}</span><Dots value={c.poids} /></div>
        ))}
      </div>
      <div className="row between small" style={{ borderTop: '1px dashed var(--line-2)', paddingTop: 12, marginTop: 2 }}>
        <span className="row" style={{ gap: 6 }}><UserRound size={15} />{p.mentor.prenom} · {p.mentor.specialite}</span>
        <span className="muted">{p.dureeMois} mois</span>
      </div>
      <div className="row between">
        <span className="tiny mono muted">{fmtRange(p.dateDebut, p.dateFin)}</span>
        <StampLabel label={dl.text} tone={dl.tone} />
      </div>
    </Link>
  )
}

export default function Catalogue() {
  useTitle('Catalogue des stages')
  const [q, setQ] = useState('')
  const [niveau, setNiveau] = useState<number | null>(null)
  const [ouvertsSeuls, setOuvertsSeuls] = useState(true)
  const niveaux = useFetch(() => api.get<{ niveaux: Niveau[] }>('/public/references'))
  const projets = useFetch(() => api.get<Projet[]>('/public/projets' + qs({ niveau, q })), [niveau, q])

  const liste = (projets.data ?? []).filter(p => !ouvertsSeuls || p.ouvert)

  return (
    <div className="container" style={{ paddingTop: 56 }}>
      <div className="eyebrow">Catalogue</div>
      <h1 style={{ fontSize: 'clamp(38px,5.4vw,68px)', letterSpacing: '-0.045em', margin: '8px 0 10px' }}>Trouve le projet qui te ressemble.</h1>
      <p className="muted" style={{ maxWidth: 560 }}>Filtre par niveau d’études ou par compétence. Chaque projet précise sa durée, ses objectifs et son mentor.</p>

      <div className="toolbar mt">
        <div className="search"><Search size={17} /><input className="input" placeholder="Un projet, une compétence, un mentor…" value={q} onChange={e => setQ(e.target.value)} /></div>
        <div className="row-wrap">
          <button className={`chip ${niveau === null ? 'on' : ''}`} onClick={() => setNiveau(null)}>Tous niveaux</button>
          {niveaux.data?.niveaux.map(n => <button key={n.id} className={`chip ${niveau === n.id ? 'on' : ''}`} onClick={() => setNiveau(n.id)}>{n.niveau}</button>)}
        </div>
        <label className="row small" style={{ marginLeft: 'auto', cursor: 'pointer' }}>
          <button type="button" className={`switch ${ouvertsSeuls ? 'on' : ''}`} onClick={() => setOuvertsSeuls(v => !v)} aria-label="Ouverts seulement" />
          Ouverts seulement
        </label>
      </div>

      <DataState s={projets}>
        {() => liste.length === 0
          ? <Empty title="Aucun projet ne correspond">Essaie un autre niveau, un autre mot-clé, ou affiche aussi les projets clos.</Empty>
          : <div className="grid g3">{liste.map(p => <ProjetCard key={p.id} p={p} />)}</div>}
      </DataState>
    </div>
  )
}
