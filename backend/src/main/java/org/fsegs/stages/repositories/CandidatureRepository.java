package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Candidature;
import org.fsegs.stages.enums.StatutCandidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CandidatureRepository extends JpaRepository<Candidature, Integer> {
    List<Candidature> findByProjetStage_IdProjet(Integer idProjet);
    List<Candidature> findTop6ByOrderByIdCandidatureDesc();
    boolean existsByEmailIgnoreCaseAndProjetStage_IdProjet(String email, Integer idProjet);
    long countByStatut(StatutCandidature statut);
    long countByProjetStage_IdProjet(Integer idProjet);
    long countByProjetStage_IdProjetAndStatut(Integer idProjet, StatutCandidature statut);
    boolean existsByProjetStage_IdProjet(Integer idProjet);

    @Query("select c.niveauEtudes.niveau, count(c) from Candidature c group by c.niveauEtudes.niveau")
    List<Object[]> countParNiveau();
}
