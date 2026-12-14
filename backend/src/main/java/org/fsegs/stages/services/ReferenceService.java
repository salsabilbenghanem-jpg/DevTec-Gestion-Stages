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

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ReferenceService {
    private final NiveauEtudesRepository niveauRepo;
    private final CompetenceRepository competenceRepo;
    private final CompetenceProjetRepository competenceProjetRepo;
    private final CandidatureCompetenceRepository ccRepo;
    private final MentorRepository mentorRepo;
    private final ProjetStageRepository projetRepo;

    public List<NiveauDto> niveaux() {
        return niveauRepo.findAll().stream()
                .sorted(Comparator.comparing(NiveauEtudes::getIdNiveau))
                .map(n -> new NiveauDto(n.getIdNiveau(), n.getNiveau()))
                .toList();
    }

    private CompetenceDto versDto(Competence c) {
        return new CompetenceDto(c.getIdCompetence(), c.getLibelle(),
                competenceProjetRepo.countByCompetence_IdCompetence(c.getIdCompetence()),
                ccRepo.countByCompetence_IdCompetence(c.getIdCompetence()));
    }

    public List<CompetenceDto> competences() {
        return competenceRepo.findAll().stream()
                .sorted(Comparator.comparing(c -> c.getLibelle().toLowerCase()))
                .map(this::versDto)
                .toList();
    }

    public ReferencesDto references() {
        return new ReferencesDto(niveaux(), competences());
    }

    public StatsPubliquesDto statsPubliques() {
        return new StatsPubliquesDto(
                projetRepo.countByPublieTrueAndDateLimiteCandidatureGreaterThanEqual(java.time.LocalDate.now()),
                mentorRepo.count(), competenceRepo.count());
    }

    public CompetenceDto creerCompetence(CompetenceRequest r) {
        String libelle = r.libelle().trim();
        if (competenceRepo.existsByLibelleIgnoreCase(libelle)) throw ApiException.conflict("Cette compétence existe déjà.");
        Competence c = new Competence();
        c.setLibelle(libelle);
        return versDto(competenceRepo.save(c));
    }

    public CompetenceDto modifierCompetence(Integer id, CompetenceRequest r) {
        Competence c = competenceRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compétence introuvable."));
        String libelle = r.libelle().trim();
        competenceRepo.findByLibelleIgnoreCase(libelle).ifPresent(autre -> {
            if (!autre.getIdCompetence().equals(id)) throw ApiException.conflict("Cette compétence existe déjà.");
        });
        c.setLibelle(libelle);
        return versDto(c);
    }

    public void supprimerCompetence(Integer id) {
        Competence c = competenceRepo.findById(id).orElseThrow(() -> ApiException.notFound("Compétence introuvable."));
        if (competenceProjetRepo.countByCompetence_IdCompetence(id) > 0 || ccRepo.countByCompetence_IdCompetence(id) > 0) {
            throw ApiException.conflict("Cette compétence est utilisée par des projets ou des candidatures.");
        }
        competenceRepo.delete(c);
    }
}
