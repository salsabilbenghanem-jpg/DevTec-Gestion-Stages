package org.fsegs.stages.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "agentrh")
@Getter @Setter @NoArgsConstructor
public class AgentRH extends Personne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idAgentRH")
    private Integer idAgentRH;

    @OneToOne(optional = false)
    @JoinColumn(name = "idCompte", nullable = false, unique = true)
    private Compte compte;
}
