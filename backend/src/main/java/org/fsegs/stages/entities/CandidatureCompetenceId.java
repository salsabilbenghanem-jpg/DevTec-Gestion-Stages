package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import java.io.Serializable;

@Embeddable
@Getter @Setter @NoArgsConstructor @EqualsAndHashCode
public class CandidatureCompetenceId implements Serializable {
    @Column(name = "idCandidature")
    private Integer idCandidature;

    @Column(name = "idCompetence")
    private Integer idCompetence;
}
