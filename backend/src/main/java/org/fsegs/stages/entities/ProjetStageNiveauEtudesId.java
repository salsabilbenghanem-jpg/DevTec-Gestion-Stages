package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import java.io.Serializable;

@Embeddable
@Getter @Setter @NoArgsConstructor @EqualsAndHashCode
public class ProjetStageNiveauEtudesId implements Serializable {
    @Column(name = "idProjet")
    private Integer idProjet;

    @Column(name = "idNiveau")
    private Integer idNiveau;
}
