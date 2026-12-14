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
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/** Gestion des projets de stage (module « gérer stages »). */
@Service
@RequiredArgsConstructor
@Transactional
public class ProjetService {
    private final ProjetStageRepository projetRepo;
    private final MentorRepository mentorRepo;
    private final NiveauEtudesRepository niveauRepo;
    private final CompetenceRepository competenceRepo;
    private final ProjetStageNiveauEtudesRepository projetNiveauRepo;
    private final CompetenceProjetRepository competenceProjetRepo;
    private final TacheRepository tacheRepo;
    private final CandidatureRepository candidatureRepo;
    private final CandidatureCompetenceRepository ccRepo;
    private final ConventionStageRepository conventionRepo;
    private final AvancementTacheRepository avancementRepo;
    private final ScoringService scoring;

    // ------------------------------------------------------------ règles de validation
    public void valider(ProjetRequest r) {
        if (!r.dateFin().isAfter(r.dateDebut())) {
            throw ApiException.badRequest("La date de fin doit être postérieure à la date de début.");
        }
        if (r.dateLimiteCandidature().isAfter(r.dateDebut())) {
            throw ApiException.badRequest("Le délai de réception des candidatures doit précéder le début du stage.");
        }
        if (r.moisRecrutement() != 1 && r.moisRecrutement() != 6) {
            throw ApiException.badRequest("La session de recrutement doit être janvier (1) ou juin (6).");
        }
        if (r.anneeRecrutement() < 2000 || r.anneeRecrutement() > 2100) {
            throw ApiException.badRequest("L'année de recrutement est invalide.");
        }
        Set<Integer> vus = new HashSet<>();
        for (CompetenceReq c : r.competences()) {
            if (!vus.add(c.idCompetence())) {
                throw ApiException.badRequest("Une compétence est indiquée plusieurs fois.");
            }
        }
    }

    // ------------------------------------------------------------ CRUD
    public ProjetDto creer(ProjetRequest r) {
        valider(r);
        Mentor mentor = mentorRepo.findById(r.idMentor()).orElseThrow(() -> ApiException.notFound("Mentor introuvable."));
        ProjetStage p = new ProjetStage();
        appliquer(p, r, mentor);
        p = projetRepo.save(p);
        synchroniserNiveaux(p, r.niveauxIds());
        synchroniserCompetences(p, r.competences());
        synchroniserTaches(p, r.taches());
        return versDto(p, true);
    }

    public ProjetDto modifier(Integer id, ProjetRequest r) {
        valider(r);
        ProjetStage p = projetRepo.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        Mentor mentor = mentorRepo.findById(r.idMentor()).orElseThrow(() -> ApiException.notFound("Mentor introuvable."));
        appliquer(p, r, mentor);
        synchroniserNiveaux(p, r.niveauxIds());
        synchroniserCompetences(p, r.competences());
        synchroniserTaches(p, r.taches());
        recalculerScores(p);
        return versDto(p, true);
    }

    public void supprimer(Integer id) {
        ProjetStage p = projetRepo.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        if (candidatureRepo.existsByProjetStage_IdProjet(id)) {
            throw ApiException.conflict("Ce projet a déjà reçu des candidatures : retirez-le du catalogue plutôt que de le supprimer.");
        }
        tacheRepo.deleteByProjetStage_IdProjet(id);
        competenceProjetRepo.deleteByProjetStage_IdProjet(id);
        projetNiveauRepo.deleteByProjetStage_IdProjet(id);
        projetRepo.delete(p);
    }

    public ProjetDto publier(Integer id, boolean publie) {
        ProjetStage p = projetRepo.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        p.setPublie(publie);
        return versDto(p, true);
    }

    // ------------------------------------------------------------ lecture
    public List<ProjetDto> lister() {
        return projetRepo.findAllByOrderByDateLimiteCandidatureDesc().stream().map(p -> versDto(p, true)).toList();
    }

    public ProjetDto detail(Integer id) {
        return versDto(projetRepo.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable.")), true);
    }

    /** Catalogue public : projets publiés, filtrables par niveau d'études et mot-clé. */
    public List<ProjetDto> catalogue(Integer niveauId, String q) {
        String mot = (q == null) ? "" : q.trim().toLowerCase();
        return projetRepo.findByPublieTrueOrderByDateLimiteCandidatureAsc().stream()
                .map(p -> versDto(p, false))
                .filter(p -> niveauId == null || p.niveaux().stream().anyMatch(n -> n.id().equals(niveauId)))
                .filter(p -> mot.isEmpty() || correspond(p, mot))
                .toList();
    }

    public ProjetDto detailPublic(Integer id) {
        ProjetStage p = projetRepo.findById(id).filter(ProjetStage::isPublie)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        return versDto(p, false);
    }

    private boolean correspond(ProjetDto p, String mot) {
        return p.titre().toLowerCase().contains(mot)
                || p.objectifs().toLowerCase().contains(mot)
                || p.competences().stream().anyMatch(c -> c.libelle().toLowerCase().contains(mot))
                || (p.mentor().nom() + " " + p.mentor().prenom()).toLowerCase().contains(mot);
    }

    // ------------------------------------------------------------ mapping
    public ProjetDto versDto(ProjetStage p, boolean avecStats) {
        Integer id = p.getIdProjet();
        List<NiveauDto> niveaux = projetNiveauRepo.findByProjetStage_IdProjet(id).stream()
                .map(pn -> new NiveauDto(pn.getNiveauEtudes().getIdNiveau(), pn.getNiveauEtudes().getNiveau()))
                .sorted(Comparator.comparing(NiveauDto::id)).toList();
        List<CompetenceRequiseDto> competences = competenceProjetRepo.findByProjetStage_IdProjet(id).stream()
                .map(cp -> new CompetenceRequiseDto(cp.getCompetence().getIdCompetence(), cp.getCompetence().getLibelle(), cp.getPoids()))
                .sorted(Comparator.comparing(CompetenceRequiseDto::poids, Comparator.reverseOrder())
                        .thenComparing(CompetenceRequiseDto::libelle))
                .toList();
        List<TacheDto> taches = tacheRepo.findByProjetStage_IdProjetOrderByIdTache(id).stream()
                .map(t -> new TacheDto(t.getIdTache(), t.getLibelle())).toList();
        Mentor m = p.getMentor();
        boolean ouvert = p.isPublie() && !LocalDate.now().isAfter(p.getDateLimiteCandidature());
        long nb = avecStats ? candidatureRepo.countByProjetStage_IdProjet(id) : 0;
        long retenues = avecStats ? candidatureRepo.countByProjetStage_IdProjetAndStatut(id, StatutCandidature.RETENUE) : 0;
        return new ProjetDto(id, p.getTitre(), p.getDateDebut(), p.getDateFin(), dureeMois(p),
                p.getDateLimiteCandidature(), p.getMoisRecrutement(), p.getAnneeRecrutement(), p.isPublie(), ouvert,
                p.getObjectifs(), new MentorMini(m.getIdMentor(), m.getNom(), m.getPrenom(), m.getSpecialite()),
                niveaux, competences, taches, nb, retenues);
    }

    public static long dureeMois(ProjetStage p) {
        return Math.max(1, ChronoUnit.MONTHS.between(p.getDateDebut(), p.getDateFin().plusDays(1)));
    }

    // ------------------------------------------------------------ synchronisation des associations
    private void appliquer(ProjetStage p, ProjetRequest r, Mentor mentor) {
        p.setTitre(r.titre().trim());
        p.setDateDebut(r.dateDebut());
        p.setDateFin(r.dateFin());
        p.setDateLimiteCandidature(r.dateLimiteCandidature());
        p.setMoisRecrutement(r.moisRecrutement());
        p.setAnneeRecrutement(r.anneeRecrutement());
        p.setObjectifs(r.objectifs().trim());
        p.setMentor(mentor);
        if (r.publie() != null) p.setPublie(r.publie());
    }

    private void synchroniserNiveaux(ProjetStage p, List<Integer> ids) {
        Set<Integer> voulus = new LinkedHashSet<>(ids);
        List<ProjetStageNiveauEtudes> existants = projetNiveauRepo.findByProjetStage_IdProjet(p.getIdProjet());
        Set<Integer> presents = existants.stream().map(e -> e.getNiveauEtudes().getIdNiveau()).collect(Collectors.toSet());
        projetNiveauRepo.deleteAll(existants.stream().filter(e -> !voulus.contains(e.getNiveauEtudes().getIdNiveau())).toList());
        for (Integer idNiveau : voulus) {
            if (presents.contains(idNiveau)) continue;
            NiveauEtudes n = niveauRepo.findById(idNiveau).orElseThrow(() -> ApiException.badRequest("Niveau d'études inconnu."));
            ProjetStageNiveauEtudes lien = new ProjetStageNiveauEtudes();
            ProjetStageNiveauEtudesId cle = new ProjetStageNiveauEtudesId();
            cle.setIdProjet(p.getIdProjet());
            cle.setIdNiveau(idNiveau);
            lien.setId(cle);
            lien.setProjetStage(p);
            lien.setNiveauEtudes(n);
            projetNiveauRepo.save(lien);
        }
    }

    private void synchroniserCompetences(ProjetStage p, List<CompetenceReq> voulues) {
        Map<Integer, CompetenceProjet> existants = competenceProjetRepo.findByProjetStage_IdProjet(p.getIdProjet()).stream()
                .collect(Collectors.toMap(cp -> cp.getCompetence().getIdCompetence(), cp -> cp));
        Set<Integer> idsVoulus = voulues.stream().map(CompetenceReq::idCompetence).collect(Collectors.toSet());
        competenceProjetRepo.deleteAll(existants.values().stream()
                .filter(cp -> !idsVoulus.contains(cp.getCompetence().getIdCompetence())).toList());
        for (CompetenceReq req : voulues) {
            CompetenceProjet cp = existants.get(req.idCompetence());
            if (cp != null) {
                cp.setPoids(req.poids());
                continue;
            }
            Competence c = competenceRepo.findById(req.idCompetence())
                    .orElseThrow(() -> ApiException.badRequest("Compétence inconnue."));
            cp = new CompetenceProjet();
            CompetenceProjetId cle = new CompetenceProjetId();
            cle.setIdProjet(p.getIdProjet());
            cle.setIdCompetence(c.getIdCompetence());
            cp.setId(cle);
            cp.setProjetStage(p);
            cp.setCompetence(c);
            cp.setPoids(req.poids());
            competenceProjetRepo.save(cp);
        }
    }

    private void synchroniserTaches(ProjetStage p, List<TacheReq> voulues) {
        List<Tache> existantes = tacheRepo.findByProjetStage_IdProjetOrderByIdTache(p.getIdProjet());
        Map<Integer, Tache> parId = existantes.stream().collect(Collectors.toMap(Tache::getIdTache, t -> t));
        Set<Integer> idsGardes = voulues.stream().map(TacheReq::id).filter(Objects::nonNull).collect(Collectors.toSet());
        for (Tache t : existantes) {
            if (!idsGardes.contains(t.getIdTache())) {
                avancementRepo.deleteByTache_IdTache(t.getIdTache());
                tacheRepo.delete(t);
            }
        }
        List<ConventionStage> conventions = conventionRepo.findByCandidature_ProjetStage_IdProjet(p.getIdProjet());
        for (TacheReq req : voulues) {
            Tache t = (req.id() != null) ? parId.get(req.id()) : null;
            if (t != null) {
                t.setLibelle(req.libelle().trim());
                continue;
            }
            t = new Tache();
            t.setLibelle(req.libelle().trim());
            t.setProjetStage(p);
            t = tacheRepo.save(t);
            for (ConventionStage cs : conventions) {   // les stagiaires déjà recrutés héritent de la nouvelle tâche
                AvancementTache a = new AvancementTache();
                a.setConvention(cs);
                a.setTache(t);
                avancementRepo.save(a);
            }
        }
    }

    /** Les requis ont changé : les scores sont recalculés pour garder le tri automatique cohérent. */
    private void recalculerScores(ProjetStage p) {
        Map<Integer, Integer> poids = competenceProjetRepo.findByProjetStage_IdProjet(p.getIdProjet()).stream()
                .collect(Collectors.toMap(cp -> cp.getCompetence().getIdCompetence(), CompetenceProjet::getPoids));
        Set<Integer> niveaux = projetNiveauRepo.findByProjetStage_IdProjet(p.getIdProjet()).stream()
                .map(pn -> pn.getNiveauEtudes().getIdNiveau()).collect(Collectors.toSet());
        for (Candidature c : candidatureRepo.findByProjetStage_IdProjet(p.getIdProjet())) {
            Set<Integer> acquises = ccRepo.findByCandidature_IdCandidature(c.getIdCandidature()).stream()
                    .map(cc -> cc.getCompetence().getIdCompetence()).collect(Collectors.toSet());
            c.setScore(scoring.calculer(acquises, poids, niveaux.contains(c.getNiveauEtudes().getIdNiveau())));
        }
    }
}
