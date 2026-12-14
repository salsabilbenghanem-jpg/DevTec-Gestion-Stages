import { Link, useNavigate, useParams } from 'react-router-dom'
import { Calendar, Pencil, Printer, Trash2, Wand2 } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Candidature, Projet } from '../../lib/types'
import { daysLeft, fmtLong, fmtRange, sessionLabel } from '../../lib/utils'
import { Avatar, Button, DataState, Dots, Empty, Notice, PageHead, ScoreRing, Stamp, StampLabel, useUi } from '../../components/ui'

export default function ProjetDetail() {
  const { id } = useParams()
  const nav = useNavigate()
  const { toast, confirm } = useUi()
  const p = useFetch(() => api.get<Projet>(`/projets/${id}`), [id])
  const c = useFetch(() => api.get<Candidature[]>(`/candidatures?projetId=${id}`), [id])
  useTitle(p.data?.titre ?? 'Projet')

  const act = async (fn: () => Promise<unknown>, ok: string) => {
    try { await fn(); toast(ok); p.reload(); c.reload() } catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <DataState s={p}>{pr => {
      const delaiEchu = daysLeft(pr.dateLimiteCandidature) < 0
      const sugg = (c.data ?? []).filter(x => x.recommandee).length
      return (
        <>
          <PageHead title={pr.titre} sub={<span className="row-wrap"><span className="tag tag-signal">Session {sessionLabel(pr.moisRecrutement, pr.anneeRecrutement)}</span>
            {pr.publie ? <StampLabel label={pr.ouvert ? 'Publié · ouvert' : 'Publié · clos'} tone={pr.ouvert ? 'moss' : 'ink'} /> : <StampLabel label="Brouillon" tone="amber" />}</span>}>
            <Link to={`/app/projets/${pr.id}/fiche`} className="btn btn-ghost"><Printer size={16} />Fiche</Link>
            <Link to={`/app/projets/${pr.id}/modifier`} className="btn btn-ghost"><Pencil size={16} />Modifier</Link>
            <Button variant={pr.publie ? 'ghost' : 'signal'} onClick={() => act(() => api.patch(`/projets/${pr.id}/publication`, { publie: !pr.publie }), pr.publie ? 'Retiré du catalogue' : 'Publié dans le catalogue')}>{pr.publie ? 'Retirer du catalogue' : 'Publier'}</Button>
            <Button variant="danger" icon onClick={async () => {
              if (await confirm({ title: 'Supprimer ce projet ?', message: 'Cette action est définitive. Un projet qui a reçu des candidatures ne peut pas être supprimé.', confirmLabel: 'Supprimer', danger: true }))
                act(async () => { await api.del(`/projets/${pr.id}`); nav('/app/projets') }, 'Projet supprimé')
            }} aria-label="Supprimer"><Trash2 size={16} /></Button>
          </PageHead>

          <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.6fr) minmax(0,1fr)', alignItems: 'start' }}>
            <div className="col" style={{ gap: 20 }}>
              <div className="card"><h3>Objectifs</h3><p>{pr.objectifs}</p></div>
              <div className="card"><h3>Tâches</h3><ol className="col" style={{ margin: 0, paddingLeft: 22, gap: 6 }}>{pr.taches.map(t => <li key={t.id}>{t.libelle}</li>)}</ol></div>

              <div className="card">
                <div className="sec-title"><h3>Candidatures ({c.data?.length ?? 0})</h3>
                  <Button variant="signal" sm disabled={!delaiEchu || sugg === 0} onClick={async () => {
                    if (await confirm({ title: 'Présélection automatique', message: `Retenir les ${sugg} candidat(s) éligibles dont le score atteint le seuil ? Un email d’acceptation leur sera envoyé.`, confirmLabel: 'Retenir' }))
                      act(async () => { const r = await api.post<{ retenues: number }>(`/projets/${pr.id}/preselection`, {}); toast(`${r.retenues} candidat(s) retenu(s)`) }, 'Présélection appliquée')
                  }}><Wand2 size={14} />Présélection auto{sugg > 0 && ` (${sugg})`}</Button></div>
                {!delaiEchu && <Notice tone="warn" icon={<Calendar size={18} />}>Le délai court jusqu’au {fmtLong(pr.dateLimiteCandidature)} : les décisions seront possibles après cette date.</Notice>}
                {c.data && c.data.length === 0 ? <Empty title="Pas encore de candidature" /> :
                  <div className="col list-sep" style={{ gap: 0, marginTop: 8 }}>{(c.data ?? []).map(x => (
                    <Link key={x.id} to={`/app/candidatures/${x.id}`} className="row" style={{ padding: '12px 0' }}>
                      <Avatar prenom={x.prenom} nom={x.nom} />
                      <div className="grow"><b>{x.prenom} {x.nom}</b><div className="small muted">{x.niveau.niveau} · {x.acquises}/{x.totalRequises} compétences requises{!x.niveauCompatible && ' · niveau non souhaité'}</div></div>
                      {x.recommandee && <span className="tag tag-signal">suggérée</span>}
                      <ScoreRing value={x.score} size={42} stroke={4} /><Stamp statut={x.statut} />
                    </Link>))}</div>}
              </div>
            </div>

            <div className="col" style={{ gap: 20 }}>
              <div className="card"><h3>Fiche</h3>
                <dl className="kv"><dt>Période</dt><dd>{fmtRange(pr.dateDebut, pr.dateFin)}</dd><dt>Durée</dt><dd>{pr.dureeMois} mois</dd>
                  <dt>Délai</dt><dd>{fmtLong(pr.dateLimiteCandidature)}</dd><dt>Mentor</dt><dd>{pr.mentor.prenom} {pr.mentor.nom}<div className="small muted">{pr.mentor.specialite}</div></dd>
                  <dt>Niveaux</dt><dd className="row-wrap">{pr.niveaux.map(n => <span key={n.id} className="tag tag-sky">{n.niveau}</span>)}</dd></dl></div>
              <div className="card"><h3>Compétences requises</h3>
                <div className="col" style={{ gap: 10 }}>{pr.competences.map(k => <div key={k.id} className="row between"><span>{k.libelle}</span><Dots value={k.poids} /></div>)}</div></div>
            </div>
          </div>
        </>
      )
    }}</DataState>
  )
}
