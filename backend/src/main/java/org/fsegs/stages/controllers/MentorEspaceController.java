package org.fsegs.stages.controllers;

import jakarta.validation.Valid;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Espace mentor : réservé au rôle MENTOR (règle d'URL + @PreAuthorize), données limitées à ses propres stagiaires. */
@RestController
@RequestMapping("/api/mentor")
@PreAuthorize("hasRole('MENTOR')")
@RequiredArgsConstructor
public class MentorEspaceController {
    private final SuiviService suiviService;
    private final EvaluationService evaluationService;
    private final ModeleTacheService modeleTacheService;
    private final CandidatureCvService candidatureCvService;

    @GetMapping("/dashboard")
    public MentorDashboardDto dashboard(Authentication auth) { return suiviService.dashboard(auth.getName()); }

    @GetMapping("/stagiaires")
    public List<SuiviStagiaireDto> stagiaires(Authentication auth) { return suiviService.stagiaires(auth.getName()); }

    @GetMapping("/stagiaires/{numero}")
    public StagiaireDetailDto stagiaire(@PathVariable String numero, Authentication auth) {
        return suiviService.stagiaire(auth.getName(), numero);
    }

    @GetMapping("/projets")
    public List<ProjetDto> projets(Authentication auth) { return suiviService.projets(auth.getName()); }

    /** Le mentor crée et propose un projet : il en est le mentor, et le RH décide ensuite de sa publication. */
    @PostMapping("/projets")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjetDto proposerProjet(@Valid @RequestBody ProjetRequest r, Authentication auth) {
        return suiviService.proposerProjet(auth.getName(), r);
    }

    /** Liste déroulante : tâches prédéfinies + tâches déjà utilisées, à réutiliser sans ressaisie. */
    @GetMapping("/modeles-taches")
    public List<ModeleTacheDto> modelesTaches() { return modeleTacheService.lister(); }

    @PostMapping("/projets/{idProjet}/taches")
    @ResponseStatus(HttpStatus.CREATED)
    public TacheDto ajouterTache(@PathVariable Integer idProjet, @Valid @RequestBody TacheRequest r, Authentication auth) {
        return suiviService.ajouterTache(auth.getName(), idProjet, r.libelle());
    }

    @PutMapping("/taches/{id}")
    public TacheDto renommerTache(@PathVariable Integer id, @Valid @RequestBody TacheRequest r, Authentication auth) {
        return suiviService.renommerTache(auth.getName(), id, r.libelle());
    }

    @DeleteMapping("/taches/{id}")
    public ResponseEntity<Void> supprimerTache(@PathVariable Integer id, Authentication auth) {
        suiviService.supprimerTache(auth.getName(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/evaluations")
    public List<EvaluationDto> evaluations(Authentication auth) { return evaluationService.lister(auth.getName()); }

    @PostMapping("/stagiaires/{numero}/evaluations")
    @ResponseStatus(HttpStatus.CREATED)
    public EvaluationDto evaluer(@PathVariable String numero, @Valid @RequestBody EvaluationRequest r, Authentication auth) {
        return evaluationService.creer(auth.getName(), numero, r);
    }

    @PutMapping("/evaluations/{id}")
    public EvaluationDto modifierEvaluation(@PathVariable Integer id, @Valid @RequestBody EvaluationRequest r, Authentication auth) {
        return evaluationService.modifier(auth.getName(), id, r);
    }

    @DeleteMapping("/evaluations/{id}")
    public ResponseEntity<Void> supprimerEvaluation(@PathVariable Integer id, Authentication auth) {
        evaluationService.supprimer(auth.getName(), id);
        return ResponseEntity.noContent().build();
    }

    /** CV (facultatif) déposé par un de ses stagiaires lors de sa candidature. */
    @GetMapping("/stagiaires/{numero}/cv/info")
    public CandidatureCvService.CvInfo cvInfo(@PathVariable String numero, Authentication auth) {
        return candidatureCvService.infoStagiaire(auth.getName(), numero);
    }

    @GetMapping("/stagiaires/{numero}/cv")
    public ResponseEntity<byte[]> cv(@PathVariable String numero, Authentication auth) {
        return reponseCv(candidatureCvService.fichierStagiaire(auth.getName(), numero));
    }

    private static ResponseEntity<byte[]> reponseCv(CandidatureCvService.CvFichier f) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(f.nom(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(f.contenu());
    }
}
