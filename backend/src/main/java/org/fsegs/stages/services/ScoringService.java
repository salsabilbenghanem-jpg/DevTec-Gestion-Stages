package org.fsegs.stages.services;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

/**
 * Tri automatique des candidatures (énoncé) : le score combine
 *  - 80 points : correspondance pondérée entre les compétences du candidat et les requis du projet ;
 *  - 20 points : niveau d'études (licence, mastère, ingénieur) souhaité par le projet.
 */
@Service
public class ScoringService {
    public static final int POINTS_COMPETENCES = 80;
    public static final int POINTS_NIVEAU = 20;

    /**
     * @param competencesCandidat identifiants des compétences déclarées par le candidat
     * @param poidsRequis         compétences requises du projet : idCompetence -> poids (1 à 5)
     * @param niveauCompatible    le niveau du candidat figure parmi les niveaux souhaités du projet
     * @return score entier entre 0 et 100
     */
    public int calculer(Set<Integer> competencesCandidat, Map<Integer, Integer> poidsRequis, boolean niveauCompatible) {
        int total = poidsRequis.values().stream().mapToInt(Integer::intValue).sum();
        int partCompetences;
        if (total <= 0) {
            partCompetences = POINTS_COMPETENCES;
        } else {
            int acquis = poidsRequis.entrySet().stream()
                    .filter(e -> competencesCandidat.contains(e.getKey()))
                    .mapToInt(Map.Entry::getValue)
                    .sum();
            partCompetences = (int) Math.round((double) POINTS_COMPETENCES * acquis / total);
        }
        return Math.min(100, partCompetences + (niveauCompatible ? POINTS_NIVEAU : 0));
    }
}
/** Score total sur 100 points=80 point pour competance et 20 Niveau d'études
****Score = ScoreCompétences + ScoreNiveau
\]\[
***ScoreCompétences =
                               ( 80 * PoidsAcquis )/ PoidsTotal 
                               
 
*** ScoreNiveau =
20 si compatible
0 sinon

**/