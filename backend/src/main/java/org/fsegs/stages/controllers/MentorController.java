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
public class MentorController {
    private final MentorService mentorService;
    private final SuiviService suiviService;

    @GetMapping("/api/mentors")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public List<MentorDto> lister() { return mentorService.lister(); }

    @PutMapping("/api/mentors/{id}")
    @PreAuthorize("hasAnyRole('RH','ADMIN')")
    public MentorDto modifier(@PathVariable Integer id, @Valid @RequestBody ProfilRequest r) {
        return mentorService.modifier(id, r);
    }

    @GetMapping("/api/mentor/espace")
    @PreAuthorize("hasRole('MENTOR')")
    public EspaceMentorDto espace(Authentication auth) { return suiviService.espace(auth.getName()); }

    @PatchMapping("/api/mentor/avancements/{id}")
    @PreAuthorize("hasRole('MENTOR')")
    public AvancementDto avancement(@PathVariable Integer id, @Valid @RequestBody AvancementRequest r, Authentication auth) {
        return suiviService.majStatut(auth.getName(), id, r.statut());
    }
}
