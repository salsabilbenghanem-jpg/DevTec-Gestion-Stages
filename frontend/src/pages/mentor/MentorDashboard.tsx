import { Link } from 'react-router-dom'
import { AlertTriangle, ArrowRight, CalendarClock, ClipboardCheck, FileSignature, Star, Users } from 'lucide-react'
import { api } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { MentorDashboard as Dash } from '../../lib/types'
import { fmtShort } from '../../lib/utils'
import { AvancementBar } from '../../components/AvancementBar'
import { NoteRing } from '../../components/EvaluationUi'
import { Avatar, ConvStamp, DataState, Empty, PageHead } from '../../components/ui'

export default function MentorDashboard() {
  useTitle('Tableau de bord mentor')
  const { session } = useAuth()
  const s = useFetch(() => api.get<Dash>('/mentor/dashboard'))

  return (
    <>
      <PageHead title={`Bonjour ${session?.prenom} 👋`} sub="Ton tableau de bord : l’avancement de tes stagiaires, ce qui demande ton attention et tes dernières évaluations.">
        <Link to="/app/mentor/evaluations?nouveau=1" className="btn btn-signal"><Star size={16} />Évaluer un stagiaire</Link>
      </PageHead>
      <DataState s={s}>{d => {
        const totalT = d.tachesAFaire + d.tachesEnCours + d.tachesTerminees
        const pc = (n: number) => (totalT ? (n / totalT) * 100 : 0)
        return (
          <div className="col" style={{ gap: 26 }}>
            <div className="grid g4">
              <Link to="/app/mentor/evaluations?nouveau=1" className={`todo ${d.evaluationsAFaire ? 'hot' : ''}`}><span className="big">{d.evaluationsAFaire}</span><div><b>évaluation(s) de la semaine</b><div className="small muted">à rédiger</div></div></Link>
              <Link to="/app/mentor/stagiaires?filtre=asigner" className={`todo ${d.conventionsASigner ? 'hot' : ''}`}><span className="big">{d.conventionsASigner}</span><div><b>convention(s) à confirmer</b><div className="small muted">signature du 1er jour</div></div></Link>
              <Link to="/app/mentor/stagiaires?filtre=retard" className={`todo ${d.aSurveiller.length ? 'hot' : ''}`}><span className="big">{d.aSurveiller.length}</span><div><b>stagiaire(s) en retard</b><div className="small muted">avancement &lt; temps écoulé</div></div></Link>
              <Link to="/app/mentor/stagiaires" className="todo"><span className="big">{d.finsProches.length}</span><div><b>fin(s) de stage</b><div className="small muted">dans les 30 jours</div></div></Link>
            </div>

            <div className="grid g4">
              <div className="kpi dark"><span className="v">{d.nbStagiairesActifs}<span style={{ fontSize: 20, opacity: .6 }}>/{d.nbStagiaires}</span></span><span className="l">stagiaires en cours</span><Users className="bg" size={90} /></div>
              <div className="kpi"><span className="v">{d.avancementMoyen}%</span><span className="l">avancement moyen</span><div className="bar moss"><i style={{ width: `${d.avancementMoyen}%` }} /></div></div>
              <div className="kpi accent"><span className="v">{d.tachesTerminees}<span style={{ fontSize: 20, opacity: .6 }}>/{totalT}</span></span><span className="l">tâches terminées</span><ClipboardCheck className="bg" size={90} /></div>
              <div className="kpi"><span className="v">{d.noteMoyenne !== null ? d.noteMoyenne.toFixed(1) : '—'}<span style={{ fontSize: 20, opacity: .5 }}>/20</span></span><span className="l">note moyenne · {d.nbEvaluations} évaluation(s)</span><Star className="bg" size={90} /></div>
            </div>

            <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.6fr) minmax(0,1fr)', alignItems: 'start' }}>
              <div className="card">
                <div className="sec-title"><h3>Mes stagiaires</h3><Link to="/app/mentor/stagiaires" className="link small">Tout voir <ArrowRight size={13} style={{ verticalAlign: -2 }} /></Link></div>
                {d.stagiaires.length === 0 ? <Empty title="Aucun stagiaire pour le moment">Ils apparaissent ici dès qu’une convention est établie pour l’un de tes projets.</Empty> :
                  <div className="col list-sep" style={{ gap: 0 }}>{d.stagiaires.map(st => (
                    <Link key={st.numeroConvention} to={`/app/mentor/stagiaires/${st.numeroConvention}`} className="row" style={{ padding: '14px 0', gap: 14 }}>
                      <Avatar prenom={st.prenom} nom={st.nom} />
                      <div className="grow">
                        <div className="row between"><b>{st.prenom} {st.nom}</b><span className="num small">{st.pourcentage}%</span></div>
                        <div className="small muted" style={{ margin: '2px 0 8px' }}>{st.titreProjet}</div>
                        <AvancementBar pct={st.pourcentage} temps={st.statutConvention === 'ACTIVE' ? st.tempsEcoulePct : undefined} />
                      </div>
                      {st.derniereNote !== null && <NoteRing note={st.derniereNote} size={46} />}
                      <ConvStamp statut={st.statutConvention} />
                    </Link>))}</div>}
                {d.stagiaires.length > 0 && <p className="tiny muted" style={{ marginTop: 10 }}>Le trait noir indique le temps écoulé du stage : la barre verte doit le suivre.</p>}
              </div>

              <div className="col" style={{ gap: 20 }}>
                <div className="card"><h3>Répartition des tâches</h3>
                  {totalT === 0 ? <p className="muted small">Pas encore de tâche suivie.</p> : <>
                    <div className="stacked"><i style={{ width: `${pc(d.tachesTerminees)}%`, background: 'var(--moss)' }} /><i style={{ width: `${pc(d.tachesEnCours)}%`, background: 'var(--signal)' }} /><i style={{ width: `${pc(d.tachesAFaire)}%`, background: 'var(--line-2)' }} /></div>
                    <div className="row-wrap small mt-s" style={{ gap: 14 }}>
                      <span><i className="sw" style={{ background: 'var(--moss)' }} />Terminées <b>{d.tachesTerminees}</b></span>
                      <span><i className="sw" style={{ background: 'var(--signal)' }} />En cours <b>{d.tachesEnCours}</b></span>
                      <span><i className="sw" style={{ background: 'var(--line-2)' }} />À faire <b>{d.tachesAFaire}</b></span>
                    </div></>}
                </div>
                <div className="card"><h3>À surveiller</h3>
                  {d.aSurveiller.length === 0 ? <p className="muted small">Personne n’est en retard sur le planning. 👌</p> :
                    <div className="col list-sep" style={{ gap: 0 }}>{d.aSurveiller.map(st => (
                      <Link key={st.numeroConvention} to={`/app/mentor/stagiaires/${st.numeroConvention}`} className="row" style={{ padding: '10px 0' }}>
                        <AlertTriangle size={18} color="var(--brick)" /><div className="grow"><b>{st.prenom} {st.nom}</b><div className="small muted">{st.pourcentage}% fait · {st.tempsEcoulePct}% du temps écoulé</div></div></Link>))}</div>}
                </div>
                {d.finsProches.length > 0 && <div className="card"><h3>Fins de stage proches</h3>
                  <div className="col list-sep" style={{ gap: 0 }}>{d.finsProches.map(f => (
                    <Link key={f.numeroConvention} to={`/app/mentor/stagiaires/${f.numeroConvention}`} className="row between" style={{ padding: '10px 0' }}>
                      <div><b>{f.prenom} {f.nom}</b><div className="tiny mono muted">{fmtShort(f.dateFin)}</div></div>
                      <span className="tag tag-brick"><CalendarClock size={12} />{f.joursRestants} j</span></Link>))}</div></div>}
              </div>
            </div>

            <div className="card">
              <div className="sec-title"><h3>Dernières évaluations</h3><Link to="/app/mentor/evaluations" className="link small">Toutes les évaluations <ArrowRight size={13} style={{ verticalAlign: -2 }} /></Link></div>
              {d.dernieresEvaluations.length === 0 ? <Empty title="Aucune évaluation" icon={<FileSignature size={28} />}>Évalue tes stagiaires chaque semaine, puis en fin de stage.</Empty> :
                <div className="grid g3">{d.dernieresEvaluations.slice(0, 3).map(e => (
                  <div key={e.id} className="card-flat row" style={{ gap: 14 }}>
                    <NoteRing note={e.noteGlobale} size={52} />
                    <div className="grow"><b>{e.prenomStagiaire} {e.nomStagiaire}</b><div className="small muted">{e.type === 'FINALE' ? 'Évaluation finale' : `Semaine ${e.numeroSemaine}`} · {fmtShort(e.dateEvaluation)}</div></div>
                  </div>))}</div>}
            </div>
          </div>
        )
      }}</DataState>
    </>
  )
}
