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
@RequestMapping("/api/projets")
@PreAuthorize("hasAnyRole('RH','ADMIN')")
@RequiredArgsConstructor
public class ProjetController {
    private final ProjetService projetService;
    private final CandidatureService candidatureService;

    @GetMapping
    public List<ProjetDto> lister() { return projetService.lister(); }

    @GetMapping("/{id}")
    public ProjetDto detail(@PathVariable Integer id) { return projetService.detail(id); }

    @PutMapping("/{id}")
    public ProjetDto modifier(@PathVariable Integer id, @Valid @RequestBody ProjetRequest r) {
        return projetService.modifier(id, r);
    }

    @PatchMapping("/{id}/publication")
    public ProjetDto publier(@PathVariable Integer id, @Valid @RequestBody PublicationRequest r) {
        return projetService.publier(id, r.publie());
    }

    @PostMapping("/{id}/preselection")
    public PreselectionResult preselection(@PathVariable Integer id, @RequestBody(required = false) PreselectionRequest r) {
        return candidatureService.preselectionner(id, r == null ? null : r.seuil());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id) {
        projetService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
