package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.dto.Dto.CandidatureRecue;
import org.fsegs.stages.dto.Dto.CandidatureRequest;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.StatutCandidature;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CandidatureServiceTest {
    @Mock CandidatureRepository candidatureRepo;
    @Mock ProjetStageRepository projetRepo;
    @Mock NiveauEtudesRepository niveauRepo;
    @Mock CompetenceRepository competenceRepo;
    @Mock CompetenceProjetRepository competenceProjetRepo;
    @Mock ProjetStageNiveauEtudesRepository projetNiveauRepo;
    @Mock CandidatureCompetenceRepository ccRepo;
    @Mock ConventionStageRepository conventionRepo;
    @Mock EmailService emailService;

    private CandidatureService service;
    private ProjetStage projet;
    private NiveauEtudes licence;

    @BeforeEach
    void init() {
        AppProperties props = new AppProperties(null, null, null, new AppProperties.Preselection(70), null, false);
        service = new CandidatureService(candidatureRepo, projetRepo, niveauRepo, competenceRepo, competenceProjetRepo,
                projetNiveauRepo, ccRepo, conventionRepo, new ScoringService(), emailService, props);

        Mentor mentor = new Mentor();
        mentor.setIdMentor(1);
        projet = new ProjetStage();
        projet.setIdProjet(10);
        projet.setTitre("Application mobile");
        projet.setPublie(true);
        projet.setDateLimiteCandidature(LocalDate.now().plusDays(10));
        projet.setMentor(mentor);
        licence = new NiveauEtudes();
        licence.setIdNiveau(1);
        licence.setNiveau("Licence");

        Competence android = competence(1, "Android / iOS");
        Competence ui = competence(2, "UI/UX");
        when(projetRepo.findById(10)).thenReturn(Optional.of(projet));
        when(niveauRepo.findById(1)).thenReturn(Optional.of(licence));
        when(competenceRepo.findAllById(any())).thenReturn(List.of(android, ui));
        when(competenceProjetRepo.findByProjetStage_IdProjet(10))
                .thenReturn(List.of(lien(android, 5), lien(ui, 3)));
        ProjetStageNiveauEtudes pn = new ProjetStageNiveauEtudes();
        pn.setNiveauEtudes(licence);
        when(projetNiveauRepo.findByProjetStage_IdProjet(10)).thenReturn(List.of(pn));
        when(candidatureRepo.save(any(Candidature.class))).thenAnswer(i -> {
            Candidature c = i.getArgument(0);
            c.setIdCandidature(7);
            return c;
        });
    }

    private Competence competence(int id, String libelle) {
        Competence c = new Competence();
        c.setIdCompetence(id);
        c.setLibelle(libelle);
        return c;
    }

    private CompetenceProjet lien(Competence c, int poids) {
        CompetenceProjet cp = new CompetenceProjet();
        cp.setCompetence(c);
        cp.setPoids(poids);
        return cp;
    }

    private CandidatureRequest requete() {
        return new CandidatureRequest(10, "Ben Salah", "Sirine", "45 Avenue de la liberté, Sfax",
                "Sirine@Mail.tn", "20 000 000", 1, List.of(1, 2));
    }

    @Test
    @DisplayName("Une candidature valide est enregistrée en « En examen » avec son score")
    void soumissionValide() {
        CandidatureRecue recue = service.soumettre(requete());

        ArgumentCaptor<Candidature> captor = ArgumentCaptor.forClass(Candidature.class);
        verify(candidatureRepo).save(captor.capture());
        Candidature c = captor.getValue();
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.EN_EXAMEN);
        assertThat(c.getScore()).isEqualTo(100);                 // 2 compétences sur 2 + niveau souhaité
        assertThat(c.getEmail()).isEqualTo("sirine@mail.tn");    // email normalisé
        assertThat(recue.reference()).isEqualTo("C-" + LocalDate.now().getYear() + "-00007");
        verify(ccRepo, times(2)).save(any(CandidatureCompetence.class));
    }

    @Test
    @DisplayName("Après la date limite, les candidatures ne sont plus reçues")
    void refuseApresDelai() {
        projet.setDateLimiteCandidature(LocalDate.now().minusDays(1));
        assertThatThrownBy(() -> service.soumettre(requete()))
                .isInstanceOf(ApiException.class).hasMessageContaining("délai");
        verify(candidatureRepo, never()).save(any());
    }

    @Test
    @DisplayName("Le dernier jour du délai, la candidature est encore acceptée")
    void accepteLeDernierJour() {
        projet.setDateLimiteCandidature(LocalDate.now());
        assertThat(service.soumettre(requete()).idCandidature()).isEqualTo(7);
    }

    @Test
    @DisplayName("Un projet non publié n'accepte pas de candidature")
    void refuseSiNonPublie() {
        projet.setPublie(false);
        assertThatThrownBy(() -> service.soumettre(requete())).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("Pas de doublon : même email, même projet")
    void refuseDoublon() {
        when(candidatureRepo.existsByEmailIgnoreCaseAndProjetStage_IdProjet("sirine@mail.tn", 10)).thenReturn(true);
        assertThatThrownBy(() -> service.soumettre(requete()))
                .isInstanceOf(ApiException.class).hasMessageContaining("existe déjà");
    }

    private Candidature candidatEnExamen(int id) {
        Candidature c = new Candidature();
        c.setIdCandidature(id);
        c.setProjetStage(projet);
        c.setStatut(StatutCandidature.EN_EXAMEN);
        c.setNiveauEtudes(licence);
        c.setScore(90);
        when(candidatureRepo.findById(id)).thenReturn(Optional.of(c));
        return c;
    }

    @Test
    @DisplayName("Le RH peut retenir un candidat AVANT la date limite : email d'acceptation envoyé")
    void retenirAvantDelai() {
        Candidature c = candidatEnExamen(7);                // délai : dans 10 jours
        service.changerStatut(7, StatutCandidature.RETENUE);
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.RETENUE);
        assertThat(c.getDateEmailAcceptation()).isNotNull();
        verify(emailService).envoyerAcceptation(c);
    }

    @Test
    @DisplayName("Le RH peut refuser un candidat AVANT la date limite : email de refus envoyé")
    void refuserAvantDelai() {
        Candidature c = candidatEnExamen(7);
        service.changerStatut(7, StatutCandidature.REFUSEE);
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.REFUSEE);
        verify(emailService).envoyerRefus(c);
    }

    @Test
    @DisplayName("Refuser une candidature déjà refusée ne renvoie pas d'email")
    void refusPasRenvoye() {
        Candidature c = candidatEnExamen(7);
        c.setStatut(StatutCandidature.REFUSEE);
        service.changerStatut(7, StatutCandidature.REFUSEE);
        verify(emailService, never()).envoyerRefus(any());
    }

    @Test
    @DisplayName("Échec d'envoi de l'email d'acceptation : erreur, statut inchangé, aucune date d'envoi")
    void echecEmailAcceptation() {
        Candidature c = candidatEnExamen(7);
        doThrow(ApiException.badRequest("Email non envoyé")).when(emailService).envoyerAcceptation(any());
        assertThatThrownBy(() -> service.changerStatut(7, StatutCandidature.RETENUE))
                .isInstanceOf(ApiException.class).hasMessageContaining("Email non envoyé");
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.EN_EXAMEN);
        assertThat(c.getDateEmailAcceptation()).isNull();
    }

    @Test
    @DisplayName("Échec d'envoi de l'email de refus : erreur et statut inchangé")
    void echecEmailRefus() {
        Candidature c = candidatEnExamen(7);
        doThrow(ApiException.badRequest("Email non envoyé")).when(emailService).envoyerRefus(any());
        assertThatThrownBy(() -> service.changerStatut(7, StatutCandidature.REFUSEE))
                .isInstanceOf(ApiException.class);
        assertThat(c.getStatut()).isEqualTo(StatutCandidature.EN_EXAMEN);
    }

    @Test
    @DisplayName("Une candidature avec convention ne peut plus changer de statut")
    void refuseSiConvention() {
        candidatEnExamen(7);
        when(conventionRepo.existsByCandidature_IdCandidature(7)).thenReturn(true);
        assertThatThrownBy(() -> service.changerStatut(7, StatutCandidature.REFUSEE))
                .isInstanceOf(ApiException.class).hasMessageContaining("convention");
        verify(emailService, never()).envoyerRefus(any());
    }

    @Test
    @DisplayName("La présélection automatique reste réservée à l'après-délai")
    void preselectionApresDelaiSeulement() {
        assertThatThrownBy(() -> service.preselectionner(10, null))
                .isInstanceOf(ApiException.class).hasMessageContaining("pas encore atteint");
        verify(emailService, never()).envoyerAcceptation(any());
    }

    @Test
    @DisplayName("Après le délai, la présélection ne touche pas les décisions manuelles du RH")
    void preselectionRespecteDecisionsRh() {
        projet.setDateLimiteCandidature(LocalDate.now().minusDays(1));
        Candidature enExamen = candidatEnExamen(1);
        Candidature refusee = candidatEnExamen(2);
        refusee.setStatut(StatutCandidature.REFUSEE);
        when(candidatureRepo.findByProjetStage_IdProjet(10)).thenReturn(List.of(enExamen, refusee));

        var r = service.preselectionner(10, null);

        assertThat(r.retenues()).isEqualTo(1);
        assertThat(r.echecsEmail()).isZero();
        assertThat(enExamen.getStatut()).isEqualTo(StatutCandidature.RETENUE);
        assertThat(refusee.getStatut()).isEqualTo(StatutCandidature.REFUSEE);
        verify(emailService, times(1)).envoyerAcceptation(any());
    }

    @Test
    @DisplayName("Présélection : le candidat dont l'email échoue reste « en examen » et l'échec est signalé")
    void preselectionEchecPartiel() {
        projet.setDateLimiteCandidature(LocalDate.now().minusDays(1));
        Candidature ok = candidatEnExamen(1);
        Candidature ko = candidatEnExamen(2);
        when(candidatureRepo.findByProjetStage_IdProjet(10)).thenReturn(List.of(ok, ko));
        doThrow(ApiException.badRequest("Email non envoyé")).when(emailService).envoyerAcceptation(ko);

        var r = service.preselectionner(10, null);

        assertThat(r.retenues()).isEqualTo(1);
        assertThat(r.echecsEmail()).isEqualTo(1);
        assertThat(ok.getStatut()).isEqualTo(StatutCandidature.RETENUE);
        assertThat(ko.getStatut()).isEqualTo(StatutCandidature.EN_EXAMEN);
    }

    @Test
    @DisplayName("Présélection : si aucun email ne part, l'erreur SMTP est remontée")
    void preselectionEchecTotal() {
        projet.setDateLimiteCandidature(LocalDate.now().minusDays(1));
        Candidature ko = candidatEnExamen(1);
        when(candidatureRepo.findByProjetStage_IdProjet(10)).thenReturn(List.of(ko));
        doThrow(ApiException.badRequest("Email non envoyé")).when(emailService).envoyerAcceptation(any());
        assertThatThrownBy(() -> service.preselectionner(10, null))
                .isInstanceOf(ApiException.class).hasMessageContaining("Email non envoyé");
        assertThat(ko.getStatut()).isEqualTo(StatutCandidature.EN_EXAMEN);
    }
}
