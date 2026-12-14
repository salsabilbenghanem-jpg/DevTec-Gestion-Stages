package org.fsegs.stages.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fsegs.stages.services.ModeleTacheService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Alimente le catalogue des tâches prédéfinies au démarrage (n'ajoute que les tâches manquantes). */
@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class ModeleTacheInitializer implements CommandLineRunner {
    static final List<String> PREDEFINIES = List.of(
            "Analyse des besoins",
            "Conception de la base de données",
            "Maquette des écrans",
            "Développement de l'interface",
            "Développement de l'API REST",
            "Intégration front-back",
            "Tests unitaires",
            "Tests d'intégration",
            "Correction des bugs",
            "Revue de code",
            "Documentation technique",
            "Rédaction du guide utilisateur",
            "Déploiement",
            "Présentation finale");

    private final ModeleTacheService modeleTacheService;

    @Override
    @Transactional
    public void run(String... args) {
        int n = modeleTacheService.initialiserCatalogue(PREDEFINIES);
        if (n > 0) log.info("[Tâches] {} tâche(s) prédéfinie(s) ajoutée(s) au catalogue.", n);
    }
}
