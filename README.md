# DevTec · Gestion des stages

Application complète : **Spring Boot 4 (Java 25) + MySQL** (back) et **React 18 + Vite + TypeScript** (front).

```
backend/    API REST Spring Boot (JWT, rôles, JPA, tests JUnit)
frontend/   Application React (site candidat + back-office RH / mentor / admin)
docs/       CONFORMITE.md : exigences de l'énoncé → code
```

## Nouveautés de cette version
- **Espace Mentor** complet (dashboard, stagiaires, projets & tâches, évaluations), intégré au back, à la base et à l'authentification.
- **Connexion par espace** : `/connexion` propose Service RH / Mentor / Administrateur ; chaque espace a sa page de connexion (`/connexion/rh`, `/connexion/mentor`, `/connexion/admin`). Le back refuse (403) un compte qui n'appartient pas à l'espace choisi.
- **Logo DevTec** original (SVG + PNG transparents) dans `frontend/public/brand/`, utilisé dans la navbar, la sidebar, l'accueil, la connexion et les documents imprimés.
- **Accueil** refondu avec trois images de référence (`frontend/public/img/`).
- Compatibilité **Java 21** (`java.version=21` ; le bytecode s'exécute aussi sur un JDK plus récent).

## Lancer

### Back
Prérequis : JDK 25, Maven, MySQL démarré (identifiants dans `application.properties`, surchargeables par `DB_URL`, `DB_USER`, `DB_PASSWORD`).
```bash
cd backend
mvn test              # tests unitaires JUnit
mvn spring-boot:run   # http://localhost:8080
```
Au premier démarrage (base vide), des données de démonstration sont créées (`devtec.seed=true`).
> Le modèle a évolué (nouvelles colonnes obligatoires) : **supprime l'ancienne base `gestion_stages`** avant le premier lancement ; Hibernate (`ddl-auto=update`) recrée les tables.

### Front
```bash
cd frontend
npm install
npm run dev           # http://localhost:5173  (proxy /api -> localhost:8080)
```

## Comptes de démonstration (mot de passe : `DevTec@2026`)
| Login | Rôle | Accès |
|---|---|---|
| `rh` | Service RH | projets, candidatures, conventions, mentors, compétences |
| `admin` | Administrateur | tout le RH + comptes & rôles |
| `ahmed`, `mariem`, `karim` | Mentors | espace mentor : stagiaires, tâches, évaluations (ne voient que leurs propres stagiaires) |

Les candidats n'ont pas de compte : ils postulent depuis `/catalogue`.

## Parcours de démo
1. **Public** : catalogue → fiche → *Postuler* (score estimé en direct).
2. **RH** : tableau de bord → *Candidatures* (tri auto) → *Présélection auto* / *Retenir* (email d’acceptation / refus envoyé par SMTP, à configurer dans `application.properties`).
3. **RH** : *Générer la convention* (`NN-1-2027`) → *Signée par le DG* → *Imprimer les 2 exemplaires*.
4. **Mentor** (`ahmed`) : après « Signée mentor & stagiaire », suivi des tâches.
5. **Admin** : *Comptes & rôles*.

## Espace Mentor
| Écran | Contenu |
|---|---|
| Tableau de bord | À traiter (évaluations de la semaine, conventions à confirmer, retards, fins de stage), KPI (avancement moyen, tâches, note moyenne), répartition des tâches |
| Mes stagiaires / détail | Progression, statut des tâches, confirmation des signatures du 1er jour, évaluations |
| Mes projets & tâches | Ajout, renommage et suppression des tâches du projet (propagées au suivi de chaque stagiaire) |
| Évaluations | Hebdomadaires et finale : 4 critères notés de 1 à 5, note globale sur 20 |

Sécurité : `/api/mentor/**` est réservé au rôle MENTOR (règle d'URL + `@PreAuthorize`) et chaque service vérifie que le stagiaire, le projet ou l'évaluation appartient bien au mentor connecté.

## Base de données : ce qui change
- **Une seule nouvelle table : `evaluation`** (créée automatiquement par Hibernate au démarrage ; DDL dans `docs/migration-evaluation.sql`).
- Aucune table supprimée, aucune colonne modifiée, aucune donnée réinitialisée.
- Au démarrage, `MentorSpaceInitializer` vérifie que `ahmed` et `mariem` ont le rôle MENTOR et un profil mentor (corrige sans rien supprimer). Si `devtec.seed=true` et que la table `evaluation` est vide, il ajoute 2 évaluations de démonstration aux stagiaires dont la convention est active (mets `devtec.seed=false` pour l'éviter).

## Liste déroulante des tâches (espace Mentor)
Dans **Mes projets & tâches**, l'ajout d'une tâche se fait par une liste déroulante alimentée par la base :
- **Tâches prédéfinies** : table `modele_tache` (14 tâches ajoutées au démarrage par `ModeleTacheInitializer`, uniquement si elles manquent) ;
- **Déjà utilisées dans d'autres projets** : libellés distincts de la table `tache`, donc réutilisables sans ressaisie ;
- **✎ Autre tâche (saisir)…** : la saisie libre reste possible ; une tâche saisie devient ensuite réutilisable.
Les tâches déjà présentes dans le projet ne sont pas reproposées. API : `GET /api/mentor/modeles-taches` (rôle MENTOR). Table créée automatiquement ; DDL dans `docs/migration-modele-tache.sql`.

## Tester les rôles
```bash
cd backend && mvn test                  # tests unitaires (isolation entre mentors, évaluations, connexion par espace…)
# back démarré (mvn spring-boot:run), puis :
node scripts/test-roles.mjs             # matrice d'accès admin / rh / ahmed / mariem contre le vrai back (Node 18+)
```

## Dépannage de la connexion
Au démarrage (si `devtec.seed=true`), `AuthDataRepair` affiche dans la console du back un tableau **« DIAGNOSTIC DES COMPTES »** et répare, sans rien supprimer : comptes de démonstration absents, rôle faux, compte inactif, mot de passe différent, mots de passe en clair hérités de l'ancienne version (migrés en BCrypt).
1. Démarre le back, lis ce tableau : chaque compte de démonstration doit afficher `BCrypt OK (DevTec@2026)`.
2. `node scripts/diagnostic-login.mjs` teste réellement les 5 connexions et explique chaque échec.
3. Secours : exécute `docs/reparation-comptes.sql` dans MySQL Workbench.
Codes : **401** compte absent ou mot de passe différent · **403** compte désactivé ou mauvais espace · **500** erreur serveur (voir la console du back) · **« Serveur injoignable »** back non démarré.

## Règles métier
- Candidature acceptée jusqu'au dernier jour du délai ; décision RH possible après ce jour.
- Score = 80 pts (compétences pondérées) + 20 pts (niveau souhaité) ; seuil : `devtec.preselection.seuil` (70).
- Numéro de convention : `séquence(2 chiffres)-mois(1|6)-année`.
- Signatures : directeur général, puis mentor & stagiaire ; le suivi des tâches démarre une fois la convention active.

## Production
Définir `JWT_SECRET` (≥ 32 caractères), `devtec.seed=false`, `DDL_AUTO=validate`, `devtec.cors.origins`. Emails réels : décommenter `spring.mail.*`.
