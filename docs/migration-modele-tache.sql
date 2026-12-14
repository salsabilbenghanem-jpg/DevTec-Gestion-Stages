-- ============================================================================
-- Liste déroulante des tâches du mentor : une seule nouvelle table, aucune table existante modifiée.
-- Avec spring.jpa.hibernate.ddl-auto=update (réglage par défaut), Hibernate la crée tout seul au démarrage
-- et ModeleTacheInitializer y ajoute les tâches prédéfinies manquantes (jamais de suppression ni de modification).
-- Ce script ne sert qu'en ddl-auto=validate ou pour créer la table à la main.
-- ============================================================================
CREATE TABLE IF NOT EXISTS modele_tache (
    idModele  INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    libelle   VARCHAR(200) NOT NULL,
    CONSTRAINT uk_modele_tache_libelle UNIQUE (libelle)
) ENGINE = InnoDB;

-- Vérification : le catalogue prédéfini
SELECT idModele, libelle FROM modele_tache ORDER BY libelle;

-- Ce que voit le mentor dans la liste = catalogue + tâches déjà utilisées dans les projets (sans doublon)
SELECT libelle, 'prédéfinie' AS origine FROM modele_tache
UNION
SELECT DISTINCT libelle, 'déjà utilisée' FROM tache
WHERE LOWER(TRIM(libelle)) NOT IN (SELECT LOWER(TRIM(libelle)) FROM modele_tache)
ORDER BY libelle;
