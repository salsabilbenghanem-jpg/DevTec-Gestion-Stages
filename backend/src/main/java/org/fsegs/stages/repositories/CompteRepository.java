package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Compte;
import org.fsegs.stages.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompteRepository extends JpaRepository<Compte, Integer> {
    Optional<Compte> findByLogin(String login);
    boolean existsByLoginIgnoreCase(String login);
    long countByRoleAndActifTrue(Role role);
}
