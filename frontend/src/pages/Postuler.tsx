import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Check, FileText, Mail, X } from 'lucide-react'
import { api, ApiError } from '../lib/api'
import { useFetch, useTitle } from '../lib/hooks'
import type { CandidatureRecue, Projet, References } from '../lib/types'
import { estimerScore, fmtLong, fmtRange } from '../lib/utils'
import { Button, DataState, Dots, Field, Notice, ScoreRing, StampLabel } from '../components/ui'

const CV_MAX = 5 * 1024 * 1024
const CV_EXT = /\.(pdf|docx?)$/i
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export default function Postuler() {
  const { id } = useParams()
  const projet = useFetch(() => api.get<Projet>(`/public/projets/${id}`), [id])
  const refs = useFetch(() => api.get<References>('/public/references'))
  useTitle('Postuler')
  const [f, setF] = useState({ nom: '', prenom: '', adresse: '', email: '', telephone: '', idNiveau: 0 })
  const [cv, setCv] = useState<File | null>(null)
  const [comp, setComp] = useState<Set<number>>(new Set())
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [busy, setBusy] = useState(false)
  const [serverError, setServerError] = useState('')
  const [done, setDone] = useState<CandidatureRecue | null>(null)
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF(v => ({ ...v, [k]: e.target.value }))

  const p = projet.data
  const estimation = useMemo(() => {
    if (!p) return 0
    return estimerScore(comp, p.competences, p.niveaux.some(n => n.id === f.idNiveau))
  }, [p, comp, f.idNiveau])

  const submit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!p) return
    const er: Record<string, string> = {}
    if (!f.prenom.trim()) er.prenom = 'Le prénom est obligatoire.'
    if (!f.nom.trim()) er.nom = 'Le nom est obligatoire.'
    if (!EMAIL.test(f.email)) er.email = 'Adresse email invalide.'
    if (!f.telephone.trim()) er.telephone = 'Le téléphone est obligatoire.'
    if (!f.idNiveau) er.idNiveau = 'Choisis ton niveau d’études.'
    if (comp.size === 0) er.competencesIds = 'Sélectionne au moins une compétence.'
    if (cv && !CV_EXT.test(cv.name)) er.cv = 'Le CV doit être un fichier PDF, DOC ou DOCX.'
    else if (cv && cv.size > CV_MAX) er.cv = 'Le CV ne doit pas dépasser 5 Mo.'
    setErrors(er); setServerError('')
    if (Object.keys(er).length) return
    setBusy(true)
    try {
      const body = { idProjet: p.id, ...f, competencesIds: [...comp] }
      if (cv) {
        const fd = new FormData()
        fd.append('candidature', new Blob([JSON.stringify(body)], { type: 'application/json' }))
        fd.append('cv', cv)
        setDone(await api.form<CandidatureRecue>('/public/candidatures', fd))
      } else {
        setDone(await api.post<CandidatureRecue>('/public/candidatures', body))
      }
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (err) {
      if (err instanceof ApiError) { setErrors(err.errors); setServerError(err.message) }
    } finally { setBusy(false) }
  }

  if (done) {
    return (
      <div className="container" style={{ paddingTop: 72, maxWidth: 720, textAlign: 'center' }}>
        <div style={{ margin: '10px 0 26px' }}><StampLabel label="Dossier reçu" tone="moss" large anim /></div>
        <h1 style={{ fontSize: 'clamp(34px,5vw,56px)', letterSpacing: '-0.04em' }}>Merci, ta candidature est déposée.</h1>
        <p className="muted" style={{ margin: '16px auto', maxWidth: 520 }}>Le service RH examinera les dossiers après la date limite du {p ? fmtLong(p.dateLimiteCandidature) : ''}. Si ta candidature est retenue, tu recevras un email d’acceptation à <b>{done.email}</b>.</p>
        <div className="card" style={{ display: 'inline-block', textAlign: 'left', marginTop: 10 }}>
          <div className="eyebrow">Référence du dossier</div>
          <div className="ticket" style={{ margin: '8px 0' }}>{done.reference}</div>
          <div className="small muted">Projet : {done.titreProjet}</div>
        </div>
        <div className="row mt" style={{ justifyContent: 'center' }}><Link to="/catalogue" className="btn btn-primary">Voir d’autres stages</Link></div>
      </div>
    )
  }

  return (
    <div className="container" style={{ paddingTop: 40 }}>
      <Link to={`/catalogue/${id}`} className="row small muted" style={{ gap: 6 }}><ArrowLeft size={16} />Retour à la fiche</Link>
      <DataState s={projet}>{pr => (
        <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1fr) 360px', marginTop: 18, alignItems: 'start' }}>
          <form className="card col" style={{ gap: 20 }} onSubmit={submit} noValidate>
            <div><div className="eyebrow">Candidature</div><h1 style={{ fontSize: 36, marginTop: 6 }}>Postuler : {pr.titre}</h1></div>
            {serverError && <Notice tone="bad">{serverError}</Notice>}
            <div className="grid g2">
              <Field label="Prénom" error={errors.prenom}><input className={`input ${errors.prenom ? 'err' : ''}`} value={f.prenom} onChange={set('prenom')} /></Field>
              <Field label="Nom" error={errors.nom}><input className={`input ${errors.nom ? 'err' : ''}`} value={f.nom} onChange={set('nom')} /></Field>
              <Field label="Email" error={errors.email}><input type="email" className={`input ${errors.email ? 'err' : ''}`} value={f.email} onChange={set('email')} /></Field>
              <Field label="Téléphone" error={errors.telephone}><input className={`input ${errors.telephone ? 'err' : ''}`} value={f.telephone} onChange={set('telephone')} /></Field>
            </div>
            <Field label="Adresse" error={errors.adresse}><input className="input" value={f.adresse} onChange={set('adresse')} placeholder="Rue, ville" /></Field>

            <Field label="Niveau d’études" error={errors.idNiveau}>
              <div className="row-wrap">{refs.data?.niveaux.map(n => (
                <button type="button" key={n.id} className={`chip ${f.idNiveau === n.id ? 'on' : ''}`} onClick={() => setF(v => ({ ...v, idNiveau: n.id }))}>{n.niveau}</button>
              ))}</div>
            </Field>

            <Field label="Tes compétences" error={errors.competencesIds} hint="Les bordures orange pointillées sont les compétences demandées par le projet.">
              <div className="row-wrap">{[...(refs.data?.competences ?? [])]
                .sort((a, b) => Number(pr.competences.some(c => c.id === b.id)) - Number(pr.competences.some(c => c.id === a.id)))
                .map(c => {
                  const req = pr.competences.find(r => r.id === c.id)
                  const on = comp.has(c.id)
                  return (
                    <button type="button" key={c.id} className={`chip ${req ? 'req' : ''} ${on ? 'on' : ''}`}
                      onClick={() => setComp(s => { const n = new Set(s); on ? n.delete(c.id) : n.add(c.id); return n })}>
                      {on && <Check size={14} />}{c.libelle}{req && <span className="n">×{req.poids}</span>}
                    </button>
                  )
                })}</div>
            </Field>
            <Field label="CV (facultatif)" error={errors.cv} hint="PDF, DOC ou DOCX · 5 Mo maximum. Visible par le service RH et le mentor du projet.">
              {cv ? (
                <div className="row" style={{ gap: 10 }}>
                  <span className="chip chip-static"><FileText size={14} />{cv.name}</span>
                  <button type="button" className="btn btn-ghost btn-sm" onClick={() => setCv(null)}><X size={14} />Retirer</button>
                </div>
              ) : (
                <input type="file" className="input" accept=".pdf,.doc,.docx,application/pdf" onChange={e => setCv(e.target.files?.[0] ?? null)} />
              )}
            </Field>
            <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="submit" variant="signal" loading={busy}>Envoyer ma candidature</Button></div>
          </form>

          <aside className="col sticky" style={{ gap: 16 }}>
            <div className="card col" style={{ gap: 14, alignItems: 'center', textAlign: 'center' }}>
              <div className="eyebrow">Compatibilité estimée</div>
              <ScoreRing value={estimation} size={110} stroke={9} />
              <p className="small muted">Estimation indicative : 80 % de correspondance pondérée des compétences, 20 % pour le niveau d’études souhaité. Le service RH garde la décision finale.</p>
            </div>
            <div className="card col" style={{ gap: 10 }}>
              <div className="eyebrow">Le projet</div>
              <div style={{ fontWeight: 700, fontSize: 18 }}>{pr.titre}</div>
              <div className="small muted">{fmtRange(pr.dateDebut, pr.dateFin)} · {pr.dureeMois} mois</div>
              {pr.competences.map(c => <div key={c.id} className="row between small"><span>{c.libelle}</span><Dots value={c.poids} /></div>)}
              <div className="small muted row" style={{ gap: 6 }}><Mail size={14} />Mentor : {pr.mentor.prenom} {pr.mentor.nom}</div>
            </div>
          </aside>
        </div>
      )}</DataState>
    </div>
  )
}
