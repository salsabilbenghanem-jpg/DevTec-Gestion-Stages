package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.CandidatureCv;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidatureCvRepository extends JpaRepository<CandidatureCv, Integer> {
    /** Projection : le nom seulement, sans charger le contenu du fichier. */
    interface Meta { String getNom(); }

    Optional<Meta> findMetaByIdCandidature(Integer idCandidature);
}
