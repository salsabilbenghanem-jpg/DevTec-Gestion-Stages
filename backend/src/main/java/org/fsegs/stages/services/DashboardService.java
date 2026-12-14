package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {
    private final ProjetStageRepository projetRepo;
    private final CandidatureRepository candidatureRepo;
    private final ConventionStageRepository conventionRepo;
    private final MentorRepository mentorRepo;
    private final NiveauEtudesRepository niveauRepo;
    private final CandidatureService candidatureService;

    public DashboardDto donnees() {
        LocalDate aujourdhui = LocalDate.now();
        List<Candidature> toutes = candidatureRepo.findAll();
        long aExaminer = toutes.stream()
                .filter(c -> c.getStatut() == StatutCandidature.EN_EXAMEN
                        && aujourdhui.isAfter(c.getProjetStage().getDateLimiteCandidature())).count();
        long sansConvention = toutes.stream()
                .filter(c -> c.getStatut() == StatutCandidature.RETENUE
                        && !conventionRepo.existsByCandidature_IdCandidature(c.getIdCandidature())).count();

        Map<String, Long> parNiveau = new LinkedHashMap<>();
        niveauRepo.findAll().stream().sorted(Comparator.comparing(NiveauEtudes::getIdNiveau))
                .forEach(n -> parNiveau.put(n.getNiveau(), 0L));
        for (Object[] ligne : candidatureRepo.countParNiveau()) {
            parNiveau.put((String) ligne[0], ((Number) ligne[1]).longValue());
        }

        List<ProjetStage> projets = projetRepo.findAll();
        List<ProjetStat> parProjet = projets.stream()
                .map(p -> new ProjetStat(p.getIdProjet(), p.getTitre(),
                        candidatureRepo.countByProjetStage_IdProjet(p.getIdProjet()),
                        candidatureRepo.countByProjetStage_IdProjetAndStatut(p.getIdProjet(), StatutCandidature.RETENUE)))
                .sorted(Comparator.comparing(ProjetStat::candidatures, Comparator.reverseOrder()))
                .limit(6).toList();

        List<EcheanceDto> echeances = projets.stream()
                .filter(p -> p.isPublie() && !aujourdhui.isAfter(p.getDateLimiteCandidature()))
                .sorted(Comparator.comparing(ProjetStage::getDateLimiteCandidature))
                .limit(5)
                .map(p -> new EcheanceDto(p.getIdProjet(), p.getTitre(), p.getDateLimiteCandidature(),
                        ChronoUnit.DAYS.between(aujourdhui, p.getDateLimiteCandidature())))
                .toList();

        List<CandidatureDto> dernieres = candidatureRepo.findTop6ByOrderByIdCandidatureDesc().stream()
                .map(candidatureService::versDto).toList();

        return new DashboardDto(projets.size(),
                projetRepo.countByPublieTrueAndDateLimiteCandidatureGreaterThanEqual(aujourdhui),
                toutes.size(),
                candidatureRepo.countByStatut(StatutCandidature.EN_EXAMEN),
                candidatureRepo.countByStatut(StatutCandidature.RETENUE),
                candidatureRepo.countByStatut(StatutCandidature.REFUSEE),
                conventionRepo.count(), conventionRepo.countByStatut(StatutConvention.ACTIVE), mentorRepo.count(),
                aExaminer, sansConvention,
                conventionRepo.countByStatut(StatutConvention.PREPAREE) + conventionRepo.countByStatut(StatutConvention.SIGNEE_DG),
                projetRepo.countByPublieFalse(), parNiveau, parProjet, dernieres, echeances);
    }
}
