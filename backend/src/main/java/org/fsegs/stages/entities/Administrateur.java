package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "administrateur")
@Getter @Setter @NoArgsConstructor
public class Administrateur extends Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAdmin")
    private Integer idAdmin;

    @OneToOne(optional = false)
    @JoinColumn(name = "idCompte", nullable = false, unique = true)
    private Compte compte;
}
