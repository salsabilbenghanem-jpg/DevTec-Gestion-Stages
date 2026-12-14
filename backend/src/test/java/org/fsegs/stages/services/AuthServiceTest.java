package org.fsegs.stages.services;

import org.fsegs.stages.dto.Dto.LoginRequest;
import org.fsegs.stages.dto.Dto.LoginResponse;
import org.fsegs.stages.entities.Compte;
import org.fsegs.stages.entities.Mentor;
import org.fsegs.stages.enums.Role;
import org.fsegs.stages.exception.ApiException;
import org.fsegs.stages.repositories.CompteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Connexion par espace : chaque rôle ne se connecte que dans son propre espace. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {
    @Mock CompteRepository compteRepo;
    @Mock ProfilService profilService;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwtService;

    private AuthService service;
    private Compte ahmed;

    private ApiException erreur(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("ApiException attendue");
    }

    @BeforeEach
    void init() {
        service = new AuthService(compteRepo, profilService, encoder, jwtService);
        ahmed = new Compte();
        ahmed.setIdCompte(2);
        ahmed.setLogin("ahmed");
        ahmed.setMdp("hash");
        ahmed.setRole(Role.MENTOR);
        ahmed.setActif(true);
        Mentor profil = new Mentor();
        profil.setNom("Ben Salem");
        profil.setPrenom("Ahmed");
        when(compteRepo.findByLogin("ahmed")).thenReturn(Optional.of(ahmed));
        when(encoder.matches("DevTec@2026", "hash")).thenReturn(true);
        when(profilService.personneDe(ahmed)).thenReturn(profil);
        when(jwtService.generer("ahmed", Role.MENTOR, "Ahmed Ben Salem"))
                .thenReturn(new JwtService.Jeton("jeton", LocalDateTime.now().plusHours(8)));
    }

    @Test
    @DisplayName("Un mentor se connecte dans l'espace Mentor et reçoit le rôle MENTOR")
    void connexionEspaceMentor() {
        LoginResponse r = service.login(new LoginRequest("ahmed", "DevTec@2026", Role.MENTOR));
        assertThat(r.role()).isEqualTo(Role.MENTOR);
        assertThat(r.token()).isEqualTo("jeton");
    }

    @Test
    @DisplayName("Sans espace précisé, la connexion existante reste valide (compatibilité)")
    void connexionSansEspace() {
        assertThat(service.login(new LoginRequest("ahmed", "DevTec@2026", null)).role()).isEqualTo(Role.MENTOR);
    }

    @Test
    @DisplayName("Un mentor ne peut pas entrer par l'espace RH ni Administrateur (403)")
    void mauvaisEspace() {
        ApiException e = erreur(() -> service.login(new LoginRequest("ahmed", "DevTec@2026", Role.RH)));
        assertThat(e.getStatus().value()).isEqualTo(403);
        assertThat(e.getMessage()).contains("Mentor");
        assertThat(erreur(() -> service.login(new LoginRequest("ahmed", "DevTec@2026", Role.ADMIN))).getStatus().value()).isEqualTo(403);
    }

    @Test
    @DisplayName("Mauvais mot de passe : 401, sans révéler le rôle du compte")
    void mauvaisMotDePasse() {
        ApiException e = erreur(() -> service.login(new LoginRequest("ahmed", "faux", Role.RH)));
        assertThat(e.getStatus().value()).isEqualTo(401);
        assertThat(e.getMessage()).contains("incorrect");
    }

    @Test
    @DisplayName("Un compte désactivé ne peut pas se connecter")
    void compteInactif() {
        ahmed.setActif(false);
        assertThat(erreur(() -> service.login(new LoginRequest("ahmed", "DevTec@2026", Role.MENTOR))).getStatus().value()).isEqualTo(403);
    }
}
