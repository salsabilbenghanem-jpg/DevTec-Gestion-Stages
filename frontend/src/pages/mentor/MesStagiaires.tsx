import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { AlertTriangle, Search } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { SuiviStagiaire } from '../../lib/types'
import { fmtRange } from '../../lib/utils'
import { AvancementBar } from '../../components/AvancementBar'
import { NoteRing } from '../../components/EvaluationUi'
import { Avatar, ConvStamp, DataState, Empty, PageHead } from '../../components/ui'

const FILTRES = [{ v: 'tous', l: 'Tous' }, { v: 'actifs', l: 'En cours' }, { v: 'asigner', l: 'À confirmer' }, { v: 'retard', l: 'En retard' }]

export default function MesStagiaires() {
  useTitle('Mes stagiaires')
  const [sp, setSp] = useSearchParams()
  const filtre = sp.get('filtre') ?? 'tous'
  const [q, setQ] = useState('')
  const s = useFetch(() => api.get<SuiviStagiaire[]>('/mentor/stagiaires'))

  const filtrer = (l: SuiviStagiaire[]) => l.filter(x => {
    if (filtre === 'actifs' && x.statutConvention !== 'ACTIVE') return false
    if (filtre === 'asigner' && x.statutConvention !== 'SIGNEE_DG') return false
    if (filtre === 'retard' && !x.enRetard) return false
    const m = q.trim().toLowerCase()
    return !m || `${x.prenom} ${x.nom} ${x.titreProjet}`.toLowerCase().includes(m)
  })

  return (
    <>
      <PageHead title="Mes stagiaires" sub="Les stagiaires de tes projets : progression des tâches, évaluations et convention." />
      <div className="toolbar">
        <div className="search"><Search size={17} /><input className="input" placeholder="Stagiaire, projet…" value={q} onChange={e => setQ(e.target.value)} /></div>
        <div className="row-wrap">{FILTRES.map(f => <button key={f.v} className={`chip ${filtre === f.v ? 'on' : ''}`} onClick={() => setSp(f.v === 'tous' ? {} : { filtre: f.v })}>{f.l}</button>)}</div>
      </div>
      <DataState s={s}>{d => {
        const liste = filtrer(d)
        return liste.length === 0 ? <Empty title="Aucun stagiaire">{d.length === 0 ? 'Ils apparaissent ici dès qu’une convention est établie pour l’un de tes projets.' : 'Aucun stagiaire ne correspond à ce filtre.'}</Empty> : (
          <div className="grid g2">{liste.map(st => {
            const actif = st.statutConvention === 'ACTIVE'
            const faites = st.taches.filter(t => t.statut === 'TERMINEE').length
            return (
              <Link key={st.numeroConvention} to={`/app/mentor/stagiaires/${st.numeroConvention}`} className="card col hover-lift" style={{ gap: 14 }}>
                <div className="row"><Avatar prenom={st.prenom} nom={st.nom} large />
                  <div className="grow" style={{ minWidth: 0 }}><h3 style={{ margin: 0, fontSize: 22 }}>{st.prenom} {st.nom}</h3><div className="small muted">{st.niveau} · {st.titreProjet}</div></div>
                  <ConvStamp statut={st.statutConvention} /></div>
                <div>
                  <div className="row between small" style={{ marginBottom: 6 }}><b>{faites}/{st.taches.length} tâches terminées</b><b className="num">{st.pourcentage}%</b></div>
                  <AvancementBar pct={st.pourcentage} temps={actif ? st.tempsEcoulePct : undefined} />
                </div>
                <div className="row between small">
                  <span className="muted">{fmtRange(st.dateDebut, st.dateFin)}</span>
                  <span className="row" style={{ gap: 8 }}>
                    {st.enRetard && <span className="tag tag-brick"><AlertTriangle size={12} />en retard</span>}
                    {actif && (st.evaluationSemaineFaite ? <span className="tag tag-moss">éval. S{st.semaineCourante} faite</span> : st.semaineCourante >= 1 && <span className="tag tag-signal">éval. S{st.semaineCourante} à faire</span>)}
                    {st.derniereNote !== null && <NoteRing note={st.derniereNote} size={42} />}
                  </span>
                </div>
              </Link>)
          })}</div>)
      }}</DataState>
    </>
  )
}
