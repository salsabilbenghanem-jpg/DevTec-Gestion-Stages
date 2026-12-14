package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "competence")
@Getter @Setter @NoArgsConstructor
public class Competence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCompetence")
    private Integer idCompetence;

    @Column(name = "libelle", nullable = false, unique = true, length = 100)
    private String libelle;
}
