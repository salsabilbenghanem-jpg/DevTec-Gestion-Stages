import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Check, Pencil, Plus, Trash2, X } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { ModeleTache, Projet, SuiviStagiaire } from '../../lib/types'
import { fmtRange, sessionLabel } from '../../lib/utils'
import { Button, DataState, Dots, Empty, PageHead, useUi } from '../../components/ui'

const AUTRE = '__autre__'

function Taches({ p, stagiaires, modeles, reload }: { p: Projet; stagiaires: SuiviStagiaire[]; modeles: ModeleTache[]; reload: () => void }) {
  const { toast, confirm } = useUi()
  const [nouveau, setNouveau] = useState('')
  const [choix, setChoix] = useState('')
  const [edit, setEdit] = useState<number | null>(null)
  const [val, setVal] = useState('')
  const equipe = stagiaires.filter(s => s.idProjet === p.id)
  // liste déroulante : on ne propose pas les tâches déjà présentes dans ce projet
  const dejaLa = new Set(p.taches.map(t => t.libelle.trim().toLowerCase()))
  const dispo = modeles.filter(m => !dejaLa.has(m.libelle.trim().toLowerCase()))
  const predefinies = dispo.filter(m => m.predefinie)
  const utilisees = dispo.filter(m => !m.predefinie)
  const libelle = choix === AUTRE ? nouveau : choix

  const run = async (fn: () => Promise<unknown>, ok: string) => { try { await fn(); toast(ok); reload() } catch (x) { toast((x as Error).message, 'bad') } }
  const terminees = (idTache: number) => equipe.filter(s => s.taches.some(t => t.idTache === idTache && t.statut === 'TERMINEE')).length

  return (
    <div>
      <div className="eyebrow" style={{ marginBottom: 8 }}>Tâches du projet ({p.taches.length})</div>
      <div className="col list-sep" style={{ gap: 0 }}>{p.taches.map((t, i) => (
        <div key={t.id} className="row" style={{ padding: '9px 0', gap: 10 }}>
          <span className="mono muted small" style={{ width: 22 }}>{i + 1}.</span>
          {edit === t.id
            ? <input className="input" style={{ height: 36 }} autoFocus value={val} onChange={e => setVal(e.target.value)} onKeyDown={e => e.key === 'Enter' && val.trim() && run(async () => { await api.put(`/mentor/taches/${t.id}`, { libelle: val }); setEdit(null) }, 'Tâche renommée')} />
            : <span className="grow">{t.libelle}</span>}
          {equipe.length > 0 && edit !== t.id && <span className="tag">{terminees(t.id)}/{equipe.length} terminée</span>}
          {edit === t.id ? <>
            <Button sm icon variant="signal" aria-label="Valider" disabled={!val.trim()} onClick={() => run(async () => { await api.put(`/mentor/taches/${t.id}`, { libelle: val }); setEdit(null) }, 'Tâche renommée')}><Check size={14} /></Button>
            <Button sm icon variant="ghost" aria-label="Annuler" onClick={() => setEdit(null)}><X size={14} /></Button></> : <>
            <Button sm icon variant="ghost" aria-label="Renommer" onClick={() => { setEdit(t.id); setVal(t.libelle) }}><Pencil size={14} /></Button>
            <Button sm icon variant="danger" aria-label="Supprimer" onClick={async () => {
              if (await confirm({ title: `Supprimer « ${t.libelle} » ?`, message: equipe.length ? 'Le suivi de cette tâche sera supprimé pour tous les stagiaires du projet.' : 'Cette tâche sera retirée du projet.', confirmLabel: 'Supprimer', danger: true }))
                run(() => api.del(`/mentor/taches/${t.id}`), 'Tâche supprimée')
            }}><Trash2 size={14} /></Button></>}
        </div>))}</div>
      <form className="row" style={{ marginTop: 12 }} onSubmit={e => { e.preventDefault(); if (libelle.trim()) run(async () => { await api.post(`/mentor/projets/${p.id}/taches`, { libelle }); setNouveau(''); setChoix('') }, 'Tâche ajoutée') }}>
        <select className="select" aria-label="Choisir une tâche" value={choix} onChange={e => setChoix(e.target.value)}>
          <option value="">— Choisir une tâche —</option>
          {predefinies.length > 0 && <optgroup label="Tâches prédéfinies">{predefinies.map(m => <option key={m.libelle} value={m.libelle}>{m.libelle}</option>)}</optgroup>}
          {utilisees.length > 0 && <optgroup label="Déjà utilisées dans d’autres projets">{utilisees.map(m => <option key={m.libelle} value={m.libelle}>{m.libelle}</option>)}</optgroup>}
          <option value={AUTRE}>✎ Autre tâche (saisir)…</option>
        </select>
        {choix === AUTRE && <input className="input" placeholder="Nouvelle tâche…" autoFocus value={nouveau} onChange={e => setNouveau(e.target.value)} />}
        <Button type="submit" variant="signal" disabled={!libelle.trim()}><Plus size={16} />Ajouter</Button>
      </form>
      {equipe.length > 0 && <p className="tiny muted" style={{ marginTop: 8 }}>Une tâche ajoutée apparaît automatiquement dans le suivi de chaque stagiaire de ce projet.</p>}
    </div>
  )
}

export default function MesProjets() {
  useTitle('Mes projets & tâches')
  const s = useFetch(async () => ({ projets: await api.get<Projet[]>('/mentor/projets'), stagiaires: await api.get<SuiviStagiaire[]>('/mentor/stagiaires'), modeles: await api.get<ModeleTache[]>('/mentor/modeles-taches') }))
  return (
    <>
      <PageHead title="Mes projets & tâches" sub="Les projets que tu encadres. Propose-en de nouveaux (le service RH les publie) et gère leurs tâches : elles servent de base au suivi de chaque stagiaire.">
        <Link to="/app/mentor/projets/nouveau" className="btn btn-signal"><Plus size={17} />Nouveau projet</Link>
      </PageHead>
      <DataState s={s}>{d => d.projets.length === 0 ? <Empty title="Aucun projet encadré">Propose ton premier projet de stage avec « Nouveau projet » : le service RH décidera de sa publication.</Empty> : (
        <div className="col" style={{ gap: 8 }}>{d.projets.map(p => (
          <div key={p.id} className="dossier" data-tab={`Session ${sessionLabel(p.moisRecrutement, p.anneeRecrutement)}`} style={{ ['--tab' as string]: p.publie ? 'var(--moss-soft)' : '#cfc8b6' }}>
            <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1fr) minmax(0,1.5fr)', alignItems: 'start', gap: 30 }}>
              <div className="col" style={{ gap: 12 }}>
                <h3>{p.titre}</h3>
                <p className="small muted">{p.objectifs}</p>
                <div className="small"><b>Période :</b> {fmtRange(p.dateDebut, p.dateFin)} · {p.dureeMois} mois</div>
                <div className="row-wrap">{p.niveaux.map(n => <span key={n.id} className="tag tag-sky">{n.niveau}</span>)}</div>
                <div className="col" style={{ gap: 5 }}>{p.competences.map(c => <div key={c.id} className="row between small"><span>{c.libelle}</span><Dots value={c.poids} /></div>)}</div>
                <div className="row-wrap"><span className={`tag ${p.publie ? 'tag-moss' : 'tag-signal'}`}>{p.publie ? 'Publié dans le catalogue' : 'En attente de publication par le RH'}</span><span className="tag tag-moss">{d.stagiaires.filter(x => x.idProjet === p.id).length} stagiaire(s)</span><span className="tag">{p.nbCandidatures} candidature(s)</span></div>
              </div>
              <Taches p={p} stagiaires={d.stagiaires} modeles={d.modeles} reload={s.reload} />
            </div>
          </div>))}</div>
      )}</DataState>
    </>
  )
}
