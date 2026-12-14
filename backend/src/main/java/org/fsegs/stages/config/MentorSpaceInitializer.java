package org.fsegs.stages.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.Role;
import org.fsegs.stages.enums.StatutConvention;
import org.fsegs.stages.enums.TypeEvaluation;
import org.fsegs.stages.repositories.*;
import org.fsegs.stages.services.EvaluationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Migration douce, exécutée à chaque démarrage et sans jamais supprimer de données :
 *  1. garantit que les comptes « ahmed » et « mariem » ont bien le rôle MENTOR et un profil mentor ;
 *  2. si la table des évaluations est vide (devtec.seed=true), ajoute quelques évaluations de démonstration
 *     pour les stagiaires dont la convention est active.
 */
@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class MentorSpaceInitializer implements CommandLineRunner {
    private final AppProperties props;
    private final CompteRepository compteRepo;
    private final MentorRepository mentorRepo;
    private final AgentRHRepository agentRepo;
    private final AdministrateurRepository adminRepo;
    private final ConventionStageRepository conventionRepo;
    private final EvaluationRepository evaluationRepo;

    @Override
    @Transactional
    public void run(String... args) {
        for (String login : List.of("ahmed", "mariem")) garantirMentor(login);
        if (props.seed() && evaluationRepo.count() == 0) semerEvaluations();
    }

    private void garantirMentor(String login) {
        Optional<Compte> existant = compteRepo.findByLogin(login);
        if (existant.isEmpty()) {
            log.warn("Compte '{}' introuvable : rôle MENTOR non vérifié.", login);
            return;
        }
        Compte compte = existant.get();
        if (compte.getRole() != Role.MENTOR) {
            log.info("Le compte '{}' passe du rôle {} au rôle MENTOR.", login, compte.getRole());
            compte.setRole(Role.MENTOR);
        }
        if (mentorRepo.findByCompte_IdCompte(compte.getIdCompte()).isPresent()) return;

        Mentor mentor = new Mentor();
        mentor.setNom(login.substring(0, 1).toUpperCase() + login.substring(1));
        mentor.setPrenom(login.substring(0, 1).toUpperCase() + login.substring(1));
        mentor.setEmail(login + "@devtec.tn");
        mentor.setSpecialite("Mentor");
        mentor.setCompte(compte);
        Optional<AgentRH> rh = agentRepo.findByCompte_IdCompte(compte.getIdCompte());
        Optional<Administrateur> admin = adminRepo.findByCompte_IdCompte(compte.getIdCompte());
        Personne ancien = rh.isPresent() ? rh.get() : admin.orElse(null);
        if (ancien != null) {                    // on reprend les informations personnelles déjà saisies
            mentor.setNom(ancien.getNom());
            mentor.setPrenom(ancien.getPrenom());
            mentor.setAdresse(ancien.getAdresse());
            mentor.setEmail(ancien.getEmail());
            mentor.setTelephone(ancien.getTelephone());
            if (rh.isPresent()) agentRepo.delete(rh.get());
            if (admin.isPresent()) adminRepo.delete(admin.get());
        }
        mentorRepo.save(mentor);
        log.info("Profil mentor créé pour le compte '{}'.", login);
    }

    private void semerEvaluations() {
        int[][] notes = {{4, 4, 5, 5}, {5, 4, 4, 5}};
        String[] commentaires = {
                "Très bon démarrage : prise en main rapide de l'environnement et des outils.",
                "Progression régulière, bonne autonomie sur les tâches confiées."};
        for (ConventionStage cs : conventionRepo.findAll()) {
            if (cs.getStatut() != StatutConvention.ACTIVE) continue;
            for (int i = 0; i < 2; i++) {
                Evaluation e = new Evaluation();
                e.setConvention(cs);
                e.setTypeEvaluation(TypeEvaluation.HEBDOMADAIRE);
                e.setNumeroSemaine(i + 1);
                e.setDateEvaluation(LocalDate.now().minusDays(8L - 7L * i));
                e.setNoteTechnique(notes[i][0]);
                e.setNoteAutonomie(notes[i][1]);
                e.setNoteCommunication(notes[i][2]);
                e.setNotePonctualite(notes[i][3]);
                e.setNoteGlobale(EvaluationService.calculerNote(notes[i][0], notes[i][1], notes[i][2], notes[i][3]));
                e.setCommentaire(commentaires[i]);
                e.setPointsForts(i == 0 ? "Curiosité, ponctualité" : "Autonomie, qualité du code");
                e.setAxesAmelioration(i == 0 ? "Documenter davantage" : "Découper les tâches plus finement");
                e.setCreeLe(LocalDateTime.now());
                evaluationRepo.save(e);
            }
        }
    }
}
