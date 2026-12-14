package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "niveauetudes")
@Getter @Setter @NoArgsConstructor
public class NiveauEtudes {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idNiveau")
    private Integer idNiveau;

    @Column(name = "niveau", nullable = false, unique = true, length = 50)
    private String niveau;
}
