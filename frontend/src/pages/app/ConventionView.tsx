import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Check, Printer, Trash2 } from 'lucide-react'
import { api } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Convention, Evaluation } from '../../lib/types'
import { STATUT_TACHE, fmtDate, fmtLong } from '../../lib/utils'
import { EvaluationList } from '../../components/EvaluationUi'
import { Button, ConvStamp, DataState, Empty, LogoMark, useUi } from '../../components/ui'

export default function ConventionView() {
  const { numero } = useParams()
  const { session } = useAuth()
  const nav = useNavigate()
  const { toast, confirm } = useUi()
  const s = useFetch(() => api.get<Convention>(`/conventions/${numero}`), [numero])
  const ev = useFetch(() => api.get<Evaluation[]>(`/conventions/${numero}/evaluations`), [numero])
  useTitle(`Convention ${numero}`)
  const mentor = session?.role === 'MENTOR'
  const rh = !mentor

  const run = async (fn: () => Promise<unknown>, ok: string) => { try { await fn(); toast(ok); s.reload() } catch (x) { toast((x as Error).message, 'bad') } }

  return (
    <DataState s={s}>{c => {
      const etape = c.statut === 'PREPAREE' ? 0 : c.statut === 'SIGNEE_DG' ? 1 : 2
      const exemplaires = ['Exemplaire 1/2 · Stagiaire', 'Exemplaire 2/2 · Mentor']
      return (
        <>
          <div className="no-print">
            <Link to={mentor ? '/app/mentor' : '/app/conventions'} className="row small muted" style={{ gap: 6, marginBottom: 14 }}><ArrowLeft size={16} />{mentor ? 'Mon espace' : 'Conventions'}</Link>
            <div className="row between" style={{ flexWrap: 'wrap', gap: 14, marginBottom: 20 }}>
              <div className="row" style={{ gap: 14 }}><span className="ticket" style={{ fontSize: 20, padding: '8px 16px' }}>{c.numero}</span><ConvStamp statut={c.statut} large /></div>
              <div className="row-wrap">
                <Button variant="ghost" onClick={() => window.print()}><Printer size={16} />Imprimer les 2 exemplaires</Button>
                {rh && c.statut === 'PREPAREE' && <Button variant="danger" icon aria-label="Supprimer" onClick={async () => { if (await confirm({ title: 'Supprimer la convention ?', message: 'Elle n’est pas encore signée : tu pourras en regénérer une.', confirmLabel: 'Supprimer', danger: true })) run(async () => { await api.del(`/conventions/${c.numero}`); nav('/app/conventions') }, 'Convention supprimée') }}><Trash2 size={16} /></Button>}
                {rh && c.statut === 'PREPAREE' && <Button variant="signal" onClick={() => run(() => api.patch(`/conventions/${c.numero}/signature-dg`), 'Signature du directeur enregistrée')}><Check size={16} />Signée par le DG</Button>}
                {c.statut === 'SIGNEE_DG' && <Button variant="signal" onClick={() => run(() => api.patch(`/conventions/${c.numero}/signature-parties`), 'Signatures du mentor et du stagiaire enregistrées')}><Check size={16} />Signée mentor &amp; stagiaire (1er jour)</Button>}
              </div>
            </div>

            <div className="card" style={{ marginBottom: 22 }}>
              <div className="steps" style={{ flexWrap: 'wrap', rowGap: 10 }}>
                <div className={`step ${etape > 0 ? 'done' : 'now'}`}><i>{etape > 0 ? '✓' : '1'}</i>Préparée {fmtDate(c.dateCreation)}</div><div className={`step-line ${etape > 0 ? 'done' : ''}`} />
                <div className={`step ${etape > 1 ? 'done' : etape === 1 ? 'now' : ''}`}><i>{etape > 1 ? '✓' : '2'}</i>Signée directeur général {c.dateSignatureDG && fmtDate(c.dateSignatureDG)}</div><div className={`step-line ${etape > 1 ? 'done' : ''}`} />
                <div className={`step ${etape === 2 ? 'done' : ''}`}><i>{etape === 2 ? '✓' : '3'}</i>Signée mentor &amp; stagiaire {c.dateSignatureParties && fmtDate(c.dateSignatureParties)}</div>
              </div>
            </div>

            <div className="card" style={{ marginBottom: 26 }}>
              <div className="sec-title"><h3>Suivi des progrès du stagiaire</h3><b className="num">{c.pourcentage}%</b></div>
              <div className="bar moss" style={{ marginBottom: 14 }}><i style={{ width: `${c.pourcentage}%` }} /></div>
              <div className="row-wrap">{c.avancements.map(a => <span key={a.id} className={`tag ${a.statut === 'TERMINEE' ? 'tag-moss' : a.statut === 'EN_COURS' ? 'tag-signal' : ''}`}>{a.libelle} · {STATUT_TACHE[a.statut]}</span>)}</div>
            </div>

            <div className="card" style={{ marginBottom: 26 }}>
              <div className="sec-title"><h3>Évaluations du mentor ({ev.data?.length ?? 0})</h3></div>
              {ev.data && ev.data.length > 0 ? <EvaluationList items={ev.data} /> : <Empty title="Aucune évaluation pour l’instant">Le mentor évalue le stagiaire chaque semaine, puis en fin de stage.</Empty>}
            </div>
          </div>

          {exemplaires.map(label => (
            <div className="sheet" key={label}>
              <div className="head">
                <img src="/brand/devtec-logo.svg" height={46} width={160} alt={c.entreprise.nom} />
                <div style={{ textAlign: 'right' }}><div className="copy">{label}</div><div className="mono" style={{ marginTop: 8, fontWeight: 700 }}>N° {c.numero}</div></div>
              </div>
              <h1>Convention de stage</h1>

              <h2>1. Informations générales</h2>
              <p><b>Entreprise :</b> {c.entreprise.nom}</p><p><b>Adresse :</b> {c.entreprise.adresse}</p>
              <p><b>Stagiaire :</b> {c.stagiaire.prenom} {c.stagiaire.nom} ({c.stagiaire.niveau})</p>
              <p><b>Adresse :</b> {c.stagiaire.adresse ?? '—'} · {c.stagiaire.email}{c.stagiaire.telephone ? ` · ${c.stagiaire.telephone}` : ''}</p>

              <h2>2. Description du stage</h2>
              <p><b>Titre du projet :</b> {c.projet.titre}</p><p><b>Objectifs :</b> {c.projet.objectifs}</p>
              <p><b>Durée :</b> Du {fmtLong(c.projet.dateDebut)} au {fmtLong(c.projet.dateFin)}</p>

              <h2>3. Encadrement</h2>
              <p><b>Mentor :</b> {c.mentor.prenom} {c.mentor.nom}</p><p><b>Rôle :</b> Responsable — {c.mentor.specialite}</p>

              <h2>4. Conditions de travail</h2>
              <p><b>Horaires :</b> {c.entreprise.horaires}</p><p><b>Lieu :</b> {c.entreprise.lieu}</p>

              <h2>5. Obligations du stagiaire</h2>
              <p><b>Tâches :</b> réaliser toutes les tâches définies dans le projet{c.avancements.length > 0 && ' :'}</p>
              {c.avancements.length > 0 && <ul>{c.avancements.map(a => <li key={a.id}>{a.libelle}</li>)}</ul>}
              <p><b>Comportement :</b> respecter les règles internes de l’entreprise.</p>

              <h2>6. Obligations de l’entreprise</h2>
              <p><b>Supervision :</b> fournir un encadrement et une formation adaptés.</p><p><b>Évaluation :</b> réaliser des évaluations hebdomadaires et finales.</p>

              <h2>7. Confidentialité</h2>
              <p>Le stagiaire s’engage à ne pas divulguer les informations confidentielles de l’entreprise.</p>

              <p style={{ marginTop: 18 }}>Fait à Sfax, le {fmtLong(c.dateCreation)}</p>
              <div className="sign">
                <div>Signature du stagiaire<br /><b>{c.stagiaire.prenom} {c.stagiaire.nom}</b>{c.dateSignatureParties && <><br /><small>Signé le {fmtDate(c.dateSignatureParties)}</small></>}</div>
                <div>Signature du mentor<br /><b>{c.mentor.prenom} {c.mentor.nom}</b>{c.dateSignatureParties && <><br /><small>Signé le {fmtDate(c.dateSignatureParties)}</small></>}</div>
                <div>Signature du Directeur Général{c.dateSignatureDG && <><br /><small>Signé le {fmtDate(c.dateSignatureDG)}</small></>}</div>
              </div>
            </div>
          ))}
        </>
      )
    }}</DataState>
  )
}
