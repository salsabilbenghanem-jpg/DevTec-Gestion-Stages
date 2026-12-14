import { useEffect, useState } from 'react'
import { api, ApiError } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { useFetch, useTitle } from '../../lib/hooks'
import type { Profil as P } from '../../lib/types'
import { Avatar, Button, DataState, Field, Notice, PageHead, useUi } from '../../components/ui'

const ROLE = { ADMIN: 'Administrateur', RH: 'Service RH', MENTOR: 'Mentor' } as const

export default function Profil() {
  useTitle('Mon profil')
  const { refreshName } = useAuth()
  const { toast } = useUi()
  const s = useFetch(() => api.get<P>('/me'))
  const [f, setF] = useState({ nom: '', prenom: '', adresse: '', email: '', telephone: '', specialite: '' })
  const [err, setErr] = useState<Record<string, string>>({})
  const [msg, setMsg] = useState('')
  const [pw, setPw] = useState({ ancien: '', nouveau: '' })
  const [pwMsg, setPwMsg] = useState('')

  useEffect(() => { const p = s.data; if (p) setF({ nom: p.nom, prenom: p.prenom, adresse: p.adresse ?? '', email: p.email, telephone: p.telephone ?? '', specialite: p.specialite ?? '' }) }, [s.data])
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF(v => ({ ...v, [k]: e.target.value }))

  const save = async (e: React.FormEvent) => {
    e.preventDefault(); setErr({}); setMsg('')
    try {
      const r = await api.put<P>('/me', { personne: { nom: f.nom, prenom: f.prenom, adresse: f.adresse, email: f.email, telephone: f.telephone }, specialite: f.specialite })
      refreshName(r.nom, r.prenom); toast('Profil mis à jour')
    } catch (x) { if (x instanceof ApiError) { setErr(x.errors); setMsg(x.message) } }
  }
  const changePw = async (e: React.FormEvent) => {
    e.preventDefault(); setPwMsg('')
    try { await api.put('/me/password', pw); setPw({ ancien: '', nouveau: '' }); toast('Mot de passe modifié') }
    catch (x) { setPwMsg(x instanceof ApiError ? (x.errors.nouveau ?? x.message) : 'Erreur') }
  }

  return (
    <>
      <PageHead title="Mon profil" sub="Tes informations personnelles et ton mot de passe." />
      <DataState s={s}>{p => (
        <div className="grid" style={{ gridTemplateColumns: 'minmax(0,1.4fr) minmax(0,1fr)', alignItems: 'start' }}>
          <form className="card col" style={{ gap: 14 }} onSubmit={save}>
            <div className="row"><Avatar prenom={p.prenom} nom={p.nom} large /><div><h3 style={{ margin: 0 }}>{p.prenom} {p.nom}</h3><span className="tag tag-sky">{ROLE[p.role]}</span> <span className="mono small muted">@{p.login}</span></div></div>
            {msg && <Notice tone="bad">{msg}</Notice>}
            <div className="grid g2"><Field label="Prénom" error={err['personne.prenom']}><input className="input" value={f.prenom} onChange={set('prenom')} /></Field><Field label="Nom" error={err['personne.nom']}><input className="input" value={f.nom} onChange={set('nom')} /></Field></div>
            <Field label="Email" error={err['personne.email']}><input className="input" value={f.email} onChange={set('email')} /></Field>
            <div className="grid g2"><Field label="Téléphone"><input className="input" value={f.telephone} onChange={set('telephone')} /></Field>
              {p.role === 'MENTOR' && <Field label="Spécialité"><input className="input" value={f.specialite} onChange={set('specialite')} /></Field>}</div>
            <Field label="Adresse"><input className="input" value={f.adresse} onChange={set('adresse')} /></Field>
            <div><Button type="submit" variant="signal">Enregistrer</Button></div>
          </form>
          <form className="card col" style={{ gap: 14 }} onSubmit={changePw}>
            <h3 style={{ margin: 0 }}>Mot de passe</h3>
            {pwMsg && <Notice tone="bad">{pwMsg}</Notice>}
            <Field label="Ancien mot de passe"><input type="password" className="input" value={pw.ancien} onChange={e => setPw(v => ({ ...v, ancien: e.target.value }))} autoComplete="current-password" /></Field>
            <Field label="Nouveau mot de passe" hint="8 caractères minimum"><input type="password" className="input" value={pw.nouveau} onChange={e => setPw(v => ({ ...v, nouveau: e.target.value }))} autoComplete="new-password" /></Field>
            <div><Button type="submit" disabled={!pw.ancien || pw.nouveau.length < 8}>Changer le mot de passe</Button></div>
          </form>
        </div>
      )}</DataState>
    </>
  )
}
