package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "projetstage_niveauetudes")
@Getter @Setter @NoArgsConstructor
public class ProjetStageNiveauEtudes {
    @EmbeddedId
    private ProjetStageNiveauEtudesId id;

    @ManyToOne(optional = false)
    @MapsId("idProjet")
    @JoinColumn(name = "idProjet", nullable = false)
    private ProjetStage projetStage;

    @ManyToOne(optional = false)
    @MapsId("idNiveau")
    @JoinColumn(name = "idNiveau", nullable = false)
    private NiveauEtudes niveauEtudes;
}
