package org.fsegs.stages.config;

import org.fsegs.stages.entities.ModeleTache;
import org.fsegs.stages.repositories.ModeleTacheRepository;
import org.fsegs.stages.repositories.TacheRepository;
import org.fsegs.stages.services.ModeleTacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ModeleTacheInitializerTest {
    @Mock ModeleTacheRepository modeleRepo;
    @Mock TacheRepository tacheRepo;

    private ModeleTacheInitializer initializer;

    @BeforeEach
    void init() {
        initializer = new ModeleTacheInitializer(new ModeleTacheService(modeleRepo, tacheRepo));
    }

    @Test
    @DisplayName("Au premier démarrage, toutes les tâches prédéfinies sont ajoutées au catalogue")
    void premierDemarrage() {
        initializer.run();
        verify(modeleRepo, times(ModeleTacheInitializer.PREDEFINIES.size())).save(any(ModeleTache.class));
    }

    @Test
    @DisplayName("Aux démarrages suivants, rien n'est ajouté ni supprimé")
    void demarragesSuivants() {
        when(modeleRepo.existsByLibelleIgnoreCase(any(String.class))).thenReturn(true);
        initializer.run();
        verify(modeleRepo, never()).save(any());
        verify(modeleRepo, never()).delete(any());
    }

    @Test
    @DisplayName("Le catalogue prédéfini est valide : pas de doublon, libellés non vides et ≤ 200 caractères (colonne varchar(200))")
    void cataloguePredefiniValide() {
        Set<String> vus = new HashSet<>();
        for (String libelle : ModeleTacheInitializer.PREDEFINIES) {
            assertThat(libelle.isBlank()).isFalse();
            assertThat(libelle.length() <= 200).isTrue();
            assertThat(vus.add(libelle.trim().toLowerCase())).isTrue();      // doublon => contrainte unique violée en base
        }
        assertThat(vus).hasSize(ModeleTacheInitializer.PREDEFINIES.size());
    }
}
