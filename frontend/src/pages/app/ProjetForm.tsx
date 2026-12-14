import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Plus, Trash2 } from 'lucide-react'
import { api, ApiError } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Competence, Mentor, Niveau, Projet, ProjetRequest } from '../../lib/types'
import { Button, DataState, Field, Notice, PageHead, useUi } from '../../components/ui'

const vide = (): ProjetRequest => ({
  titre: '', dateDebut: '', dateFin: '', dateLimiteCandidature: '', moisRecrutement: 1,
  anneeRecrutement: new Date().getFullYear() + 1, objectifs: '', idMentor: 0, niveauxIds: [],
  competences: [{ idCompetence: 0, poids: 3 }], taches: [{ libelle: '' }], publie: false,
})

/** mentorMode : le mentor crée et propose un projet (il en est le mentor ; la publication reste au service RH). */
export default function ProjetForm({ mentorMode = false }: { mentorMode?: boolean }) {
  const { id } = useParams()
  const edit = !!id && !mentorMode
  useTitle(edit ? 'Modifier le projet' : 'Nouveau projet')
  const nav = useNavigate()
  const { toast } = useUi()
  const refs = useFetch(async () => {
    const [niveaux, competences, mentors] = await Promise.all([
      api.get<Niveau[]>('/niveaux'), api.get<Competence[]>('/competences'),
      mentorMode ? Promise.resolve<Mentor[]>([]) : api.get<Mentor[]>('/mentors')])
    return { niveaux, competences, mentors }
  })
  const [f, setF] = useState<ProjetRequest>(vide())
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!id || mentorMode) return
    api.get<Projet>(`/projets/${id}`).then(p => setF({
      titre: p.titre, dateDebut: p.dateDebut, dateFin: p.dateFin, dateLimiteCandidature: p.dateLimiteCandidature,
      moisRecrutement: p.moisRecrutement, anneeRecrutement: p.anneeRecrutement, objectifs: p.objectifs, idMentor: p.mentor.id,
      niveauxIds: p.niveaux.map(n => n.id), competences: p.competences.map(c => ({ idCompetence: c.id, poids: c.poids })),
      taches: p.taches.map(t => ({ id: t.id, libelle: t.libelle })), publie: p.publie,
    })).catch(e => setMsg(e.message))
  }, [id])

  const up = <K extends keyof ProjetRequest>(k: K, v: ProjetRequest[K]) => setF(s => ({ ...s, [k]: v }))
  const duree = f.dateDebut && f.dateFin ? Math.max(0, Math.round((new Date(f.dateFin).getTime() - new Date(f.dateDebut).getTime()) / (86400000 * 30.4))) : 0

  const submit = async (e: React.FormEvent) => {
    e.preventDefault()
    const er: Record<string, string> = {}
    if (!f.titre.trim()) er.titre = 'Le titre est obligatoire.'
    if (!f.dateDebut) er.dateDebut = 'Date requise.'
    if (!f.dateFin) er.dateFin = 'Date requise.'
    if (!f.dateLimiteCandidature) er.dateLimiteCandidature = 'Date requise.'
    if (f.dateDebut && f.dateFin && f.dateFin <= f.dateDebut) er.dateFin = 'La fin doit suivre le début.'
    if (f.dateLimiteCandidature && f.dateDebut && f.dateLimiteCandidature > f.dateDebut) er.dateLimiteCandidature = 'Le délai doit précéder le début du stage.'
    if (!f.objectifs.trim()) er.objectifs = 'Décris les objectifs.'
    if (!mentorMode && !f.idMentor) er.idMentor = 'Choisis un mentor.'
    if (f.niveauxIds.length === 0) er.niveauxIds = 'Au moins un niveau d’études.'
    const comps = f.competences.filter(c => c.idCompetence)
    if (comps.length === 0) er.competences = 'Au moins une compétence requise.'
    if (new Set(comps.map(c => c.idCompetence)).size !== comps.length) er.competences = 'Une compétence est répétée.'
    const taches = f.taches.filter(t => t.libelle.trim())
    if (taches.length === 0) er.taches = 'Au moins une tâche.'
    setErrors(er); setMsg('')
    if (Object.keys(er).length) { setMsg('Corrige les champs signalés.'); return }
    setBusy(true)
    try {
      const body = { ...f, competences: comps, taches }
      if (mentorMode) {   // idMentor et publication sont imposés côté serveur (mentor connecté, non publié)
        await api.post<Projet>('/mentor/projets', { ...body, idMentor: 0, publie: false })
        toast('Projet proposé · le service RH le publiera dans le catalogue'); nav('/app/mentor/projets'); return
      }
      const p = edit ? await api.put<Projet>(`/projets/${id}`, body) : await api.post<Projet>('/projets', body)
      toast(edit ? 'Projet mis à jour' : 'Projet créé'); nav(`/app/projets/${p.id}`)
    } catch (x) {
      if (x instanceof ApiError) { setErrors(x.errors); setMsg(x.message) }
    } finally { setBusy(false) }
  }

  return (
    <>
      <PageHead title={edit ? 'Modifier le projet' : 'Nouveau projet de stage'} sub={(mentorMode ? 'Tu proposes un projet dont tu seras le mentor : le service RH décidera de sa publication. ' : '') + 'La décomposition en objectifs, compétences et tâches permettra ensuite de suivre les progrès du stagiaire.'} />
      <DataState s={refs}>{r => (
        <form className="grid" style={{ gridTemplateColumns: 'minmax(0,1fr) 320px', alignItems: 'start' }} onSubmit={submit} noValidate>
          <div className="col" style={{ gap: 20 }}>
            {msg && <Notice tone="bad">{msg}</Notice>}
            <div className="card col" style={{ gap: 18 }}>
              <h3 style={{ margin: 0 }}>Informations</h3>
              <Field label="Titre du projet" error={errors.titre}><input className={`input ${errors.titre ? 'err' : ''}`} value={f.titre} onChange={e => up('titre', e.target.value)} placeholder="Développement d’une application mobile" /></Field>
              <div className="grid g2">
                <Field label="Session de recrutement" error={errors.moisRecrutement}>
                  <div className="row"><div className="seg">{[1, 6].map(m => <button type="button" key={m} className={f.moisRecrutement === m ? 'on' : ''} onClick={() => up('moisRecrutement', m)}>{m === 1 ? 'Janvier' : 'Juin'}</button>)}</div>
                    <input type="number" className="input" style={{ width: 110 }} value={f.anneeRecrutement} onChange={e => up('anneeRecrutement', Number(e.target.value))} /></div>
                </Field>
                {!mentorMode && <Field label="Mentor" error={errors.idMentor}>
                  <select className={`select ${errors.idMentor ? 'err' : ''}`} value={f.idMentor} onChange={e => up('idMentor', Number(e.target.value))}>
                    <option value={0}>— choisir —</option>{r.mentors.map(m => <option key={m.id} value={m.id}>{m.prenom} {m.nom} · {m.specialite}</option>)}</select>
                </Field>}
                <Field label="Date de début" error={errors.dateDebut}><input type="date" className={`input ${errors.dateDebut ? 'err' : ''}`} value={f.dateDebut} onChange={e => up('dateDebut', e.target.value)} /></Field>
                <Field label="Date de fin" error={errors.dateFin}><input type="date" className={`input ${errors.dateFin ? 'err' : ''}`} value={f.dateFin} onChange={e => up('dateFin', e.target.value)} /></Field>
                <Field label="Délai de réception des candidatures" error={errors.dateLimiteCandidature} hint="Dernier jour pour déposer un dossier.">
                  <input type="date" className={`input ${errors.dateLimiteCandidature ? 'err' : ''}`} value={f.dateLimiteCandidature} onChange={e => up('dateLimiteCandidature', e.target.value)} /></Field>
              </div>
              <Field label="Objectifs" error={errors.objectifs}><textarea className={`textarea ${errors.objectifs ? 'err' : ''}`} value={f.objectifs} onChange={e => up('objectifs', e.target.value)} placeholder="Concevoir et développer une application pour la gestion de…" /></Field>
            </div>

            <div className="card col" style={{ gap: 14 }}>
              <h3 style={{ margin: 0 }}>Niveaux d’études souhaités</h3>
              <div className="row-wrap">{r.niveaux.map(n => {
                const on = f.niveauxIds.includes(n.id)
                return <button type="button" key={n.id} className={`chip ${on ? 'on' : ''}`} onClick={() => up('niveauxIds', on ? f.niveauxIds.filter(x => x !== n.id) : [...f.niveauxIds, n.id])}>{n.niveau}</button>
              })}</div>
              {errors.niveauxIds && <span className="err-msg">{errors.niveauxIds}</span>}
            </div>

            <div className="card col" style={{ gap: 14 }}>
              <div className="sec-title" style={{ marginBottom: 0 }}><h3 style={{ margin: 0 }}>Compétences requises &amp; poids</h3>
                <Button type="button" variant="ghost" sm onClick={() => up('competences', [...f.competences, { idCompetence: 0, poids: 3 }])}><Plus size={14} />Ajouter</Button></div>
              <p className="hint">Le poids (1 à 5) indique l’importance de la compétence dans le calcul automatique du score des candidats.</p>
              {f.competences.map((c, i) => (
                <div className="rowform" key={i}>
                  <select className="select" value={c.idCompetence} onChange={e => up('competences', f.competences.map((x, j) => j === i ? { ...x, idCompetence: Number(e.target.value) } : x))}>
                    <option value={0}>— compétence —</option>{r.competences.map(k => <option key={k.id} value={k.id}>{k.libelle}</option>)}</select>
                  <span className="weight">{[1, 2, 3, 4, 5].map(w => <button type="button" key={w} className={c.poids === w ? 'on' : ''} onClick={() => up('competences', f.competences.map((x, j) => j === i ? { ...x, poids: w } : x))}>{w}</button>)}</span>
                  <Button type="button" variant="ghost" sm icon onClick={() => up('competences', f.competences.filter((_, j) => j !== i))} aria-label="Retirer"><Trash2 size={15} /></Button>
                </div>))}
              {errors.competences && <span className="err-msg">{errors.competences}</span>}
            </div>

            <div className="card col" style={{ gap: 14 }}>
              <div className="sec-title" style={{ marginBottom: 0 }}><h3 style={{ margin: 0 }}>Tâches du projet</h3>
                <Button type="button" variant="ghost" sm onClick={() => up('taches', [...f.taches, { libelle: '' }])}><Plus size={14} />Ajouter</Button></div>
              <p className="hint">Ces tâches serviront à suivre l’avancement de chaque stagiaire.</p>
              {f.taches.map((t, i) => (
                <div className="row" key={i}>
                  <span className="mono muted small" style={{ width: 22 }}>{i + 1}.</span>
                  <input className="input" value={t.libelle} placeholder="Ex. Maquette des écrans" onChange={e => up('taches', f.taches.map((x, j) => j === i ? { ...x, libelle: e.target.value } : x))} />
                  <Button type="button" variant="ghost" sm icon onClick={() => up('taches', f.taches.filter((_, j) => j !== i))} aria-label="Retirer"><Trash2 size={15} /></Button>
                </div>))}
              {errors.taches && <span className="err-msg">{errors.taches}</span>}
            </div>
          </div>

          <aside className="card sticky col" style={{ gap: 16 }}>
            <div className="eyebrow">Récapitulatif</div>
            <div className="kv" style={{ gridTemplateColumns: '1fr' }}>
              <dt>Durée</dt><dd><b>{duree || '—'}</b> mois</dd>
              <dt>Niveaux</dt><dd>{f.niveauxIds.length}</dd>
              <dt>Compétences</dt><dd>{f.competences.filter(c => c.idCompetence).length} · poids total {f.competences.filter(c => c.idCompetence).reduce((s, c) => s + c.poids, 0)}</dd>
              <dt>Tâches</dt><dd>{f.taches.filter(t => t.libelle.trim()).length}</dd>
            </div>
            {mentorMode
              ? <Notice tone="warn">Le projet sera enregistré comme proposition (non publié). Le service RH décide de sa publication dans le catalogue.</Notice>
              : <label className="row" style={{ cursor: 'pointer' }}>
                <button type="button" className={`switch ${f.publie ? 'on' : ''}`} onClick={() => up('publie', !f.publie)} aria-label="Publier" />
                <div><b>Publier dans le catalogue</b><div className="small muted">{f.publie ? 'Visible par les candidats' : 'Brouillon, invisible'}</div></div>
              </label>}
            <Button type="submit" variant="signal" block loading={busy}>{edit ? 'Enregistrer' : mentorMode ? 'Proposer le projet' : 'Créer le projet'}</Button>
            <Button type="button" variant="ghost" block onClick={() => nav(-1)}>Annuler</Button>
          </aside>
        </form>
      )}</DataState>
    </>
  )
}
