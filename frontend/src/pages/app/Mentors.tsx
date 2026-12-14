import { useState } from 'react'
import { Mail, MapPin, Pencil, Phone } from 'lucide-react'
import { api, ApiError } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Mentor } from '../../lib/types'
import { Avatar, Button, DataState, Empty, Field, Modal, Notice, PageHead, useUi } from '../../components/ui'

export default function Mentors() {
  useTitle('Mentors')
  const { session } = useAuth()
  const { toast } = useUi()
  const s = useFetch(() => api.get<Mentor[]>('/mentors'))
  const [edit, setEdit] = useState<Mentor | null>(null)

  return (
    <>
      <PageHead title="Mentors" sub={session?.role === 'ADMIN' ? 'Les comptes mentors se créent dans « Comptes & rôles ».' : 'Le service RH tient à jour leurs informations ; les comptes sont créés par l’administrateur.'} />
      <DataState s={s}>{d => d.length === 0 ? <Empty title="Aucun mentor" /> : (
        <div className="grid g3">{d.map(m => (
          <div key={m.id} className="card col" style={{ gap: 12 }}>
            <div className="row"><Avatar prenom={m.prenom} nom={m.nom} large /><div className="grow"><h3 style={{ margin: 0, fontSize: 21 }}>{m.prenom} {m.nom}</h3><span className="tag tag-sky">{m.specialite}</span></div>
              <Button variant="ghost" sm icon onClick={() => setEdit(m)} aria-label="Modifier"><Pencil size={14} /></Button></div>
            <div className="small col" style={{ gap: 5 }}>
              <span className="row" style={{ gap: 8 }}><Mail size={14} />{m.email}</span>
              <span className="row" style={{ gap: 8 }}><Phone size={14} />{m.telephone ?? '—'}</span>
              <span className="row" style={{ gap: 8 }}><MapPin size={14} />{m.adresse ?? '—'}</span>
            </div>
            <div style={{ borderTop: '1px dashed var(--line-2)', paddingTop: 10 }}>
              <div className="eyebrow" style={{ marginBottom: 6 }}>Projets encadrés ({m.projets.length})</div>
              {m.projets.length === 0 ? <span className="small muted">Aucun projet</span> : <div className="row-wrap">{m.projets.map(p => <span key={p} className="tag">{p}</span>)}</div>}
            </div>
          </div>))}</div>
      )}</DataState>
      {edit && <EditMentor m={edit} onClose={() => setEdit(null)} onSaved={() => { setEdit(null); toast('Mentor mis à jour'); s.reload() }} />}
    </>
  )
}

function EditMentor({ m, onClose, onSaved }: { m: Mentor; onClose: () => void; onSaved: () => void }) {
  const [f, setF] = useState({ nom: m.nom, prenom: m.prenom, adresse: m.adresse ?? '', email: m.email, telephone: m.telephone ?? '', specialite: m.specialite })
  const [err, setErr] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF(v => ({ ...v, [k]: e.target.value }))
  const save = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setMsg('')
    try {
      await api.put(`/mentors/${m.id}`, { personne: { nom: f.nom, prenom: f.prenom, adresse: f.adresse, email: f.email, telephone: f.telephone }, specialite: f.specialite })
      onSaved()
    } catch (x) { if (x instanceof ApiError) { setErr(x.errors); setMsg(x.message) } } finally { setBusy(false) }
  }
  return (
    <Modal title="Informations du mentor" onClose={onClose}>
      <form className="col" style={{ gap: 14 }} onSubmit={save}>
        {msg && <Notice tone="bad">{msg}</Notice>}
        <div className="grid g2"><Field label="Prénom" error={err['personne.prenom']}><input className="input" value={f.prenom} onChange={set('prenom')} /></Field><Field label="Nom" error={err['personne.nom']}><input className="input" value={f.nom} onChange={set('nom')} /></Field></div>
        <Field label="Email" error={err['personne.email']}><input className="input" value={f.email} onChange={set('email')} /></Field>
        <div className="grid g2"><Field label="Téléphone"><input className="input" value={f.telephone} onChange={set('telephone')} /></Field><Field label="Spécialité"><input className="input" value={f.specialite} onChange={set('specialite')} /></Field></div>
        <Field label="Adresse"><input className="input" value={f.adresse} onChange={set('adresse')} /></Field>
        <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="button" variant="ghost" onClick={onClose}>Annuler</Button><Button type="submit" loading={busy}>Enregistrer</Button></div>
      </form>
    </Modal>
  )
}
