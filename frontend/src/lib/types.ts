export type Role = 'ADMIN' | 'RH' | 'MENTOR'
export type StatutCandidature = 'EN_EXAMEN' | 'RETENUE' | 'REFUSEE'
export type StatutConvention = 'PREPAREE' | 'SIGNEE_DG' | 'ACTIVE'
export type StatutTache = 'A_FAIRE' | 'EN_COURS' | 'TERMINEE'

export interface Niveau { id: number; niveau: string }
export interface Competence { id: number; libelle: string; nbProjets: number; nbCandidatures: number }
export interface References { niveaux: Niveau[]; competences: Competence[] }
export interface StatsPubliques { projetsOuverts: number; mentors: number; competences: number }
export interface MentorMini { id: number; nom: string; prenom: string; specialite: string }
export interface CompetenceRequise { id: number; libelle: string; poids: number }
export interface Tache { id: number; libelle: string }
/** Option de la liste déroulante des tâches (predefinie = catalogue, sinon déjà utilisée dans un projet). */
export interface ModeleTache { libelle: string; predefinie: boolean }

export interface Projet {
  id: number; titre: string; dateDebut: string; dateFin: string; dureeMois: number
  dateLimiteCandidature: string; moisRecrutement: number; anneeRecrutement: number
  publie: boolean; ouvert: boolean; objectifs: string; mentor: MentorMini
  niveaux: Niveau[]; competences: CompetenceRequise[]; taches: Tache[]
  nbCandidatures: number; nbRetenues: number
}

export interface ProjetRequest {
  titre: string; dateDebut: string; dateFin: string; dateLimiteCandidature: string
  moisRecrutement: number; anneeRecrutement: number; objectifs: string; idMentor: number
  niveauxIds: number[]; competences: { idCompetence: number; poids: number }[]
  taches: { id?: number | null; libelle: string }[]; publie: boolean
}

export interface CompetenceMatch { id: number; libelle: string; poids: number; acquise: boolean }
export interface Candidature {
  id: number; nom: string; prenom: string; adresse: string | null; email: string; telephone: string | null
  dateCandidature: string; statut: StatutCandidature; score: number; niveauCompatible: boolean; recommandee: boolean
  niveau: Niveau; idProjet: number; titreProjet: string; dateLimite: string
  requises: CompetenceMatch[]; autresCompetences: string[]; acquises: number; totalRequises: number
  emailEnvoye: boolean; dateEmailAcceptation: string | null; numeroConvention: string | null
}
export interface CandidatureRequest {
  idProjet: number; nom: string; prenom: string; adresse: string; email: string; telephone: string
  idNiveau: number; competencesIds: number[]
}
export interface CandidatureRecue { idCandidature: number; reference: string; titreProjet: string; email: string }

export interface Personne { nom: string; prenom: string; adresse: string; email: string; telephone: string }
export interface Profil { login: string; role: Role; nom: string; prenom: string; adresse: string | null; email: string; telephone: string | null; specialite: string | null }

export interface Mentor {
  id: number; idCompte: number; nom: string; prenom: string; adresse: string | null; email: string
  telephone: string | null; specialite: string; login: string; projets: string[]
}
export interface Avancement { id: number; idTache: number; libelle: string; statut: StatutTache; dateMaj: string | null }
export interface Convention {
  numero: string; dateCreation: string; statut: StatutConvention; dateSignatureDG: string | null; dateSignatureParties: string | null
  entreprise: { nom: string; adresse: string; horaires: string; lieu: string; directeur: string }
  stagiaire: { nom: string; prenom: string; adresse: string | null; email: string; telephone: string | null; niveau: string }
  projet: { id: number; titre: string; objectifs: string; dateDebut: string; dateFin: string; dureeMois: number }
  mentor: Mentor; avancements: Avancement[]; pourcentage: number; idCandidature: number
}
export type TypeEvaluation = 'HEBDOMADAIRE' | 'FINALE'
export interface SuiviStagiaire {
  numeroConvention: string; statutConvention: StatutConvention; nom: string; prenom: string; email: string
  telephone: string | null; niveau: string; idProjet: number; titreProjet: string; dateDebut: string; dateFin: string
  pourcentage: number; tempsEcoulePct: number; enRetard: boolean; nbEvaluations: number; derniereNote: number | null
  semaineCourante: number; evaluationSemaineFaite: boolean; taches: Avancement[]
}
export interface Evaluation {
  id: number; numeroConvention: string; nomStagiaire: string; prenomStagiaire: string; titreProjet: string
  type: TypeEvaluation; numeroSemaine: number | null; dateEvaluation: string
  noteTechnique: number; noteAutonomie: number; noteCommunication: number; notePonctualite: number; noteGlobale: number
  commentaire: string; pointsForts: string | null; axesAmelioration: string | null
}
export interface EvaluationRequest {
  type: TypeEvaluation; numeroSemaine: number | null; noteTechnique: number; noteAutonomie: number
  noteCommunication: number; notePonctualite: number; commentaire: string; pointsForts: string; axesAmelioration: string
  dateEvaluation: string
}
export interface StagiaireDetail { suivi: SuiviStagiaire; adresse: string | null; evaluations: Evaluation[] }
export interface FinProche { numeroConvention: string; prenom: string; nom: string; dateFin: string; joursRestants: number }
export interface MentorDashboard {
  mentor: Mentor; nbProjets: number; nbStagiaires: number; nbStagiairesActifs: number; avancementMoyen: number
  tachesAFaire: number; tachesEnCours: number; tachesTerminees: number; nbEvaluations: number; evaluationsAFaire: number
  noteMoyenne: number | null; conventionsASigner: number; aSurveiller: SuiviStagiaire[]; stagiaires: SuiviStagiaire[]
  dernieresEvaluations: Evaluation[]; finsProches: FinProche[]
}

export interface Compte {
  id: number; login: string; role: Role; actif: boolean; nom: string; prenom: string
  adresse: string | null; email: string; telephone: string | null; specialite: string | null
}

export interface Dashboard {
  projets: number; projetsOuverts: number; candidatures: number; enExamen: number; retenues: number; refusees: number
  conventions: number; conventionsActives: number; mentors: number
  aExaminer: number; retenuesSansConvention: number; conventionsASigner: number; projetsNonPublies: number
  parNiveau: Record<string, number>
  parProjet: { id: number; titre: string; candidatures: number; retenues: number }[]
  dernieres: Candidature[]
  echeances: { id: number; titre: string; dateLimite: string; joursRestants: number }[]
}

export interface Session { token: string; expiresAt: string; login: string; role: Role; nom: string; prenom: string }
