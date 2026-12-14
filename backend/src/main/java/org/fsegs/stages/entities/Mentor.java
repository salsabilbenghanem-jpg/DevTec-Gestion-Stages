package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mentor")
@Getter @Setter @NoArgsConstructor
public class Mentor extends Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMentor")
    private Integer idMentor;

    @Column(name = "specialite", length = 100)
    private String specialite;

    @OneToOne(optional = false)
    @JoinColumn(name = "idCompte", nullable = false, unique = true)
    private Compte compte;
}
