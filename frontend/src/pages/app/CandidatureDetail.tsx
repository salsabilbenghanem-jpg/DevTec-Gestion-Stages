import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Check, FilePlus2, Mail, MapPin, Pencil, Phone, X } from 'lucide-react'
import { api, ApiError } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Candidature, Personne, StatutCandidature } from '../../lib/types'
import { daysLeft, fmtDate, fmtDateTime, fmtLong } from '../../lib/utils'
import { CvAccess } from '../../components/CvAccess'
import { Avatar, Button, DataState, Dots, Field, Modal, Notice, ScoreRing, Stamp, useUi } from '../../components/ui'

export default function CandidatureDetail() {
  const { id } = useParams()
  const nav = useNavigate()
  const { toast, confirm } = useUi()
  const s = useFetch(() => api.get<Candidature>(`/candidatures/${id}`), [id])
  const [edit, setEdit] = useState(false)
  useTitle('Candidature')

  const decider = async (c: Candidature, statut: StatutCandidature) => {
    const retenir = statut === 'RETENUE'
    if (!(await confirm({ title: retenir ? 'Retenir ce candidat ?' : statut === 'REFUSEE' ? 'Refuser cette candidature ?' : 'Remettre en examen ?',
      message: retenir ? `Un email d’acceptation sera envoyé à ${c.email}.` : statut === 'REFUSEE' ? `Un email de refus sera envoyé à ${c.email}.` : 'Tu pourras toujours modifier cette décision tant qu’aucune convention n’existe.', confirmLabel: 'Confirmer', danger: statut === 'REFUSEE' }))) return
    try { await api.patch(`/candidatures/${c.id}/statut`, { statut }); toast(retenir ? 'Candidat retenu · email d’acceptation envoyé' : statut === 'REFUSEE' ? 'Candidature refusée · email de refus envoyé' : 'Statut mis à jour'); s.reload() }
    catch (x) { toast((x as Error).message, 'bad') }
  }
  const creerConvention = async (c: Candidature) => {
    try { const r = await api.post<{ numero: string }>('/conventions', { idCandidature: c.id }); toast(`Convention ${r.numero} créée`); nav(`/app/conventions/${r.numero}`) }
    catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <>
      <Link to="/app/candidatures" className="row small muted" style={{ gap: 6, marginBottom: 14 }}><ArrowLeft size={16} />Candidatures</Link>
      <DataState s={s}>{c => {
        const attente = daysLeft(c.dateLimite) >= 0
        return (
          <>
            <div className="row between" style={{ marginBottom: 24, flexWrap: 'wrap', gap: 16 }}>
              <div className="row" style={{ gap: 18 }}><Avatar prenom={c.prenom} nom={c.nom} large />
                <div><h1 style={{ fontSize: 40, letterSpacing: '-0.04em' }}>{c.prenom} {c.nom}</h1>
                  <div className="muted">Candidature du {fmtDate(c.dateCandidature)} · <Link className="link" to={`/app/projets/${c.idProjet}`}>{c.titreProjet}</Link></div></div></div>
              <Stamp statut={c.statut} large anim />
            </div>

            <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.5fr) minmax(0,1fr)', alignItems: 'start' }}>
              <div className="col" style={{ gap: 20 }}>
                <div className="card">
                  <div className="sec-title"><h3>Informations personnelles</h3><Button variant="ghost" sm onClick={() => setEdit(true)}><Pencil size={14} />Modifier</Button></div>
                  <dl className="kv">
                    <dt>Email</dt><dd className="row" style={{ gap: 8 }}><Mail size={15} />{c.email}</dd>
                    <dt>Téléphone</dt><dd className="row" style={{ gap: 8 }}><Phone size={15} />{c.telephone ?? '—'}</dd>
                    <dt>Adresse</dt><dd className="row" style={{ gap: 8 }}><MapPin size={15} />{c.adresse ?? '—'}</dd>
                    <dt>CV</dt><dd><CvAccess base={`/candidatures/${c.id}`} /></dd>
                    <dt>Niveau d’études</dt><dd><span className={`tag ${c.niveauCompatible ? 'tag-moss' : 'tag-brick'}`}>{c.niveau.niveau} · {c.niveauCompatible ? 'niveau souhaité' : 'niveau non souhaité'}</span></dd>
                  </dl>
                </div>
                <div className="card">
                  <h3>Correspondance avec les requis</h3>
                  <div className="col" style={{ gap: 12 }}>{c.requises.map(r => (
                    <div key={r.id} className="row">
                      <span style={{ width: 26, height: 26, borderRadius: 8, display: 'grid', placeItems: 'center', background: r.acquise ? 'var(--moss)' : 'var(--paper-2)', color: '#fff' }}>{r.acquise ? <Check size={15} /> : <X size={15} color="var(--muted)" />}</span>
                      <b className="grow" style={{ fontWeight: r.acquise ? 600 : 500, color: r.acquise ? 'var(--ink)' : 'var(--muted)' }}>{r.libelle}</b><Dots value={r.poids} />
                    </div>))}</div>
                  {c.autresCompetences.length > 0 && <div className="mt"><div className="eyebrow" style={{ marginBottom: 8 }}>Autres compétences déclarées</div><div className="row-wrap">{c.autresCompetences.map(a => <span key={a} className="chip chip-static">{a}</span>)}</div></div>}
                </div>
              </div>

              <div className="col" style={{ gap: 20 }}>
                <div className="card col" style={{ alignItems: 'center', textAlign: 'center', gap: 10 }}>
                  <div className="eyebrow">Score calculé</div><ScoreRing value={c.score} size={130} stroke={11} />
                  <p className="small muted">80 pts : compétences pondérées ({c.acquises}/{c.totalRequises}) · 20 pts : niveau d’études</p>
                  {c.recommandee && <span className="tag tag-signal">Présélection suggérée</span>}
                </div>
                <div className="card col" style={{ gap: 14 }}>
                  <h3 style={{ margin: 0 }}>Décision du service RH</h3>
                  {attente && <Notice tone="warn">Délai de réception jusqu’au {fmtLong(c.dateLimite)} : tu peux déjà décider ; sans décision de ta part, le traitement automatique s’applique ensuite.</Notice>}
                  <div className="row-wrap">
                    <Button variant="signal" disabled={c.statut === 'RETENUE' || !!c.numeroConvention} onClick={() => decider(c, 'RETENUE')}>Retenir</Button>
                    <Button variant="ghost" disabled={c.statut === 'EN_EXAMEN' || !!c.numeroConvention} onClick={() => decider(c, 'EN_EXAMEN')}>En examen</Button>
                    <Button variant="danger" disabled={c.statut === 'REFUSEE' || !!c.numeroConvention} onClick={() => decider(c, 'REFUSEE')}>Refuser</Button>
                  </div>
                  {c.emailEnvoye && <div className="small muted row" style={{ gap: 6 }}><Mail size={14} />Email d’acceptation envoyé le {fmtDateTime(c.dateEmailAcceptation)}</div>}
                  {c.statut === 'RETENUE' && (c.numeroConvention
                    ? <Link to={`/app/conventions/${c.numeroConvention}`} className="btn btn-primary"><span className="ticket" style={{ padding: '2px 8px' }}>{c.numeroConvention}</span>Voir la convention</Link>
                    : <Button variant="primary" onClick={() => creerConvention(c)}><FilePlus2 size={16} />Générer la convention</Button>)}
                </div>
              </div>
            </div>
            {edit && <EditPersonne c={c} onClose={() => setEdit(false)} onSaved={() => { setEdit(false); toast('Informations mises à jour'); s.reload() }} />}
          </>
        )
      }}</DataState>
    </>
  )
}

function EditPersonne({ c, onClose, onSaved }: { c: Candidature; onClose: () => void; onSaved: () => void }) {
  const [f, setF] = useState<Personne>({ nom: c.nom, prenom: c.prenom, adresse: c.adresse ?? '', email: c.email, telephone: c.telephone ?? '' })
  const [err, setErr] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)
  const set = (k: keyof Personne) => (e: React.ChangeEvent<HTMLInputElement>) => setF(v => ({ ...v, [k]: e.target.value }))
  const save = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setMsg('')
    try { await api.put(`/candidatures/${c.id}/personne`, f); onSaved() }
    catch (x) { if (x instanceof ApiError) { setErr(x.errors); setMsg(x.message) } } finally { setBusy(false) }
  }
  return (
    <Modal title="Informations du candidat" onClose={onClose}>
      <form className="col" style={{ gap: 14 }} onSubmit={save}>
        {msg && <Notice tone="bad">{msg}</Notice>}
        <div className="grid g2"><Field label="Prénom" error={err.prenom}><input className="input" value={f.prenom} onChange={set('prenom')} /></Field><Field label="Nom" error={err.nom}><input className="input" value={f.nom} onChange={set('nom')} /></Field></div>
        <Field label="Email" error={err.email}><input className="input" value={f.email} onChange={set('email')} /></Field>
        <div className="grid g2"><Field label="Téléphone" error={err.telephone}><input className="input" value={f.telephone} onChange={set('telephone')} /></Field><Field label="Adresse"><input className="input" value={f.adresse} onChange={set('adresse')} /></Field></div>
        <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="button" variant="ghost" onClick={onClose}>Annuler</Button><Button type="submit" loading={busy}>Enregistrer</Button></div>
      </form>
    </Modal>
  )
}
