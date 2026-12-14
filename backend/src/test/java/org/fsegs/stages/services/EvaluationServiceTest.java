package org.fsegs.stages.services;

import org.fsegs.stages.dto.Dto.EvaluationDto;
import org.fsegs.stages.dto.Dto.EvaluationRequest;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.StatutConvention;
import org.fsegs.stages.enums.TypeEvaluation;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EvaluationServiceTest {
    @Mock EvaluationRepository evaluationRepo;
    @Mock ConventionStageRepository conventionRepo;
    @Mock MentorRepository mentorRepo;

    private EvaluationService service;
    private ConventionStage convention;

    private Mentor mentor(int id, String login) {
        Compte compte = new Compte();
        compte.setLogin(login);
        Mentor m = new Mentor();
        m.setIdMentor(id);
        m.setCompte(compte);
        return m;
    }

    @BeforeEach
    void init() {
        service = new EvaluationService(evaluationRepo, conventionRepo, mentorRepo);
        Mentor ahmed = mentor(1, "ahmed");
        Mentor mariem = mentor(2, "mariem");
        when(mentorRepo.findByCompte_Login("ahmed")).thenReturn(Optional.of(ahmed));
        when(mentorRepo.findByCompte_Login("mariem")).thenReturn(Optional.of(mariem));

        ProjetStage projet = new ProjetStage();
        projet.setIdProjet(10);
        projet.setTitre("Application mobile");
        projet.setMentor(ahmed);                       // le projet est encadré par ahmed
        Candidature c = new Candidature();
        c.setNom("Ben Salah");
        c.setPrenom("Sirine");
        c.setProjetStage(projet);
        convention = new ConventionStage();
        convention.setNumero("01-1-2027");
        convention.setStatut(StatutConvention.ACTIVE);
        convention.setCandidature(c);
        when(conventionRepo.findById("01-1-2027")).thenReturn(Optional.of(convention));
        when(evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc("01-1-2027")).thenReturn(List.of());
        when(evaluationRepo.save(any(Evaluation.class))).thenAnswer(i -> {
            Evaluation e = i.getArgument(0);
            e.setIdEvaluation(5);
            return e;
        });
    }

    private EvaluationRequest hebdo(Integer semaine) {
        return new EvaluationRequest(TypeEvaluation.HEBDOMADAIRE, semaine, 4, 4, 5, 5, "Très bon début.", "Curiosité", null, null);
    }

    private EvaluationRequest finale() {
        return new EvaluationRequest(TypeEvaluation.FINALE, null, 5, 5, 5, 5, "Excellent stage.", null, null, null);
    }

    private Evaluation existante(TypeEvaluation type, Integer semaine, int id) {
        Evaluation e = new Evaluation();
        e.setIdEvaluation(id);
        e.setTypeEvaluation(type);
        e.setNumeroSemaine(semaine);
        return e;
    }

    private ApiException erreur(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("ApiException attendue");
    }

    @Test
    @DisplayName("La note globale est la moyenne des 4 critères ramenée sur 20")
    void calculNote() {
        assertThat(EvaluationService.calculerNote(5, 5, 5, 5)).isEqualTo(20.0);
        assertThat(EvaluationService.calculerNote(4, 4, 5, 5)).isEqualTo(18.0);
        assertThat(EvaluationService.calculerNote(3, 4, 2, 5)).isEqualTo(14.0);
        assertThat(EvaluationService.calculerNote(1, 1, 1, 1)).isEqualTo(4.0);
    }

    @Test
    @DisplayName("Le mentor du projet peut évaluer son stagiaire")
    void creationValide() {
        EvaluationDto dto = service.creer("ahmed", "01-1-2027", hebdo(1));
        assertThat(dto.id()).isEqualTo(5);
        assertThat(dto.noteGlobale()).isEqualTo(18.0);
        assertThat(dto.prenomStagiaire()).isEqualTo("Sirine");
        assertThat(dto.dateEvaluation()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("Un autre mentor n'a pas accès à ce stagiaire (403)")
    void autreMentorRefuse() {
        ApiException e = erreur(() -> service.creer("mariem", "01-1-2027", hebdo(1)));
        assertThat(e.getStatus().value()).isEqualTo(403);
        verify(evaluationRepo, never()).save(any());
    }

    @Test
    @DisplayName("Pas d'évaluation tant que la convention n'est pas signée par toutes les parties")
    void conventionNonActive() {
        convention.setStatut(StatutConvention.SIGNEE_DG);
        ApiException e = erreur(() -> service.creer("ahmed", "01-1-2027", hebdo(1)));
        assertThat(e.getMessage()).contains("signée");
    }

    @Test
    @DisplayName("Une seule évaluation par semaine")
    void doublonSemaine() {
        when(evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc("01-1-2027"))
                .thenReturn(List.of(existante(TypeEvaluation.HEBDOMADAIRE, 2, 1)));
        ApiException e = erreur(() -> service.creer("ahmed", "01-1-2027", hebdo(2)));
        assertThat(e.getStatus().value()).isEqualTo(409);
        assertThat(service.creer("ahmed", "01-1-2027", hebdo(3)).numeroSemaine()).isEqualTo(3);
    }

    @Test
    @DisplayName("L'évaluation finale n'existe qu'une fois")
    void doublonFinale() {
        when(evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc("01-1-2027"))
                .thenReturn(List.of(existante(TypeEvaluation.FINALE, null, 1)));
        ApiException e = erreur(() -> service.creer("ahmed", "01-1-2027", finale()));
        assertThat(e.getStatus().value()).isEqualTo(409);
    }

    @Test
    @DisplayName("Une évaluation hebdomadaire doit indiquer sa semaine")
    void semaineObligatoire() {
        ApiException e = erreur(() -> service.creer("ahmed", "01-1-2027", hebdo(null)));
        assertThat(e.getMessage()).contains("semaine");
    }

    @Test
    @DisplayName("La date d'évaluation ne peut pas être dans le futur")
    void dateFuture() {
        EvaluationRequest r = new EvaluationRequest(TypeEvaluation.HEBDOMADAIRE, 1, 4, 4, 4, 4, "Ok", null, null, LocalDate.now().plusDays(3));
        ApiException e = erreur(() -> service.creer("ahmed", "01-1-2027", r));
        assertThat(e.getMessage()).contains("futur");
    }

    @Test
    @DisplayName("Lecture des évaluations : le RH voit tout, un autre mentor est refusé")
    void lecture() {
        convention.getCandidature().getProjetStage().getMentor().getCompte().setLogin("ahmed");
        assertThat(service.pourConvention("01-1-2027", "rh", false)).isEmpty();
        assertThat(service.pourConvention("01-1-2027", "ahmed", true)).isEmpty();
        ApiException e = erreur(() -> service.pourConvention("01-1-2027", "mariem", true));
        assertThat(e.getStatus().value()).isEqualTo(403);
    }
}
