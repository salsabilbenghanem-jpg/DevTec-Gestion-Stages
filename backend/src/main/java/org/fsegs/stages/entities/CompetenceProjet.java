package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "competenceprojet")
@Getter @Setter @NoArgsConstructor
public class CompetenceProjet {
    @EmbeddedId
    private CompetenceProjetId id;

    @ManyToOne(optional = false)
    @MapsId("idProjet")
    @JoinColumn(name = "idProjet", nullable = false)
    private ProjetStage projetStage;

    @ManyToOne(optional = false)
    @MapsId("idCompetence")
    @JoinColumn(name = "idCompetence", nullable = false)
    private Competence competence;

    @Column(name = "poids", nullable = false)
    private Integer poids;
}
