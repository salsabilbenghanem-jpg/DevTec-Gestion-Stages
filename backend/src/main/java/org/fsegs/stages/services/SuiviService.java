package org.fsegs.stages.services;

import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.entities.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Espace mentor : tableau de bord, suivi des stagiaires, gestion des tâches, accès aux évaluations.
 * Toutes les méthodes vérifient que les données demandées appartiennent bien au mentor connecté.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SuiviService {
    private final MentorRepository mentorRepo;
    private final ProjetStageRepository projetRepo;
    private final ConventionStageRepository conventionRepo;
    private final AvancementTacheRepository avancementRepo;
    private final TacheRepository tacheRepo;
    private final EvaluationRepository evaluationRepo;
    private final ProjetService projetService;
    private final MentorService mentorService;
    private final EvaluationService evaluationService;

    private Mentor mentor(String login) {
        return mentorRepo.findByCompte_Login(login).orElseThrow(() -> ApiException.notFound("Mentor introuvable."));
    }

    private void verifierProprietaire(Mentor m, ProjetStage p) {
        if (!p.getMentor().getIdMentor().equals(m.getIdMentor())) {
            throw ApiException.forbidden("Ce projet n'est pas encadré par vous.");
        }
    }

    // ------------------------------------------------------------ vues
    public EspaceMentorDto espace(String login) {
        Mentor m = mentor(login);
        return new EspaceMentorDto(mentorService.versDto(m), projetsDe(m), stagiairesDe(m));
    }

    public List<ProjetDto> projets(String login) {
        return projetsDe(mentor(login));
    }

    /**
     * Création d'un projet par un mentor : il en devient le mentor (l'idMentor de la requête est ignoré) et le projet
     * est créé non publié ; seul le service RH le publie dans le catalogue.
     */
    public ProjetDto proposerProjet(String login, ProjetRequest r) {
        Mentor m = mentor(login);
        ProjetRequest propose = new ProjetRequest(r.titre(), r.dateDebut(), r.dateFin(), r.dateLimiteCandidature(),
                r.moisRecrutement(), r.anneeRecrutement(), r.objectifs(), m.getIdMentor(), r.niveauxIds(),
                r.competences(), r.taches(), false);
        return projetService.creer(propose);
    }

    public List<SuiviStagiaireDto> stagiaires(String login) {
        return stagiairesDe(mentor(login));
    }

    public StagiaireDetailDto stagiaire(String login, String numero) {
        Mentor m = mentor(login);
        ConventionStage cs = conventionRepo.findById(numero).orElseThrow(() -> ApiException.notFound("Stagiaire introuvable."));
        if (!cs.getCandidature().getProjetStage().getMentor().getIdMentor().equals(m.getIdMentor())) {
            throw ApiException.forbidden("Ce stagiaire n'est pas encadré par vous.");
        }
        return new StagiaireDetailDto(suivi(cs), cs.getCandidature().getAdresse(),
                evaluationService.pourConvention(numero, login, true));
    }

    public MentorDashboardDto dashboard(String login) {
        Mentor m = mentor(login);
        LocalDate aujourdhui = LocalDate.now();
        List<SuiviStagiaireDto> tous = stagiairesDe(m);
        List<SuiviStagiaireDto> actifs = tous.stream().filter(s -> s.statutConvention() == StatutConvention.ACTIVE).toList();

        int moyenne = (int) Math.round(actifs.stream().mapToInt(SuiviStagiaireDto::pourcentage).average().orElse(0));
        long aFaire = compter(actifs, StatutTache.A_FAIRE);
        long enCours = compter(actifs, StatutTache.EN_COURS);
        long terminees = compter(actifs, StatutTache.TERMINEE);
        long evaluationsAFaire = actifs.stream().filter(s -> s.semaineCourante() >= 1 && !s.evaluationSemaineFaite()).count();
        long aSigner = tous.stream().filter(s -> s.statutConvention() == StatutConvention.SIGNEE_DG).count();

        List<EvaluationDto> evaluations = evaluationService.lister(login);
        Double noteMoyenne = evaluations.isEmpty() ? null
                : Math.round(evaluations.stream().mapToDouble(EvaluationDto::noteGlobale).average().orElse(0) * 10.0) / 10.0;

        List<SuiviStagiaireDto> aSurveiller = actifs.stream().filter(SuiviStagiaireDto::enRetard)
                .sorted(Comparator.comparingInt((SuiviStagiaireDto s) -> s.pourcentage() - s.tempsEcoulePct())).toList();
        List<FinProche> fins = actifs.stream()
                .filter(s -> {
                    long jours = ChronoUnit.DAYS.between(aujourdhui, s.dateFin());
                    return jours >= 0 && jours <= 30;
                })
                .sorted(Comparator.comparing(SuiviStagiaireDto::dateFin))
                .map(s -> new FinProche(s.numeroConvention(), s.prenom(), s.nom(), s.dateFin(),
                        ChronoUnit.DAYS.between(aujourdhui, s.dateFin())))
                .toList();

        return new MentorDashboardDto(mentorService.versDto(m), projetsDe(m).size(), tous.size(), actifs.size(), moyenne,
                aFaire, enCours, terminees, evaluations.size(), evaluationsAFaire, noteMoyenne, aSigner, aSurveiller, tous,
                evaluations.stream().limit(5).toList(), fins);
    }

    private long compter(List<SuiviStagiaireDto> stagiaires, StatutTache statut) {
        return stagiaires.stream().flatMap(s -> s.taches().stream()).filter(a -> a.statut() == statut).count();
    }

    private List<ProjetDto> projetsDe(Mentor m) {
        return projetRepo.findByMentor_IdMentorOrderByDateDebutDesc(m.getIdMentor()).stream()
                .map(p -> projetService.versDto(p, true)).toList();
    }

    private List<SuiviStagiaireDto> stagiairesDe(Mentor m) {
        return conventionRepo.findByCandidature_ProjetStage_Mentor_IdMentor(m.getIdMentor()).stream()
                .map(this::suivi)
                .sorted(Comparator.comparing(SuiviStagiaireDto::nom).thenComparing(SuiviStagiaireDto::prenom))
                .toList();
    }

    SuiviStagiaireDto suivi(ConventionStage cs) {
        Candidature c = cs.getCandidature();
        ProjetStage p = c.getProjetStage();
        List<AvancementDto> taches = avancementRepo.findByConvention_NumeroOrderByTache_IdTache(cs.getNumero()).stream()
                .map(ConventionService::versDto).toList();
        int pourcentage = ConventionService.pourcentage(taches);

        LocalDate aujourdhui = LocalDate.now();
        long duree = ChronoUnit.DAYS.between(p.getDateDebut(), p.getDateFin());
        long ecoule = ChronoUnit.DAYS.between(p.getDateDebut(), aujourdhui);
        int temps = (duree <= 0) ? 0 : (int) Math.max(0, Math.min(100, Math.round(100.0 * ecoule / duree)));
        boolean actif = cs.getStatut() == StatutConvention.ACTIVE;
        boolean enRetard = actif && (temps - pourcentage) > 25;
        int semaine = (ecoule < 0) ? 0 : (int) (ecoule / 7) + 1;

        List<Evaluation> evaluations = evaluationRepo.findByConvention_NumeroOrderByDateEvaluationDescIdEvaluationDesc(cs.getNumero());
        boolean semaineFaite = semaine >= 1 && evaluations.stream().anyMatch(e ->
                e.getTypeEvaluation() == TypeEvaluation.HEBDOMADAIRE && Objects.equals(e.getNumeroSemaine(), semaine));
        Double derniere = evaluations.isEmpty() ? null : evaluations.get(0).getNoteGlobale();

        return new SuiviStagiaireDto(cs.getNumero(), cs.getStatut(), c.getNom(), c.getPrenom(), c.getEmail(),
                c.getTelephone(), c.getNiveauEtudes().getNiveau(), p.getIdProjet(), p.getTitre(), p.getDateDebut(),
                p.getDateFin(), pourcentage, temps, enRetard, evaluations.size(), derniere, semaine, semaineFaite, taches);
    }

    // ------------------------------------------------------------ progrès des tâches
    public AvancementDto majStatut(String login, Integer idAvancement, StatutTache statut) {
        AvancementTache a = avancementRepo.findById(idAvancement)
                .orElseThrow(() -> ApiException.notFound("Tâche de suivi introuvable."));
        ConventionStage cs = a.getConvention();
        String loginMentor = cs.getCandidature().getProjetStage().getMentor().getCompte().getLogin();
        if (!loginMentor.equals(login)) throw ApiException.forbidden("Ce stagiaire n'est pas encadré par vous.");
        if (cs.getStatut() != StatutConvention.ACTIVE) {
            throw ApiException.badRequest("Le suivi démarre une fois la convention signée par toutes les parties.");
        }
        a.setStatut(statut);
        a.setDateMaj(LocalDateTime.now());
        return ConventionService.versDto(a);
    }

    // ------------------------------------------------------------ gestion des tâches du projet
    public TacheDto ajouterTache(String login, Integer idProjet, String libelle) {
        Mentor m = mentor(login);
        ProjetStage p = projetRepo.findById(idProjet).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        verifierProprietaire(m, p);
        Tache t = new Tache();
        t.setLibelle(libelle.trim());
        t.setProjetStage(p);
        t = tacheRepo.save(t);
        for (ConventionStage cs : conventionRepo.findByCandidature_ProjetStage_IdProjet(idProjet)) {
            AvancementTache a = new AvancementTache();      // chaque stagiaire du projet reçoit la nouvelle tâche
            a.setConvention(cs);
            a.setTache(t);
            avancementRepo.save(a);
        }
        return new TacheDto(t.getIdTache(), t.getLibelle());
    }

    public TacheDto renommerTache(String login, Integer idTache, String libelle) {
        Mentor m = mentor(login);
        Tache t = tacheRepo.findById(idTache).orElseThrow(() -> ApiException.notFound("Tâche introuvable."));
        verifierProprietaire(m, t.getProjetStage());
        t.setLibelle(libelle.trim());
        return new TacheDto(t.getIdTache(), t.getLibelle());
    }

    public void supprimerTache(String login, Integer idTache) {
        Mentor m = mentor(login);
        Tache t = tacheRepo.findById(idTache).orElseThrow(() -> ApiException.notFound("Tâche introuvable."));
        verifierProprietaire(m, t.getProjetStage());
        if (tacheRepo.findByProjetStage_IdProjetOrderByIdTache(t.getProjetStage().getIdProjet()).size() <= 1) {
            throw ApiException.badRequest("Un projet doit conserver au moins une tâche.");
        }
        avancementRepo.deleteByTache_IdTache(idTache);
        tacheRepo.delete(t);
    }
}
