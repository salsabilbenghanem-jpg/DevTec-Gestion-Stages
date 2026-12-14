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
public class MentorService {
    private final MentorRepository mentorRepo;
    private final ProjetStageRepository projetRepo;

    public MentorDto versDto(Mentor m) {
        List<String> projets = projetRepo.findByMentor_IdMentorOrderByDateDebutDesc(m.getIdMentor()).stream()
                .map(ProjetStage::getTitre).toList();
        return new MentorDto(m.getIdMentor(), m.getCompte().getIdCompte(), m.getNom(), m.getPrenom(), m.getAdresse(),
                m.getEmail(), m.getTelephone(), m.getSpecialite(), m.getCompte().getLogin(), projets);
    }

    public List<MentorDto> lister() {
        return mentorRepo.findAll().stream()
                .sorted(Comparator.comparing(Mentor::getNom).thenComparing(Mentor::getPrenom))
                .map(this::versDto).toList();
    }

    /** Le service RH gère les informations personnelles des utilisateurs. */
    public MentorDto modifier(Integer id, ProfilRequest r) {
        Mentor m = mentorRepo.findById(id).orElseThrow(() -> ApiException.notFound("Mentor introuvable."));
        PersonneRequest p = r.personne();
        PersonneUtil.appliquer(m, p.nom(), p.prenom(), p.adresse(), p.email(), p.telephone());
        if (r.specialite() != null && !r.specialite().isBlank()) m.setSpecialite(r.specialite().trim());
        return versDto(m);
    }
}
