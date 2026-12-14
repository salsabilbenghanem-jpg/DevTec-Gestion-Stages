package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Administrateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdministrateurRepository extends JpaRepository<Administrateur, Integer> {
    Optional<Administrateur> findByCompte_IdCompte(Integer idCompte);
    Optional<Administrateur> findByCompte_Login(String login);
}
