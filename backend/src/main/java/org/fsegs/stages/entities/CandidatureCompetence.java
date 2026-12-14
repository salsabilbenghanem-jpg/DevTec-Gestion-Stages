package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "candidature_competence")
@Getter @Setter @NoArgsConstructor
public class CandidatureCompetence {
    @EmbeddedId
    private CandidatureCompetenceId id;

    @ManyToOne(optional = false)
    @MapsId("idCandidature")
    @JoinColumn(name = "idCandidature", nullable = false)
    private Candidature candidature;

    @ManyToOne(optional = false)
    @MapsId("idCompetence")
    @JoinColumn(name = "idCompetence", nullable = false)
    private Competence competence;
}
