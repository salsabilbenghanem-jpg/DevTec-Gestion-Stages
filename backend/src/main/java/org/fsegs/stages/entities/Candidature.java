package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fsegs.stages.enums.StatutCandidature;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Une candidature = les informations personnelles du candidat + son dossier pour un projet. */
@Entity
@Table(name = "candidature",
       uniqueConstraints = @UniqueConstraint(name = "uk_candidature_email_projet", columnNames = {"email", "idProjet"}))
@Getter @Setter @NoArgsConstructor
public class Candidature extends Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCandidature")
    private Integer idCandidature;

    @Column(name = "dateCandidature", nullable = false)
    private LocalDate dateCandidature;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 50)
    private StatutCandidature statut = StatutCandidature.EN_EXAMEN;

    /** Score 0-100 calculé à la soumission (compétences pondérées + niveau d'études). */
    @Column(name = "score", nullable = false)
    private Integer score = 0;

    @Column(name = "dateEmailAcceptation")
    private LocalDateTime dateEmailAcceptation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "idProjet", nullable = false)
    private ProjetStage projetStage;

    @ManyToOne(optional = false)
    @JoinColumn(name = "idNiveau", nullable = false)
    private NiveauEtudes niveauEtudes;
}
