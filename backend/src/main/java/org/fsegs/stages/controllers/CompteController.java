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
@RequestMapping("/api/comptes")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class CompteController {
    private final CompteService compteService;

    @GetMapping
    public List<CompteDto> lister() { return compteService.lister(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompteDto creer(@Valid @RequestBody CompteRequest r) { return compteService.creer(r); }

    @PutMapping("/{id}")
    public CompteDto modifier(@PathVariable Integer id, @Valid @RequestBody CompteRequest r, Authentication auth) {
        return compteService.modifier(id, r, auth.getName());
    }

    @PostMapping("/{id}/reinitialiser-mdp")
    public ResponseEntity<Void> reinitialiser(@PathVariable Integer id, @Valid @RequestBody ResetMdpRequest r) {
        compteService.reinitialiserMotDePasse(id, r.mdp());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Integer id, Authentication auth) {
        compteService.supprimer(id, auth.getName());
        return ResponseEntity.noContent().build();
    }
}
