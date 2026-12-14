package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.CompetenceProjet;
import org.fsegs.stages.entities.CompetenceProjetId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompetenceProjetRepository extends JpaRepository<CompetenceProjet, CompetenceProjetId> {
    List<CompetenceProjet> findByProjetStage_IdProjet(Integer idProjet);
    void deleteByProjetStage_IdProjet(Integer idProjet);
    long countByCompetence_IdCompetence(Integer idCompetence);
}
