package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tâche prédéfinie et réutilisable, proposée dans la liste déroulante du mentor (catalogue). */
@Entity
@Table(name = "modele_tache",
       uniqueConstraints = @UniqueConstraint(name = "uk_modele_tache_libelle", columnNames = {"libelle"}))
@Getter @Setter @NoArgsConstructor
public class ModeleTache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idModele")
    private Integer idModele;

    @Column(name = "libelle", nullable = false, length = 200)
    private String libelle;
}
