package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.CandidatureCompetence;
import org.fsegs.stages.entities.CandidatureCompetenceId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidatureCompetenceRepository extends JpaRepository<CandidatureCompetence, CandidatureCompetenceId> {
    List<CandidatureCompetence> findByCandidature_IdCandidature(Integer idCandidature);
    long countByCompetence_IdCompetence(Integer idCompetence);
}
