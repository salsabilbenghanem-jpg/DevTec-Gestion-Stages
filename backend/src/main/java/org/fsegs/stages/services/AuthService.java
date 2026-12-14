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

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {
    private final CompteRepository compteRepo;
    private final ProfilService profilService;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest r) {
        ApiException invalide = new ApiException(HttpStatus.UNAUTHORIZED, "Login ou mot de passe incorrect.");
        Compte c = compteRepo.findByLogin(r.login().trim()).orElseThrow(() -> invalide);
        if (!encoder.matches(r.mdp(), c.getMdp())) throw invalide;
        if (!c.isActif()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ce compte est désactivé. Contactez l'administrateur.");
        }
        if (r.espace() != null && r.espace() != c.getRole()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ce compte n'appartient pas à l'espace "
                    + libelle(r.espace()) + ". Utilisez l'espace " + libelle(c.getRole()) + ".");
        }
        Personne p = profilService.personneDe(c);
        JwtService.Jeton jeton = jwtService.generer(c.getLogin(), c.getRole(), p.nomComplet());
        return new LoginResponse(jeton.valeur(), jeton.expiration(), c.getLogin(), c.getRole(), p.getNom(), p.getPrenom());
    }

    static String libelle(Role role) {
        return switch (role) {
            case ADMIN -> "Administrateur";
            case RH -> "Service RH";
            case MENTOR -> "Mentor";
        };
    }
}
