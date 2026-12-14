package org.fsegs.stages.services;

import lombok.RequiredArgsConstructor;
import org.fsegs.stages.dto.Dto.ModeleTacheDto;
import org.fsegs.stages.entities.ModeleTache;
import org.fsegs.stages.repositories.ModeleTacheRepository;
import org.fsegs.stages.repositories.TacheRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Catalogue des tâches proposées au mentor : tâches prédéfinies + tâches déjà utilisées dans les projets. */
@Service
@RequiredArgsConstructor
@Transactional
public class ModeleTacheService {
    private final ModeleTacheRepository modeleRepo;
    private final TacheRepository tacheRepo;

    /** Deux libellés qui ne diffèrent que par la casse ou les espaces de bord sont la même tâche. */
    private static String cle(String libelle) {
        return libelle.trim().toLowerCase();
    }

    private static boolean renseigne(String libelle) {
        return libelle != null && !libelle.isBlank();
    }

    /**
     * Contenu de la liste déroulante : d'abord les tâches prédéfinies (catalogue), puis les tâches déjà
     * utilisées dans les projets, sans doublon.
     */
    public List<ModeleTacheDto> lister() {
        Map<String, ModeleTacheDto> parCle = new LinkedHashMap<>();
        for (ModeleTache m : modeleRepo.findAllByOrderByLibelleAsc()) {
            if (renseigne(m.getLibelle())) parCle.putIfAbsent(cle(m.getLibelle()), new ModeleTacheDto(m.getLibelle().trim(), true));
        }
        Collator francais = Collator.getInstance(Locale.FRENCH);      // tri alphabétique qui gère les accents (é ≈ e)
        tacheRepo.libellesDistincts().stream()
                .filter(ModeleTacheService::renseigne)
                .sorted(francais)
                .forEach(l -> parCle.putIfAbsent(cle(l), new ModeleTacheDto(l.trim(), false)));
        return new ArrayList<>(parCle.values());
    }

    /**
     * Ajoute au catalogue les tâches prédéfinies qui manquent (sans tenir compte de la casse).
     * Ne modifie ni ne supprime jamais une tâche existante.
     *
     * @return le nombre de tâches ajoutées
     */
    public int initialiserCatalogue(List<String> predefinies) {
        int ajoutees = 0;
        for (String libelle : predefinies) {
            if (!renseigne(libelle) || modeleRepo.existsByLibelleIgnoreCase(libelle.trim())) continue;
            ModeleTache m = new ModeleTache();
            m.setLibelle(libelle.trim());
            modeleRepo.save(m);
            ajoutees++;
        }
        return ajoutees;
    }
}
