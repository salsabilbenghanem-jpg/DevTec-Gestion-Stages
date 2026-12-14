import { useState } from 'react'
import { Pencil, Trash2 } from 'lucide-react'
import { api, ApiError } from '../lib/api'
import type { Evaluation, EvaluationRequest, SuiviStagiaire, TypeEvaluation } from '../lib/types'
import { fmtDate } from '../lib/utils'
import { Button, Dots, Field, Modal, Notice } from './ui'

/** Anneau de note sur 20. */
export function NoteRing({ note, size = 56 }: { note: number; size?: number }) {
  const stroke = 5, r = (size - stroke) / 2, c = 2 * Math.PI * r
  const color = note >= 14 ? 'var(--moss)' : note >= 10 ? 'var(--amber)' : 'var(--brick)'
  return (
    <span className="score-ring" style={{ width: size, height: size, ['--fs' as string]: `${Math.round(size * 0.3)}px` }}>
      <svg width={size} height={size} style={{ transform: 'rotate(-90deg)' }}>
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--paper-2)" strokeWidth={stroke} />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round" strokeDasharray={c} strokeDashoffset={c - (c * Math.max(0, Math.min(20, note))) / 20} />
      </svg>
      <b>{note.toFixed(note % 1 === 0 ? 0 : 1)}</b>
    </span>
  )
}

export const noteSur20 = (t: number, a: number, c: number, p: number) => Math.round(((t + a + c + p) / 4) * 4 * 10) / 10
const TYPE_LABEL: Record<TypeEvaluation, string> = { HEBDOMADAIRE: 'Hebdomadaire', FINALE: 'Finale' }

export function EvaluationList({ items, showStagiaire, onEdit, onDelete }: {
  items: Evaluation[]; showStagiaire?: boolean; onEdit?: (e: Evaluation) => void; onDelete?: (e: Evaluation) => void
}) {
  return (
    <div className="col" style={{ gap: 12 }}>{items.map(e => (
      <div key={e.id} className="card-flat" style={{ display: 'grid', gridTemplateColumns: '64px 1fr auto', gap: 16, alignItems: 'start' }}>
        <NoteRing note={e.noteGlobale} />
        <div className="col" style={{ gap: 8, minWidth: 0 }}>
          <div className="row-wrap">
            <span className={`tag ${e.type === 'FINALE' ? 'tag-signal' : 'tag-sky'}`}>{TYPE_LABEL[e.type]}{e.type === 'HEBDOMADAIRE' && e.numeroSemaine ? ` · S${e.numeroSemaine}` : ''}</span>
            <span className="small muted">{fmtDate(e.dateEvaluation)}</span>
            {showStagiaire && <b className="small">{e.prenomStagiaire} {e.nomStagiaire}</b>}
          </div>
          <p style={{ margin: 0 }}>{e.commentaire}</p>
          <div className="row-wrap small" style={{ gap: 14 }}>
            <span className="row" style={{ gap: 6 }}>Technique <Dots value={e.noteTechnique} /></span>
            <span className="row" style={{ gap: 6 }}>Autonomie <Dots value={e.noteAutonomie} /></span>
            <span className="row" style={{ gap: 6 }}>Communication <Dots value={e.noteCommunication} /></span>
            <span className="row" style={{ gap: 6 }}>Ponctualité <Dots value={e.notePonctualite} /></span>
          </div>
          {(e.pointsForts || e.axesAmelioration) && (
            <div className="grid g2 small" style={{ gap: 10 }}>
              {e.pointsForts && <div><span className="eyebrow">Points forts</span><div>{e.pointsForts}</div></div>}
              {e.axesAmelioration && <div><span className="eyebrow">À améliorer</span><div>{e.axesAmelioration}</div></div>}
            </div>)}
        </div>
        {(onEdit || onDelete) && <div className="row" style={{ gap: 6 }}>
          {onEdit && <Button variant="ghost" sm icon aria-label="Modifier" onClick={() => onEdit(e)}><Pencil size={14} /></Button>}
          {onDelete && <Button variant="danger" sm icon aria-label="Supprimer" onClick={() => onDelete(e)}><Trash2 size={14} /></Button>}
        </div>}
      </div>))}</div>
  )
}

function Rating({ value, onChange }: { value: number; onChange: (v: number) => void }) {
  return <span className="weight">{[1, 2, 3, 4, 5].map(n => <button type="button" key={n} className={value === n ? 'on' : ''} onClick={() => onChange(n)}>{n}</button>)}</span>
}

/** Formulaire d'évaluation (création ou modification). */
export function EvaluationForm({ stagiaires, numeroInitial, edition, onClose, onSaved }: {
  stagiaires: SuiviStagiaire[]; numeroInitial?: string; edition?: Evaluation | null; onClose: () => void; onSaved: () => void
}) {
  const actifs = stagiaires.filter(s => s.statutConvention === 'ACTIVE')
  const [numero, setNumero] = useState(edition?.numeroConvention ?? numeroInitial ?? actifs[0]?.numeroConvention ?? '')
  const cible = stagiaires.find(s => s.numeroConvention === numero)
  const [f, setF] = useState<EvaluationRequest>({
    type: edition?.type ?? 'HEBDOMADAIRE',
    numeroSemaine: edition ? edition.numeroSemaine : Math.max(1, cible?.semaineCourante ?? 1),
    noteTechnique: edition?.noteTechnique ?? 3, noteAutonomie: edition?.noteAutonomie ?? 3,
    noteCommunication: edition?.noteCommunication ?? 3, notePonctualite: edition?.notePonctualite ?? 3,
    commentaire: edition?.commentaire ?? '', pointsForts: edition?.pointsForts ?? '', axesAmelioration: edition?.axesAmelioration ?? '',
    dateEvaluation: edition?.dateEvaluation ?? new Date().toISOString().slice(0, 10),
  })
  const [err, setErr] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)
  const up = <K extends keyof EvaluationRequest>(k: K, v: EvaluationRequest[K]) => setF(s => ({ ...s, [k]: v }))
  const note = noteSur20(f.noteTechnique, f.noteAutonomie, f.noteCommunication, f.notePonctualite)

  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setErr({}); setMsg('')
    if (!numero) { setMsg('Choisis un stagiaire.'); return }
    if (!f.commentaire.trim()) { setErr({ commentaire: 'Le commentaire est obligatoire.' }); return }
    setBusy(true)
    try {
      const body = { ...f, numeroSemaine: f.type === 'HEBDOMADAIRE' ? f.numeroSemaine : null }
      if (edition) await api.put(`/mentor/evaluations/${edition.id}`, body)
      else await api.post(`/mentor/stagiaires/${numero}/evaluations`, body)
      onSaved()
    } catch (x) { if (x instanceof ApiError) { setErr(x.errors); setMsg(x.message) } } finally { setBusy(false) }
  }

  return (
    <Modal title={edition ? 'Modifier l’évaluation' : 'Nouvelle évaluation'} onClose={onClose} wide>
      <form className="col" style={{ gap: 16 }} onSubmit={submit}>
        {msg && <Notice tone="bad">{msg}</Notice>}
        <div className="grid g2">
          <Field label="Stagiaire">
            <select className="select" value={numero} disabled={!!edition} onChange={e => { setNumero(e.target.value); const s = stagiaires.find(x => x.numeroConvention === e.target.value); if (s) up('numeroSemaine', Math.max(1, s.semaineCourante)) }}>
              {actifs.length === 0 && <option value="">Aucun stagiaire en cours</option>}
              {(edition ? stagiaires : actifs).map(s => <option key={s.numeroConvention} value={s.numeroConvention}>{s.prenom} {s.nom} · {s.titreProjet}</option>)}
            </select>
          </Field>
          <Field label="Date" error={err.dateEvaluation}><input type="date" className="input" value={f.dateEvaluation} max={new Date().toISOString().slice(0, 10)} onChange={e => up('dateEvaluation', e.target.value)} /></Field>
        </div>
        <div className="row-wrap" style={{ gap: 18 }}>
          <div className="seg">{(['HEBDOMADAIRE', 'FINALE'] as TypeEvaluation[]).map(t => <button type="button" key={t} className={f.type === t ? 'on' : ''} onClick={() => up('type', t)}>{TYPE_LABEL[t]}</button>)}</div>
          {f.type === 'HEBDOMADAIRE' && <label className="row small" style={{ gap: 8 }}>Semaine n°
            <input type="number" min={1} max={60} className="input" style={{ width: 84, height: 38 }} value={f.numeroSemaine ?? ''} onChange={e => up('numeroSemaine', e.target.value ? Number(e.target.value) : null)} /></label>}
        </div>
        <div className="card-flat col" style={{ gap: 12 }}>
          <div className="row between"><b>Critères</b><span className="row" style={{ gap: 8 }}><span className="muted small">Note globale</span><NoteRing note={note} size={52} /></span></div>
          {([['noteTechnique', 'Compétences techniques'], ['noteAutonomie', 'Autonomie'], ['noteCommunication', 'Communication'], ['notePonctualite', 'Ponctualité & assiduité']] as const).map(([k, l]) => (
            <div key={k} className="row between"><span>{l}</span><Rating value={f[k]} onChange={v => up(k, v)} /></div>))}
        </div>
        <Field label="Commentaire" error={err.commentaire}><textarea className={`textarea ${err.commentaire ? 'err' : ''}`} value={f.commentaire} onChange={e => up('commentaire', e.target.value)} placeholder="Bilan de la période, travail réalisé…" /></Field>
        <div className="grid g2">
          <Field label="Points forts"><input className="input" value={f.pointsForts} onChange={e => up('pointsForts', e.target.value)} /></Field>
          <Field label="Axes d’amélioration"><input className="input" value={f.axesAmelioration} onChange={e => up('axesAmelioration', e.target.value)} /></Field>
        </div>
        <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="button" variant="ghost" onClick={onClose}>Annuler</Button><Button type="submit" variant="signal" loading={busy} disabled={!numero}>Enregistrer l’évaluation</Button></div>
      </form>
    </Modal>
  )
}
