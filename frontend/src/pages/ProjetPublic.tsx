import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, CalendarDays, CheckCircle2, Clock, UserRound } from 'lucide-react'
import { api } from '../lib/api'
import { useFetch, useTitle } from '../lib/hooks'
import type { Projet } from '../lib/types'
import { fmtLong, fmtRange, sessionLabel } from '../lib/utils'
import { Avatar, DataState, Dots, StampLabel } from '../components/ui'
import { deadlineLabel } from './Catalogue'

export default function ProjetPublic() {
  const { id } = useParams()
  const s = useFetch(() => api.get<Projet>(`/public/projets/${id}`), [id])
  useTitle(s.data?.titre ?? 'Projet')

  return (
    <div className="container" style={{ paddingTop: 40 }}>
      <Link to="/catalogue" className="row small muted" style={{ gap: 6 }}><ArrowLeft size={16} />Retour au catalogue</Link>
      <DataState s={s}>{p => {
        const dl = deadlineLabel(p)
        return (
          <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1fr) 360px', marginTop: 20, alignItems: 'start' }}>
            <div className="col" style={{ gap: 26 }}>
              <div>
                <span className="tag tag-signal">Session {sessionLabel(p.moisRecrutement, p.anneeRecrutement)}</span>
                <h1 style={{ fontSize: 'clamp(36px,5vw,64px)', letterSpacing: '-0.045em', margin: '12px 0' }}>{p.titre}</h1>
                <p style={{ fontSize: 18, color: 'var(--ink-2)', maxWidth: '60ch' }}>{p.objectifs}</p>
              </div>
              <div className="card">
                <h3>Tâches du projet</h3>
                <ol className="col" style={{ margin: 0, paddingLeft: 22, gap: 8 }}>{p.taches.map(t => <li key={t.id}>{t.libelle}</li>)}</ol>
              </div>
              <div className="card">
                <h3>Compétences requises</h3>
                <div className="col" style={{ gap: 10 }}>
                  {p.competences.map(c => <div key={c.id} className="row between"><span style={{ fontWeight: 500 }}>{c.libelle}</span><span className="row small muted">importance <Dots value={c.poids} /></span></div>)}
                </div>
              </div>
              <div className="card">
                <h3>Niveaux d’études souhaités</h3>
                <div className="row-wrap">{p.niveaux.map(n => <span key={n.id} className="chip chip-static on">{n.niveau}</span>)}</div>
              </div>
            </div>

            <aside className="card sticky col" style={{ gap: 18 }}>
              <div className="row between"><span className="eyebrow">Fiche du projet</span><StampLabel label={dl.text} tone={dl.tone} /></div>
              <div className="row"><CalendarDays size={18} /><div><div style={{ fontWeight: 600 }}>{p.dureeMois} mois</div><div className="small muted">{fmtRange(p.dateDebut, p.dateFin)}</div></div></div>
              <div className="row"><Clock size={18} /><div><div style={{ fontWeight: 600 }}>Candidatures jusqu’au</div><div className="small muted">{fmtLong(p.dateLimiteCandidature)}</div></div></div>
              <div className="row"><UserRound size={18} /><div className="row"><Avatar prenom={p.mentor.prenom} nom={p.mentor.nom} /><div><div style={{ fontWeight: 600 }}>{p.mentor.prenom} {p.mentor.nom}</div><div className="small muted">Mentor · {p.mentor.specialite}</div></div></div></div>
              {p.ouvert
                ? <Link to={`/postuler/${p.id}`} className="btn btn-signal btn-block">Postuler à ce projet</Link>
                : <div className="notice warn"><CheckCircle2 size={18} />Le délai de réception des candidatures est atteint pour ce projet.</div>}
            </aside>
          </div>
        )
      }}</DataState>
    </div>
  )
}
