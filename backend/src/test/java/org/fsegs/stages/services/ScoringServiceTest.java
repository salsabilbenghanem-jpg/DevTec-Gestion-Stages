
package org.fsegs.stages.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScoringServiceTest {

    private final ScoringService scoring = new ScoringService();

    private final Map<Integer, Integer> requis =
            Map.of(1, 5, 2, 3, 3, 4); // Total des poids = 12

    @Test
    @DisplayName("Toutes les compétences + niveau compatible = 100")
    void toutAcquis() {
        assertEquals(80, scoring.calculer(Set.of(1, 2, 3), requis, true));
    }

    @Test
    @DisplayName("Les compétences sont pondérées : 5/12 des poids = 33 points + 20 de niveau")
    void ponderation() {
        assertEquals(53, scoring.calculer(Set.of(1), requis, true));
    }

    @Test
    @DisplayName("Niveau d'études non souhaité : on perd les 20 points du niveau")
    void niveauIncompatible() {
        assertEquals(80, scoring.calculer(Set.of(1, 2, 3), requis, false));
    }

    @Test
    @DisplayName("Aucune compétence en commun et niveau incompatible = 0")
    void rien() {
        assertEquals(0, scoring.calculer(Set.of(99), requis, false));
    }

    @Test
    @DisplayName("Les compétences hors requis n'augmentent pas le score")
    void competencesSupplementaires() {
        assertEquals(100, scoring.calculer(Set.of(1, 2, 3, 42, 43), requis, true));
    }
}
