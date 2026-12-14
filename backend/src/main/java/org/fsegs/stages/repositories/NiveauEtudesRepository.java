package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.NiveauEtudes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NiveauEtudesRepository extends JpaRepository<NiveauEtudes, Integer> {
    Optional<NiveauEtudes> findByNiveau(String niveau);
}
