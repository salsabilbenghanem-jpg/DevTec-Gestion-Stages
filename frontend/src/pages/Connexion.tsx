import { Link } from 'react-router-dom'
import { ArrowLeft, ArrowRight } from 'lucide-react'
import { useTitle } from '../lib/hooks'
import { ESPACE_LIST } from '../lib/espaces'
import { Logo } from '../components/ui'

/** Page d'entrée de l'espace équipe : chaque rôle a sa propre porte de connexion. */
export default function Connexion() {
  useTitle('Choisir mon espace')
  return (
    <div className="choose">
      <div className="container">
        <div className="row between" style={{ padding: '26px 0' }}>
          <Logo height={46} />
          <Link to="/" className="row small muted" style={{ gap: 6 }}><ArrowLeft size={16} />Retour au site</Link>
        </div>
        <div style={{ padding: '34px 0 10px' }}>
          <div className="eyebrow">Espace équipe DevTec</div>
          <h1 style={{ fontSize: 'clamp(38px,5.5vw,70px)', letterSpacing: '-0.045em', margin: '10px 0 12px' }}>Choisis ton espace.</h1>
          <p className="muted" style={{ maxWidth: 520 }}>Chaque profil dispose de son interface et de ses propres accès. Tu te connectes avec ton identifiant personnel.</p>
        </div>
        <div className="grid g3" style={{ marginTop: 18 }}>
          {ESPACE_LIST.map(e => {
            const Icon = e.icon
            return (
              <Link key={e.slug} to={`/connexion/${e.slug}`} className="dossier space-card" data-tab={e.label} style={{ ['--tab' as string]: e.color, ['--space' as string]: e.color, ['--tab-ink' as string]: e.slug === 'rh' ? 'var(--ink)' : '#fff' }}>
                <span className="space-ico" style={{ background: e.soft, color: e.color }}><Icon size={28} /></span>
                <h3>{e.titre}</h3>
                <p className="muted small">{e.description}</p>
                <ul className="small" style={{ margin: 0, paddingLeft: 18, color: 'var(--ink-2)' }}>{e.features.map(f => <li key={f}>{f}</li>)}</ul>
                <span className="space-go">Se connecter <ArrowRight size={16} /></span>
              </Link>
            )
          })}
        </div>
        <p className="small muted" style={{ marginTop: 34 }}>Tu es candidat ? Pas besoin de compte : <Link className="link" to="/catalogue">consulte le catalogue des stages</Link>.</p>
      </div>
    </div>
  )
}
