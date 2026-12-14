import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { api, getSession, setSession } from './api'
import type { Role, Session } from './types'

interface AuthCtx {
  session: Session | null
  login: (login: string, mdp: string, espace?: Role) => Promise<Session>
  logout: () => void
  refreshName: (nom: string, prenom: string) => void
}
const Ctx = createContext<AuthCtx>(null as never)
export const useAuth = () => useContext(Ctx)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setS] = useState<Session | null>(() => getSession())

  const logout = useCallback(() => { setSession(null); setS(null) }, [])
  useEffect(() => {
    window.addEventListener('devtec:logout', logout)
    return () => window.removeEventListener('devtec:logout', logout)
  }, [logout])

  const login = useCallback(async (loginName: string, mdp: string, espace?: Role) => {
    const r = await api.post<Session>('/auth/login', { login: loginName, mdp, espace })
    const s: Session = { token: r.token, expiresAt: r.expiresAt, login: r.login, role: r.role, nom: r.nom, prenom: r.prenom }
    setSession(s); setS(s)
    return s
  }, [])

  const refreshName = useCallback((nom: string, prenom: string) => {
    setS(prev => { if (!prev) return prev; const n = { ...prev, nom, prenom }; setSession(n); return n })
  }, [])

  const value = useMemo(() => ({ session, login, logout, refreshName }), [session, login, logout, refreshName])
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>
}

export const homeFor = (role: Role) => (role === 'MENTOR' ? '/app/mentor' : '/app')

/** Protège une route : connecté + rôle autorisé. */
export function RequireRole({ roles, children }: { roles?: Role[]; children: ReactNode }) {
  const { session } = useAuth()
  const loc = useLocation()
  if (!session) {
    const cible = loc.pathname.startsWith('/app/mentor') ? '/connexion/mentor' : loc.pathname.startsWith('/app/comptes') ? '/connexion/admin' : '/connexion'
    return <Navigate to={cible} state={{ from: loc.pathname }} replace />
  }
  if (roles && !roles.includes(session.role)) return <Navigate to={homeFor(session.role)} replace />
  return <>{children}</>
}
