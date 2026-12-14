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
import java.util.Objects;

/** Évaluations hebdomadaires et finales des stagiaires, réalisées par leur mentor. */
@Service
@RequiredArgsConstructor
@Transactional
public class EvaluationService {
    private final EvaluationRepository evaluationRepo;
    private final ConventionStageRepository conventionRepo;
    private final MentorRepository mentorRepo;

    /** Moyenne des quatre critères (1 à 5) ramenée sur 20, arrondie au dixième. */
    public static double calculerNote(int technique, int autonomie, int communication, int ponctualite) {
        double moyenne = (technique + autonomie + communication + ponctualite) / 4.0;
        return Math.round(moyenne * 4.0 * 10.0) / 10.0;
    }

    private Mentor mentor(String login) {
        return mentorRepo.findByCompte_Login(login).orElseThrow(() -> ApiException.forbidden("Espace réservé aux mentors."));
    }

    private ConventionStage conventionDuMentor(String numero, Mentor m) {
        ConventionStage cs = conventionRepo.findById(numero).orElseThrow(() -> ApiException.notFound("Convention introuvable."));
        Integer idMentor = cs.getCandidature().getProjetStage().getMentor().getIdMentor();
        if (!idMentor.equals(m.getIdMentor())) throw ApiException.forbidden("Ce stagiaire n'est pas encadré par vous.");
        return cs;
    }

    private Evaluation chargerDuMentor(Integer id, Mentor m) {
        Evaluation e = evaluationRepo.findById(id).orElseThrow(() -> ApiException.notFound("Évaluation introuvable."));
        conventionDuMentor(e.getConvention().getNumero(), m);
        return e;
    }

    // ------------------------------------------------------------ écriture
    public EvaluationDto creer(String login, String numero, EvaluationRequest r) {
        Mentor m = mentor(login);
        ConventionStage cs = conventionDuMentor(numero, m);
        if (cs.getStatut() != StatutConvention.ACTIVE) {
            throw ApiException.badRequest("Le stage n'a pas démarré : la convention doit d'abord être signée par toutes les parties.");
        }
        verifierRegles(cs, r, null);
        Evaluation e = new Evaluation();
        e.setConvention(cs);
        e.setCreeLe(LocalDateTime.now());
        appliquer(e, r);
        return versDto(evaluationRepo.save(e));
    }

    public EvaluationDto modifier(String login, Integer id, EvaluationRequest r) {
        Evaluation e = chargerDuMentor(id, mentor(login));
        verifierRegles(e.getConvention(), r, e);
        appliquer(e, r);
        return versDto(e);
    }

    public void supprimer(String login, Integer id) {
        evaluationRepo.delete(chargerDuMentor(id, mentor(login)));
    }

    private void verifierRegles(ConventionStage cs, EvaluationRequest r, Evaluation existante) {
        LocalDate date = (r.dateEvaluation() == null) ? LocalDate.now() : r.dateEvaluation();
        if (date.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("La date de l'évaluation ne peut pas être dans le futur.");
        }
        List<Evaluation> deja = evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc(cs.getNumero());
        if (r.type() == TypeEvaluation.HEBDOMADAIRE) {
            if (r.numeroSemaine() == null) throw ApiException.badRequest("Indiquez le numéro de la semaine évaluée.");
            boolean doublon = deja.stream().anyMatch(x -> x.getTypeEvaluation() == TypeEvaluation.HEBDOMADAIRE
                    && Objects.equals(x.getNumeroSemaine(), r.numeroSemaine())
                    && (existante == null || !x.getIdEvaluation().equals(existante.getIdEvaluation())));
            if (doublon) throw ApiException.conflict("Une évaluation existe déjà pour la semaine " + r.numeroSemaine() + ".");
        } else {
            boolean doublon = deja.stream().anyMatch(x -> x.getTypeEvaluation() == TypeEvaluation.FINALE
                    && (existante == null || !x.getIdEvaluation().equals(existante.getIdEvaluation())));
            if (doublon) throw ApiException.conflict("L'évaluation finale de ce stagiaire existe déjà.");
        }
    }

    private void appliquer(Evaluation e, EvaluationRequest r) {
        e.setTypeEvaluation(r.type());
        e.setNumeroSemaine(r.type() == TypeEvaluation.HEBDOMADAIRE ? r.numeroSemaine() : null);
        e.setDateEvaluation(r.dateEvaluation() == null ? LocalDate.now() : r.dateEvaluation());
        e.setNoteTechnique(r.noteTechnique());
        e.setNoteAutonomie(r.noteAutonomie());
        e.setNoteCommunication(r.noteCommunication());
        e.setNotePonctualite(r.notePonctualite());
        e.setNoteGlobale(calculerNote(r.noteTechnique(), r.noteAutonomie(), r.noteCommunication(), r.notePonctualite()));
        e.setCommentaire(r.commentaire().trim());
        e.setPointsForts(PersonneUtil.videEnNull(r.pointsForts()));
        e.setAxesAmelioration(PersonneUtil.videEnNull(r.axesAmelioration()));
    }

    // ------------------------------------------------------------ lecture
    public List<EvaluationDto> lister(String login) {
        Mentor m = mentor(login);
        return evaluationRepo.findByConvention_Candidature_ProjetStage_Mentor_IdMentorOrderByDateEvaluationDescIdEvaluationDesc(m.getIdMentor())
                .stream().map(this::versDto).toList();
    }

    /** Lecture pour le RH/admin (tout) ou pour le mentor concerné (ses stagiaires seulement). */
    public List<EvaluationDto> pourConvention(String numero, String login, boolean estMentor) {
        ConventionStage cs = conventionRepo.findById(numero).orElseThrow(() -> ApiException.notFound("Convention introuvable."));
        if (estMentor) {
            String loginMentor = cs.getCandidature().getProjetStage().getMentor().getCompte().getLogin();
            if (!loginMentor.equals(login)) throw ApiException.forbidden("Cette convention ne concerne pas l'un de vos stagiaires.");
        }
        return evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc(numero)
                .stream().map(this::versDto).toList();
    }

    public EvaluationDto versDto(Evaluation e) {
        Candidature c = e.getConvention().getCandidature();
        return new EvaluationDto(e.getIdEvaluation(), e.getConvention().getNumero(), c.getNom(), c.getPrenom(),
                c.getProjetStage().getTitre(), e.getTypeEvaluation(), e.getNumeroSemaine(), e.getDateEvaluation(),
                e.getNoteTechnique(), e.getNoteAutonomie(), e.getNoteCommunication(), e.getNotePonctualite(),
                e.getNoteGlobale(), e.getCommentaire(), e.getPointsForts(), e.getAxesAmelioration());
    }
}
