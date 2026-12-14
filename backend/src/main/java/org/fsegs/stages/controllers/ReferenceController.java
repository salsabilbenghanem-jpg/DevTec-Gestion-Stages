package org.fsegs.stages.controllers;

import jakarta.validation.Valid;
import org.fsegs.stages.dto.Dto.*;
import org.fsegs.stages.enums.*;
import org.fsegs.stages.services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ReferenceController {
    private final ReferenceService referenceService;

    @GetMapping("/api/niveaux")
    public List<NiveauDto> niveaux() { return referenceService.niveaux(); }

    @GetMapping("/api/competences")
    public List<CompetenceDto> competences() { return referenceService.competences(); }

    @PostMapping("/api/competences")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CompetenceDto creer(@Valid @RequestBody CompetenceRequest r) { return referenceService.creerCompetence(r); }

    @PutMapping("/api/competences/{id}")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public CompetenceDto modifier(@PathVariable Integer id, @Valid @RequestBody CompetenceRequest r) {
        return referenceService.modifierCompetence(id, r);
    }

    @DeleteMapping("/api/competences/{id}")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        referenceService.supprimerCompetence(id);
        return ResponseEntity.noContent().build();
    }
}
