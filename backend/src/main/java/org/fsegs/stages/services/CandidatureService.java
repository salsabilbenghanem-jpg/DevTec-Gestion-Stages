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
import java.util.*;
import java.util.stream.Collectors;

/** Soumission, tri automatique et décision sur les candidatures. */
@Service
@RequiredArgsConstructor
@Transactional
public class CandidatureService {
    private final CandidatureRepository candidatureRepo;
    private final ProjetStageRepository projetRepo;
    private final NiveauEtudesRepository niveauRepo;
    private final CompetenceRepository competenceRepo;
    private final CompetenceProjetRepository competenceProjetRepo;
    private final ProjetStageNiveauEtudesRepository projetNiveauRepo;
    private final CandidatureCompetenceRepository ccRepo;
    private final ConventionStageRepository conventionRepo;
    private final ScoringService scoring;
    private final EmailService emailService;
    private final AppProperties props;

    /** Contexte d'un projet (requis + niveaux), mis en cache pendant la construction d'une liste. */
    private record ProjetCtx(List<CompetenceProjet> requises, Set<Integer> niveauIds) {
        Map<Integer, Integer> poids() {
            return requises.stream().collect(Collectors.toMap(
                    cp -> cp.getCompetence().getIdCompetence(), CompetenceProjet::getPoids));
        }
    }

    private ProjetCtx contexte(Integer idProjet) {
        List<CompetenceProjet> requises = competenceProjetRepo.findByProjetStage_IdProjet(idProjet);
        Set<Integer> niveaux = projetNiveauRepo.findByProjetStage_IdProjet(idProjet).stream()
                .map(pn -> pn.getNiveauEtudes().getIdNiveau()).collect(Collectors.toSet());
        return new ProjetCtx(requises, niveaux);
    }

    // ------------------------------------------------------------ dépôt (public)
    public CandidatureRecue soumettre(CandidatureRequest r) {
        ProjetStage p = projetRepo.findById(r.idProjet()).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        if (!p.isPublie()) throw ApiException.badRequest("Ce projet n'est pas ouvert aux candidatures.");
        if (LocalDate.now().isAfter(p.getDateLimiteCandidature())) {
            throw ApiException.badRequest("Le délai de réception des candidatures est dépassé.");
        }
        String email = r.email().trim().toLowerCase();
        if (candidatureRepo.existsByEmailIgnoreCaseAndProjetStage_IdProjet(email, p.getIdProjet())) {
            throw ApiException.conflict("Une candidature avec cet email existe déjà pour ce projet.");
        }
        NiveauEtudes niveau = niveauRepo.findById(r.idNiveau())
                .orElseThrow(() -> ApiException.badRequest("Niveau d'études inconnu."));
        Set<Integer> ids = new LinkedHashSet<>(r.competencesIds());
        List<Competence> competences = competenceRepo.findAllById(ids);
        if (competences.size() != ids.size()) throw ApiException.badRequest("Compétence inconnue.");

        ProjetCtx ctx = contexte(p.getIdProjet());
        boolean niveauOk = ctx.niveauIds().contains(niveau.getIdNiveau());

        Candidature c = new Candidature();
        PersonneUtil.appliquer(c, r.nom(), r.prenom(), r.adresse(), email, r.telephone());
        c.setDateCandidature(LocalDate.now());
        c.setStatut(StatutCandidature.EN_EXAMEN);
        c.setProjetStage(p);
        c.setNiveauEtudes(niveau);
        c.setScore(scoring.calculer(ids, ctx.poids(), niveauOk));
        c = candidatureRepo.save(c);

        for (Competence comp : competences) {
            CandidatureCompetence cc = new CandidatureCompetence();
            CandidatureCompetenceId cle = new CandidatureCompetenceId();
            cle.setIdCandidature(c.getIdCandidature());
            cle.setIdCompetence(comp.getIdCompetence());
            cc.setId(cle);
            cc.setCandidature(c);
            cc.setCompetence(comp);
            ccRepo.save(cc);
        }
        String reference = "C-" + c.getDateCandidature().getYear() + "-" + String.format("%05d", c.getIdCandidature());
        return new CandidatureRecue(c.getIdCandidature(), reference, p.getTitre(), c.getEmail());
    }

    // ------------------------------------------------------------ lecture / tri automatique
    public List<CandidatureDto> lister(Integer projetId, StatutCandidature statut, Integer niveauId, String q) {
        List<Candidature> source = (projetId != null) ? candidatureRepo.findByProjetStage_IdProjet(projetId) : candidatureRepo.findAll();
        String mot = (q == null) ? "" : q.trim().toLowerCase();
        Map<Integer, ProjetCtx> cache = new HashMap<>();
        Comparator<CandidatureDto> tri = Comparator
                .comparing(CandidatureDto::niveauCompatible, Comparator.reverseOrder())
                .thenComparing(CandidatureDto::score, Comparator.reverseOrder())
                .thenComparing(CandidatureDto::dateCandidature)
                .thenComparing(CandidatureDto::id);
        return source.stream()
                .filter(c -> statut == null || c.getStatut() == statut)
                .filter(c -> niveauId == null || c.getNiveauEtudes().getIdNiveau().equals(niveauId))
                .filter(c -> mot.isEmpty() || (c.nomComplet() + " " + c.getEmail() + " " + c.getProjetStage().getTitre())
                        .toLowerCase().contains(mot))
                .map(c -> versDto(c, cache))
                .sorted(tri)
                .toList();
    }

    public CandidatureDto detail(Integer id) {
        return versDto(charger(id));
    }

    private Candidature charger(Integer id) {
        return candidatureRepo.findById(id).orElseThrow(() -> ApiException.notFound("Candidature introuvable."));
    }

    public CandidatureDto versDto(Candidature c) {
        return versDto(c, new HashMap<>());
    }

    private CandidatureDto versDto(Candidature c, Map<Integer, ProjetCtx> cache) {
        ProjetStage p = c.getProjetStage();
        ProjetCtx ctx = cache.computeIfAbsent(p.getIdProjet(), this::contexte);
        Map<Integer, String> declarees = ccRepo.findByCandidature_IdCandidature(c.getIdCandidature()).stream()
                .collect(Collectors.toMap(cc -> cc.getCompetence().getIdCompetence(), cc -> cc.getCompetence().getLibelle()));
        List<CompetenceMatch> requises = ctx.requises().stream()
                .map(cp -> new CompetenceMatch(cp.getCompetence().getIdCompetence(), cp.getCompetence().getLibelle(),
                        cp.getPoids(), declarees.containsKey(cp.getCompetence().getIdCompetence())))
                .sorted(Comparator.comparing(CompetenceMatch::poids, Comparator.reverseOrder())
                        .thenComparing(CompetenceMatch::libelle))
                .toList();
        Set<Integer> idsRequis = requises.stream().map(CompetenceMatch::id).collect(Collectors.toSet());
        List<String> autres = declarees.entrySet().stream()
                .filter(e -> !idsRequis.contains(e.getKey())).map(Map.Entry::getValue).sorted().toList();
        boolean niveauOk = ctx.niveauIds().contains(c.getNiveauEtudes().getIdNiveau());
        int seuil = props.preselection() != null ? props.preselection().seuil() : 70;
        boolean recommandee = niveauOk && c.getScore() >= seuil && c.getStatut() == StatutCandidature.EN_EXAMEN;
        String numero = conventionRepo.findByCandidature_IdCandidature(c.getIdCandidature())
                .map(ConventionStage::getNumero).orElse(null);
        int acquises = (int) requises.stream().filter(CompetenceMatch::acquise).count();
        return new CandidatureDto(c.getIdCandidature(), c.getNom(), c.getPrenom(), c.getAdresse(), c.getEmail(),
                c.getTelephone(), c.getDateCandidature(), c.getStatut(), c.getScore(), niveauOk, recommandee,
                new NiveauDto(c.getNiveauEtudes().getIdNiveau(), c.getNiveauEtudes().getNiveau()),
                p.getIdProjet(), p.getTitre(), p.getDateLimiteCandidature(), requises, autres,
                acquises, requises.size(), c.getDateEmailAcceptation() != null, c.getDateEmailAcceptation(), numero);
    }

    // ------------------------------------------------------------ décision du service RH
    /** Seule la présélection automatique attend la date limite ; la décision manuelle du RH est possible à tout moment. */
    private void verifierDelaiEchu(ProjetStage p) {
        if (!LocalDate.now().isAfter(p.getDateLimiteCandidature())) {
            throw ApiException.badRequest("Le délai de réception n'est pas encore atteint : la présélection automatique est possible après le "
                    + p.getDateLimiteCandidature() + ".");
        }
    }

    /** Décision manuelle du RH (retenir / refuser), possible avant comme après la date limite. */
    public CandidatureDto changerStatut(Integer id, StatutCandidature statut) {
        Candidature c = charger(id);
        if (conventionRepo.existsByCandidature_IdCandidature(id)) {
            throw ApiException.conflict("Une convention existe déjà pour cette candidature : son statut ne peut plus changer.");
        }
        appliquerStatut(c, statut);
        return versDto(c);
    }

    /**
     * L'email (acceptation ou refus) est envoyé AVANT de modifier le statut : si l'envoi SMTP échoue,
     * une ApiException est levée et la décision n'est pas enregistrée (jamais de faux succès).
     */
    private void appliquerStatut(Candidature c, StatutCandidature statut) {
        if (statut == StatutCandidature.RETENUE && c.getDateEmailAcceptation() == null) {
            emailService.envoyerAcceptation(c);               // email d'acceptation aux candidats retenus
            c.setDateEmailAcceptation(LocalDateTime.now());
        } else if (statut == StatutCandidature.REFUSEE && c.getStatut() != StatutCandidature.REFUSEE) {
            emailService.envoyerRefus(c);                     // email de refus (une seule fois : pas de renvoi si déjà refusée)
        }
        c.setStatut(statut);
    }

    /**
     * Retient automatiquement, après la date limite, les candidats encore « en examen » éligibles dont le score
     * atteint le seuil. Les candidats déjà retenus/refusés manuellement par le RH ne sont pas touchés.
     * Un candidat dont l'email échoue reste « en examen » (comptabilisé dans {@code echecsEmail}).
     */
    public PreselectionResult preselectionner(Integer idProjet, Integer seuilDemande) {
        ProjetStage p = projetRepo.findById(idProjet).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        verifierDelaiEchu(p);
        int seuil = seuilDemande != null ? seuilDemande : (props.preselection() != null ? props.preselection().seuil() : 70);
        ProjetCtx ctx = contexte(idProjet);
        int retenues = 0;
        int echecs = 0;
        ApiException derniereErreur = null;
        for (Candidature c : candidatureRepo.findByProjetStage_IdProjet(idProjet)) {
            boolean niveauOk = ctx.niveauIds().contains(c.getNiveauEtudes().getIdNiveau());
            if (c.getStatut() == StatutCandidature.EN_EXAMEN && niveauOk && c.getScore() >= seuil) {
                try {
                    appliquerStatut(c, StatutCandidature.RETENUE);
                    retenues++;
                } catch (ApiException e) {
                    echecs++;
                    derniereErreur = e;
                }
            }
        }
        if (retenues == 0 && derniereErreur != null) throw derniereErreur;   // aucun email parti : erreur explicite
        return new PreselectionResult(retenues, seuil, echecs);
    }

    public CandidatureDto modifierPersonne(Integer id, PersonneRequest r) {
        Candidature c = charger(id);
        PersonneUtil.appliquer(c, r.nom(), r.prenom(), r.adresse(), r.email(), r.telephone());
        return versDto(c);
    }
}
