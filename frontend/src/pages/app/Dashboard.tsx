import { Link } from 'react-router-dom'
import { AlertCircle, ArrowRight, CalendarClock, ClipboardCheck, EyeOff, FileSignature, FolderKanban, Users } from 'lucide-react'
import { api } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Dashboard as Dash } from '../../lib/types'
import { fmtShort } from '../../lib/utils'
import { Avatar, DataState, Empty, PageHead, ScoreRing, Stamp } from '../../components/ui'

function Donut({ parts }: { parts: { v: number; color: string; label: string }[] }) {
  const total = parts.reduce((s, p) => s + p.v, 0) || 1
  const r = 52, c = 2 * Math.PI * r
  let acc = 0
  return (
    <div className="row" style={{ gap: 24 }}>
      <svg width="140" height="140" viewBox="0 0 140 140" style={{ transform: 'rotate(-90deg)', flexShrink: 0 }}>
        <circle cx="70" cy="70" r={r} fill="none" stroke="var(--paper-2)" strokeWidth="18" />
        {parts.map((p, i) => {
          const len = (p.v / total) * c
          const el = <circle key={i} cx="70" cy="70" r={r} fill="none" stroke={p.color} strokeWidth="18" strokeDasharray={`${len} ${c - len}`} strokeDashoffset={-acc} />
          acc += len
          return el
        })}
      </svg>
      <div className="col" style={{ gap: 8 }}>
        {parts.map(p => <div key={p.label} className="row small" style={{ gap: 8 }}><i style={{ width: 12, height: 12, borderRadius: 4, background: p.color }} /><b className="num">{p.v}</b><span className="muted">{p.label}</span></div>)}
      </div>
    </div>
  )
}

export default function Dashboard() {
  useTitle('Tableau de bord')
  const { session } = useAuth()
  const s = useFetch(() => api.get<Dash>('/dashboard'))

  return (
    <>
      <PageHead title={`Bonjour ${session?.prenom} 👋`} sub="Voici l’état de la session de recrutement : ce qui attend une décision, et ce qui avance." />

      <DataState s={s}>{d => {
        const max = Math.max(1, ...d.parProjet.map(p => p.candidatures))
        const maxN = Math.max(1, ...Object.values(d.parNiveau))
        return (
          <div className="col" style={{ gap: 26 }}>
            <div className="grid g4">
              <Link to="/app/candidatures?statut=EN_EXAMEN" className={`todo ${d.aExaminer ? 'hot' : ''}`}><span className="big">{d.aExaminer}</span><div><b>à examiner</b><div className="small muted">délai échu, décision attendue</div></div></Link>
              <Link to="/app/conventions" className={`todo ${d.retenuesSansConvention ? 'hot' : ''}`}><span className="big">{d.retenuesSansConvention}</span><div><b>retenus sans convention</b><div className="small muted">à préparer</div></div></Link>
              <Link to="/app/conventions" className="todo"><span className="big">{d.conventionsASigner}</span><div><b>conventions à signer</b><div className="small muted">DG, puis mentor &amp; stagiaire</div></div></Link>
              <Link to="/app/projets" className="todo"><span className="big">{d.projetsNonPublies}</span><div><b>brouillons</b><div className="small muted">projets non publiés</div></div></Link>
            </div>

            <div className="grid g4">
              <div className="kpi dark"><span className="v">{d.projets}</span><span className="l">projets de stage · {d.projetsOuverts} ouverts</span><FolderKanban className="bg" size={90} /></div>
              <div className="kpi"><span className="v">{d.candidatures}</span><span className="l">candidatures reçues</span><ClipboardCheck className="bg" size={90} /></div>
              <div className="kpi accent"><span className="v">{d.retenues}</span><span className="l">candidatures retenues</span><Users className="bg" size={90} /></div>
              <div className="kpi"><span className="v">{d.conventions}</span><span className="l">conventions · {d.conventionsActives} en cours</span><FileSignature className="bg" size={90} /></div>
            </div>

            <div className="grid g3">
              <div className="card"><h3>Candidatures par statut</h3>
                <Donut parts={[{ v: d.retenues, color: 'var(--moss)', label: 'Retenues' }, { v: d.enExamen, color: '#e8a317', label: 'En examen' }, { v: d.refusees, color: 'var(--brick)', label: 'Refusées' }]} />
              </div>
              <div className="card"><h3>Par niveau d’études</h3>
                <div className="col" style={{ gap: 12 }}>{Object.entries(d.parNiveau).map(([n, v]) => (
                  <div key={n}><div className="row between small"><b>{n}</b><span className="num">{v}</span></div><div className="bar signal mt-s" style={{ marginTop: 5 }}><i style={{ width: `${(v / maxN) * 100}%` }} /></div></div>
                ))}</div>
              </div>
              <div className="card"><h3>Échéances à venir</h3>
                {d.echeances.length === 0 ? <p className="muted small">Aucun projet ouvert actuellement.</p> :
                  <div className="col list-sep" style={{ gap: 0 }}>{d.echeances.map(e => (
                    <Link key={e.id} to={`/app/projets/${e.id}`} className="row between" style={{ padding: '10px 0' }}>
                      <div><div style={{ fontWeight: 600 }}>{e.titre}</div><div className="tiny muted mono">{fmtShort(e.dateLimite)}</div></div>
                      <span className={`tag ${e.joursRestants <= 7 ? 'tag-brick' : 'tag-moss'}`}><CalendarClock size={12} />{e.joursRestants} j</span>
                    </Link>))}</div>}
              </div>
            </div>

            <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.5fr) minmax(0,1fr)' }}>
              <div className="card">
                <div className="sec-title"><h3>Dernières candidatures</h3><Link to="/app/candidatures" className="link small">Tout voir <ArrowRight size={13} style={{ verticalAlign: -2 }} /></Link></div>
                {d.dernieres.length === 0 ? <Empty title="Aucune candidature" /> :
                  <div className="col list-sep" style={{ gap: 0 }}>{d.dernieres.map(c => (
                    <Link key={c.id} to={`/app/candidatures/${c.id}`} className="row" style={{ padding: '11px 0' }}>
                      <Avatar prenom={c.prenom} nom={c.nom} />
                      <div className="grow"><div style={{ fontWeight: 600 }}>{c.prenom} {c.nom}</div><div className="small muted">{c.titreProjet} · {c.niveau.niveau}</div></div>
                      <ScoreRing value={c.score} size={40} stroke={4} /><Stamp statut={c.statut} />
                    </Link>))}</div>}
              </div>
              <div className="card"><h3>Candidatures par projet</h3>
                <div className="col" style={{ gap: 14 }}>{d.parProjet.map(p => (
                  <Link key={p.id} to={`/app/projets/${p.id}`}><div className="row between small"><b>{p.titre}</b><span className="num">{p.candidatures} <span className="muted">· {p.retenues} ret.</span></span></div>
                    <div className="bar mt-s" style={{ marginTop: 5 }}><i style={{ width: `${(p.candidatures / max) * 100}%` }} /></div></Link>))}</div>
              </div>
            </div>
          </div>
        )
      }}</DataState>
    </>
  )
}
