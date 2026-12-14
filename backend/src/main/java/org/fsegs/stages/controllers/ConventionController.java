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
@RequestMapping("/api/conventions")
@RequiredArgsConstructor
public class ConventionController {
    private final ConventionService conventionService;
    private final EvaluationService evaluationService;

    private static boolean estMentor(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MENTOR"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public List<ConventionDto> lister() { return conventionService.lister(); }

    /** Le mentor peut consulter/imprimer les conventions de ses stagiaires uniquement. */
    @GetMapping("/{numero}")
    @PreAuthorize("hasAnyRole('RH','ADMIN','MENTOR')")
    public ConventionDto get(@PathVariable String numero, Authentication auth) {
        return conventionService.get(numero, auth.getName(), estMentor(auth));
    }

    @GetMapping("/{numero}/evaluations")
    @PreAuthorize("hasAnyRole('RH','ADMIN','MENTOR')")
    public List<EvaluationDto> evaluations(@PathVariable String numero, Authentication auth) {
        return evaluationService.pourConvention(numero, auth.getName(), estMentor(auth));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ConventionDto creer(@Valid @RequestBody ConventionRequest r) {
        return conventionService.creer(r.idCandidature());
    }

    @PatchMapping("/{numero}/signature-dg")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public ConventionDto signatureDG(@PathVariable String numero) {
        return conventionService.signerParDirecteur(numero);
    }

    @PatchMapping("/{numero}/signature-parties")
    @PreAuthorize("hasAnyRole('RH','ADMIN','MENTOR')")
    public ConventionDto signatureParties(@PathVariable String numero, Authentication auth) {
        return conventionService.confirmerSignatureParties(numero, auth.getName(), estMentor(auth));
    }

    @DeleteMapping("/{numero}")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public ResponseEntity<Void> supprimer(@PathVariable String numero) {
        conventionService.supprimer(numero);
        return ResponseEntity.noContent().build();
    }
}
