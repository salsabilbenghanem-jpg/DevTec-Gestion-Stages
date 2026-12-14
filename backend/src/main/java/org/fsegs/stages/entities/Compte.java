package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fsegs.stages.enums.Role;

@Entity
@Table(name = "compte")
@Getter @Setter @NoArgsConstructor
public class Compte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCompte")
    private Integer idCompte;

    @Column(name = "login", nullable = false, unique = true, length = 50)
    private String login;

    /** Mot de passe haché (BCrypt). */
    @Column(name = "mdp", nullable = false, length = 255)
    private String mdp;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "actif", nullable = false)
    private boolean actif = true;
}
