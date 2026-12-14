package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.ProjetStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ProjetStageRepository extends JpaRepository<ProjetStage, Integer> {
    List<ProjetStage> findAllByOrderByDateLimiteCandidatureDesc();
    List<ProjetStage> findByPublieTrueOrderByDateLimiteCandidatureAsc();
    List<ProjetStage> findByMentor_IdMentorOrderByDateDebutDesc(Integer idMentor);
    boolean existsByMentor_IdMentor(Integer idMentor);
    long countByPublieTrueAndDateLimiteCandidatureGreaterThanEqual(LocalDate date);
    long countByPublieFalse();
}
