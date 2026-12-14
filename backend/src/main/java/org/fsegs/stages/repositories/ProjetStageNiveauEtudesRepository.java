package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.ProjetStageNiveauEtudes;
import org.fsegs.stages.entities.ProjetStageNiveauEtudesId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjetStageNiveauEtudesRepository extends JpaRepository<ProjetStageNiveauEtudes, ProjetStageNiveauEtudesId> {
    List<ProjetStageNiveauEtudes> findByProjetStage_IdProjet(Integer idProjet);
    void deleteByProjetStage_IdProjet(Integer idProjet);
}
