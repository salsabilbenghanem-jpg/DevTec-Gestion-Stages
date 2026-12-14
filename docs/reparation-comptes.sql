-- ============================================================================
-- Réparation manuelle des comptes de connexion (alternative à la réparation automatique au démarrage)
-- Ne supprime aucune donnée. Mot de passe de tous les comptes de démonstration : DevTec@2026
-- Le hash ci-dessous est un vrai hash BCrypt (coût 10) de « DevTec@2026 », vérifié avec la bibliothèque bcrypt.
-- À exécuter dans MySQL Workbench, base gestion_stages, APRÈS un premier démarrage du back
-- (pour que Hibernate ait créé les colonnes role/actif et la table administrateur).
-- ============================================================================
USE gestion_stages;
SET @h = '$2a$10$EpZ8XPevb9s3HlfrH9wKTOEb3buVlAUhtgfsn3PPS.gTjTOG/yTCG';

-- 1) Comptes : création si absents, puis rôle / actif / mot de passe forcés
INSERT INTO compte (login, mdp, role, actif) SELECT 'admin',  @h, 'ADMIN',  1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM compte WHERE login = 'admin');
INSERT INTO compte (login, mdp, role, actif) SELECT 'rh',     @h, 'RH',     1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM compte WHERE login = 'rh');
INSERT INTO compte (login, mdp, role, actif) SELECT 'ahmed',  @h, 'MENTOR', 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM compte WHERE login = 'ahmed');
INSERT INTO compte (login, mdp, role, actif) SELECT 'mariem', @h, 'MENTOR', 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM compte WHERE login = 'mariem');
INSERT INTO compte (login, mdp, role, actif) SELECT 'karim',  @h, 'MENTOR', 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM compte WHERE login = 'karim');

UPDATE compte SET mdp = @h, actif = 1, role = 'ADMIN'  WHERE login = 'admin';
UPDATE compte SET mdp = @h, actif = 1, role = 'RH'     WHERE login = 'rh';
UPDATE compte SET mdp = @h, actif = 1, role = 'MENTOR' WHERE login IN ('ahmed', 'mariem', 'karim');

-- 2) Profils (créés seulement s'ils n'existent pas)
INSERT INTO administrateur (nom, prenom, adresse, email, telephone, idCompte)
  SELECT 'Mansour', 'Hela', 'Sfax', 'admin@devtec.tn', '20 100 100', c.idCompte FROM compte c
  WHERE c.login = 'admin' AND NOT EXISTS (SELECT 1 FROM administrateur a WHERE a.idCompte = c.idCompte);
INSERT INTO agentrh (nom, prenom, adresse, email, telephone, idCompte)
  SELECT 'Ayadi', 'Rania', 'Sfax', 'rh@devtec.tn', '20 200 200', c.idCompte FROM compte c
  WHERE c.login = 'rh' AND NOT EXISTS (SELECT 1 FROM agentrh a WHERE a.idCompte = c.idCompte);
INSERT INTO mentor (nom, prenom, adresse, email, telephone, specialite, idCompte)
  SELECT 'Ben Salem', 'Ahmed', 'Sfax', 'ahmed@devtec.tn', '21 300 300', 'Développement mobile', c.idCompte FROM compte c
  WHERE c.login = 'ahmed' AND NOT EXISTS (SELECT 1 FROM mentor m WHERE m.idCompte = c.idCompte);
INSERT INTO mentor (nom, prenom, adresse, email, telephone, specialite, idCompte)
  SELECT 'Trabelsi', 'Mariem', 'Sfax', 'mariem@devtec.tn', '21 300 300', 'Data', c.idCompte FROM compte c
  WHERE c.login = 'mariem' AND NOT EXISTS (SELECT 1 FROM mentor m WHERE m.idCompte = c.idCompte);
INSERT INTO mentor (nom, prenom, adresse, email, telephone, specialite, idCompte)
  SELECT 'Jlassi', 'Karim', 'Sfax', 'karim@devtec.tn', '21 300 300', 'Développement web', c.idCompte FROM compte c
  WHERE c.login = 'karim' AND NOT EXISTS (SELECT 1 FROM mentor m WHERE m.idCompte = c.idCompte);

-- 3) Vérification : chaque ligne doit afficher le bon rôle, actif = 1 et un profil
SELECT c.login, c.role, c.actif, LEFT(c.mdp, 7) AS debut_hash, LENGTH(c.mdp) AS longueur_hash,
       CASE WHEN EXISTS (SELECT 1 FROM administrateur a WHERE a.idCompte = c.idCompte) THEN 'ADMIN'
            WHEN EXISTS (SELECT 1 FROM agentrh a WHERE a.idCompte = c.idCompte) THEN 'RH'
            WHEN EXISTS (SELECT 1 FROM mentor m WHERE m.idCompte = c.idCompte) THEN 'MENTOR' ELSE 'AUCUN' END AS profil
FROM compte c ORDER BY c.login;
