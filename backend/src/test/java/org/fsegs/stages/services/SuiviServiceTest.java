package org.fsegs.stages.services;

import org.fsegs.stages.dto.Dto.AvancementDto;
import org.fsegs.stages.dto.Dto.CompetenceReq;
import org.fsegs.stages.dto.Dto.ProjetRequest;
import org.fsegs.stages.dto.Dto.TacheReq;
import org.fsegs.stages.dto.Dto.SuiviStagiaireDto;
import org.fsegs.stages.dto.Dto.TacheDto;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.StatutConvention;
import org.fsegs.stages.enums.StatutTache;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Isolation entre mentors et calculs du suivi (espace mentor). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SuiviServiceTest {
    @Mock MentorRepository mentorRepo;
    @Mock ProjetStageRepository projetRepo;
    @Mock ConventionStageRepository conventionRepo;
    @Mock AvancementTacheRepository avancementRepo;
    @Mock TacheRepository tacheRepo;
    @Mock EvaluationRepository evaluationRepo;
    @Mock ProjetService projetService;
    @Mock MentorService mentorService;
    @Mock EvaluationService evaluationService;

    private SuiviService service;
    private ProjetStage projet;
    private ConventionStage convention;

    private Mentor mentor(int id, String login) {
        Compte compte = new Compte();
        compte.setLogin(login);
        Mentor m = new Mentor();
        m.setIdMentor(id);
        m.setCompte(compte);
        return m;
    }

    private ApiException erreur(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("ApiException attendue");
    }

    @BeforeEach
    void init() {
        service = new SuiviService(mentorRepo, projetRepo, conventionRepo, avancementRepo, tacheRepo, evaluationRepo,
                projetService, mentorService, evaluationService);
        when(mentorRepo.findByCompte_Login("ahmed")).thenReturn(Optional.of(mentor(1, "ahmed")));
        when(mentorRepo.findByCompte_Login("mariem")).thenReturn(Optional.of(mentor(2, "mariem")));

        projet = new ProjetStage();
        projet.setIdProjet(10);
        projet.setTitre("Application mobile");
        projet.setMentor(mentor(1, "ahmed"));
        projet.setDateDebut(LocalDate.now().minusDays(50));
        projet.setDateFin(LocalDate.now().plusDays(50));
        NiveauEtudes niveau = new NiveauEtudes();
        niveau.setNiveau("Licence");
        Candidature c = new Candidature();
        c.setNom("Ben Salah");
        c.setPrenom("Sirine");
        c.setEmail("sirine@mail.tn");
        c.setProjetStage(projet);
        c.setNiveauEtudes(niveau);
        convention = new ConventionStage();
        convention.setNumero("01-1-2027");
        convention.setStatut(StatutConvention.ACTIVE);
        convention.setCandidature(c);
        when(conventionRepo.findById("01-1-2027")).thenReturn(Optional.of(convention));
        when(evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc("01-1-2027")).thenReturn(List.of());
    }

    private List<AvancementTache> taches(int total, int terminees) {
        List<AvancementTache> liste = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            Tache t = new Tache();
            t.setIdTache(i + 1);
            t.setLibelle("Tâche " + (i + 1));
            AvancementTache a = new AvancementTache();
            a.setIdAvancement(i + 1);
            a.setConvention(convention);
            a.setTache(t);
            a.setStatut(i < terminees ? StatutTache.TERMINEE : StatutTache.A_FAIRE);
            liste.add(a);
        }
        return liste;
    }

    @Test
    @DisplayName("Un mentor propose un projet : il en est le mentor et le projet n'est pas publié")
    void mentorProposeProjet() {
        ProjetRequest r = new ProjetRequest("Application web", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30),
                LocalDate.of(2026, 12, 20), 1, 2027, "Objectifs", 2 /* ignoré */, List.of(1),
                List.of(new CompetenceReq(1, 5)), List.of(new TacheReq(null, "Maquettes")), true /* ignoré */);
        service.proposerProjet("ahmed", r);
        ArgumentCaptor<ProjetRequest> captor = ArgumentCaptor.forClass(ProjetRequest.class);
        verify(projetService).creer(captor.capture());
        assertThat(captor.getValue().idMentor()).isEqualTo(1);        // le mentor connecté (ahmed), pas celui de la requête
        assertThat(captor.getValue().publie()).isFalse();             // la publication reste au service RH
        assertThat(captor.getValue().titre()).isEqualTo("Application web");
    }

    @Test
    @DisplayName("Un login qui n'est pas mentor ne peut pas proposer de projet")
    void proposerProjetSansProfilMentor() {
        ProjetRequest r = new ProjetRequest("X", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30),
                LocalDate.of(2026, 12, 20), 1, 2027, "O", 1, List.of(1),
                List.of(new CompetenceReq(1, 5)), List.of(new TacheReq(null, "T")), false);
        erreur(() -> service.proposerProjet("inconnu", r));
        verify(projetService, never()).creer(any());
    }

    @Test
    @DisplayName("Un mentor ne modifie pas l'avancement du stagiaire d'un autre mentor (403)")
    void majStatutAutreMentor() {
        AvancementTache a = taches(2, 0).get(0);
        when(avancementRepo.findById(1)).thenReturn(Optional.of(a));
        assertThat(erreur(() -> service.majStatut("mariem", 1, StatutTache.TERMINEE)).getStatus().value()).isEqualTo(403);
        service.majStatut("ahmed", 1, StatutTache.TERMINEE);
        assertThat(a.getStatut()).isEqualTo(StatutTache.TERMINEE);
        assertThat(a.getDateMaj()).isNotNull();
    }

    @Test
    @DisplayName("Le suivi ne démarre qu'une fois la convention signée par toutes les parties")
    void majStatutConventionNonActive() {
        convention.setStatut(StatutConvention.SIGNEE_DG);
        when(avancementRepo.findById(1)).thenReturn(Optional.of(taches(1, 0).get(0)));
        assertThat(erreur(() -> service.majStatut("ahmed", 1, StatutTache.EN_COURS)).getStatus().value()).isEqualTo(400);
    }

    @Test
    @DisplayName("Le détail d'un stagiaire est refusé à un autre mentor")
    void detailAutreMentor() {
        when(avancementRepo.findByConvention_NumeroOrderByTache_IdTache("01-1-2027")).thenReturn(taches(2, 1));
        assertThat(erreur(() -> service.stagiaire("mariem", "01-1-2027")).getStatus().value()).isEqualTo(403);
        assertThat(service.stagiaire("ahmed", "01-1-2027").suivi().pourcentage()).isEqualTo(50);
    }

    @Test
    @DisplayName("Une nouvelle tâche est ajoutée à chaque stagiaire du projet")
    void ajoutTache() {
        when(projetRepo.findById(10)).thenReturn(Optional.of(projet));
        when(tacheRepo.save(any(Tache.class))).thenAnswer(i -> {
            Tache t = i.getArgument(0);
            t.setIdTache(99);
            return t;
        });
        when(conventionRepo.findByCandidature_ProjetStage_IdProjet(10)).thenReturn(List.of(convention, new ConventionStage()));

        TacheDto dto = service.ajouterTache("ahmed", 10, "  Déploiement  ");

        assertThat(dto.libelle()).isEqualTo("Déploiement");
        verify(avancementRepo, times(2)).save(any(AvancementTache.class));
        assertThat(erreur(() -> service.ajouterTache("mariem", 10, "Intrus")).getStatus().value()).isEqualTo(403);
    }

    @Test
    @DisplayName("Un projet garde toujours au moins une tâche")
    void derniereTacheProtegee() {
        Tache t = new Tache();
        t.setIdTache(1);
        t.setProjetStage(projet);
        when(tacheRepo.findById(1)).thenReturn(Optional.of(t));
        when(tacheRepo.findByProjetStage_IdProjetOrderByIdTache(10)).thenReturn(List.of(t));
        assertThat(erreur(() -> service.supprimerTache("ahmed", 1)).getMessage()).contains("au moins une tâche");
        verify(tacheRepo, never()).delete(any());
    }

    @Test
    @DisplayName("Retard : le stage est à 50 % du temps, un stagiaire à 0 % est signalé, à 40 % non")
    void retard() {
        when(avancementRepo.findByConvention_NumeroOrderByTache_IdTache("01-1-2027")).thenReturn(taches(5, 0));
        SuiviStagiaireDto enRetard = service.suivi(convention);
        assertThat(enRetard.tempsEcoulePct()).isEqualTo(50);
        assertThat(enRetard.enRetard()).isTrue();

        when(avancementRepo.findByConvention_NumeroOrderByTache_IdTache("01-1-2027")).thenReturn(taches(5, 2));
        assertThat(service.suivi(convention).enRetard()).isFalse();
    }

    @Test
    @DisplayName("La semaine courante du stage est calculée depuis la date de début")
    void semaineCourante() {
        when(avancementRepo.findByConvention_NumeroOrderByTache_IdTache("01-1-2027")).thenReturn(taches(1, 0));
        projet.setDateDebut(LocalDate.now().minusDays(15));     // jours 0-6 : S1, 7-13 : S2, 14-20 : S3
        assertThat(service.suivi(convention).semaineCourante()).isEqualTo(3);
        projet.setDateDebut(LocalDate.now().plusDays(5));       // stage pas encore commencé
        assertThat(service.suivi(convention).semaineCourante()).isEqualTo(0);
    }

    @Test
    @DisplayName("Réutilisation : une tâche choisie dans la liste est ajoutée au projet comme une tâche normale")
    void ajoutTacheDepuisLeCatalogue() {
        when(projetRepo.findById(10)).thenReturn(Optional.of(projet));
        when(tacheRepo.save(any(Tache.class))).thenAnswer(i -> {
            Tache t = i.getArgument(0);
            t.setIdTache(77);
            return t;
        });
        when(conventionRepo.findByCandidature_ProjetStage_IdProjet(10)).thenReturn(List.of(convention));

        TacheDto dto = service.ajouterTache("ahmed", 10, "Tests unitaires");

        assertThat(dto.id()).isEqualTo(77);
        assertThat(dto.libelle()).isEqualTo("Tests unitaires");
        verify(avancementRepo, times(1)).save(any(AvancementTache.class));      // le stagiaire du projet reçoit la tâche
    }

    @Test
    @DisplayName("Renommer une tâche : le mentor du projet peut, un autre mentor non (403)")
    void renommerTache() {
        Tache t = new Tache();
        t.setIdTache(1);
        t.setLibelle("Ancien nom");
        t.setProjetStage(projet);
        when(tacheRepo.findById(1)).thenReturn(Optional.of(t));

        assertThat(erreur(() -> service.renommerTache("mariem", 1, "Intrus")).getStatus().value()).isEqualTo(403);
        assertThat(t.getLibelle()).isEqualTo("Ancien nom");

        assertThat(service.renommerTache("ahmed", 1, "  Nouveau nom ").libelle()).isEqualTo("Nouveau nom");
        assertThat(t.getLibelle()).isEqualTo("Nouveau nom");
    }

    @Test
    @DisplayName("Supprimer une tâche : le suivi des stagiaires est supprimé avec elle ; refusé à un autre mentor")
    void supprimerTache() {
        Tache t1 = new Tache();
        t1.setIdTache(1);
        t1.setProjetStage(projet);
        Tache t2 = new Tache();
        t2.setIdTache(2);
        t2.setProjetStage(projet);
        when(tacheRepo.findById(1)).thenReturn(Optional.of(t1));
        when(tacheRepo.findByProjetStage_IdProjetOrderByIdTache(10)).thenReturn(List.of(t1, t2));

        assertThat(erreur(() -> service.supprimerTache("mariem", 1)).getStatus().value()).isEqualTo(403);
        verify(tacheRepo, never()).delete(any());

        service.supprimerTache("ahmed", 1);

        verify(avancementRepo).deleteByTache_IdTache(1);
        verify(tacheRepo).delete(t1);
    }
}
