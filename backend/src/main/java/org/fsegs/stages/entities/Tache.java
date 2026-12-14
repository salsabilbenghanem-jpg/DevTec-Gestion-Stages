package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tache")
@Getter @Setter @NoArgsConstructor
public class Tache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idTache")
    private Integer idTache;

    @Column(name = "libelle", nullable = false, length = 200)
    private String libelle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "idProjet", nullable = false)
    private ProjetStage projetStage;
}
