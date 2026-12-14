import { useState } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { ArrowUpRight, ClipboardList, FileSignature, FolderKanban, GraduationCap, LayoutDashboard, LogOut, Menu, ShieldCheck, Sparkles, Star, UserCog, Users, X } from 'lucide-react'
import { useAuth } from '../lib/auth'
import { espaceDuRole } from '../lib/espaces'
import { Avatar, Button, Logo } from './ui'

/* ======================= Site public (candidats) ======================= */
export function PublicLayout() {
  const { session } = useAuth()
  return (
    <>
      <header className="pub-nav">
        <div className="container">
          <Logo height={42} />
          <nav>
            <NavLink to="/" end className={({ isActive }) => (isActive ? 'active' : '')}>Accueil</NavLink>
            <NavLink to="/catalogue" className={({ isActive }) => (isActive ? 'active' : '')}>Catalogue des stages</NavLink>
          </nav>
          {session
            ? <Link to={session.role === 'MENTOR' ? '/app/mentor' : '/app'} className="btn btn-primary btn-sm">Mon espace <ArrowUpRight size={15} /></Link>
            : <Link to="/connexion" className="btn btn-ghost btn-sm">Espace équipe DevTec</Link>}
        </div>
      </header>
      <Outlet />
      <footer className="pub-foot">
        <div className="container row between" style={{ flexWrap: 'wrap', gap: 24 }}>
          <div>
            <Logo light height={46} />
            <p className="small" style={{ opacity: .6, marginTop: 12, maxWidth: 360 }}>Société de développement de logiciels innovants. Deux sessions de stage par an : janvier et juin.</p>
          </div>
          <div className="col small" style={{ gap: 6 }}>
            <Link to="/catalogue">Catalogue des stages</Link>
            <Link to="/connexion/rh">Espace RH</Link>
            <Link to="/connexion/mentor">Espace Mentor</Link>
            <Link to="/connexion/admin">Espace Administrateur</Link>
          </div>
        </div>
      </footer>
    </>
  )
}

/* ======================= Application (équipe) ======================= */
const ROLE_LABEL = { ADMIN: 'Administrateur', RH: 'Service RH', MENTOR: 'Mentor' } as const

export function AppLayout() {
  const { session, logout } = useAuth()
  const nav = useNavigate()
  const [open, setOpen] = useState(false)
  if (!session) return null
  const rh = session.role === 'RH' || session.role === 'ADMIN'
  const espace = espaceDuRole(session.role)
  const EspaceIcon = espace.icon

  const item = (to: string, icon: React.ReactNode, label: string, end = false) => (
    <NavLink to={to} end={end} onClick={() => setOpen(false)} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>{icon}{label}</NavLink>
  )

  return (
    <div className="app">
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <div className="row between" style={{ padding: '2px 6px 10px' }}>
          <Logo to={session.role === 'MENTOR' ? '/app/mentor' : '/app'} light height={42} />
          <button className="btn btn-icon btn-ghost burger" style={{ color: '#fff', borderColor: 'rgba(255,255,255,.3)' }} onClick={() => setOpen(false)}><X size={16} /></button>
        </div>
        <div className="space-badge" style={{ ['--space' as string]: espace.color }}><EspaceIcon size={15} />{espace.titre}</div>

        {rh && (<>
          <div className="nav-label">Pilotage</div>
          {item('/app', <LayoutDashboard size={18} />, 'Tableau de bord', true)}
          <div className="nav-label">Recrutement</div>
          {item('/app/projets', <FolderKanban size={18} />, 'Projets de stage')}
          {item('/app/candidatures', <ClipboardList size={18} />, 'Candidatures')}
          {item('/app/conventions', <FileSignature size={18} />, 'Conventions')}
          <div className="nav-label">Référentiels</div>
          {item('/app/mentors', <Users size={18} />, 'Mentors')}
          {item('/app/competences', <Sparkles size={18} />, 'Compétences')}
        </>)}
        {session.role === 'ADMIN' && (<>
          <div className="nav-label">Administration</div>
          {item('/app/comptes', <ShieldCheck size={18} />, 'Comptes & rôles')}
        </>)}
        {session.role === 'MENTOR' && (<>
          <div className="nav-label">Pilotage</div>
          {item('/app/mentor', <LayoutDashboard size={18} />, 'Tableau de bord', true)}
          <div className="nav-label">Encadrement</div>
          {item('/app/mentor/stagiaires', <GraduationCap size={18} />, 'Mes stagiaires')}
          {item('/app/mentor/projets', <FolderKanban size={18} />, 'Mes projets & tâches')}
          {item('/app/mentor/evaluations', <Star size={18} />, 'Évaluations')}
        </>)}
        <div className="nav-label">Compte</div>
        {item('/app/profil', <UserCog size={18} />, 'Mon profil')}
        <Link to="/catalogue" className="nav-item"><ArrowUpRight size={18} />Voir le catalogue public</Link>

        <div className="side-user">
          <Avatar prenom={session.prenom} nom={session.nom} />
          <div className="grow" style={{ lineHeight: 1.25, minWidth: 0 }}>
            <div style={{ fontWeight: 600, fontSize: 14, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{session.prenom} {session.nom}</div>
            <div className="mono tiny" style={{ opacity: .55 }}>{ROLE_LABEL[session.role]}</div>
          </div>
          <button className="btn btn-icon btn-sm btn-ghost" title="Se déconnecter" style={{ color: '#fff', borderColor: 'rgba(255,255,255,.25)' }}
            onClick={() => { logout(); nav(`/connexion/${espace.slug}`) }}><LogOut size={15} /></button>
        </div>
      </aside>

      <div>
        <div className="no-print" style={{ padding: '14px 18px 0' }}>
          <Button variant="ghost" sm className="burger" onClick={() => setOpen(true)}><Menu size={16} /> Menu</Button>
        </div>
        <main className="main"><Outlet /></main>
      </div>
    </div>
  )
}
