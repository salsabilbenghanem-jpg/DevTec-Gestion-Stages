package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fsegs.stages.enums.StatutConvention;

import java.time.LocalDate;

/**
 * Identifiant unique : numéro séquentiel - mois de recrutement (1 ou 6) - année. Ex. 03-6-2026.
 */
@Entity
@Table(name = "conventionstage",
       uniqueConstraints = @UniqueConstraint(name = "uk_convention_numero",
               columnNames = {"sequenceNum", "moisRecrutement", "anneeRecrutement"}))
@Getter @Setter @NoArgsConstructor
public class ConventionStage {
    @Id
    @Column(name = "numero", length = 30)
    private String numero;

    @Column(name = "sequenceNum", nullable = false)
    private Integer sequenceNum;

    @Column(name = "moisRecrutement", nullable = false)
    private Integer moisRecrutement;

    @Column(name = "anneeRecrutement", nullable = false)
    private Integer anneeRecrutement;

    @Column(name = "dateCreation", nullable = false)
    private LocalDate dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutConvention statut = StatutConvention.PREPAREE;

    /** Signature du directeur général (les conventions lui sont transmises en 2 exemplaires). */
    @Column(name = "dateSignatureDG")
    private LocalDate dateSignatureDG;

    /** Signature du mentor et du stagiaire le premier jour du stage. */
    @Column(name = "dateSignatureParties")
    private LocalDate dateSignatureParties;

    @OneToOne(optional = false)
    @JoinColumn(name = "idCandidature", nullable = false, unique = true)
    private Candidature candidature;
}
