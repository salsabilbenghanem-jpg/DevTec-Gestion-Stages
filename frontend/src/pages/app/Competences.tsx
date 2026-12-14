import { useState } from 'react'
import { Check, Pencil, Plus, Trash2, X } from 'lucide-react'
import { api } from '../../lib/api'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Competence } from '../../lib/types'
import { Button, DataState, Empty, PageHead, useUi } from '../../components/ui'

export default function Competences() {
  useTitle('Compétences')
  const { toast, confirm } = useUi()
  const s = useFetch(() => api.get<Competence[]>('/competences'))
  const [nouveau, setNouveau] = useState('')
  const [editId, setEditId] = useState<number | null>(null)
  const [val, setVal] = useState('')

  const run = async (fn: () => Promise<unknown>, ok: string) => { try { await fn(); toast(ok); s.reload() } catch (x) { toast((x as Error).message, 'bad') } }
  const ajouter = (e: React.FormEvent) => { e.preventDefault(); if (nouveau.trim()) run(async () => { await api.post('/competences', { libelle: nouveau }); setNouveau('') }, 'Compétence ajoutée') }

  return (
    <>
      <PageHead title="Compétences" sub="Référentiel utilisé par les projets (compétences requises) et par les candidats (compétences déclarées)." />
      <form className="row" style={{ marginBottom: 18, maxWidth: 520 }} onSubmit={ajouter}>
        <input className="input" placeholder="Nouvelle compétence (ex. Docker)" value={nouveau} onChange={e => setNouveau(e.target.value)} />
        <Button type="submit" variant="signal"><Plus size={16} />Ajouter</Button>
      </form>
      <DataState s={s}>{d => d.length === 0 ? <Empty title="Aucune compétence" /> : (
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Compétence</th><th>Projets</th><th>Candidats</th><th style={{ width: 120 }}></th></tr></thead>
          <tbody>{d.map(c => (
            <tr key={c.id}>
              <td>{editId === c.id
                ? <input className="input" style={{ height: 36 }} autoFocus value={val} onChange={e => setVal(e.target.value)} onKeyDown={e => e.key === 'Enter' && run(async () => { await api.put(`/competences/${c.id}`, { libelle: val }); setEditId(null) }, 'Compétence renommée')} />
                : <b>{c.libelle}</b>}</td>
              <td className="num">{c.nbProjets}</td><td className="num">{c.nbCandidatures}</td>
              <td><div className="row" style={{ gap: 6, justifyContent: 'flex-end' }}>
                {editId === c.id ? <>
                  <Button sm icon variant="signal" aria-label="Valider" onClick={() => run(async () => { await api.put(`/competences/${c.id}`, { libelle: val }); setEditId(null) }, 'Compétence renommée')}><Check size={14} /></Button>
                  <Button sm icon variant="ghost" aria-label="Annuler" onClick={() => setEditId(null)}><X size={14} /></Button></> : <>
                  <Button sm icon variant="ghost" aria-label="Renommer" onClick={() => { setEditId(c.id); setVal(c.libelle) }}><Pencil size={14} /></Button>
                  <Button sm icon variant="danger" aria-label="Supprimer" onClick={async () => { if (await confirm({ title: `Supprimer « ${c.libelle} » ?`, message: 'Impossible si elle est utilisée par un projet ou une candidature.', confirmLabel: 'Supprimer', danger: true })) run(() => api.del(`/competences/${c.id}`), 'Compétence supprimée') }}><Trash2 size={14} /></Button></>}
              </div></td>
            </tr>))}</tbody>
        </table></div>
      )}</DataState>
    </>
  )
}
