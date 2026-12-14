package org.fsegs.stages.controllers;

import jakarta.validation.Valid;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.enums.*;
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

@RestController
@RequestMapping("/api/candidatures")
@PreAuthorize("hasAnyRole('RH','ADMIN')")
@RequiredArgsConstructor
public class CandidatureController {
    private final CandidatureService candidatureService;
    private final CandidatureCvService candidatureCvService;

    @GetMapping
    public List<CandidatureDto> lister(@RequestParam(required = false) Integer projetId,
                                       @RequestParam(required = false) StatutCandidature statut,
                                       @RequestParam(required = false) Integer niveauId,
                                       @RequestParam(required = false) String q) {
        return candidatureService.lister(projetId, statut, niveauId, q);
    }

    @GetMapping("/{id}")
    public CandidatureDto detail(@PathVariable Integer id) { return candidatureService.detail(id); }

    @PatchMapping("/{id}/statut")
    public CandidatureDto statut(@PathVariable Integer id, @Valid @RequestBody StatutRequest r) {
        return candidatureService.changerStatut(id, r.statut());
    }

    @PutMapping("/{id}/personne")
    public CandidatureDto personne(@PathVariable Integer id, @Valid @RequestBody PersonneRequest r) {
        return candidatureService.modifierPersonne(id, r);
    }

    @GetMapping("/{id}/cv/info")
    public CandidatureCvService.CvInfo cvInfo(@PathVariable Integer id) { return candidatureCvService.infoCandidature(id); }

    @GetMapping("/{id}/cv")
    public ResponseEntity<byte[]> cv(@PathVariable Integer id) { return reponseCv(candidatureCvService.fichierCandidature(id)); }

    private static ResponseEntity<byte[]> reponseCv(CandidatureCvService.CvFichier f) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(f.nom(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(f.contenu());
    }
}
