package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.ConventionStage;
import org.fsegs.stages.enums.StatutConvention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConventionStageRepository extends JpaRepository<ConventionStage, String> {
    Optional<ConventionStage> findByCandidature_IdCandidature(Integer idCandidature);
    boolean existsByCandidature_IdCandidature(Integer idCandidature);
    List<ConventionStage> findAllByOrderByDateCreationDescNumeroDesc();
    List<ConventionStage> findByCandidature_ProjetStage_IdProjet(Integer idProjet);
    List<ConventionStage> findByCandidature_ProjetStage_Mentor_IdMentor(Integer idMentor);
    long countByStatut(StatutConvention statut);

    @Query("select coalesce(max(c.sequenceNum), 0) from ConventionStage c "
         + "where c.moisRecrutement = :mois and c.anneeRecrutement = :annee")
    Integer maxSequence(@Param("mois") Integer mois, @Param("annee") Integer annee);
}
