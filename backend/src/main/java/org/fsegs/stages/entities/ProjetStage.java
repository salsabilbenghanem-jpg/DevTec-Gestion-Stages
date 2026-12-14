package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "projetstage")
@Getter @Setter @NoArgsConstructor
public class ProjetStage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idProjet")
    private Integer idProjet;

    @Column(name = "titre", nullable = false, length = 150)
    private String titre;

    @Column(name = "dateDebut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "dateFin", nullable = false)
    private LocalDate dateFin;

    /** Délai de réception des candidatures fixé par le service RH. */
    @Column(name = "dateLimiteCandidature", nullable = false)
    private LocalDate dateLimiteCandidature;

    /** Session de recrutement : 1 (janvier) ou 6 (juin). */
    @Column(name = "moisRecrutement", nullable = false)
    private Integer moisRecrutement;

    @Column(name = "anneeRecrutement", nullable = false)
    private Integer anneeRecrutement;

    /** Publié dans le catalogue des stages. */
    @Column(name = "publie", nullable = false)
    private boolean publie;

    @Column(name = "objectifs", columnDefinition = "TEXT")
    private String objectifs;

    @ManyToOne(optional = false)
    @JoinColumn(name = "idMentor", nullable = false)
    private Mentor mentor;
}
