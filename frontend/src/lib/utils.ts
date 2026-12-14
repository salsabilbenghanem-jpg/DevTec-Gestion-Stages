import type { StatutCandidature, StatutConvention, StatutTache } from './types'

const d = (s: string) => new Date(s.length === 10 ? s + 'T00:00:00' : s)
export const fmtDate = (s?: string | null) =>
  s ? d(s).toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric' }) : '—'
export const fmtShort = (s?: string | null) =>
  s ? d(s).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' }) : '—'
export const fmtLong = (s?: string | null) =>
  s ? d(s).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' }) : '—'
export const fmtDateTime = (s?: string | null) =>
  s ? d(s).toLocaleString('fr-FR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—'
export const fmtRange = (a: string, b: string) => `${fmtShort(a)} → ${fmtShort(b)}`

export const moisLabel = (m: number) => (m === 1 ? 'Janvier' : m === 6 ? 'Juin' : String(m))
export const sessionLabel = (m: number, a: number) => `${moisLabel(m)} ${a}`
export const initials = (prenom: string, nom: string) => `${(prenom || '?')[0]}${(nom || '')[0] ?? ''}`.toUpperCase()

export function daysLeft(dateLimite: string) {
  const a = new Date(); a.setHours(0, 0, 0, 0)
  return Math.round((d(dateLimite).getTime() - a.getTime()) / 86400000)
}
export function today() { return new Date().toISOString().slice(0, 10) }

export const STATUT_CAND: Record<StatutCandidature, { label: string; tone: string }> = {
  EN_EXAMEN: { label: 'En examen', tone: 'amber' },
  RETENUE: { label: 'Retenue', tone: 'moss' },
  REFUSEE: { label: 'Refusée', tone: 'brick' },
}
export const STATUT_CONV: Record<StatutConvention, { label: string; tone: string }> = {
  PREPAREE: { label: 'À signer · DG', tone: 'amber' },
  SIGNEE_DG: { label: 'Signée DG', tone: 'sky' },
  ACTIVE: { label: 'En cours', tone: 'moss' },
}
export const STATUT_TACHE: Record<StatutTache, string> = { A_FAIRE: 'À faire', EN_COURS: 'En cours', TERMINEE: 'Terminée' }

/** Même formule que le back (ScoringService) : 80 pts compétences pondérées + 20 pts niveau d'études. */
export function estimerScore(acquises: Set<number>, requises: { id: number; poids: number }[], niveauOk: boolean) {
  const total = requises.reduce((s, c) => s + c.poids, 0)
  const part = total <= 0 ? 80 : Math.round((80 * requises.filter(c => acquises.has(c.id)).reduce((s, c) => s + c.poids, 0)) / total)
  return Math.min(100, part + (niveauOk ? 20 : 0))
}

export const PALETTE = ['#ffe3d8', '#d8efe4', '#dce5ff', '#ffefc2', '#fadad7', '#e9dcff']
export const colorFor = (s: string) => PALETTE[[...s].reduce((a, c) => a + c.charCodeAt(0), 0) % PALETTE.length]
