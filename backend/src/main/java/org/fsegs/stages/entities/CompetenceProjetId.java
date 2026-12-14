package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import java.io.Serializable;

@Embeddable
@Getter @Setter @NoArgsConstructor @EqualsAndHashCode
public class CompetenceProjetId implements Serializable {
    @Column(name = "idProjet")
    private Integer idProjet;

    @Column(name = "idCompetence")
    private Integer idCompetence;
}
