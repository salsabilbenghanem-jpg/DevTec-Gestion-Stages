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

import org.springframework.security.crypto.password.PasswordEncoder;

/** Informations personnelles de l'utilisateur connecté + résolution compte -> profil. */
@Service
@RequiredArgsConstructor
@Transactional
public class ProfilService {
    private final CompteRepository compteRepo;
    private final AgentRHRepository agentRepo;
    private final MentorRepository mentorRepo;
    private final AdministrateurRepository adminRepo;
    private final PasswordEncoder encoder;

    public Personne personneDe(Compte c) {
        return switch (c.getRole()) {
            case ADMIN -> adminRepo.findByCompte_IdCompte(c.getIdCompte())
                    .orElseThrow(() -> ApiException.notFound("Profil administrateur introuvable."));
            case RH -> agentRepo.findByCompte_IdCompte(c.getIdCompte())
                    .orElseThrow(() -> ApiException.notFound("Profil agent RH introuvable."));
            case MENTOR -> mentorRepo.findByCompte_IdCompte(c.getIdCompte())
                    .orElseThrow(() -> ApiException.notFound("Profil mentor introuvable."));
        };
    }

    public String specialiteDe(Personne p) {
        return (p instanceof Mentor m) ? m.getSpecialite() : null;
    }

    private Compte compte(String login) {
        return compteRepo.findByLogin(login).orElseThrow(() -> ApiException.notFound("Compte introuvable."));
    }

    public ProfilDto moi(String login) {
        Compte c = compte(login);
        Personne p = personneDe(c);
        return new ProfilDto(c.getLogin(), c.getRole(), p.getNom(), p.getPrenom(), p.getAdresse(), p.getEmail(),
                p.getTelephone(), specialiteDe(p));
    }

    public ProfilDto modifierMoi(String login, ProfilRequest r) {
        Compte c = compte(login);
        Personne p = personneDe(c);
        PersonneRequest pr = r.personne();
        PersonneUtil.appliquer(p, pr.nom(), pr.prenom(), pr.adresse(), pr.email(), pr.telephone());
        if (p instanceof Mentor m && r.specialite() != null && !r.specialite().isBlank()) {
            m.setSpecialite(r.specialite().trim());
        }
        return moi(login);
    }

    public void changerMotDePasse(String login, MotDePasseRequest r) {
        Compte c = compte(login);
        if (!encoder.matches(r.ancien(), c.getMdp())) {
            throw ApiException.badRequest("L'ancien mot de passe est incorrect.");
        }
        c.setMdp(encoder.encode(r.nouveau()));
    }
}
