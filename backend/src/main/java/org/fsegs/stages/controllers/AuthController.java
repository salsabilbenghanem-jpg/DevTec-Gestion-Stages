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
public class AuthController {
    private final AuthService authService;
    private final ProfilService profilService;

    @PostMapping("/api/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        return authService.login(r);
    }

    @GetMapping("/api/me")
    public ProfilDto moi(Authentication auth) {
        return profilService.moi(auth.getName());
    }

    @PutMapping("/api/me")
    public ProfilDto modifierMoi(Authentication auth, @Valid @RequestBody ProfilRequest r) {
        return profilService.modifierMoi(auth.getName(), r);
    }

    @PutMapping("/api/me/password")
    public ResponseEntity<Void> motDePasse(Authentication auth, @Valid @RequestBody MotDePasseRequest r) {
        profilService.changerMotDePasse(auth.getName(), r);
        return ResponseEntity.noContent().build();
    }
}
