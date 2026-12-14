package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.dto.Dto.ConventionDto;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.StatutCandidature;
import org.fsegs.stages.enums.StatutConvention;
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
class ConventionServiceTest {
    @Mock ConventionStageRepository conventionRepo;
    @Mock CandidatureRepository candidatureRepo;
    @Mock TacheRepository tacheRepo;
    @Mock AvancementTacheRepository avancementRepo;
    @Mock MentorService mentorService;

    private ConventionService service;

    @BeforeEach
    void init() {
        AppProperties props = new AppProperties(
                new AppProperties.Entreprise("DevTec", "Sfax", "9h-17h", "Locaux", "DG"),
                new AppProperties.Jwt("secret", 60), new AppProperties.Cors(List.of()),
                new AppProperties.Preselection(70), new AppProperties.Mail("x@y.tn"), false);
        service = new ConventionService(conventionRepo, candidatureRepo, tacheRepo, avancementRepo, mentorService, props);
        when(conventionRepo.save(any(ConventionStage.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Candidature candidature(StatutCandidature statut, int mois, int annee) {
        Mentor mentor = new Mentor();
        mentor.setIdMentor(1);
        ProjetStage p = new ProjetStage();
        p.setIdProjet(10);
        p.setTitre("Application mobile");
        p.setDateDebut(LocalDate.of(2026, 7, 1));
        p.setDateFin(LocalDate.of(2026, 9, 30));
        p.setMoisRecrutement(mois);
        p.setAnneeRecrutement(annee);
        p.setMentor(mentor);
        NiveauEtudes n = new NiveauEtudes();
        n.setNiveau("Licence");
        Candidature c = new Candidature();
        c.setIdCandidature(5);
        c.setNom("Ben Salah");
        c.setPrenom("Sirine");
        c.setEmail("sirine@mail.tn");
        c.setStatut(statut);
        c.setProjetStage(p);
        c.setNiveauEtudes(n);
        return c;
    }

    @Test
    @DisplayName("Format du numéro : séquence sur 2 chiffres - mois - année (03-6-2026)")
    void formatNumero() {
        assertThat(ConventionService.formaterNumero(3, 6, 2026)).isEqualTo("03-6-2026");
        assertThat(ConventionService.formaterNumero(12, 1, 2027)).isEqualTo("12-1-2027");
    }

    @Test
    @DisplayName("Le 3e étudiant recruté en juin 2026 reçoit le numéro 03-6-2026")
    void troisiemeDeJuin() {
        when(candidatureRepo.findById(5)).thenReturn(Optional.of(candidature(StatutCandidature.RETENUE, 6, 2026)));
        when(conventionRepo.existsByCandidature_IdCandidature(5)).thenReturn(false);
        when(conventionRepo.maxSequence(6, 2026)).thenReturn(2);

        ConventionDto dto = service.creer(5);

        assertThat(dto.numero()).isEqualTo("03-6-2026");
        assertThat(dto.statut()).isEqualTo(StatutConvention.PREPAREE);
        ArgumentCaptor<ConventionStage> captor = ArgumentCaptor.forClass(ConventionStage.class);
        verify(conventionRepo).save(captor.capture());
        assertThat(captor.getValue().getSequenceNum()).isEqualTo(3);
    }

    @Test
    @DisplayName("La première convention d'une session porte le numéro 01")
    void premiere() {
        when(candidatureRepo.findById(5)).thenReturn(Optional.of(candidature(StatutCandidature.RETENUE, 1, 2027)));
        when(conventionRepo.maxSequence(1, 2027)).thenReturn(0);
        assertThat(service.creer(5).numero()).isEqualTo("01-1-2027");
    }

    @Test
    @DisplayName("Une candidature non retenue ne peut pas avoir de convention")
    void refuseSiNonRetenue() {
        when(candidatureRepo.findById(5)).thenReturn(Optional.of(candidature(StatutCandidature.EN_EXAMEN, 6, 2026)));
        assertThatThrownBy(() -> service.creer(5)).isInstanceOf(ApiException.class).hasMessageContaining("retenues");
        verify(conventionRepo, never()).save(any());
    }

    @Test
    @DisplayName("Une seule convention par candidature")
    void refuseDoublon() {
        when(candidatureRepo.findById(5)).thenReturn(Optional.of(candidature(StatutCandidature.RETENUE, 6, 2026)));
        when(conventionRepo.existsByCandidature_IdCandidature(5)).thenReturn(true);
        assertThatThrownBy(() -> service.creer(5)).isInstanceOf(ApiException.class).hasMessageContaining("existe déjà");
    }

    @Test
    @DisplayName("Le mentor et le stagiaire ne signent qu'après le directeur général")
    void ordreDesSignatures() {
        ConventionStage cs = new ConventionStage();
        cs.setNumero("01-6-2026");
        cs.setStatut(StatutConvention.PREPAREE);
        cs.setCandidature(candidature(StatutCandidature.RETENUE, 6, 2026));
        when(conventionRepo.findById("01-6-2026")).thenReturn(Optional.of(cs));

        assertThatThrownBy(() -> service.confirmerSignatureParties("01-6-2026", null, false))
                .isInstanceOf(ApiException.class).hasMessageContaining("directeur général");

        service.signerParDirecteur("01-6-2026");
        assertThat(cs.getStatut()).isEqualTo(StatutConvention.SIGNEE_DG);

        service.confirmerSignatureParties("01-6-2026", null, false);
        assertThat(cs.getStatut()).isEqualTo(StatutConvention.ACTIVE);
        assertThat(cs.getDateSignatureParties()).isNotNull();
    }
}
