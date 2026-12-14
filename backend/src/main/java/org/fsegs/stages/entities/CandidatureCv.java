package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** CV déposé (facultatif) avec une candidature. Table séparée pour ne pas charger le fichier dans les listes. */
@Entity
@Table(name = "candidature_cv")
@Getter @Setter @NoArgsConstructor
public class CandidatureCv {
    @Id
    @Column(name = "idCandidature")
    private Integer idCandidature;

    @Column(name = "nom", nullable = false, length = 255)
    private String nom;

    @Column(name = "typeMime", nullable = false, length = 120)
    private String typeMime;

    @Lob
    @Column(name = "contenu", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] contenu;

    @Column(name = "dateDepot", nullable = false)
    private LocalDateTime dateDepot;
}
