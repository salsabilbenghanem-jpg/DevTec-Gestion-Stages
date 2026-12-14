import { ClipboardList, GraduationCap, ShieldCheck, type LucideIcon } from 'lucide-react'
import type { Role } from './types'

export type EspaceSlug = 'admin' | 'rh' | 'mentor'

export interface Espace {
  slug: EspaceSlug
  role: Role
  label: string
  titre: string
  description: string
  accroche: string
  features: string[]
  color: string
  soft: string
  icon: LucideIcon
  demo: { login: string; label: string }[]
}

export const ESPACES: Record<EspaceSlug, Espace> = {
  rh: {
    slug: 'rh', role: 'RH', label: 'Service RH', titre: 'Espace RH',
    description: 'Publier les projets, trier les candidatures, préparer et suivre les conventions.',
    accroche: 'Chaque dossier a son tampon.',
    features: ['Projets de stage & catalogue', 'Tri automatique des candidatures', 'Conventions numérotées, 2 exemplaires'],
    color: '#ff5b2e', soft: '#ffe3d8', icon: ClipboardList, demo: [{ login: 'rh', label: 'Service RH' }],
  },
  mentor: {
    slug: 'mentor', role: 'MENTOR', label: 'Mentor', titre: 'Espace Mentor',
    description: 'Encadrer vos stagiaires : progression des tâches, projets et évaluations.',
    accroche: 'Chaque stagiaire, bien accompagné.',
    features: ['Tableau de bord de vos stagiaires', 'Gestion des tâches du projet', 'Évaluations hebdomadaires et finales'],
    color: '#1e7b57', soft: '#d8efe4', icon: GraduationCap,
    demo: [{ login: 'ahmed', label: 'Ahmed · mobile' }, { login: 'mariem', label: 'Mariem · data' }],
  },
  admin: {
    slug: 'admin', role: 'ADMIN', label: 'Administrateur', titre: 'Espace Administrateur',
    description: 'Créer les comptes, attribuer les rôles et superviser toute l’application.',
    accroche: 'Les bons accès, pour les bonnes personnes.',
    features: ['Comptes & rôles', 'Activation / désactivation', 'Accès complet au pilotage RH'],
    color: '#c2352f', soft: '#fadad7', icon: ShieldCheck, demo: [{ login: 'admin', label: 'Administrateur' }],
  },
}

export const ESPACE_LIST: Espace[] = [ESPACES.rh, ESPACES.mentor, ESPACES.admin]
export const espaceDuRole = (role: Role): Espace => ESPACE_LIST.find(e => e.role === role)!
