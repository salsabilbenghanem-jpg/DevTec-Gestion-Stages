import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Evaluation, SuiviStagiaire, TypeEvaluation } from '../../lib/types'
import { EvaluationForm, EvaluationList, NoteRing } from '../../components/EvaluationUi'
import { Button, DataState, Empty, Notice, PageHead, useUi } from '../../components/ui'

export default function Evaluations() {
  useTitle('Évaluations')
  const { toast, confirm } = useUi()
  const [sp, setSp] = useSearchParams()
  const s = useFetch(async () => ({ evaluations: await api.get<Evaluation[]>('/mentor/evaluations'), stagiaires: await api.get<SuiviStagiaire[]>('/mentor/stagiaires') }))
  const [form, setForm] = useState<{ edition: Evaluation | null } | null>(sp.get('nouveau') ? { edition: null } : null)
  const [type, setType] = useState<'' | TypeEvaluation>('')
  const [stagiaire, setStagiaire] = useState('')

  const fermer = () => { setForm(null); if (sp.get('nouveau')) setSp({}, { replace: true }) }

  return (
    <>
      <PageHead title="Évaluations" sub="Évaluations hebdomadaires et finale de tes stagiaires : 4 critères notés de 1 à 5, ramenés sur 20.">
        <Button variant="signal" onClick={() => setForm({ edition: null })}><Plus size={16} />Nouvelle évaluation</Button>
      </PageHead>
      <DataState s={s}>{d => {
        const actifs = d.stagiaires.filter(x => x.statutConvention === 'ACTIVE')
        const aFaire = actifs.filter(x => x.semaineCourante >= 1 && !x.evaluationSemaineFaite)
        const liste = d.evaluations.filter(e => (!type || e.type === type) && (!stagiaire || e.numeroConvention === stagiaire))
        const moyenne = d.evaluations.length ? d.evaluations.reduce((t, e) => t + e.noteGlobale, 0) / d.evaluations.length : null
        return (
          <div className="col" style={{ gap: 20 }}>
            {aFaire.length > 0 && <Notice tone="warn"><b>À faire cette semaine :</b> {aFaire.map(x => `${x.prenom} ${x.nom} (S${x.semaineCourante})`).join(' · ')}</Notice>}
            {actifs.length === 0 && <Notice>Aucun stagiaire en cours : les évaluations sont possibles une fois la convention signée par toutes les parties.</Notice>}
            <div className="toolbar" style={{ marginBottom: 0 }}>
              <div className="row-wrap">{([['', 'Toutes'], ['HEBDOMADAIRE', 'Hebdomadaires'], ['FINALE', 'Finales']] as const).map(([v, l]) => <button key={v} className={`chip ${type === v ? 'on' : ''}`} onClick={() => setType(v)}>{l}</button>)}</div>
              <select className="select" style={{ width: 240 }} value={stagiaire} onChange={e => setStagiaire(e.target.value)}>
                <option value="">Tous les stagiaires</option>{d.stagiaires.map(x => <option key={x.numeroConvention} value={x.numeroConvention}>{x.prenom} {x.nom}</option>)}</select>
              {moyenne !== null && <span className="row" style={{ marginLeft: 'auto', gap: 10 }}><span className="muted small">Moyenne générale</span><NoteRing note={Math.round(moyenne * 10) / 10} size={48} /></span>}
            </div>
            {liste.length === 0 ? <Empty title="Aucune évaluation">Évalue chaque stagiaire toutes les semaines, puis une dernière fois en fin de stage.</Empty> :
              <EvaluationList items={liste} showStagiaire onEdit={e => setForm({ edition: e })}
                onDelete={async e => { if (await confirm({ title: 'Supprimer cette évaluation ?', message: 'Cette action est définitive.', confirmLabel: 'Supprimer', danger: true })) { try { await api.del(`/mentor/evaluations/${e.id}`); toast('Évaluation supprimée'); s.reload() } catch (x) { toast((x as Error).message, 'bad') } } }} />}
            {form && <EvaluationForm stagiaires={d.stagiaires} edition={form.edition} onClose={fermer} onSaved={() => { fermer(); toast('Évaluation enregistrée'); s.reload() }} />}
          </div>)
      }}</DataState>
    </>
  )
}
