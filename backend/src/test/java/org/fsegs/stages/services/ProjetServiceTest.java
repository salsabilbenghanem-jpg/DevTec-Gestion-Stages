package org.fsegs.stages.services;

import org.fsegs.stages.dto.Dto.CompetenceReq;
import org.fsegs.stages.dto.Dto.ProjetRequest;
import org.fsegs.stages.dto.Dto.TacheReq;
import org.fsegs.stages.exception.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests des règles de gestion des projets de stage (la validation n'a besoin d'aucun dépôt). */
class ProjetServiceTest {
    private final ProjetService service =
            new ProjetService(null, null, null, null, null, null, null, null, null, null, null, null);

    private ProjetRequest requete(LocalDate debut, LocalDate fin, LocalDate limite, int mois, List<CompetenceReq> competences) {
        return new ProjetRequest("Application mobile", debut, fin, limite, mois, 2027, "Objectifs", 1,
                List.of(1), competences, List.of(new TacheReq(null, "Maquettes")), true);
    }

    private final List<CompetenceReq> uneCompetence = List.of(new CompetenceReq(1, 5));

    @Test
    @DisplayName("Un projet cohérent est accepté")
    void projetValide() {
        ProjetRequest r = requete(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30), LocalDate.of(2026, 12, 20), 1, uneCompetence);
        assertThatCode(() -> service.valider(r)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("La date de fin doit suivre la date de début")
    void finAvantDebut() {
        ProjetRequest r = requete(LocalDate.of(2027, 4, 30), LocalDate.of(2027, 2, 1), LocalDate.of(2026, 12, 20), 1, uneCompetence);
        assertThatThrownBy(() -> service.valider(r)).isInstanceOf(ApiException.class).hasMessageContaining("date de fin");
    }

    @Test
    @DisplayName("Le délai de candidature doit précéder le début du stage")
    void delaiApresDebut() {
        ProjetRequest r = requete(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30), LocalDate.of(2027, 3, 1), 1, uneCompetence);
        assertThatThrownBy(() -> service.valider(r)).isInstanceOf(ApiException.class).hasMessageContaining("délai");
    }

    @Test
    @DisplayName("La session de recrutement est janvier (1) ou juin (6)")
    void sessionInvalide() {
        ProjetRequest r = requete(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30), LocalDate.of(2026, 12, 20), 3, uneCompetence);
        assertThatThrownBy(() -> service.valider(r)).isInstanceOf(ApiException.class).hasMessageContaining("juin");
    }

    @Test
    @DisplayName("Une compétence ne peut pas être répétée")
    void competenceEnDouble() {
        ProjetRequest r = requete(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 4, 30), LocalDate.of(2026, 12, 20), 6,
                List.of(new CompetenceReq(1, 5), new CompetenceReq(1, 3)));
        assertThatThrownBy(() -> service.valider(r)).isInstanceOf(ApiException.class).hasMessageContaining("plusieurs fois");
    }

    @Test
    @DisplayName("La durée est exprimée en mois entiers (1 fév. → 30 avr. = 3 mois)")
    void duree() {
        org.fsegs.stages.entities.ProjetStage p = new org.fsegs.stages.entities.ProjetStage();
        p.setDateDebut(LocalDate.of(2027, 2, 1));
        p.setDateFin(LocalDate.of(2027, 4, 30));
        assertThat(ProjetService.dureeMois(p)).isEqualTo(3);
    }
}
