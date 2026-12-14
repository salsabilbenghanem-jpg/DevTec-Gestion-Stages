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
import java.time.LocalDateTime;
import java.util.List;

/** Conventions de stage : numérotation, signatures, exemplaires. */
@Service
@RequiredArgsConstructor
@Transactional
public class ConventionService {
    private final ConventionStageRepository conventionRepo;
    private final CandidatureRepository candidatureRepo;
    private final TacheRepository tacheRepo;
    private final AvancementTacheRepository avancementRepo;
    private final MentorService mentorService;
    private final AppProperties props;

    /** Identifiant unique : numéro séquentiel - mois de recrutement - année (ex. 03-6-2026). */
    public static String formaterNumero(int sequence, int mois, int annee) {
        return String.format("%02d-%d-%d", sequence, mois, annee);
    }

    public ConventionDto creer(Integer idCandidature) {
        Candidature c = candidatureRepo.findById(idCandidature)
                .orElseThrow(() -> ApiException.notFound("Candidature introuvable."));
        if (c.getStatut() != StatutCandidature.RETENUE) {
            throw ApiException.badRequest("Seules les candidatures retenues peuvent faire l'objet d'une convention.");
        }
        if (conventionRepo.existsByCandidature_IdCandidature(idCandidature)) {
            throw ApiException.conflict("Une convention existe déjà pour cette candidature.");
        }
        ProjetStage p = c.getProjetStage();
        int mois = p.getMoisRecrutement();
        int annee = p.getAnneeRecrutement();
        Integer max = conventionRepo.maxSequence(mois, annee);
        int sequence = (max == null ? 0 : max) + 1;

        ConventionStage cs = new ConventionStage();
        cs.setNumero(formaterNumero(sequence, mois, annee));
        cs.setSequenceNum(sequence);
        cs.setMoisRecrutement(mois);
        cs.setAnneeRecrutement(annee);
        cs.setDateCreation(LocalDate.now());
        cs.setStatut(StatutConvention.PREPAREE);
        cs.setCandidature(c);
        cs = conventionRepo.save(cs);

        for (Tache t : tacheRepo.findByProjetStage_IdProjetOrderByIdTache(p.getIdProjet())) {
            AvancementTache a = new AvancementTache();
            a.setConvention(cs);
            a.setTache(t);
            avancementRepo.save(a);
        }
        return versDto(cs);
    }

    public List<ConventionDto> lister() {
        return conventionRepo.findAllByOrderByDateCreationDescNumeroDesc().stream().map(this::versDto).toList();
    }

    public ConventionDto get(String numero, String login, boolean estMentor) {
        ConventionStage cs = charger(numero);
        if (estMentor) verifierMentor(cs, login);
        return versDto(cs);
    }

    /** Le directeur général signe les conventions (transmises en deux exemplaires par le service RH). */
    public ConventionDto signerParDirecteur(String numero) {
        ConventionStage cs = charger(numero);
        if (cs.getStatut() != StatutConvention.PREPAREE) {
            throw ApiException.badRequest("Cette convention a déjà été signée par le directeur général.");
        }
        cs.setStatut(StatutConvention.SIGNEE_DG);
        cs.setDateSignatureDG(LocalDate.now());
        return versDto(cs);
    }

    /** Le mentor et le stagiaire signent les deux copies le premier jour du stage. */
    public ConventionDto confirmerSignatureParties(String numero, String login, boolean estMentor) {
        ConventionStage cs = charger(numero);
        if (estMentor) verifierMentor(cs, login);
        if (cs.getStatut() == StatutConvention.PREPAREE) {
            throw ApiException.badRequest("La convention doit d'abord être signée par le directeur général.");
        }
        if (cs.getStatut() == StatutConvention.ACTIVE) {
            throw ApiException.badRequest("Cette convention est déjà signée par toutes les parties.");
        }
        cs.setStatut(StatutConvention.ACTIVE);
        cs.setDateSignatureParties(LocalDate.now());
        return versDto(cs);
    }

    public void supprimer(String numero) {
        ConventionStage cs = charger(numero);
        if (cs.getStatut() != StatutConvention.PREPAREE) {
            throw ApiException.conflict("Une convention signée ne peut plus être supprimée.");
        }
        avancementRepo.deleteByConvention_Numero(numero);
        conventionRepo.delete(cs);
    }

    private ConventionStage charger(String numero) {
        return conventionRepo.findById(numero).orElseThrow(() -> ApiException.notFound("Convention introuvable."));
    }

    private void verifierMentor(ConventionStage cs, String login) {
        String loginMentor = cs.getCandidature().getProjetStage().getMentor().getCompte().getLogin();
        if (!loginMentor.equals(login)) throw ApiException.forbidden("Cette convention ne concerne pas l'un de vos stagiaires.");
    }

    // ------------------------------------------------------------ mapping
    public static int pourcentage(List<AvancementDto> avancements) {
        if (avancements.isEmpty()) return 0;
        long faites = avancements.stream().filter(a -> a.statut() == StatutTache.TERMINEE).count();
        return (int) Math.round(100.0 * faites / avancements.size());
    }

    public static AvancementDto versDto(AvancementTache a) {
        return new AvancementDto(a.getIdAvancement(), a.getTache().getIdTache(), a.getTache().getLibelle(),
                a.getStatut(), a.getDateMaj());
    }

    public ConventionDto versDto(ConventionStage cs) {
        Candidature c = cs.getCandidature();
        ProjetStage p = c.getProjetStage();
        List<AvancementDto> avancements = avancementRepo.findByConvention_NumeroOrderByTache_IdTache(cs.getNumero())
                .stream().map(ConventionService::versDto).toList();
        AppProperties.Entreprise e = props.entreprise();
        EntrepriseDto entreprise = (e == null) ? null
                : new EntrepriseDto(e.nom(), e.adresse(), e.horaires(), e.lieu(), e.directeur());
        return new ConventionDto(cs.getNumero(), cs.getDateCreation(), cs.getStatut(), cs.getDateSignatureDG(),
                cs.getDateSignatureParties(), entreprise,
                new StagiaireDto(c.getNom(), c.getPrenom(), c.getAdresse(), c.getEmail(), c.getTelephone(),
                        c.getNiveauEtudes().getNiveau()),
                new ProjetResume(p.getIdProjet(), p.getTitre(), p.getObjectifs(), p.getDateDebut(), p.getDateFin(),
                        ProjetService.dureeMois(p)),
                mentorService.versDto(p.getMentor()), avancements, pourcentage(avancements), c.getIdCandidature());
    }
}
