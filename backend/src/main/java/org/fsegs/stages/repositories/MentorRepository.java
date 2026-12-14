package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Mentor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MentorRepository extends JpaRepository<Mentor, Integer> {
    Optional<Mentor> findByCompte_IdCompte(Integer idCompte);
    Optional<Mentor> findByCompte_Login(String login);
}
