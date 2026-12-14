package org.fsegs.stages.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.repositories.*;
import org.fsegs.stages.services.ConventionService;
import org.fsegs.stages.services.PersonneUtil;
import org.fsegs.stages.services.ScoringService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Jeu de données de démonstration (créé uniquement si la base est vide et devtec.seed=true).
 * Tous les comptes ont le mot de passe : DevTec@2026
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {
    private static final String MDP = "DevTec@2026";

    private final AppProperties props;
    private final CompteRepository compteRepo;
    private final AdministrateurRepository adminRepo;
    private final AgentRHRepository agentRepo;
    private final MentorRepository mentorRepo;
    private final NiveauEtudesRepository niveauRepo;
    private final CompetenceRepository competenceRepo;
    private final ProjetStageRepository projetRepo;
    private final ProjetStageNiveauEtudesRepository projetNiveauRepo;
    private final CompetenceProjetRepository competenceProjetRepo;
    private final TacheRepository tacheRepo;
    private final CandidatureRepository candidatureRepo;
    private final CandidatureCompetenceRepository ccRepo;
    private final AvancementTacheRepository avancementRepo;
    private final ScoringService scoring;
    private final PasswordEncoder encoder;
    private final ConventionService conventionService;

    private final Map<String, NiveauEtudes> niveaux = new HashMap<>();
    private final Map<String, Competence> competences = new HashMap<>();

    @Override
    @Transactional
    public void run(String... args) {
        if (!props.seed() || compteRepo.count() > 0) return;
        log.info("Base vide : création des données de démonstration (mot de passe : {})", MDP);

        for (String n : List.of("Licence", "Mastère", "Ingénieur")) {
            NiveauEtudes ne = new NiveauEtudes();
            ne.setNiveau(n);
            niveaux.put(n, niveauRepo.save(ne));
        }
        for (String c : List.of("Android / iOS", "UI/UX", "API REST", "Python", "Oracle", "SQL", "Spring Boot", "React", "Git", "Docker")) {
            Competence comp = new Competence();
            comp.setLibelle(c);
            competences.put(c, competenceRepo.save(comp));
        }

        // Comptes : un administrateur, un agent RH, trois mentors
        Administrateur admin = new Administrateur();
        PersonneUtil.appliquer(admin, "Mansour", "Hela", "Sfax", "admin@devtec.tn", "20 100 100");
        admin.setCompte(compte("admin", Role.ADMIN));
        adminRepo.save(admin);

        AgentRH rh = new AgentRH();
        PersonneUtil.appliquer(rh, "Ayadi", "Rania", "12 Rue de la République, Sfax", "rh@devtec.tn", "20 200 200");
        rh.setCompte(compte("rh", Role.RH));
        agentRepo.save(rh);

        Mentor ahmed = mentor("ahmed", "Ben Salem", "Ahmed", "Développement mobile");
        Mentor mariem = mentor("mariem", "Trabelsi", "Mariem", "Data");
        Mentor karim = mentor("karim", "Jlassi", "Karim", "Développement web");

        // Projets (session de janvier 2027) ; délais relatifs à aujourd'hui pour pouvoir tout démontrer
        LocalDate auj = LocalDate.now();
        LocalDate debut = LocalDate.of(2027, 2, 1);
        ProjetStage mobile = projet("Application mobile", ahmed, debut, LocalDate.of(2027, 4, 30), auj.minusDays(6), true,
                "Concevoir et développer une application mobile de suivi destinée aux clients.",
                List.of("Licence", "Ingénieur"),
                Map.of("Android / iOS", 5, "UI/UX", 3, "API REST", 4),
                List.of("Maquette des écrans", "Développement de l'interface mobile", "Intégration de l'API REST", "Tests unitaires et correction des bugs", "Documentation"));
        ProjetStage donnees = projet("Plateforme de données", mariem, debut, LocalDate.of(2027, 5, 31), auj.minusDays(3), true,
                "Mettre en place un entrepôt de données et des tableaux d'analyse.",
                List.of("Mastère", "Ingénieur"),
                Map.of("Python", 4, "Oracle", 3, "SQL", 5),
                List.of("Modélisation de l'entrepôt", "Chargement ETL", "Tableaux d'analyse", "Documentation"));
        ProjetStage portail = projet("Portail web client", karim, debut, LocalDate.of(2027, 4, 30), auj.minusDays(8), true,
                "Réaliser un portail web pour la gestion des demandes clients.",
                List.of("Licence"),
                Map.of("Spring Boot", 5, "React", 4, "Git", 2),
                List.of("Conception de la base de données", "API Spring Boot", "Interface React", "Tests"));
        projet("Application de réservation", ahmed, debut, LocalDate.of(2027, 4, 30), auj.plusDays(21), true,
                "Réaliser une application de réservation pour les clients.",
                List.of("Licence"),
                Map.of("UI/UX", 3, "API REST", 4, "SQL", 3),
                List.of("Conception de la base de données", "Écran de réservation", "Tests"));
        projet("Outil de reporting", mariem, debut, LocalDate.of(2027, 5, 31), auj.plusDays(30), true,
                "Automatiser la production de rapports de performance pour les équipes.",
                List.of("Mastère"),
                Map.of("SQL", 5, "Python", 3, "Oracle", 3),
                List.of("Analyse des besoins", "Requêtes et agrégats", "Génération des rapports"));
        projet("Site vitrine", karim, debut, LocalDate.of(2027, 4, 30), auj.plusDays(40), false,
                "Créer le site vitrine de l'entreprise (brouillon, non publié).",
                List.of("Licence"),
                Map.of("React", 4, "UI/UX", 3, "Git", 2),
                List.of("Maquettes", "Intégration", "Mise en ligne"));

        // Candidatures
        Candidature sirine = cand(mobile, "Sirine", "Ben Salah", "Licence", 14, StatutCandidature.RETENUE, "Android / iOS", "UI/UX", "API REST", "Git");
        cand(mobile, "Nour", "Haddad", "Licence", 12, StatutCandidature.EN_EXAMEN, "UI/UX");
        cand(mobile, "Amine", "Chaabane", "Ingénieur", 10, StatutCandidature.REFUSEE, "Git");
        cand(mobile, "Mehdi", "Ferchichi", "Mastère", 9, StatutCandidature.EN_EXAMEN, "Android / iOS", "API REST");
        Candidature omar = cand(donnees, "Omar", "Gharbi", "Mastère", 13, StatutCandidature.RETENUE, "Python", "SQL");
        cand(donnees, "Rim", "Mezghani", "Ingénieur", 11, StatutCandidature.EN_EXAMEN, "SQL", "Oracle", "Python");
        cand(donnees, "Salma", "Jebali", "Licence", 8, StatutCandidature.EN_EXAMEN, "SQL");
        cand(portail, "Yasmine", "Trabelsi", "Licence", 15, StatutCandidature.RETENUE, "Spring Boot", "React", "Git");
        cand(portail, "Hedi", "Jaziri", "Licence", 12, StatutCandidature.EN_EXAMEN, "Spring Boot", "Git");
        cand(portail, "Lina", "Karray", "Licence", 9, StatutCandidature.EN_EXAMEN, "React");
        ProjetStage reservation = projetRepo.findAllByOrderByDateLimiteCandidatureDesc().stream()
                .filter(p -> p.getTitre().equals("Application de réservation")).findFirst().orElseThrow();
        cand(reservation, "Aya", "Khelifi", "Licence", 3, StatutCandidature.EN_EXAMEN, "UI/UX", "API REST");
        cand(reservation, "Wassim", "Dridi", "Licence", 2, StatutCandidature.EN_EXAMEN, "SQL");

        // Conventions : une active (suivi en cours), une signée par le DG ; Yasmine reste « retenue sans convention »
        String numeroSirine = conventionService.creer(sirine.getIdCandidature()).numero();
        conventionService.signerParDirecteur(numeroSirine);
        conventionService.confirmerSignatureParties(numeroSirine, null, false);
        List<AvancementTache> suivi = avancementRepo.findByConvention_NumeroOrderByTache_IdTache(numeroSirine);
        for (int i = 0; i < suivi.size(); i++) {
            if (i < 2) suivi.get(i).setStatut(StatutTache.TERMINEE);
            else if (i == 2) suivi.get(i).setStatut(StatutTache.EN_COURS);
            suivi.get(i).setDateMaj(LocalDateTime.now().minusDays(suivi.size() - i));
        }
        String numeroOmar = conventionService.creer(omar.getIdCandidature()).numero();
        conventionService.signerParDirecteur(numeroOmar);
        log.info("Données de démonstration créées. Comptes : admin / rh / ahmed / mariem / karim");
    }

    private Compte compte(String login, Role role) {
        Compte c = new Compte();
        c.setLogin(login);
        c.setMdp(encoder.encode(MDP));
        c.setRole(role);
        c.setActif(true);
        return compteRepo.save(c);
    }

    private Mentor mentor(String login, String nom, String prenom, String specialite) {
        Mentor m = new Mentor();
        PersonneUtil.appliquer(m, nom, prenom, "Sfax", login + "@devtec.tn", "21 300 300");
        m.setSpecialite(specialite);
        m.setCompte(compte(login, Role.MENTOR));
        return mentorRepo.save(m);
    }

    private ProjetStage projet(String titre, Mentor mentor, LocalDate debut, LocalDate fin, LocalDate limite, boolean publie,
                               String objectifs, List<String> niveauxVoulus, Map<String, Integer> requis, List<String> taches) {
        ProjetStage p = new ProjetStage();
        p.setTitre(titre);
        p.setDateDebut(debut);
        p.setDateFin(fin);
        p.setDateLimiteCandidature(limite);
        p.setMoisRecrutement(1);
        p.setAnneeRecrutement(2027);
        p.setPublie(publie);
        p.setObjectifs(objectifs);
        p.setMentor(mentor);
        p = projetRepo.save(p);
        for (String n : niveauxVoulus) {
            ProjetStageNiveauEtudes l = new ProjetStageNiveauEtudes();
            ProjetStageNiveauEtudesId id = new ProjetStageNiveauEtudesId();
            id.setIdProjet(p.getIdProjet());
            id.setIdNiveau(niveaux.get(n).getIdNiveau());
            l.setId(id);
            l.setProjetStage(p);
            l.setNiveauEtudes(niveaux.get(n));
            projetNiveauRepo.save(l);
        }
        for (Map.Entry<String, Integer> e : requis.entrySet()) {
            CompetenceProjet cp = new CompetenceProjet();
            CompetenceProjetId id = new CompetenceProjetId();
            id.setIdProjet(p.getIdProjet());
            id.setIdCompetence(competences.get(e.getKey()).getIdCompetence());
            cp.setId(id);
            cp.setProjetStage(p);
            cp.setCompetence(competences.get(e.getKey()));
            cp.setPoids(e.getValue());
            competenceProjetRepo.save(cp);
        }
        for (String t : taches) {
            Tache tache = new Tache();
            tache.setLibelle(t);
            tache.setProjetStage(p);
            tacheRepo.save(tache);
        }
        return p;
    }

    private Candidature cand(ProjetStage p, String prenom, String nom, String niveau, int joursAvant,
                             StatutCandidature statut, String... comps) {
        Candidature c = new Candidature();
        String email = (prenom + "." + nom).toLowerCase().replace(" ", "") + "@mail.tn";
        PersonneUtil.appliquer(c, nom, prenom, "Sfax", email, "22 400 400");
        c.setDateCandidature(LocalDate.now().minusDays(joursAvant));
        c.setStatut(statut);
        c.setProjetStage(p);
        c.setNiveauEtudes(niveaux.get(niveau));
        Set<Integer> ids = Arrays.stream(comps).map(n -> competences.get(n).getIdCompetence()).collect(Collectors.toSet());
        Map<Integer, Integer> poids = competenceProjetRepo.findByProjetStage_IdProjet(p.getIdProjet()).stream()
                .collect(Collectors.toMap(cp -> cp.getCompetence().getIdCompetence(), CompetenceProjet::getPoids));
        boolean niveauOk = projetNiveauRepo.findByProjetStage_IdProjet(p.getIdProjet()).stream()
                .anyMatch(pn -> pn.getNiveauEtudes().getIdNiveau().equals(niveaux.get(niveau).getIdNiveau()));
        c.setScore(scoring.calculer(ids, poids, niveauOk));
        if (statut == StatutCandidature.RETENUE) c.setDateEmailAcceptation(LocalDateTime.now().minusDays(1));
        c = candidatureRepo.save(c);
        for (String n : comps) {
            CandidatureCompetence cc = new CandidatureCompetence();
            CandidatureCompetenceId id = new CandidatureCompetenceId();
            id.setIdCandidature(c.getIdCandidature());
            id.setIdCompetence(competences.get(n).getIdCompetence());
            cc.setId(id);
            cc.setCandidature(c);
            cc.setCompetence(competences.get(n));
            ccRepo.save(cc);
        }
        return c;
    }
}
