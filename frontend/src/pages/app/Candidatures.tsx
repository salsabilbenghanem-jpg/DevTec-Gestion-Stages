import { useMemo } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { CheckCircle2, Search, Wand2, XCircle } from 'lucide-react'
import { api, qs } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Candidature, Niveau, Projet, StatutCandidature } from '../../lib/types'
import { fmtDate } from '../../lib/utils'
import { Avatar, Button, DataState, Empty, Notice, PageHead, ScoreRing, Stamp, useUi } from '../../components/ui'

const STATUTS: { v: StatutCandidature | ''; l: string }[] = [
  { v: '', l: 'Toutes' }, { v: 'EN_EXAMEN', l: 'En examen' }, { v: 'RETENUE', l: 'Retenues' }, { v: 'REFUSEE', l: 'Refusées' },
]

export default function Candidatures() {
  useTitle('Candidatures')
  const nav = useNavigate()
  const { toast, confirm } = useUi()
  const [sp, setSp] = useSearchParams()
  const statut = (sp.get('statut') ?? '') as StatutCandidature | ''
  const projetId = sp.get('projetId') ?? ''
  const niveauId = sp.get('niveauId') ?? ''
  const q = sp.get('q') ?? ''
  const set = (k: string, v: string) => { const n = new URLSearchParams(sp); v ? n.set(k, v) : n.delete(k); setSp(n, { replace: true }) }

  const refs = useFetch(async () => ({ projets: await api.get<Projet[]>('/projets'), niveaux: await api.get<Niveau[]>('/niveaux') }))
  const s = useFetch(() => api.get<Candidature[]>('/candidatures' + qs({ projetId, niveauId, q })), [projetId, niveauId, q])

  const all = s.data ?? []
  const counts = useMemo(() => ({ '': all.length, EN_EXAMEN: all.filter(c => c.statut === 'EN_EXAMEN').length, RETENUE: all.filter(c => c.statut === 'RETENUE').length, REFUSEE: all.filter(c => c.statut === 'REFUSEE').length }), [all])
  const liste = statut ? all.filter(c => c.statut === statut) : all
  const projet = refs.data?.projets.find(p => String(p.id) === projetId)
  const delaiEchu = projet ? new Date(projet.dateLimiteCandidature + 'T23:59:59') < new Date() : false
  const sugg = all.filter(c => c.recommandee).length

  const presel = async () => {
    if (!projet) return
    if (!(await confirm({ title: 'Présélection automatique', message: `Retenir ${sugg} candidat(s) éligibles dont le score atteint le seuil ? Un email d’acceptation leur sera envoyé.`, confirmLabel: 'Retenir' }))) return
    try {
      const r = await api.post<{ retenues: number; seuil: number; echecsEmail: number }>(`/projets/${projet.id}/preselection`, {})
      if (r.echecsEmail > 0) toast(`${r.retenues} candidat(s) retenu(s), mais ${r.echecsEmail} email(s) non envoyé(s) : ces candidats restent en examen. Vérifie le SMTP puis relance.`, 'bad')
      else toast(`${r.retenues} candidat(s) retenu(s) (seuil ${r.seuil}) · emails envoyés`)
      s.reload()
    } catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <>
      <PageHead title="Candidatures" sub="Classées automatiquement : niveau d’études compatible d’abord, puis score de correspondance avec les requis du projet." />
      <div className="toolbar">
        <div className="search"><Search size={17} /><input className="input" placeholder="Candidat, email, projet…" defaultValue={q} onChange={e => set('q', e.target.value)} /></div>
        <select className="select" style={{ width: 230 }} value={projetId} onChange={e => set('projetId', e.target.value)}>
          <option value="">Tous les projets</option>{refs.data?.projets.map(p => <option key={p.id} value={p.id}>{p.titre}</option>)}</select>
        <select className="select" style={{ width: 170 }} value={niveauId} onChange={e => set('niveauId', e.target.value)}>
          <option value="">Tous niveaux</option>{refs.data?.niveaux.map(n => <option key={n.id} value={n.id}>{n.niveau}</option>)}</select>
      </div>
      <div className="row-wrap" style={{ marginBottom: 16 }}>
        {STATUTS.map(x => <button key={x.v} className={`chip ${statut === x.v ? 'on' : ''}`} onClick={() => set('statut', x.v)}>{x.l}<span className="n">{counts[x.v || '']}</span></button>)}
        {projet && delaiEchu && <Button variant="signal" sm style={{ marginLeft: 'auto' }} disabled={sugg === 0} onClick={presel}><Wand2 size={14} />Présélection auto ({sugg})</Button>}
      </div>
      {projet && !delaiEchu && <div style={{ marginBottom: 16 }}><Notice tone="warn">Le délai de ce projet court jusqu’au {fmtDate(projet.dateLimiteCandidature)} : tu peux déjà retenir ou refuser des candidats ; sans décision de ta part, le traitement automatique s’appliquera après cette date.</Notice></div>}

      <DataState s={s}>{() => liste.length === 0 ? <Empty title="Aucune candidature">Aucun dossier ne correspond à ces filtres.</Empty> : (
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Candidat</th><th>Projet</th><th>Niveau</th><th>Compétences</th><th>Date</th><th>Score</th><th>Statut</th></tr></thead>
          <tbody>{liste.map(c => (
            <tr key={c.id} className="click" onClick={() => nav(`/app/candidatures/${c.id}`)}>
              <td><div className="row"><Avatar prenom={c.prenom} nom={c.nom} /><div><b>{c.prenom} {c.nom}</b><div className="small muted">{c.email}</div></div></div></td>
              <td>{c.titreProjet}</td>
              <td><span className="row small" style={{ gap: 6 }}>{c.niveauCompatible ? <CheckCircle2 size={15} color="var(--moss)" /> : <XCircle size={15} color="var(--brick)" />}{c.niveau.niveau}</span></td>
              <td className="num">{c.acquises}<span className="muted">/{c.totalRequises}</span></td>
              <td className="small">{fmtDate(c.dateCandidature)}</td>
              <td><div className="row" style={{ gap: 8 }}><ScoreRing value={c.score} size={42} stroke={4} />{c.recommandee && <span className="tag tag-signal">suggérée</span>}</div></td>
              <td><Stamp statut={c.statut} /></td>
            </tr>))}</tbody>
        </table></div>
      )}</DataState>
    </>
  )
}
