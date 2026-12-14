package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fsegs.stages.enums.TypeEvaluation;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Évaluation d'un stagiaire par son mentor (annexe 2 : « évaluations hebdomadaires et finales »).
 * Quatre critères notés de 1 à 5 ; la note globale est ramenée sur 20.
 */
@Entity
@Table(name = "evaluation")
@Getter @Setter @NoArgsConstructor
public class Evaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEvaluation")
    private Integer idEvaluation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "numeroConvention", nullable = false)
    private ConventionStage convention;

    @Enumerated(EnumType.STRING)
    @Column(name = "typeEvaluation", nullable = false, length = 20)
    private TypeEvaluation typeEvaluation;

    /** Semaine du stage (1, 2, 3...) pour une évaluation hebdomadaire ; vide pour l'évaluation finale. */
    @Column(name = "numeroSemaine")
    private Integer numeroSemaine;

    @Column(name = "dateEvaluation", nullable = false)
    private LocalDate dateEvaluation;

    @Column(name = "noteTechnique", nullable = false)
    private Integer noteTechnique;

    @Column(name = "noteAutonomie", nullable = false)
    private Integer noteAutonomie;

    @Column(name = "noteCommunication", nullable = false)
    private Integer noteCommunication;

    @Column(name = "notePonctualite", nullable = false)
    private Integer notePonctualite;

    /** Note globale sur 20. */
    @Column(name = "noteGlobale", nullable = false)
    private Double noteGlobale;

    @Column(name = "commentaire", nullable = false, columnDefinition = "TEXT")
    private String commentaire;

    @Column(name = "pointsForts", columnDefinition = "TEXT")
    private String pointsForts;

    @Column(name = "axesAmelioration", columnDefinition = "TEXT")
    private String axesAmelioration;

    @Column(name = "creeLe", nullable = false)
    private LocalDateTime creeLe;
}
