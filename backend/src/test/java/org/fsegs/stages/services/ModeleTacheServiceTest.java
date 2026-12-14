package org.fsegs.stages.services;

import org.fsegs.stages.dto.Dto.ModeleTacheDto;
import org.fsegs.stages.entities.ModeleTache;
import org.fsegs.stages.repositories.ModeleTacheRepository;
import org.fsegs.stages.repositories.TacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Liste déroulante des tâches du mentor : catalogue prédéfini + tâches déjà utilisées, sans doublon. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ModeleTacheServiceTest {
    @Mock ModeleTacheRepository modeleRepo;
    @Mock TacheRepository tacheRepo;

    private ModeleTacheService service;

    @BeforeEach
    void init() {
        service = new ModeleTacheService(modeleRepo, tacheRepo);
    }

    private ModeleTache modele(String libelle) {
        ModeleTache m = new ModeleTache();
        m.setLibelle(libelle);
        return m;
    }

    @Test
    @DisplayName("La liste réunit le catalogue (prédéfinies) puis les tâches déjà utilisées")
    void catalogueEtTachesUtilisees() {
        when(modeleRepo.findAllByOrderByLibelleAsc()).thenReturn(List.of(modele("Analyse des besoins"), modele("Tests unitaires")));
        when(tacheRepo.libellesDistincts()).thenReturn(List.of("Documentation", "Déploiement"));

        List<ModeleTacheDto> liste = service.lister();

        assertThat(liste).hasSize(4);
        assertThat(liste.get(0)).isEqualTo(new ModeleTacheDto("Analyse des besoins", true));
        assertThat(liste.get(1)).isEqualTo(new ModeleTacheDto("Tests unitaires", true));
        assertThat(liste.get(2)).isEqualTo(new ModeleTacheDto("Déploiement", false));    // tri alphabétique des tâches utilisées
        assertThat(liste.get(3)).isEqualTo(new ModeleTacheDto("Documentation", false));
    }

    @Test
    @DisplayName("Une tâche déjà au catalogue n'apparaît pas deux fois, même avec une casse différente")
    void pasDeDoublon() {
        when(modeleRepo.findAllByOrderByLibelleAsc()).thenReturn(List.of(modele("Tests unitaires")));
        when(tacheRepo.libellesDistincts()).thenReturn(List.of("tests UNITAIRES", "Tests unitaires ", "Revue de code"));

        List<ModeleTacheDto> liste = service.lister();

        assertThat(liste).hasSize(2);
        assertThat(liste.get(0).predefinie()).isTrue();          // c'est l'entrée du catalogue qui est conservée
        assertThat(liste.get(0).libelle()).isEqualTo("Tests unitaires");
        assertThat(liste.get(1)).isEqualTo(new ModeleTacheDto("Revue de code", false));
    }

    @Test
    @DisplayName("Plusieurs projets avec la même tâche : elle n'est proposée qu'une fois")
    void tacheIdentiqueDansPlusieursProjets() {
        when(tacheRepo.libellesDistincts()).thenReturn(List.of("Maquettes", "maquettes"));
        assertThat(service.lister()).hasSize(1);
    }

    @Test
    @DisplayName("Les libellés vides ou nuls sont ignorés")
    void libellesVidesIgnores() {
        when(modeleRepo.findAllByOrderByLibelleAsc()).thenReturn(List.of(modele("  "), modele(null)));
        when(tacheRepo.libellesDistincts()).thenReturn(Arrays.asList(null, "", "   "));
        assertThat(service.lister()).isEmpty();
    }

    @Test
    @DisplayName("Sans catalogue ni tâche, la liste est vide (pas d'erreur)")
    void rienEnBase() {
        assertThat(service.lister()).isEmpty();
    }

    @Test
    @DisplayName("L'initialisation n'ajoute que les tâches prédéfinies manquantes")
    void initialiserSeulementLesManquantes() {
        when(modeleRepo.existsByLibelleIgnoreCase("Analyse des besoins")).thenReturn(true);

        int ajoutees = service.initialiserCatalogue(List.of("Analyse des besoins", "Déploiement", "Revue de code"));

        assertThat(ajoutees).isEqualTo(2);
        verify(modeleRepo, times(2)).save(any(ModeleTache.class));
    }

    @Test
    @DisplayName("L'initialisation est idempotente : un 2e démarrage n'ajoute rien")
    void initialiserIdempotent() {
        when(modeleRepo.existsByLibelleIgnoreCase(any(String.class))).thenReturn(true);
        assertThat(service.initialiserCatalogue(List.of("Analyse des besoins", "Déploiement"))).isZero();
        verify(modeleRepo, never()).save(any());
    }

    @Test
    @DisplayName("L'initialisation ignore les libellés vides et ne supprime jamais rien")
    void initialiserIgnoreLesVides() {
        assertThat(service.initialiserCatalogue(Arrays.asList("", "  ", null))).isZero();
        verify(modeleRepo, never()).save(any());
        verify(modeleRepo, never()).delete(any());
    }
}
