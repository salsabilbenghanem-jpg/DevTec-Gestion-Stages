import { useState } from 'react'
import { KeyRound, Pencil, Plus, Trash2 } from 'lucide-react'
import { api, ApiError } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Compte, Role } from '../../lib/types'
import { Avatar, Button, DataState, Field, Modal, Notice, PageHead, useUi } from '../../components/ui'

const ROLES: { v: Role; l: string; d: string }[] = [
  { v: 'ADMIN', l: 'Administrateur', d: 'Gère les comptes et les rôles' },
  { v: 'RH', l: 'Service RH', d: 'Projets, candidatures, conventions' },
  { v: 'MENTOR', l: 'Mentor', d: 'Encadre et suit les stagiaires' },
]
const tone = { ADMIN: 'tag-brick', RH: 'tag-sky', MENTOR: 'tag-moss' } as const

export default function Comptes() {
  useTitle('Comptes & rôles')
  const { session } = useAuth()
  const { toast, confirm } = useUi()
  const s = useFetch(() => api.get<Compte[]>('/comptes'))
  const [form, setForm] = useState<{ compte: Compte | null } | null>(null)
  const [reset, setReset] = useState<Compte | null>(null)

  const supprimer = async (c: Compte) => {
    if (!(await confirm({ title: `Supprimer le compte « ${c.login} » ?`, message: 'Le compte et le profil associé seront supprimés.', confirmLabel: 'Supprimer', danger: true }))) return
    try { await api.del(`/comptes/${c.id}`); toast('Compte supprimé'); s.reload() } catch (x) { toast((x as Error).message, 'bad') }
  }
  const basculer = async (c: Compte) => {
    try {
      await api.put(`/comptes/${c.id}`, { login: c.login, role: c.role, actif: !c.actif, nom: c.nom, prenom: c.prenom, adresse: c.adresse, email: c.email, telephone: c.telephone, specialite: c.specialite })
      toast(c.actif ? 'Compte désactivé' : 'Compte réactivé'); s.reload()
    } catch (x) { toast((x as Error).message, 'bad') }
  }

  return (
    <>
      <PageHead title="Comptes & rôles" sub="L’administrateur crée un compte pour chaque utilisateur et lui attribue un rôle : l’accès aux fonctionnalités en dépend.">
        <Button variant="signal" onClick={() => setForm({ compte: null })}><Plus size={17} />Nouveau compte</Button>
      </PageHead>
      <DataState s={s}>{d => (
        <div className="table-wrap"><table className="table">
          <thead><tr><th>Utilisateur</th><th>Login</th><th>Rôle</th><th>Contact</th><th>Actif</th><th></th></tr></thead>
          <tbody>{d.map(c => (
            <tr key={c.id}>
              <td><div className="row"><Avatar prenom={c.prenom} nom={c.nom} /><div><b>{c.prenom} {c.nom}</b>{c.specialite && <div className="small muted">{c.specialite}</div>}</div></div></td>
              <td className="mono">{c.login}</td>
              <td><span className={`tag ${tone[c.role]}`}>{ROLES.find(r => r.v === c.role)?.l}</span></td>
              <td className="small">{c.email}<div className="muted">{c.telephone}</div></td>
              <td><button className={`switch ${c.actif ? 'on' : ''}`} disabled={c.login === session?.login} onClick={() => basculer(c)} aria-label="Activer / désactiver" /></td>
              <td><div className="row" style={{ gap: 6, justifyContent: 'flex-end' }}>
                <Button sm icon variant="ghost" aria-label="Modifier" onClick={() => setForm({ compte: c })}><Pencil size={14} /></Button>
                <Button sm icon variant="ghost" aria-label="Réinitialiser le mot de passe" onClick={() => setReset(c)}><KeyRound size={14} /></Button>
                <Button sm icon variant="danger" aria-label="Supprimer" disabled={c.login === session?.login} onClick={() => supprimer(c)}><Trash2 size={14} /></Button></div></td>
            </tr>))}</tbody>
        </table></div>
      )}</DataState>
      {form && <CompteForm compte={form.compte} onClose={() => setForm(null)} onSaved={() => { setForm(null); toast('Compte enregistré'); s.reload() }} />}
      {reset && <ResetMdp compte={reset} onClose={() => setReset(null)} onDone={() => { setReset(null); toast('Mot de passe réinitialisé') }} />}
    </>
  )
}

function CompteForm({ compte, onClose, onSaved }: { compte: Compte | null; onClose: () => void; onSaved: () => void }) {
  const [f, setF] = useState({ login: compte?.login ?? '', mdp: '', role: (compte?.role ?? 'RH') as Role, nom: compte?.nom ?? '', prenom: compte?.prenom ?? '', adresse: compte?.adresse ?? '', email: compte?.email ?? '', telephone: compte?.telephone ?? '', specialite: compte?.specialite ?? '' })
  const [err, setErr] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [busy, setBusy] = useState(false)
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF(v => ({ ...v, [k]: e.target.value }))
  const save = async (e: React.FormEvent) => {
    e.preventDefault(); setBusy(true); setMsg(''); setErr({})
    try {
      const body = { ...f, mdp: f.mdp || null, actif: compte?.actif ?? true, specialite: f.role === 'MENTOR' ? f.specialite : null }
      compte ? await api.put(`/comptes/${compte.id}`, body) : await api.post('/comptes', body)
      onSaved()
    } catch (x) { if (x instanceof ApiError) { setErr(x.errors); setMsg(x.message) } } finally { setBusy(false) }
  }
  return (
    <Modal title={compte ? 'Modifier le compte' : 'Nouveau compte'} onClose={onClose} wide>
      <form className="col" style={{ gap: 14 }} onSubmit={save}>
        {msg && <Notice tone="bad">{msg}</Notice>}
        <Field label="Rôle">
          <div className="grid g3">{ROLES.map(r => (
            <button type="button" key={r.v} className={`chip ${f.role === r.v ? 'on' : ''}`} style={{ height: 'auto', padding: '10px 14px', flexDirection: 'column', alignItems: 'flex-start', borderRadius: 14 }} onClick={() => setF(v => ({ ...v, role: r.v }))}>
              <b>{r.l}</b><span style={{ fontSize: 11.5, opacity: .75, fontWeight: 400, textAlign: 'left' }}>{r.d}</span></button>))}</div>
        </Field>
        <div className="grid g2">
          <Field label="Login" error={err.login}><input className="input" value={f.login} onChange={set('login')} autoComplete="off" /></Field>
          <Field label={compte ? 'Nouveau mot de passe' : 'Mot de passe'} error={err.mdp} hint={compte ? 'Laisser vide pour ne pas changer' : '8 caractères minimum'}><input type="password" className="input" value={f.mdp} onChange={set('mdp')} autoComplete="new-password" /></Field>
          <Field label="Prénom" error={err.prenom}><input className="input" value={f.prenom} onChange={set('prenom')} /></Field>
          <Field label="Nom" error={err.nom}><input className="input" value={f.nom} onChange={set('nom')} /></Field>
          <Field label="Email" error={err.email}><input className="input" value={f.email} onChange={set('email')} /></Field>
          <Field label="Téléphone"><input className="input" value={f.telephone} onChange={set('telephone')} /></Field>
        </div>
        <Field label="Adresse"><input className="input" value={f.adresse} onChange={set('adresse')} /></Field>
        {f.role === 'MENTOR' && <Field label="Spécialité du mentor" error={err.specialite}><input className="input" value={f.specialite} onChange={set('specialite')} placeholder="Développement mobile" /></Field>}
        <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="button" variant="ghost" onClick={onClose}>Annuler</Button><Button type="submit" variant="signal" loading={busy}>Enregistrer</Button></div>
      </form>
    </Modal>
  )
}

function ResetMdp({ compte, onClose, onDone }: { compte: Compte; onClose: () => void; onDone: () => void }) {
  const [m, setM] = useState('')
  const [msg, setMsg] = useState('')
  const save = async (e: React.FormEvent) => {
    e.preventDefault()
    try { await api.post(`/comptes/${compte.id}/reinitialiser-mdp`, { mdp: m }); onDone() } catch (x) { setMsg(x instanceof ApiError ? (x.errors.mdp ?? x.message) : 'Erreur') }
  }
  return (
    <Modal title={`Mot de passe de ${compte.login}`} onClose={onClose}>
      <form className="col" style={{ gap: 14 }} onSubmit={save}>
        {msg && <Notice tone="bad">{msg}</Notice>}
        <Field label="Nouveau mot de passe" hint="8 caractères minimum"><input type="password" className="input" value={m} onChange={e => setM(e.target.value)} autoFocus /></Field>
        <div className="row" style={{ justifyContent: 'flex-end' }}><Button type="button" variant="ghost" onClick={onClose}>Annuler</Button><Button type="submit" disabled={m.length < 8}>Réinitialiser</Button></div>
      </form>
    </Modal>
  )
}
