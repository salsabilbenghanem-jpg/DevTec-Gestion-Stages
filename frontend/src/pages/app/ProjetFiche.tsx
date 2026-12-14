import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Printer } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Projet } from '../../lib/types'
import { fmtRange, sessionLabel } from '../../lib/utils'
import { Button, DataState, LogoMark } from '../../components/ui'

/** Fiche de description de projet (annexe 1 de l'énoncé), prête à imprimer. */
export default function ProjetFiche() {
  const { id } = useParams()
  const s = useFetch(() => api.get<Projet>(`/projets/${id}`), [id])
  useTitle('Fiche projet')
  return (
    <DataState s={s}>{p => (
      <>
        <div className="row between no-print" style={{ marginBottom: 18 }}>
          <Link to={`/app/projets/${p.id}`} className="row small muted" style={{ gap: 6 }}><ArrowLeft size={16} />Retour au projet</Link>
          <Button onClick={() => window.print()}><Printer size={16} />Imprimer</Button>
        </div>
        <div className="sheet">
          <div className="head"><img src="/brand/devtec-logo.svg" height={46} width={160} alt="DevTec" /><span className="copy">Session {sessionLabel(p.moisRecrutement, p.anneeRecrutement)}</span></div>
          <h1>Fiche de description de projet</h1>
          <h2>Informations générales</h2>
          <p><b>Nom du projet :</b> {p.titre}</p>
          <p><b>Durée :</b> {p.dureeMois} mois ({fmtRange(p.dateDebut, p.dateFin)})</p>
          <p><b>Mentor :</b> {p.mentor.prenom} {p.mentor.nom} — {p.mentor.specialite}</p>
          <p><b>Niveaux d’études souhaités :</b> {p.niveaux.map(n => n.niveau).join(', ')}</p>
          <h2>Compétences requises</h2>
          <ul>{p.competences.map(c => <li key={c.id}>{c.libelle} <span style={{ color: '#666' }}>(importance {c.poids}/5)</span></li>)}</ul>
          <h2>Objectifs du projet</h2>
          <p>{p.objectifs}</p>
          <h2>Tâches du projet</h2>
          <ul>{p.taches.map(t => <li key={t.id}>{t.libelle}</li>)}</ul>
        </div>
      </>
    )}</DataState>
  )
}
