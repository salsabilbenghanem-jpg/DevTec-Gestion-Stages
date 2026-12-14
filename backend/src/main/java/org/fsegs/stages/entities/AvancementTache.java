package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fsegs.stages.enums.StatutTache;

import java.time.LocalDateTime;

/** Suivi des progrès d'un stagiaire : état de chaque tâche du projet. */
@Entity
@Table(name = "avancementtache",
       uniqueConstraints = @UniqueConstraint(name = "uk_avancement", columnNames = {"numeroConvention", "idTache"}))
@Getter @Setter @NoArgsConstructor
public class AvancementTache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAvancement")
    private Integer idAvancement;

    @ManyToOne(optional = false)
    @JoinColumn(name = "numeroConvention", nullable = false)
    private ConventionStage convention;

    @ManyToOne(optional = false)
    @JoinColumn(name = "idTache", nullable = false)
    private Tache tache;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutTache statut = StatutTache.A_FAIRE;

    @Column(name = "dateMaj")
    private LocalDateTime dateMaj;
}
