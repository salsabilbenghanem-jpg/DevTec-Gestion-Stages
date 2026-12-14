package org.fsegs.stages.repositories;

import org.fsegs.stages.entities.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationRepository extends JpaRepository<Evaluation, Integer> {
    List<Evaluation> findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc(String numero);
    List<Evaluation> findByConvention_Candidature_ProjetStage_Mentor_IdMentorOrderByDateEvaluationDescIdEvaluationDesc(Integer idMentor);
}
