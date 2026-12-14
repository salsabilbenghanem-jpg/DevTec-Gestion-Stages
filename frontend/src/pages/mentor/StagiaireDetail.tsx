import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Check, FileText, Mail, MapPin, Phone, Plus, Lock } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Avancement, Evaluation, StagiaireDetail as Detail, StatutTache } from '../../lib/types'
import { STATUT_TACHE, fmtRange } from '../../lib/utils'
import { AvancementBar } from '../../components/AvancementBar'
import { EvaluationForm, EvaluationList } from '../../components/EvaluationUi'
import { CvAccess } from '../../components/CvAccess'
import { Avatar, Button, ConvStamp, DataState, Empty, Notice, useUi } from '../../components/ui'

const ORDRE: StatutTache[] = ['A_FAIRE', 'EN_COURS', 'TERMINEE']

export default function StagiaireDetail() {
  const { numero } = useParams()
  const { toast, confirm } = useUi()
  const s = useFetch(() => api.get<Detail>(`/mentor/stagiaires/${numero}`), [numero])
  const [form, setForm] = useState<{ edition: Evaluation | null } | null>(null)
  useTitle('Stagiaire')

  const run = async (fn: () => Promise<unknown>, ok?: string) => {
    try { await fn(); if (ok) toast(ok); s.reload() } catch (x) { toast((x as Error).message, 'bad') }
  }
  const maj = (a: Avancement, statut: StatutTache) => run(() => api.patch(`/mentor/avancements/${a.id}`, { statut }))

  return (
    <>
      <Link to="/app/mentor/stagiaires" className="row small muted" style={{ gap: 6, marginBottom: 14 }}><ArrowLeft size={16} />Mes stagiaires</Link>
      <DataState s={s}>{d => {
        const st = d.suivi
        const actif = st.statutConvention === 'ACTIVE'
        return (
          <>
            <div className="row between" style={{ marginBottom: 24, flexWrap: 'wrap', gap: 16 }}>
              <div className="row" style={{ gap: 18 }}><Avatar prenom={st.prenom} nom={st.nom} large />
                <div><h1 style={{ fontSize: 40, letterSpacing: '-0.04em' }}>{st.prenom} {st.nom}</h1>
                  <div className="muted">{st.niveau} · {st.titreProjet} · {fmtRange(st.dateDebut, st.dateFin)}</div></div></div>
              <div className="row-wrap"><span className="ticket">{st.numeroConvention}</span><ConvStamp statut={st.statutConvention} large /></div>
            </div>

            {st.statutConvention === 'SIGNEE_DG' && (
              <div style={{ marginBottom: 20 }}><Notice tone="warn" icon={<Lock size={18} />}>
                <div className="row between" style={{ flexWrap: 'wrap', gap: 10 }}>
                  <span>La convention est signée par le directeur général. Le premier jour du stage, confirme ta signature et celle du stagiaire pour démarrer le suivi.</span>
                  <Button variant="signal" sm onClick={() => run(() => api.patch(`/conventions/${st.numeroConvention}/signature-parties`), 'Signatures confirmées : le suivi peut démarrer')}><Check size={14} />Confirmer les signatures</Button>
                </div></Notice></div>)}
            {st.statutConvention === 'PREPAREE' && <div style={{ marginBottom: 20 }}><Notice tone="warn" icon={<Lock size={18} />}>La convention attend la signature du directeur général.</Notice></div>}

            <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.6fr) minmax(0,1fr)', alignItems: 'start' }}>
              <div className="col" style={{ gap: 20 }}>
                <div className="card">
                  <div className="sec-title"><h3>Progression des tâches</h3><b className="num" style={{ fontSize: 22 }}>{st.pourcentage}%</b></div>
                  <AvancementBar pct={st.pourcentage} temps={actif ? st.tempsEcoulePct : undefined} />
                  <div className="row between tiny muted" style={{ margin: '6px 0 12px' }}><span>Avancement</span>{actif && <span>Temps écoulé du stage : {st.tempsEcoulePct}%</span>}</div>
                  {st.enRetard && <div style={{ marginBottom: 12 }}><Notice tone="bad">Avancement en retard sur le planning du stage.</Notice></div>}
                  <div className="col list-sep" style={{ gap: 0 }}>{st.taches.map(a => (
                    <div key={a.id} className="row between" style={{ padding: '11px 0', flexWrap: 'wrap', gap: 8 }}>
                      <span style={{ fontWeight: 500, textDecoration: a.statut === 'TERMINEE' ? 'line-through' : 'none', opacity: a.statut === 'TERMINEE' ? .55 : 1 }}>{a.libelle}</span>
                      <div className="seg">{ORDRE.map(v => <button key={v} disabled={!actif} style={{ opacity: actif ? 1 : .5 }} className={a.statut === v ? 'on' : ''} onClick={() => a.statut !== v && maj(a, v)}>{STATUT_TACHE[v]}</button>)}</div>
                    </div>))}</div>
                  <p className="small muted" style={{ marginTop: 12 }}>Pour ajouter, renommer ou supprimer une tâche : <Link className="link" to="/app/mentor/projets">Mes projets &amp; tâches</Link>.</p>
                </div>

                <div className="card">
                  <div className="sec-title"><h3>Évaluations ({d.evaluations.length})</h3>
                    <Button variant="signal" sm disabled={!actif} onClick={() => setForm({ edition: null })}><Plus size={14} />Évaluer</Button></div>
                  {d.evaluations.length === 0 ? <Empty title="Pas encore d’évaluation">{actif ? `Semaine en cours : S${Math.max(1, st.semaineCourante)}. Une évaluation hebdomadaire, puis une évaluation finale.` : 'Disponible une fois la convention signée par toutes les parties.'}</Empty> :
                    <EvaluationList items={d.evaluations} onEdit={e => setForm({ edition: e })}
                      onDelete={async e => { if (await confirm({ title: 'Supprimer cette évaluation ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) run(() => api.del(`/mentor/evaluations/${e.id}`), 'Évaluation supprimée') }} />}
                </div>
              </div>

              <div className="col" style={{ gap: 20 }}>
                <div className="card"><h3>Contact</h3>
                  <dl className="kv" style={{ gridTemplateColumns: '1fr' }}>
                    <dd className="row" style={{ gap: 8 }}><Mail size={15} />{st.email}</dd>
                    <dd className="row" style={{ gap: 8 }}><Phone size={15} />{st.telephone ?? '—'}</dd>
                    <dd className="row" style={{ gap: 8 }}><MapPin size={15} />{d.adresse ?? '—'}</dd>
                    <dd className="row" style={{ gap: 8 }}><FileText size={15} /><CvAccess base={`/mentor/stagiaires/${st.numeroConvention}`} /></dd>
                  </dl></div>
                <div className="card"><h3>Convention</h3>
                  <p className="small muted" style={{ marginBottom: 12 }}>Consulte et imprime les 2 exemplaires de la convention de stage.</p>
                  <Link to={`/app/conventions/${st.numeroConvention}`} className="btn btn-ghost btn-block"><FileText size={15} />Ouvrir la convention</Link></div>
              </div>
            </div>
            {form && <EvaluationForm stagiaires={[st]} numeroInitial={st.numeroConvention} edition={form.edition} onClose={() => setForm(null)} onSaved={() => { setForm(null); toast('Évaluation enregistrée'); s.reload() }} />}
          </>
        )
      }}</DataState>
    </>
  )
}
