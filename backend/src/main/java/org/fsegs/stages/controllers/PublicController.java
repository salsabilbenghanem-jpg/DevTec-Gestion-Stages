package org.fsegs.stages.controllers;

import jakarta.validation.Valid;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Candidat : consultation du catalogue et dépôt de candidature, sans compte. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {
    private final ProjetService projetService;
    private final ReferenceService referenceService;
    private final CandidatureService candidatureService;
    private final CandidatureCvService candidatureCvService;

    @GetMapping("/projets")
    public List<ProjetDto> catalogue(@RequestParam(required = false) Integer niveau,
                                     @RequestParam(required = false) String q) {
        return projetService.catalogue(niveau, q);
    }

    @GetMapping("/projets/{id}")
    public ProjetDto projet(@PathVariable Integer id) {
        return projetService.detailPublic(id);
    }

    @GetMapping("/references")
    public ReferencesDto references() {
        return referenceService.references();
    }

    @GetMapping("/stats")
    public StatsPubliquesDto stats() {
        return referenceService.statsPubliques();
    }

    @PostMapping("/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureRecue postuler(@Valid @RequestBody CandidatureRequest r) {
        return candidatureService.soumettre(r);
    }

    /** Même dépôt de candidature, avec un CV facultatif (PDF / DOC / DOCX, 5 Mo max). */
    @PostMapping(value = "/candidatures", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureRecue postulerAvecCv(@Valid @RequestPart("candidature") CandidatureRequest r,
                                           @RequestPart(value = "cv", required = false) MultipartFile cv) {
        return candidatureCvService.soumettre(r, cv);
    }
}
