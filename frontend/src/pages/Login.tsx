import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Check } from 'lucide-react'
import { ApiError } from '../lib/api'
import { homeFor, useAuth } from '../lib/auth'
import { ESPACES, ESPACE_LIST, type EspaceSlug } from '../lib/espaces'
import { useTitle } from '../lib/hooks'
import { Button, Field, Logo, Notice } from '../components/ui'

/** Connexion dédiée à un espace (RH, Mentor ou Administrateur). Le back vérifie que le compte appartient bien à l'espace choisi. */
export default function Login() {
  const { espace: slug } = useParams()
  const espace = ESPACES[slug as EspaceSlug]
  const { login, session } = useAuth()
  const nav = useNavigate()
  const loc = useLocation() as { state?: { from?: string } }
  const [l, setL] = useState('')
  const [m, setM] = useState('')
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)
  useTitle(espace ? `Connexion · ${espace.titre}` : 'Connexion')

  if (!espace) return <Navigate to="/connexion" replace />
  if (session) return <Navigate to={homeFor(session.role)} replace />
  const Icon = espace.icon

  const submit = async (e: React.FormEvent) => {
    e.preventDefault(); setErr(''); setBusy(true)
    try {
      const s = await login(l.trim(), m, espace.role)
      const from = loc.state?.from
      nav(from && from.startsWith('/app') ? from : homeFor(s.role), { replace: true })
    } catch (x) { setErr(x instanceof ApiError ? x.message : 'Connexion impossible.') } finally { setBusy(false) }
  }

  return (
    <div className="login" style={{ ['--space' as string]: espace.color, ['--space-soft' as string]: espace.soft }}>
      <div className="login-art">
        <Logo light height={52} to="/" />
        <div style={{ position: 'relative', zIndex: 1 }}>
          <span className="space-ico lg" style={{ background: espace.color, color: '#fff' }}><Icon size={34} /></span>
          <div className="eyebrow" style={{ color: 'rgba(255,255,255,.55)', margin: '22px 0 10px' }}>{espace.titre}</div>
          <h1>{espace.accroche}</h1>
          <ul className="login-features">{espace.features.map(f => <li key={f}><Check size={16} />{f}</li>)}</ul>
        </div>
        <div className="small" style={{ opacity: .5, position: 'relative', zIndex: 1 }}>© DevTec · Gestion des stages</div>
        <div className="login-glow" />
      </div>

      <div className="login-form">
        <form onSubmit={submit}>
          <Link to="/connexion" className="row small muted" style={{ gap: 6 }}><ArrowLeft size={15} />Changer d’espace</Link>
          <div>
            <span className="space-chip"><Icon size={14} />{espace.titre}</span>
            <h1 style={{ fontSize: 44, letterSpacing: '-0.04em', marginTop: 12 }}>Connexion</h1>
            <p className="muted mt-s">{espace.description}</p>
          </div>
          {err && <Notice tone="bad">{err}</Notice>}
          <Field label="Identifiant"><input className="input" value={l} onChange={e => setL(e.target.value)} autoFocus autoComplete="username" /></Field>
          <Field label="Mot de passe"><input type="password" className="input" value={m} onChange={e => setM(e.target.value)} autoComplete="current-password" /></Field>
          <Button type="submit" block loading={busy} disabled={!l || !m} style={{ background: espace.color, borderColor: 'var(--ink)', color: '#fff' }}>Se connecter à l’espace {espace.label.toLowerCase()}</Button>
          <div>
            <div className="eyebrow" style={{ marginBottom: 8 }}>Comptes de démonstration · mot de passe DevTec@2026</div>
            <div className="demo-accounts">{espace.demo.map(d => <button type="button" key={d.login} onClick={() => { setL(d.login); setM('DevTec@2026') }}><b className="mono">{d.login}</b><br /><span className="muted">{d.label}</span></button>)}</div>
          </div>
          <div className="small muted">Autres espaces : {ESPACE_LIST.filter(e => e.slug !== espace.slug).map((e, i) => <span key={e.slug}>{i > 0 && ' · '}<Link className="link" to={`/connexion/${e.slug}`}>{e.label}</Link></span>)}</div>
        </form>
      </div>
    </div>
  )
}
