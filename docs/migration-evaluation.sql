-- ============================================================================
-- Changements de base de données de la version « Espace Mentor »
-- Aucune table n'est supprimée, aucune donnée n'est modifiée ni réinitialisée.
-- ============================================================================
-- Avec spring.jpa.hibernate.ddl-auto=update (réglage par défaut du projet), Hibernate crée cette table
-- tout seul au démarrage : ce script ne sert que si tu travailles en ddl-auto=validate ou si tu préfères
-- la créer à la main.

CREATE TABLE IF NOT EXISTS evaluation (
    idEvaluation       INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    numeroConvention   VARCHAR(30)  NOT NULL,
    typeEvaluation     VARCHAR(20)  NOT NULL,           -- HEBDOMADAIRE | FINALE
    numeroSemaine      INT          NULL,               -- semaine du stage (vide pour la finale)
    dateEvaluation     DATE         NOT NULL,
    noteTechnique      INT          NOT NULL,           -- 1 à 5
    noteAutonomie      INT          NOT NULL,
    noteCommunication  INT          NOT NULL,
    notePonctualite    INT          NOT NULL,
    noteGlobale        DOUBLE       NOT NULL,           -- sur 20
    commentaire        TEXT         NOT NULL,
    pointsForts        TEXT         NULL,
    axesAmelioration   TEXT         NULL,
    creeLe             DATETIME(6)  NOT NULL,
    CONSTRAINT fk_evaluation_convention FOREIGN KEY (numeroConvention) REFERENCES conventionstage (numero)
) ENGINE = InnoDB;

-- Rôle MENTOR des comptes ahmed et mariem.
-- Fait automatiquement à chaque démarrage par MentorSpaceInitializer ; équivalent manuel, au besoin :
UPDATE compte SET role = 'MENTOR' WHERE login IN ('ahmed', 'mariem');

-- Vérification
SELECT c.login, c.role, c.actif, m.prenom, m.nom, m.specialite
FROM compte c LEFT JOIN mentor m ON m.idCompte = c.idCompte
WHERE c.login IN ('ahmed', 'mariem');
