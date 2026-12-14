# Conformité à l'énoncé « Gestion des stages » (DevTec)

Chaque exigence de l'énoncé est reliée à son implémentation **back** (Spring Boot) et **front** (React).

| # | Exigence de l'énoncé | Back (Spring Boot) | Front (React) |
|---|---|---|---|
| 1 | Les équipes proposent des projets : titre, durée, niveaux d'études, compétences requises, mentor | `ProjetService.creer/modifier`, `/api/projets` | `ProjetForm`, `Projets`, `ProjetDetail` |
| 2 | Objectifs et fonctionnalités à développer (décomposition pour suivre les progrès) | `ProjetStage.objectifs` + `Tache` ; suivi par `AvancementTache` | Tâches dans `ProjetForm` ; suivi dans `EspaceMentor` |
| 3 | Fiche de description du projet (annexe 1) | `ProjetDto` | `ProjetFiche` (imprimable) |
| 4 | Chaque projet a un mentor | `ProjetStage.mentor` | Sélecteur mentor |
| 5 | Le service RH fixe un délai de réception des candidatures | `dateLimiteCandidature` (avant le début du stage) | Champ « Délai » |
| 6 | Publication du catalogue de stages | `publie`, `PATCH /projets/{id}/publication`, `/api/public/projets` | Interrupteur « Publier », `Catalogue` public |
| 7 | Tant que le délai n'est pas atteint, les dossiers continuent d'arriver | `CandidatureService.soumettre` (jusqu'au dernier jour inclus) | `Postuler` |
| 8 | Après la date limite : examen et tri selon niveau d'études et requis | `ScoringService` (80 pts compétences pondérées + 20 pts niveau) ; tri : niveau compatible, score, date | `Candidatures`, `CandidatureDetail` |
| 9 | Email d'acceptation aux candidats retenus | `EmailService` (SMTP obligatoire : échec ou SMTP absent = erreur, décision non enregistrée) | Info « email envoyé » |
| 10 | Décision seulement après la date limite | `CandidatureService.verifierDelaiEchu` | Boutons désactivés + message |
| 11 | Convention : infos stagiaire, description projet, nom du mentor (annexe 2) | `ConventionService`, `ConventionDto` | `ConventionView` (document A4) |
| 12 | Deux exemplaires de chaque convention | — | Impression des 2 exemplaires |
| 13 | Signature du DG, puis mentor et stagiaire le 1er jour | `signerParDirecteur`, `confirmerSignatureParties` (ordre imposé) | Stepper + boutons |
| 14 | Identifiant unique : séquence – mois (1 ou 6) – année, ex. `03-6-2026` | `formaterNumero`, `maxSequence`, contrainte d'unicité | Ticket de numéro |
| 15 | Centraliser les données, suivre les progrès | `AvancementTache`, `SuiviService`, `DashboardService` | `Dashboard`, `EspaceMentor` |
| 16 | Soumission des candidatures | `POST /api/public/candidatures` | `Postuler` (score estimé en direct) |
| 17 | Tri automatique | `ScoringService`, `POST /projets/{id}/preselection` | « Présélection auto » |
| 18 | Ergonomie : interfaces claires, formulaires simples | — | Design system « Dossier & Tampon », validation en ligne |
| 19 | RH gère les infos personnelles (nom, prénom, adresse, email, téléphone) | `Personne`, `MentorService.modifier`, `CandidatureService.modifierPersonne` | `Mentors`, `CandidatureDetail`, `Profil` |
| 20 | L'administrateur crée/gère les comptes et attribue un rôle | `CompteService` (ADMIN/RH/MENTOR) + garde-fous | `Comptes` |
| 21 | Sécuriser l'accès selon les rôles | JWT + `@PreAuthorize` (`SecurityConfig`) | `RequireRole`, menus par rôle |
| 22 | Q4 : modèle relationnel + méthodes Java du module « gérer stages » | Entités JPA, `ProjetService` | — |
| 23 | Q5 : tests unitaires JUnit | `src/test/java/.../services/*Test.java` | — |
| 24 | Annexe 2 : évaluations hebdomadaires et finales | `Evaluation`, `EvaluationService`, `/api/mentor/**/evaluations` | `Evaluations`, `StagiaireDetail`, lecture seule dans `ConventionView` |
| 25 | Le mentor encadre et suit ses stagiaires | `SuiviService`, `MentorEspaceController` (rôle MENTOR, isolation par mentor) | Espace Mentor (5 écrans) |
| 26 | Rôles : accès selon l'espace | Connexion par espace (`AuthService`), règles d'URL (`SecurityConfig`) | `/connexion`, `/connexion/{rh,mentor,admin}`, `RequireRole` |

## Évolutions du modèle par rapport au diagramme de classes (à reporter dans l'UML)

- **`Personne`** (classe mère abstraite) : `nom, prenom, adresse, email, telephone` ; héritée par `AgentRH`, `Mentor`, `Administrateur`, `Candidature`.
- **`Compte`** : + `role` (ADMIN | RH | MENTOR), + `actif`. Nouvelle classe **`Administrateur`**.
- **`ProjetStage`** : + `dateLimiteCandidature`, `moisRecrutement` (1|6), `anneeRecrutement`, `publie`.
- **`Candidature`** : `statut` en énumération (EN_EXAMEN, RETENUE, REFUSEE), + `score` (stocké, recalculé si les requis changent), + `dateEmailAcceptation`. Unicité (email, projet).
- **`ConventionStage`** : + `sequenceNum`, `moisRecrutement`, `anneeRecrutement`, `statut` (PREPAREE, SIGNEE_DG, ACTIVE), `dateSignatureDG`, `dateSignatureParties`.
- **`AvancementTache`** (nouvelle) : (convention, tâche, statut A_FAIRE/EN_COURS/TERMINEE, dateMaj).
- **`Evaluation`** (nouvelle) : (convention, type HEBDOMADAIRE|FINALE, numeroSemaine, date, 4 notes 1-5, noteGlobale /20, commentaire, pointsForts, axesAmelioration).

## Hors périmètre (volontairement)

- PDF généré côté serveur : la convention et la fiche s'exportent en PDF depuis le navigateur (Imprimer → Enregistrer en PDF).
