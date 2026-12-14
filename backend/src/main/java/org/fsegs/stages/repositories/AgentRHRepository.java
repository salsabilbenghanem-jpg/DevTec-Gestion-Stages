package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.AgentRH;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentRHRepository extends JpaRepository<AgentRH, Integer> {
    Optional<AgentRH> findByCompte_IdCompte(Integer idCompte);
    Optional<AgentRH> findByCompte_Login(String login);
}
